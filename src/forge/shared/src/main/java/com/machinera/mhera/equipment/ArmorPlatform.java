package com.machinera.mhera.equipment;

import com.machinera.mhera.forge.ForgeVersion;
import com.machinera.mhera.forge.equipment.ForgeGear;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.ItemAttributeModifierEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingEquipmentChangeEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

/** Industrial wearable items and server hooks for Forge. */
public final class ArmorPlatform {
    private static final String GOGGLES_UNTIL = "mhera_goggles_until";
    private static final AttributeModifier SPRINT =
            new AttributeModifier(
                    UUID.fromString("b6c3e2b3-1326-4dfd-8ba5-367ac9dc730f"),
                    "Industrial quantum sprint",
                    0.45,
                    AttributeModifier.Operation.MULTIPLY_TOTAL);

    private static final AttributeModifier SUIT_KNOCKBACK_RESISTANCE =
            protectionModifier("mhera:suit_knockback_resistance", 1);

    private ArmorPlatform() {}

    /** Installs the item and protection bindings for the Forge loader. */
    public static void install(DeferredRegister<Item> items, IEventBus gameBus) {
        for (var piece : ArmorEffects.PIECES) {
            items.register(piece.path(), () -> ForgeVersion.suitArmor(piece));
        }
        gameBus.addListener(
                (TickEvent.PlayerTickEvent event) -> {
                    if (event.phase == TickEvent.Phase.END
                            && event.player instanceof ServerPlayer player) {
                        ArmorEffects.tick(player, ForgeVersion.serverLevel(player));
                    }
                });
        gameBus.addListener(
                (LivingEquipmentChangeEvent event) ->
                        ArmorEffects.equipmentChanged(event.getEntity(), event.getSlot()));
        gameBus.addListener(
                (LivingFallEvent event) -> {
                    if (event.getEntity() instanceof ServerPlayer player
                            && ArmorEffects.absorbFall(player, event.getDistance())) {
                        event.setCanceled(true);
                    }
                });
        gameBus.addListener(
                (ItemTooltipEvent event) ->
                        ArmorEffects.appendChargeTooltip(event.getItemStack(), event.getToolTip()));
        gameBus.addListener(ArmorPlatform::protect);
        gameBus.addListener(ArmorPlatform::protectiveAttributes);
        gameBus.addListener(ArmorPlatform::miningSpeed);
    }

    private static void protectiveAttributes(ItemAttributeModifierEvent event) {
        var defense = ArmorEffects.protection(event.getItemStack());
        if (defense == null || event.getSlotType() != defense.slot()) return;
        String id = armorId(defense.slot());
        event.addModifier(Attributes.ARMOR, protectionModifier(id, defense.armor()));
        event.addModifier(
                Attributes.ARMOR_TOUGHNESS,
                protectionModifier(id + "_toughness", defense.toughness()));
    }

    private static String armorId(EquipmentSlot slot) {
        return "mhera:powered_armor_" + slot.getName();
    }

    private static UUID modifierId(String id) {
        return UUID.nameUUIDFromBytes(id.getBytes(StandardCharsets.UTF_8));
    }

    private static AttributeModifier protectionModifier(String id, int amount) {
        return new AttributeModifier(
                modifierId(id), id, amount, AttributeModifier.Operation.ADDITION);
    }

    static double armorPoints(AttributeInstance armor, EquipmentSlot slot) {
        var modifier = armor.getModifier(modifierId(armorId(slot)));
        return modifier == null ? 0 : modifier.getAmount();
    }

    private static void protect(LivingHurtEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || event.getAmount() <= 0) return;
        var source = event.getSource();
        if (ForgeVersion.isHazmatProtected(source) && ArmorEffects.fullHazmat(player)) {
            player.clearFire();
            event.setCanceled(true);
        } else if (!(ForgeVersion.isVoidKill(source) && event.getAmount() >= 1.0e30F)) {
            float fraction = ArmorEffects.absorbImpact(player, event.getAmount());
            if (fraction > 0) event.setAmount(event.getAmount() * (1 - fraction));
        }
    }

    private static void miningSpeed(PlayerEvent.BreakSpeed event) {
        if (ArmorEffects.poweredQuantum(event.getEntity()))
            event.setNewSpeed(event.getNewSpeed() * 1.4F);
    }

    static boolean grounded(ServerPlayer player) {
        return ForgeVersion.onGround(player);
    }

    static boolean sunlight(ServerLevel level, ServerPlayer player) {
        var head = player.blockPosition().above();
        return level.getSkyDarken() < 4 && !level.isRaining() && level.canSeeSky(head);
    }

    static long gogglesUntil(ItemStack goggles) {
        return goggles.hasTag() ? goggles.getTag().getLong(GOGGLES_UNTIL) : 0;
    }

    static void setGogglesUntil(ItemStack goggles, long until) {
        if (until == 0) goggles.removeTagKey(GOGGLES_UNTIL);
        else goggles.getOrCreateTag().putLong(GOGGLES_UNTIL, until);
    }

    static void wearBoots(ServerPlayer player, ItemStack boots, int wear) {
        boots.hurtAndBreak(wear, player, wearer -> wearer.broadcastBreakEvent(EquipmentSlot.FEET));
    }

    static boolean spend(ItemStack item, double amount) {
        return ForgeGear.spend(item, amount);
    }

    static double energy(ItemStack item) {
        return ForgeGear.stored(item);
    }

    static void restoreEnergy(ItemStack item, double amount) {
        ForgeGear.restoreEnergy(item, amount);
    }

    static void charge(ItemStack item, double amount) {
        ForgeGear.charge(item, amount, Integer.MAX_VALUE);
    }

    static void chargeWorn(ServerPlayer player, double amount) {
        var chest = player.getItemBySlot(EquipmentSlot.CHEST);
        double remaining = amount - ForgeGear.charge(chest, amount, Integer.MAX_VALUE);
        if (remaining > 0) {
            var back =
                    com.machinera.mhera.compat.CuriosBack.preferChest(
                            player,
                            stack ->
                                    stack != chest
                                            && ForgeGear.acceptsCharge(stack, Integer.MAX_VALUE));
            if (!back.isEmpty()) ForgeGear.charge(back, remaining, Integer.MAX_VALUE);
        }
    }

    static void knockbackResistance(LivingEntity wearer, boolean active) {
        var resistance = wearer.getAttribute(Attributes.KNOCKBACK_RESISTANCE);
        if (resistance == null || active == resistance.hasModifier(SUIT_KNOCKBACK_RESISTANCE))
            return;
        if (active) resistance.addTransientModifier(SUIT_KNOCKBACK_RESISTANCE);
        else resistance.removeModifier(SUIT_KNOCKBACK_RESISTANCE);
    }

    static void sprint(ServerPlayer player, boolean boosted) {
        var speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed == null || boosted == speed.hasModifier(SPRINT)) return;
        if (boosted) speed.addTransientModifier(SPRINT);
        else speed.removeModifier(SPRINT);
    }

    static void feed(ServerPlayer player, ItemStack helmet) {
        var inventory = player.getInventory();
        var filled = item("filled_tin_can");
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            var can = inventory.getItem(slot);
            if (!can.is(filled)) continue;
            if (!spend(helmet, 4_000)) return;
            can.shrink(1);
            player.getFoodData().eat(1, 0.6F);
            var tin = new ItemStack(item("tin_can"));
            if (!inventory.add(tin)) player.drop(tin, false);
            return;
        }
    }

    private static ResourceLocation id(String name) {
        return new ResourceLocation("mhera", name);
    }

    private static Item item(String path) {
        return ForgeRegistries.ITEMS.getValue(id(path));
    }
}
