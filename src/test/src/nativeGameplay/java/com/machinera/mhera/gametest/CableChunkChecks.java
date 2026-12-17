package com.machinera.mhera.gametest;

import com.machinera.mhera.power.WorldPowerStorage;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** Keep both ends loaded while a cached line loses and regains its middle chunks. */
final class CableChunkChecks {
    private static final BlockPos ENTRY = new BlockPos(802, 115, 804);
    private static final BlockPos MIDDLE = ENTRY.east(72);
    private static final BlockPos SINK = ENTRY.east(144);
    private final ServerLevel level;
    private final BiConsumer<String, Boolean> check;
    private boolean primed;
    private boolean reconnecting;

    CableChunkChecks(ServerLevel level, BiConsumer<String, Boolean> check) {
        this.level = level;
        this.check = check;
        forceLine(true, true);
        var wire = NativeGameplayFixture.block("glass_fibre_cable").defaultBlockState();
        for (var pos = ENTRY; !pos.equals(SINK); pos = pos.east()) {
            level.setBlockAndUpdate(pos, wire);
        }
        var storage = NativeGameplayFixture.block("mfsu").defaultBlockState();
        level.setBlockAndUpdate(
                SINK, storage.setValue(BlockStateProperties.FACING, Direction.EAST));
    }

    private void forceLine(boolean forced, boolean includeEnds) {
        int first = ENTRY.getX() >> 4;
        int last = SINK.getX() >> 4;
        int z = ENTRY.getZ() >> 4;
        for (int x = first; x <= last; x++) {
            if (!includeEnds && (x == first || x == last)) continue;
            level.setChunkForced(x, z, forced);
            if (forced) level.getChunk(x, z);
        }
    }

    private int send(boolean simulate) {
        return NativeTransferAccess.fe(level, ENTRY, Direction.WEST, true, 128, simulate);
    }

    boolean tick() {
        if (!level.isPositionEntityTicking(ENTRY) || !level.isPositionEntityTicking(SINK)) {
            return false;
        }
        var sink = (WorldPowerStorage) level.getBlockEntity(SINK);
        if (!primed) {
            check.accept(
                    "prime-cross-chunk-path",
                    send(false) == 128 && sink.availableStoredEnergy() == 128);
            primed = true;
            forceLine(false, false);
            return false;
        }
        if (!reconnecting) {
            if (level.hasChunkAt(MIDDLE)) return false;
            check.accept("no-simulated-flow-across-gap", send(true) == 0);
            check.accept(
                    "no-transfer-across-gap",
                    send(false) == 0 && sink.availableStoredEnergy() == 128);
            check.accept("routing-does-not-load-gap", !level.hasChunkAt(MIDDLE));
            forceLine(true, false);
            reconnecting = true;
            return false;
        }
        check.accept(
                "restored-cross-chunk-path",
                send(false) == 128 && sink.availableStoredEnergy() == 256);
        forceLine(false, true);
        return true;
    }
}
