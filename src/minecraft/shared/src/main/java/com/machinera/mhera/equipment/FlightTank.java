package com.machinera.mhera.equipment;

import com.machinera.mhera.content.Jetpack;
import com.machinera.mhera.industrial.WorkshopPlatform;
import net.minecraft.world.item.ItemStack;

/** Native single-fluid tanks shared by the canner, wearable items and powered flight. */
public interface FlightTank {
    /** Identifies the tank and its flight limits. */
    Jetpack kind();

    /** Reads actual fluid and any unused heat from the previous withdrawal. */
    Jetpack.Fuel fuel(ItemStack stack);

    /** Applies a previously checked payment to this exact item. */
    boolean withdraw(ItemStack stack, Jetpack.Debit debit);

    /** Accepts only air or one of the four supported gases, including their conventional tags. */
    default int heat(String id) {
        if (kind() == Jetpack.AIR)
            return WorkshopPlatform.fluidMatches(id, "mhera:air", "c:air", "forge:air") ? 1 : 0;
        if (WorkshopPlatform.fluidMatches(id, "mhera:biogas", "c:biogas", "forge:biogas"))
            return 64;
        if (WorkshopPlatform.fluidMatches(id, "mhera:hydrogen", "c:hydrogen", "forge:hydrogen"))
            return 24;
        if (WorkshopPlatform.fluidMatches(
                        id, "ecera:natural_gas", "c:natural_gas", "forge:natural_gas")
                || WorkshopPlatform.fluidMatches(
                        id, "ecera:water_gas", "c:water_gas", "forge:water_gas")) return 40;
        return 0;
    }
}
