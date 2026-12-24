package com.machinera.mhera.gametest;

import com.machinera.mhera.armortest.ElectricArmorChecks;
import com.machinera.mhera.equipment.ArmorEffects;
import com.machinera.mhera.equipment.JetpackMount;
import com.machinera.mhera.gameplay.PortableGear;
import com.machinera.mhera.industrial.Radiation;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Native equip, player tick, damage and durability checks in the packaged mod. */
final class ArmorChecks {
    private ArmorChecks() {}

    static void run(ServerLevel level, ServerPlayer player, BiConsumer<String, Boolean> check) {
        var boots = equip(player, EquipmentSlot.FEET, "rubber_boots", 0);
        player.setHealth(20);
        player.invulnerableTime = 0;
        player.causeFallDamage(10, 1, player.damageSources().fall());
        check.accept(
                "rubber-boots-fall-ten", player.getHealth() == 20 && boots.getDamageValue() == 4);
        player.causeFallDamage(11, 1, player.damageSources().fall());
        check.accept(
                "rubber-boots-fall-eleven", player.getHealth() < 20 && boots.getDamageValue() == 4);
        player.invulnerableTime = 0;
        player.setHealth(20);
        boots.setDamageValue(60);
        player.causeFallDamage(10, 1, player.damageSources().fall());
        check.accept(
                "rubber-boots-break-absorbing-fall", player.getHealth() == 20 && boots.isEmpty());
        var worn = equip(player, EquipmentSlot.FEET, "rubber_boots", 0);
        worn.setDamageValue(61);
        player.causeFallDamage(10, 1, player.damageSources().fall());
        check.accept(
                "rubber-boots-need-sufficient-durability",
                player.getHealth() < 20 && worn.getDamageValue() == 61);
        player.invulnerableTime = 0;
        player.setHealth(20);

        equip(player, EquipmentSlot.FEET, "rubber_boots", 0);
        equip(player, EquipmentSlot.HEAD, "hazmat_helmet", 0);
        equip(player, EquipmentSlot.CHEST, "hazmat_chestplate", 0);
        equip(player, EquipmentSlot.LEGS, "hazmat_leggings", 0);
        player.setRemainingFireTicks(60);
        NativeArmorCheckAccess.fire(level, player);
        Radiation.expose(player, 120, 1);
        check.accept("full-hazmat-recognized", ArmorEffects.fullHazmat(player));
        check.accept("complete-hazmat-blocks-radiation", !Radiation.has(player));
        check.accept("complete-hazmat-blocks-fire-damage", player.getHealth() == 20);
        check.accept("complete-hazmat-extinguishes-active-fire", !player.isOnFire());
        player.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
        player.invulnerableTime = 0;
        NativeArmorCheckAccess.fire(level, player);
        Radiation.expose(player, 120, 1);
        check.accept(
                "partial-hazmat-leaves-exposure", player.getHealth() < 20 && Radiation.has(player));
        player.addEffect(new MobEffectInstance(MobEffects.POISON, 120, 0));
        new ItemStack(Items.MILK_BUCKET).finishUsingItem(level, player);
        check.accept(
                "milk-does-not-clear-radiation",
                Radiation.has(player) && !player.hasEffect(MobEffects.POISON));

        var helmet = equip(player, EquipmentSlot.HEAD, "quantum_helmet", 124000);
        equip(player, EquipmentSlot.CHEST, "quantum_chestplate", 0);
        player.setRemainingFireTicks(60);
        player.addEffect(new MobEffectInstance(MobEffects.POISON, 120, 1));
        player.addEffect(new MobEffectInstance(MobEffects.WITHER, 120));
        player.getFoodData().setFoodLevel(15);
        player.getInventory()
                .setItem(10, new ItemStack(NativeGameplayFixture.item("filled_tin_can")));
        var leggings = equip(player, EquipmentSlot.LEGS, "quantum_leggings", 8000);
        double base = player.getAttributeValue(Attributes.MOVEMENT_SPEED);
        player.setSprinting(false);
        tick(player);
        check.accept(
                "quantum-helmet-clears-poison-and-radiation",
                !Radiation.has(player)
                        && !player.hasEffect(MobEffects.POISON)
                        && player.hasEffect(MobEffects.WITHER));
        check.accept(
                "quantum-helmet-eats-and-returns-can",
                player.getFoodData().getFoodLevel() == 16
                        && player.getInventory()
                                .contains(new ItemStack(NativeGameplayFixture.item("tin_can")))
                        && PortableGear.stored(helmet) == 0);
        check.accept("quantum-chest-empty-leaves-fire", player.isOnFire());
        var chest = equip(player, EquipmentSlot.CHEST, "quantum_chestplate", 800);
        tick(player);
        check.accept(
                "quantum-chest-extinguishes",
                !player.isOnFire() && PortableGear.stored(chest) == 0);
        check.accept(
                "quantum-walk-costs-zero",
                PortableGear.stored(leggings) == 8000
                        && player.getAttributeValue(Attributes.MOVEMENT_SPEED) == base);
        player.setSprinting(true);
        for (int tick = 0; tick < 10; tick++) tick(player);
        check.accept(
                "quantum-sprints-at-400-fe-per-tick",
                player.getAttributeValue(Attributes.MOVEMENT_SPEED) > base
                        && PortableGear.stored(leggings) == 4000);
        player.setSprinting(false);
        player.removeEffect(MobEffects.WITHER);
        tick(player);

        var quantumBoots = equip(player, EquipmentSlot.FEET, "quantum_boots", 36000);
        player.setDeltaMovement(0, 0, 0);
        ArmorEffects.boost(player);
        check.accept(
                "grounded-quantum-boost-costs-zero", PortableGear.stored(quantumBoots) == 36000);
        player.setDeltaMovement(0, 0.42, 0);
        ArmorEffects.boost(player);
        check.accept(
                "boosted-takeoff-costs-16000-fe",
                PortableGear.stored(quantumBoots) == 20000 && player.getDeltaMovement().y > 0.42);
        var at = new BlockPos(21, 125, 21);
        player.setPos(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
        var water = BlockPos.containing(player.getEyePosition());
        level.setBlockAndUpdate(water, Blocks.WATER.defaultBlockState());
        player.setAirSupply(5);
        var poweredHelmet = equip(player, EquipmentSlot.HEAD, "quantum_helmet", 16000);
        tick(player);
        check.accept(
                "submerged-quantum-breath-costs-4000-fe",
                player.getAirSupply() == player.getMaxAirSupply()
                        && PortableGear.stored(poweredHelmet) == 12000);
        player.setAirSupply(5);
        equip(player, EquipmentSlot.HEAD, "quantum_helmet", 0);
        tick(player);
        check.accept("empty-quantum-helmet-leaves-breath-alone", player.getAirSupply() == 5);
        level.setBlockAndUpdate(water, Blocks.AIR.defaultBlockState());

        equip(player, EquipmentSlot.HEAD, "solar_helmet", 0);
        var pack = equip(player, EquipmentSlot.CHEST, "batpack", 0);
        player.setPos(20.5, 125, 21.5);
        tick(player);
        check.accept("sky-exposed-solar-helmet-charges-four-fe", PortableGear.stored(pack) == 4);
        player.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
        equip(player, EquipmentSlot.FEET, "static_boots", 0);
        player.setOnGround(true);
        tick(player);
        for (int stride = 0; stride < 10; stride++) {
            player.setPos(player.getX() + 1, player.getY(), player.getZ());
            tick(player);
        }
        check.accept("static-boots-charge-eight-fe-on-ten-blocks", PortableGear.stored(pack) == 12);
        for (var slot :
                new EquipmentSlot[] {
                    EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
                }) {
            player.setItemSlot(slot, ItemStack.EMPTY);
        }
        player.getFoodData().setFoodLevel(20);
        player.setHealth(20);
        mountedPack(level, player, check);
        var priorDifficulty = level.getDifficulty();
        level.getServer().setDifficulty(net.minecraft.world.Difficulty.NORMAL, true);
        poweredImpact(level, player, "nano", 50000, check);
        poweredImpact(level, player, "quantum", 200000, check);
        level.getServer().setDifficulty(priorDifficulty, true);
        miningAndNightVision(level, player, check);
        ElectricArmorChecks.goggles(
                level,
                player,
                equip(player, EquipmentSlot.HEAD, "night_vision_goggles", 1600),
                PortableGear::stored,
                ArmorChecks::tick,
                check);
        killBoundary(level, check);
    }

    private static void mountedPack(
            ServerLevel level, ServerPlayer player, BiConsumer<String, Boolean> check) {
        var hv = new ItemStack(NativeGameplayFixture.item("high_voltage_electric_jetpack"));
        var quantum = new ItemStack(NativeGameplayFixture.item("quantum_chestplate"));
        PortableGear.restoreEnergy(hv, 3_999_999);
        PortableGear.restoreEnergy(quantum, 48_000_000);
        var fitted =
                NativeArmorCheckAccess.craft(
                        level,
                        CraftingInput.of(
                                2,
                                2,
                                List.of(
                                        quantum,
                                        hv,
                                        new ItemStack(
                                                NativeGameplayFixture.item(
                                                        "jetpack_attachment_plate")),
                                        ItemStack.EMPTY)));
        check.accept(
                "high-voltage-mount-retains-two-reservoirs",
                fitted.is(quantum.getItem())
                        && JetpackMount.energy(fitted) == 3_999_999
                        && PortableGear.stored(fitted) == 48_000_000
                        && com.machinera.mhera.power.FeItems.capacity(fitted) == 52_000_000
                        && !com.machinera.mhera.power.FeItems.full(fitted)
                        && com.machinera.mhera.power.FeItems.charge(fitted, 400) == 1
                        && com.machinera.mhera.power.FeItems.full(fitted)
                        && JetpackMount.thrust(fitted, true, false)
                        && JetpackMount.energy(fitted) == 3_999_904
                        && PortableGear.stored(fitted) == 48_000_000);
        var electric = NativeGameplayFixture.item("electric_jetpack");
        var plate = new ItemStack(NativeGameplayFixture.item("jetpack_attachment_plate"));
        var charge = new ItemStack(electric);
        PortableGear.restoreEnergy(charge, 622);
        var armor = new ItemStack(Items.LEATHER_CHESTPLATE);
        armor.setDamageValue(20);
        var craft = CraftingInput.of(2, 2, List.of(armor, plate, charge, ItemStack.EMPTY));
        var chest = NativeArmorCheckAccess.craft(level, craft);
        check.accept(
                "native-jetpack-attachment-preserves-armor-and-fe",
                chest.is(Items.LEATHER_CHESTPLATE)
                        && chest.getDamageValue() == 20
                        && JetpackMount.energy(chest) == 622);
        PortableGear.charge(chest, 120, 1);
        check.accept(
                "attached-pack-independently-charges-and-flies",
                JetpackMount.thrust(chest, true, false) && JetpackMount.energy(chest) == 714);
        player.setItemSlot(EquipmentSlot.CHEST, chest);
        player.invulnerableTime = 0;
        NativeArmorCheckAccess.strike(level, player, 12);
        check.accept(
                "intact-armor-keeps-pack",
                !chest.isEmpty()
                        && JetpackMount.energy(chest) == 714
                        && !player.getInventory().contains(new ItemStack(electric)));
        chest.setDamageValue(chest.getMaxDamage() - 2);
        player.setHealth(20);
        player.invulnerableTime = 0;
        NativeArmorCheckAccess.strike(level, player, 12);
        var inventory = player.getInventory();
        int count = 0;
        double recovered = 0;
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            var stack = inventory.getItem(slot);
            if (stack.is(electric)) {
                count += stack.getCount();
                recovered = PortableGear.stored(stack);
            }
        }
        if (!chest.isEmpty() || count != 1 || recovered != 714) {
            throw new AssertionError(
                    "Broken armor state="
                            + chest
                            + " damage="
                            + chest.getDamageValue()
                            + ", recovered packs="
                            + count
                            + " FE="
                            + recovered);
        }
        check.accept("broken-armor-returns-one-original-pack", true);
        tick(player);
        check.accept("recovery-clears-mounted-identity", !JetpackMount.installed(chest));
    }

    private static final EquipmentSlot[] SUIT_SLOTS = {
        EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };
    private static final String[] SUIT_PARTS = {"helmet", "chestplate", "leggings", "boots"};

    private static java.util.List<ItemStack> suit(ServerPlayer player, String family, int charge) {
        var stacks = new java.util.ArrayList<ItemStack>(4);
        for (int i = 0; i < SUIT_SLOTS.length; i++)
            stacks.add(equip(player, SUIT_SLOTS[i], family + "_" + SUIT_PARTS[i], charge));
        player.doTick();
        return stacks;
    }

    private static void poweredImpact(
            ServerLevel level,
            ServerPlayer player,
            String family,
            int cost,
            BiConsumer<String, Boolean> check) {
        Consumer<String> attack = kind -> NativeArmorCheckAccess.impact(level, player, kind, 10);
        ElectricArmorChecks.protection(
                player,
                family,
                suit(player, family, 0),
                PortableGear::restoreEnergy,
                attack,
                check);
        for (String source : new String[] {"melee", "fire", "fall", "magic", "void"}) {
            var stacks = suit(player, family, 800000);
            player.setHealth(20);
            player.invulnerableTime = 0;
            NativeArmorCheckAccess.impact(level, player, source, 10);
            boolean blocked =
                    player.getHealth() == 20
                            && stacks.stream()
                                    .allMatch(piece -> PortableGear.stored(piece) == 800000 - cost);
            if (!blocked)
                throw new AssertionError(
                        family
                                + " "
                                + source
                                + " health="
                                + player.getHealth()
                                + " charge="
                                + stacks.stream().map(PortableGear::stored).toList()
                                + " invulnerableTicks="
                                + player.invulnerableTime);
            check.accept(family + "-blocks-" + source, true);
        }
        var stacks = suit(player, family, 800000);
        player.setHealth(20);
        player.invulnerableTime = 0;
        NativeArmorCheckAccess.impact(level, player, "magic", 25);
        check.accept(family + "-blocks-lethal-damage", player.getHealth() == 20);

        stacks = suit(player, family, cost / 2);
        player.setHealth(20);
        player.invulnerableTime = 0;
        NativeArmorCheckAccess.impact(level, player, "magic", 10);
        check.accept(
                family + "-low-energy-leaves-damage",
                player.getHealth() < 20
                        && player.getHealth() > 10
                        && stacks.stream().allMatch(piece -> PortableGear.stored(piece) == 0));

        stacks = suit(player, family, 800000);
        PortableGear.restoreEnergy(stacks.get(0), 0);
        player.setHealth(20);
        player.invulnerableTime = 0;
        NativeArmorCheckAccess.impact(level, player, "magic", 10);
        check.accept(
                family + "-one-empty-piece-leaves-one-quarter-damage",
                Math.abs(player.getHealth() - 17.5F) < 0.0001F
                        && PortableGear.stored(stacks.get(0)) == 0
                        && stacks.subList(1, 4).stream()
                                .allMatch(piece -> PortableGear.stored(piece) == 800000 - cost));

        stacks = suit(player, family, 800000);
        var mixed =
                equip(
                        player,
                        EquipmentSlot.HEAD,
                        (family.equals("nano") ? "quantum" : "nano") + "_helmet",
                        800000);
        player.setHealth(20);
        player.invulnerableTime = 0;
        NativeArmorCheckAccess.impact(level, player, "magic", 10);
        int otherCost = family.equals("nano") ? 200000 : 50000;
        check.accept(
                family + "-mixed-suit-absorbs-per-piece",
                player.getHealth() == 20
                        && PortableGear.stored(mixed) == 800000 - otherCost
                        && stacks.subList(1, 4).stream()
                                .allMatch(piece -> PortableGear.stored(piece) == 800000 - cost));
        ElectricArmorChecks.mixed(player, family, attack, check);

        stacks = suit(player, family, 800000);
        player.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
        player.setHealth(20);
        player.invulnerableTime = 0;
        NativeArmorCheckAccess.impact(level, player, "magic", 10);
        check.accept(
                family + "-incomplete-suit-absorbs-three-quarters",
                Math.abs(player.getHealth() - 17.5F) < 0.0001F
                        && stacks.subList(1, 4).stream()
                                .allMatch(piece -> PortableGear.stored(piece) == 800000 - cost));

        stacks = suit(player, family, 800000);
        player.setHealth(20);
        player.invulnerableTime = 0;
        NativeArmorCheckAccess.impact(level, player, "melee", 10);
        double spent = PortableGear.stored(stacks.get(0));
        NativeArmorCheckAccess.impact(level, player, "melee", 10);
        check.accept(
                family + "-hurt-cooldown-does-not-charge-twice",
                stacks.stream().allMatch(piece -> PortableGear.stored(piece) == spent));
    }

    private static void miningAndNightVision(
            ServerLevel level, ServerPlayer player, BiConsumer<String, Boolean> check) {
        suit(player, "quantum", 200000);
        check.accept(
                "quantum-vision-no-potion",
                ArmorEffects.poweredQuantum(player)
                        && ArmorEffects.nightVision(player, level)
                        && !player.hasEffect(MobEffects.NIGHT_VISION));
        float boosted = NativeArmorCheckAccess.miningSpeed(player);
        float boostedProgress =
                Blocks.STONE
                        .defaultBlockState()
                        .getDestroyProgress(player, level, player.blockPosition());
        player.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
        float normal = NativeArmorCheckAccess.miningSpeed(player);
        float normalProgress =
                Blocks.STONE
                        .defaultBlockState()
                        .getDestroyProgress(player, level, player.blockPosition());
        check.accept(
                "quantum-native-break-progress-one-point-four",
                normalProgress > 0 && Math.abs(boostedProgress - normalProgress * 1.4F) < 0.0001F);
        check.accept(
                "quantum-mining-speed-one-point-four", Math.abs(boosted - normal * 1.4F) < 0.0001F);
        check.accept(
                "quantum-effect-stops-on-removal",
                !ArmorEffects.poweredQuantum(player) && !ArmorEffects.nightVision(player, level));
        player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 200));
        suit(player, "quantum", 200000);
        player.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
        tick(player);
        check.accept("player-night-vision-is-preserved", player.hasEffect(MobEffects.NIGHT_VISION));
        player.removeEffect(MobEffects.NIGHT_VISION);
    }

    private static void killBoundary(ServerLevel level, BiConsumer<String, Boolean> check) {
        var player = NativeArmorCheckAccess.player(level);
        suit(player, "quantum", 800000);
        NativeArmorCheckAccess.kill(level, player);
        check.accept("administrative-native-kill-still-kills", !player.isAlive());
    }

    private static ItemStack equip(ServerPlayer player, EquipmentSlot slot, String id, int charge) {
        var equipment = new ItemStack(NativeGameplayFixture.item(id));
        if (charge > 0) equipment.set(EnergyTierChecks.energyComponent(), (long) charge);
        player.setItemSlot(slot, equipment);
        return equipment;
    }

    private static void tick(ServerPlayer player) {
        NeoForge.EVENT_BUS.post(new PlayerTickEvent.Post(player));
    }
}
