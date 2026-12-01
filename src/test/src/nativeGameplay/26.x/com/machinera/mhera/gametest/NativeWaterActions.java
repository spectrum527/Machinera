package com.machinera.mhera.gametest;

import com.machinera.mhera.industrial.WorkshopMenu;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.ContainerInput;

/** Uses this Minecraft version's native menu-click API. */
public final class NativeWaterActions {
    private NativeWaterActions() {}

    public static void click(WorkshopMenu menu, int slot, String action, ServerPlayer player) {
        menu.clicked(slot, 0, ContainerInput.valueOf(action), player);
    }
}
