package com.machinera.mhera.power;

import java.util.OptionalDouble;
import net.minecraft.server.level.ServerLevel;

/**
 * Block-entity contract exposing live EU/t power output for Jade, WTHIT, and The One Probe with
 * zero addon-side probe plugin code.
 */
public interface PowerOutputProvider {
    /**
     * Returns the current EU/t output to display on HUD probes, or {@link OptionalDouble#empty()}
     * when this block entity does not currently display an EU/t output line.
     */
    OptionalDouble displayedEuOutput(ServerLevel level);
}
