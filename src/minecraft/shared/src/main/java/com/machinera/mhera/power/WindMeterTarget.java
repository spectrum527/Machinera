package com.machinera.mhera.power;

import com.machinera.mhera.equipment.WindMeter;
import net.minecraft.server.level.ServerLevel;

/**
 * Optional contract for block entities that provide a custom reading when inspected with a
 * Machinera {@link WindMeter}.
 */
public interface WindMeterTarget {
    /**
     * Produces a localized wind-meter reading for this block entity, or {@code null} to fall
     * through to the default ambient wind measurement.
     */
    WindMeter.Reading readWindMeter(ServerLevel level);
}
