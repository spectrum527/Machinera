package com.machinera.mhera.fluidtest;

import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.function.ToIntFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Exercises the real bucket, dispenser, and entity contact paths in an isolated server chunk. */
public final class FluidWorldChecks {
    private final ServerLevel level;
    private final BlockPos origin;
    private final BiConsumer<String, Boolean> check;
    private final Supplier<Mob> golem;
    private Mob exposed, flowing, above, protectedMob, leather;
    private Item hydrogen;

    /** Uses a loaded origin near the northwest corner of a test chunk. */
    public FluidWorldChecks(
            ServerLevel level,
            BlockPos origin,
            BiConsumer<String, Boolean> check,
            Supplier<Mob> golem) {
        this.level = level;
        this.origin = origin;
        this.check = check;
        this.golem = golem;
    }

    /** Verifies survival use and prepares a powered dispenser and stationary contact witnesses. */
    public void start(
            ServerPlayer player,
            Function<String, Fluid> fluid,
            Function<String, Item> item,
            ToIntFunction<ItemStack> volume,
            boolean ecolera) {
        for (String path :
                List.of(
                        "air",
                        "biogas",
                        "chlorine",
                        "hydrogen",
                        "oxygen",
                        "steam",
                        "superheated_steam")) {
            checkBucket(player, fluid.apply("mhera:" + path), path, true, volume);
            roundTrip(player, item.apply("tank"), path, volume);
        }
        if (ecolera) {
            for (String path : List.of("water_gas", "natural_gas", "culture_medium")) {
                checkBucket(
                        player,
                        fluid.apply("ecera:" + path),
                        path,
                        !path.equals("culture_medium"),
                        volume);
                if (!path.equals("culture_medium"))
                    roundTrip(player, item.apply("tank"), path, volume);
            }
        }
        checkBucket(player, fluid.apply("mhera:distilled_water"), "distilled-water", false, volume);
        checkBucket(
                player, fluid.apply("mhera:sodium_hydroxide"), "sodium-hydroxide", false, volume);
        var source = level.getBlockState(origin);
        var shallow = source.setValue(LiquidBlock.LEVEL, 6);
        level.setBlockAndUpdate(origin.east(), source);
        exposed = witness(origin, 0);
        flowing = witness(origin.south(5), 0);
        above = witness(origin.east(5).south(5), 0.7);
        level.setBlockAndUpdate(origin.south(5), shallow);
        level.setBlockAndUpdate(origin.east(5).south(5), shallow);
        protectedMob = witness(origin.east(5), 0);
        protectedMob.setItemSlot(EquipmentSlot.HEAD, new ItemStack(item.apply("hazmat_helmet")));
        protectedMob.setItemSlot(
                EquipmentSlot.CHEST, new ItemStack(item.apply("hazmat_chestplate")));
        protectedMob.setItemSlot(EquipmentSlot.LEGS, new ItemStack(item.apply("hazmat_leggings")));
        protectedMob.setItemSlot(EquipmentSlot.FEET, new ItemStack(item.apply("rubber_boots")));
        leather = witness(origin.east(10), 0);
        leather.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.LEATHER_BOOTS));
        level.setBlockAndUpdate(origin.east(5), source);
        level.setBlockAndUpdate(origin.east(10), source);

        var dispenser = origin.south(10);
        level.setBlockAndUpdate(
                dispenser,
                Blocks.DISPENSER
                        .defaultBlockState()
                        .setValue(DispenserBlock.FACING, Direction.EAST));
        hydrogen = fluid.apply("mhera:hydrogen").getBucket();
        ((Container) level.getBlockEntity(dispenser)).setItem(0, new ItemStack(hydrogen));
        level.setBlockAndUpdate(dispenser.west(), Blocks.REDSTONE_BLOCK.defaultBlockState());
    }

    @SuppressWarnings("deprecation")
    private void checkBucket(
            ServerPlayer player,
            Fluid fluid,
            String name,
            boolean gas,
            ToIntFunction<ItemStack> volume) {
        var bucket = (BucketItem) fluid.getBucket();
        var stack = new ItemStack(bucket);
        level.setBlockAndUpdate(origin.below(), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(origin, Blocks.AIR.defaultBlockState());
        player.setPos(origin.getX() + .5, origin.getY() + 1.2, origin.getZ() + .5);
        player.setXRot(90);
        player.setYRot(0);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        player.gameMode.useItem(player, level, stack, InteractionHand.MAIN_HAND);
        var held = player.getItemInHand(InteractionHand.MAIN_HAND);
        check.accept(
                name + "-placement-api",
                fluid.getFluidType().canBePlacedInLevel(level, origin, fluid.defaultFluidState())
                        != gas);
        if (gas) {
            check.accept(
                    name + "-retained",
                    level.isEmptyBlock(origin)
                            && held.is(bucket)
                            && volume.applyAsInt(held) == 1000);
            check.accept(
                    name + "-no-automation-placement",
                    !bucket.emptyContents(null, level, origin, null)
                            && !bucket.emptyContents(null, level, origin, null, held)
                            && level.isEmptyBlock(origin));
        } else {
            check.accept(
                    name + "-pours",
                    level.getFluidState(origin).getType() == fluid && held.is(Items.BUCKET));
        }
    }

    private void roundTrip(
            ServerPlayer player, Item tank, String name, ToIntFunction<ItemStack> volume) {
        var hand = InteractionHand.MAIN_HAND;
        var bucket = player.getItemInHand(hand).getItem();
        level.setBlockAndUpdate(origin, ((BlockItem) tank).getBlock().defaultBlockState());
        var hit =
                new BlockHitResult(
                        Vec3.atCenterOf(origin).add(0, .5, 0), Direction.UP, origin, false);
        player.gameMode.useItemOn(player, level, player.getItemInHand(hand), hand, hit);
        check.accept(name + "-fills-tank", player.getItemInHand(hand).is(Items.BUCKET));
        player.gameMode.useItemOn(player, level, player.getItemInHand(hand), hand, hit);
        var filled = player.getItemInHand(hand);
        check.accept(
                name + "-refills-bucket", filled.is(bucket) && volume.applyAsInt(filled) == 1000);
    }

    private Mob witness(BlockPos pos, double offset) {
        var mob = golem.get();
        mob.setPos(pos.getX() + .5, pos.getY() + offset, pos.getZ() + .5);
        mob.setNoAi(true);
        mob.setNoGravity(true);
        mob.setSilent(true);
        if (!level.addFreshEntity(mob)) throw new AssertionError("Cannot spawn contact witness");
        return mob;
    }

    /** Samples before the first fluid update changes the two shallow pools. */
    public void firstPulse() {
        check.accept(
                "caustic-single-hit-across-sources",
                exposed.getHealth() == 91 && exposed.hasEffect(MobEffects.BLINDNESS));
        check.accept(
                "caustic-flow",
                flowing.getHealth() == 91 && flowing.hasEffect(MobEffects.BLINDNESS));
        check.accept(
                "above-flow-safe",
                above.getHealth() == 100 && !above.hasEffect(MobEffects.BLINDNESS));
        check.accept(
                "caustic-suit",
                protectedMob.getHealth() > 91
                        && protectedMob.getHealth() < 100
                        && !protectedMob.hasEffect(MobEffects.BLINDNESS));
        check.accept(
                "caustic-leather",
                leather.getItemBySlot(EquipmentSlot.FEET).getDamageValue() >= 20);
    }

    /** Checks continued immersion and that dispensing preserves the filled bucket. */
    public void verify() {
        check.accept("caustic-repeats", exposed.getHealth() < 91);
        var dispenser = origin.south(10);
        var stock = (Container) level.getBlockEntity(dispenser);
        boolean dropped =
                !level.getEntitiesOfClass(
                                ItemEntity.class,
                                new AABB(dispenser).inflate(6),
                                entity -> entity.getItem().is(hydrogen))
                        .isEmpty();
        check.accept(
                "dispensed-gas-retained",
                level.isEmptyBlock(dispenser.east()) && (stock.getItem(0).is(hydrogen) || dropped));
    }
}
