package com.machinera.mhera.power;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;

/** World-level helpers for pulling Heat Units (HU) from adjacent {@link WorldHeatSource} blocks. */
public final class WorldHeat {
    private WorldHeat() {}

    /**
     * Pulls up to {@code maxHu} Heat Units from the neighbor on {@code side} of {@code
     * consumerPos}.
     *
     * @param level server world
     * @param consumerPos position of the consuming block
     * @param side direction from {@code consumerPos} toward the heat source
     * @param maxHu maximum Heat Units requested
     * @return actual Heat Units obtained (0 if unloaded or not a {@link WorldHeatSource})
     */
    public static int pull(ServerLevel level, BlockPos consumerPos, Direction side, int maxHu) {
        if (level == null || consumerPos == null || side == null || maxHu <= 0) {
            return 0;
        }
        var neighbor = consumerPos.relative(side);
        if (!level.hasChunkAt(neighbor)) {
            return 0;
        }
        if (level.getBlockEntity(neighbor) instanceof WorldHeatSource source) {
            return Math.max(0, Math.min(maxHu, source.pullHeat(level, side.getOpposite(), maxHu)));
        }
        return 0;
    }

    /**
     * Pulls up to {@code maxHu} Heat Units across all six loaded neighbors of {@code consumerPos}.
     */
    public static int pullFromNeighbors(ServerLevel level, BlockPos consumerPos, int maxHu) {
        if (level == null || consumerPos == null || maxHu <= 0) {
            return 0;
        }
        int remaining = maxHu;
        int total = 0;
        for (var side : Direction.values()) {
            if (remaining <= 0) {
                break;
            }
            int obtained = pull(level, consumerPos, side, remaining);
            total += obtained;
            remaining -= obtained;
        }
        return total;
    }
}
