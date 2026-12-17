package com.machinera.mhera.power;

import com.machinera.mhera.world.CableColors;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Server-side six-bit mask shared by physical cable arms and FE routes. */
public final class CableSides {
    private CableSides() {}

    /** A placed cable refreshes its model after a port changes, without loading neighbors. */
    public interface View extends PowerCable {
        /** Rebuilds the arm leading to the specified face. */
        BlockState refreshArm(ServerLevel level, BlockPos pos, BlockState state, Direction side);
    }

    /** Forge cables own an invalidatable capability cache on the conductor block entity. */
    public interface Cache {
        /** Invalidates previously acquired energy handlers. */
        void invalidateEnergy();
    }

    /** A bit set in the stored mask means this physical face is disconnected. */
    public static boolean open(ServerLevel level, BlockPos pos, Direction side) {
        return side != null && level.hasChunkAt(pos) && open(CableMasks.get(level, pos), side);
    }

    static boolean open(int mask, Direction side) {
        return (mask & (1 << side.get3DDataValue())) == 0;
    }

    /** Checks both ends for cables and the actual loaded native capability for machines. */
    public static boolean connects(
            ServerLevel level,
            BlockPos pos,
            BlockState state,
            Direction side,
            BlockPos neighborPos,
            BlockState neighbor) {
        if (!open(level, pos, side) || !level.hasChunkAt(neighborPos)) return false;
        var opposite = side.getOpposite();
        if (neighbor.getBlock() instanceof PowerCable) {
            return open(level, neighborPos, opposite) && CableColors.compatible(state, neighbor);
        }
        return !neighbor.isAir() && NativeEnergy.connected(level, neighborPos, opposite);
    }

    /** Switches one checked physical port. The caller validates player and edit permissions. */
    public static boolean toggle(ServerLevel level, BlockPos pos, Direction side) {
        if (side == null
                || !level.hasChunkAt(pos)
                || !(level.getBlockState(pos).getBlock() instanceof View)) return false;
        int changed = mask(level, pos) ^ (1 << side.get3DDataValue());
        if (!CableMasks.set(level, pos, changed)) return false;
        refresh(level, pos, side);
        level.updateNeighborsAt(pos, level.getBlockState(pos).getBlock());
        return true;
    }

    /** Reads the closed faces before replacing the cable with a foam-covered variant. */
    public static int mask(ServerLevel level, BlockPos pos) {
        return level.hasChunkAt(pos) ? CableMasks.get(level, pos) & 63 : 0;
    }

    /** Restores closed ports on the new cable after a successful coating operation. */
    public static void restore(ServerLevel level, BlockPos pos, int mask) {
        if (mask == 0
                || !level.hasChunkAt(pos)
                || !(level.getBlockState(pos).getBlock() instanceof View)) return;
        if (CableMasks.set(level, pos, mask & 63)) {
            for (var side : Direction.values()) refresh(level, pos, side);
        }
    }

    /** Clears removed or replaced conductors. Coating and curing keep the original ports. */
    public static void cableChanged(
            ServerLevel level, BlockPos pos, BlockState old, BlockState next) {
        if (old.getBlock() == next.getBlock()) return;
        if (old.getBlock() instanceof PowerCable prior
                && (!(next.getBlock() instanceof PowerCable current)
                        || !current.cablePath()
                                .equals(prior.cablePath().replace("_cable", "_foam_cable")))) {
            CableMasks.set(level, pos, 0);
        }
        FeNetwork.of(level).cableChanged(pos);
        CableMasks.invalidate(level, pos);
    }

    private static void refresh(ServerLevel level, BlockPos pos, Direction side) {
        FeNetwork.of(level).invalidate();
        refreshEnd(level, pos, side);
        refreshEnd(level, pos.relative(side), side.getOpposite());
    }

    private static void refreshEnd(ServerLevel level, BlockPos pos, Direction side) {
        if (!level.hasChunkAt(pos)) return;
        var state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof View cable)) return;
        CableMasks.invalidate(level, pos);
        var next = cable.refreshArm(level, pos, state, side);
        if (next != state) level.setBlock(pos, next, Block.UPDATE_CLIENTS);
    }
}
