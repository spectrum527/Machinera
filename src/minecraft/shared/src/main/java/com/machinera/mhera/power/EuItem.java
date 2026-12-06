package com.machinera.mhera.power;

import net.minecraft.world.item.ItemStack;

/**
 * Public cross-loader contract implemented by addon {@link net.minecraft.world.item.Item} classes
 * that store, consume, or supply Machinera EU.
 *
 * <p>Implementing {@code EuItem} — or registering an external {@code EuItem} adapter for an
 * ordinary {@link net.minecraft.world.item.Item} via {@code EuItems.registerAdapter(Item, EuItem)}
 * when Machinera is an optional soft dependency — automatically integrates an item with Machinera
 * charging/discharging slots, charge pads, batpacks, hotbar charging crystals, right-click
 * hand-to-hand charging, powered armor energy absorption, and electric wrench consumption without
 * any Mixin.
 */
public interface EuItem {
    /** Returns the currently stored EU in {@code stack}. */
    double getStoredEu(ItemStack stack);

    /** Persists the updated EU level into {@code stack}. */
    void setStoredEu(ItemStack stack, double eu);

    /** Returns the nameplate EU capacity of {@code stack}. */
    double getMaxEu(ItemStack stack);

    /** Returns the maximum EU/t charge or discharge transfer rate of {@code stack}. */
    double getTransferLimit(ItemStack stack);

    /**
     * Returns the Machinera voltage tier required to charge or discharge this item (1=LV..4=EV+).
     */
    int getEuTier(ItemStack stack);

    /** Whether this item can act as an EU provider (battery, pack, charger). */
    default boolean canProvideEu(ItemStack stack) {
        return false;
    }

    /** Whether this item accepts EU charging (false for single-use disposable batteries). */
    default boolean acceptsEuCharge(ItemStack stack) {
        return !isEuDisposable(stack);
    }

    /**
     * Whether discharging this item consumes 1 item from the stack for its full {@link #getMaxEu}.
     */
    default boolean isEuDisposable(ItemStack stack) {
        return false;
    }

    /**
     * Whether wearing this item in chest/Curios back charges held tools and powers electric boats.
     */
    default boolean isEuPack(ItemStack stack) {
        return false;
    }

    /**
     * Whether carrying this item on the hotbar/offhand passively recharges other hotbar electric
     * items.
     */
    default boolean isEuHotbarCharger(ItemStack stack) {
        return false;
    }

    /**
     * Stack limit allowed inside machine power slots (defaults to 1, or maxStackSize if
     * disposable).
     */
    default int euPowerSlotLimit(ItemStack stack) {
        return isEuDisposable(stack) ? stack.getMaxStackSize() : 1;
    }

    /**
     * Charges {@code stack} by up to {@code offer} EU at the given {@code tier}; returns EU
     * accepted.
     */
    default double chargeEu(ItemStack stack, double offer, int tier) {
        if (stack.isEmpty()
                || stack.getCount() != 1
                || !acceptsEuCharge(stack)
                || tier < getEuTier(stack)
                || !Double.isFinite(offer)
                || offer <= 0) {
            return 0;
        }
        double capacity = Math.max(0, getMaxEu(stack));
        double prior = Math.max(0, Math.min(capacity, getStoredEu(stack)));
        double room = Math.max(0, capacity - prior);
        double limit = Math.max(0, getTransferLimit(stack));
        double accepted = Math.min(room, Math.min(offer, limit));
        if (accepted > 0) {
            setStoredEu(stack, prior + accepted);
        }
        return accepted;
    }

    /**
     * Discharges {@code stack} by up to {@code requested} EU at the given {@code tier} and machine
     * {@code bufferCapacity}; returns EU delivered.
     */
    default double dischargeEu(ItemStack stack, double requested, double bufferCapacity, int tier) {
        if (stack.isEmpty()
                || !canProvideEu(stack)
                || tier < getEuTier(stack)
                || !Double.isFinite(requested)
                || requested <= 0) {
            return 0;
        }
        double capacity = Math.max(0, getMaxEu(stack));
        if (isEuDisposable(stack)) {
            if (capacity > 0 && requested >= capacity && bufferCapacity >= capacity) {
                stack.shrink(1);
                return capacity;
            }
            return 0;
        }
        if (stack.getCount() != 1) {
            return 0;
        }
        double prior = Math.max(0, Math.min(capacity, getStoredEu(stack)));
        double limit = Math.max(0, getTransferLimit(stack));
        double extracted = Math.min(prior, Math.min(requested, limit));
        if (extracted > 0) {
            setStoredEu(stack, prior - extracted);
        }
        return extracted;
    }

    /**
     * Pays an exact EU usage cost from {@code stack}; returns {@code true} if sufficient EU
     * existed.
     */
    default boolean spendEu(ItemStack stack, double amount) {
        if (stack.isEmpty() || !Double.isFinite(amount) || amount <= 0) {
            return false;
        }
        double prior = Math.max(0, getStoredEu(stack));
        if (prior < amount) {
            return false;
        }
        setStoredEu(stack, prior - amount);
        return true;
    }
}
