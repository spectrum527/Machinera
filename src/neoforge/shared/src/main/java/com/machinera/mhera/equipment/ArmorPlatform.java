package com.machinera.mhera.equipment;

import com.machinera.mhera.gameplay.PortableGear;
import com.mojang.serialization.Codec;
import java.util.function.Supplier;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.event.ItemAttributeModifierEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingEquipmentChangeEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Registers the native wearable items and server protection hooks. */
public final class ArmorPlatform {
    private static final DeferredRegister<DataComponentType<?>> COMPONENTS =
            DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, "mhera");
    private static final Supplier<DataComponentType<Long>> GOGGLES_UNTIL =
            COMPONENTS.register(
                    "goggles_until",
                    () ->
                            DataComponentType.<Long>builder()
                                    .persistent(Codec.LONG)
                                    .networkSynchronized(ByteBufCodecs.VAR_LONG)
                                    .build());

    private static final AttributeModifier SUIT_KNOCKBACK_RESISTANCE =
            NativeArmor.protectionModifier("suit_knockback_resistance", 1);

    private ArmorPlatform() {}

    /** Installs the item and damage bindings for the current loader. */
    public static void install(DeferredRegister.Items items, IEventBus modBus, IEventBus gameBus) {
        COMPONENTS.register(modBus);
        NativeArmor.register(items, modBus);
        gameBus.addListener(
                PlayerTickEvent.Post.class,
                event -> {
                    if (event.getEntity() instanceof ServerPlayer player)
                        ArmorEffects.tick(player, (ServerLevel) player.level());
                });
        gameBus.addListener(
                LivingEquipmentChangeEvent.class,
                event -> ArmorEffects.equipmentChanged(event.getEntity(), event.getSlot()));
        gameBus.addListener(
                LivingFallEvent.class,
                event -> {
                    if (event.getEntity() instanceof ServerPlayer player
                            && ArmorEffects.absorbFall(player, event.getDistance())) {
                        event.setCanceled(true);
                    }
                });
        gameBus.addListener(
                ItemTooltipEvent.class,
                event ->
                        ArmorEffects.appendChargeTooltip(event.getItemStack(), event.getToolTip()));
        gameBus.addListener(LivingIncomingDamageEvent.class, ArmorPlatform::protect);
        gameBus.addListener(LivingDamageEvent.Pre.class, ArmorPlatform::absorb);
        gameBus.addListener(PlayerEvent.BreakSpeed.class, ArmorPlatform::miningSpeed);
        gameBus.addListener(ItemAttributeModifierEvent.class, ArmorPlatform::protectiveAttributes);
    }

    private static String armorId(EquipmentSlot slot) {
        return "powered_armor_" + slot.getName();
    }

    static double armorPoints(AttributeInstance armor, EquipmentSlot slot) {
        var modifier = armor.getModifier(NativeArmor.id(armorId(slot)));
        return modifier == null ? 0 : modifier.amount();
    }

    private static void protectiveAttributes(ItemAttributeModifierEvent event) {
        var defense = ArmorEffects.protection(event.getItemStack());
        if (defense == null) return;
        var group = EquipmentSlotGroup.bySlot(defense.slot());
        String id = armorId(defense.slot());
        event.addModifier(
                Attributes.ARMOR, NativeArmor.protectionModifier(id, defense.armor()), group);
        event.addModifier(
                Attributes.ARMOR_TOUGHNESS,
                NativeArmor.protectionModifier(id + "_toughness", defense.toughness()),
                group);
    }

    private static void protect(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || event.getAmount() <= 0) return;
        var source = event.getSource();
        if ((source.is(DamageTypeTags.IS_FIRE)
                        || source.is(DamageTypes.HOT_FLOOR)
                        || source.is(DamageTypes.LIGHTNING_BOLT))
                && ArmorEffects.fullHazmat(player)) {
            player.clearFire();
            event.setCanceled(true);
        }
    }

    private static void absorb(LivingDamageEvent.Pre event) {
        if (!(event.getEntity() instanceof ServerPlayer player)
                || event.getNewDamage() <= 0
                || event.getSource().is(DamageTypes.GENERIC_KILL)) return;
        var container = event.getContainer();
        float incoming =
                Math.max(
                        0,
                        container.getOriginalDamage()
                                - container.getBlockedDamage()
                                - container.getReduction(
                                        DamageContainer.Reduction.INVULNERABILITY));
        float fraction = ArmorEffects.absorbImpact(player, incoming);
        if (fraction > 0) event.setNewDamage(event.getNewDamage() * (1 - fraction));
    }

    private static void miningSpeed(PlayerEvent.BreakSpeed event) {
        if (ArmorEffects.poweredQuantum(event.getEntity()))
            event.setNewSpeed(event.getNewSpeed() * 1.4F);
    }

    static boolean grounded(ServerPlayer player) {
        return player.onGround();
    }

    static boolean sunlight(ServerLevel level, ServerPlayer player) {
        var head = player.blockPosition().above();
        return level.getSkyDarken() < 4 && !level.isRaining() && level.canSeeSky(head);
    }

    static long gogglesUntil(ItemStack goggles) {
        return goggles.getOrDefault(GOGGLES_UNTIL.get(), 0L);
    }

    static void setGogglesUntil(ItemStack goggles, long until) {
        if (until == 0) goggles.remove(GOGGLES_UNTIL.get());
        else goggles.set(GOGGLES_UNTIL.get(), until);
    }

    static void wearBoots(ServerPlayer player, ItemStack boots, int wear) {
        boots.hurtAndBreak(wear, player, EquipmentSlot.FEET);
    }

    static boolean spend(ItemStack item, double amount) {
        return PortableGear.spend(item, amount);
    }

    static double energy(ItemStack item) {
        return PortableGear.stored(item);
    }

    static void restoreEnergy(ItemStack item, double amount) {
        PortableGear.restoreEnergy(item, amount);
    }

    static void charge(ItemStack item, double amount) {
        PortableGear.charge(item, amount, Integer.MAX_VALUE);
    }

    static void chargeWorn(ServerPlayer player, double amount) {
        var chest = player.getItemBySlot(EquipmentSlot.CHEST);
        double remaining = amount - PortableGear.charge(chest, amount, Integer.MAX_VALUE);
        if (remaining > 0) {
            var back =
                    com.machinera.mhera.compat.CuriosBack.preferChest(
                            player,
                            stack ->
                                    stack != chest
                                            && PortableGear.acceptsCharge(
                                                    stack, Integer.MAX_VALUE));
            if (!back.isEmpty()) PortableGear.charge(back, remaining, Integer.MAX_VALUE);
        }
    }

    static void knockbackResistance(LivingEntity wearer, boolean active) {
        var resistance = wearer.getAttribute(Attributes.KNOCKBACK_RESISTANCE);
        if (resistance == null || active == resistance.hasModifier(SUIT_KNOCKBACK_RESISTANCE.id()))
            return;
        if (active) resistance.addTransientModifier(SUIT_KNOCKBACK_RESISTANCE);
        else resistance.removeModifier(SUIT_KNOCKBACK_RESISTANCE.id());
    }

    static void sprint(ServerPlayer player, boolean boosted) {
        NativeArmor.sprint(player, boosted);
    }

    static void feed(ServerPlayer player, ItemStack helmet) {
        var inventory = player.getInventory();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            var can = inventory.getItem(slot);
            if (!NativeArmor.isFilledCan(can)) continue;
            if (!spend(helmet, 4_000)) return;
            can.shrink(1);
            player.getFoodData().eat(1, 0.6F);
            var tin = NativeArmor.emptyCan();
            if (!inventory.add(tin)) player.drop(tin, false);
            return;
        }
    }
}
