package com.machinera.mhera.content;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Pure-Java registry of hover tooltip electrical specifications for Machinera powered machines,
 * generators, energy storage blocks, transformers, and conductors.
 */
public final class ElectricalTooltipCatalog {
    private static final String NAMESPACE_PREFIX = "mhera:";

    /** Translation key for standard powered machines, generators, and energy storage blocks. */
    public static final String KEY_MACHINE = "tooltip.mhera.electrical.machine";

    /** Translation key for nuclear reactors whose output packet voltage varies with core layout. */
    public static final String KEY_REACTOR = "tooltip.mhera.electrical.reactor";

    /** Translation key for step-down/step-up voltage transformers. */
    public static final String KEY_TRANSFORMER = "tooltip.mhera.electrical.transformer";

    /** Translation key for adapter throughput on the EU and FE ports. */
    public static final String KEY_ADAPTER = "tooltip.mhera.electrical.adapter";

    /** Translation key for EU conductors and insulated cables. */
    public static final String KEY_CABLE = "tooltip.mhera.electrical.cable";

    private static final Map<String, Entry> ENTRIES = buildCatalog();

    private ElectricalTooltipCatalog() {}

    /**
     * Looks up the electrical tooltip entry for a qualified Machinera item ID (for example {@code
     * "mhera:macerator"}) or bare registry path.
     *
     * @param itemId qualified or bare registry identifier
     * @return the matching electrical tooltip entry, or {@code null} if not an EU-powered block
     */
    public static Entry lookup(String itemId) {
        if (itemId == null || itemId.isEmpty()) {
            return null;
        }
        String path =
                itemId.startsWith(NAMESPACE_PREFIX)
                        ? itemId.substring(NAMESPACE_PREFIX.length())
                        : itemId;
        return ENTRIES.get(path);
    }

    /** Returns an unmodifiable view of all cataloged Machinera electrical paths. */
    public static Map<String, Entry> all() {
        return ENTRIES;
    }

    /** Formats a positive decimal loss value without trailing zeros. */
    public static String formatDecimal(double value) {
        return BigDecimal.valueOf(value).stripTrailingZeros().toPlainString();
    }

    /**
     * Tooltip entry specifying the translation key and string formatting arguments.
     *
     * @param translationKey language key to translate
     * @param args string arguments substituted into the translation template
     */
    public record Entry(String translationKey, String... args) {}

    private static Map<String, Entry> buildCatalog() {
        Map<String, Entry> map = new LinkedHashMap<>();

        // Basic core machines & fuel generator
        machine(map, "generator", 1);
        machine(map, "macerator", 1);
        machine(map, "compressor", 1);
        machine(map, "extractor", 1);
        machine(map, "electric_furnace", 1);

        // Energy storage units & charge pads
        machine(map, "batbox", PowerGrid.storage("batbox").tier());
        machine(map, "cesu", PowerGrid.storage("cesu").tier());
        machine(map, "mfe", PowerGrid.storage("mfe").tier());
        machine(map, "mfsu", PowerGrid.storage("mfsu").tier());
        machine(map, "batbox_chargepad", PowerGrid.storage("batbox").tier());
        machine(map, "cesu_chargepad", PowerGrid.storage("cesu").tier());
        machine(map, "mfe_chargepad", PowerGrid.storage("mfe").tier());
        machine(map, "mfsu_chargepad", PowerGrid.storage("mfsu").tier());

        // Generators & nuclear reactors
        machine(map, "solar_generator", 1);
        machine(map, "water_generator", 1);
        machine(map, "wind_generator", 1);
        machine(map, "geo_generator", 1);
        machine(map, "rt_generator", 1);
        machine(map, "stirling_generator", 1);
        machine(map, "semifluid_generator", 1);
        machine(map, "kinetic_generator", 3);
        map.put("creative_generator", new Entry(KEY_MACHINE, "128–131072"));
        map.put("nuclear_reactor", new Entry(KEY_REACTOR));
        map.put("reactor_chamber", new Entry(KEY_REACTOR));

        // Workshop electric processors, converters & matter fabricators
        machine(map, "metal_former", 1);
        machine(map, "ore_washing_plant", 1);
        machine(map, "recycler", 1);
        machine(map, "canner", 1);
        machine(map, "solid_canner", 1);
        machine(map, "classic_canner", 1);
        machine(map, "uu_assembly_bench", 1);
        machine(map, "fluid_bottler", 1);
        machine(map, "fluid_regulator", 1);
        machine(map, "fluid_spreader", FluidSpreaderLogic.ENERGY_TIER);
        machine(map, "pump", 1);
        machine(map, "centrifuge", 2);
        machine(map, "induction_furnace", 2);
        machine(map, "block_cutter", 2);
        machine(map, "electrolyzer", 2);
        machine(map, "steam_repressurizer", 2);
        machine(map, "condenser", 2);
        machine(map, "electric_kinetic_generator", 4);
        machine(map, "electric_heat_generator", 4);
        machine(map, "mass_fabricator", 4);
        machine(map, "classic_mass_fabricator", 4);
        machine(map, "matter_generator", 4);
        machine(map, "uu_scanner", 4);
        machine(map, "replicator", 4);

        // Chemical reaction pool
        machine(map, "chemical_reaction_pool", ChemicalPoolLogic.BASE_TIER);

        // Player & special powered machines
        machine(map, "rci_lzh", 1);
        machine(map, "rci_rsh", 1);
        machine(map, "magnetizer", 1);
        machine(map, "tesla_coil", 2);
        machine(map, "energy_o_mat", 4);

        // World utility electric machines
        machine(map, "crop_harvester", 1);
        machine(map, "cropmatron", 1);
        machine(map, "classic_cropmatron", 1);
        machine(map, "miner", 1);
        machine(map, "sorting_machine", 1);
        machine(map, "batch_crafter", 2);
        machine(map, "chunk_loader", 2);
        machine(map, "terraformer", 3);
        machine(map, "advanced_miner", 3);

        // Transformers (nominal high-side input -> low-side output)
        transformer(map, "lv_transformer", 2, 1);
        transformer(map, "mv_transformer", 3, 2);
        transformer(map, "hv_transformer", 4, 3);
        transformer(map, "ev_transformer", 5, 4);

        machine(map, "heated_chemical_reaction_pool", 1);
        machine(map, "teleporter", 1);
        machine(map, "classic_electrolyzer", 1);
        cable(map, "uhv_cable");
        cable(map, "high_speed_detector_cable");
        cable(map, "high_speed_splitter_cable");

        // Conductors & insulated cables
        cable(map, "tin_cable");
        cable(map, "insulated_tin_cable");
        cable(map, "copper_cable");
        cable(map, "insulated_copper_cable");
        cable(map, "gold_cable");
        cable(map, "insulated_gold_cable");
        cable(map, "double_insulated_gold_cable");
        cable(map, "iron_cable");
        cable(map, "insulated_iron_cable");
        cable(map, "double_insulated_iron_cable");
        cable(map, "triple_insulated_iron_cable");
        cable(map, "glass_fibre_cable");
        cable(map, "detector_cable");
        cable(map, "splitter_cable");

        return Collections.unmodifiableMap(map);
    }

    private static void machine(Map<String, Entry> map, String path, int tier) {
        long rate =
                switch (path) {
                    case "batbox",
                            "cesu",
                            "mfe",
                            "mfsu",
                            "batbox_chargepad",
                            "cesu_chargepad",
                            "mfe_chargepad",
                            "mfsu_chargepad" ->
                            PowerGrid.rate(tier);
                    case "generator",
                            "solar_generator",
                            "water_generator",
                            "wind_generator",
                            "geo_generator",
                            "rt_generator",
                            "semifluid_generator" ->
                            128;
                    case "kinetic_generator" -> 2048;
                    case "stirling_generator" -> StirlingPhysics.MAX_FE;
                    case "electrolyzer", "block_cutter", "replicator" -> 8192;
                    case "centrifuge" -> 12288;
                    case "uu_scanner" -> 65536;
                    case "chemical_reaction_pool" -> 4096;
                    case "heated_chemical_reaction_pool" -> 26624;
                    default -> 4096;
                };
        map.put(path, new Entry(KEY_MACHINE, Long.toString(rate)));
    }

    private static void transformer(Map<String, Entry> map, String path, int ignored, int grade) {
        map.put(
                path,
                new Entry(
                        KEY_TRANSFORMER,
                        Long.toString(PowerGrid.mainRate(grade)),
                        Long.toString(PowerGrid.rate(grade))));
    }

    private static void cable(Map<String, Entry> map, String path) {
        var entry = new Entry(KEY_CABLE, Long.toString(PowerGrid.cableRating(path)));
        map.put(path, entry);
        map.put(path.replace("_cable", "_foam_cable"), entry);
    }
}
