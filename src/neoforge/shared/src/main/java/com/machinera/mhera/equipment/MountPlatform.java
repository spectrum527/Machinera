package com.machinera.mhera.equipment;

import com.machinera.mhera.gameplay.PortableGear;
import com.mojang.serialization.Codec;
import java.util.function.Supplier;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Saves mounted flight units as a component and observes native armor break operations. */
public final class MountPlatform {
    private static Supplier<DataComponentType<Long>> mounted;
    private static Supplier<DataComponentType<Boolean>> highVoltage;
    private static final DeferredRegister<RecipeSerializer<?>> RECIPES =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, "mhera");
    private static final Supplier<RecipeSerializer<?>> ATTACHMENT =
            RECIPES.register("jetpack_attachment", NativeMount::recipe);

    private MountPlatform() {}

    /** Registers the mounting plate, crafting table recipe and mounted energy data. */
    public static void install(
            DeferredRegister.Items items,
            DeferredRegister<DataComponentType<?>> components,
            IEventBus modBus,
            IEventBus gameBus) {
        items.registerSimpleItem("jetpack_attachment_plate");
        mounted =
                components.register(
                        "mounted_jetpack_fe",
                        () ->
                                DataComponentType.<Long>builder()
                                        .persistent(Codec.LONG)
                                        .networkSynchronized(ByteBufCodecs.VAR_LONG)
                                        .build());
        highVoltage =
                components.register(
                        "mounted_jetpack_high_voltage",
                        () ->
                                DataComponentType.<Boolean>builder()
                                        .persistent(Codec.BOOL)
                                        .networkSynchronized(ByteBufCodecs.BOOL)
                                        .build());
        RECIPES.register(modBus);
        gameBus.addListener(
                LivingIncomingDamageEvent.class,
                event -> {
                    if (event.getEntity() instanceof ServerPlayer player)
                        JetpackMount.beforeDamage(player);
                });
        gameBus.addListener(
                LivingDamageEvent.Post.class,
                event -> {
                    if (event.getEntity() instanceof ServerPlayer player)
                        JetpackMount.afterDamage(player);
                });
        gameBus.addListener(
                ItemTooltipEvent.class,
                event -> {
                    JetpackSupply.tooltip(event.getItemStack(), event.getToolTip());
                });
    }

    static RecipeSerializer<?> serializer() {
        return ATTACHMENT.get();
    }

    static String itemId(ItemStack stack) {
        return NativeMount.itemId(stack);
    }

    static boolean chestArmor(ItemStack stack) {
        return NativeMount.chestArmor(stack);
    }

    static double packEnergy(ItemStack stack) {
        return PortableGear.stored(stack);
    }

    static boolean highVoltage(ItemStack stack) {
        return highVoltage != null && stack.getOrDefault(highVoltage.get(), false);
    }

    static void highVoltage(ItemStack stack, boolean high) {
        if (high) stack.set(highVoltage.get(), true);
        else stack.remove(highVoltage.get());
    }

    static double read(ItemStack stack) {
        if (mounted == null) return -1.0;
        return stack.getOrDefault(mounted.get(), -1L);
    }

    static void write(ItemStack stack, double eu) {
        stack.set(mounted.get(), (long) eu);
    }

    static ItemStack recover(String path, double eu) {
        var pack = NativeMount.electricJetpack(path);
        PortableGear.restoreEnergy(pack, eu);
        return pack;
    }
}
