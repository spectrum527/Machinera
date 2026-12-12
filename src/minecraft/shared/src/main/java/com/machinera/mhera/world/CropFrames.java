package com.machinera.mhera.world;

import com.machinera.mhera.api.crop.CropEngine;
import com.machinera.mhera.api.crop.FrameDefinition;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Custom supports use an explicit sneak-use gesture. Vanilla crop sticks retain block placement.
 */
public final class CropFrames {
    private CropFrames() {}

    static boolean soil(FrameDefinition frame, BlockState below) {
        if (frame == null
                || !(frame.data().get("soil") instanceof Map<?, ?> soil)
                || soil.isEmpty()) return below.is(Blocks.FARMLAND);
        return (soil.get("block") instanceof String id
                        && ("minecraft:farmland".equals(id)
                                ? below.is(Blocks.FARMLAND)
                                : id.equals(WorldNative.blockId(below.getBlock()))))
                || (soil.get("tag") instanceof String tag && WorldNative.blockTagged(below, tag));
    }

    static boolean use(
            Level level, Player player, InteractionHand hand, BlockPos pos, Direction side) {
        var stack = player.getItemInHand(hand);
        if (stack.isEmpty()) return false;
        String id = WorldNative.itemId(stack);
        var catalog = CropData.catalog();
        if (level.getBlockState(pos).getBlock() instanceof CropBlock) {
            if (!(level.getBlockEntity(pos) instanceof CropPlot plot)) return false;
            var frame = catalog.frame(plot.frameId());
            if (frame == null
                    || !frame.second().equals(id)
                    || plot.crossed()
                    || !plot.speciesId().isEmpty()
                    || !plot.available()) return false;
            if (level instanceof ServerLevel server) {
                var context = plot.context(server);
                if (player.mayUseItemAt(pos, side, stack)
                        && CropEngine.action(context, "cross_sticks", id, Map.of()).allowed()
                        && level.setBlockAndUpdate(
                                pos, plot.getBlockState().setValue(CropBlock.CROSSED, true))) {
                    if (!player.isCreative()) stack.shrink(1);
                    plot.crossedWith(id);
                    CropEngine.committed(context, "cross_sticks");
                }
            }
            return true;
        }
        if (side != Direction.UP || !player.isShiftKeyDown() || id.equals(CropLegacy.FRAME))
            return false;
        var target = pos.above();
        if (!level.getBlockState(target).isAir()
                || !level.mayInteract(player, target)
                || !player.mayUseItemAt(target, side, stack)) return false;
        for (var frame : catalog.frames().values()) {
            if (!frame.material().equals(id) || !soil(frame, level.getBlockState(pos))) continue;
            if (level instanceof ServerLevel server && place(server, target, frame.id(), false)) {
                if (!player.isCreative()) stack.shrink(1);
            }
            return true;
        }
        return false;
    }

    /** Place a frame on suitable soil for a server-side caller that owns the materials. */
    public static boolean place(ServerLevel server, BlockPos pos, String id, boolean crossed) {
        if (!server.getServer().isSameThread()
                || !server.hasChunkAt(pos)
                || !server.getBlockState(pos).isAir()) return false;
        var frame = CropData.catalog().frame(id);
        if (!CropData.frameAvailable(id) || !soil(frame, server.getBlockState(pos.below())))
            return false;
        var block =
                WorldNative.block(
                        id.equals(CropLegacy.FRAME) ? CropLegacy.FRAME : CropLegacy.CARRIER);
        if (!server.setBlockAndUpdate(
                        pos, block.defaultBlockState().setValue(CropBlock.CROSSED, crossed))
                || !(server.getBlockEntity(pos) instanceof CropPlot plot)) return false;
        plot.initializeFrame(frame);
        return true;
    }

    static ItemStack refund(String id, int count) {
        var item = WorldNative.item(id);
        if (item == null || item == Items.AIR) item = WorldNative.item(CropLegacy.FRAME);
        return new ItemStack(item, count);
    }
}
