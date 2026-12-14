package com.machinera.mhera.power;

import it.unimi.dsi.fastutil.longs.Long2ByteOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;

/** One sparse map per dimension, retaining closed ports in unloaded chunks. */
final class CableMasks extends CableMaskData {
    private final Long2ByteOpenHashMap closed = new Long2ByteOpenHashMap();

    static int get(ServerLevel level, BlockPos pos) {
        return data(level).closed.get(pos.asLong());
    }

    static boolean set(ServerLevel level, BlockPos pos, int mask) {
        var table = data(level);
        if (mask == 0) {
            if (table.closed.remove(pos.asLong()) == 0) return true;
        } else {
            table.closed.put(pos.asLong(), (byte) (mask & 63));
        }
        table.setDirty();
        return true;
    }

    static void invalidate(ServerLevel level, BlockPos pos) {
        level.invalidateCapabilities(pos);
    }

    static CableMasks decode(long[] pairs) {
        if ((pairs.length & 1) != 0)
            throw new IllegalArgumentException("Incomplete cable mask entry");
        var data = new CableMasks();
        for (int i = 0; i < pairs.length; i += 2) {
            long mask = pairs[i + 1];
            if (mask < 1 || mask > 63) throw new IllegalArgumentException("Invalid cable mask");
            data.closed.put(pairs[i], (byte) mask);
        }
        return data;
    }

    @Override
    CompoundTag encode() {
        long[] pairs = new long[closed.size() * 2];
        int i = 0;
        for (var entry : closed.long2ByteEntrySet()) {
            pairs[i++] = entry.getLongKey();
            pairs[i++] = entry.getByteValue();
        }
        var tag = new CompoundTag();
        tag.putLongArray("closed", pairs);
        return tag;
    }
}
