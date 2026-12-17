package com.machinera.mhera.gameplay;

import com.machinera.mhera.world.RubberTimberBlock;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SaplingBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

final class RubberLogBlock {
    private RubberLogBlock() {}

    static void register(DeferredRegister.Blocks blocks, DeferredRegister.Items items) {
        var log =
                NativeGameplay.block(
                        blocks,
                        "rubber_log",
                        RubberTimberBlock::new,
                        () -> Block.Properties.ofFullCopy(Blocks.OAK_LOG));
        var leaves =
                NativeGameplay.block(
                        blocks,
                        "rubber_leaves",
                        NativeGameplay::rubberLeaves,
                        () -> Block.Properties.ofFullCopy(Blocks.OAK_LEAVES));
        var sapling =
                NativeGameplay.block(
                        blocks,
                        "rubber_sapling",
                        properties -> new SaplingBlock(NativeGameplay.rubberTree(), properties),
                        () -> Block.Properties.ofFullCopy(Blocks.OAK_SAPLING));
        items.registerSimpleBlockItem(log);
        items.registerSimpleBlockItem(leaves);
        items.registerSimpleBlockItem(sapling);
    }

    static final class Treetap extends Item {
        Treetap(Properties properties) {
            super(properties);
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
            if (player != null && (!player.mayBuild() || !level.mayInteract(player, pos))) {
                return InteractionResult.FAIL;
            }
            var tool = context.getItemInHand();
            if (cost > 0
                    && (player == null
                            || !player.isCreative() && PortableGear.stored(tool) < cost)) {
                return InteractionResult.FAIL;
            }
            if (level instanceof ServerLevel server) {
                if (!server.setBlockAndUpdate(pos, drained)) {
                    return InteractionResult.PASS;
                }
                var resin =
                        new ItemStack(
                                IndustrialContent.RESIN.get(), 1 + server.getRandom().nextInt(3));
                if (player == null || !player.getInventory().add(resin)) {
                    Block.popResource(server, pos.relative(context.getClickedFace()), resin);
                }
                if (player != null) {
                    if (cost == 0) {
                        tool.hurtAndBreak(
                                1,
                                player,
                                context.getHand() == InteractionHand.MAIN_HAND
                                        ? EquipmentSlot.MAINHAND
                                        : EquipmentSlot.OFFHAND);
                    } else if (!player.isCreative()) {
                        PortableGear.spend(tool, cost);
                    }
                }
                server.playSound(null, pos, SoundEvents.AXE_STRIP, SoundSource.BLOCKS, 0.8F, 1.1F);
            }
            return InteractionResult.SUCCESS;
        }
    }
}
