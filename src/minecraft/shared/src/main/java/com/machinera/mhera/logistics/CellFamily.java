package com.machinera.mhera.logistics;

import java.util.Map;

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
                    Map.entry("weed_ex_cell", "mhera:weed_ex"),
                    Map.entry("biogas_cell", "mhera:biogas"),
                    Map.entry("biomass_cell", "mhera:biomass"),
                    Map.entry("construction_foam_cell", "mhera:construction_foam"),
                    Map.entry("coolant_cell", "mhera:coolant"),
                    Map.entry("creosote_cell", "mhera:creosote"),
                    Map.entry("distilled_water_cell", "mhera:distilled_water"),
                    Map.entry("heavy_water_cell", "mhera:heavy_water"),
                    Map.entry("hot_coolant_cell", "mhera:hot_coolant"),
                    Map.entry("hot_water_cell", "mhera:hot_water"),
                    Map.entry("hydrogen_cell", "mhera:hydrogen"),
                    Map.entry("oxygen_cell", "mhera:oxygen"),
                    Map.entry("pahoehoe_lava_cell", "mhera:pahoehoe_lava"),
                    Map.entry("steam_cell", "mhera:steam"),
                    Map.entry("superheated_steam_cell", "mhera:superheated_steam"),
                    Map.entry("uu_matter_cell", "mhera:uu_matter")));

    /** Volume of one filled cell, in millibuckets. */
    public static final int CAPACITY = 1000;

    /** The registered fluid identifier and measured contents of one cell, in millibuckets. */
    public record Contents(String id, int amount) {}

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

    /** Item paths and fluid identifiers encoded by the named full cells. */
    public Map<String, String> namedLiquids() {
        return namedLiquids;
    }

    static CellFamily of(String path) {
        for (CellFamily family : values()) {
            if (family.emptyPath.equals(path) || family.namedLiquids.containsKey(path))
                return family;
        }
        return null;
    }

    static String itemPath(String id) {
        return id.startsWith("mhera:") ? id.substring("mhera:".length()) : "";
    }

    boolean admits(String liquid) {
        return this == UNIVERSAL || namedLiquids.containsValue(liquid);
    }

    String resultingPath(String liquid, int amount) {
        if (amount == CAPACITY) {
            for (var entry : namedLiquids.entrySet()) {
                if (entry.getValue().equals(liquid)) return entry.getKey();
            }
        }
        return emptyPath;
    }
}
