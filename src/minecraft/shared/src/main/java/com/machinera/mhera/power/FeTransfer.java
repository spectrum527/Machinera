package com.machinera.mhera.power;

import com.machinera.mhera.access.MachineAccess;
import com.machinera.mhera.content.PowerGrid;
import com.machinera.mhera.platform.CapabilityFacade.Face;
import com.machinera.mhera.world.MachineAutomation;
import it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap;
import java.util.*;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;

/** Shared device/face allowances. Only the server world thread may transfer power. */
public final class FeTransfer {
    private FeTransfer() {}

    private static final Map<ServerLevel, Ledger> LEVELS = new IdentityHashMap<>();

    static final class Ledger {
        long tick = Long.MIN_VALUE;
        final Map<WorldPowerPort, Budget> budgets = new IdentityHashMap<>();
        // The same packed block position retains its allowance across a mid-tick route rebuild.
        // Snapshots copy these values, not a reference to mutable state on a cached route.
        final Long2LongOpenHashMap flow = new Long2LongOpenHashMap();
        // Throughput is shared by position. Only the flow since installation can energize
        // the current cable or cause a shock there.
        private Long2LongOpenHashMap beforeReplacement;
        final List<Runnable> changes = new ArrayList<>();
        boolean busy;

        long installedFlow(long id, long total) {
            return beforeReplacement == null ? total : total - beforeReplacement.get(id);
        }

        void apply() {
            var actions = List.copyOf(changes);
            changes.clear();
            for (var change : actions) change.run();
        }

        Ledger copy() {
            var result = new Ledger();
            result.tick = tick;
            budgets.forEach((k, v) -> result.budgets.put(k, v.copy()));
            result.flow.putAll(flow);
            result.changes.addAll(changes);
            return result;
        }

        void restore(Ledger other) {
            budgets.clear();
            budgets.putAll(other.budgets);
            flow.clear();
            flow.putAll(other.flow);
            // A real block replacement survives rollback, but the reservation it observed
            // may not. Never subtract more than the restored amount from subsequent flow.
            if (beforeReplacement != null) {
                for (var it = beforeReplacement.long2LongEntrySet().fastIterator();
                        it.hasNext(); ) {
                    var entry = it.next();
                    entry.setValue(Math.min(entry.getLongValue(), flow.get(entry.getLongKey())));
                }
            }
            changes.clear();
            changes.addAll(other.changes);
        }
    }

    static final class Budget {
        long input, output, pendingIn, pendingOut;
        final long[] faces = new long[12];

        Budget copy() {
            var b = new Budget();
            b.input = input;
            b.output = output;
            b.pendingIn = pendingIn;
            b.pendingOut = pendingOut;
            System.arraycopy(faces, 0, b.faces, 0, 12);
            return b;
        }
    }

    static Ledger ledger(ServerLevel level) {
        var l = LEVELS.computeIfAbsent(level, k -> new Ledger());
        if (l.tick != level.getGameTime()) {
            l.tick = level.getGameTime();
            l.budgets.clear();
            l.flow.clear();
            l.beforeReplacement = null;
            l.changes.clear();
        }
        return l;
    }

    static void cableChanged(ServerLevel level, long id) {
        var ledger = LEVELS.get(level);
        if (ledger == null || ledger.tick != level.getGameTime()) return;
        long used = ledger.flow.get(id);
        if (used == 0) return;
        if (ledger.beforeReplacement == null) ledger.beforeReplacement = new Long2LongOpenHashMap();
        ledger.beforeReplacement.put(id, used);
    }

    static void clear(ServerLevel level) {
        LEVELS.remove(level);
        NativeEnergy.clear(level);
    }

    static long stored(WorldPowerPort port) {
        var owner = port.energyOwner();
        if (!(port instanceof BlockEntity e) || !(e.getLevel() instanceof ServerLevel level))
            return owner.feStored();
        var b = ledger(level).budgets.get(owner);
        return b == null ? owner.feStored() : owner.feStored() - b.pendingOut + b.pendingIn;
    }

    /** Rechecks body identity, machine orientation, and independent FE permissions. */
    public static boolean allowed(WorldPowerPort port, Direction side, boolean input) {
        if (side == null
                || port.isRemoved()
                || !(port instanceof BlockEntity e)
                || !(e.getLevel() instanceof ServerLevel level)
                || !level.hasChunkAt(e.getBlockPos())
                || level.getBlockEntity(e.getBlockPos()) != e
                || !MachineAccess.permits(e, side, MachineAccess.Channel.ENERGY, input))
            return false;
        var ports = port.energyPorts();
        return (input ? ports.inputs() : ports.outputs()).contains(Face.valueOf(side.name()));
    }

    // A multiblock shares one balance and aggregate allowance. Each physical face still
    // has its own allowance, including parallel faces pointing in the same direction.
    private static long[] faceUsage(
            Ledger ledger, WorldPowerPort port, WorldPowerPort owner, Budget shared) {
        return port == owner
                ? shared.faces
                : ledger.budgets.computeIfAbsent(port, key -> new Budget()).faces;
    }

    static long limit(
            Ledger ledger, WorldPowerPort port, Direction side, boolean input, long request) {
        if (request <= 0 || port.isRemoved() || (side != null && !allowed(port, side, input)))
            return 0;
        var owner = port.energyOwner();
        if (owner == null || owner.isRemoved()) return 0;
        var b = ledger.budgets.computeIfAbsent(owner, k -> new Budget());
        long room = input ? owner.maxReceive() - b.input : owner.maxExtract() - b.output;
        if (side != null) {
            long used = faceUsage(ledger, port, owner, b)[side.ordinal() + (input ? 0 : 6)];
            room = Math.min(room, port.faceLimit(side, input) - used);
        }
        if (room <= 0) return 0;
        long pending = input ? b.pendingIn : b.pendingOut;
        long query = Math.min(request, room);
        long preview = Math.min(Long.MAX_VALUE - pending, query) + pending;
        long allowed = input ? owner.receiveFe(preview, true) : owner.extractFe(preview, true);
        if (!input && owner instanceof WorldPowerStorage)
            allowed = Math.min(allowed, Math.max(0, owner.feStored() - b.input));
        return Math.max(0, Math.min(query, allowed - pending));
    }

    static long move(
            Ledger ledger,
            WorldPowerPort port,
            Direction side,
            boolean input,
            long request,
            boolean deferred) {
        long n = limit(ledger, port, side, input, request);
        if (n == 0) return 0;
        var owner = port.energyOwner();
        var b = ledger.budgets.get(owner);
        long actual;
        if (deferred) {
            actual = n;
            if (input) b.pendingIn += n;
            else b.pendingOut += n;
            ledger.changes.add(
                    () -> {
                        var current = ledger.budgets.get(owner);
                        if (input) current.pendingIn -= n;
                        else current.pendingOut -= n;
                        long applied =
                                input ? owner.receiveFe(n, false) : owner.extractFe(n, false);
                        if (applied != n)
                            throw new IllegalStateException(
                                    "FE reservation changed at " + owner.getBlockPos());
                    });
        } else actual = input ? owner.receiveFe(n, false) : owner.extractFe(n, false);
        if (actual < 0 || actual > n)
            throw new IllegalStateException("Invalid FE response at " + owner.getBlockPos());
        if (input) b.input += actual;
        else b.output += actual;
        if (side != null)
            faceUsage(ledger, port, owner, b)[side.ordinal() + (input ? 0 : 6)] += actual;
        return actual;
    }

    // A disposable cell is an indivisible local fuel item, not a continuous external port.
    // A partly filled large buffer must fit the full cell. Small devices accept up to capacity.
    private static long consumeCell(Ledger ledger, WorldPowerPort port, ItemStack stack) {
        var owner = port.energyOwner();
        if (owner == null || owner.isRemoved() || owner.maxReceive() <= 0) return 0;
        var budget = ledger.budgets.computeIfAbsent(owner, key -> new Budget());
        if (budget.input != 0) return 0;
        long capacity = owner.feCapacity();
        long amount =
                (long)
                        com.machinera.mhera.content.PortableEquipment.SINGLE_USE_BATTERY
                                .disposableCharge(capacity - owner.feStored(), capacity, 1);
        if (amount == 0 || owner.receiveFe(amount, true) != amount) return 0;
        long stored = owner.receiveFe(amount, false);
        if (stored > 0) {
            stack.shrink(1);
            budget.input = stored;
        }
        return stored;
    }

    /** Charges a cell from a storage unit or a player standing on its charge pad. */
    public static long charge(BlockEntity machine, ItemStack stack, PowerGrid.Storage storage) {
        return storageItem(machine, stack, storage, false);
    }

    /** Discharges a cell into a storage unit, observing the shared per-tick input allowance. */
    public static long discharge(BlockEntity machine, ItemStack stack, PowerGrid.Storage storage) {
        return storageItem(machine, stack, storage, true);
    }

    // A compatible cell can use the UHV unit's stored reserve at its own rate. Count this
    // against the same ledger as ordinary items and cables so the allowances never add up.
    private static long storageItem(
            BlockEntity machine, ItemStack stack, PowerGrid.Storage spec, boolean input) {
        if (stack.isEmpty()) return 0;
        long rate = spec.itemRate(MachineAutomation.id(stack));
        if (rate == spec.rate())
            return input ? discharge(machine, stack, rate) : charge(machine, stack, rate);
        if (stack.getCount() != 1
                || machine.isRemoved()
                || !(machine instanceof WorldPowerPort port)
                || !(machine instanceof WorldPowerStorage storage)
                || !(machine.getLevel() instanceof ServerLevel level)) return 0;
        var ledger = ledger(level);
        if (ledger.busy || !ledger.changes.isEmpty()) return 0;
        ledger.busy = true;
        try {
            // Redstone can suppress output. Never forward FE which arrived this tick.
            if (!input && port.offer() < 1) return 0;
            var budget = ledger.budgets.computeIfAbsent(port.energyOwner(), k -> new Budget());
            long room =
                    input ? port.feCapacity() - port.feStored() : port.feStored() - budget.input;
            long limit = Math.min(room, rate - (input ? budget.input : budget.output));
            if (limit <= 0) return 0;
            long before = FeItems.stored(stack);
            long moved = input ? FeItems.discharge(stack, limit) : FeItems.charge(stack, limit);
            if (moved == 0) return 0;
            if (!storage.exchangeStoredEnergy(Math.toIntExact(input ? moved : -moved), false)) {
                EuItems.restoreEnergy(stack, before);
                return 0;
            }
            if (input) budget.input += moved;
            else budget.output += moved;
            return moved;
        } finally {
            ledger.busy = false;
        }
    }

    /** Supplies a machine from its discharge slot using the same input budget as external FE. */
    public static long discharge(BlockEntity machine, ItemStack stack, long limit) {
        if (!(machine instanceof WorldPowerPort port)
                || !(machine.getLevel() instanceof ServerLevel level)
                || stack.isEmpty()) return 0;
        var ledger = ledger(level);
        if (ledger.busy || !ledger.changes.isEmpty()) return 0;
        ledger.busy = true;
        try {
            if (limit > 0 && MachineAutomation.id(stack).equals("mhera:single_use_battery"))
                return consumeCell(ledger, port, stack);
            long requested = limit(ledger, port, null, true, limit);
            if (requested <= 0) return 0;
            long paid =
                    EuItems.isElectric(stack) && EuItems.capacity(stack) > 0
                            ? (long)
                                    EuItems.discharge(
                                            stack, requested, port.feCapacity(), Integer.MAX_VALUE)
                            : FeItems.discharge(stack, requested);
            return move(ledger, port, null, true, paid, false);
        } finally {
            ledger.busy = false;
        }
    }

    /** Charges one item from the same output allowance as cable and adjacent transfers. */
    public static long charge(BlockEntity machine, ItemStack stack, long limit) {
        if (!(machine instanceof WorldPowerPort port)
                || !(machine.getLevel() instanceof ServerLevel level)
                || stack.isEmpty()
                || stack.getCount() != 1) return 0;
        var ledger = ledger(level);
        if (ledger.busy || !ledger.changes.isEmpty()) return 0;
        ledger.busy = true;
        try {
            long offered = limit(ledger, port, null, false, limit);
            if (offered <= 0) return 0;
            long paid = FeItems.charge(stack, offered);
            return move(ledger, port, null, false, paid, false);
        } finally {
            ledger.busy = false;
        }
    }
}
