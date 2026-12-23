package com.machinera.mhera.equipment;

import com.machinera.mhera.content.PortableEquipment;
import com.machinera.mhera.industrial.Radiation;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Gameplay and visual state for worn industrial equipment shared by the supported loaders. */
public final class ArmorEffects {
    /** Native slot, material and physical durability of an industrial wearable. */
    public record Piece(
            String path,
            String material,
            EquipmentSlot slot,
            int durability,
            PortableEquipment electric) {}

    /** Protective suit tier recognized by Machinera's complete-suit bonuses. */
    public enum SuitTier {
        NONE,
        HAZMAT,
        NANO,
        QUANTUM
    }

    /**
     * Implemented by addon armor items that count toward Machinera's Hazmat, Nano, or Quantum
     * complete-suit sets (supporting arbitrary mixed-mod armor combinations).
     */
    public interface SuitPiece {
        /** Returns the suit tier contributed by this armor piece. */
        SuitTier suitTier(ItemStack stack);

        /** Returns the equipment slot this piece occupies. */
        EquipmentSlot suitSlot(ItemStack stack);
    }

    /** Supplies the held stack's exact equipment identity across item API generations. */
    public interface Wearable {
        /** {@return the definition associated with this native item} */
        Piece piece();
    }

    /**
     * Returns the Machinera suit tier recognized for {@code stack} (built-in or {@link SuitPiece}).
     */
    public static SuitTier suitTier(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return SuitTier.NONE;
        if (stack.getItem() instanceof SuitPiece piece) {
            var tier = piece.suitTier(stack);
            return tier == null ? SuitTier.NONE : tier;
        }
        if (stack.getItem() instanceof Wearable wearable) {
            String path = wearable.piece().path();
            if (path.startsWith("quantum_")) return SuitTier.QUANTUM;
            if (path.startsWith("nano_")) return SuitTier.NANO;
            if (path.equals("hazmat_helmet")
                    || path.equals("hazmat_chestplate")
                    || path.equals("hazmat_leggings")
                    || path.equals("rubber_boots")) {
                return SuitTier.HAZMAT;
            }
        }
        return SuitTier.NONE;
    }

    /**
     * Evaluates whether {@code wearer} is wearing a complete 4-piece Hazmat, Nano, or Quantum suit
     * across built-in Machinera wearables and any addon {@link SuitPiece} items.
     */
    public static SuitTier wornCompleteSuit(LivingEntity wearer) {
        if (wearer == null) return SuitTier.NONE;
        SuitTier expected = suitTier(wearer.getItemBySlot(HEAD));
        if (expected == SuitTier.NONE) return SuitTier.NONE;
        for (var slot : ARMOR) {
            var stack = wearer.getItemBySlot(slot);
            if (suitTier(stack) != expected || declaredSuitSlot(stack) != slot) {
                return SuitTier.NONE;
            }
        }
        return expected;
    }

    private static EquipmentSlot declaredSuitSlot(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return null;
        if (stack.getItem() instanceof SuitPiece piece) {
            return piece.suitSlot(stack);
        }
        if (stack.getItem() instanceof Wearable wearable) {
            return wearable.piece().slot();
        }
        return null;
    }

    /** Reads the portable FE definition from an electric armor stack. */
    public static PortableEquipment electric(ItemStack stack) {
        return stack.getItem() instanceof Wearable item ? item.piece().electric() : null;
    }

    static void appendChargeTooltip(ItemStack stack, List<Component> tooltip) {
        var rating = electric(stack);
        if (rating != null) {
            tooltip.add(
                    Component.translatable(
                            "item.mhera.armor.charge",
                            (long) ArmorPlatform.energy(stack),
                            rating.capacity,
                            rating.tier));
        }
    }

    private static final EquipmentSlot HEAD = EquipmentSlot.HEAD;
    private static final EquipmentSlot CHEST = EquipmentSlot.CHEST;
    private static final EquipmentSlot LEGS = EquipmentSlot.LEGS;
    private static final EquipmentSlot FEET = EquipmentSlot.FEET;
    private static final int GOGGLES_COST = 800;
    private static final int GOGGLES_TICKS = 240;

    /** Wearable items instantiated by the platform using native armor or equippable items. */
    public static final List<Piece> PIECES =
            List.of(
                    new Piece("rubber_boots", "hazmat", FEET, 64, null),
                    new Piece("hazmat_helmet", "hazmat", HEAD, 64, null),
                    new Piece("hazmat_chestplate", "hazmat", CHEST, 64, null),
                    new Piece("hazmat_leggings", "hazmat", LEGS, 64, null),
                    new Piece("solar_helmet", "solar_helmet", HEAD, 0, null),
                    new Piece("static_boots", "static_boots", FEET, 0, null),
                    new Piece("alloy_chestplate", "alloy", CHEST, 800, null),
                    new Piece(
                            "night_vision_goggles",
                            "night_vision",
                            HEAD,
                            27,
                            PortableEquipment.NIGHT_VISION_GOGGLES),
                    powered(PortableEquipment.NANO_HELMET, "nano", HEAD),
                    powered(PortableEquipment.NANO_CHESTPLATE, "nano", CHEST),
                    powered(PortableEquipment.NANO_LEGGINGS, "nano", LEGS),
                    powered(PortableEquipment.NANO_BOOTS, "nano", FEET),
                    powered(PortableEquipment.QUANTUM_HELMET, "quantum", HEAD),
                    powered(PortableEquipment.QUANTUM_CHESTPLATE, "quantum", CHEST),
                    powered(PortableEquipment.QUANTUM_LEGGINGS, "quantum", LEGS),
                    powered(PortableEquipment.QUANTUM_BOOTS, "quantum", FEET));

    private static final Map<ServerPlayer, Walk> WALKS = new WeakHashMap<>();
    private static final List<EquipmentSlot> ARMOR = List.of(HEAD, CHEST, LEGS, FEET);

    private ArmorEffects() {}

    private static Piece powered(PortableEquipment equipment, String material, EquipmentSlot slot) {
        return new Piece(equipment.path, material, slot, 0, equipment);
    }

    /**
     * Reports whether all four protective Hazmat pieces (built-in or {@link SuitPiece}) are worn.
     */
    public static boolean fullHazmat(LivingEntity wearer) {
        return wornCompleteSuit(wearer) == SuitTier.HAZMAT;
    }

    private static boolean wears(LivingEntity wearer, EquipmentSlot slot, String path) {
        return wears(wearer.getItemBySlot(slot), path);
    }

    private static boolean wears(ItemStack stack, String path) {
        return stack.getItem() instanceof Wearable item && item.piece().path().equals(path);
    }

    static void tick(ServerPlayer player, ServerLevel level) {
        if (!player.isAlive() || player.isSpectator()) {
            ArmorPlatform.sprint(player, false);
            WALKS.remove(player);
            return;
        }
        var head = player.getItemBySlot(HEAD);
        var chest = player.getItemBySlot(CHEST);
        var legs = player.getItemBySlot(LEGS);
        if (wears(head, "quantum_helmet")) quantumHelmet(level, player, head);
        if (fullHazmat(player)
                || player.isOnFire()
                        && wears(chest, "quantum_chestplate")
                        && ArmorPlatform.spend(chest, 800)) player.clearFire();
        boolean boost =
                player.isSprinting()
                        && !player.isPassenger()
                        && !player.isUnderWater()
                        && wears(legs, "quantum_leggings")
                        && ArmorPlatform.spend(legs, 400);
        ArmorPlatform.sprint(player, boost);
        if (wears(head, "night_vision_goggles")) tickGoggles(level, player, head);
        if (wears(head, "solar_helmet") && ArmorPlatform.sunlight(level, player)) {
            ArmorPlatform.chargeWorn(player, 4);
        }
        if (wears(player, FEET, "static_boots")) {
            chargeByWalking(player, level);
        } else {
            WALKS.remove(player);
        }
    }

    private static boolean dark(Level level, LivingEntity wearer) {
        return level.getMaxLocalRawBrightness(wearer.blockPosition()) <= 7;
    }

    private static void tickGoggles(ServerLevel level, ServerPlayer player, ItemStack goggles) {
        long now = level.getGameTime();
        long until = ArmorPlatform.gogglesUntil(goggles);
        if (until > now) return;
        if (!player.hasEffect(MobEffects.NIGHT_VISION)
                && dark(level, player)
                && ArmorPlatform.spend(goggles, GOGGLES_COST)) {
            ArmorPlatform.setGogglesUntil(goggles, now + GOGGLES_TICKS);
        } else if (until != 0) {
            ArmorPlatform.setGogglesUntil(goggles, 0);
        }
    }

    /** Whether the local lightmap should be brightened by the worn equipment. */
    public static boolean nightVision(LivingEntity wearer, Level level) {
        if (wearer == null || level == null) return false;
        var head = wearer.getItemBySlot(HEAD);
        if (!wears(head, "night_vision_goggles")) return poweredQuantum(wearer);
        if (!wearer.isAlive() || wearer.isSpectator()) return false;
        // Keep the last paid interval even if it used the last FE. Predict renewal in the dark
        // so a delayed equipment packet cannot cause a dark frame between intervals.
        return ArmorPlatform.gogglesUntil(head) > level.getGameTime()
                || (ArmorPlatform.energy(head) >= GOGGLES_COST && dark(level, wearer));
    }

    private static void quantumHelmet(ServerLevel level, ServerPlayer player, ItemStack helmet) {
        var eyes =
                new BlockPos(
                        Mth.floor(player.getX()),
                        Mth.floor(player.getEyeY()),
                        Mth.floor(player.getZ()));
        var fluid = level.getFluidState(eyes);
        if (fluid.is(FluidTags.WATER)
                && eyes.getY() + fluid.getHeight(level, eyes) > player.getEyeY()
                && player.getAirSupply() <= 100
                && ArmorPlatform.spend(helmet, 4000)) {
            player.setAirSupply(player.getMaxAirSupply());
        }
        var poison = player.getEffect(MobEffects.POISON);
        if (poison != null && ArmorPlatform.spend(helmet, 40000.0 * (poison.getAmplifier() + 1))) {
            player.removeEffect(MobEffects.POISON);
        }
        var wither = player.getEffect(MobEffects.WITHER);
        if (wither != null && ArmorPlatform.spend(helmet, 200000.0 * (wither.getAmplifier() + 1))) {
            player.removeEffect(MobEffects.WITHER);
        }
        if (Radiation.has(player) && ArmorPlatform.spend(helmet, 40000)) {
            Radiation.clear(player);
        }
        if (player.getFoodData().getFoodLevel() <= 16) ArmorPlatform.feed(player, helmet);
    }

    private static void chargeByWalking(ServerPlayer player, ServerLevel level) {
        var pos = player.position();
        var old = WALKS.get(player);
        double carried = 0;
        if (old != null
                && level == old.level()
                && ArmorPlatform.grounded(player)
                && !player.isPassenger()) {
            double stride = pos.subtract(old.position()).horizontalDistance();
            if (stride <= 3) {
                carried = old.distance() + stride;
                if (carried >= 10) {
                    ArmorPlatform.chargeWorn(player, 8);
                    carried -= 10;
                }
            }
        }
        WALKS.put(player, new Walk(level, pos, carried));
    }

    static boolean absorbFall(ServerPlayer player, double distance) {
        var boots = player.getItemBySlot(FEET);
        int wear = (int) Math.ceil((distance - 3) / 2);
        if (distance > 3
                && distance <= 10
                && wears(boots, "rubber_boots")
                && boots.getMaxDamage() - boots.getDamageValue() >= wear) {
            ArmorPlatform.wearBoots(player, boots, wear);
            return true;
        }
        return false;
    }

    /** Reports whether the worn boots can respond to the quantum jump control. */
    public static boolean hasBoostBoots(LivingEntity wearer) {
        return wears(wearer, FEET, "quantum_boots");
    }

    /**
     * Boosts a real takeoff after the host confirms the jump and the player holds the boost key.
     */
    public static void boost(ServerPlayer player) {
        var boots = player.getItemBySlot(FEET);
        if (!player.isSpectator()
                && !player.isPassenger()
                && !player.isUnderWater()
                && hasBoostBoots(player)
                && player.getDeltaMovement().y > 0
                && ArmorPlatform.spend(boots, 16000)) {
            var velocity = player.getDeltaMovement();
            player.setDeltaMovement(velocity.x, Math.max(velocity.y, 0.95), velocity.z);
            player.hurtMarked = true;
        }
    }

    // Knockback resistance belongs to a complete physical suit, even when an impact drains it.
    static void equipmentChanged(LivingEntity wearer, EquipmentSlot slot) {
        if (ARMOR.contains(slot))
            ArmorPlatform.knockbackResistance(wearer, completeSuit(wearer) != null);
    }

    /** Whether the four matching nano pieces currently contain usable charge. */
    public static boolean poweredNano(LivingEntity wearer) {
        if (wearer == null || wornCompleteSuit(wearer) != SuitTier.NANO) return false;
        for (var slot : ARMOR) {
            if (ArmorPlatform.energy(wearer.getItemBySlot(slot)) <= 0) return false;
        }
        return true;
    }

    /** Whether the four matching quantum pieces currently contain usable charge. */
    public static boolean poweredQuantum(LivingEntity wearer) {
        if (wearer == null || completeSuit(wearer) != Suit.QUANTUM) return false;
        for (var slot : ARMOR) {
            if (ArmorPlatform.energy(wearer.getItemBySlot(slot)) <= 0) return false;
        }
        return true;
    }

    /**
     * Reports whether {@code wearer} has complete chemical protection (full Hazmat suit with rubber
     * boots, powered full Nano suit, or powered full Quantum suit, including addon {@link
     * SuitPiece} sets).
     */
    public static boolean hasChemicalProtection(LivingEntity wearer) {
        return fullHazmat(wearer) || poweredNano(wearer) || poweredQuantum(wearer);
    }

    private static Suit completeSuit(LivingEntity wearer) {
        return switch (wornCompleteSuit(wearer)) {
            case QUANTUM -> Suit.QUANTUM;
            case NANO -> Suit.NANO;
            default -> null;
        };
    }

    /** Charges only the proportion of the impact that the worn electric armor actually absorbs. */
    static float absorbImpact(ServerPlayer player, float incoming) {
        if (!Float.isFinite(incoming) || incoming <= 0) return 0;
        Suit full = completeSuit(player);
        double absorbed = 0;
        for (var slot : ARMOR) {
            var stack = player.getItemBySlot(slot);
            Suit material = full != null ? full : suit(stack);
            if (material == null) continue;
            double cost =
                    Math.ceil(
                            4
                                    * Math.max(
                                            material.minimum(),
                                            incoming * (double) material.perDamage()));
            double charge = ArmorPlatform.energy(stack);
            double paid = Math.min(charge, cost);
            if (paid > 0) {
                ArmorPlatform.restoreEnergy(stack, charge - paid);
                absorbed += paid / cost / ARMOR.size();
            }
        }
        return (float) Math.min(1, absorbed);
    }

    /** Sum only this mod's equipped armor modifiers, excluding base points and other equipment. */
    public static double equippedArmorPoints(AttributeInstance armor) {
        double points = 0;
        for (var slot : ARMOR) points += ArmorPlatform.armorPoints(armor, slot);
        return points;
    }

    static Defense protection(ItemStack stack) {
        var suit = suit(stack);
        if (suit == null || !(stack.getItem() instanceof Wearable wearable)) return null;
        var stats = ArmorPlatform.energy(stack) > 0 ? suit.charged() : suit.empty();
        return stats.forSlot(wearable.piece().slot());
    }

    private static Suit suit(ItemStack stack) {
        return switch (suitTier(stack)) {
            case QUANTUM -> Suit.QUANTUM;
            case NANO -> Suit.NANO;
            default -> null;
        };
    }

    private record Suit(int minimum, int perDamage, Protection charged, Protection empty) {
        private static final Suit NANO =
                new Suit(
                        5_000, 1_250, new Protection(4, 9, 7, 4, 2), new Protection(2, 4, 2, 2, 1));
        private static final Suit QUANTUM =
                new Suit(
                        20_000,
                        5_000,
                        new Protection(5, 12, 10, 5, 3),
                        new Protection(3, 8, 6, 3, 2));
    }

    private record Protection(int helmet, int chestplate, int leggings, int boots, int toughness) {
        Defense forSlot(EquipmentSlot slot) {
            int armor =
                    switch (slot) {
                        case HEAD -> helmet;
                        case CHEST -> chestplate;
                        case LEGS -> leggings;
                        case FEET -> boots;
                        default -> throw new IllegalArgumentException("Not an armor slot: " + slot);
                    };
            return new Defense(slot, armor, toughness);
        }
    }

    record Defense(EquipmentSlot slot, int armor, int toughness) {}

    private record Walk(ServerLevel level, Vec3 position, double distance) {}
}
