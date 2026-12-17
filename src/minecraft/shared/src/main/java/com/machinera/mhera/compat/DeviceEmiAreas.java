package com.machinera.mhera.compat;

import com.machinera.mhera.gui.DeviceScreen;
import dev.emi.emi.api.EmiExclusionArea;
import dev.emi.emi.api.widget.Bounds;
import java.util.function.Consumer;
import net.minecraft.client.gui.screens.Screen;

/** EMI matches screen-specific registrations by exact class, so check subclasses here. */
final class DeviceEmiAreas implements EmiExclusionArea<Screen> {
    @Override
    public void addExclusionArea(Screen screen, Consumer<Bounds> exclude) {
        if (screen instanceof DeviceScreen<?> device) {
            for (var area : device.accessAreas()) {
                exclude.accept(
                        new Bounds(area.getX(), area.getY(), area.getWidth(), area.getHeight()));
            }
        }
    }
}
