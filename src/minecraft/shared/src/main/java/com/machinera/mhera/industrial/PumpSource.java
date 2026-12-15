package com.machinera.mhera.industrial;

import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Per-pump connectivity check. Only the loaded blocks needed to prove the result are cached. */
final class PumpSource {
    private static final Direction[] SIDES = Direction.values();
    private long intake;
    private int threshold;
    private boolean large;
    private long[] positions;

    /** Called only for a confirmed world source when a whole bucket is ready to transfer. */
    static boolean preserve(
            WorkshopNode node, ServerLevel level, BlockPos input, BlockState state) {
        if (!state.is(Blocks.WATER) && !state.is(Blocks.LAVA)) return false;
        int required = PowerSettings.pumpSourceThreshold();
        if (required == 0) return false;
        if (node.pumpSource == null) node.pumpSource = new PumpSource();
        return node.pumpSource.connected(
                input,
                required,
                pos -> {
                    var chunk =
                            level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
                    if (chunk == null) return false;
                    var neighbor = chunk.getBlockState(pos);
                    return neighbor.is(state.getBlock()) && neighbor.getFluidState().isSource();
                });
    }

    /** The caller has already checked the intake. Expand only through matching source blocks. */
    boolean connected(BlockPos input, int required, Predicate<BlockPos> source) {
        var cursor = new BlockPos.MutableBlockPos();
        if (positions != null
                && intake == input.asLong()
                && threshold == required
                && stillValid(cursor, source)) return large;

        intake = input.asLong();
        threshold = required;
        var seen = new LongOpenHashSet();
        var sources = new LongArrayList();
        var boundary = new LongArrayList();
        seen.add(intake);
        sources.add(intake);
        for (int i = 0; i < sources.size() && sources.size() < required; i++) {
            long current = sources.getLong(i);
            for (var side : SIDES) {
                cursor.set(current).move(side);
                long next = cursor.asLong();
                if (!seen.add(next)) continue;
                if (source.test(cursor)) {
                    sources.add(next);
                    if (sources.size() == required) break;
                } else {
                    boundary.add(next);
                }
            }
        }
        large = sources.size() >= required;
        positions = (large ? sources : boundary).toLongArray();
        return large;
    }

    private boolean stillValid(BlockPos.MutableBlockPos cursor, Predicate<BlockPos> source) {
        // Connected sources prove a lower bound. An unchanged non-source boundary proves
        // an upper bound even when a small water pool refills the intake between cycles.
        for (long pos : positions) {
            if (source.test(cursor.set(pos)) != large) return false;
        }
        return true;
    }
}
