package com.machinera.mhera.content;

import static org.junit.jupiter.api.Assertions.*;

import com.machinera.mhera.content.ThermalProcessRegistry.ElectrolyzerRecipe;
import com.machinera.mhera.logistics.CellFamily;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for multi-output (1..3 product) {@link ElectrolyzerRecipe} definitions, built-in
 * water/brine electrolysis stoichiometry, 9-argument compatibility constructor, cross-loader fluid
 * tag aliases, and chlor-alkali item/fluid catalog invariants.
 */
class ElectrolyzerRecipeTest {
    @AfterEach
    void cleanupAddonRecipes() {
        ThermalProcessRegistry.clearAddonsForTest();
    }

    @Test
    void builtinWaterAndBrineElectrolysisMaintainStrictStoichiometricRatios() {
        var all = ThermalProcessRegistry.allElectrolyzerRecipes();
        assertEquals(5, all.size(), "Expected exactly 5 built-in electrolyzer recipes");

        // Water electrolysis: 40 water -> 40 H2 + 20 O2 (strict 2:1)
        var water = ThermalProcessRegistry.findElectrolyzer("minecraft:water", tag -> false);
        assertNotNull(water);
        assertEquals("mhera:water_electrolysis", water.id());
        assertEquals("minecraft:water", water.inputFluid());
        assertEquals(40, water.inputMb());
        assertEquals("mhera:hydrogen", water.primaryFluid());
        assertEquals(40, water.primaryMb());
        assertEquals("mhera:oxygen", water.secondaryFluid());
        assertEquals(20, water.secondaryMb());
        assertEquals(2 * water.secondaryMb(), water.primaryMb(), "Water electrolysis must be 2:1");
        assertTrue(water.hasSecondary());
        assertFalse(water.hasTertiary());
        assertEquals(2, water.outputCount());
        assertEquals("mhera:hydrogen", water.outputFluid(0));
        assertEquals(40, water.outputMb(0));
        assertEquals("mhera:oxygen", water.outputFluid(1));
        assertEquals(20, water.outputMb(1));
        assertEquals("", water.outputFluid(2));
        assertEquals(0, water.outputMb(2));
        assertEquals("", water.outputFluid(-1));
        assertEquals(0, water.outputMb(3));

        // Brine (chlor-alkali) electrolysis: 200 brine -> 200 NaOH + 100 Cl2 + 100 H2 (strict
        // 2:1:1)
        var brine = ThermalProcessRegistry.findElectrolyzer("mhera:brine", tag -> false);
        assertNotNull(brine);
        assertEquals("mhera:brine_electrolysis", brine.id());
        assertEquals("mhera:brine", brine.inputFluid());
        assertEquals(200, brine.inputMb());
        assertEquals("mhera:sodium_hydroxide", brine.primaryFluid());
        assertEquals(200, brine.primaryMb());
        assertEquals("mhera:chlorine", brine.secondaryFluid());
        assertEquals(100, brine.secondaryMb());
        assertEquals("mhera:hydrogen", brine.tertiaryFluid());
        assertEquals(100, brine.tertiaryMb());
        assertEquals(200, brine.durationTicks());
        assertEquals(128, brine.energyPerTick());
        assertEquals(brine.secondaryMb(), brine.tertiaryMb(), "Brine Cl2:H2 ratio must be 1:1");
        assertEquals(
                2 * brine.secondaryMb(), brine.primaryMb(), "Brine NaOH:Cl2 ratio must be 2:1");
        assertTrue(brine.hasSecondary());
        assertTrue(brine.hasTertiary());
        assertEquals(3, brine.outputCount());
        assertEquals("mhera:sodium_hydroxide", brine.outputFluid(0));
        assertEquals(200, brine.outputMb(0));
        assertEquals("mhera:chlorine", brine.outputFluid(1));
        assertEquals(100, brine.outputMb(1));
        assertEquals("mhera:hydrogen", brine.outputFluid(2));
        assertEquals(100, brine.outputMb(2));
        assertEquals("", brine.outputFluid(3));
        assertEquals(0, brine.outputMb(-1));
    }

    @Test
    void nineArgCompatibilityConstructorAndValidationWorkCleanly() {
        var compat =
                new ElectrolyzerRecipe(
                        "addon:heavy_water_split",
                        "mhera:heavy_water",
                        100,
                        "mhera:hydrogen",
                        100,
                        "mhera:oxygen",
                        50,
                        160,
                        32);
        assertTrue(compat.hasSecondary());
        assertFalse(compat.hasTertiary());
        assertEquals("", compat.tertiaryFluid());
        assertEquals(0, compat.tertiaryMb());
        assertEquals(2, compat.outputCount());
        assertEquals("mhera:hydrogen", compat.outputFluid(0));
        assertEquals(100, compat.outputMb(0));
        assertEquals("mhera:oxygen", compat.outputFluid(1));
        assertEquals(50, compat.outputMb(1));
        assertEquals("", compat.outputFluid(2));
        assertEquals(0, compat.outputMb(2));

        // Single-output recipe via 9-arg constructor
        var single =
                new ElectrolyzerRecipe(
                        "addon:single_output",
                        "addon:feed",
                        50,
                        "addon:product",
                        25,
                        null,
                        0,
                        40,
                        16);
        assertFalse(single.hasSecondary());
        assertFalse(single.hasTertiary());
        assertEquals(1, single.outputCount());
        assertEquals("", single.outputFluid(1));
        assertEquals(0, single.outputMb(1));

        // Invalid parameters are rejected
        assertThrows(
                IllegalArgumentException.class,
                () ->
                        new ElectrolyzerRecipe(
                                " ", "mhera:brine", 100, "mhera:chlorine", 50, "", 0, 20, 16));
        assertThrows(
                IllegalArgumentException.class,
                () ->
                        new ElectrolyzerRecipe(
                                "a:b", "mhera:brine", 0, "mhera:chlorine", 50, "", 0, 20, 16));
        assertThrows(
                IllegalArgumentException.class,
                () ->
                        new ElectrolyzerRecipe(
                                "a:b", "mhera:brine", 100, "mhera:chlorine", 0, "", 0, 20, 16));
        assertThrows(
                IllegalArgumentException.class,
                () ->
                        new ElectrolyzerRecipe(
                                "a:b",
                                "mhera:brine",
                                100,
                                "mhera:chlorine",
                                50,
                                "mhera:hydrogen",
                                50,
                                "mhera:oxygen",
                                -1,
                                20,
                                16));
    }

    @Test
    void crossLoaderTagAliasesMatchBrineChlorineSodiumHydroxideAndWater() {
        // Built-in brine recipe matches external brine fluids via #c:brine and #forge:brine.
        var brineViaCommon =
                ThermalProcessRegistry.findElectrolyzer("othermod:brine", "c:brine"::equals);
        assertNotNull(brineViaCommon);
        assertEquals("mhera:brine_electrolysis", brineViaCommon.id());

        var brineViaForge =
                ThermalProcessRegistry.findElectrolyzer("othermod:brine", "forge:brine"::equals);
        assertNotNull(brineViaForge);
        assertEquals("mhera:brine_electrolysis", brineViaForge.id());

        // Built-in water recipe matches via #c:water, #forge:water, and #minecraft:water.
        assertEquals(
                "mhera:water_electrolysis",
                ThermalProcessRegistry.findElectrolyzer("othermod:spring", "c:water"::equals).id());
        assertEquals(
                "mhera:water_electrolysis",
                ThermalProcessRegistry.findElectrolyzer("othermod:spring", "forge:water"::equals)
                        .id());
        assertEquals(
                "mhera:water_electrolysis",
                ThermalProcessRegistry.findElectrolyzer(
                                "othermod:spring", "minecraft:water"::equals)
                        .id());

        // Addon recipes targeting mhera:chlorine or mhera:sodium_hydroxide match c:/forge: aliases.
        ThermalProcessRegistry.registerElectrolyzer(
                new ElectrolyzerRecipe(
                        "addon:chlorine_refine",
                        "mhera:chlorine",
                        100,
                        "addon:pure_chlorine",
                        100,
                        "",
                        0,
                        60,
                        32));
        ThermalProcessRegistry.registerElectrolyzer(
                new ElectrolyzerRecipe(
                        "addon:naoh_split",
                        "mhera:sodium_hydroxide",
                        100,
                        "mhera:oxygen",
                        50,
                        "mhera:hydrogen",
                        50,
                        80,
                        32));

        assertEquals(
                "addon:chlorine_refine",
                ThermalProcessRegistry.findElectrolyzer("othermod:cl2", "c:chlorine"::equals).id());
        assertEquals(
                "addon:chlorine_refine",
                ThermalProcessRegistry.findElectrolyzer("othermod:cl2", "forge:chlorine"::equals)
                        .id());
        assertEquals(
                "addon:naoh_split",
                ThermalProcessRegistry.findElectrolyzer(
                                "othermod:lye", "c:sodium_hydroxide"::equals)
                        .id());
        assertEquals(
                "addon:naoh_split",
                ThermalProcessRegistry.findElectrolyzer(
                                "othermod:lye", "forge:sodium_hydroxide"::equals)
                        .id());

        // Explicit #tag input expands across c:/forge:.
        ThermalProcessRegistry.registerElectrolyzer(
                new ElectrolyzerRecipe(
                        "addon:tag_electrolyte",
                        "#c:electrolyte",
                        100,
                        "mhera:hydrogen",
                        50,
                        "mhera:oxygen",
                        25,
                        "mhera:chlorine",
                        25,
                        100,
                        32));
        var tagged =
                ThermalProcessRegistry.findElectrolyzer(
                        "othermod:mix", "forge:electrolyte"::equals);
        assertNotNull(tagged);
        assertEquals("addon:tag_electrolyte", tagged.id());
        assertEquals(3, tagged.outputCount());
    }

    @Test
    void ethanolIsABuiltInFuelWithOnlyOneCanonicalIdentity() {
        var ethanol =
                IndustrialFluid.ALL.stream()
                        .filter(f -> f.path().equals("ethanol"))
                        .findFirst()
                        .orElseThrow();
        assertFalse(ethanol.isGas());
        assertEquals(790, ethanol.density());
        assertEquals(900, ethanol.viscosity());
        var fuel = FluidFuelRegistry.findSemifluid("mhera:ethanol", t -> false);
        assertNotNull(fuel);
        assertEquals(1, fuel.mbPerTick());
        assertEquals(96, fuel.euPerTick());
        assertEquals(96_000, fuel.euPerMb() * CellFamily.CAPACITY);
        assertNull(FluidFuelRegistry.findSemifluid("cvera:ethanol", t -> false));
        assertEquals("mhera:ethanol", IndustrialFluid.savedId("cvera:ethanol"));
        assertEquals("mhera:ethanol", IndustrialFluid.savedId("mhera:ethanol"));
        assertEquals("other:ethanol", IndustrialFluid.savedId("other:ethanol"));
    }

    @Test
    void chlorAlkaliCellsAndEquipmentAreRegisteredInCommonCatalogs() {
        assertEquals(34, IndustrialFluid.ALL.size());
        for (String fluid :
                new String[] {
                    "brine",
                    "sodium_hydroxide",
                    "chlorine",
                    "sodium_chloride_solution",
                    "sodium_chlorate_solution",
                    "organic_herbicide",
                    "fertilizer_slurry",
                    "ethanol"
                }) {
            String cell = fluid + "_cell";
            String bucket = fluid + "_bucket";
            assertEquals("mhera:" + fluid, CellFamily.UNIVERSAL.namedLiquids().get(cell));
            assertEquals(cell, CellFamily.UNIVERSAL.resultingPath("mhera:" + fluid, 1000));
            assertEquals(CreativeCategory.FLUIDS, CreativeCategory.forItem(cell));
            assertEquals(CreativeCategory.FLUIDS, CreativeCategory.forItem(bucket));
        }
        var naclElec =
                ThermalProcessRegistry.findElectrolyzer(
                        "mhera:sodium_chloride_solution", t -> false);
        assertNotNull(naclElec, "Sodium Chloride Solution must electrolyze via chlor-alkali");
        assertEquals("mhera:sodium_chloride_solution_electrolysis", naclElec.id());
        assertEquals(200, naclElec.inputMb());
        assertEquals("mhera:sodium_hydroxide", naclElec.primaryFluid());
        assertEquals("mhera:chlorine", naclElec.secondaryFluid());
        assertEquals("mhera:hydrogen", naclElec.tertiaryFluid());
        assertEquals(CreativeCategory.MATERIALS, CreativeCategory.forItem("mineral_salt"));
        assertEquals(CreativeCategory.MATERIALS, CreativeCategory.forItem("mineral_salt_block"));
        assertEquals(CreativeCategory.MATERIALS, CreativeCategory.forItem("organic_toxic_powder"));
        assertEquals(
                CreativeCategory.EQUIPMENT, CreativeCategory.forItem("high_pressure_flamethrower"));
        assertEquals(CreativeCategory.EQUIPMENT, CreativeCategory.forItem("chemical_sprayer"));
    }
}
