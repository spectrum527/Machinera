package com.machinera.mhera.access;

import com.machinera.mhera.forge.ForgeVersion;
import com.machinera.mhera.logistics.TransportBlock;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

final class AccessHost {
    private AccessHost() {}

    static int read(BlockEntity node, String key) {
        return node.getPersistentData().getInt(key);
    }

    static Level playerLevel(Player player) {
        return ForgeVersion.level(player);
    }

    static void refresh(ServerLevel level, BlockEntity node) {
        if (node instanceof MachineAccessTarget target) target.invalidateMachinePorts();
        level.updateNeighborsAt(node.getBlockPos(), node.getBlockState().getBlock());
        TransportBlock.refreshConnections(level, node.getBlockPos());
    }
}
