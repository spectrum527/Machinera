package com.machinera.mhera.world;

import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.eventbus.api.IEventBus;

final class CropReload {
    private CropReload() {}

    static void install(IEventBus bus) {
        bus.addListener(
                (AddReloadListenerEvent event) ->
                        event.addListener((ResourceManagerReloadListener) CropData::reload));
    }
}
