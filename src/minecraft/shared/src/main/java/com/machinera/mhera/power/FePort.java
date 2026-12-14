package com.machinera.mhera.power;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** A short-lived view bound to a particular loaded machine or cable. */
final class FePort {
    final ServerLevel level;
    final BlockPos pos;
    final Direction side;
    final BlockEntity entity;
    final BlockState state;
    final WorldPowerPort port;
    final boolean cable;

    FePort(ServerLevel level, BlockPos pos, Direction side) {
        this.level = level;
        this.pos = pos.immutable();
        this.side = side;
        entity = level.getBlockEntity(pos);
        state = level.getBlockState(pos);
        port = entity instanceof WorldPowerPort p ? p : null;
        cable = state.getBlock() instanceof PowerCable;
    }

    boolean valid() {
        if (!level.hasChunkAt(pos)
                || level.getBlockEntity(pos) != entity
                || entity != null && entity.isRemoved()) return false;
        var live = level.getBlockState(pos);
        return live.getBlock() == state.getBlock()
                && (cable ? live == state : port != null && sameFacing(live));
    }

    private boolean sameFacing(BlockState live) {
        for (var p :
                java.util.List.of(
                        net.minecraft.world.level.block.state.properties.BlockStateProperties
                                .FACING,
                        net.minecraft.world.level.block.state.properties.BlockStateProperties
                                .HORIZONTAL_FACING)) {
            if (state.hasProperty(p) && state.getValue(p) != live.getValue(p)) return false;
        }
        return true;
    }

    boolean allowed(boolean input) {
        if (side == null || !valid()) return false;
        return cable
                ? ((PowerCable) state.getBlock()).conducts(state)
                        && CableSides.open(level, pos, side)
                : FeTransfer.allowed(port, side, input);
    }

    long stored() {
        return !valid() || cable || port.energyOwner() == null ? 0 : FeTransfer.stored(port);
    }

    long capacity() {
        return !valid() || cable || port.energyOwner() == null
                ? 0
                : port.energyOwner().feCapacity();
    }

    int transfer(boolean input, int amount, boolean simulate, boolean deferred) {
        if (amount <= 0 || !allowed(input)) return 0;
        var ledger = FeTransfer.ledger(level);
        if (ledger.busy) return 0;
        ledger.busy = true;
        try {
            if (cable)
                return (int)
                        FeNetwork.of(level)
                                .cableTransfer(pos, side, input, amount, simulate, deferred);
            if (simulate) return (int) FeTransfer.limit(ledger, port, side, input, amount);
            return (int) FeTransfer.move(ledger, port, side, input, amount, deferred);
        } finally {
            ledger.busy = false;
        }
    }
}
