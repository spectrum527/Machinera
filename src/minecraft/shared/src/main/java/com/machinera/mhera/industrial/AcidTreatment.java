package com.machinera.mhera.industrial;

import com.machinera.mhera.logistics.CellFamily;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.SlabType;

/**
 * Measured, player-initiated use of acid cells. No terrain reaction is triggered by flowing fluid.
 */
public final class AcidTreatment {
    private static final String ACID = "mhera:sulfuric_acid";

    private AcidTreatment() {}

    /** Handles a deliberate crouch-use with a universal cell on calcite or unwaxed copper. */
    public static boolean use(UseOnContext context) {
        var player = context.getPlayer();
        if (player == null
                || player.isSpectator()
                || !player.isShiftKeyDown()
                || context.getHand() != InteractionHand.MAIN_HAND) return false;
        var world = context.getLevel();
        var pos = context.getClickedPos();
        var state = world.getBlockState(pos);
        String id = WorkshopPlatform.blockId(state.getBlock());
        boolean calcite = state.is(Blocks.CALCITE);
        int cost = 200;
        String product = "";
        if (!calcite) {
            int split = id.indexOf('_');
            if (split < 0 || !id.startsWith("minecraft:")) return false;
            int batch =
                    switch (id.substring(10, split)) {
                        case "exposed" -> 50;
                        case "weathered" -> 100;
                        case "oxidized" -> 150;
                        default -> 0;
                    };
            if (batch == 0) return false;
            String shape = id.substring(split + 1);
            if (!shape.contains("copper") && !shape.equals("lightning_rod")) return false;
            product = "minecraft:" + (shape.equals("copper") ? "copper_block" : shape);
            int units =
                    state.hasProperty(BlockStateProperties.SLAB_TYPE)
                                    && state.getValue(BlockStateProperties.SLAB_TYPE)
                                            == SlabType.DOUBLE
                            ? 2
                            : 1;
            // Whole millibuckets only. Never undercut the eight-piece pool recipe.
            cost = (batch * units + 7) / 8;
        }
        var held = context.getItemInHand();
        var acid = draw(held, ACID, cost);
        if (acid == null) return false;
        if (!(world instanceof ServerLevel level)) return true;
        if (!mayTreat(level, player, pos, context.getClickedFace(), held)) return true;
        if (calcite) {
            var waterCell = player.getOffhandItem();
            var water = draw(waterCell, "minecraft:water", 200);
            if (water == null) {
                player.sendSystemMessage(Component.translatable("message.mhera.acid.need_water"));
                return true;
            }
            if (!level.removeBlock(pos, false)) return true;
            ChemicalPoolNode.replaceHeldContainer(
                    player, InteractionHand.OFF_HAND, waterCell, water);
            var gypsum = WorkshopPlatform.stack("mhera:gypsum_dust", 2);
            if (!player.getInventory().add(gypsum)) player.drop(gypsum, false);
        } else {
            // Never replace block entities (inventories and statues must retain their data).
            if (state.hasBlockEntity()
                    || !(WorkshopPlatform.stack(product, 1).getItem() instanceof BlockItem clean))
                return true;
            var output = clean.getBlock();
            if (state.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF)) {
                var half = state.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF);
                BlockPos other = half == DoubleBlockHalf.LOWER ? pos.above() : pos.below();
                if (!mayTreat(level, player, other, context.getClickedFace(), held)) return true;
                var pair = level.getBlockState(other);
                if (!pair.is(state.getBlock())
                        || pair.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF) == half)
                    return true;
                // Replace both halves before exposing either to neighbor shape updates.
                if (!level.setBlock(other, output.withPropertiesOf(pair), 18)) return true;
                if (!level.setBlock(pos, output.withPropertiesOf(state), 18)) {
                    level.setBlock(other, pair, 18);
                    return true;
                }
            } else if (!level.setBlockAndUpdate(pos, output.withPropertiesOf(state))) return true;
        }
        ChemicalPoolNode.replaceHeldContainer(player, InteractionHand.MAIN_HAND, held, acid);
        return true;
    }

    private static boolean mayTreat(
            ServerLevel level, Player player, BlockPos pos, Direction face, ItemStack stack) {
        return level.hasChunkAt(pos)
                && player.mayBuild()
                && level.mayInteract(player, pos)
                && player.mayUseItemAt(pos, face, stack);
    }

    private static ItemStack draw(ItemStack stack, String id, int volume) {
        if (stack.isEmpty()
                || CellFamily.of(WorkshopPlatform.itemId(stack)) != CellFamily.UNIVERSAL)
            return null;
        // Native container bridges operate on a single copy, leaving both hands untouched on
        // failure.
        var result = WorkshopPlatform.drainPartialContainer(new WorkshopNode.Tank(volume), stack);
        return result != null
                        && result.liquid().id().equals(id)
                        && result.liquid().amount() == volume
                ? result.stack()
                : null;
    }
}
