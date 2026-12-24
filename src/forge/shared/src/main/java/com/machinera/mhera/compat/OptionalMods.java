package com.machinera.mhera.compat;

import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.event.lifecycle.InterModEnqueueEvent;

/** Registers integrations on the mod bus before the loader delivers inter-mod messages. */
public final class OptionalMods {
    private OptionalMods() {}

    /** Also used to keep the flight display clear of the default probe overlay. */
    public static boolean hasTheOneProbe() {
        return ModList.get().isLoaded("theoneprobe");
    }

    /** Installs lifecycle listeners without linking either optional API. */
    public static void install(IEventBus bus) {
        bus.addListener(
                (InterModEnqueueEvent event) -> {
                    if (hasTheOneProbe()) TopHost.enqueue();
                    CuriosBack.enqueueSlot();
                });
    }
}
