package com.machinera.mhera.forge.qa;

import com.machinera.mhera.armortest.ElectricArmorChecks;
import com.machinera.mhera.equipment.ArmorEffects;
import com.machinera.mhera.equipment.JetpackMount;
import com.machinera.mhera.forge.equipment.ForgeGear;
import com.machinera.mhera.industrial.Radiation;
import com.mojang.authlib.GameProfile;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.registries.ForgeRegistries;

/** Native equip, player tick, damage and durability checks in the packaged mod. */
final class ForgeArmorChecks {
    private ForgeArmorChecks() {}

    static void run(ServerLevel level, BiConsumer<String, Boolean> check) {
        var profile = new GameProfile(UUID.randomUUID(), "MheraArmorQA");
        var player = new ServerPlayer(level.getServer(), level, profile, null);
        player.connection = new FakePlayer(level, profile).connection;
        player.setPos(20.5, 128, 21.5);
        for (int tick = 0; tick <= 60; tick++) player.tick();
        var boots = equip(player, EquipmentSlot.FEET, "rubber_boots", 0);
        player.setHealth(20);
        player.invulnerableTime = 0;
        player.causeFallDamage(10, 1, DamageSource.FALL);
        check.accept(
                "rubber-boots-fall-ten", player.getHealth() == 20 && boots.getDamageValue() == 4);
        player.causeFallDamage(11, 1, DamageSource.FALL);
        check.accept(
                "rubber-boots-fall-eleven", player.getHealth() < 20 && boots.getDamageValue() == 4);
        player.invulnerableTime = 0;
        player.setHealth(20);
        boots.setDamageValue(60);
        player.causeFallDamage(10, 1, DamageSource.FALL);
        check.accept(
                "rubber-boots-break-absorbing-fall", player.getHealth() == 20 && boots.isEmpty());
        var worn = equip(player, EquipmentSlot.FEET, "rubber_boots", 0);
        worn.setDamageValue(61);
        player.causeFallDamage(10, 1, DamageSource.FALL);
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
        player.hurt(DamageSource.IN_FIRE, 2);
        Radiation.expose(player, 120, 1);
        check.accept("full-hazmat-recognized", ArmorEffects.fullHazmat(player));
        check.accept("complete-hazmat-blocks-radiation", !Radiation.has(player));
        check.accept("complete-hazmat-blocks-fire-damage", player.getHealth() == 20);
        check.accept("complete-hazmat-extinguishes-active-fire", !player.isOnFire());
        player.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
        player.invulnerableTime = 0;
        player.hurt(DamageSource.IN_FIRE, 2);
        Radiation.expose(player, 120, 1);
        check.accept(
                "partial-hazmat-leaves-exposure", player.getHealth() < 20 && Radiation.has(player));
        player.addEffect(new MobEffectInstance(MobEffects.POISON, 120, 0));
        new ItemStack(Items.MILK_BUCKET).finishUsingItem(level, player);
        check.accept(
                "milk-does-not-clear-radiation",
                Radiation.has(player) && !player.hasEffect(MobEffects.POISON));

        // Poison II costs 80,000 FE, radiation costs 40,000 FE and feeding costs 4,000 FE.
        // Wither needs 200,000 FE, so it must remain when this budget is exhausted.
        var helmet = equip(player, EquipmentSlot.HEAD, "quantum_helmet", 124_000);
        equip(player, EquipmentSlot.CHEST, "quantum_chestplate", 0);
        player.setRemainingFireTicks(60);
        player.addEffect(new MobEffectInstance(MobEffects.POISON, 120, 1));
        player.addEffect(new MobEffectInstance(MobEffects.WITHER, 120));
        player.getFoodData().setFoodLevel(15);
        player.getInventory().setItem(10, new ItemStack(item("filled_tin_can")));
        var leggings = equip(player, EquipmentSlot.LEGS, "quantum_leggings", 8_000);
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
                        && player.getInventory().contains(new ItemStack(item("tin_can")))
                        && ForgeGear.stored(helmet) == 0);
        check.accept("quantum-chest-empty-leaves-fire", player.isOnFire());
        var chest = equip(player, EquipmentSlot.CHEST, "quantum_chestplate", 800);
        tick(player);
        check.accept(
                "quantum-chest-extinguishes", !player.isOnFire() && ForgeGear.stored(chest) == 0);
        check.accept(
                "quantum-walk-costs-zero",
                ForgeGear.stored(leggings) == 8_000
                        && player.getAttributeValue(Attributes.MOVEMENT_SPEED) == base);
        player.setSprinting(true);
        for (int tick = 0; tick < 10; tick++) tick(player);
        check.accept(
                "quantum-sprints-at-400-fe-per-tick",
                player.getAttributeValue(Attributes.MOVEMENT_SPEED) > base
                        && ForgeGear.stored(leggings) == 4_000);
        player.setSprinting(false);
        player.removeEffect(MobEffects.WITHER);
        tick(player);

        var quantumBoots = equip(player, EquipmentSlot.FEET, "quantum_boots", 36_000);
        player.setDeltaMovement(0, 0, 0);
        ArmorEffects.boost(player);
        check.accept("grounded-quantum-boost-costs-zero", ForgeGear.stored(quantumBoots) == 36_000);
        player.setDeltaMovement(0, 0.42, 0);
        ArmorEffects.boost(player);
        check.accept(
                "boosted-takeoff-costs-16000-fe",
                ForgeGear.stored(quantumBoots) == 20_000 && player.getDeltaMovement().y > 0.42);
        var at = new BlockPos(21, 125, 21);
        player.setPos(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
        var water = new BlockPos(player.getEyePosition());
        level.setBlockAndUpdate(water, Blocks.WATER.defaultBlockState());
        player.setAirSupply(5);
        var poweredHelmet = equip(player, EquipmentSlot.HEAD, "quantum_helmet", 16_000);
        tick(player);
        check.accept(
                "submerged-quantum-breath-costs-4000-fe",
                player.getAirSupply() == player.getMaxAirSupply()
                        && ForgeGear.stored(poweredHelmet) == 12_000);
        player.setAirSupply(5);
        equip(player, EquipmentSlot.HEAD, "quantum_helmet", 0);
        tick(player);
        check.accept("empty-quantum-helmet-leaves-breath-alone", player.getAirSupply() == 5);
        level.setBlockAndUpdate(water, Blocks.AIR.defaultBlockState());

        equip(player, EquipmentSlot.HEAD, "solar_helmet", 0);
        var pack = equip(player, EquipmentSlot.CHEST, "batpack", 0);
        player.setPos(20.5, 125, 21.5);
        tick(player);
        check.accept("sky-exposed-solar-helmet-charges-four-fe", ForgeGear.stored(pack) == 4);
        player.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
        equip(player, EquipmentSlot.FEET, "static_boots", 0);
        player.setOnGround(true);
        tick(player);
        for (int stride = 0; stride < 10; stride++) {
            player.setPos(player.getX() + 1, player.getY(), player.getZ());
            tick(player);
        }
        check.accept("static-boots-charge-eight-fe-on-ten-blocks", ForgeGear.stored(pack) == 12);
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
        poweredImpact(level, player, "nano", 50_000, check);
        poweredImpact(level, player, "quantum", 200_000, check);
        level.getServer().setDifficulty(priorDifficulty, true);
        miningAndNightVision(level, player, check);
        ElectricArmorChecks.goggles(
                level,
                player,
                equip(player, EquipmentSlot.HEAD, "night_vision_goggles", 1600),
                ForgeGear::stored,
                ForgeArmorChecks::tick,
                check);
        killBoundary(level, check);
    }

    private static void flightTank(
            String path, String id, int capacity, int heat, BiConsumer<String, Boolean> check) {
        var item = new ItemStack(item(path));
        var tank =
                item.getCapability(
                                net.minecraftforge.common.capabilities.ForgeCapabilities
                                        .FLUID_HANDLER_ITEM)
                        .resolve()
                        .orElseThrow();
        var gas = ForgeRegistries.FLUIDS.getValue(new ResourceLocation("mhera", id));
        var fill = net.minecraftforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE;
        var source = (com.machinera.mhera.equipment.FlightTank) item.getItem();
        check.accept(
                "forge-" + path + "-filter",
                tank.fill(
                                        new net.minecraftforge.fluids.FluidStack(
                                                net.minecraft.world.level.material.Fluids.WATER,
                                                1000),
                                        fill)
                                == 0
                        && tank.fill(
                                        new net.minecraftforge.fluids.FluidStack(gas, capacity + 1),
                                        fill)
                                == capacity);
        int cost = source.kind().cost(com.machinera.mhera.content.Jetpack.Mode.NORMAL);
        for (int i = 0; i < 3; i++) {
            var debit = source.fuel(item).pay(cost);
            if (debit == null || !source.withdraw(item, debit))
                throw new AssertionError("charge " + path);
        }
        check.accept(
                "forge-" + path + "-can-fly",
                source.fuel(item.copy()).available() == capacity * heat - 3 * cost);
    }

    private static void mountedPack(
            ServerLevel level, ServerPlayer player, BiConsumer<String, Boolean> check) {
        flightTank("compressed_gas_jetpack", "air", 8000, 1, check);
        flightTank("jetpack", "hydrogen", 30000, 24, check);
        var high = new ItemStack(item("high_voltage_electric_jetpack"));
        var quantum = new ItemStack(item("quantum_chestplate"));
        ForgeGear.restoreEnergy(high, 4_000_000);
        ForgeGear.restoreEnergy(quantum, 48_000_000);
        var mounted =
                JetpackMount.craft(
                        java.util.List.of(
                                high, quantum, new ItemStack(item("jetpack_attachment_plate"))));
        check.accept(
                "forge-hv-mount-keeps-armor-charge",
                JetpackMount.thrust(mounted, false, false)
                        && JetpackMount.energy(mounted) == 3_999_872
                        && ForgeGear.stored(mounted) == 48_000_000
                        && com.machinera.mhera.power.FeItems.capacity(mounted) == 52_000_000);
        var electric = item("electric_jetpack");
        var plate = new ItemStack(item("jetpack_attachment_plate"));
        var charge = new ItemStack(electric);
        ForgeGear.restoreEnergy(charge, 622);
        var armor = new ItemStack(Items.LEATHER_CHESTPLATE);
        armor.setDamageValue(20);
        var craft = new CraftingContainer(player.inventoryMenu, 2, 2);
        craft.setItem(0, armor);
        craft.setItem(1, plate);
        craft.setItem(2, charge);
        var chest =
                level.getRecipeManager()
                        .getRecipeFor(RecipeType.CRAFTING, craft, level)
                        .orElseThrow()
                        .assemble(craft);
        check.accept(
                "native-jetpack-attachment-preserves-armor-and-fe",
                chest.is(Items.LEATHER_CHESTPLATE)
                        && chest.getDamageValue() == 20
                        && JetpackMount.energy(chest) == 622);
        ForgeGear.charge(chest, 120, 1);
        check.accept(
                "attached-pack-independently-charges-and-flies",
                JetpackMount.thrust(chest, true, false) && JetpackMount.energy(chest) == 714);
        player.setItemSlot(EquipmentSlot.CHEST, chest);
        player.invulnerableTime = 0;
        player.hurt(DamageSource.CACTUS, 12);
        check.accept(
                "intact-armor-keeps-pack",
                !chest.isEmpty()
                        && JetpackMount.energy(chest) == 714
                        && !player.getInventory().contains(new ItemStack(electric)));
        chest.setDamageValue(chest.getMaxDamage() - 2);
        player.setHealth(20);
        player.invulnerableTime = 0;
        player.hurt(DamageSource.CACTUS, 12);
        var inventory = player.getInventory();
        int count = 0;
        double recovered = 0;
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            var stack = inventory.getItem(slot);
            if (stack.is(electric)) {
                count += stack.getCount();
                recovered = ForgeGear.stored(stack);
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

    private static ItemStack equip(ServerPlayer player, EquipmentSlot slot, String id, int charge) {
        var equipment = new ItemStack(item(id));
        if (charge > 0) ForgeGear.restoreEnergy(equipment, charge);
        player.setItemSlot(slot, equipment);
        return equipment;
    }

    private static Item item(String path) {
        return ForgeRegistries.ITEMS.getValue(new ResourceLocation("mhera", path));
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
        Consumer<String> attack = kind -> impact(player, kind, 10);
        ElectricArmorChecks.protection(
                player, family, suit(player, family, 0), ForgeGear::restoreEnergy, attack, check);
        for (String source : new String[] {"melee", "fire", "fall", "magic", "void"}) {
            var stacks = suit(player, family, 800_000);
            player.setHealth(20);
            player.invulnerableTime = 0;
            impact(player, source, 10);
            check.accept(
                    family + "-blocks-" + source,
                    player.getHealth() == 20
                            && stacks.stream()
                                    .allMatch(piece -> ForgeGear.stored(piece) == 800_000 - cost));
        }
        var stacks = suit(player, family, 800_000);
        player.setHealth(20);
        player.invulnerableTime = 0;
        impact(player, "magic", 25);
        check.accept(family + "-blocks-lethal-damage", player.getHealth() == 20);

        stacks = suit(player, family, cost / 2);
        player.setHealth(20);
        player.invulnerableTime = 0;
        impact(player, "magic", 10);
        check.accept(
                family + "-low-energy-leaves-damage",
                player.getHealth() < 20
                        && player.getHealth() > 10
                        && stacks.stream().allMatch(piece -> ForgeGear.stored(piece) == 0));

        stacks = suit(player, family, 800_000);
        ForgeGear.restoreEnergy(stacks.get(0), 0);
        player.setHealth(20);
        player.invulnerableTime = 0;
        impact(player, "magic", 10);
        check.accept(
                family + "-one-empty-piece-leaves-one-quarter-damage",
                Math.abs(player.getHealth() - 17.5F) < 0.0001F
                        && ForgeGear.stored(stacks.get(0)) == 0
                        && stacks.subList(1, 4).stream()
                                .allMatch(piece -> ForgeGear.stored(piece) == 800_000 - cost));

        stacks = suit(player, family, 800_000);
        var mixed =
                equip(
                        player,
                        EquipmentSlot.HEAD,
                        (family.equals("nano") ? "quantum" : "nano") + "_helmet",
                        800_000);
        player.setHealth(20);
        player.invulnerableTime = 0;
        impact(player, "magic", 10);
        int otherCost = family.equals("nano") ? 200_000 : 50_000;
        check.accept(
                family + "-mixed-suit-absorbs-per-piece",
                player.getHealth() == 20
                        && ForgeGear.stored(mixed) == 800_000 - otherCost
                        && stacks.subList(1, 4).stream()
                                .allMatch(piece -> ForgeGear.stored(piece) == 800_000 - cost));
        ElectricArmorChecks.mixed(player, family, attack, check);

        stacks = suit(player, family, 800_000);
        player.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
        player.setHealth(20);
        player.invulnerableTime = 0;
        impact(player, "magic", 10);
        check.accept(
                family + "-incomplete-suit-absorbs-three-quarters",
                Math.abs(player.getHealth() - 17.5F) < 0.0001F
                        && stacks.subList(1, 4).stream()
                                .allMatch(piece -> ForgeGear.stored(piece) == 800_000 - cost));

        stacks = suit(player, family, 800_000);
        player.setHealth(20);
        player.invulnerableTime = 0;
        impact(player, "melee", 10);
        double spent = ForgeGear.stored(stacks.get(0));
        impact(player, "melee", 10);
        check.accept(
                family + "-hurt-cooldown-does-not-charge-twice",
                stacks.stream().allMatch(piece -> ForgeGear.stored(piece) == spent));
    }

    private static void miningAndNightVision(
            ServerLevel level, ServerPlayer player, BiConsumer<String, Boolean> check) {
        suit(player, "quantum", 200_000);
        check.accept(
                "quantum-vision-no-potion",
                ArmorEffects.poweredQuantum(player)
                        && ArmorEffects.nightVision(player, level)
                        && !player.hasEffect(MobEffects.NIGHT_VISION));
        float boosted =
                player.getDigSpeed(Blocks.STONE.defaultBlockState(), player.blockPosition());
        float boostedProgress =
                Blocks.STONE
                        .defaultBlockState()
                        .getDestroyProgress(player, level, player.blockPosition());
        player.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
        float normal = player.getDigSpeed(Blocks.STONE.defaultBlockState(), player.blockPosition());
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
        suit(player, "quantum", 200_000);
        player.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
        tick(player);
        check.accept("player-night-vision-is-preserved", player.hasEffect(MobEffects.NIGHT_VISION));
        player.removeEffect(MobEffects.NIGHT_VISION);
    }

    private static void killBoundary(ServerLevel level, BiConsumer<String, Boolean> check) {
        var profile = new GameProfile(UUID.randomUUID(), "MheraKillQA");
        var player = new ServerPlayer(level.getServer(), level, profile, null);
        player.connection = new FakePlayer(level, profile).connection;
        suit(player, "quantum", 800_000);
        player.kill();
        check.accept("administrative-native-kill-still-kills", !player.isAlive());
    }

    private static void impact(ServerPlayer player, String kind, float amount) {
        if (kind.equals("punch")) {
            new Arrow(player.getLevel(), player.getX() - 2, player.getY(), player.getZ()) {
                void hit() {
                    setKnockback(2);
                    setDeltaMovement(1, 0, 0);
                    onHitEntity(new EntityHitResult(player));
                }
            }.hit();
            return;
        }
        var source =
                switch (kind) {
                    case "melee" ->
                            DamageSource.mobAttack(
                                    new net.minecraft.world.entity.monster.Zombie(
                                            player.getLevel()));
                    case "fire" -> DamageSource.IN_FIRE;
                    case "fall" -> DamageSource.FALL;
                    case "magic" -> DamageSource.MAGIC;
                    case "void" -> DamageSource.OUT_OF_WORLD;
                    default -> DamageSource.CACTUS;
                };
        player.hurt(source, amount);
    }

    private static void tick(ServerPlayer player) {
        MinecraftForge.EVENT_BUS.post(new TickEvent.PlayerTickEvent(TickEvent.Phase.END, player));
    }
}
