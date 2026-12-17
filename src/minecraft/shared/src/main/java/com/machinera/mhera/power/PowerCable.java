package com.machinera.mhera.power;

import net.minecraft.world.level.block.state.BlockState;

/** A lossless physical segment, including its foam and redstone state. */
public interface PowerCable {
    /** Registry path including a possible foam cover. */
    String cablePath();

    /** Shared per-tick FE limit for every route crossing this physical segment. */
    default long cableRating() {
        return com.machinera.mhera.content.PowerGrid.cableRating(cablePath());
    }

    /** Redstone gate. */
    boolean conducts(BlockState state);
}
