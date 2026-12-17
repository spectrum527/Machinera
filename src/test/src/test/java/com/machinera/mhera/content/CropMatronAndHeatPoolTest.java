package com.machinera.mhera.content;

import static org.junit.jupiter.api.Assertions.*;

import com.machinera.mhera.content.CropMatronLogic.FertilizerMode;
import com.machinera.mhera.content.CropMatronLogic.HerbicideKind;
import com.machinera.mhera.logistics.CellFamily;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for the Heated Chemical Reaction Pool heat tiers, new herbicide and fertilizer slurry
 * pathways, Crop-Matron dual-mode rules, and weed-protection hazard regressions.
 */
class CropMatronAndHeatPoolTest {
    @Test
    void heatTiersHaveMonotonicHeatingEnergyAndParseCleanly() {
        assertEquals(0, HeatTier.NONE.heatingEnergyPerTick());
        assertFalse(HeatTier.NONE.isHeated());

        assertTrue(HeatTier.LOW.isHeated());
        assertTrue(HeatTier.MEDIUM.isHeated());
        assertTrue(HeatTier.HIGH.isHeated());
        assertTrue(HeatTier.LOW.heatingEnergyPerTick() < HeatTier.MEDIUM.heatingEnergyPerTick());
        assertTrue(HeatTier.MEDIUM.heatingEnergyPerTick() < HeatTier.HIGH.heatingEnergyPerTick());

        assertEquals(HeatTier.NONE, HeatTier.byId(""));
        assertEquals(HeatTier.NONE, HeatTier.byId(null));
        assertEquals(HeatTier.LOW, HeatTier.byId("low"));
        assertEquals(HeatTier.MEDIUM, HeatTier.byId("MEDIUM"));
        assertEquals(HeatTier.HIGH, HeatTier.byId("high"));
        assertThrows(IllegalArgumentException.class, () -> HeatTier.byId("plasma"));

        for (HeatTier tier : HeatTier.values()) {
            assertEquals(tier, HeatTier.byLevel(tier.level()));
        }

        assertEquals(
                HeatTier.NONE,
                ChemicalPoolLogic.highestHeatTier(false, HeatTier.HIGH, HeatTier.MEDIUM));
        assertEquals(
                HeatTier.HIGH,
                ChemicalPoolLogic.highestHeatTier(true, HeatTier.LOW, HeatTier.HIGH));
        assertEquals(
                HeatTier.MEDIUM,
                ChemicalPoolLogic.highestHeatTier(true, HeatTier.NONE, HeatTier.MEDIUM));
    }

    @Test
    void datapackHeatedRecipesParseAllThreeHeatTiersAndSeparateFromAmbient() {
        String lowJson =
                """
                {
                  "fluid_inputs": [{"fluid": "minecraft:water", "amount": 500}],
                  "fluid_outputs": [{"fluid": "mhera:hot_water", "amount": 500}],
                  "duration": 80,
                  "fe_per_tick": 8,
                  "heat_tier": "low"
                }
                """;
        String highJson =
                """
                {
                  "fluid_inputs": [{"fluid": "mhera:pahoehoe_lava", "amount": 100}],
                  "fluid_outputs": [{"fluid": "mhera:superheated_steam", "amount": 200}],
                  "duration": 100,
                  "fe_per_tick": 8,
                  "heat_tier": "high"
                }
                """;
        var low = ChemicalReactionRecipes.parseJson("test:low_heat", lowJson);
        var high = ChemicalReactionRecipes.parseJson("test:high_heat", highJson);
        assertEquals(HeatTier.LOW, low.heatTier());
        assertEquals(HeatTier.HIGH, high.heatTier());
        assertTrue(low.effectiveEnergyPerTick() < high.effectiveEnergyPerTick());
        assertEquals(8 + HeatTier.LOW.heatingEnergyPerTick(), low.effectiveEnergyPerTick());
        assertEquals(8 + HeatTier.HIGH.heatingEnergyPerTick(), high.effectiveEnergyPerTick());

        int ambientCount = ChemicalReactionRecipes.ambient().size();
        int heatedCount = ChemicalReactionRecipes.heated().size();
        try {
            ChemicalReactionRecipes.applyDatapack(List.of(low, high));
            assertEquals(ambientCount, ChemicalReactionRecipes.ambient().size());
            assertEquals(heatedCount + 2, ChemicalReactionRecipes.heated().size());
            assertTrue(
                    ChemicalReactionRecipes.ambient().stream()
                            .noneMatch(ChemicalReactionRecipe::isHeated));
            assertTrue(
                    ChemicalReactionRecipes.heated().stream()
                            .allMatch(ChemicalReactionRecipe::isHeated));
        } finally {
            ChemicalReactionRecipes.resetToBuiltin();
        }
    }

    @Test
    void obsoleteGrinPowderWeedExAndClassicCropmatronAreRemoved() {
        assertThrows(IllegalArgumentException.class, () -> CreativeCategory.forItem("grin_powder"));
        assertThrows(
                IllegalArgumentException.class, () -> CreativeCategory.forItem("weed_ex_cell"));
        assertThrows(
                IllegalArgumentException.class, () -> CreativeCategory.forItem("weed_ex_bucket"));
        assertThrows(
                IllegalArgumentException.class,
                () -> CreativeCategory.forItem("classic_cropmatron"));
        assertNull(CellFamily.UNIVERSAL.namedLiquids().get("weed_ex_cell"));
        assertTrue(IndustrialFluid.ALL.stream().noneMatch(f -> f.path().equals("weed_ex")));

        var maceratorRecipes = ProcessingMachine.allRecipes("macerator");
        assertTrue(
                maceratorRecipes.stream().noneMatch(r -> r.output().equals("mhera:grin_powder")),
                "No macerator recipe may output removed grin_powder");
        var spiderEye =
                maceratorRecipes.stream()
                        .filter(r -> r.input().equals("minecraft:spider_eye"))
                        .findFirst()
                        .orElseThrow();
        assertEquals("mhera:organic_toxic_powder", spiderEye.output());
        assertEquals(2, spiderEye.outputCount());
        var poisonPotato =
                maceratorRecipes.stream()
                        .filter(r -> r.input().equals("minecraft:poisonous_potato"))
                        .findFirst()
                        .orElseThrow();
        assertEquals("mhera:organic_toxic_powder", poisonPotato.output());
        assertEquals(1, poisonPotato.outputCount());
    }

    @Test
    void cropMatronDualHerbicideConsumptionAndDualFertilizerLogic() {
        // Sodium chlorate solution consumes strictly less fluid than organic herbicide
        assertTrue(
                HerbicideKind.SODIUM_CHLORATE.costMb() < HerbicideKind.ORGANIC_HERBICIDE.costMb(),
                "Sodium Chlorate Solution must consume less fluid than Organic Herbicide");
        assertEquals(100, HerbicideKind.SODIUM_CHLORATE.costMb());
        assertEquals(200, HerbicideKind.ORGANIC_HERBICIDE.costMb());

        assertTrue(CropMatronLogic.canApplyHerbicide(HerbicideKind.SODIUM_CHLORATE, 100));
        assertFalse(CropMatronLogic.canApplyHerbicide(HerbicideKind.ORGANIC_HERBICIDE, 100));
        assertTrue(CropMatronLogic.canApplyHerbicide(HerbicideKind.ORGANIC_HERBICIDE, 200));

        // Dual-mode fertilizing: slurry preferred, solid+water fallback (requires water!)
        assertEquals(FertilizerMode.SLURRY, CropMatronLogic.selectFertilizerMode(200, true, 1000));
        assertEquals(FertilizerMode.SLURRY, CropMatronLogic.selectFertilizerMode(200, false, 0));
        assertEquals(
                FertilizerMode.SOLID_AND_WATER,
                CropMatronLogic.selectFertilizerMode(100, true, 200));
        assertEquals(FertilizerMode.NONE, CropMatronLogic.selectFertilizerMode(100, true, 199));
        assertEquals(FertilizerMode.NONE, CropMatronLogic.selectFertilizerMode(0, false, 1000));
    }

    @Test
    void cropMatronFixesBothWeedLogicHazards() {
        // Hazard 1: Empty breeding sticks (hasSpecies=false) must NOT be nourished,
        // but MUST receive herbicide when protection < 20!
        assertFalse(CropMatronLogic.shouldNourish(false, false));
        assertFalse(CropMatronLogic.shouldNourish(true, true));
        assertTrue(CropMatronLogic.shouldNourish(true, false));

        assertTrue(
                CropMatronLogic.shouldApplyHerbicide(false, 0),
                "Unprotected empty breeding stick must receive herbicide");
        assertTrue(CropMatronLogic.shouldApplyHerbicide(false, 19));
        assertFalse(CropMatronLogic.shouldApplyHerbicide(false, 20));

        // Hazard 2: Existing weed must always trigger herbicide (even if residual protection >= 20)
        // and restore post-clear protection to 100.
        assertTrue(CropMatronLogic.shouldApplyHerbicide(true, 100));
        assertEquals(100, CropMatronLogic.APPLIED_PROTECTION);
    }
}
