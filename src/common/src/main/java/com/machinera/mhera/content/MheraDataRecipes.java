package com.machinera.mhera.content;

import com.machinera.mhera.content.PortableSprayRegistry.ChemicalSprayAgent;
import com.machinera.mhera.content.PortableSprayRegistry.SprayEffectMode;
import com.machinera.mhera.content.PortableSprayRegistry.SprayMedium;
import com.machinera.mhera.content.ThermalProcessRegistry.ElectrolyzerRecipe;
import com.machinera.mhera.content.ThermalProcessRegistry.FermenterRecipe;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Stream;

/**
 * Platform-neutral JSON parser and load-time presence pruner for Machinera's generic data-driven
 * machine recipes under {@code data/<namespace>/mhera_recipes/<category>/*.json}.
 *
 * <p>Each category in {@link #ALL_CATEGORIES} accepts JSON files with optional {@code required_mod}
 * (string) or {@code required_mods} (string array) alongside automatic registry presence pruning
 * for all referenced fluids, items, and tags.
 */
public final class MheraDataRecipes {
    /** Subdirectory for fluid Electrolyzer data-driven recipes. */
    public static final String CATEGORY_ELECTROLYZER = "electrolyzer";

    /** Subdirectory for Fermenter data-driven recipes. */
    public static final String CATEGORY_FERMENTER = "fermenter";

    /** Subdirectory for Blast Furnace data-driven recipes. */
    public static final String CATEGORY_BLAST_FURNACE = "blast_furnace";

    /** Subdirectory for Chemical Sprayer data-driven agents. */
    public static final String CATEGORY_CHEMICAL_SPRAY = "chemical_spray";

    /** Subdirectory for Mass Fabricator / Matter Generator UU amplifier data-driven entries. */
    public static final String CATEGORY_UU_AMPLIFIER = "uu_amplifier";

    /** All supported data-driven categories under {@code data/<ns>/mhera_recipes/}. */
    public static final List<String> ALL_CATEGORIES =
            Stream.concat(
                            Stream.of(
                                    CATEGORY_ELECTROLYZER,
                                    CATEGORY_FERMENTER,
                                    CATEGORY_BLAST_FURNACE,
                                    CATEGORY_CHEMICAL_SPRAY,
                                    CATEGORY_UU_AMPLIFIER),
                            CompatMaterialVisibility.MACHINES.stream())
                    .toList();

    /** Parsed Electrolyzer recipe paired with optional required mod IDs. */
    public record ElectrolyzerEntry(ElectrolyzerRecipe recipe, List<String> requiredMods) {
        /** Validates non-null recipe and copies mod requirements. */
        public ElectrolyzerEntry {
            Objects.requireNonNull(recipe, "recipe");
            requiredMods = normalizeMods(requiredMods);
        }
    }

    /** Parsed Fermenter recipe paired with optional required mod IDs. */
    public record FermenterEntry(FermenterRecipe recipe, List<String> requiredMods) {
        /** Validates non-null recipe and copies mod requirements. */
        public FermenterEntry {
            Objects.requireNonNull(recipe, "recipe");
            requiredMods = normalizeMods(requiredMods);
        }
    }

    /** Concrete item output stack for a data-driven Blast Furnace recipe. */
    public record BlastFurnaceOutput(String itemId, int count) {
        /** Validates non-blank item ID and positive count. */
        public BlastFurnaceOutput {
            if (itemId == null || itemId.isBlank() || count <= 0) {
                throw new IllegalArgumentException("Invalid blast furnace output: " + itemId);
            }
            itemId = itemId.trim();
        }
    }

    /** Parsed Blast Furnace recipe paired with optional required mod IDs. */
    public record BlastFurnaceEntry(
            String id,
            String gasFluid,
            int gasAmount,
            int fluidPerTick,
            String inputItemOrTag,
            int inputCount,
            List<BlastFurnaceOutput> outputs,
            int duration,
            List<String> requiredMods) {
        /** Validates identifiers, gas/item quantities, duration, and outputs. */
        public BlastFurnaceEntry {
            if (id == null
                    || id.isBlank()
                    || gasFluid == null
                    || gasFluid.isBlank()
                    || gasAmount <= 0
                    || fluidPerTick <= 0
                    || inputItemOrTag == null
                    || inputItemOrTag.isBlank()
                    || inputCount <= 0
                    || duration <= 0
                    || outputs == null
                    || outputs.isEmpty()) {
                throw new IllegalArgumentException("Invalid blast furnace recipe: " + id);
            }
            id = id.trim();
            gasFluid = gasFluid.trim();
            inputItemOrTag = inputItemOrTag.trim();
            outputs = List.copyOf(outputs);
            requiredMods = normalizeMods(requiredMods);
        }
    }

    /** Parsed Chemical Sprayer agent paired with optional required mod IDs. */
    public record ChemicalSprayEntry(ChemicalSprayAgent agent, List<String> requiredMods) {
        /** Validates non-null agent and copies mod requirements. */
        public ChemicalSprayEntry {
            Objects.requireNonNull(agent, "agent");
            requiredMods = normalizeMods(requiredMods);
        }
    }

    /**
     * Parsed Mass Fabricator / Matter Generator amplifier paired with optional required mod IDs.
     */
    public record UuAmplifierEntry(String id, String itemId, int value, List<String> requiredMods) {
        /** Validates identifiers and positive amplifier value. */
        public UuAmplifierEntry {
            if (id == null || id.isBlank() || itemId == null || itemId.isBlank() || value <= 0) {
                throw new IllegalArgumentException("Invalid UU amplifier entry: " + id);
            }
            id = id.trim();
            itemId = itemId.trim();
            requiredMods = normalizeMods(requiredMods);
        }
    }

    private MheraDataRecipes() {}

    /** Parses a single-input processing recipe. Concrete results are chosen after tag binding. */
    public static CompatMaterialVisibility.Rule parseProcessing(
            String machine, String id, String json) {
        var obj = parseRootObject(id, json);
        if (Boolean.TRUE.equals(obj.get("remove"))) {
            return new CompatMaterialVisibility.Rule(
                    id, machine, null, List.of(), Map.of(), List.of(), List.of(), true);
        }
        var input = processingStack(obj.get("input"), false, id);
        var outputs = new ArrayList<CompatMaterialVisibility.Stack>();
        if (obj.containsKey("output") && obj.containsKey("outputs")) {
            throw new IllegalArgumentException("Specify one of output or outputs for " + id);
        }
        if (obj.get("outputs") instanceof List<?> list) {
            for (Object output : list) outputs.add(processingStack(output, true, id));
        } else {
            outputs.add(processingStack(obj.get("output"), true, id));
        }
        var priority = new ArrayList<String>();
        if (obj.get("namespace_priority") instanceof List<?> namespaces) {
            for (Object namespace : namespaces) {
                if (!(namespace instanceof String key) || !key.matches("[a-z0-9_.-]+")) {
                    throw new IllegalArgumentException("Invalid namespace_priority for " + id);
                }
                priority.add(key);
            }
        }
        Map<String, Integer> requirements =
                switch (machine) {
                    case "ore_washer" -> Map.of("amount", positiveField(obj, "water_mb", 100, id));
                    case "centrifuge" ->
                            Map.of("minHeat", positiveField(obj, "min_heat", 1000, id));
                    default -> Map.of();
                };
        return new CompatMaterialVisibility.Rule(
                id, machine, input, outputs, requirements, readRequiredMods(obj), priority, false);
    }

    private static int positiveField(Map<?, ?> obj, String key, int fallback, String id) {
        if (!obj.containsKey(key)) return fallback;
        if (!(obj.get(key) instanceof Number number)
                || number.doubleValue() != number.intValue()
                || number.intValue() <= 0) {
            throw new IllegalArgumentException("Invalid " + key + " in " + id);
        }
        return number.intValue();
    }

    private static CompatMaterialVisibility.Stack processingStack(
            Object value, boolean output, String id) {
        String tagKey = output ? "output_tag" : "tag";
        if (!(value instanceof Map<?, ?> stack)
                || stack.containsKey("item") == stack.containsKey(tagKey)) {
            throw new IllegalArgumentException("Expected one of item or " + tagKey + " in " + id);
        }
        String item =
                stack.containsKey("item")
                        ? requireString(stack, "item", id)
                        : "#" + requireString(stack, tagKey, id);
        if (stack.containsKey("item") && item.startsWith("#")) {
            throw new IllegalArgumentException("Use " + tagKey + " for tag references in " + id);
        }
        return new CompatMaterialVisibility.Stack(item, positiveField(stack, "count", 1, id));
    }

    /** Parses one {@code mhera_recipes/electrolyzer/*.json} definition. */
    public static ElectrolyzerEntry parseElectrolyzer(String id, String json) {
        var obj = parseRootObject(id, json);
        var mods = readRequiredMods(obj);
        String inputFluid = requireString(obj, "input_fluid", id);
        int inputMb = requirePositiveInt(obj, "input_mb", id);
        String primaryFluid = requireString(obj, "primary_fluid", id);
        int primaryMb = requirePositiveInt(obj, "primary_mb", id);
        String secondaryFluid = optString(obj, "secondary_fluid", "");
        int secondaryMb = optInt(obj, "secondary_mb", 0);
        String tertiaryFluid = optString(obj, "tertiary_fluid", "");
        int tertiaryMb = optInt(obj, "tertiary_mb", 0);
        int duration =
                obj.containsKey("duration")
                        ? optInt(obj, "duration", 200)
                        : optInt(obj, "duration_ticks", 200);
        if (obj.containsKey("energy_per_tick"))
            throw new IllegalArgumentException("Legacy or mixed energy_per_tick in " + id);
        int energyPerTick = optInt(obj, "fe_per_tick", 128);
        var recipe =
                new ElectrolyzerRecipe(
                        id.trim(),
                        inputFluid,
                        inputMb,
                        primaryFluid,
                        primaryMb,
                        secondaryFluid,
                        secondaryMb,
                        tertiaryFluid,
                        tertiaryMb,
                        duration,
                        energyPerTick);
        return new ElectrolyzerEntry(recipe, mods);
    }

    /** Parses one {@code mhera_recipes/fermenter/*.json} definition. */
    public static FermenterEntry parseFermenter(String id, String json) {
        var obj = parseRootObject(id, json);
        var mods = readRequiredMods(obj);
        String inputFluid = requireString(obj, "input_fluid", id);
        int inputMb = requirePositiveInt(obj, "input_mb", id);
        String outputFluid = requireString(obj, "output_fluid", id);
        int outputMb = requirePositiveInt(obj, "output_mb", id);
        int heatCost = requirePositiveInt(obj, "heat_cost", id);
        String byproductItem = optString(obj, "byproduct_item", "");
        int byproductCount = optInt(obj, "byproduct_count", 0);
        int byproductInterval = optInt(obj, "byproduct_interval_cycles", 0);
        var recipe =
                new FermenterRecipe(
                        id.trim(),
                        inputFluid,
                        inputMb,
                        outputFluid,
                        outputMb,
                        heatCost,
                        byproductItem,
                        byproductCount,
                        byproductInterval);
        return new FermenterEntry(recipe, mods);
    }

    /** Parses one {@code mhera_recipes/blast_furnace/*.json} definition. */
    public static BlastFurnaceEntry parseBlastFurnace(String id, String json) {
        var obj = parseRootObject(id, json);
        var mods = readRequiredMods(obj);
        String gas = optString(obj, "gas", "");
        if (gas.isEmpty()) gas = optString(obj, "gas_fluid", "");
        if (gas.isEmpty()) {
            throw new IllegalArgumentException("Missing gas fluid in blast furnace recipe " + id);
        }
        int duration =
                obj.containsKey("duration")
                        ? requirePositiveInt(obj, "duration", id)
                        : requirePositiveInt(obj, "duration_ticks", id);
        int fluidPerTick =
                obj.containsKey("fluid_per_tick")
                        ? optInt(obj, "fluid_per_tick", 1)
                        : optInt(obj, "fluid", 1);
        int gasAmount = optInt(obj, "gas_amount", duration * fluidPerTick);
        String inputRef;
        int inputCount;
        Object rawInput = obj.get("input");
        if (rawInput instanceof Map<?, ?> map) {
            String tag = optString(map, "tag", "");
            String item = optString(map, "item", "");
            if (item.isEmpty()) item = optString(map, "id", "");
            inputRef = !tag.isEmpty() ? (tag.startsWith("#") ? tag : "#" + tag) : item;
            inputCount = optInt(map, "count", 1);
        } else if (rawInput instanceof String s) {
            inputRef = s.trim();
            inputCount = optInt(obj, "input_count", 1);
        } else {
            String tag = optString(obj, "input_tag", "");
            String item = optString(obj, "input_item", "");
            inputRef = !tag.isEmpty() ? (tag.startsWith("#") ? tag : "#" + tag) : item;
            inputCount = optInt(obj, "input_count", 1);
        }
        var outputs = new ArrayList<BlastFurnaceOutput>();
        Object rawOutputs = obj.get("outputs");
        if (rawOutputs instanceof List<?> list) {
            for (Object el : list) {
                if (el instanceof Map<?, ?> outMap) {
                    String outItem = optString(outMap, "item", "");
                    if (outItem.isEmpty()) outItem = optString(outMap, "id", "");
                    int outCount = optInt(outMap, "count", 1);
                    outputs.add(new BlastFurnaceOutput(outItem, outCount));
                }
            }
        }
        return new BlastFurnaceEntry(
                id.trim(),
                gas,
                gasAmount,
                fluidPerTick,
                inputRef,
                inputCount,
                outputs,
                duration,
                mods);
    }

    /** Parses one {@code mhera_recipes/chemical_spray/*.json} definition. */
    public static ChemicalSprayEntry parseChemicalSpray(String id, String json) {
        var obj = parseRootObject(id, json);
        var mods = readRequiredMods(obj);
        String fluid = optString(obj, "fluid", "");
        if (fluid.isEmpty()) fluid = optString(obj, "fluid_id", "");
        if (fluid.isEmpty()) {
            throw new IllegalArgumentException("Missing fluid in chemical spray recipe " + id);
        }
        int mbPerTick = requirePositiveInt(obj, "mb_per_tick", id);
        double range = requirePositiveDouble(obj, "range", id);
        double coneHalfAngle = optDouble(obj, "cone_half_angle_deg", 24.0);
        float physicalDamage = (float) optDouble(obj, "physical_damage", 0.0);
        float magicDamage = (float) optDouble(obj, "magic_damage", 0.0);
        int cloudDuration = optInt(obj, "cloud_duration_ticks", 0);
        double cloudRadius = optDouble(obj, "cloud_radius", 0.0);
        int particleColor = optColorRgb(obj, "particle_color", 0xFFFFFF);
        String rawMode = optString(obj, "effect_mode", "NONE");
        SprayEffectMode effectMode;
        try {
            effectMode = SprayEffectMode.valueOf(rawMode.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException(
                    "Unknown spray effect_mode '" + rawMode + "' in " + id);
        }
        int effectDuration = optInt(obj, "effect_duration_ticks", 0);
        int effectAmplifier = optInt(obj, "effect_amplifier", 0);
        float suitMultiplier = (float) optDouble(obj, "suit_damage_multiplier", 0.0);
        int armorCorrosion = optInt(obj, "armor_corrosion_durability", 0);
        String rawMedium = optString(obj, "medium", "AUTO");
        SprayMedium medium;
        try {
            medium = SprayMedium.valueOf(rawMedium.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Unknown spray medium '" + rawMedium + "' in " + id);
        }
        var agent =
                new ChemicalSprayAgent(
                        id.trim(),
                        fluid,
                        mbPerTick,
                        range,
                        coneHalfAngle,
                        physicalDamage,
                        magicDamage,
                        cloudDuration,
                        cloudRadius,
                        particleColor,
                        effectMode,
                        effectDuration,
                        effectAmplifier,
                        suitMultiplier,
                        armorCorrosion,
                        medium);
        return new ChemicalSprayEntry(agent, mods);
    }

    /** Parses one {@code mhera_recipes/uu_amplifier/*.json} definition. */
    public static UuAmplifierEntry parseUuAmplifier(String id, String json) {
        var obj = parseRootObject(id, json);
        var mods = readRequiredMods(obj);
        String item = optString(obj, "item", "");
        if (item.isEmpty()) item = optString(obj, "item_id", "");
        if (item.isEmpty()) {
            throw new IllegalArgumentException("Missing item in UU amplifier recipe " + id);
        }
        int value =
                obj.containsKey("value")
                        ? requirePositiveInt(obj, "value", id)
                        : requirePositiveInt(obj, "amplifier", id);
        return new UuAmplifierEntry(id.trim(), item, value, mods);
    }

    /** Evaluates mod and fluid presence for an {@link ElectrolyzerEntry}. */
    public static boolean matchesPresence(ElectrolyzerEntry entry, RecipePresenceFilter filter) {
        if (entry == null) return false;
        if (filter == null) return true;
        var recipe = entry.recipe();
        if (!filter.allModsLoaded(entry.requiredMods())) return false;
        if (!filter.fluidOrTagPresent(recipe.inputFluid())) return false;
        if (!filter.fluidExists(recipe.primaryFluid())) return false;
        if (recipe.hasSecondary() && !filter.fluidExists(recipe.secondaryFluid())) return false;
        return !recipe.hasTertiary() || filter.fluidExists(recipe.tertiaryFluid());
    }

    /** Evaluates mod, fluid, and optional byproduct item presence for a {@link FermenterEntry}. */
    public static boolean matchesPresence(FermenterEntry entry, RecipePresenceFilter filter) {
        if (entry == null) return false;
        if (filter == null) return true;
        var recipe = entry.recipe();
        if (!filter.allModsLoaded(entry.requiredMods())) return false;
        if (!filter.fluidOrTagPresent(recipe.inputFluid())) return false;
        if (!filter.fluidExists(recipe.outputFluid())) return false;
        if (!recipe.byproductItemId().isEmpty() && recipe.byproductCount() > 0) {
            return filter.itemExists(recipe.byproductItemId());
        }
        return true;
    }

    /**
     * Evaluates mod, gas fluid, input item/tag, and output item presence for a Blast Furnace entry.
     */
    public static boolean matchesPresence(BlastFurnaceEntry entry, RecipePresenceFilter filter) {
        if (entry == null) return false;
        if (filter == null) return true;
        if (!filter.allModsLoaded(entry.requiredMods())) return false;
        if (!filter.fluidOrTagPresent(entry.gasFluid())) return false;
        if (!filter.itemOrTagPresent(entry.inputItemOrTag())) return false;
        for (var out : entry.outputs()) {
            if (!filter.itemExists(out.itemId())) return false;
        }
        return true;
    }

    /** Evaluates mod and fluid presence for a {@link ChemicalSprayEntry}. */
    public static boolean matchesPresence(ChemicalSprayEntry entry, RecipePresenceFilter filter) {
        if (entry == null) return false;
        if (filter == null) return true;
        return filter.allModsLoaded(entry.requiredMods())
                && filter.fluidOrTagPresent(entry.agent().fluidIdOrTag());
    }

    /** Evaluates mod and item presence for a {@link UuAmplifierEntry}. */
    public static boolean matchesPresence(UuAmplifierEntry entry, RecipePresenceFilter filter) {
        if (entry == null) return false;
        if (filter == null) return true;
        return filter.allModsLoaded(entry.requiredMods()) && filter.itemExists(entry.itemId());
    }

    /** Filters parsed Electrolyzer entries into active {@link ElectrolyzerRecipe} instances. */
    public static List<ElectrolyzerRecipe> pruneElectrolyzer(
            List<ElectrolyzerEntry> entries, RecipePresenceFilter filter) {
        if (entries == null || entries.isEmpty()) return List.of();
        var active = new ArrayList<ElectrolyzerRecipe>();
        for (var entry : entries) {
            if (matchesPresence(entry, filter)) active.add(entry.recipe());
        }
        return List.copyOf(active);
    }

    /** Filters parsed Fermenter entries into active {@link FermenterRecipe} instances. */
    public static List<FermenterRecipe> pruneFermenter(
            List<FermenterEntry> entries, RecipePresenceFilter filter) {
        if (entries == null || entries.isEmpty()) return List.of();
        var active = new ArrayList<FermenterRecipe>();
        for (var entry : entries) {
            if (matchesPresence(entry, filter)) active.add(entry.recipe());
        }
        return List.copyOf(active);
    }

    /** Filters parsed Blast Furnace entries into active {@link BlastFurnaceEntry} instances. */
    public static List<BlastFurnaceEntry> pruneBlastFurnace(
            List<BlastFurnaceEntry> entries, RecipePresenceFilter filter) {
        if (entries == null || entries.isEmpty()) return List.of();
        var active = new ArrayList<BlastFurnaceEntry>();
        for (var entry : entries) {
            if (matchesPresence(entry, filter)) active.add(entry);
        }
        return List.copyOf(active);
    }

    /** Filters parsed Chemical Spray entries into active {@link ChemicalSprayAgent} instances. */
    public static List<ChemicalSprayAgent> pruneChemicalSpray(
            List<ChemicalSprayEntry> entries, RecipePresenceFilter filter) {
        if (entries == null || entries.isEmpty()) return List.of();
        var active = new ArrayList<ChemicalSprayAgent>();
        for (var entry : entries) {
            if (matchesPresence(entry, filter)) active.add(entry.agent());
        }
        return List.copyOf(active);
    }

    /** Filters parsed UU amplifier entries into an ordered item-ID-to-value map. */
    public static Map<String, Integer> pruneUuAmplifiers(
            List<UuAmplifierEntry> entries, RecipePresenceFilter filter) {
        if (entries == null || entries.isEmpty()) return Map.of();
        var active = new LinkedHashMap<String, Integer>();
        for (var entry : entries) {
            if (matchesPresence(entry, filter)) active.put(entry.itemId(), entry.value());
        }
        return Collections.unmodifiableMap(active);
    }

    private static List<String> normalizeMods(List<String> mods) {
        if (mods == null || mods.isEmpty()) return List.of();
        var unique = new LinkedHashSet<String>();
        for (String mod : mods) {
            if (mod != null && !mod.isBlank()) unique.add(mod.trim());
        }
        return List.copyOf(unique);
    }

    private static List<String> readRequiredMods(Map<String, Object> obj) {
        var mods = new LinkedHashSet<String>();
        String single = optString(obj, "required_mod", "");
        if (!single.isEmpty()) mods.add(single);
        Object arr = obj.get("required_mods");
        if (arr instanceof List<?> list) {
            for (Object el : list) {
                if (el instanceof String s && !s.isBlank()) mods.add(s.trim());
            }
        }
        return List.copyOf(mods);
    }

    private static Map<String, Object> parseRootObject(String id, String json) {
        if (id == null || id.isBlank() || json == null || json.isBlank()) {
            throw new IllegalArgumentException("Empty Machinera data recipe JSON: " + id);
        }
        Object parsed = new JsonReader(json).parse();
        if (!(parsed instanceof Map<?, ?> map)) {
            throw new IllegalArgumentException("Expected JSON object in recipe " + id);
        }
        var result = new LinkedHashMap<String, Object>(map.size());
        for (var e : map.entrySet()) {
            if (e.getKey() instanceof String key) {
                result.put(key, e.getValue());
            }
        }
        return result;
    }

    private static String requireString(Map<?, ?> map, String key, String recipeId) {
        String value = optString(map, key, "");
        if (value.isEmpty()) {
            throw new IllegalArgumentException("Missing '" + key + "' in recipe " + recipeId);
        }
        return value;
    }

    private static String optString(Map<?, ?> map, String key, String fallback) {
        Object val = map.get(key);
        return val instanceof String s ? s.trim() : fallback;
    }

    private static int requirePositiveInt(Map<?, ?> map, String key, String recipeId) {
        int val = optInt(map, key, -1);
        if (val <= 0) {
            throw new IllegalArgumentException(
                    "Expected positive integer '" + key + "' in recipe " + recipeId);
        }
        return val;
    }

    private static int optInt(Map<?, ?> map, String key, int fallback) {
        Object val = map.get(key);
        if (val instanceof Number n) return n.intValue();
        if (val instanceof String s && !s.isBlank()) {
            try {
                return Integer.parseInt(s.trim());
            } catch (NumberFormatException ignored) {
                return fallback;
            }
        }
        return fallback;
    }

    private static double requirePositiveDouble(Map<?, ?> map, String key, String recipeId) {
        double val = optDouble(map, key, -1.0);
        if (!Double.isFinite(val) || val <= 0.0) {
            throw new IllegalArgumentException(
                    "Expected positive number '" + key + "' in recipe " + recipeId);
        }
        return val;
    }

    private static double optDouble(Map<?, ?> map, String key, double fallback) {
        Object val = map.get(key);
        if (val instanceof Number n) return n.doubleValue();
        if (val instanceof String s && !s.isBlank()) {
            try {
                return Double.parseDouble(s.trim());
            } catch (NumberFormatException ignored) {
                return fallback;
            }
        }
        return fallback;
    }

    private static int optColorRgb(Map<?, ?> map, String key, int fallback) {
        Object val = map.get(key);
        if (val instanceof Number n) return n.intValue() & 0x00FFFFFF;
        if (val instanceof String s) {
            String trimmed = s.trim();
            if (trimmed.startsWith("0x") || trimmed.startsWith("0X")) {
                return Integer.parseUnsignedInt(trimmed.substring(2), 16) & 0x00FFFFFF;
            }
            if (trimmed.startsWith("#")) {
                return Integer.parseUnsignedInt(trimmed.substring(1), 16) & 0x00FFFFFF;
            }
            if (!trimmed.isEmpty()) {
                return Integer.parseInt(trimmed) & 0x00FFFFFF;
            }
        }
        return fallback & 0x00FFFFFF;
    }

    /** Minimal zero-dependency strict JSON reader for pure-Java {@code :common} data parsing. */
    private static final class JsonReader {
        private final String input;
        private int pos;

        JsonReader(String input) {
            this.input = input;
        }

        Object parse() {
            skipWhitespace();
            Object value = readValue();
            skipWhitespace();
            if (pos != input.length()) {
                throw new IllegalArgumentException("Unexpected trailing JSON content at " + pos);
            }
            return value;
        }

        private Object readValue() {
            skipWhitespace();
            if (pos >= input.length()) {
                throw new IllegalArgumentException("Unexpected end of JSON");
            }
            char c = input.charAt(pos);
            return switch (c) {
                case '{' -> readObject();
                case '[' -> readArray();
                case '"' -> readString();
                case 't' -> readLiteral("true", Boolean.TRUE);
                case 'f' -> readLiteral("false", Boolean.FALSE);
                case 'n' -> readLiteral("null", null);
                default -> {
                    if (c == '-' || (c >= '0' && c <= '9')) {
                        yield readNumber();
                    }
                    throw new IllegalArgumentException(
                            "Unexpected character '" + c + "' at position " + pos);
                }
            };
        }

        private Map<String, Object> readObject() {
            pos++; // '{'
            var map = new LinkedHashMap<String, Object>();
            skipWhitespace();
            if (peek('}')) {
                pos++;
                return map;
            }
            while (true) {
                skipWhitespace();
                if (!peek('"')) {
                    throw new IllegalArgumentException("Expected string key at position " + pos);
                }
                String key = readString();
                skipWhitespace();
                expect(':');
                Object value = readValue();
                map.put(key, value);
                skipWhitespace();
                if (peek(',')) {
                    pos++;
                } else if (peek('}')) {
                    pos++;
                    return map;
                } else {
                    throw new IllegalArgumentException("Expected ',' or '}' at position " + pos);
                }
            }
        }

        private List<Object> readArray() {
            pos++; // '['
            var list = new ArrayList<Object>();
            skipWhitespace();
            if (peek(']')) {
                pos++;
                return list;
            }
            while (true) {
                list.add(readValue());
                skipWhitespace();
                if (peek(',')) {
                    pos++;
                } else if (peek(']')) {
                    pos++;
                    return list;
                } else {
                    throw new IllegalArgumentException("Expected ',' or ']' at position " + pos);
                }
            }
        }

        private String readString() {
            expect('"');
            var sb = new StringBuilder();
            while (pos < input.length()) {
                char c = input.charAt(pos++);
                if (c == '"') return sb.toString();
                if (c == '\\') {
                    if (pos >= input.length()) {
                        throw new IllegalArgumentException("Unterminated escape in JSON string");
                    }
                    char esc = input.charAt(pos++);
                    switch (esc) {
                        case '"', '\\', '/' -> sb.append(esc);
                        case 'b' -> sb.append('\b');
                        case 'f' -> sb.append('\f');
                        case 'n' -> sb.append('\n');
                        case 'r' -> sb.append('\r');
                        case 't' -> sb.append('\t');
                        case 'u' -> {
                            if (pos + 4 > input.length()) {
                                throw new IllegalArgumentException("Invalid unicode escape");
                            }
                            int code = Integer.parseInt(input.substring(pos, pos + 4), 16);
                            sb.append((char) code);
                            pos += 4;
                        }
                        default -> throw new IllegalArgumentException("Invalid escape \\" + esc);
                    }
                } else {
                    sb.append(c);
                }
            }
            throw new IllegalArgumentException("Unterminated JSON string");
        }

        private Number readNumber() {
            int start = pos;
            if (peek('-')) pos++;
            while (pos < input.length() && Character.isDigit(input.charAt(pos))) pos++;
            boolean fractional = false;
            if (peek('.')) {
                fractional = true;
                pos++;
                while (pos < input.length() && Character.isDigit(input.charAt(pos))) pos++;
            }
            if (peek('e') || peek('E')) {
                fractional = true;
                pos++;
                if (peek('+') || peek('-')) pos++;
                while (pos < input.length() && Character.isDigit(input.charAt(pos))) pos++;
            }
            String token = input.substring(start, pos);
            try {
                if (fractional) return Double.parseDouble(token);
                long lv = Long.parseLong(token);
                if (lv >= Integer.MIN_VALUE && lv <= Integer.MAX_VALUE) return (int) lv;
                return lv;
            } catch (NumberFormatException ex) {
                throw new IllegalArgumentException("Invalid JSON number: " + token, ex);
            }
        }

        private Object readLiteral(String expected, Object value) {
            if (!input.startsWith(expected, pos)) {
                throw new IllegalArgumentException("Invalid JSON literal at " + pos);
            }
            pos += expected.length();
            return value;
        }

        private void skipWhitespace() {
            while (pos < input.length()) {
                char c = input.charAt(pos);
                if (c == ' ' || c == '\t' || c == '\r' || c == '\n') pos++;
                else break;
            }
        }

        private boolean peek(char expected) {
            return pos < input.length() && input.charAt(pos) == expected;
        }

        private void expect(char expected) {
            if (!peek(expected)) {
                throw new IllegalArgumentException(
                        "Expected '" + expected + "' at position " + pos);
            }
            pos++;
        }
    }
}
