package com.machinera.mhera.power;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/** The mask belongs to this conductor instance and disappears with it. */
final class CableMasks {
    private static final String KEY = "mhera_closed_ports";

    private CableMasks() {}

    static int get(ServerLevel level, BlockPos pos) {
        var node = level.getBlockEntity(pos);
        return node instanceof CableSides.Cache ? node.getPersistentData().getInt(KEY) & 63 : 0;
    }

    static boolean set(ServerLevel level, BlockPos pos, int mask) {
        if (!level.hasChunkAt(pos)) return false;
        var node = level.getBlockEntity(pos);
        if (!(node instanceof CableSides.Cache)) return false;
        if (mask == 0) node.getPersistentData().remove(KEY);
        else node.getPersistentData().putInt(KEY, mask & 63);
        node.setChanged();
        return true;
    }

    static void invalidate(ServerLevel level, BlockPos pos) {
        if (level.hasChunkAt(pos) && level.getBlockEntity(pos) instanceof CableSides.Cache cache) {
            cache.invalidateEnergy();
        }
    }
}
