package com.machinera.mhera.power;

import com.machinera.mhera.gameplay.EnergyNetwork;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

/** Connects specialized machine lifetimes to the active loader's synchronous EU network. */
public final class WorldEnergy {
    private WorldEnergy() {}

    /**
     * Attaches the block entity on load and refreshes its faces after an orientation or mode
     * change.
     */
    public static void connect(BlockEntity entity) {
        if (entity.getLevel() instanceof ServerLevel level
                && entity instanceof WorldPowerPort endpoint) {
            EnergyNetwork.load(level, endpoint);
        }
    }

    /** Invalidates the exact block entity on removal or chunk unload. */
    public static void disconnect(BlockEntity entity) {
        if (entity.getLevel() instanceof ServerLevel level
                && entity instanceof WorldPowerPort endpoint) {
            EnergyNetwork.unload(level, endpoint);
        }
    }

    /** Default overvoltage meltdown behavior: destroys the block and triggers a 2.5F explosion. */
    public static void defaultOverload(ServerLevel level, BlockPos pos) {
        if (level == null || pos == null) return;
        level.destroyBlock(pos, false);
        level.explode(
                null,
                pos.getX() + 0.5,
                pos.getY() + 0.5,
                pos.getZ() + 0.5,
                2.5F,
                Level.ExplosionInteraction.BLOCK);
    }
}
