package com.machinera.mhera.armortest;

import com.machinera.mhera.equipment.ArmorEffects;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.ObjDoubleConsumer;
import java.util.function.ToDoubleFunction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** Cross-loader checks on a real server player in the disposable flat test world. */
public final class ElectricArmorChecks {
    private ElectricArmorChecks() {}

    /** Charge each worn piece in place, then drain the full set without re-equipping it. */
    public static void protection(
            ServerPlayer player,
            String family,
            List<ItemStack> suit,
            ObjDoubleConsumer<ItemStack> setEnergy,
            Consumer<String> attack,
            BiConsumer<String, Boolean> check) {
        boolean quantum = family.equals("quantum");
        int[] empty = quantum ? new int[] {3, 8, 6, 3} : new int[] {2, 4, 2, 2};
        int[] charged = quantum ? new int[] {5, 12, 10, 5} : new int[] {4, 9, 7, 4};
        int armor = quantum ? 20 : 10;
        int toughness = quantum ? 8 : 4;
        attributes(player, family + "-empty-native-armor", armor, toughness, check);
        var attribute = player.getAttribute(Attributes.ARMOR);
        double prior = attribute.getBaseValue();
        try {
            attribute.setBaseValue(25);
            attributes(player, family + "-unrelated-bonus-still-capped", 30, toughness, check);
        } finally {
            attribute.setBaseValue(prior);
        }
        for (int i = 0; i < suit.size(); i++) {
            setEnergy.accept(suit.get(i), 1);
            player.doTick();
            armor += charged[i] - empty[i];
            toughness++;
            attributes(player, family + "-charge-" + i, armor, toughness, check);
        }
        for (var piece : suit) setEnergy.accept(piece, 800_000);
        attacks(player, family + "-charged", attack, true, true, check);
        for (var piece : suit) setEnergy.accept(piece, 0);
        player.doTick();
        attributes(player, family + "-discharged", quantum ? 20 : 10, quantum ? 8 : 4, check);
        attacks(player, family + "-empty", attack, true, false, check);
        player.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
        player.doTick();
        attacks(player, family + "-incomplete", attack, false, false, check);
        var slots =
                List.of(
                        EquipmentSlot.HEAD,
                        EquipmentSlot.CHEST,
                        EquipmentSlot.LEGS,
                        EquipmentSlot.FEET);
        for (var slot : slots) player.setItemSlot(slot, ItemStack.EMPTY);
        for (int i = 0; i < slots.size(); i++) {
            var slot = slots.get(i);
            player.setItemSlot(slot, suit.get(i));
            player.doTick();
            attributes(
                    player, family + "-empty-" + slot.getName(), empty[i], quantum ? 2 : 1, check);
            player.setItemSlot(slot, ItemStack.EMPTY);
        }
    }

    /** Check a charged suit with the other tier's helmet, including the 31-point combination. */
    public static void mixed(
            ServerPlayer player,
            String family,
            Consumer<String> attack,
            BiConsumer<String, Boolean> check) {
        player.doTick();
        boolean quantum = family.equals("quantum");
        attributes(player, family + "-mixed-armor", quantum ? 31 : 25, quantum ? 11 : 9, check);
        check.accept(family + "-mixed-no-quantum-bonus", !ArmorEffects.poweredQuantum(player));
        attacks(player, family + "-mixed", attack, false, true, check);
    }

    private static void attacks(
            ServerPlayer player,
            String name,
            Consumer<String> attack,
            boolean steady,
            boolean absorbs,
            BiConsumer<String, Boolean> check) {
        check.accept(
                name + "-knockback-resistance",
                player.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE) == (steady ? 1 : 0));
        var previous = player.getDeltaMovement();
        var motion = new Vec3(0.12, 0.16, -0.08);
        for (var type : List.of("melee", "punch")) {
            player.setHealth(20);
            player.invulnerableTime = 0;
            player.setDeltaMovement(motion);
            attack.accept(type);
            var after = player.getDeltaMovement();
            if (after.equals(motion) != steady || (player.getHealth() == 20) != absorbs)
                throw new AssertionError(
                        name + "-" + type + " velocity=" + after + " health=" + player.getHealth());
            check.accept(name + "-" + type + "-knockback", true);
        }
        player.setDeltaMovement(previous);
        player.setHealth(20);
        player.invulnerableTime = 0;
    }

    private static void attributes(
            ServerPlayer player,
            String name,
            int armor,
            int toughness,
            BiConsumer<String, Boolean> check) {
        int actual = player.getArmorValue();
        double actualToughness = player.getAttributeValue(Attributes.ARMOR_TOUGHNESS);
        if (actual != armor
                || player.getAttributeValue(Attributes.ARMOR) != armor
                || actualToughness != toughness)
            throw new AssertionError(
                    name
                            + " expected "
                            + armor
                            + "/"
                            + toughness
                            + " but got "
                            + actual
                            + "/"
                            + actualToughness);
        check.accept(name, true);
    }

    /** Check two paid intervals, including the final 800 FE, without ticking unrelated machines. */
    public static void goggles(
            ServerLevel level,
            ServerPlayer player,
            ItemStack goggles,
            ToDoubleFunction<ItemStack> energy,
            Consumer<ServerPlayer> tick,
            BiConsumer<String, Boolean> check) {
        var data = level.getServer().getWorldData().overworldData();
        long start = level.getGameTime();
        var position = player.position();
        try {
            player.setPos(20.5, 125, 21.5);
            tick.accept(player);
            check.accept(
                    "goggles-idle-in-daylight",
                    energy.applyAsDouble(goggles) == 1600
                            && !ArmorEffects.nightVision(player, level));
            player.setPos(20.5, -64, 21.5);
            player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 100));
            tick.accept(player);
            check.accept(
                    "goggles-preserve-potion",
                    player.getEffect(MobEffects.NIGHT_VISION).getDuration() == 100
                            && energy.applyAsDouble(goggles) == 1600);
            player.removeEffect(MobEffects.NIGHT_VISION);
            for (int t = 0; t < 480; t++) {
                data.setGameTime(start + t);
                if (!ArmorEffects.nightVision(player, level))
                    throw new AssertionError("Goggles went dark before tick " + t);
                tick.accept(player);
                if (!ArmorEffects.nightVision(player, level)
                        || player.hasEffect(MobEffects.NIGHT_VISION)
                        || ArmorEffects.poweredQuantum(player)
                        || energy.applyAsDouble(goggles) != (t < 240 ? 800 : 0)) {
                    throw new AssertionError("Goggles activation or charge at tick " + t);
                }
                if (t == 100) {
                    player.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
                    check.accept(
                            "goggles-stop-when-removed", !ArmorEffects.nightVision(player, level));
                    player.setItemSlot(EquipmentSlot.HEAD, goggles);
                }
            }
            check.accept("goggles-continuous-without-potion", true);
            data.setGameTime(start + 480);
            tick.accept(player);
            check.accept(
                    "goggles-stop-after-last-payment", !ArmorEffects.nightVision(player, level));
        } finally {
            player.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
            player.setPos(position.x, position.y, position.z);
            data.setGameTime(start);
        }
    }
}
