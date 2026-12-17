package com.machinera.mhera.logistics;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;

/**
 * Routes one tick of a connected set of loaded fluid pipes. All reservations are world-thread
 * local.
 */
final class LiquidNetwork {
    private LiquidNetwork() {}

    private record Link(TransportNode pipe, Direction side) {}

    private record End(BlockPos pos, Direction side, TransportNode tank) {}

    private record Ports(List<Link> links, List<End> ends) {}

    static void tick(ServerLevel world, TransportNode first) {
        var nodes = new ArrayList<TransportNode>();
        var ports = new HashMap<TransportNode, Ports>();
        var kinds = new LinkedHashSet<FluidKey>();
        long tick = world.getGameTime();
        nodes.add(first);
        first.lastFluidTick = tick;
        for (int nodeIndex = 0; nodeIndex < nodes.size(); nodeIndex++) {
            TransportNode node = nodes.get(nodeIndex);
            var links = new ArrayList<Link>();
            var ends = new ArrayList<End>();
            int extractionBudget = node.spec.rate();
            for (int i = 0; i < TransportNode.SIDES.length; i++) {
                int index =
                        node.hasNozzles() ? Math.floorMod(tick + i, TransportNode.SIDES.length) : i;
                Direction side = TransportNode.SIDES[index];
                if (!node.open(side)) continue;
                var pos = node.getBlockPos().relative(side);
                if (!world.hasChunkAt(pos)) continue;
                var face = side.getOpposite();
                var other = world.getBlockEntity(pos);
                if (TransportNode.isPipe(other)) {
                    var next = (TransportNode) other;
                    if (!node.linksTo(side, next)) continue;
                    if (next.lastFluidTick != tick) {
                        nodes.add(next);
                        next.lastFluidTick = tick;
                    }
                    links.add(new Link(next, side));
                    continue;
                }
                var tank = other instanceof TransportNode n ? n : null;
                int legacyRate = node.pump(side);
                var nozzle = node.nozzle(side);
                if (legacyRate > 0 || nozzle == TransportNode.Nozzle.EXTRACTION) {
                    if (!TransportNode.fluidOutput(other, face)) continue;
                    // Pump covers have a fixed intake and fill this segment's buffer.
                    // Their outflow still competes for the physical segment's transfer rate.
                    int rate = legacyRate > 0 ? legacyRate : extractionBudget;
                    int drawn = pump(world, node, pos, side, face, tank, rate, tick);
                    if (drawn > 0) node.lastFluidInput = tick;
                    if (legacyRate == 0) extractionBudget -= drawn;
                } else if (TransportNode.fluidInput(other, face)
                        && (tank != null || TransportPlatform.hasFluidPort(world, pos, face))) {
                    ends.add(new End(pos, face, tank));
                }
            }
            if (node.liquid != null) kinds.add(node.liquid);
            ports.put(node, new Ports(links, ends));
        }
        for (FluidKey key : kinds) route(world, nodes, ports, key, tick);
        for (var node : nodes) node.syncFluidVisualIfNeeded();
    }

    private static int pump(
            ServerLevel world,
            TransportNode node,
            BlockPos pos,
            Direction pipeSide,
            Direction face,
            TransportNode tank,
            int rate,
            long tick) {
        int room = Math.min(rate, node.spec.capacity() - node.amount);
        if (room <= 0) return 0;
        if (tank != null) {
            FluidKey key = tank.liquid;
            if (key == null) return 0;
            int amount = node.fillInternal(null, key, room, true, false);
            int drawn =
                    node.fillInternal(
                            null, key, tank.drain(face, key, amount, false), false, false);
            if (drawn > 0) {
                node.noteFluidFaceFlow(pipeSide, FluidFlowTracker.IN, tick, drawn);
                tank.syncFluidVisualIfNeeded();
            }
            return drawn;
        }
        var liquid = TransportPlatform.takeFluid(world, pos, face, node.liquid, room);
        int drawn =
                liquid == null
                        ? 0
                        : node.fillInternal(null, liquid.key(), liquid.amount(), false, false);
        if (drawn > 0) node.noteFluidFaceFlow(pipeSide, FluidFlowTracker.IN, tick, drawn);
        return drawn;
    }

    record Batch(FluidKey key, int amount) {}

    private static int deliver(
            ServerLevel world, End end, FluidKey key, int amount, boolean simulate) {
        if (end.tank != null) {
            int sent = end.tank.fill(end.side, key, amount, simulate);
            if (!simulate && sent > 0) end.tank.syncFluidVisualIfNeeded();
            return sent;
        }
        return TransportPlatform.offerFluid(world, end.pos, end.side, key, amount, simulate);
    }

    private static boolean compatible(TransportNode pipe, FluidKey key) {
        return pipe.liquid == null || pipe.liquid.equals(key);
    }

    private record Outlet(End end, Link link, int limit, int weight) {}

    private static final class Demand {
        final List<Outlet> outputs = new ArrayList<>();
        int weight;
        long limit;

        void add(Outlet outlet) {
            outputs.add(outlet);
            weight += outlet.weight;
            limit += outlet.limit;
        }
    }

    /**
     * Propagate demand up a shortest-path tree rooted at recent inlets. A nearby accepting tank
     * competes with downstream outlets on equal terms. The second distance map lets residual liquid
     * leave dead ends after a valve closes or a supply stops.
     */
    private static void route(
            ServerLevel world,
            List<TransportNode> nodes,
            Map<TransportNode, Ports> ports,
            FluidKey key,
            long tick) {
        var demand = new HashMap<TransportNode, Demand>();
        var nearest = new HashMap<TransportNode, Integer>();
        var sinks = new ArrayDeque<TransportNode>();
        var parent = new HashMap<TransportNode, TransportNode>();
        var order = new ArrayList<TransportNode>();
        var available = new HashMap<TransportNode, Integer>();
        var intake = new HashMap<TransportNode, Integer>();
        for (var pipe : nodes) {
            if (!compatible(pipe, key)) continue;
            int rate = pipe.spec.rate();
            // Freeze this tick's supply before any internal transfers, even around a loop.
            available.put(pipe, Math.min(rate, pipe.amount));
            intake.put(pipe, rate);
            var branch = new Demand();
            demand.put(pipe, branch);
            for (var end : ports.get(pipe).ends) {
                int limit = deliver(world, end, key, rate, true);
                if (limit > 0) branch.add(new Outlet(end, null, Math.min(rate, limit), 1));
            }
            if (branch.weight > 0) {
                nearest.put(pipe, 0);
                sinks.add(pipe);
            }
            if (pipe.lastFluidInput != Long.MIN_VALUE && tick - pipe.lastFluidInput <= 40) {
                order.add(pipe);
                parent.put(pipe, pipe);
            }
        }
        while (!sinks.isEmpty()) {
            var pipe = sinks.remove();
            for (var link : ports.get(pipe).links) {
                if (demand.containsKey(link.pipe)
                        && nearest.putIfAbsent(link.pipe, nearest.get(pipe) + 1) == null)
                    sinks.add(link.pipe);
            }
        }
        for (int i = 0; i < order.size(); i++) {
            var pipe = order.get(i);
            for (var link : ports.get(pipe).links) {
                if (demand.containsKey(link.pipe) && parent.putIfAbsent(link.pipe, pipe) == null)
                    order.add(link.pipe);
            }
        }
        // Work backwards so outgoing liquid frees space before a branch is refilled.
        for (int i = order.size() - 1; i >= 0; i--) {
            var pipe = order.get(i);
            var child = demand.get(pipe);
            var upstream = parent.get(pipe);
            if (upstream == pipe || child.weight == 0) continue;
            for (var edge : ports.get(upstream).links)
                if (edge.pipe == pipe) {
                    demand.get(upstream)
                            .add(
                                    new Outlet(
                                            null,
                                            edge,
                                            (int) Math.min(pipe.spec.rate(), child.limit),
                                            child.weight));
                    break;
                }
        }
        java.util.Collections.reverse(order);
        for (var pipe : nodes)
            if (!parent.containsKey(pipe) && demand.containsKey(pipe)) order.add(pipe);
        for (var pipe : order) {
            int budget = available.get(pipe);
            if (budget <= 0 || !key.equals(pipe.liquid)) continue;
            var outputs = demand.get(pipe).outputs;
            boolean stagnant = !nearest.containsKey(pipe);
            if (outputs.isEmpty()) {
                for (var edge : ports.get(pipe).links) {
                    var other = edge.pipe;
                    if (!demand.containsKey(other)) continue;
                    int limit;
                    if (stagnant) {
                        long delta =
                                (long) pipe.amount * other.spec.capacity()
                                        - (long) other.amount * pipe.spec.capacity();
                        if (delta <= 0) continue;
                        limit =
                                (int)
                                        Math.min(
                                                budget,
                                                delta
                                                        / ((long) pipe.spec.capacity()
                                                                + other.spec.capacity()));
                    } else {
                        if (nearest.getOrDefault(other, Integer.MAX_VALUE) >= nearest.get(pipe))
                            continue;
                        limit = other.spec.rate();
                    }
                    if (limit > 0) outputs.add(new Outlet(null, edge, limit, 1));
                }
            }
            int[] limits = new int[outputs.size()];
            int[] weights = new int[outputs.size()];
            for (int i = 0; i < outputs.size(); i++) {
                var outlet = outputs.get(i);
                weights[i] = outlet.weight;
                limits[i] = outlet.limit;
                if (outlet.link != null) {
                    var target = outlet.link.pipe;
                    limits[i] =
                            Math.min(
                                    limits[i],
                                    Math.min(
                                            intake.get(target),
                                            target.spec.capacity() - target.amount));
                }
            }
            // A target may have accepted from another face since simulation. Redistribute any
            // shortfall immediately, with at most one retry per rejected physical face.
            for (int pass = 0; pass < outputs.size() && budget > 0; pass++) {
                var shares = FluidAllocation.split(budget, limits, weights, tick);
                boolean rejected = false;
                for (int i = 0; i < outputs.size(); i++) {
                    if (shares[i] == 0) continue;
                    var out = outputs.get(i);
                    int sent;
                    if (out.end != null) {
                        sent = deliver(world, out.end, key, shares[i], false);
                        if (sent > 0)
                            pipe.noteFluidFaceFlow(
                                    out.end.side.getOpposite(), FluidFlowTracker.OUT, tick, sent);
                    } else {
                        var edge = out.link;
                        sent =
                                edge.pipe.fillInternal(
                                        edge.side.getOpposite(), key, shares[i], false, false);
                        intake.put(edge.pipe, intake.get(edge.pipe) - sent);
                        if (sent > 0 && (!stagnant || sent >= 2)) {
                            pipe.noteFluidFaceFlow(edge.side, FluidFlowTracker.OUT, tick, sent);
                            edge.pipe.noteFluidFaceFlow(
                                    edge.side.getOpposite(), FluidFlowTracker.IN, tick, sent);
                        }
                    }
                    pipe.debit(sent);
                    budget -= sent;
                    limits[i] -= sent;
                    if (sent < shares[i]) {
                        limits[i] = 0;
                        rejected = true;
                    }
                }
                if (!rejected) break;
            }
        }
    }
}
