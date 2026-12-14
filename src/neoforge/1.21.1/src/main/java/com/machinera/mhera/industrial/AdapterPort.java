package com.machinera.mhera.industrial;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;

/** NeoForge Energy port for versions using IEnergyStorage. */
final class AdapterPort extends LegacyFePort implements IEnergyStorage {
    AdapterPort(PowerNode node, Direction face) {
        super(node, face);
    }

    void exchange(ServerLevel level, BlockPos pos, int limit) {
        var other = level.getCapability(Capabilities.EnergyStorage.BLOCK, pos, face.getOpposite());
        if (other == null || other == this) return;
        if (node.adapter.toEu()) {
            if (other.canExtract()) exchange(limit, n -> other.extractEnergy(n, false));
        } else if (other.canReceive()) exchange(limit, n -> other.receiveEnergy(n, false));
    }
}
