package com.machinera.mhera.power;

import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;

/**
 * World-level thermal source contract for blocks that supply Heat Units (HU) across a specific
 * block face to neighboring Machinera heat consumers (such as Stirling Generator, Blast Furnace,
 * Fermenter, Steam Boiler, and Stirling Kinetic Generator) or addon consumers.
 */
public interface WorldHeatSource {
    /**
     * Pulls up to {@code maxHu} Heat Units through the given outward-facing side of this source.
     *
     * @param level server world containing this block entity
     * @param side face of this heat source being queried by the adjacent consumer
     * @param maxHu maximum Heat Units requested this tick
     * @return actual Heat Units delivered (between 0 and {@code maxHu})
     */
    int pullHeat(ServerLevel level, Direction side, int maxHu);

    /** Whether this block entity currently acts as a heat source (used by HUD probes). */
    default boolean isHeatSource() {
        return true;
    }

    /** Live heat output in HU/t delivered on the current or previous tick. */
    default int currentHeatOutput() {
        return 0;
    }

    /** Maximum heat output in HU/t currently available from this source. */
    default int maxHeatOutput() {
        return 0;
    }
}
