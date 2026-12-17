package com.machinera.mhera.logistics;

import java.util.function.Supplier;
import net.minecraft.world.inventory.MenuType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;

/** The four material tanks share the same authored fluid display. */
public final class TankMenus {
    private static final DeferredRegister<MenuType<?>> TYPES =
            DeferredRegister.create(
                    net.minecraftforge.registries.ForgeRegistries.MENU_TYPES, "mhera");
    static final Supplier<MenuType<TankMenu>> TYPE =
            TYPES.register(
                    "material_tank",
                    () ->
                            net.minecraftforge.common.extensions.IForgeMenuType.create(
                                    (id, inv, buffer) -> new TankMenu(id, inv, null, false)));
    static final Supplier<MenuType<TankMenu>> UTILITY =
            TYPES.register(
                    "tank",
                    () ->
                            net.minecraftforge.common.extensions.IForgeMenuType.create(
                                    (id, inv, buffer) -> new TankMenu(id, inv, null, true)));

    static final Supplier<MenuType<PipeSorterMenu>> SORTER =
            TYPES.register(
                    "item_sorter",
                    () ->
                            net.minecraftforge.common.extensions.IForgeMenuType.create(
                                    (id, inv, buffer) -> new PipeSorterMenu(id, inv, null)));

    private TankMenus() {}

    static void install(IEventBus bus) {
        TYPES.register(bus);
    }

    /** Register the physical tank interface during client initialization. */
    public static void clients(IEventBus bus) {
        com.machinera.mhera.forge.client.ForgeClient.registerMenuScreen(
                bus, SORTER, PipeSorterScreen::new);
        com.machinera.mhera.forge.client.ForgeClient.registerMenuScreen(bus, TYPE, TankScreen::new);
        com.machinera.mhera.forge.client.ForgeClient.registerMenuScreen(
                bus, UTILITY, TankScreen::new);
    }
}
