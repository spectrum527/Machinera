package com.machinera.mhera.power;

import com.machinera.mhera.content.PortableEquipment;
import com.machinera.mhera.equipment.JetpackMount;
import net.minecraft.world.item.ItemStack;

/**
 * Charge access for a held single stack. Stacked batteries require a writable split destination.
 */
public final class FeItems {
    private FeItems() {}

    private static boolean separateMount(ItemStack stack) {
        // For plain armor, the compatibility adapter already reports the mounted pack
        // as its only balance. A pre-existing external capability owns the primary battery.
        return JetpackMount.installed(stack) && EuItems.capacity(stack) == 0;
    }

    private static long combined(long primary, long mounted) {
        return Math.min(primary, Long.MAX_VALUE - mounted) + mounted;
    }

    /** Stored whole FE, counting the mounted pack exactly once. */
    public static long stored(ItemStack stack) {
        if (stack.isEmpty()) return 0;
        long main =
                EuItems.isElectric(stack) && !separateMount(stack)
                        ? (long) EuItems.stored(stack)
                        : NativeItems.amount(stack, false);
        return combined(main, (long) JetpackMount.energy(stack));
    }

    /** Maximum energy of one item, including the separate flight reservoir. */
    public static long capacity(ItemStack stack) {
        if (stack.isEmpty()) return 0;
        long main =
                EuItems.isElectric(stack) && !separateMount(stack)
                        ? (long) EuItems.capacity(stack)
                        : NativeItems.amount(stack, true);
        return combined(
                main,
                JetpackMount.installed(stack) ? PortableEquipment.ELECTRIC_JETPACK.capacity : 0);
    }

    /** Whether an item can receive charge in an accessible slot. */
    public static boolean canCharge(ItemStack stack) {
        return !stack.isEmpty()
                && (EuItems.isElectric(stack)
                        ? EuItems.acceptsCharge(stack, 1)
                        : NativeItems.accepts(stack, true));
    }

    /** True for a fully charged single unit, for automatic extraction. */
    public static boolean full(ItemStack stack) {
        if (stack.isEmpty()) return false;
        if (separateMount(stack)) return stored(stack) >= capacity(stack);
        return EuItems.isElectric(stack)
                ? EuItems.chargeComplete(stack, 1)
                : capacity(stack) > 0 && stored(stack) >= capacity(stack);
    }

    /** Includes disposable batteries, which have no charge component. */
    public static boolean canSupply(ItemStack stack) {
        return EuItems.isElectric(stack) && !separateMount(stack)
                ? EuItems.canSupplyCharge(stack, 1)
                : canDischarge(stack) && stored(stack) > 0;
    }

    /** Whether the item exposes a genuine discharge path. */
    public static boolean canDischarge(ItemStack stack) {
        return !stack.isEmpty()
                && (EuItems.isElectric(stack) && !separateMount(stack)
                        ? EuItems.canDischarge(stack, 1)
                        : NativeItems.accepts(stack, false));
    }

    /** Returns the actual energy stored in a single item. */
    public static long charge(ItemStack stack, long offer) {
        if (stack.getCount() != 1 || offer <= 0) return 0;
        if (separateMount(stack)) {
            long main =
                    NativeItems.move(stack, true, (int) Math.min(Integer.MAX_VALUE, offer), false);
            return main + (long) JetpackMount.charge(stack, offer - main, Integer.MAX_VALUE);
        }
        return EuItems.isElectric(stack)
                ? (long) EuItems.charge(stack, offer, Integer.MAX_VALUE)
                : NativeItems.move(stack, true, (int) Math.min(Integer.MAX_VALUE, offer), false);
    }

    /** Discharges only permitted providers. */
    public static long discharge(ItemStack stack, long request) {
        if (request <= 0 || stack.isEmpty()) return 0;
        return EuItems.isElectric(stack) && !separateMount(stack)
                ? (long) EuItems.discharge(stack, request, Integer.MAX_VALUE)
                : NativeItems.move(stack, false, (int) Math.min(Integer.MAX_VALUE, request), false);
    }

    static boolean portable(ItemStack stack) {
        return EuItems.isElectric(stack)
                && !com.machinera.mhera.world.MachineAutomation.id(stack)
                        .equals("mhera:single_use_battery");
    }

    static int local(ItemStack stack, boolean input, int n, boolean simulate) {
        if (n <= 0 || stack.getCount() != 1 || !portable(stack)) return 0;
        var target = simulate ? stack.copy() : stack;
        return (int)
                (input
                        ? EuItems.charge(target, n, Integer.MAX_VALUE)
                        : EuItems.discharge(target, n, Integer.MAX_VALUE));
    }
}
