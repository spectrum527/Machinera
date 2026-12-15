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
        return tag.keySet();
    }

    static Number number(NumericTag tag) {
        return tag.box();
    }

    static String string(StringTag tag) {
        return tag.value();
    }

    static CompoundTag parse(String text) throws CommandSyntaxException {
        return TagParser.parseCompoundFully(text);
    }

    static NbtAccounter budget() {
        return NbtAccounter.create(4L * AnvilMigration.LIMIT);
    }
}
