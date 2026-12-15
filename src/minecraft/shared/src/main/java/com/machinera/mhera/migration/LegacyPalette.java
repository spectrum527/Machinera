package com.machinera.mhera.migration;

import static com.machinera.mhera.migration.MigrationTags.*;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.nbt.*;

/** Match adapters by the original palette before IV and EV collapse onto the same state. */
final class LegacyPalette {
    record Adapter(String target, long oldLimit, long limit) {}

    record Position(int x, int y, int z) {
        static Position of(CompoundTag entity) {
            return new Position(
                    Math.toIntExact(integer(entity, "x", Long.MAX_VALUE)),
                    Math.toIntExact(integer(entity, "y", Long.MAX_VALUE)),
                    Math.toIntExact(integer(entity, "z", Long.MAX_VALUE)));
        }
    }

    static final Map<String, Adapter> ADAPTERS =
            Map.of(
                    "mhera:lv_energy_adapter", new Adapter("mhera:lv_transformer", 1024, 2560),
                    "mhera:mv_energy_adapter", new Adapter("mhera:mv_transformer", 4096, 10240),
                    "mhera:hv_energy_adapter", new Adapter("mhera:hv_transformer", 16384, 40960),
                    "mhera:ev_energy_adapter", new Adapter("mhera:ev_transformer", 65536, 163840),
                    "mhera:iv_energy_adapter", new Adapter("mhera:ev_transformer", 262144, 163840));

    private static int width(int entries) {
        return Math.max(4, 32 - Integer.numberOfLeadingZeros(entries - 1));
    }

    final Map<Position, String> blocks = new HashMap<>();
    boolean changed;

    LegacyPalette(CompoundTag root) {
        if (!root.contains("xPos") || !root.contains("zPos")) return;
        for (Tag section : list(root, "sections")) remap(root, compound(section));
    }

    private void remap(CompoundTag root, CompoundTag section) {
        var states = child(section, "block_states");
        var palette = list(states, "palette");
        Map<Integer, String> old = new HashMap<>();
        for (int i = 0; i < palette.size(); i++) {
            String name = text(compound(palette.get(i)), "Name");
            if (ADAPTERS.containsKey(name)) old.put(i, name);
        }
        if (old.isEmpty()) return;
        changed = true;
        require(palette.size() <= 4096 && section.contains("Y"), "Invalid section");
        int x = Math.multiplyExact(16, Math.toIntExact(integer(root, "xPos", 0)));
        int z = Math.multiplyExact(16, Math.toIntExact(integer(root, "zPos", 0)));
        int y = Math.multiplyExact(16, Math.toIntExact(integer(section, "Y", 0)));
        var indices = new int[palette.size()];
        var unique = new ListTag();
        var byState = new HashMap<CompoundTag, Integer>();
        for (int i = 0; i < indices.length; i++) {
            var state = compound(palette.get(i));
            if (old.containsKey(i)) state.putString("Name", ADAPTERS.get(old.get(i)).target());
            int index = byState.computeIfAbsent(state, k -> unique.size());
            if (index == unique.size()) unique.add(state);
            indices[i] = index;
        }
        int bits = width(palette.size()), count = 64 / bits;
        long[] data =
                states.get("data") instanceof LongArrayTag tag ? tag.getAsLongArray() : new long[0];
        require(
                palette.size() == 1 || data.length == (4096 + count - 1) / count,
                "Invalid palette indices");
        int newBits = width(unique.size()), newCount = 64 / newBits;
        long[] packed = new long[(4096 + newCount - 1) / newCount];
        for (int i = 0; i < 4096; i++) {
            int index =
                    palette.size() == 1
                            ? 0
                            : (int) (data[i / count] >>> ((i % count) * bits)) & ((1 << bits) - 1);
            require(index < palette.size(), "Palette index out of range");
            if (old.containsKey(index)) {
                Position pos = new Position(x + i % 16, y + i / 256, z + (i / 16) % 16);
                require(
                        blocks.put(pos, old.get(index)) == null,
                        "Duplicate adapter position " + pos);
            }
            packed[i / newCount] |= (long) indices[index] << ((i % newCount) * newBits);
        }
        states.put("palette", unique);
        if (unique.size() == 1) states.remove("data");
        else states.putLongArray("data", packed);
    }
}
