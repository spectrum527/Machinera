package com.machinera.mhera.power;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.energy.IEnergyStorage;

/** Native platform capability with live validation and a shared world ledger. */
public final class NativeEnergy {
    private NativeEnergy() {}

    /** Creates a view for one machine face. */
    public static IEnergyStorage port(BlockEntity machine, Direction side) {
        if (machine == null
                || machine.isRemoved()
                || !(machine.getLevel() instanceof ServerLevel level)) return null;
        return port(level, machine.getBlockPos(), side);
    }

    /** Cable providers also work for blocks without a block entity. */
    public static IEnergyStorage port(ServerLevel level, BlockPos pos, Direction side) {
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

    private static IEnergyStorage get(ServerLevel level, BlockPos pos, Direction side) {
        var entity = level.getBlockEntity(pos);
        return entity == null
                ? null
                : entity.getCapability(
                                net.minecraftforge.common.capabilities.ForgeCapabilities.ENERGY,
                                side)
                        .orElse(null);
    }

    static boolean transactional() {
        return false;
    }

    static int exchange(ServerLevel level, BlockPos pos, Direction side, boolean input, int limit) {
        var other = get(level, pos, side);
        if (other == null || other instanceof View || limit <= 0) return 0;
        int n = input ? other.receiveEnergy(limit, false) : other.extractEnergy(limit, false);
        if (n < 0 || n > limit)
            throw new IllegalStateException("FE response " + n + " exceeds request " + limit);
        return n;
    }

    static void clear(ServerLevel level) {}

    private record View(FePort binding) implements IEnergyStorage {
        @Override
        public boolean canReceive() {
            return binding.allowed(true);
        }

        @Override
        public boolean canExtract() {
            return binding.allowed(false);
        }

        @Override
        public int receiveEnergy(int n, boolean simulate) {
            return binding.transfer(true, n, simulate, false);
        }

        @Override
        public int extractEnergy(int n, boolean simulate) {
            return binding.transfer(false, n, simulate, false);
        }

        @Override
        public int getEnergyStored() {
            return (int) Math.min(Integer.MAX_VALUE, binding.stored());
        }

        @Override
        public int getMaxEnergyStored() {
            return (int) Math.min(Integer.MAX_VALUE, binding.capacity());
        }
    }
}
