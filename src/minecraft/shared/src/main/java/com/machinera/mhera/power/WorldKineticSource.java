package com.machinera.mhera.power;

import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;

/**
 * World-level kinetic source contract for blocks that supply Kinetic Units (KU) across a specific
 * block face to neighboring Kinetic Generators (4 KU = 1 EU) or addon kinetic consumers.
 */
public interface WorldKineticSource {
    /**
     * Draws up to {@code maxKu} Kinetic Units through the given outward-facing side of this source.
     *
     * @param level server world containing this block entity
     * @param side face of this kinetic source being queried by the adjacent consumer
     * @param maxKu maximum Kinetic Units requested this tick
     * @return actual Kinetic Units delivered (between 0 and {@code maxKu})
     */
    int drawKinetic(ServerLevel level, Direction side, int maxKu);

    /** Whether this block entity currently acts as a kinetic source (used by HUD probes). */
    default boolean isKineticSource() {
        return true;
    }

    /** Live kinetic output in KU/t currently available or delivered on the active tick. */
    default int currentKineticOutput() {
        return 0;
    }

    /** Maximum kinetic output in KU/t currently available from this source (0 if unspecified). */
    default int maxKineticOutput() {
        return 0;
    }
}
