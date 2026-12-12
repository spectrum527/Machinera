package com.machinera.mhera.world;

import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.AddReloadListenerEvent;

final class CropReload {
    private CropReload() {}

    static void install(IEventBus bus) {
        bus.addListener(
                AddReloadListenerEvent.class,
                event -> event.addListener((ResourceManagerReloadListener) CropData::reload));
    }
}
