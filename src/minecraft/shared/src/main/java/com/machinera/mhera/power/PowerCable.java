package com.machinera.mhera.power;

import net.minecraft.world.level.block.state.BlockState;

/** A lossless physical segment, including its foam and redstone state. */
public interface PowerCable {
    /** Registry path including a possible foam cover. */
    String cablePath();

    /** Redstone gate. */
    boolean conducts(BlockState state);
}
