package com.machinera.mhera.industrial;

import net.minecraft.network.protocol.game.ClientboundSetHealthPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** One serving of tinned food is eaten immediately without a container remainder. */
public final class CannedFood {
    static final int MAX_FOOD_LEVEL = 20;
    static final float MAX_SATURATION_LEVEL = 20.0F;

    private CannedFood() {}

    /**
     * Returns whether a player with the given hunger and saturation can benefit from eating a
     * filled tin can. Full hunger is still accepted whenever saturation is below its maximum.
     */
    static boolean canConsume(int foodLevel, float saturationLevel) {
        return foodLevel < MAX_FOOD_LEVEL || saturationLevel < MAX_SATURATION_LEVEL;
    }

    /**
     * Feeds a player who needs either hunger or saturation and consumes one tin on the server.
     * Client-side checks allow use whenever the player is not invulnerable because vanilla does not
     * continuously synchronize intermediate saturation drain while hunger remains full.
     */
    public static boolean eat(Level level, Player player, ItemStack stack) {
        if (!player.canEat(true)) return false;
        if (level instanceof ServerLevel) {
            var food = player.getFoodData();
            if (!canConsume(food.getFoodLevel(), food.getSaturationLevel())) {
                return false;
            }
            food.eat(1, 0.6F);
            player.awardStat(Stats.ITEM_USED.get(stack.getItem()));
            if (!player.isCreative()) stack.shrink(1);
            if (player instanceof ServerPlayer serverPlayer && serverPlayer.connection != null) {
                serverPlayer.connection.send(
                        new ClientboundSetHealthPacket(
                                serverPlayer.getHealth(),
                                food.getFoodLevel(),
                                food.getSaturationLevel()));
            }
        }
        return true;
    }
}
