package com.machinera.mhera.world;

import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.AddServerReloadListenersEvent;

final class CropReload {
    private CropReload() {}

    static void install(IEventBus bus) {
        bus.addListener(
                AddServerReloadListenersEvent.class,
                event ->
                        event.addListener(
                                WorldNative.own("crops"),
                                (ResourceManagerReloadListener) CropData::reload));
    }
}
