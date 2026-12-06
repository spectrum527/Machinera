package com.machinera.mhera.power;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Implemented by addon blocks that Machinera cables should visually connect to on the given face.
 *
 * <p>Blocks can alternatively join the {@code #mhera:cable_connectable} block tag (which connects
 * on all faces) or expose a {@link WorldPowerPort} block entity.
 */
public interface CableConnectable {
    /**
     * Returns whether an adjacent Machinera cable should connect to {@code side} of this block.
     *
     * @param state this block's current block state
     * @param side face of THIS block facing the cable, or {@code null} for directionless queries
     * @return {@code true} if the cable arm should connect
     */
    boolean connectsCable(BlockState state, Direction side);
}
