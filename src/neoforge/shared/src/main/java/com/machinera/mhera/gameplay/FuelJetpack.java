package com.machinera.mhera.gameplay;

import com.machinera.mhera.content.Jetpack;
import com.machinera.mhera.equipment.FlightTank;
import com.mojang.serialization.Codec;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.fluids.SimpleFluidContent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Native air and fuel reservoirs. The existing gas component remains readable. */
final class FuelJetpack extends Item implements FlightTank {
    private final Jetpack kind;
    static DeferredHolder<Item, FuelJetpack> item, air;
    static DeferredHolder<DataComponentType<?>, DataComponentType<SimpleFluidContent>> fluid;
    private static DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> credit;

    private FuelJetpack(Properties properties, Jetpack kind) {
        super(properties.stacksTo(1));
        this.kind = kind;
    }

    @Override
    public Jetpack kind() {
        return kind;
    }

    static void install(
            IEventBus bus,
            DeferredRegister.Items items,
            DeferredRegister<DataComponentType<?>> components) {
        item =
                items.registerItem(
                        Jetpack.GAS.path, properties -> new FuelJetpack(properties, Jetpack.GAS));
        air =
                items.registerItem(
                        Jetpack.AIR.path, properties -> new FuelJetpack(properties, Jetpack.AIR));
        credit =
                components.register(
                        "jetpack_heat",
                        () ->
                                DataComponentType.<Integer>builder()
                                        .persistent(Codec.intRange(0, 63))
                                        .networkSynchronized(ByteBufCodecs.VAR_INT)
                                        .build());
        fluid =
                components.register(
                        "jetpack_fuel",
                        () ->
                                DataComponentType.<SimpleFluidContent>builder()
                                        .persistent(SimpleFluidContent.CODEC)
                                        .networkSynchronized(SimpleFluidContent.STREAM_CODEC)
                                        .build());
        NativeGameplay.registerFlightFuel(bus);
    }

    private int heatOf(Fluid fuel) {
        return heat(BuiltInRegistries.FLUID.getKey(fuel).toString());
    }

    boolean accepts(Fluid fuel) {
        return heatOf(fuel) > 0;
    }

    @Override
    public Jetpack.Fuel fuel(ItemStack stack) {
        var stored = stack.get(fluid.get());
        return stored == null
                ? new Jetpack.Fuel(0, 0, 0)
                : new Jetpack.Fuel(
                        Math.min(kind.capacity, stored.getAmount()),
                        heatOf(stored.getFluid()),
                        kind == Jetpack.GAS ? stack.getOrDefault(credit.get(), 0) : 0);
    }

    @Override
    public boolean withdraw(ItemStack stack, Jetpack.Debit debit) {
        var stored = stack.get(fluid.get());
        if (stored == null || stored.getAmount() < debit.millibuckets()) return false;
        int left = stored.getAmount() - debit.millibuckets();
        if (left == 0) stack.remove(fluid.get());
        else stack.set(fluid.get(), SimpleFluidContent.copyOf(stored.copy().copyWithAmount(left)));
        if (debit.credit() > 0) stack.set(credit.get(), debit.credit());
        else stack.remove(credit.get());
        return true;
    }

    @Override
    public EquipmentSlot getEquipmentSlot(ItemStack stack) {
        return EquipmentSlot.CHEST;
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return stack.has(fluid.get());
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        var stored = stack.get(fluid.get());
        return stored == null ? 0 : (int) Math.round(13D * stored.getAmount() / kind.capacity);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return kind == Jetpack.AIR ? 0x69CFE9 : 0xB7CC6E;
    }
}
