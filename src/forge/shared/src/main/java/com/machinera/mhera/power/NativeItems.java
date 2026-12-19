package com.machinera.mhera.power;

import com.machinera.mhera.equipment.JetpackMount;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.capabilities.*;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.event.AttachCapabilitiesEvent;

/** Portable FE capability and third-party charging access for the current loader. */
public final class NativeItems {
    private NativeItems() {}

    /**
     * Mounting can happen after stack creation, so the provided view checks eligibility on use.
     *
     * <p>Avoids calling stack-sensitive {@link ItemStack} hooks such as {@link
     * ItemStack#getMaxStackSize()} during capability gathering, because third-party items may query
     * capabilities inside those hooks and cause recursive capability gathering.
     */
    public static void attach(AttachCapabilitiesEvent<ItemStack> event) {
        var stack = event.getObject();
        if (!eligibleForAttachment(stack)) return;
        var view = LazyOptional.<IEnergyStorage>of(() -> new View(stack));
        event.addCapability(
                net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("mhera", "fe"),
                new ICapabilityProvider() {
                    @Override
                    public <T> LazyOptional<T> getCapability(Capability<T> type, Direction side) {
                        return type == ForgeCapabilities.ENERGY && FeItems.portable(stack)
                                ? view.cast()
                                : LazyOptional.empty();
                    }
                });
        event.addListener(view::invalidate);
    }

    private static boolean eligibleForAttachment(ItemStack stack) {
        if (stack.isEmpty()) return false;
        var item = stack.getItem();
        var id = net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(item);
        if (id == null) return false;
        return id.getNamespace().equals("mhera")
                || EuItems.resolve(stack) != null
                || item instanceof ArmorItem
                || JetpackMount.installed(stack);
    }

    private static IEnergyStorage external(ItemStack stack) {
        return stack.isEmpty() ? null : stack.getCapability(ForgeCapabilities.ENERGY).orElse(null);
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
