package com.machinera.mhera.migration;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import net.minecraft.nbt.*;
import net.neoforged.fml.ModList;

/** Bindings to the loader inventory and this version's NBT APIs. */
final class MigrationHost {
    static final String LOADER = "neoforge";

    static Map<String, String> mods() {
        var result = new HashMap<String, String>();
        for (var info : ModList.get().getMods())
            result.put(info.getModId(), info.getVersion().toString());
        return result;
    }

    static Set<String> keys(CompoundTag tag) {
        return tag.getAllKeys();
    }

    static Number number(NumericTag tag) {
        return tag.getAsNumber();
    }

    static String string(StringTag tag) {
        return tag.getAsString();
    }

    static CompoundTag parse(String text) throws CommandSyntaxException {
        return TagParser.parseTag(text);
    }

    static NbtAccounter budget() {
        return NbtAccounter.create(4L * AnvilMigration.LIMIT);
    }
}
