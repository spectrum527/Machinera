package com.machinera.mhera.content;

import com.machinera.mhera.api.ExtensionRegistration;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Predicate;

/**
 * Public thread-safe registry for Machinera's thermal, carbonization, electrolysis, and matter
 * amplification processes: Fermenter, Coke Kiln, Electrolyzer, Classic Electrolyzer, and Mass
 * Fabricator / Matter Generator amplifiers.
 */
public final class ThermalProcessRegistry {
    /**
     * One Fermenter process converting an input fluid with heat into gas and optional byproduct.
     */
    public record FermenterRecipe(
            String id,
            String inputFluid,
            int inputMb,
            String outputFluid,
            int outputMb,
            int heatCost,
            String byproductItemId,
            int byproductCount,
            int byproductIntervalCycles) {
        /** Validates recipe identifiers and positive quantities. */
        public FermenterRecipe {
            if (id == null
                    || id.isBlank()
                    || inputFluid == null
                    || inputFluid.isBlank()
                    || outputFluid == null
                    || outputFluid.isBlank()
                    || inputMb <= 0
                    || outputMb <= 0
                    || heatCost <= 0
                    || byproductCount < 0
                    || byproductIntervalCycles < 0) {
                throw new IllegalArgumentException("Invalid fermenter recipe: " + id);
            }
            byproductItemId = byproductItemId == null ? "" : byproductItemId.trim();
        }
    }

    /** One Coke Kiln process carbonizing a solid fuel into an output item and creosote/fluid. */
    public record CokeKilnRecipe(
            String id,
            String inputIdOrTag,
            String outputItemId,
            int outputCount,
            String byproductFluid,
            int byproductMb,
            int durationTicks) {
        /** Validates identifiers and positive quantities. */
        public CokeKilnRecipe {
            if (id == null
                    || id.isBlank()
                    || inputIdOrTag == null
                    || inputIdOrTag.isBlank()
                    || outputItemId == null
                    || outputItemId.isBlank()
                    || outputCount <= 0
                    || byproductFluid == null
                    || byproductFluid.isBlank()
                    || byproductMb < 0
                    || durationTicks < 0) {
                throw new IllegalArgumentException("Invalid coke kiln recipe: " + id);
            }
            inputIdOrTag = inputIdOrTag.trim();
        }

        /** Returns whether the input matches an item tag ({@code #ns:path}). */
        public boolean isTag() {
            return inputIdOrTag.startsWith("#");
        }
    }

    /** One fluid Electrolyzer process splitting an input fluid into up to three output fluids. */
    public record ElectrolyzerRecipe(
            String id,
            String inputFluid,
            int inputMb,
            String primaryFluid,
            int primaryMb,
            String secondaryFluid,
            int secondaryMb,
            String tertiaryFluid,
            int tertiaryMb,
            int durationTicks,
            int energyPerTick) {
        /** Validates identifiers and positive input/primary quantities. */
        public ElectrolyzerRecipe {
            if (id == null
                    || id.isBlank()
                    || inputFluid == null
                    || inputFluid.isBlank()
                    || primaryFluid == null
                    || primaryFluid.isBlank()
                    || inputMb <= 0
                    || primaryMb <= 0
                    || secondaryMb < 0
                    || tertiaryMb < 0
                    || durationTicks < 0
                    || energyPerTick < 0) {
                throw new IllegalArgumentException("Invalid electrolyzer recipe: " + id);
            }
            secondaryFluid = secondaryFluid == null ? "" : secondaryFluid.trim();
            tertiaryFluid = tertiaryFluid == null ? "" : tertiaryFluid.trim();
        }

        /** Two-output electrolyzer recipe delegating with no tertiary fluid output. */
        public ElectrolyzerRecipe(
                String id,
                String inputFluid,
                int inputMb,
                String primaryFluid,
                int primaryMb,
                String secondaryFluid,
                int secondaryMb,
                int durationTicks,
                int energyPerTick) {
            this(
                    id,
                    inputFluid,
                    inputMb,
                    primaryFluid,
                    primaryMb,
                    secondaryFluid,
                    secondaryMb,
                    "",
                    0,
                    durationTicks,
                    energyPerTick);
        }

        /** Returns whether this recipe defines a non-empty secondary fluid product. */
        public boolean hasSecondary() {
            return !secondaryFluid.isEmpty() && secondaryMb > 0;
        }

        /** Returns whether this recipe defines a non-empty tertiary fluid product. */
        public boolean hasTertiary() {
            return !tertiaryFluid.isEmpty() && tertiaryMb > 0;
        }

        /** Returns the number of active output fluids produced by this recipe (1..3). */
        public int outputCount() {
            return 1 + (hasSecondary() ? 1 : 0) + (hasTertiary() ? 1 : 0);
        }

        /**
         * Returns the fluid ID for product {@code slot} ({@code 0}=primary, {@code 1}=secondary,
         * {@code 2}=tertiary), or {@code ""} when that slot is unused or out of range.
         */
        public String outputFluid(int slot) {
            return switch (slot) {
                case 0 -> primaryFluid;
                case 1 -> hasSecondary() ? secondaryFluid : "";
                case 2 -> hasTertiary() ? tertiaryFluid : "";
                default -> "";
            };
        }

        /**
         * Returns the millibucket volume for product {@code slot} ({@code 0}=primary, {@code
         * 1}=secondary, {@code 2}=tertiary), or {@code 0} when that slot is unused or out of range.
         */
        public int outputMb(int slot) {
            return switch (slot) {
                case 0 -> primaryMb;
                case 1 -> hasSecondary() ? secondaryMb : 0;
                case 2 -> hasTertiary() ? tertiaryMb : 0;
                default -> 0;
            };
        }
    }

    /** One Classic Electrolyzer cell charge/discharge recipe paired with an adjacent EU storage. */
    public record ClassicElectrolyzerRecipe(
            String id,
            boolean dischargeMode,
            String inputItemId,
            String outputItemId,
            int energyDeltaEu,
            int durationTicks) {
        /** Validates identifiers and non-zero energy delta. */
        public ClassicElectrolyzerRecipe {
            if (id == null
                    || id.isBlank()
                    || inputItemId == null
                    || inputItemId.isBlank()
                    || outputItemId == null
                    || outputItemId.isBlank()
                    || energyDeltaEu == 0
                    || durationTicks < 0) {
                throw new IllegalArgumentException("Invalid classic electrolyzer recipe: " + id);
            }
        }
    }

    private static final List<FermenterRecipe> BUILTIN_FERMENTER =
            List.of(
                    new FermenterRecipe(
                            "mhera:biomass_fermentation",
                            "mhera:biomass",
                            20,
                            "mhera:biogas",
                            400,
                            800,
                            "mhera:fertilizer",
                            1,
                            25));

    private static final List<CokeKilnRecipe> BUILTIN_COKE_KILN =
            List.of(
                    new CokeKilnRecipe(
                            "mhera:coal_coking",
                            "minecraft:coal",
                            "mhera:coke",
                            1,
                            "mhera:creosote",
                            500,
                            1200),
                    new CokeKilnRecipe(
                            "mhera:log_coking",
                            "#minecraft:logs",
                            "minecraft:charcoal",
                            1,
                            "mhera:creosote",
                            250,
                            1200));

    private static final List<ElectrolyzerRecipe> BUILTIN_ELECTROLYZER =
            List.of(
                    new ElectrolyzerRecipe(
                            "mhera:water_electrolysis",
                            "minecraft:water",
                            40,
                            "mhera:hydrogen",
                            40,
                            "mhera:oxygen",
                            20,
                            "",
                            0,
                            0,
                            0),
                    new ElectrolyzerRecipe(
                            "mhera:heavy_water_electrolysis",
                            "mhera:heavy_water",
                            40,
                            "mhera:deuterium",
                            40,
                            "mhera:oxygen",
                            20,
                            100,
                            64),
                    new ElectrolyzerRecipe(
                            "mhera:superheavy_water_electrolysis",
                            "mhera:superheavy_water",
                            40,
                            "mhera:tritium",
                            40,
                            "mhera:oxygen",
                            20,
                            100,
                            64),
                    new ElectrolyzerRecipe(
                            "mhera:brine_electrolysis",
                            "mhera:brine",
                            200,
                            "mhera:sodium_hydroxide",
                            200,
                            "mhera:chlorine",
                            100,
                            "mhera:hydrogen",
                            100,
                            200,
                            128),
                    new ElectrolyzerRecipe(
                            "mhera:sodium_chloride_solution_electrolysis",
                            "mhera:sodium_chloride_solution",
                            200,
                            "mhera:sodium_hydroxide",
                            200,
                            "mhera:chlorine",
                            100,
                            "mhera:hydrogen",
                            100,
                            200,
                            128));

    private static final List<ClassicElectrolyzerRecipe> BUILTIN_CLASSIC_ELECTROLYZER =
            List.of(
                    new ClassicElectrolyzerRecipe(
                            "mhera:charge_water_cell",
                            false,
                            "mhera:water_cell",
                            "mhera:electrolyzed_water_cell",
                            -80_000,
                            0),
                    new ClassicElectrolyzerRecipe(
                            "mhera:discharge_water_cell",
                            true,
                            "mhera:electrolyzed_water_cell",
                            "mhera:water_cell",
                            72_000,
                            0));

    private static final Map<String, Integer> BUILTIN_AMPLIFIERS =
            Map.of("mhera:scrap", 600_000, "mhera:scrap_box", 5_400_000);

    private static final List<FermenterRecipe> ADDON_FERMENTER = new CopyOnWriteArrayList<>();
    private static final List<CokeKilnRecipe> ADDON_COKE_KILN = new CopyOnWriteArrayList<>();
    private static final List<ElectrolyzerRecipe> ADDON_ELECTROLYZER = new CopyOnWriteArrayList<>();
    private static final List<ClassicElectrolyzerRecipe> ADDON_CLASSIC_ELECTROLYZER =
            new CopyOnWriteArrayList<>();
    private static final Map<String, Integer> ADDON_AMPLIFIERS = new ConcurrentHashMap<>();
    private static final List<String> ADDON_AMPLIFIER_ORDER = new CopyOnWriteArrayList<>();

    private static volatile List<FermenterRecipe> datapackFermenter = List.of();
    private static volatile List<ElectrolyzerRecipe> datapackElectrolyzer = List.of();
    private static volatile Map<String, Integer> datapackAmplifiers = Map.of();

    private ThermalProcessRegistry() {}

    /** Registers an addon Fermenter recipe. */
    public static void registerFermenter(FermenterRecipe recipe) {
        ExtensionRegistration.append(ADDON_FERMENTER, Objects.requireNonNull(recipe, "recipe"));
    }

    /**
     * Replaces the data-driven Fermenter recipe overlay loaded from {@code
     * data/<ns>/mhera_recipes/fermenter/*.json} without disturbing built-in or addon recipes.
     */
    public static synchronized void applyDatapackFermenter(List<FermenterRecipe> recipes) {
        if (recipes == null || recipes.isEmpty()) {
            datapackFermenter = List.of();
            return;
        }
        datapackFermenter = recipes.stream().filter(Objects::nonNull).toList();
    }

    /** Finds a matching Fermenter recipe for {@code fluidId} (exact match or fluid tag). */
    public static FermenterRecipe findFermenter(String fluidId, Predicate<String> matchesFluidTag) {
        if (fluidId == null || fluidId.isEmpty()) return null;
        for (var recipe : datapackFermenter) {
            if (matchesFluidRef(recipe.inputFluid(), fluidId, matchesFluidTag)) return recipe;
        }
        for (var recipe : ADDON_FERMENTER) {
            if (matchesFluidRef(recipe.inputFluid(), fluidId, matchesFluidTag)) return recipe;
        }
        for (var recipe : BUILTIN_FERMENTER) {
            if (matchesFluidRef(recipe.inputFluid(), fluidId, matchesFluidTag)) return recipe;
        }
        return null;
    }

    /** Returns all built-in, addon, and active data-driven Fermenter recipes. */
    public static List<FermenterRecipe> allFermenterRecipes() {
        var merged = new LinkedHashMap<String, FermenterRecipe>();
        BUILTIN_FERMENTER.forEach(r -> merged.put(r.id(), r));
        ADDON_FERMENTER.forEach(r -> merged.put(r.id(), r));
        datapackFermenter.forEach(r -> merged.put(r.id(), r));
        return List.copyOf(merged.values());
    }

    /** Registers an addon Coke Kiln carbonization recipe. */
    public static void registerCokeKiln(CokeKilnRecipe recipe) {
        ExtensionRegistration.append(ADDON_COKE_KILN, Objects.requireNonNull(recipe, "recipe"));
    }

    /** Finds a matching Coke Kiln recipe for {@code itemId} (exact match before tags). */
    public static CokeKilnRecipe findCokeKiln(String itemId, Predicate<String> matchesItemTag) {
        if (itemId == null || itemId.isEmpty()) return null;
        for (var recipe : ADDON_COKE_KILN) {
            if (!recipe.isTag() && recipe.inputIdOrTag().equals(itemId)) return recipe;
        }
        for (var recipe : BUILTIN_COKE_KILN) {
            if (!recipe.isTag() && recipe.inputIdOrTag().equals(itemId)) return recipe;
        }
        if (matchesItemTag != null) {
            for (var recipe : ADDON_COKE_KILN) {
                if (recipe.isTag()
                        && ProcessingMachine.matchesTagAlias(
                                recipe.inputIdOrTag().substring(1), matchesItemTag)) {
                    return recipe;
                }
            }
            for (var recipe : BUILTIN_COKE_KILN) {
                if (recipe.isTag()
                        && ProcessingMachine.matchesTagAlias(
                                recipe.inputIdOrTag().substring(1), matchesItemTag)) {
                    return recipe;
                }
            }
        }
        return null;
    }

    /** Returns all built-in and addon Coke Kiln recipes. */
    public static List<CokeKilnRecipe> allCokeKilnRecipes() {
        var merged = new LinkedHashMap<String, CokeKilnRecipe>();
        BUILTIN_COKE_KILN.forEach(r -> merged.put(r.id(), r));
        ADDON_COKE_KILN.forEach(r -> merged.put(r.id(), r));
        return List.copyOf(merged.values());
    }

    /** Registers an addon fluid Electrolyzer recipe. */
    public static void registerElectrolyzer(ElectrolyzerRecipe recipe) {
        ExtensionRegistration.append(ADDON_ELECTROLYZER, Objects.requireNonNull(recipe, "recipe"));
    }

    /**
     * Replaces the data-driven Electrolyzer recipe overlay loaded from {@code
     * data/<ns>/mhera_recipes/electrolyzer/*.json} without disturbing built-in or addon recipes.
     */
    public static synchronized void applyDatapackElectrolyzer(List<ElectrolyzerRecipe> recipes) {
        if (recipes == null || recipes.isEmpty()) {
            datapackElectrolyzer = List.of();
            return;
        }
        datapackElectrolyzer = recipes.stream().filter(Objects::nonNull).toList();
    }

    /** Finds a matching Electrolyzer recipe for {@code fluidId} (exact match or fluid tag). */
    public static ElectrolyzerRecipe findElectrolyzer(
            String fluidId, Predicate<String> matchesFluidTag) {
        if (fluidId == null || fluidId.isEmpty()) return null;
        for (var recipe : datapackElectrolyzer) {
            if (matchesFluidRef(recipe.inputFluid(), fluidId, matchesFluidTag)) return recipe;
        }
        for (var recipe : ADDON_ELECTROLYZER) {
            if (matchesFluidRef(recipe.inputFluid(), fluidId, matchesFluidTag)) return recipe;
        }
        for (var recipe : BUILTIN_ELECTROLYZER) {
            if (matchesFluidRef(recipe.inputFluid(), fluidId, matchesFluidTag)) return recipe;
        }
        return null;
    }

    /** Returns all built-in, addon, and active data-driven fluid Electrolyzer recipes. */
    public static List<ElectrolyzerRecipe> allElectrolyzerRecipes() {
        var merged = new LinkedHashMap<String, ElectrolyzerRecipe>();
        BUILTIN_ELECTROLYZER.forEach(r -> merged.put(r.id(), r));
        ADDON_ELECTROLYZER.forEach(r -> merged.put(r.id(), r));
        datapackElectrolyzer.forEach(r -> merged.put(r.id(), r));
        return List.copyOf(merged.values());
    }

    /** Registers an addon Classic Electrolyzer recipe. */
    public static void registerClassicElectrolyzer(ClassicElectrolyzerRecipe recipe) {
        ExtensionRegistration.append(
                ADDON_CLASSIC_ELECTROLYZER, Objects.requireNonNull(recipe, "recipe"));
    }

    /** Finds a matching Classic Electrolyzer recipe for the given mode and input item ID. */
    public static ClassicElectrolyzerRecipe findClassicElectrolyzer(
            boolean dischargeMode, String itemId) {
        if (itemId == null || itemId.isEmpty()) return null;
        for (var recipe : ADDON_CLASSIC_ELECTROLYZER) {
            if (recipe.dischargeMode() == dischargeMode && recipe.inputItemId().equals(itemId)) {
                return recipe;
            }
        }
        for (var recipe : BUILTIN_CLASSIC_ELECTROLYZER) {
            if (recipe.dischargeMode() == dischargeMode && recipe.inputItemId().equals(itemId)) {
                return recipe;
            }
        }
        return null;
    }

    /** Returns all built-in and addon Classic Electrolyzer recipes. */
    public static List<ClassicElectrolyzerRecipe> allClassicElectrolyzerRecipes() {
        var merged = new LinkedHashMap<String, ClassicElectrolyzerRecipe>();
        BUILTIN_CLASSIC_ELECTROLYZER.forEach(r -> merged.put(r.id(), r));
        ADDON_CLASSIC_ELECTROLYZER.forEach(r -> merged.put(r.id(), r));
        return List.copyOf(merged.values());
    }

    /**
     * Registers or updates a Mass Fabricator / Matter Generator amplifier item (e.g. {@code
     * mhera:scrap -> 150000}).
     */
    public static void registerAmplifier(String itemId, int value) {
        if (itemId == null || itemId.isBlank() || value <= 0) {
            throw new IllegalArgumentException(
                    "Invalid mass fabricator amplifier: itemId=" + itemId + ", value=" + value);
        }
        String trimmed = itemId.trim();
        if (!ADDON_AMPLIFIERS.containsKey(trimmed)) {
            ExtensionRegistration.append(ADDON_AMPLIFIER_ORDER, trimmed);
        }
        ExtensionRegistration.put(ADDON_AMPLIFIERS, trimmed, value);
    }

    /**
     * Replaces the data-driven Mass Fabricator / Matter Generator amplifier overlay loaded from
     * {@code data/<ns>/mhera_recipes/uu_amplifier/*.json} without disturbing built-in or addon
     * amplifiers.
     */
    public static synchronized void applyDatapackAmplifiers(Map<String, Integer> amplifiers) {
        if (amplifiers == null || amplifiers.isEmpty()) {
            datapackAmplifiers = Map.of();
            return;
        }
        var copy = new LinkedHashMap<String, Integer>();
        for (var entry : amplifiers.entrySet()) {
            if (entry.getKey() != null
                    && !entry.getKey().isBlank()
                    && entry.getValue() != null
                    && entry.getValue() > 0) {
                copy.put(entry.getKey().trim(), entry.getValue());
            }
        }
        datapackAmplifiers = Collections.unmodifiableMap(copy);
    }

    /** Returns the amplifier points contributed by one item of {@code itemId}, or {@code 0}. */
    public static int amplifierValue(String itemId) {
        if (itemId == null || itemId.isEmpty()) return 0;
        Integer datapack = datapackAmplifiers.get(itemId);
        if (datapack != null) return datapack;
        Integer addon = ADDON_AMPLIFIERS.get(itemId);
        if (addon != null) return addon;
        return BUILTIN_AMPLIFIERS.getOrDefault(itemId, 0);
    }

    /**
     * Returns all built-in, addon, and active data-driven Mass Fabricator amplifiers in
     * deterministic display order.
     */
    public static Map<String, Integer> allAmplifiers() {
        var merged = new LinkedHashMap<String, Integer>();
        merged.put("mhera:scrap", BUILTIN_AMPLIFIERS.get("mhera:scrap"));
        merged.put("mhera:scrap_box", BUILTIN_AMPLIFIERS.get("mhera:scrap_box"));
        for (String id : ADDON_AMPLIFIER_ORDER) {
            Integer val = ADDON_AMPLIFIERS.get(id);
            if (val != null) merged.put(id, val);
        }
        merged.putAll(datapackAmplifiers);
        return Collections.unmodifiableMap(merged);
    }

    private static boolean matchesFluidRef(
            String required, String fluidId, Predicate<String> matchesFluidTag) {
        if (required.startsWith("#")) {
            return matchesFluidTag != null
                    && ProcessingMachine.matchesTagAlias(required.substring(1), matchesFluidTag);
        }
        if (required.equals(fluidId)) return true;
        if (matchesFluidTag == null) return false;
        if (required.equals("minecraft:water")) {
            return ProcessingMachine.matchesTagAlias("c:water", matchesFluidTag)
                    || matchesFluidTag.test("minecraft:water");
        }
        if (required.equals("mhera:biomass")) {
            return ProcessingMachine.matchesTagAlias("c:biomass", matchesFluidTag);
        }
        if (required.equals("mhera:brine")) {
            return ProcessingMachine.matchesTagAlias("c:brine", matchesFluidTag);
        }
        if (required.equals("mhera:sodium_hydroxide")) {
            return ProcessingMachine.matchesTagAlias("c:sodium_hydroxide", matchesFluidTag);
        }
        if (required.equals("mhera:chlorine")) {
            return ProcessingMachine.matchesTagAlias("c:chlorine", matchesFluidTag);
        }
        if (required.equals("mhera:sodium_chloride_solution")) {
            return ProcessingMachine.matchesTagAlias("c:sodium_chloride_solution", matchesFluidTag);
        }
        if (required.equals("mhera:sodium_chlorate_solution")) {
            return ProcessingMachine.matchesTagAlias("c:sodium_chlorate_solution", matchesFluidTag);
        }
        if (required.equals("mhera:organic_herbicide")) {
            return ProcessingMachine.matchesTagAlias("c:organic_herbicide", matchesFluidTag);
        }
        if (required.equals("mhera:fertilizer_slurry")) {
            return ProcessingMachine.matchesTagAlias("c:fertilizer_slurry", matchesFluidTag);
        }
        return false;
    }

    /** Clears data-driven thermal process overlays; intended strictly for isolated unit tests. */
    public static synchronized void clearDatapackForTest() {
        datapackFermenter = List.of();
        datapackElectrolyzer = List.of();
        datapackAmplifiers = Map.of();
    }

    /** Clears addon thermal process registrations; intended strictly for isolated unit tests. */
    public static void clearAddonsForTest() {
        ADDON_FERMENTER.clear();
        ADDON_COKE_KILN.clear();
        ADDON_ELECTROLYZER.clear();
        ADDON_CLASSIC_ELECTROLYZER.clear();
        ADDON_AMPLIFIERS.clear();
        ADDON_AMPLIFIER_ORDER.clear();
    }
}
