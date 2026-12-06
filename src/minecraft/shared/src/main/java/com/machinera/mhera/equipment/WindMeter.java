package com.machinera.mhera.equipment;

import com.machinera.mhera.industrial.PowerNode;
import com.machinera.mhera.power.WindMeterTarget;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;

/** Reads the same wind and obstruction values used by the generating devices. */
public final class WindMeter {
    private WindMeter() {}

    /** Localized result and whether the instrument obtained an actual reading. */
    public record Reading(Component message, boolean available) {}

    /** Formats ambient, generating, or missing-rotor feedback for the selected position. */
    public static Reading read(ServerLevel level, BlockPos position) {
        var device = level.getBlockEntity(position);
        if (device instanceof WindMeterTarget target) {
            var custom = target.readWindMeter(level);
            if (custom != null) {
                return custom;
            }
        }
        if (device instanceof PowerNode generator) {
            double output = generator.measuredWind(level);
            if (output >= 0)
                return new Reading(
                        Component.translatable("item.mhera.wind_meter.generator", decimal(output)),
                        true);
        }
        return new Reading(
                Component.translatable(
                        "item.mhera.wind_meter.ambient",
                        decimal(PowerNode.ambientWind(level, position.getY()))),
                true);
    }

    private static String decimal(double value) {
        return String.format(Locale.ROOT, "%.1f", value);
    }
}
