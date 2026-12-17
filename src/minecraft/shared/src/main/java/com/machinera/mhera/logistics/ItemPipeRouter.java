package com.machinera.mhera.logistics;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;

/** Server-thread routing. Cached paths contain positions only, never a level or a capability. */
final class ItemPipeRouter {
    private ItemPipeRouter() {}

    record Edge<N>(N node, int ticks, boolean restricted) {}

    record Cost(int restrictions, long ticks) implements Comparable<Cost> {
        public int compareTo(Cost other) {
            int c = Integer.compare(restrictions, other.restrictions);
            return c != 0 ? c : Long.compare(ticks, other.ticks);
        }
    }

    record Trail<N>(N node, Trail<N> previous, Cost cost) {
        List<N> path() {
            var list = new ArrayList<N>();
            for (Trail<N> t = this; t != null; t = t.previous) list.add(t.node);
            Collections.reverse(list);
            return List.copyOf(list);
        }
    }

    // One Dijkstra traversal covers all candidate inventories. A restriction is a last resort,
    // not a physical delay. Equal-cost exits are rotated only after a successful dispatch.
    static <N> Map<N, Trail<N>> search(N root, Function<N, List<Edge<N>>> neighbors) {
        var best = new HashMap<N, Trail<N>>();
        var queue = new PriorityQueue<Trail<N>>(Comparator.comparing(Trail::cost));
        var start = new Trail<N>(root, null, new Cost(0, 0));
        best.put(root, start);
        queue.add(start);
        while (!queue.isEmpty()) {
            var current = queue.remove();
            if (best.get(current.node) != current) continue;
            for (var edge : neighbors.apply(current.node)) {
                Cost cost =
                        new Cost(
                                current.cost.restrictions + (edge.restricted ? 1 : 0),
                                current.cost.ticks + edge.ticks);
                var prior = best.get(edge.node);
                if (prior != null && prior.cost.compareTo(cost) <= 0) continue;
                var next = new Trail<N>(edge.node, current, cost);
                best.put(edge.node, next);
                queue.add(next);
            }
        }
        return best;
    }

    record Port(BlockPos pos, Direction face) {
        static Port at(BlockPos pipe, Direction side) {
            return new Port(pipe.relative(side), side.getOpposite());
        }

        Direction side() {
            return face.getOpposite();
        }
    }

    record Path(List<BlockPos> pipes, Port end, boolean returning) {
        Direction direction(int at) {
            if (at + 1 == pipes.size()) return end.side();
            BlockPos current = pipes.get(at), next = pipes.get(at + 1);
            for (var side : TransportNode.SIDES)
                if (current.relative(side).equals(next)) return side;
            throw new IllegalStateException("Nonadjacent pipe path");
        }
    }

    record Plan(Path route, int amount, int color) {}

    record Exit(Trail<BlockPos> trail, Port end, boolean returnOnly) {}

    record Cache(long epoch, long expires, int color, List<Exit> exits) {}

    private static final class Network {
        long epoch;
        final Map<BlockPos, Set<BlockPos>> inFlight = new HashMap<>();
    }

    private static final Map<ServerLevel, Network> NETWORKS = new WeakHashMap<>();

    private static Network network(ServerLevel level) {
        return NETWORKS.computeIfAbsent(level, ignored -> new Network());
    }

    static void invalidate(ServerLevel level) {
        network(level).epoch++;
    }

    static void track(ServerLevel level, BlockPos owner, BlockPos dest, boolean add) {
        var map = network(level).inFlight;
        if (add) map.computeIfAbsent(dest, key -> new HashSet<>()).add(owner);
        else {
            var holders = map.get(dest);
            if (holders != null && holders.remove(owner) && holders.isEmpty()) map.remove(dest);
        }
    }

    private static List<ItemStack> reservations(
            ServerLevel level, BlockPos destination, ItemTransit.Parcel except) {
        var owners = network(level).inFlight.get(destination);
        if (owners == null) return List.of();
        List<ItemStack> stacks = new ArrayList<>();
        for (var owner : owners) {
            var node = pipe(level, owner);
            if (node == null) continue;
            for (var parcel : node.transit.items)
                if (parcel != except && destination.equals(parcel.destination()))
                    stacks.add(parcel.stack());
        }
        return stacks;
    }

    static TransportNode pipe(ServerLevel level, BlockPos pos) {
        return level.hasChunkAt(pos)
                        && level.getBlockEntity(pos) instanceof TransportNode n
                        && n.transit != null
                ? n
                : null;
    }

    private static List<Exit> exits(ServerLevel level, TransportNode source, int color) {
        var cache = source.transit.cache;
        long epoch = network(level).epoch;
        if (cache != null
                && cache.epoch == epoch
                && cache.color == color
                && level.getGameTime() < cache.expires) return cache.exits;
        var exits = new ArrayList<Exit>();
        var paths =
                search(
                        source.getBlockPos(),
                        pos -> {
                            var edges = new ArrayList<Edge<BlockPos>>();
                            var node = pipe(level, pos);
                            if (node == null) return edges;
                            for (var side : TransportNode.SIDES) {
                                var neighbor = pos.relative(side);
                                if (!node.exposesPipeFace(side) || !level.hasChunkAt(neighbor))
                                    continue;
                                var next = pipe(level, neighbor);
                                if (next != null
                                        && node.linksTo(side, next)
                                        && next.settings.matches(color))
                                    edges.add(
                                            new Edge<>(
                                                    neighbor,
                                                    next.spec.travelTicks(),
                                                    next.spec.restrictive()));
                            }
                            return edges;
                        });
        for (var trail : paths.values()) {
            var node = pipe(level, trail.node);
            if (node == null) continue;
            for (var side : TransportNode.SIDES) {
                if (!node.open(side)) continue;
                Port port = Port.at(trail.node, side);
                if (!level.hasChunkAt(port.pos)
                        || TransportNode.isPipe(level.getBlockEntity(port.pos))) continue;
                if (TransportPlatform.hasItemPort(level, port.pos, port.face))
                    exits.add(new Exit(trail, port, !node.permitsOutbound(side)));
            }
        }
        exits.sort(
                Comparator.comparing((Exit e) -> e.trail.cost)
                        .thenComparingLong(e -> e.end.pos.asLong())
                        .thenComparing(e -> e.end.face));
        source.transit.cache = new Cache(epoch, level.getGameTime() + 40, color, exits);
        return exits;
    }

    static boolean ready(ServerLevel level, TransportNode pipe, Port target, boolean returning) {
        if (!level.hasChunkAt(target.pos) || !pipe.open(target.side())) return false;
        if (!pipe.permitsOutbound(target.side())
                && !(returning && pipe.nozzle(target.side()) == TransportNode.Nozzle.EXTRACTION))
            return false;
        var entity = level.getBlockEntity(target.pos);
        return !TransportNode.isPipe(entity) && TransportNode.machineInput(entity, target.face);
    }

    static Plan plan(
            ServerLevel level,
            TransportNode node,
            ItemStack offered,
            Port home,
            int color,
            ItemTransit.Parcel previous) {
        if (color < 0 || offered.isEmpty() || !node.settings.matches(color)) return null;
        var exits = exits(level, node, color);
        var options = new ArrayList<Plan>();
        var eligible = new HashSet<BlockPos>();
        Cost best = null;
        Plan fallback = null;
        for (var exit : exits) {
            if (best != null && exit.trail.cost.compareTo(best) > 0) break;
            Port port = exit.end;
            boolean returning = home != null && home.pos.equals(port.pos);
            if (returning && (previous == null || !port.equals(home))) continue;
            if ((exit.returnOnly && !returning) || eligible.contains(port.pos)) continue;
            var endpoint = pipe(level, exit.trail.node);
            if (endpoint == null || !ready(level, endpoint, port, returning)) continue;
            int accepted =
                    TransportPlatform.predict(
                            level,
                            port.pos,
                            port.face,
                            offered,
                            reservations(level, port.pos, previous));
            if (accepted <= 0) continue;
            var path = exit.trail.path();
            if (!valid(level, path, color)) {
                node.transit.cache = null;
                continue;
            }
            var plan =
                    new Plan(
                            new Path(path, port, returning),
                            Math.min(accepted, offered.getCount()),
                            color);
            if (returning) {
                fallback = plan;
                continue;
            }
            best = exit.trail.cost;
            options.add(plan);
            eligible.add(port.pos);
        }
        if (options.isEmpty()) return fallback;
        return options.get(Math.floorMod(node.transit.turn, options.size()));
    }

    private static boolean valid(ServerLevel level, List<BlockPos> path, int color) {
        TransportNode last = null;
        for (BlockPos pos : path) {
            var node = pipe(level, pos);
            if (node == null || !node.settings.matches(color)) return false;
            if (last != null) {
                boolean linked = false;
                for (Direction side : TransportNode.SIDES)
                    if (last.getBlockPos().relative(side).equals(pos)) {
                        linked = last.linksTo(side, node);
                        break;
                    }
                if (!linked) return false;
            }
            last = node;
        }
        return true;
    }
}
