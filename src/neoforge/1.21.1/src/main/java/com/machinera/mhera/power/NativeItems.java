package com.machinera.mhera.power;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.energy.IEnergyStorage;

/** Portable FE capability and third-party charging access for the current loader. */
public final class NativeItems {
    private NativeItems() {}

    /** Registers after native providers so already-powered armor keeps its original capability. */
    public static void register(RegisterCapabilitiesEvent event) {
        var items =
                net.minecraft.core.registries.BuiltInRegistries.ITEM.stream()
                        .filter(i -> i != net.minecraft.world.item.Items.AIR)
                        .toArray(net.minecraft.world.item.Item[]::new);
        event.registerItem(
                Capabilities.EnergyStorage.ITEM,
                (stack, context) -> FeItems.portable(stack) ? new View(stack) : null,
                items);
    }

    private static IEnergyStorage external(ItemStack stack) {
        return stack.isEmpty() ? null : stack.getCapability(Capabilities.EnergyStorage.ITEM);
    }

    static long amount(ItemStack stack, boolean capacity) {
        var p = external(stack);
        return p == null || p instanceof View
                ? 0
                : Math.max(0, capacity ? p.getMaxEnergyStored() : p.getEnergyStored());
    }

    static boolean accepts(ItemStack stack, boolean input) {
        var p = external(stack);
        return p != null && !(p instanceof View) && (input ? p.canReceive() : p.canExtract());
    }

    static int move(ItemStack stack, boolean input, int n, boolean simulate) {
        if (n <= 0 || stack.getCount() != 1) return 0;
        var p = external(stack);
        if (p == null || p instanceof View) return 0;
        int actual = input ? p.receiveEnergy(n, simulate) : p.extractEnergy(n, simulate);
        return actual >= 0 && actual <= n ? actual : 0;
    }

    private record View(ItemStack stack) implements IEnergyStorage {
        @Override
        public boolean canReceive() {
            return EuItems.acceptsCharge(stack, 1);
        }

        @Override
        public boolean canExtract() {
            return EuItems.canDischarge(stack, 1);
        }

        @Override
        public int getEnergyStored() {
            return (int) Math.min(Integer.MAX_VALUE, FeItems.stored(stack));
        }

        @Override
        public int getMaxEnergyStored() {
            return (int) Math.min(Integer.MAX_VALUE, FeItems.capacity(stack));
        }

        @Override
        public int receiveEnergy(int n, boolean simulate) {
            return FeItems.local(stack, true, n, simulate);
        }

        @Override
        public int extractEnergy(int n, boolean simulate) {
            return FeItems.local(stack, false, n, simulate);
        }
    }
}
