package com.machinera.mhera.power;

import com.machinera.mhera.gameplay.PortableGear;
import net.minecraft.world.item.ItemStack;

/**
 * Cross-platform public facade for querying, charging, discharging, and transferring EU on any
 * Machinera or addon {@link EuItem} stack (NeoForge).
 */
public final class EuItems {
    private EuItems() {}

    /** Returns whether {@code stack} is any built-in or addon electrical item. */
    public static boolean isElectric(ItemStack stack) {
        return PortableGear.isElectric(stack);
    }

    /** Returns whether a charging slot of {@code tier} can charge {@code stack}. */
    public static boolean acceptsCharge(ItemStack stack, int tier) {
        return PortableGear.acceptsCharge(stack, tier);
    }

    /** Returns whether a discharging slot of {@code tier} can accept {@code stack}. */
    public static boolean canDischarge(ItemStack stack, int tier) {
        return PortableGear.canDischarge(stack, tier);
    }

    /**
     * Returns whether {@code stack} can currently supply EU to a discharge slot of {@code tier}.
     */
    public static boolean canSupplyCharge(ItemStack stack, int tier) {
        return PortableGear.canSupplyCharge(stack, tier);
    }

    /** Returns whether every chargeable reservoir of {@code stack} is full for {@code tier}. */
    public static boolean chargeComplete(ItemStack stack, int tier) {
        return PortableGear.chargeComplete(stack, tier);
    }

    /** Charges {@code stack} by up to {@code offer} EU at {@code tier}; returns EU accepted. */
    public static double charge(ItemStack stack, double offer, int tier) {
        return PortableGear.charge(stack, offer, tier);
    }

    /** Discharges {@code stack} by up to {@code requested} EU at {@code tier}; returns EU drawn. */
    public static double discharge(ItemStack stack, double requested, int tier) {
        return PortableGear.discharge(stack, requested, tier);
    }

    /** Discharges {@code stack} bounded by machine {@code bufferCapacity}; returns EU drawn. */
    public static double discharge(
            ItemStack stack, double requested, double bufferCapacity, int tier) {
        return PortableGear.discharge(stack, requested, bufferCapacity, tier);
    }

    /** Returns the currently stored EU in {@code stack}. */
    public static double stored(ItemStack stack) {
        return PortableGear.stored(stack);
    }

    /** Returns the nameplate EU capacity of {@code stack}, or {@code 0} if non-electric. */
    public static double capacity(ItemStack stack) {
        return PortableGear.capacity(stack);
    }

    /** Returns the Machinera EU voltage tier of {@code stack}, or {@code 0} if non-electric. */
    public static int tier(ItemStack stack) {
        return PortableGear.tier(stack);
    }

    /** Deducts an exact EU usage cost from {@code stack}; returns {@code true} if paid. */
    public static boolean spend(ItemStack stack, double amount) {
        return PortableGear.spend(stack, amount);
    }

    /** Sets/restores the stored EU level of {@code stack}, clamped to its capacity. */
    public static void restoreEnergy(ItemStack stack, double amount) {
        PortableGear.restoreEnergy(stack, amount);
    }

    /** Returns the allowed stack size in a machine's powered item slot. */
    public static int powerSlotLimit(ItemStack stack) {
        return PortableGear.powerSlotLimit(stack);
    }

    /** Transfers EU directly from any provider stack to any consumer stack; returns EU moved. */
    public static double transfer(ItemStack provider, ItemStack consumer) {
        return PortableGear.transferEnergy(provider, consumer);
    }
}
