package com.machinera.mhera.compat;

import com.machinera.mhera.gui.DeviceScreen;
import java.util.List;
import mezz.jei.api.gui.handlers.IGuiContainerHandler;
import net.minecraft.client.renderer.Rect2i;

/** A generic handler also covers machine screens supplied by addons. */
final class DeviceJeiAreas implements IGuiContainerHandler<DeviceScreen<?>> {
    @Override
    public List<Rect2i> getGuiExtraAreas(DeviceScreen<?> screen) {
        return screen.accessAreas();
    }
}
