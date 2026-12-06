package com.machinera.mhera.power;

import com.machinera.mhera.forge.equipment.ForgeGear;
import net.minecraft.world.item.ItemStack;

/**
 * Cross-platform public facade for querying, charging, discharging, and transferring EU on any
 * Machinera or addon {@link EuItem} stack (Forge 1.19.2).
 */
public final class EuItems {
    private EuItems() {}

    /** Returns whether {@code stack} is any built-in or addon electrical item. */
    public static boolean isElectric(ItemStack stack) {
        return ForgeGear.electricalItem(stack);
    }

    /** Returns whether a charging slot of {@code tier} can charge {@code stack}. */
    public static boolean acceptsCharge(ItemStack stack, int tier) {
        return ForgeGear.acceptsCharge(stack, tier);
    }

    /** Returns whether a discharging slot of {@code tier} can accept {@code stack}. */
    public static boolean canDischarge(ItemStack stack, int tier) {
        return ForgeGear.canDischarge(stack, tier);
    }

    /**
     * Returns whether {@code stack} can currently supply EU to a discharge slot of {@code tier}.
     */
    public static boolean canSupplyCharge(ItemStack stack, int tier) {
        return ForgeGear.canSupplyCharge(stack, tier);
    }

    /** Returns whether every chargeable reservoir of {@code stack} is full for {@code tier}. */
    public static boolean chargeComplete(ItemStack stack, int tier) {
        return ForgeGear.chargeComplete(stack, tier);
    }

    /** Charges {@code stack} by up to {@code offer} EU at {@code tier}; returns EU accepted. */
    public static double charge(ItemStack stack, double offer, int tier) {
        return ForgeGear.charge(stack, offer, tier);
    }

    /** Discharges {@code stack} by up to {@code requested} EU at {@code tier}; returns EU drawn. */
    public static double discharge(ItemStack stack, double requested, int tier) {
        return ForgeGear.discharge(stack, requested, tier);
    }

    /** Discharges {@code stack} bounded by machine {@code bufferCapacity}; returns EU drawn. */
    public static double discharge(
            ItemStack stack, double requested, double bufferCapacity, int tier) {
        return ForgeGear.discharge(stack, requested, bufferCapacity, tier);
    }

    /** Returns the currently stored EU in {@code stack}. */
    public static double stored(ItemStack stack) {
        return ForgeGear.stored(stack);
    }

    /** Returns the nameplate EU capacity of {@code stack}, or {@code 0} if non-electric. */
    public static double capacity(ItemStack stack) {
        return ForgeGear.capacity(stack);
    }

    /** Returns the Machinera EU voltage tier of {@code stack}, or {@code 0} if non-electric. */
    public static int tier(ItemStack stack) {
        return ForgeGear.tier(stack);
    }

    /** Deducts an exact EU usage cost from {@code stack}; returns {@code true} if paid. */
    public static boolean spend(ItemStack stack, double amount) {
        return ForgeGear.spend(stack, amount);
    }

    /** Sets/restores the stored EU level of {@code stack}, clamped to its capacity. */
    public static void restoreEnergy(ItemStack stack, double amount) {
        ForgeGear.restoreEnergy(stack, amount);
    }

    /** Returns the allowed stack size in a machine's powered item slot. */
    public static int powerSlotLimit(ItemStack stack) {
        return ForgeGear.powerSlotLimit(stack);
    }

    /** Transfers EU directly from any provider stack to any consumer stack; returns EU moved. */
    public static double transfer(ItemStack provider, ItemStack consumer) {
        return ForgeGear.transferEnergy(provider, consumer);
    }
}
