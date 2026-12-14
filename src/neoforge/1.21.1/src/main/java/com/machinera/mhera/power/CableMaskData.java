package com.machinera.mhera.power;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

abstract class CableMaskData extends SavedData {
    private static final Factory<CableMasks> TYPE =
            new Factory<>(
                    CableMasks::new,
                    (tag, registries) -> CableMasks.decode(tag.getLongArray("closed")));

    static CableMasks data(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(TYPE, "mhera_cable_sides");
    }

    abstract CompoundTag encode();

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        return tag.merge(encode());
    }
}
