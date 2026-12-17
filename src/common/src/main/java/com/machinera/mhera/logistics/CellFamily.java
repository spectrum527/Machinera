package com.machinera.mhera.logistics;

import com.machinera.mhera.api.ExtensionRegistration;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/** Registry identities and allowed liquids of each reusable cell family. */
public enum CellFamily {
    BASIC(
            "empty_cell",
            Map.of("basic_water_cell", "minecraft:water", "basic_lava_cell", "minecraft:lava")),
    UNIVERSAL(
            "fluid_cell",
            Map.ofEntries(
                    Map.entry("water_cell", "minecraft:water"),
                    Map.entry("lava_cell", "minecraft:lava"),
                    Map.entry("air_cell", "mhera:air"),
                    Map.entry("biogas_cell", "mhera:biogas"),
                    Map.entry("biomass_cell", "mhera:biomass"),
                    Map.entry("brine_cell", "mhera:brine"),
                    Map.entry("chlorine_cell", "mhera:chlorine"),
                    Map.entry("construction_foam_cell", "mhera:construction_foam"),
                    Map.entry("coolant_cell", "mhera:coolant"),
                    Map.entry("creosote_cell", "mhera:creosote"),
                    Map.entry("distilled_water_cell", "mhera:distilled_water"),
                    Map.entry("ethanol_cell", "mhera:ethanol"),
                    Map.entry("fertilizer_slurry_cell", "mhera:fertilizer_slurry"),
                    Map.entry("heavy_water_cell", "mhera:heavy_water"),
                    Map.entry("hot_coolant_cell", "mhera:hot_coolant"),
                    Map.entry("hot_water_cell", "mhera:hot_water"),
                    Map.entry("deuterium_cell", "mhera:deuterium"),
                    Map.entry("tritium_cell", "mhera:tritium"),
                    Map.entry("superheavy_water_cell", "mhera:superheavy_water"),
                    Map.entry("fusion_fuel_cell", "mhera:fusion_fuel"),
                    Map.entry("hydrogen_cell", "mhera:hydrogen"),
                    Map.entry("organic_herbicide_cell", "mhera:organic_herbicide"),
                    Map.entry("oxygen_cell", "mhera:oxygen"),
                    Map.entry("pahoehoe_lava_cell", "mhera:pahoehoe_lava"),
                    Map.entry("sodium_chlorate_solution_cell", "mhera:sodium_chlorate_solution"),
                    Map.entry("sodium_chloride_solution_cell", "mhera:sodium_chloride_solution"),
                    Map.entry("sodium_hydroxide_cell", "mhera:sodium_hydroxide"),
                    Map.entry("sulfur_dioxide_cell", "mhera:sulfur_dioxide"),
                    Map.entry("sulfur_trioxide_cell", "mhera:sulfur_trioxide"),
                    Map.entry("sulfuric_acid_cell", "mhera:sulfuric_acid"),
                    Map.entry("hydrochloric_acid_cell", "mhera:hydrochloric_acid"),
                    Map.entry("sodium_silicate_solution_cell", "mhera:sodium_silicate_solution"),
                    Map.entry("hydrolysate_cell", "mhera:hydrolysate"),
                    Map.entry("steam_cell", "mhera:steam"),
                    Map.entry("superheated_steam_cell", "mhera:superheated_steam"),
                    Map.entry("uu_matter_cell", "mhera:uu_matter")));

    /** Volume of one filled cell, in millibuckets. */
    public static final int CAPACITY = 1000;

    /** The registered fluid identifier and measured contents of one cell, in millibuckets. */
    public record Contents(String id, int amount) {}

    private static final ConcurrentHashMap<String, CellFamily> EXTERNAL_FAMILIES =
            new ConcurrentHashMap<>();
    private static final ConcurrentHashMap<String, String> EXTERNAL_ITEM_TO_FLUID =
            new ConcurrentHashMap<>();
    private static final Map<CellFamily, ConcurrentHashMap<String, String>> EXTERNAL_FLUID_TO_ITEM =
            new EnumMap<>(CellFamily.class);

    static {
        for (CellFamily family : values()) {
            EXTERNAL_FLUID_TO_ITEM.put(family, new ConcurrentHashMap<>());
        }
    }

    private final String emptyPath;
    private final Map<String, String> namedLiquids;

    CellFamily(String emptyPath, Map<String, String> namedLiquids) {
        this.emptyPath = emptyPath;
        this.namedLiquids = namedLiquids;
    }

    /** Item path for the empty shell and the shell holding data-backed contents. */
    public String emptyPath() {
        return emptyPath;
    }

    /** Built-in Machinera item paths and fluid identifiers encoded by named full cells. */
    public Map<String, String> namedLiquids() {
        return namedLiquids;
    }

    /**
     * Registers an external addon named fluid cell into the given family.
     *
     * <p>Both {@code itemId} and {@code fluidId} accept full {@code namespace:path} identifiers as
     * well as bare {@code path} shorthands (resolved under {@code mhera:}). Registration is
     * idempotent. Previously bound items cannot change fluid or family, including built-in cells.
     */
    public static synchronized void registerNamedCell(
            CellFamily family, String itemId, String fluidId) {
        Objects.requireNonNull(family, "family");
        String fullItemId = normalizeId(itemId);
        String fullFluidId = normalizeId(fluidId);
        if (fullItemId.isEmpty() || fullFluidId.isEmpty()) {
            throw new IllegalArgumentException("Cell itemId and fluidId must not be blank");
        }
        if (isEmptyShell(fullItemId)) {
            throw new IllegalArgumentException(
                    "Cannot register empty shell as a named cell: " + fullItemId);
        }
        CellFamily previous = of(fullItemId);
        if (previous != null) {
            if (previous == family && fullFluidId.equals(fluidForNamedCell(fullItemId))) return;
            throw new IllegalArgumentException("Conflicting cell binding for " + fullItemId);
        }
        ExtensionRegistration.onFailure(() -> removeNamedCell(fullItemId));
        EXTERNAL_FAMILIES.put(fullItemId, family);
        EXTERNAL_ITEM_TO_FLUID.put(fullItemId, fullFluidId);
        EXTERNAL_FLUID_TO_ITEM.get(family).putIfAbsent(fullFluidId, fullItemId);
    }

    /**
     * Returns the full {@code namespace:path} named cell item identifier mapped to {@code fluidId}
     * within {@code family}, or {@code null} if none is registered.
     */
    public static String namedCellIdForFluid(CellFamily family, String fluidId) {
        if (family == null || fluidId == null || fluidId.isBlank()) {
            return null;
        }
        String normalizedFluid = normalizeId(fluidId);
        for (var entry : family.namedLiquids.entrySet()) {
            if (entry.getValue().equals(normalizedFluid)) {
                return "mhera:" + entry.getKey();
            }
        }
        return EXTERNAL_FLUID_TO_ITEM.get(family).get(normalizedFluid);
    }

    /**
     * Returns the full {@code namespace:path} fluid identifier encoded by the given named cell item
     * identifier (or bare {@code mhera} item path), or {@code null} for empty shells and unknown
     * items.
     */
    public static String fluidForNamedCell(String itemId) {
        if (itemId == null || itemId.isBlank()) {
            return null;
        }
        String fullId = normalizeId(itemId);
        if (fullId.startsWith("mhera:")) {
            String bare = fullId.substring("mhera:".length());
            for (CellFamily family : values()) {
                String builtIn = family.namedLiquids.get(bare);
                if (builtIn != null) {
                    return builtIn;
                }
            }
        }
        return EXTERNAL_ITEM_TO_FLUID.get(fullId);
    }

    /**
     * Returns an immutable snapshot of all registered named cell item identifiers (both built-in
     * {@code mhera:*} cells and addon-registered external cells), formatted as full {@code
     * namespace:path} strings.
     */
    public static Set<String> allNamedCellIds() {
        var ids = new LinkedHashSet<String>();
        for (CellFamily family : values()) {
            for (String path : family.namedLiquids.keySet()) {
                ids.add("mhera:" + path);
            }
        }
        ids.addAll(EXTERNAL_ITEM_TO_FLUID.keySet());
        return Collections.unmodifiableSet(ids);
    }

    /**
     * Returns whether {@code id} refers to an empty cell shell ({@code empty_cell} / {@code
     * fluid_cell}).
     */
    public static boolean isEmptyShell(String id) {
        if (id == null || id.isBlank()) {
            return false;
        }
        String path = itemPath(id);
        for (CellFamily family : values()) {
            if (family.emptyPath.equals(path)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Normalizes a bare {@code path} to {@code mhera:path}, preserving full {@code ns:path} IDs.
     */
    public static String normalizeId(String pathOrId) {
        if (pathOrId == null) {
            return "";
        }
        String trimmed = pathOrId.trim();
        if (trimmed.isEmpty()) {
            return "";
        }
        return trimmed.indexOf(':') >= 0 ? trimmed : "mhera:" + trimmed;
    }

    /** Resolves the owning cell family for a bare {@code mhera} path or full {@code ns:path} ID. */
    public static CellFamily of(String path) {
        if (path == null || path.isEmpty()) {
            return null;
        }
        String bare = path.startsWith("mhera:") ? path.substring("mhera:".length()) : path;
        if (bare.indexOf(':') < 0) {
            for (CellFamily family : values()) {
                if (family.emptyPath.equals(bare) || family.namedLiquids.containsKey(bare)) {
                    return family;
                }
            }
        }
        return EXTERNAL_FAMILIES.get(normalizeId(path));
    }

    /**
     * Extracts the canonical lookup key for an item identifier: strips {@code mhera:} for built-in
     * items and preserves full {@code ns:path} for external namespaces.
     */
    public static String itemPath(String id) {
        if (id == null || id.isEmpty()) {
            return "";
        }
        if (id.startsWith("mhera:")) {
            return id.substring("mhera:".length());
        }
        return id;
    }

    /** Returns whether this family can hold the given fluid identifier. */
    public boolean admits(String liquid) {
        if (this == UNIVERSAL) {
            return true;
        }
        if (liquid == null || liquid.isEmpty()) {
            return false;
        }
        String normalized = normalizeId(liquid);
        return namedLiquids.containsValue(normalized)
                || EXTERNAL_FLUID_TO_ITEM.get(this).containsKey(normalized);
    }

    /**
     * Returns the resulting item path (for {@code mhera} items) or full {@code ns:path} (for
     * external items) when a cell of this family holds {@code amount} mB of {@code liquid}.
     */
    public String resultingPath(String liquid, int amount) {
        if (amount == CAPACITY && liquid != null && !liquid.isEmpty()) {
            String normalized = normalizeId(liquid);
            for (var entry : namedLiquids.entrySet()) {
                if (entry.getValue().equals(normalized)) {
                    return entry.getKey();
                }
            }
            String external = EXTERNAL_FLUID_TO_ITEM.get(this).get(normalized);
            if (external != null) {
                return itemPath(external);
            }
        }
        return emptyPath;
    }

    /** Clears all external addon named cell registrations; intended strictly for unit tests. */
    public static void clearAddonRegistrationsForTest() {
        EXTERNAL_FAMILIES.clear();
        EXTERNAL_ITEM_TO_FLUID.clear();
        for (var map : EXTERNAL_FLUID_TO_ITEM.values()) {
            map.clear();
        }
    }

    static void unregisterNamedCellForTest(String itemId) {
        removeNamedCell(normalizeId(itemId));
    }

    private static synchronized void removeNamedCell(String fullId) {
        CellFamily family = EXTERNAL_FAMILIES.remove(fullId);
        String fluid = EXTERNAL_ITEM_TO_FLUID.remove(fullId);
        if (family != null && fluid != null) {
            EXTERNAL_FLUID_TO_ITEM.get(family).remove(fluid, fullId);
        }
    }
}
