package com.machinera.mhera.power;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

abstract class CableMaskData extends SavedData {
    private static final SavedDataType<CableMasks> TYPE =
            new SavedDataType<>(
                    Identifier.fromNamespaceAndPath("mhera", "cable_sides"),
                    level -> new CableMasks(),
                    level ->
                            CompoundTag.CODEC.xmap(
                                    tag ->
                                            CableMasks.decode(
                                                    tag.getLongArray("closed").orElseThrow()),
                                    CableMasks::encode));

    static CableMasks data(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(TYPE);
    }

    abstract CompoundTag encode();
}
