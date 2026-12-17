package com.machinera.mhera.forge.content;

import com.machinera.mhera.forge.ForgeVersion;
import com.machinera.mhera.world.RubberTimberBlock;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SaplingBlock;

final class RubberTree {
    private RubberTree() {}

    static SaplingBlock sapling() {
        return ForgeVersion.rubberSapling();
    }

    static final class Tap extends Item {
        Tap() {
            super(ForgeContent.itemProperties("treetap").durability(16));
        }

        @Override
        public InteractionResult useOn(UseOnContext context) {
            return tap(context, 0);
        }

        static InteractionResult tap(UseOnContext context, int cost) {
            var level = context.getLevel();
            var pos = context.getClickedPos();
            var state = level.getBlockState(pos);
            var drained = RubberTimberBlock.tapped(state, context.getClickedFace());
            if (drained == null) return InteractionResult.PASS;
            var player = context.getPlayer();
            var tool = context.getItemInHand();
            if (player != null && (!player.mayBuild() || !level.mayInteract(player, pos))) {
                return InteractionResult.FAIL;
            }
            if (cost > 0
                    && (player == null
                            || !player.isCreative()
                                    && com.machinera.mhera.forge.equipment.ForgeGear.stored(tool)
                                            < cost)) {
                return InteractionResult.FAIL;
            }
            if (!level.isClientSide) {
                if (!level.setBlockAndUpdate(pos, drained)) {
                    return InteractionResult.FAIL;
                }
                var resin = new ItemStack(ForgeContent.RESIN.get(), 1 + level.random.nextInt(3));
                Block.popResourceFromFace(level, pos, context.getClickedFace(), resin);
                level.playSound(null, pos, SoundEvents.WOOD_HIT, SoundSource.BLOCKS, 1, 1);
                if (player != null) {
                    if (cost == 0) {
                        tool.hurtAndBreak(
                                1, player, holder -> holder.broadcastBreakEvent(context.getHand()));
                    } else if (!player.isCreative()) {
                        com.machinera.mhera.forge.equipment.ForgeGear.spend(tool, cost);
                    }
                }
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
    }
}
