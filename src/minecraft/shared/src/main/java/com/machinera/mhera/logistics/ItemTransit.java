package com.machinera.mhera.logistics;

import com.machinera.mhera.logistics.ItemPipeRouter.Cache;
import com.machinera.mhera.logistics.ItemPipeRouter.Path;
import com.machinera.mhera.logistics.ItemPipeRouter.Plan;
import com.machinera.mhera.logistics.ItemPipeRouter.Port;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;

/** A bounded set of independent parcels. Only committed entries consume an input turn. */
final class ItemTransit {
    static final int LIMIT = 32;
    private final TransportNode node;

    record Visual(ItemStack stack, Direction from, Direction to, long start) {}

    final List<Visual> visuals = new ArrayList<>();
    final List<Parcel> items = new ArrayList<>();
    private final Set<BlockPos> tracked = new HashSet<>();
    Cache cache;
    int turn;
    private long intakeAt = Long.MIN_VALUE;
    private int intake;
    private long nextPull;
    private int failures;
    private int pullCursor;

    // Stacks are owned by one immutable parcel and never mutated in place (including rollback).
    record Parcel(
            ItemStack stack,
            Port home,
            int color,
            Path route,
            int at,
            Direction from,
            long entered,
            long retry,
            int serial) {
        BlockPos destination() {
            return route == null ? null : route.end().pos();
        }

        Direction to() {
            return route == null ? null : route.direction(at);
        }

        Parcel rerouted(Path path, long now) {
            return new Parcel(
                    stack,
                    home,
                    color,
                    path,
                    0,
                    from,
                    entered,
                    path == null ? now + 8 : now,
                    serial);
        }
    }

    ItemTransit(TransportNode node) {
        this.node = node;
    }

    record Snapshot(List<Parcel> parcels, long intakeAt, int intake, int turn) {}

    Snapshot snapshot() {
        return new Snapshot(List.copyOf(items), intakeAt, intake, turn);
    }

    void restore(Snapshot snapshot) {
        items.clear();
        items.addAll(snapshot.parcels);
        intakeAt = snapshot.intakeAt;
        intake = snapshot.intake;
        turn = snapshot.turn;
        refresh();
    }

    void unregister(ServerLevel level) {
        for (var target : tracked) ItemPipeRouter.track(level, node.getBlockPos(), target, false);
        tracked.clear();
        cache = null;
    }

    private void refresh() {
        if (node.getLevel() instanceof ServerLevel level) {
            tracked.removeIf(
                    target -> {
                        for (var parcel : items)
                            if (target.equals(parcel.destination())) return false;
                        ItemPipeRouter.track(level, node.getBlockPos(), target, false);
                        return true;
                    });
            for (var parcel : items) {
                var dest = parcel.destination();
                if (dest != null && tracked.add(dest))
                    ItemPipeRouter.track(level, node.getBlockPos(), dest, true);
            }
        }
        Parcel first = items.isEmpty() ? null : items.get(0);
        node.cargo = first == null ? ItemStack.EMPTY : first.stack;
        node.cargoFrom = first == null ? null : first.from;
        node.cargoTo = first == null ? null : first.to();
        node.cargoStalled = first != null && first.route == null;
        node.externalIntakeFace =
                first != null
                                && first.home != null
                                && first.home
                                        .pos()
                                        .relative(first.home.face())
                                        .equals(node.getBlockPos())
                        ? first.home.side()
                        : null;
    }

    private void changed() {
        refresh();
        node.pendingItemVisualSync = true;
        node.setChanged();
    }

    private int budget(long time) {
        return items.size() >= LIMIT ? 0 : node.spec.rate() - (intakeAt == time ? intake : 0);
    }

    private void receive(Parcel parcel, long time) {
        if (intakeAt != time) {
            intakeAt = time;
            intake = 0;
        }
        intake += parcel.stack.getCount();
        items.add(parcel);
        changed();
    }

    private static ItemStack count(ItemStack stack, int n) {
        var copy = stack.copy();
        copy.setCount(n);
        return copy;
    }

    Plan preview(ServerLevel level, Direction side, ItemStack stack, long time) {
        int n = Math.min(Math.min(stack.getCount(), stack.getMaxStackSize()), budget(time));
        if (n <= 0 || !node.permitsInbound(side)) return null;
        int color = node.settings.select(stack);
        return ItemPipeRouter.plan(
                level, node, count(stack, n), Port.at(node.getBlockPos(), side), color, null);
    }

    int insert(ServerLevel level, Direction side, ItemStack stack, boolean simulate, long time) {
        var plan = preview(level, side, stack, time);
        if (plan == null) return 0;
        if (!simulate) dispatch(side, count(stack, plan.amount()), plan, time);
        return plan.amount();
    }

    void dispatch(Direction side, ItemStack taken, Plan plan, long time) {
        turn++;
        receive(
                new Parcel(
                        taken,
                        Port.at(node.getBlockPos(), side),
                        plan.color(),
                        plan.route(),
                        0,
                        side,
                        time,
                        0,
                        ++node.cargoSeq),
                time);
    }

    private boolean pull(ServerLevel level, Direction side, long time) {
        var port = Port.at(node.getBlockPos(), side);
        if (!level.hasChunkAt(port.pos())) return false;
        var source = level.getBlockEntity(port.pos());
        if (TransportNode.isPipe(source) || !TransportNode.machineOutput(source, port.face()))
            return false;
        int slots = TransportPlatform.slots(level, port.pos(), port.face());
        for (int slot = 0; slot < slots; slot++) {
            var preview =
                    TransportPlatform.pull(
                            level, port.pos(), port.face(), slot, budget(time), true);
            if (preview.isEmpty()) continue;
            Plan plan = preview(level, side, preview, time);
            if (plan == null) continue;
            var taken =
                    TransportPlatform.pull(
                            level, port.pos(), port.face(), slot, plan.amount(), false);
            if (taken.isEmpty()) continue;
            if (!TransportPlatform.sameItem(taken, preview)) {
                // A non-standard handler changed its offer between simulation and execution.
                receive(
                        new Parcel(
                                taken,
                                port,
                                node.settings.select(taken),
                                null,
                                0,
                                side,
                                time,
                                0,
                                ++node.cargoSeq),
                        time);
            } else dispatch(side, taken, plan, time);
            return true;
        }
        return false;
    }

    void tick(ServerLevel level, long time) {
        if (node.settings.updateSignal(level, node))
            TransportBlock.refreshConnections(level, node.getBlockPos());
        if (items.isEmpty() && !node.cargo.isEmpty()) {
            var side = node.externalIntakeFace;
            items.add(
                    new Parcel(
                            node.cargo,
                            side == null ? null : Port.at(node.getBlockPos(), side),
                            node.settings.color,
                            null,
                            0,
                            side,
                            Long.MIN_VALUE,
                            0,
                            ++node.cargoSeq));
        }
        int remaining = node.spec.rate();
        for (int i = 0; i < items.size(); ) {
            var parcel = items.get(i);
            if (parcel.retry > time || parcel.entered == time) {
                i++;
                continue;
            }
            if (parcel.route == null) {
                reroute(level, i, parcel, time);
                i++;
                continue;
            }
            if (parcel.entered != Long.MIN_VALUE
                    && time - parcel.entered < node.spec.travelTicks()) {
                i++;
                continue;
            }
            int batch = parcel.stack.getCount();
            if (batch > remaining) {
                i++;
                continue;
            }
            if (advance(level, i, parcel, time)) remaining -= batch;
            else {
                // A partial delivery leaves only the rejected part in this segment.
                remaining -= batch - items.get(i).stack.getCount();
                i++;
            }
        }
        if (node.extractionNozzles != 0 && budget(time) > 0 && time >= nextPull) {
            boolean moved = false;
            for (int i = 0; i < TransportNode.SIDES.length; i++) {
                var side =
                        TransportNode.SIDES[
                                Math.floorMod(pullCursor + i, TransportNode.SIDES.length)];
                if (node.nozzle(side) == TransportNode.Nozzle.EXTRACTION
                        && node.open(side)
                        && pull(level, side, time)) {
                    pullCursor = (side.ordinal() + 1) % TransportNode.SIDES.length;
                    moved = true;
                    break;
                }
            }
            failures = moved ? 0 : Math.min(4, failures + 1);
            nextPull = time + (1 << failures);
        }
        node.flushCommittedVisualSync();
    }

    private void reroute(ServerLevel level, int i, Parcel parcel, long time) {
        Plan next =
                ItemPipeRouter.plan(level, node, parcel.stack, parcel.home, parcel.color, parcel);
        if (next != null) {
            turn++;
            // Reserve only what fits. Keep the unsent remainder safely here for the next try.
            if (next.amount() < parcel.stack.getCount() && items.size() < LIMIT) {
                var remainder = count(parcel.stack, parcel.stack.getCount() - next.amount());
                items.add(
                        new Parcel(
                                remainder,
                                parcel.home,
                                parcel.color,
                                null,
                                0,
                                parcel.from,
                                time,
                                time + 1,
                                ++node.cargoSeq));
                parcel =
                        new Parcel(
                                count(parcel.stack, next.amount()),
                                parcel.home,
                                parcel.color,
                                null,
                                0,
                                parcel.from,
                                parcel.entered,
                                0,
                                parcel.serial);
            }
        }
        items.set(i, parcel.rerouted(next == null ? null : next.route(), time));
        if (next != null || parcel.route != null) changed();
    }

    private boolean advance(ServerLevel level, int i, Parcel parcel, long time) {
        var route = parcel.route;
        var side = parcel.to();
        if (parcel.at + 1 < route.pipes().size()) {
            var next = ItemPipeRouter.pipe(level, route.pipes().get(parcel.at + 1));
            if (next != null && node.linksTo(side, next) && next.settings.matches(parcel.color)) {
                if (next.transit.budget(time) < parcel.stack.getCount()) return false;
                next.transit.receive(
                        new Parcel(
                                parcel.stack,
                                parcel.home,
                                parcel.color,
                                route,
                                parcel.at + 1,
                                side.getOpposite(),
                                time,
                                0,
                                ++next.cargoSeq),
                        time);
                items.remove(i);
                changed();
                return true;
            }
        } else if (ItemPipeRouter.ready(level, node, route.end(), route.returning())) {
            int sent =
                    TransportPlatform.offerItem(
                            level, route.end().pos(), route.end().face(), parcel.stack);
            if (sent >= parcel.stack.getCount()) {
                items.remove(i);
                changed();
                return true;
            }
            if (sent > 0)
                parcel =
                        new Parcel(
                                count(parcel.stack, parcel.stack.getCount() - sent),
                                parcel.home,
                                parcel.color,
                                route,
                                parcel.at,
                                parcel.from,
                                parcel.entered,
                                0,
                                parcel.serial);
        }
        cache = null;
        reroute(level, i, parcel, time);
        return false;
    }

    ItemStack extract(Direction side, int amount, boolean simulate) {
        if (items.isEmpty() || amount <= 0 || !node.permitsOutbound(side)) return ItemStack.EMPTY;
        var first = items.get(0);
        if (first.route == null
                || first.at + 1 != first.route.pipes().size()
                || first.to() != side
                || node.getLevel() == null
                || (first.entered != Long.MIN_VALUE
                        && node.getLevel().getGameTime() - first.entered < node.spec.travelTicks()))
            return ItemStack.EMPTY;
        int take = Math.min(amount, first.stack.getCount());
        if (!simulate) {
            if (take == first.stack.getCount()) items.remove(0);
            else
                items.set(
                        0,
                        new Parcel(
                                count(first.stack, first.stack.getCount() - take),
                                first.home,
                                first.color,
                                first.route,
                                first.at,
                                first.from,
                                first.entered,
                                0,
                                first.serial));
            changed();
        }
        return count(first.stack, take);
    }
}
