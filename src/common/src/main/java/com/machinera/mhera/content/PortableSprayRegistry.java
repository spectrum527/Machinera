package com.machinera.mhera.content;

import com.machinera.mhera.api.ExtensionRegistration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Predicate;

/**
 * Public thread-safe registry for portable fluid spray weapons: High-Pressure Flamethrower fuels
 * and Chemical Sprayer agents.
 *
 * <p>Entries support exact fluid IDs ({@code ns:path}) and fluid tags ({@code #ns:path}). Exact IDs
 * always take precedence over tag matches, addon registrations take precedence over built-in
 * entries, and tag lookups expand cross-loader {@code c:}/{@code forge:} aliases via {@link
 * ProcessingMachine#matchesTagAlias(String, Predicate)}.
 */
public final class PortableSprayRegistry {
    /** Default internal fluid tank capacity for portable spray equipment, in millibuckets. */
    public static final int DEFAULT_CAPACITY_MB = 4000;

    /**
     * Default durability corrosion per hit pulse inflicted on leather/fur armor by caustic alkali.
     */
    public static final int DEFAULT_ALKALI_ARMOR_CORROSION = 20;

    /**
     * Item tag allowing datapacks and addons to mark additional leather/fur armors as
     * alkali-corrodible.
     */
    public static final String ALKALI_CORRODIBLE_ARMOR_TAG = "mhera:alkali_corrodible_armor";

    /** Additional damageable metal armor susceptible to sulfuric acid. */
    public static final String ACID_CORRODIBLE_ARMOR_TAG = "mhera:acid_corrodible_armor";

    private static final int BLINDNESS_TICKS = 60;
    private static final Set<String> ACID_ARMOR =
            Set.copyOf(IndustrialMaterials.rows("acid-corrodible-armor.tsv"));

    /** Flammable fuel profile for the High-Pressure Flamethrower. */
    public record FlammableSprayFuel(
            String id,
            String fluidIdOrTag,
            int mbPerTick,
            double range,
            double coneHalfAngleDeg,
            float fireDamage,
            int igniteSeconds,
            int flameColorRgb) {
        /** Validates identifiers, positive consumption/geometry, and non-negative combat stats. */
        public FlammableSprayFuel {
            if (id == null
                    || id.isBlank()
                    || fluidIdOrTag == null
                    || fluidIdOrTag.isBlank()
                    || mbPerTick <= 0
                    || !Double.isFinite(range)
                    || range <= 0.0
                    || !Double.isFinite(coneHalfAngleDeg)
                    || coneHalfAngleDeg <= 0.0
                    || coneHalfAngleDeg > 90.0
                    || !Float.isFinite(fireDamage)
                    || fireDamage < 0.0f
                    || igniteSeconds < 0) {
                throw new IllegalArgumentException("Invalid flammable spray fuel: " + id);
            }
            id = id.trim();
            fluidIdOrTag = fluidIdOrTag.trim();
            flameColorRgb = flameColorRgb & 0x00FFFFFF;
        }

        /** Returns whether this entry matches a fluid tag ({@code #ns:path}) rather than an ID. */
        public boolean isTag() {
            return fluidIdOrTag.startsWith("#");
        }
    }

    /** Secondary status effect mode applied by a {@link ChemicalSprayAgent}. */
    public enum SprayEffectMode {
        /** Applies no extra status effect beyond direct damage. */
        NONE,
        /** Applies Poison to living targets, falling back to Weakness on poison-immune mobs. */
        POISON_OR_WEAKNESS,
        /** Applies Blindness to affected targets. */
        BLINDNESS
    }

    /**
     * Physical phase of a {@link ChemicalSprayAgent}, distinguishing Gas Mode and Atomization Mode
     * in the Fluid Spreader.
     */
    public enum SprayMedium {
        /** Infer phase at runtime from the fluid's registered density ({@code density <= 0}). */
        AUTO,
        /** Gaseous chemical agent dispersed by the Fluid Spreader in Gas Mode. */
        GAS,
        /** Liquid chemical agent atomized by the Fluid Spreader in Atomization Mode. */
        LIQUID
    }

    /** Chemical agent profile for the Chemical Sprayer and Fluid Spreader. */
    public record ChemicalSprayAgent(
            String id,
            String fluidIdOrTag,
            int mbPerTick,
            double range,
            double coneHalfAngleDeg,
            float physicalDamage,
            float magicDamage,
            int cloudDurationTicks,
            double cloudRadius,
            int particleColorRgb,
            SprayEffectMode effectMode,
            int effectDurationTicks,
            int effectAmplifier,
            float suitDamageMultiplier,
            int armorCorrosionDurability,
            SprayMedium medium) {
        /**
         * Backward-compatible 14-argument constructor without armor corrosion or explicit phase.
         */
        public ChemicalSprayAgent(
                String id,
                String fluidIdOrTag,
                int mbPerTick,
                double range,
                double coneHalfAngleDeg,
                float physicalDamage,
                float magicDamage,
                int cloudDurationTicks,
                double cloudRadius,
                int particleColorRgb,
                SprayEffectMode effectMode,
                int effectDurationTicks,
                int effectAmplifier,
                float suitDamageMultiplier) {
            this(
                    id,
                    fluidIdOrTag,
                    mbPerTick,
                    range,
                    coneHalfAngleDeg,
                    physicalDamage,
                    magicDamage,
                    cloudDurationTicks,
                    cloudRadius,
                    particleColorRgb,
                    effectMode,
                    effectDurationTicks,
                    effectAmplifier,
                    suitDamageMultiplier,
                    0,
                    SprayMedium.AUTO);
        }

        /**
         * Backward-compatible 15-argument constructor defaulting fluid phase to {@link
         * SprayMedium#AUTO}.
         */
        public ChemicalSprayAgent(
                String id,
                String fluidIdOrTag,
                int mbPerTick,
                double range,
                double coneHalfAngleDeg,
                float physicalDamage,
                float magicDamage,
                int cloudDurationTicks,
                double cloudRadius,
                int particleColorRgb,
                SprayEffectMode effectMode,
                int effectDurationTicks,
                int effectAmplifier,
                float suitDamageMultiplier,
                int armorCorrosionDurability) {
            this(
                    id,
                    fluidIdOrTag,
                    mbPerTick,
                    range,
                    coneHalfAngleDeg,
                    physicalDamage,
                    magicDamage,
                    cloudDurationTicks,
                    cloudRadius,
                    particleColorRgb,
                    effectMode,
                    effectDurationTicks,
                    effectAmplifier,
                    suitDamageMultiplier,
                    armorCorrosionDurability,
                    SprayMedium.AUTO);
        }

        /** Validates identifiers, positive consumption/geometry, and non-negative combat stats. */
        public ChemicalSprayAgent {
            if (id == null
                    || id.isBlank()
                    || fluidIdOrTag == null
                    || fluidIdOrTag.isBlank()
                    || mbPerTick <= 0
                    || !Double.isFinite(range)
                    || range <= 0.0
                    || !Double.isFinite(coneHalfAngleDeg)
                    || coneHalfAngleDeg <= 0.0
                    || coneHalfAngleDeg > 90.0
                    || !Float.isFinite(physicalDamage)
                    || physicalDamage < 0.0f
                    || !Float.isFinite(magicDamage)
                    || magicDamage < 0.0f
                    || cloudDurationTicks < 0
                    || !Double.isFinite(cloudRadius)
                    || cloudRadius < 0.0
                    || effectDurationTicks < 0
                    || effectAmplifier < 0
                    || !Float.isFinite(suitDamageMultiplier)
                    || suitDamageMultiplier < 0.0f
                    || armorCorrosionDurability < 0) {
                throw new IllegalArgumentException("Invalid chemical spray agent: " + id);
            }
            id = id.trim();
            fluidIdOrTag = fluidIdOrTag.trim();
            particleColorRgb = particleColorRgb & 0x00FFFFFF;
            effectMode = effectMode == null ? SprayEffectMode.NONE : effectMode;
            medium = medium == null ? SprayMedium.AUTO : medium;
        }

        /** Returns whether this entry matches a fluid tag ({@code #ns:path}) rather than an ID. */
        public boolean isTag() {
            return fluidIdOrTag.startsWith("#");
        }
    }

    private static final List<FlammableSprayFuel> BUILTIN_FLAMMABLE =
            List.of(
                    new FlammableSprayFuel(
                            "mhera:flammable_hydrogen",
                            "mhera:hydrogen",
                            10,
                            8.5,
                            24.0,
                            6.5f,
                            6,
                            0x90D8FF),
                    new FlammableSprayFuel(
                            "mhera:flammable_biogas",
                            "mhera:biogas",
                            12,
                            7.0,
                            22.0,
                            5.0f,
                            5,
                            0xFFA830),
                    new FlammableSprayFuel(
                            "mhera:flammable_natural_gas",
                            "ecera:natural_gas",
                            10,
                            8.0,
                            24.0,
                            6.0f,
                            6,
                            0x60C8FF),
                    new FlammableSprayFuel(
                            "mhera:flammable_water_gas",
                            "ecera:water_gas",
                            12,
                            7.5,
                            22.0,
                            5.5f,
                            5,
                            0x7CE8E0),
                    new FlammableSprayFuel(
                            "mhera:flammable_creosote",
                            "mhera:creosote",
                            15,
                            6.5,
                            20.0,
                            5.5f,
                            8,
                            0xFF6A18));

    private static final List<ChemicalSprayAgent> BUILTIN_CHEMICAL =
            List.of(
                    new ChemicalSprayAgent(
                            "mhera:chemical_chlorine",
                            "mhera:chlorine",
                            10,
                            8.5,
                            28.0,
                            0.0f,
                            7.5f,
                            60,
                            3.2,
                            0xD6E84C,
                            SprayEffectMode.POISON_OR_WEAKNESS,
                            120,
                            1,
                            0.0f,
                            0,
                            SprayMedium.GAS),
                    new ChemicalSprayAgent(
                            "mhera:chemical_sulfuric_acid",
                            "mhera:sulfuric_acid",
                            10,
                            7.0,
                            24.0,
                            3.0f,
                            3.0f,
                            40,
                            2.5,
                            0xD8EB64,
                            SprayEffectMode.BLINDNESS,
                            BLINDNESS_TICKS,
                            0,
                            0.0f,
                            12,
                            SprayMedium.LIQUID),
                    new ChemicalSprayAgent(
                            "mhera:chemical_sodium_hydroxide",
                            "mhera:sodium_hydroxide",
                            12,
                            8.0,
                            26.0,
                            4.5f,
                            4.5f,
                            60,
                            3.0,
                            0xE6F0FA,
                            SprayEffectMode.BLINDNESS,
                            BLINDNESS_TICKS,
                            0,
                            0.25f,
                            DEFAULT_ALKALI_ARMOR_CORROSION,
                            SprayMedium.LIQUID));

    /** Reports whether a specific metal armor piece is in the built-in acid list. */
    public static boolean isAcidCorrodibleArmor(String itemId) {
        return isAcidCorrodibleArmor(itemId, null);
    }

    /**
     * Matches optional armor without linking addon classes. A broad pack tag cannot opt gold in.
     */
    public static boolean isAcidCorrodibleArmor(String itemId, Predicate<String> matchesItemTag) {
        if (itemId == null
                || itemId.isBlank()
                || itemId.startsWith("minecraft:golden_")
                || itemId.equals("aether:golden_gloves")) return false;
        return ACID_ARMOR.contains(itemId)
                || (matchesItemTag != null && matchesItemTag.test(ACID_CORRODIBLE_ARMOR_TAG));
    }

    private static final List<String> BUILTIN_ALKALI_CORRODIBLE_ARMOR =
            List.of(
                    // Vanilla leather armors
                    "minecraft:leather_helmet",
                    "minecraft:leather_chestplate",
                    "minecraft:leather_leggings",
                    "minecraft:leather_boots",
                    "minecraft:leather_horse_armor",
                    // Twilight Forest fur armors (integrated by Advera)
                    "twilightforest:arctic_helmet",
                    "twilightforest:arctic_chestplate",
                    "twilightforest:arctic_leggings",
                    "twilightforest:arctic_boots",
                    "twilightforest:yeti_helmet",
                    "twilightforest:yeti_chestplate",
                    "twilightforest:yeti_leggings",
                    "twilightforest:yeti_boots",
                    // Ice and Fire troll leather & sheep wool armors (integrated by Advera)
                    "iceandfire:armor_troll_forest_helmet",
                    "iceandfire:armor_troll_forest_chestplate",
                    "iceandfire:armor_troll_forest_leggings",
                    "iceandfire:armor_troll_forest_boots",
                    "iceandfire:armor_troll_frost_helmet",
                    "iceandfire:armor_troll_frost_chestplate",
                    "iceandfire:armor_troll_frost_leggings",
                    "iceandfire:armor_troll_frost_boots",
                    "iceandfire:armor_troll_mountain_helmet",
                    "iceandfire:armor_troll_mountain_chestplate",
                    "iceandfire:armor_troll_mountain_leggings",
                    "iceandfire:armor_troll_mountain_boots",
                    "iceandfire:troll_leather_forest_helmet",
                    "iceandfire:troll_leather_forest_chestplate",
                    "iceandfire:troll_leather_forest_leggings",
                    "iceandfire:troll_leather_forest_boots",
                    "iceandfire:troll_leather_frost_helmet",
                    "iceandfire:troll_leather_frost_chestplate",
                    "iceandfire:troll_leather_frost_leggings",
                    "iceandfire:troll_leather_frost_boots",
                    "iceandfire:troll_leather_mountain_helmet",
                    "iceandfire:troll_leather_mountain_chestplate",
                    "iceandfire:troll_leather_mountain_leggings",
                    "iceandfire:troll_leather_mountain_boots",
                    "iceandfire:sheep_helmet",
                    "iceandfire:sheep_chestplate",
                    "iceandfire:sheep_leggings",
                    "iceandfire:sheep_boots",
                    // Aether leather accessory (integrated by Advera)
                    "aether:leather_gloves",
                    // Extensible datapack & ecosystem tags
                    "#" + ALKALI_CORRODIBLE_ARMOR_TAG,
                    "#c:armors/leather",
                    "#c:armors/fur");

    private static final List<FlammableSprayFuel> ADDON_FLAMMABLE = new CopyOnWriteArrayList<>();
    private static final List<ChemicalSprayAgent> ADDON_CHEMICAL = new CopyOnWriteArrayList<>();
    private static final List<String> ADDON_ALKALI_CORRODIBLE_ARMOR = new CopyOnWriteArrayList<>();

    private static volatile List<FlammableSprayFuel> datapackFlammable = List.of();
    private static volatile List<ChemicalSprayAgent> datapackChemical = List.of();

    private PortableSprayRegistry() {}

    /** Registers an addon flammable fuel for the High-Pressure Flamethrower. */
    public static void registerFlammableFuel(FlammableSprayFuel fuel) {
        ExtensionRegistration.append(ADDON_FLAMMABLE, Objects.requireNonNull(fuel, "fuel"));
    }

    /**
     * Replaces the data-driven flammable spray fuel overlay without disturbing built-in or addon
     * fuels.
     */
    public static synchronized void applyDatapackFlammableFuels(List<FlammableSprayFuel> fuels) {
        if (fuels == null || fuels.isEmpty()) {
            datapackFlammable = List.of();
            return;
        }
        datapackFlammable = fuels.stream().filter(Objects::nonNull).toList();
    }

    /**
     * Resolves a flammable spray fuel for {@code fluidId}, checking exact fluid IDs (datapack, then
     * addon, then built-in) before fluid tags and canonical built-in {@code c:}/{@code forge:} tag
     * fallbacks.
     */
    public static FlammableSprayFuel findFlammableFuel(
            String fluidId, Predicate<String> matchesFluidTag) {
        if (fluidId == null || fluidId.isEmpty()) {
            return null;
        }
        for (var fuel : datapackFlammable) {
            if (!fuel.isTag() && fuel.fluidIdOrTag().equals(fluidId)) {
                return fuel;
            }
        }
        for (var fuel : ADDON_FLAMMABLE) {
            if (!fuel.isTag() && fuel.fluidIdOrTag().equals(fluidId)) {
                return fuel;
            }
        }
        for (var fuel : BUILTIN_FLAMMABLE) {
            if (!fuel.isTag() && fuel.fluidIdOrTag().equals(fluidId)) {
                return fuel;
            }
        }
        if (matchesFluidTag != null) {
            for (var fuel : datapackFlammable) {
                if (fuel.isTag()
                        && ProcessingMachine.matchesTagAlias(
                                fuel.fluidIdOrTag().substring(1), matchesFluidTag)) {
                    return fuel;
                }
            }
            for (var fuel : ADDON_FLAMMABLE) {
                if (fuel.isTag()
                        && ProcessingMachine.matchesTagAlias(
                                fuel.fluidIdOrTag().substring(1), matchesFluidTag)) {
                    return fuel;
                }
            }
            for (var fuel : BUILTIN_FLAMMABLE) {
                if (matchesBuiltinCanonicalTag(fuel.fluidIdOrTag(), matchesFluidTag)) {
                    return fuel;
                }
            }
        }
        return null;
    }

    /** Returns whether {@code fluidId} is accepted by the High-Pressure Flamethrower. */
    public static boolean isFlammableFuel(String fluidId, Predicate<String> matchesFluidTag) {
        return findFlammableFuel(fluidId, matchesFluidTag) != null;
    }

    /**
     * Returns all built-in, addon, and active data-driven flammable spray fuels in deterministic
     * display order.
     */
    public static List<FlammableSprayFuel> allFlammableFuels() {
        var merged = new LinkedHashMap<String, FlammableSprayFuel>();
        BUILTIN_FLAMMABLE.forEach(f -> merged.put(f.id(), f));
        ADDON_FLAMMABLE.forEach(f -> merged.put(f.id(), f));
        datapackFlammable.forEach(f -> merged.put(f.id(), f));
        return List.copyOf(merged.values());
    }

    /** Registers an addon chemical agent for the Chemical Sprayer. */
    public static void registerChemicalAgent(ChemicalSprayAgent agent) {
        ExtensionRegistration.append(ADDON_CHEMICAL, Objects.requireNonNull(agent, "agent"));
    }

    /**
     * Replaces the data-driven Chemical Sprayer agent overlay loaded from {@code
     * data/<ns>/mhera_recipes/chemical_spray/*.json} without disturbing built-in or addon agents.
     */
    public static synchronized void applyDatapackChemicalAgents(List<ChemicalSprayAgent> agents) {
        if (agents == null || agents.isEmpty()) {
            datapackChemical = List.of();
            return;
        }
        datapackChemical = agents.stream().filter(Objects::nonNull).toList();
    }

    /**
     * Resolves a chemical spray agent for {@code fluidId}, checking exact fluid IDs (datapack, then
     * addon, then built-in) before fluid tags and canonical built-in {@code c:}/{@code forge:} tag
     * fallbacks.
     */
    public static ChemicalSprayAgent findChemicalAgent(
            String fluidId, Predicate<String> matchesFluidTag) {
        if (fluidId == null || fluidId.isEmpty()) {
            return null;
        }
        for (var agent : datapackChemical) {
            if (!agent.isTag() && agent.fluidIdOrTag().equals(fluidId)) {
                return agent;
            }
        }
        for (var agent : ADDON_CHEMICAL) {
            if (!agent.isTag() && agent.fluidIdOrTag().equals(fluidId)) {
                return agent;
            }
        }
        for (var agent : BUILTIN_CHEMICAL) {
            if (!agent.isTag() && agent.fluidIdOrTag().equals(fluidId)) {
                return agent;
            }
        }
        if (matchesFluidTag != null) {
            for (var agent : datapackChemical) {
                if (agent.isTag()
                        && ProcessingMachine.matchesTagAlias(
                                agent.fluidIdOrTag().substring(1), matchesFluidTag)) {
                    return agent;
                }
            }
            for (var agent : ADDON_CHEMICAL) {
                if (agent.isTag()
                        && ProcessingMachine.matchesTagAlias(
                                agent.fluidIdOrTag().substring(1), matchesFluidTag)) {
                    return agent;
                }
            }
            for (var agent : BUILTIN_CHEMICAL) {
                if (matchesBuiltinCanonicalTag(agent.fluidIdOrTag(), matchesFluidTag)) {
                    return agent;
                }
            }
        }
        return null;
    }

    /** Returns whether {@code fluidId} is accepted by the Chemical Sprayer. */
    public static boolean isChemicalAgent(String fluidId, Predicate<String> matchesFluidTag) {
        return findChemicalAgent(fluidId, matchesFluidTag) != null;
    }

    /**
     * Returns all built-in, addon, and active data-driven chemical spray agents in deterministic
     * display order.
     */
    public static List<ChemicalSprayAgent> allChemicalAgents() {
        var merged = new LinkedHashMap<String, ChemicalSprayAgent>();
        BUILTIN_CHEMICAL.forEach(a -> merged.put(a.id(), a));
        ADDON_CHEMICAL.forEach(a -> merged.put(a.id(), a));
        datapackChemical.forEach(a -> merged.put(a.id(), a));
        return List.copyOf(merged.values());
    }

    /**
     * Registers an additional leather, hide, wool, or fur armor item ID ({@code ns:path}) or item
     * tag ({@code #ns:path}) susceptible to strong caustic alkali corrosion.
     */
    public static void registerAlkaliCorrodibleArmor(String itemIdOrTag) {
        if (itemIdOrTag == null || itemIdOrTag.isBlank()) {
            throw new IllegalArgumentException(
                    "Invalid alkali corrodible armor ref: " + itemIdOrTag);
        }
        String trimmed = itemIdOrTag.trim();
        if (!ADDON_ALKALI_CORRODIBLE_ARMOR.contains(trimmed)) {
            ExtensionRegistration.append(ADDON_ALKALI_CORRODIBLE_ARMOR, trimmed);
        }
    }

    /**
     * Reports whether {@code itemId} matches a leather or fur armor item susceptible to caustic
     * alkali durability corrosion, checking addon and built-in IDs plus item tags.
     */
    public static boolean isAlkaliCorrodibleArmor(String itemId, Predicate<String> matchesItemTag) {
        if (itemId == null || itemId.isEmpty()) {
            return false;
        }
        for (String ref : ADDON_ALKALI_CORRODIBLE_ARMOR) {
            if (!ref.startsWith("#") && ref.equals(itemId)) {
                return true;
            }
        }
        for (String ref : BUILTIN_ALKALI_CORRODIBLE_ARMOR) {
            if (!ref.startsWith("#") && ref.equals(itemId)) {
                return true;
            }
        }
        if (matchesItemTag != null) {
            for (String ref : ADDON_ALKALI_CORRODIBLE_ARMOR) {
                if (ref.startsWith("#")
                        && ProcessingMachine.matchesTagAlias(ref.substring(1), matchesItemTag)) {
                    return true;
                }
            }
            for (String ref : BUILTIN_ALKALI_CORRODIBLE_ARMOR) {
                if (ref.startsWith("#")
                        && ProcessingMachine.matchesTagAlias(ref.substring(1), matchesItemTag)) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Returns all built-in and addon alkali-corrodible armor IDs and tags in deterministic order.
     */
    public static List<String> allAlkaliCorrodibleArmors() {
        var merged = new LinkedHashMap<String, String>();
        BUILTIN_ALKALI_CORRODIBLE_ARMOR.forEach(ref -> merged.put(ref, ref));
        ADDON_ALKALI_CORRODIBLE_ARMOR.forEach(ref -> merged.put(ref, ref));
        return List.copyOf(merged.values());
    }

    /** Clears data-driven spray overlays; intended strictly for isolated unit tests. */
    public static synchronized void clearDatapackForTest() {
        datapackFlammable = List.of();
        datapackChemical = List.of();
    }

    /** Clears addon spray registrations; intended strictly for isolated unit tests. */
    public static void clearAddonsForTest() {
        ADDON_FLAMMABLE.clear();
        ADDON_CHEMICAL.clear();
        ADDON_ALKALI_CORRODIBLE_ARMOR.clear();
    }

    private static boolean matchesBuiltinCanonicalTag(
            String fluidIdOrTag, Predicate<String> matchesFluidTag) {
        if (fluidIdOrTag.startsWith("#")) {
            return ProcessingMachine.matchesTagAlias(fluidIdOrTag.substring(1), matchesFluidTag);
        }
        int colon = fluidIdOrTag.indexOf(':');
        if (colon < 0 || colon >= fluidIdOrTag.length() - 1) {
            return false;
        }
        String path = fluidIdOrTag.substring(colon + 1);
        return ProcessingMachine.matchesTagAlias("c:" + path, matchesFluidTag);
    }
}
