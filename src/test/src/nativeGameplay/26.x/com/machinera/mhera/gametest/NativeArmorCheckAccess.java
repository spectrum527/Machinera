package com.machinera.mhera.gametest;

import com.mojang.authlib.GameProfile;
import java.util.UUID;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.EntityHitResult;
import net.neoforged.neoforge.common.util.FakePlayer;

final class NativeArmorCheckAccess {
    private NativeArmorCheckAccess() {}

    static ServerPlayer player(ServerLevel level) {
        return new FakePlayer(level, new GameProfile(UUID.randomUUID(), "IC2ArmorQA")) {
            @Override
            public boolean isInvulnerableTo(ServerLevel world, DamageSource source) {
                return false;
            }
        };
    }

    static void fire(ServerLevel level, ServerPlayer player) {
        player.hurtServer(level, player.damageSources().inFire(), 2);
    }

    static void strike(ServerLevel level, ServerPlayer player, float amount) {
        player.hurtServer(level, player.damageSources().cactus(), amount);
    }

    static void impact(ServerLevel level, ServerPlayer player, String kind, float amount) {
        if (kind.equals("punch")) {
            var bow = new ItemStack(Items.BOW);
            bow.enchant(
                    level.registryAccess()
                            .lookupOrThrow(Registries.ENCHANTMENT)
                            .getOrThrow(Enchantments.PUNCH),
                    2);
            new Arrow(
                    level,
                    player.getX() - 2,
                    player.getY(),
                    player.getZ(),
                    new ItemStack(Items.ARROW),
                    bow) {
                void hit() {
                    setDeltaMovement(1, 0, 0);
                    onHitEntity(new EntityHitResult(player));
                }
            }.hit();
            return;
        }
        var source =
                switch (kind) {
                    case "melee" ->
                            player.damageSources()
                                    .mobAttack(
                                            new net.minecraft.world.entity.monster.zombie.Zombie(
                                                    level));
                    case "fire" -> player.damageSources().inFire();
                    case "fall" -> player.damageSources().fall();
                    case "magic" -> player.damageSources().magic();
                    case "void" -> player.damageSources().fellOutOfWorld();
                    default -> player.damageSources().cactus();
                };
        player.hurtServer(level, source, amount);
    }

    static void kill(ServerLevel level, ServerPlayer player) {
        player.kill(level);
    }

    static float miningSpeed(ServerPlayer player) {
        return player.getDestroySpeed(Blocks.STONE.defaultBlockState(), player.blockPosition());
    }

    static boolean hasCraft(ServerLevel level, CraftingInput input) {
        return level.getServer()
                .getRecipeManager()
                .getRecipeFor(RecipeType.CRAFTING, input, level)
                .isPresent();
    }

    static ItemStack craft(ServerLevel level, CraftingInput input) {
        return level.getServer()
                .getRecipeManager()
                .getRecipeFor(RecipeType.CRAFTING, input, level)
                .orElseThrow()
                .value()
                .assemble(input);
    }
}
