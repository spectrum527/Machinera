package com.machinera.mhera.world;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Optional contract for blocks or block entities that can be recolored by Machinera's 16 dye
 * painters.
 */
public interface PaintableTarget {
    /**
     * Applies dye color index {@code dyeColor} (0..15, matching Minecraft {@code DyeColor} IDs) to
     * the block at {@code pos}.
     *
     * @return {@code true} if painting succeeded (consuming painter durability on the server)
     */
    boolean paint(
            Level level,
            BlockPos pos,
            BlockState state,
            Direction face,
            Player player,
            int dyeColor);
}
