package com.machinera.mhera.content;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.BiPredicate;

/**
 * Six-face relative output routing configuration for the Chemical Reaction Pool. Face indices match
 * {@code MachineAccess}: 0=Up, 1=Down, 2=Left, 3=Right, 4=Front, 5=Back.
 *
 * <p>Each face independently controls whether auto-push output is enabled, plus optional specific
 * fluid and item output whitelists (empty whitelist means all output fluids/items are allowed on
 * that face).
 */
public final class ChemicalOutputRouting {
    /** Number of machine-relative faces. */
    public static final int FACE_COUNT = 6;

    /** Maximum distinct whitelisted fluids or items per face. */
    public static final int MAX_WHITELIST_PER_FACE = 6;

    private final boolean[] autoOutput = new boolean[FACE_COUNT];
    private final List<LinkedHashSet<String>> fluidWhitelists = new ArrayList<>(FACE_COUNT);
    private final List<LinkedHashSet<String>> itemWhitelists = new ArrayList<>(FACE_COUNT);

    /** Creates a default routing table (auto-output off, all faces accept all output products). */
    public ChemicalOutputRouting() {
        for (int i = 0; i < FACE_COUNT; i++) {
            fluidWhitelists.add(new LinkedHashSet<>());
            itemWhitelists.add(new LinkedHashSet<>());
        }
    }

    /** Whether built-in automatic pushing is enabled for {@code relativeFace}. */
    public boolean isAutoOutput(int relativeFace) {
        return validFace(relativeFace) && autoOutput[relativeFace];
    }

    /** Sets automatic output pushing for {@code relativeFace}. */
    public boolean setAutoOutput(int relativeFace, boolean enabled) {
        if (!validFace(relativeFace) || autoOutput[relativeFace] == enabled) return false;
        autoOutput[relativeFace] = enabled;
        return true;
    }

    /** Toggles automatic output pushing for {@code relativeFace}. */
    public boolean toggleAutoOutput(int relativeFace) {
        if (!validFace(relativeFace)) return false;
        autoOutput[relativeFace] = !autoOutput[relativeFace];
        return true;
    }

    /** Compact 6-bit mask of all faces with automatic output enabled. */
    public int autoOutputMask() {
        int mask = 0;
        for (int face = 0; face < FACE_COUNT; face++) {
            if (autoOutput[face]) mask |= (1 << face);
        }
        return mask;
    }

    /**
     * Snapshot of the configured fluid whitelist for {@code relativeFace}. Empty means allow all.
     */
    public List<String> fluidWhitelist(int relativeFace) {
        return validFace(relativeFace) ? List.copyOf(fluidWhitelists.get(relativeFace)) : List.of();
    }

    /**
     * Snapshot of the configured item whitelist for {@code relativeFace}. Empty means allow all.
     */
    public List<String> itemWhitelist(int relativeFace) {
        return validFace(relativeFace) ? List.copyOf(itemWhitelists.get(relativeFace)) : List.of();
    }

    /** Whether a face has any custom whitelist or auto-output flag set. */
    public boolean isCustomized(int relativeFace) {
        return validFace(relativeFace)
                && (autoOutput[relativeFace]
                        || !fluidWhitelists.get(relativeFace).isEmpty()
                        || !itemWhitelists.get(relativeFace).isEmpty());
    }

    /** Toggles a fluid ID in {@code relativeFace}'s fluid output whitelist. */
    public boolean toggleFluid(int relativeFace, String fluidId) {
        if (!validFace(relativeFace) || !validId(fluidId)) return false;
        var set = fluidWhitelists.get(relativeFace);
        if (set.remove(fluidId)) return true;
        if (set.size() >= MAX_WHITELIST_PER_FACE) return false;
        return set.add(fluidId);
    }

    /** Toggles an item ID in {@code relativeFace}'s item output whitelist. */
    public boolean toggleItem(int relativeFace, String itemId) {
        if (!validFace(relativeFace) || !validId(itemId)) return false;
        var set = itemWhitelists.get(relativeFace);
        if (set.remove(itemId)) return true;
        if (set.size() >= MAX_WHITELIST_PER_FACE) return false;
        return set.add(itemId);
    }

    /** Removes the whitelisted fluid at {@code index} on {@code relativeFace}. */
    public boolean removeFluidAt(int relativeFace, int index) {
        if (!validFace(relativeFace) || index < 0) return false;
        var list = List.copyOf(fluidWhitelists.get(relativeFace));
        return index < list.size() && fluidWhitelists.get(relativeFace).remove(list.get(index));
    }

    /** Removes the whitelisted item at {@code index} on {@code relativeFace}. */
    public boolean removeItemAt(int relativeFace, int index) {
        if (!validFace(relativeFace) || index < 0) return false;
        var list = List.copyOf(itemWhitelists.get(relativeFace));
        return index < list.size() && itemWhitelists.get(relativeFace).remove(list.get(index));
    }

    /** Clears the fluid output whitelist for {@code relativeFace} (restores allow-all). */
    public boolean clearFluids(int relativeFace) {
        if (!validFace(relativeFace) || fluidWhitelists.get(relativeFace).isEmpty()) return false;
        fluidWhitelists.get(relativeFace).clear();
        return true;
    }

    /** Clears the item output whitelist for {@code relativeFace} (restores allow-all). */
    public boolean clearItems(int relativeFace) {
        if (!validFace(relativeFace) || itemWhitelists.get(relativeFace).isEmpty()) return false;
        itemWhitelists.get(relativeFace).clear();
        return true;
    }

    /**
     * Checks whether {@code fluidId} may be extracted or pushed through {@code relativeFace}. When
     * {@code relativeFace < 0} (unsided query), extraction is permitted if at least one face allows
     * the fluid (or no whitelists restrict it).
     */
    public boolean allowsFluidOutput(
            int relativeFace, String fluidId, BiPredicate<String, String> fluidMatcher) {
        if (fluidId == null || fluidId.isEmpty()) return false;
        if (relativeFace < 0) {
            for (int f = 0; f < FACE_COUNT; f++) {
                if (allowsFluidOnFace(f, fluidId, fluidMatcher)) return true;
            }
            return false;
        }
        return validFace(relativeFace) && allowsFluidOnFace(relativeFace, fluidId, fluidMatcher);
    }

    private boolean allowsFluidOnFace(
            int face, String fluidId, BiPredicate<String, String> fluidMatcher) {
        Set<String> allowed = fluidWhitelists.get(face);
        if (allowed.isEmpty()) return true;
        for (String target : allowed) {
            if (target.equals(fluidId)
                    || (fluidMatcher != null && fluidMatcher.test(fluidId, target))) {
                return true;
            }
        }
        return false;
    }

    /** Checks whether {@code itemId} may be extracted or pushed through {@code relativeFace}. */
    public boolean allowsItemOutput(int relativeFace, String itemId) {
        if (itemId == null || itemId.isEmpty()) return false;
        if (relativeFace < 0) {
            for (int f = 0; f < FACE_COUNT; f++) {
                if (itemWhitelists.get(f).isEmpty() || itemWhitelists.get(f).contains(itemId)) {
                    return true;
                }
            }
            return false;
        }
        if (!validFace(relativeFace)) return false;
        Set<String> allowed = itemWhitelists.get(relativeFace);
        return allowed.isEmpty() || allowed.contains(itemId);
    }

    /** Encodes the full six-face routing table into a compact deterministic string. */
    public String serialize() {
        var builder = new StringBuilder();
        builder.append("v1");
        for (int face = 0; face < FACE_COUNT; face++) {
            builder.append(';');
            builder.append(autoOutput[face] ? '1' : '0');
            builder.append('|');
            builder.append(String.join(",", fluidWhitelists.get(face)));
            builder.append('|');
            builder.append(String.join(",", itemWhitelists.get(face)));
        }
        return builder.toString();
    }

    /**
     * Replaces this table's contents from a serialized string, ignoring malformed entries safely.
     */
    public void deserialize(String raw) {
        for (int face = 0; face < FACE_COUNT; face++) {
            autoOutput[face] = false;
            fluidWhitelists.get(face).clear();
            itemWhitelists.get(face).clear();
        }
        if (raw == null || raw.isEmpty()) return;
        String[] parts = raw.split(";", -1);
        if (parts.length != FACE_COUNT + 1 || !parts[0].equals("v1")) return;
        for (int face = 0; face < FACE_COUNT; face++) {
            String[] fields = parts[face + 1].split("\\|", -1);
            if (fields.length != 3) continue;
            autoOutput[face] = fields[0].equals("1");
            loadIds(fields[1], fluidWhitelists.get(face));
            loadIds(fields[2], itemWhitelists.get(face));
        }
    }

    private static void loadIds(String csv, LinkedHashSet<String> destination) {
        if (csv == null || csv.isEmpty()) return;
        for (String id : csv.split(",")) {
            if (destination.size() >= MAX_WHITELIST_PER_FACE) break;
            if (validId(id)) destination.add(id);
        }
    }

    private static boolean validFace(int face) {
        return face >= 0 && face < FACE_COUNT;
    }

    private static boolean validId(String id) {
        if (id == null || id.isEmpty() || id.length() > 128) return false;
        int colon = id.indexOf(':');
        if (colon <= 0 || colon >= id.length() - 1) return false;
        for (int i = 0; i < id.length(); i++) {
            char c = id.charAt(i);
            boolean ok =
                    (c >= 'a' && c <= 'z')
                            || (c >= '0' && c <= '9')
                            || c == '_'
                            || c == '-'
                            || c == '.'
                            || (i == colon && c == ':')
                            || (i > colon && c == '/');
            if (!ok) return false;
        }
        return true;
    }
}
