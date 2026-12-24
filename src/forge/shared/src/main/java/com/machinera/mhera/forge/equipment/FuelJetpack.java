package com.machinera.mhera.forge.equipment;

import com.machinera.mhera.content.Jetpack;
import com.machinera.mhera.equipment.FlightTank;
import com.machinera.mhera.forge.content.ForgeContent;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;
import net.minecraftforge.fluids.capability.templates.FluidHandlerItemStack;
import net.minecraftforge.registries.ForgeRegistries;

/** The original fuel tank and the early compressed-air tank. */
final class FuelJetpack extends Item implements FlightTank {
    private static final String CREDIT = "mhera_jetpack_heat";
    private final Jetpack kind;

    FuelJetpack(Jetpack kind) {
        super(ForgeContent.itemProperties(kind.path).stacksTo(1));
        this.kind = kind;
    }

    @Override
    public Jetpack kind() {
        return kind;
    }

    private int heatOf(FluidStack fluid) {
        if (fluid.isEmpty()) return 0;
        var key = ForgeRegistries.FLUIDS.getKey(fluid.getFluid());
        return key == null ? 0 : heat(key.toString());
    }

    @Override
    public ICapabilityProvider initCapabilities(ItemStack stack, CompoundTag serialized) {
        return new FluidHandlerItemStack(stack, kind.capacity) {
            @Override
            public boolean canFillFluidType(FluidStack fluid) {
                return super.canFillFluidType(fluid) && heatOf(fluid) > 0;
            }
        };
    }

    @Override
    public Jetpack.Fuel fuel(ItemStack stack) {
        var stored =
                stack.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM)
                        .map(handler -> handler.getFluidInTank(0))
                        .orElse(FluidStack.EMPTY);
        return new Jetpack.Fuel(
                Math.min(kind.capacity, stored.getAmount()),
                heatOf(stored),
                kind == Jetpack.GAS && stack.hasTag() ? stack.getTag().getInt(CREDIT) : 0);
    }

    @Override
    public boolean withdraw(ItemStack stack, Jetpack.Debit debit) {
        int amount = debit.millibuckets();
        var tank = stack.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).resolve().orElse(null);
        if (tank == null
                || tank.drain(amount, FluidAction.SIMULATE).getAmount() != amount
                || tank.drain(amount, FluidAction.EXECUTE).getAmount() != amount) return false;
        if (debit.credit() > 0) stack.getOrCreateTag().putInt(CREDIT, debit.credit());
        else stack.removeTagKey(CREDIT);
        return true;
    }

    @Override
    public EquipmentSlot getEquipmentSlot(ItemStack stack) {
        return EquipmentSlot.CHEST;
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return fuel(stack).volume() > 0;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return (int) Math.round(13D * fuel(stack).volume() / kind.capacity);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return kind == Jetpack.AIR ? 0x69CFE9 : 0xB7CC6E;
    }
}
