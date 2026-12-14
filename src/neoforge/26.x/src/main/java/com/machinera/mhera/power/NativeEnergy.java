package com.machinera.mhera.power;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.transfer.TransferPreconditions;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.transaction.*;

/** Native platform capability with live validation and a shared world ledger. */
public final class NativeEnergy {
    private NativeEnergy() {}

    /** Creates a view for one machine face. */
    public static EnergyHandler port(BlockEntity machine, Direction side) {
        if (machine == null
                || machine.isRemoved()
                || !(machine.getLevel() instanceof ServerLevel level)) return null;
        return port(level, machine.getBlockPos(), side);
    }

    /** Cable providers also work for blocks without a block entity. */
    public static EnergyHandler port(ServerLevel level, BlockPos pos, Direction side) {
        var binding = new FePort(level, pos, side);
        if (!binding.valid() || side != null && !binding.allowed(true) && !binding.allowed(false))
            return null;
        return new View(binding);
    }

    /** Queries real capabilities without loading chunks. */
    public static boolean connected(ServerLevel level, BlockPos pos, Direction side) {
        if (!level.hasChunkAt(pos)) return false;
        if (side != null) return get(level, pos, side) != null;
        for (var d : Direction.values()) if (get(level, pos, d) != null) return true;
        return false;
    }

    private static EnergyHandler get(ServerLevel level, BlockPos pos, Direction side) {
        return level.getCapability(
                net.neoforged.neoforge.capabilities.Capabilities.Energy.BLOCK, pos, side);
    }

    static boolean transactional() {
        return true;
    }

    static int exchange(ServerLevel level, BlockPos pos, Direction side, boolean input, int limit) {
        var other = get(level, pos, side);
        if (other == null || other instanceof View || limit <= 0) return 0;
        try (var tx = Transaction.open(Transaction.getCurrentOpenedTransaction())) {
            int n = input ? other.insert(limit, tx) : other.extract(limit, tx);
            if (n < 0 || n > limit)
                throw new IllegalStateException("FE response " + n + " exceeds request " + limit);
            if (n > 0) tx.commit();
            return n;
        }
    }

    private static final java.util.Map<ServerLevel, Journal> JOURNALS =
            new java.util.IdentityHashMap<>();

    static void clear(ServerLevel level) {
        JOURNALS.remove(level);
    }

    private static final class Journal extends SnapshotJournal<FeTransfer.Ledger> {
        final FeTransfer.Ledger ledger;

        Journal(ServerLevel level) {
            ledger = FeTransfer.ledger(level);
        }

        @Override
        protected FeTransfer.Ledger createSnapshot() {
            return ledger.copy();
        }

        @Override
        protected void revertToSnapshot(FeTransfer.Ledger state) {
            ledger.restore(state);
        }

        @Override
        protected void onRootCommit(FeTransfer.Ledger state) {
            ledger.apply();
        }

        int transfer(FePort binding, boolean input, int n, TransactionContext tx) {
            TransferPreconditions.checkNonNegative(n);
            if (n == 0 || ledger.busy || !binding.allowed(input)) return 0;
            FeTransfer.ledger(binding.level);
            updateSnapshots(tx);
            return binding.transfer(input, n, false, true);
        }
    }

    private record View(FePort binding) implements EnergyHandler {
        private Journal journal() {
            return JOURNALS.computeIfAbsent(binding.level, Journal::new);
        }

        @Override
        public long getAmountAsLong() {
            return binding.stored();
        }

        @Override
        public long getCapacityAsLong() {
            return binding.capacity();
        }

        @Override
        public int insert(int n, TransactionContext tx) {
            return journal().transfer(binding, true, n, tx);
        }

        @Override
        public int extract(int n, TransactionContext tx) {
            return journal().transfer(binding, false, n, tx);
        }
    }
}
