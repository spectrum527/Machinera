package com.machinera.mhera.industrial;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.energy.IEnergyStorage;

/** Forge Energy port on the marked front of an adapter. */
final class AdapterPort extends LegacyFePort implements IEnergyStorage {
    AdapterPort(PowerNode node, Direction face) {
        super(node, face);
    }

    void exchange(ServerLevel level, BlockPos pos, int limit) {
        var neighbor = level.getBlockEntity(pos);
        if (neighbor == null || neighbor.isRemoved()) return;
        var other =
                neighbor.getCapability(ForgeCapabilities.ENERGY, face.getOpposite()).orElse(null);
        if (other == null || other == this) return;
        if (node.adapter.toEu()) {
            if (other.canExtract()) exchange(limit, n -> other.extractEnergy(n, false));
        } else if (other.canReceive()) exchange(limit, n -> other.receiveEnergy(n, false));
    }
}
