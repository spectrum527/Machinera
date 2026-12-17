package com.machinera.mhera.equipment;

import com.machinera.mhera.equipment.PortableSprayLogic.SprayKind;
import com.machinera.mhera.industrial.WorkshopPlatform;
import java.util.UUID;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.CombatRules;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.fluids.SimpleFluidContent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** NeoForge registration, fluid component storage, and combat bridge for spray weapons. */
public final class SprayPlatform {
    private static final EquipmentSlot[] ARMOR_SLOTS = {
        EquipmentSlot.HEAD,
        EquipmentSlot.CHEST,
        EquipmentSlot.LEGS,
        EquipmentSlot.FEET,
        EquipmentSlot.BODY
    };

    static DeferredHolder<DataComponentType<?>, DataComponentType<SimpleFluidContent>> sprayFluid;
    static DeferredHolder<Item, ? extends Item> flamethrower;
    static DeferredHolder<Item, ? extends Item> chemicalSprayer;

    private SprayPlatform() {}

    /** Registers the spray items, their fluid component, and versioned fluid capabilities. */
    public static void install(
            IEventBus modBus,
            DeferredRegister.Items items,
            DeferredRegister<DataComponentType<?>> components) {
        sprayFluid =
                components.register(
                        "spray_fluid",
                        () ->
                                DataComponentType.<SimpleFluidContent>builder()
                                        .persistent(SimpleFluidContent.CODEC)
                                        .networkSynchronized(SimpleFluidContent.STREAM_CODEC)
                                        .build());
        flamethrower =
                items.registerItem(
                        "high_pressure_flamethrower",
                        properties ->
                                NativeSpray.createItem(
                                        properties.stacksTo(1), SprayKind.FLAMETHROWER));
        chemicalSprayer =
                items.registerItem(
                        "chemical_sprayer",
                        properties ->
                                NativeSpray.createItem(
                                        properties.stacksTo(1), SprayKind.CHEMICAL_SPRAYER));
        NativeSpray.registerCapabilities(modBus);
    }

    static boolean accepts(SprayKind kind, Fluid fluid) {
        if (fluid == null) {
            return false;
        }
        var key = BuiltInRegistries.FLUID.getKey(fluid);
        return key != null && PortableSprayLogic.acceptsFluid(kind, key.toString());
    }

    static String fluidId(ItemStack stack) {
        var stored = stack.get(sprayFluid.get());
        if (stored == null || stored.isEmpty()) {
            return "";
        }
        var key = BuiltInRegistries.FLUID.getKey(stored.getFluid());
        return key == null ? "" : key.toString();
    }

    static int fluidAmount(ItemStack stack) {
        var stored = stack.get(sprayFluid.get());
        return stored == null || stored.isEmpty() ? 0 : stored.getAmount();
    }

    static Component fluidDisplayName(ItemStack stack) {
        var stored = stack.get(sprayFluid.get());
        return stored == null || stored.isEmpty() ? null : stored.copy().getHoverName();
    }

    static boolean drainFluid(ItemStack stack, int amount) {
        if (amount <= 0) {
            return true;
        }
        var stored = stack.get(sprayFluid.get());
        if (stored == null || stored.isEmpty() || stored.getAmount() < amount) {
            return false;
        }
        if (stored.getAmount() == amount) {
            stack.remove(sprayFluid.get());
        } else {
            stack.set(
                    sprayFluid.get(),
                    SimpleFluidContent.copyOf(
                            stored.copy().copyWithAmount(stored.getAmount() - amount)));
        }
        return true;
    }

    static boolean fluidTagged(String fluidId, String tag) {
        return WorkshopPlatform.fluidTagged(fluidId, tag);
    }

    static String itemId(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return "";
        }
        var key = BuiltInRegistries.ITEM.getKey(stack.getItem());
        return key == null ? "" : key.toString();
    }

    static boolean itemTagged(ItemStack stack, String tag) {
        return NativeSpray.itemTagged(stack, tag);
    }

    static void corrodeArmorSlots(
            ServerLevel level, LivingEntity target, int durability, boolean acid) {
        for (var slot : ARMOR_SLOTS) {
            PortableSprayLogic.corrodeSlotIfMatch(level, target, slot, durability, acid);
        }
    }

    static void corrodeGlove(
            ServerLevel level, LivingEntity target, ItemStack stack, int durability) {
        // A Curios break must not broadcast a break event for either held item.
        stack.hurtAndBreak(
                durability,
                level,
                target instanceof net.minecraft.server.level.ServerPlayer player ? player : null,
                item -> {});
    }

    static void corrodeArmor(
            ServerLevel level,
            LivingEntity target,
            EquipmentSlot slot,
            ItemStack stack,
            int durability) {
        if (target == null || slot == null || stack == null || stack.isEmpty() || durability <= 0) {
            return;
        }
        if (!stack.isDamageableItem() || target instanceof Player player && player.isCreative()) {
            return;
        }
        stack.hurtAndBreak(durability, target, slot);
    }

    static void sendDustParticle(
            ServerLevel level, double x, double y, double z, int colorRgb, float scale) {
        NativeSpray.sendDustParticle(level, x, y, z, colorRgb, scale);
    }

    static boolean dealFireDamage(
            ServerLevel level, LivingEntity target, LivingEntity attacker, float damage) {
        return NativeSpray.dealFireDamage(level, target, attacker, damage);
    }

    static boolean dealMagicDamage(
            ServerLevel level, LivingEntity target, LivingEntity attacker, float damage) {
        return NativeSpray.dealMagicDamage(level, target, attacker, damage);
    }

    static float afterArmor(ServerLevel level, LivingEntity target, float damage) {
        return CombatRules.getDamageAfterAbsorb(
                target,
                damage,
                level.damageSources().generic(),
                target.getArmorValue(),
                (float) target.getAttributeValue(Attributes.ARMOR_TOUGHNESS));
    }

    static boolean dealPhysicalDamage(
            ServerLevel level, LivingEntity target, LivingEntity attacker, float damage) {
        return NativeSpray.dealPhysicalDamage(level, target, attacker, damage);
    }

    static void ignite(LivingEntity target, int seconds) {
        if (seconds > 0) {
            target.igniteForSeconds(seconds);
        }
    }

    static boolean isOwnedPet(LivingEntity entity, UUID ownerId) {
        return NativeSpray.isOwnedPet(entity, ownerId);
    }
}
