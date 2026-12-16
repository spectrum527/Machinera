package com.machinera.mhera.power;

import com.machinera.mhera.content.PowerGrid;
import com.machinera.mhera.energy.graph.EnergyGraph;
import com.machinera.mhera.energy.graph.EnergyGraph.*;
import com.machinera.mhera.equipment.MeterSampling;
import com.machinera.mhera.industrial.CableShock;
import com.machinera.mhera.platform.CapabilityFacade.Face;
import com.machinera.mhera.world.CableColors;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;

/** Loaded-world FE routing shared by Forge and NeoForge. */
public final class FeNetwork {
    private static final Map<ServerLevel, FeNetwork> WORLDS = new IdentityHashMap<>();

    private final ServerLevel level;
    private final Map<BlockPos, WorldPowerPort> machines = new LinkedHashMap<>();
    private final Long2ObjectOpenHashMap<Conductor> cables = new Long2ObjectOpenHashMap<>();
    private final Map<BlockPos, Long> detectors = new HashMap<>();
    private final Map<Key, List<CachedRoute>> paths = new HashMap<>();
    // One alternate per source, replaced when the set of blocked exits changes.
    private final Map<Key, Detour> detours = new HashMap<>();
    private final Set<BlockPos> external = new LinkedHashSet<>();
    private EnergyGraph graph = new EnergyGraph();
    private boolean dirty = true;
    private long rebuilds;
    private long searches;
    private final Map<BlockPos, Long> failedUntil = new HashMap<>();

    /** Cumulative values for profiling a loaded level without retaining past routes. */
    public record Statistics(
            long rebuilds, long searches, int endpoints, int segments, int cachedSources) {}

    /** Takes a read-only snapshot of routing counters on the server thread. */
    public Statistics statistics() {
        return new Statistics(rebuilds, searches, machines.size(), cables.size(), paths.size());
    }

    private int exchange(BlockPos where, Direction face, boolean input, int limit) {
        if (failedUntil.getOrDefault(where, Long.MIN_VALUE) > level.getGameTime()) return 0;
        try {
            return NativeEnergy.exchange(level, where, face, input, limit);
        } catch (RuntimeException error) {
            // Never retry an invalid external transfer in this tick or invent a refund.
            failedUntil.put(where, level.getGameTime() + 100);
            com.mojang.logging.LogUtils.getLogger()
                    .error("Suspending external FE port at {} for 100 ticks", where, error);
            return 0;
        }
    }

    private FeNetwork(ServerLevel level) {
        this.level = level;
    }

    /** Returns the routing state for one level. */
    public static FeNetwork of(ServerLevel level) {
        return WORLDS.computeIfAbsent(level, FeNetwork::new);
    }

    /** Removes every transient entry when its world closes. */
    public static void unload(ServerLevel level) {
        WORLDS.remove(level);
        FeTransfer.clear(level);
    }

    /** Adds or refreshes a loaded port. */
    public void attach(WorldPowerPort port) {
        if (!port.conducts()) machines.put(port.getBlockPos().immutable(), port);
        dirty = true;
    }

    /** Removal never detaches a replacement installed at the same position. */
    public void detach(WorldPowerPort port) {
        machines.remove(port.getBlockPos(), port);
        dirty = true;
    }

    /** Invalidates connectivity without refreshing tick allowances. */
    public void invalidate() {
        dirty = true;
    }

    /** Whether a detector carried real power in its latest sample window. */
    public boolean active(BlockPos pos, int interval) {
        Long last = detectors.get(pos);
        return last != null && level.getGameTime() - last <= interval;
    }

    private static Position key(BlockPos p) {
        return new Position(p.getX(), p.getY(), p.getZ());
    }

    private static BlockPos pos(Position p) {
        return new BlockPos(p.x(), p.y(), p.z());
    }

    private static Direction side(BlockPos a, BlockPos b) {
        for (var d : Direction.values()) if (a.relative(d).equals(b)) return d;
        throw new IllegalStateException("Non-adjacent FE connection");
    }

    private static long packed(Position p) {
        return BlockPos.asLong(p.x(), p.y(), p.z());
    }

    // Share one immutable description across all routes using the same physical cable.
    // Flow and reservations belong to the transaction ledger, never to the route.
    private record Conductor(BlockPos pos, long rating, long safe, boolean detector) {
        static Conductor of(BlockPos pos, PowerCable cable) {
            String path = cable.cablePath();
            return new Conductor(
                    pos.immutable(),
                    PowerGrid.cableRating(path),
                    PowerGrid.safeCurrent(path),
                    path.contains("detector"));
        }

        long remaining(FeTransfer.Ledger ledger) {
            return rating - ledger.flow.getOrDefault(pos, 0L);
        }
    }

    private Ports machinePorts(WorldPowerPort port) {
        var input = EnumSet.noneOf(Face.class);
        var output = EnumSet.noneOf(Face.class);
        for (var side : Direction.values()) {
            var face = Face.valueOf(side.name());
            if (FeTransfer.allowed(port, side, true)) input.add(face);
            if (FeTransfer.allowed(port, side, false)) output.add(face);
        }
        return new Ports(input, output, false);
    }

    private void rebuild(BlockPos entry) {
        rebuilds++;
        paths.clear();
        detours.clear();
        cables.clear();
        external.clear();
        graph = new EnergyGraph();
        machines.entrySet()
                .removeIf(
                        e ->
                                e.getValue().isRemoved()
                                        || !level.hasChunkAt(e.getKey())
                                        || level.getBlockEntity(e.getKey()) != e.getValue());
        var seen = new HashSet<BlockPos>();
        var queue = new ArrayDeque<BlockPos>();
        if (entry != null) queue.add(entry);
        for (var e : machines.entrySet()) {
            if (!level.hasChunkAt(e.getKey()) || e.getValue().isRemoved()) continue;
            graph.put(key(e.getKey()), machinePorts(e.getValue()));
            for (var d : Direction.values()) queue.add(e.getKey().relative(d));
        }
        while (!queue.isEmpty()) {
            var at = queue.removeFirst();
            if (!seen.add(at) || !level.hasChunkAt(at) || machines.containsKey(at)) continue;
            var state = level.getBlockState(at);
            if (state.getBlock() instanceof PowerCable cable) {
                if (!cable.conducts(state)) continue;
                var open = EnumSet.allOf(Face.class);
                for (var d : Direction.values()) {
                    if (!CableSides.open(level, at, d)) open.remove(Face.valueOf(d.name()));
                    else queue.addLast(at.relative(d));
                }
                cables.put(at.asLong(), Conductor.of(at, cable));
                graph.put(key(at), new Ports(open, open, true, CableColors.color(state)));
            } else if (level.getBlockEntity(at) instanceof WorldPowerPort port) {
                if (!port.isRemoved() && !port.conducts()) {
                    // A capability may be queried after placement, before the first machine tick.
                    machines.put(at.immutable(), port);
                    graph.put(key(at), machinePorts(port));
                }
            } else if (!state.isAir()) {
                var open = EnumSet.noneOf(Face.class);
                for (var face : Direction.values())
                    if (NativeEnergy.connected(level, at, face))
                        open.add(Face.valueOf(face.name()));
                if (!open.isEmpty()) {
                    external.add(at);
                    graph.put(key(at), new Ports(open, open, false));
                }
            }
        }
        dirty = false;
    }

    private record Key(Position start, boolean reverse) {}

    private record CachedRoute(
            BlockPos sink, Direction sourceFace, Direction sinkFace, Conductor[] conductors) {}

    private record Detour(Set<Conductor> blocked, List<CachedRoute> routes) {}

    private List<CachedRoute> compileRoutes(BlockPos from, List<Route> routes) {
        if (routes.isEmpty()) return List.of();
        var result = new ArrayList<CachedRoute>(routes.size());
        for (var route : routes) {
            var dest = pos(route.sink());
            var path = new Conductor[route.conductors().size()];
            for (int i = 0; i < path.length; i++) {
                path[i] = cables.get(packed(route.conductors().get(i)));
            }
            BlockPos first = path.length == 0 ? dest : path[0].pos();
            BlockPos last = path.length == 0 ? from : path[path.length - 1].pos();
            // A cable entry includes itself in the path. Its caller supplies the face per request.
            Direction sourceFace = from.equals(first) ? null : side(from, first);
            result.add(new CachedRoute(dest, sourceFace, side(dest, last), path));
        }
        return result;
    }

    private static boolean usable(List<CachedRoute> routes, FeTransfer.Ledger ledger) {
        if (ledger.flow.isEmpty()) return true;
        for (var route : routes)
            for (var part : route.conductors()) if (part.remaining(ledger) <= 0) return false;
        return true;
    }

    private List<CachedRoute> routes(BlockPos from, boolean reverse, FeTransfer.Ledger ledger) {
        if (dirty) rebuild(null);
        var key = new Key(key(from), reverse);
        var direct =
                paths.computeIfAbsent(
                        key,
                        k -> {
                            searches++;
                            return compileRoutes(from, graph.routes(k.start, k.reverse, p -> true));
                        });
        if (usable(direct, ledger)) return direct;
        var last = detours.get(key);
        // Reusing an empty result is safe only while every blocked frontier is still saturated.
        // The same check works after a nested transaction has rolled its ledger back.
        if (last != null
                && last.blocked.stream().allMatch(p -> p.remaining(ledger) <= 0)
                && usable(last.routes, ledger)) return last.routes;
        searches++;
        var blocked = new HashSet<Conductor>();
        var result =
                compileRoutes(
                        from,
                        graph.routes(
                                key.start,
                                reverse,
                                p -> {
                                    var part = cables.get(packed(p));
                                    if (part.remaining(ledger) > 0) return true;
                                    blocked.add(part);
                                    return false;
                                }));
        detours.put(key, new Detour(Set.copyOf(blocked), result));
        return result;
    }

    private boolean live(WorldPowerPort port) {
        return port != null
                && !port.isRemoved()
                && level.hasChunkAt(port.getBlockPos())
                && level.getBlockEntity(port.getBlockPos()) == port
                && (port.passiveNetworkNode() || port.ranThisTick(level));
    }

    /** Performs one fair, lossless settlement and finalizes conductor effects. */
    public void settle() {
        var l = FeTransfer.ledger(level);
        if (l.busy || !l.changes.isEmpty()) return;
        l.busy = true;
        try {
            // Re-probe direct neighbors when a third-party port appears or disappears silently.
            if (!dirty && !machines.isEmpty() && Math.floorMod(level.getGameTime(), 20) == 0) {
                for (var position : machines.keySet()) {
                    if (!level.hasChunkAt(position)) continue;
                    for (var face : Direction.values()) {
                        var adjacent = position.relative(face);
                        if (machines.containsKey(adjacent) || !level.hasChunkAt(adjacent)) continue;
                        var state = level.getBlockState(adjacent);
                        if (state.getBlock() instanceof PowerCable) continue;
                        if (external.contains(adjacent)
                                != (!state.isAir()
                                        && NativeEnergy.connected(level, adjacent, null))) {
                            dirty = true;
                            break;
                        }
                    }
                    if (dirty) break;
                }
            }
            if (dirty) rebuild(null);
            failedUntil.values().removeIf(t -> t <= level.getGameTime());
            var sources = new ArrayList<>(machines.values());
            if (!sources.isEmpty())
                Collections.rotate(
                        sources, (int) Math.floorMod(level.getGameTime(), sources.size()));
            for (var port : sources) {
                if (live(port) && port.source() && port.offer() >= 1) {
                    distribute(
                            port.getBlockPos(), null, false, Long.MAX_VALUE, false, false, false);
                }
            }
            for (var port : sources) {
                if (live(port) && !port.energyPorts().inputs().isEmpty() && !external.isEmpty())
                    distribute(port.getBlockPos(), null, true, Long.MAX_VALUE, false, false, true);
            }
            CableShock shocks = new CableShock();
            detectors.values().removeIf(t -> level.getGameTime() - t > 64);
            l.flow.forEach(
                    (where, flow) -> {
                        var part = cables.get(where.asLong());
                        // A transfer can invalidate the graph, or a subsequent rebuild can
                        // exclude a cable which already carried power earlier this tick.
                        if (dirty || part == null) {
                            if (!level.hasChunkAt(where)
                                    || !(level.getBlockState(where).getBlock()
                                            instanceof PowerCable cable)) return;
                            part = Conductor.of(where, cable);
                        }
                        if (flow > part.safe()) shocks.record(where, flow - part.safe());
                        if (part.detector()) detectors.put(where, level.getGameTime());
                    });
            shocks.apply(level);
        } finally {
            l.busy = false;
        }
    }

    long cableTransfer(
            BlockPos from,
            Direction face,
            boolean input,
            int amount,
            boolean simulate,
            boolean deferred) {
        if (!CableSides.open(level, from, face)) return 0;
        if (dirty || !cables.containsKey(from.asLong())) rebuild(from);
        var l = FeTransfer.ledger(level);
        var before = simulate ? l.copy() : null;
        try {
            return distribute(from, face, !input, amount, deferred || simulate, true, false);
        } finally {
            if (simulate) l.restore(before);
        }
    }

    private long distribute(
            BlockPos from,
            Direction caller,
            boolean reverse,
            long amount,
            boolean deferred,
            boolean cable,
            boolean externalOnly) {
        var ledger = FeTransfer.ledger(level);
        WorldPowerPort local = cable ? null : machines.get(from);
        if (!cable && local == null) return 0;
        if (local != null)
            amount = Math.min(amount, FeTransfer.limit(ledger, local, null, reverse, amount));
        long left = amount;
        int rounds = 0;
        while (left > 0) {
            if (local != null && FeTransfer.limit(ledger, local, null, reverse, left) == 0) break;
            var candidates = new ArrayList<CachedRoute>();
            var owners = Collections.newSetFromMap(new IdentityHashMap<Object, Boolean>());
            for (var route : routes(from, reverse, ledger)) {
                BlockPos dest = route.sink();
                var remote = machines.get(dest);
                if (!level.hasChunkAt(dest) || caller != null && dest.equals(from.relative(caller)))
                    continue;
                if (remote == null) {
                    if (!external.contains(dest) || (deferred && !NativeEnergy.transactional()))
                        continue;
                } else {
                    if (externalOnly || remote.isRemoved() || !cable && !live(remote)) continue;
                    var owner = remote.energyOwner();
                    if (owner == null
                            || local != null && local.energyOwner() == owner
                            || owners.contains(owner)) continue;
                    if (local instanceof WorldPowerStorage
                            && remote instanceof WorldPowerStorage
                            && remote.source()
                            && local.source()
                            && !reverse
                            && !cable
                            && routes(dest, false, ledger).stream()
                                    .anyMatch(r -> r.sink().equals(from))) continue;
                }
                if (local != null) {
                    if (FeTransfer.limit(ledger, local, route.sourceFace(), reverse, left) == 0)
                        continue;
                }
                if (remote != null) {
                    if (FeTransfer.limit(ledger, remote, route.sinkFace(), !reverse, left) == 0)
                        continue;
                    owners.add(remote.energyOwner());
                }
                candidates.add(route);
            }
            if (candidates.isEmpty()) break;
            Collections.rotate(
                    candidates, (int) Math.floorMod(level.getGameTime(), candidates.size()));
            long previous = left;
            int count = candidates.size();
            for (var route : candidates) {
                long share = left / count + (left % count == 0 ? 0 : 1);
                count--;
                if (share == 0) break;
                var path = route.conductors();
                var dest = route.sink();
                WorldPowerPort remote = machines.get(dest);
                Direction a = cable ? caller : route.sourceFace();
                Direction b = route.sinkFace();
                for (var p : path) share = Math.min(share, p.remaining(ledger));
                if (local != null) share = FeTransfer.limit(ledger, local, a, reverse, share);
                if (share <= 0) continue;
                long accepted =
                        remote == null
                                ? exchange(
                                        dest, b, !reverse, (int) Math.min(Integer.MAX_VALUE, share))
                                : FeTransfer.move(ledger, remote, b, !reverse, share, deferred);
                if (accepted <= 0) continue;
                if (local != null
                        && FeTransfer.move(ledger, local, a, reverse, accepted, deferred)
                                != accepted)
                    throw new IllegalStateException("FE owner failed to settle at " + from);
                left -= accepted;
                for (var p : path) ledger.flow.merge(p.pos(), accepted, Long::sum);
                if (MeterSampling.watching(level)) {
                    Runnable record =
                            () -> {
                                MeterSampling.transfer(
                                        level,
                                        reverse ? dest : from,
                                        reverse ? from : dest,
                                        accepted,
                                        accepted,
                                        accepted);
                                for (var p : path)
                                    MeterSampling.conductor(level, p.pos(), accepted, accepted);
                            };
                    if (deferred) ledger.changes.add(record);
                    else record.run();
                }
                if (dirty) return amount - left;
            }
            if (left == previous || ++rounds > cables.size() + candidates.size() + 1) break;
        }
        return amount - left;
    }
}
