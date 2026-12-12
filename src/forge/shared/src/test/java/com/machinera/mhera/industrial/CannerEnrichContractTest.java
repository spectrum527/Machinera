package com.machinera.mhera.industrial;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Map;
import java.util.function.BiPredicate;
import org.junit.jupiter.api.Test;

/**
 * Forge host-adapter contracts verifying that Fluid/Solid Canning Machine enrichment ({@code
 * canner_enrich}) matches the inlet tank fluid alongside solid additives so water + 8 lapis dust
 * and distilled water + 1 lapis dust resolve cleanly to their respective coolant recipes.
 */
class CannerEnrichContractTest {
    private static final BiPredicate<String, String> EXACT_OR_TAGGED_FLUID =
            (fluid, required) -> {
                if (fluid == null || fluid.isEmpty() || required == null || required.isEmpty()) {
                    return false;
                }
                if (fluid.equals(required)) {
                    return true;
                }
                return switch (required) {
                    case "minecraft:water" -> fluid.equals("othermod:spring_water");
                    case "mhera:distilled_water" -> fluid.equals("othermod:distilled_water");
                    default -> false;
                };
            };

    private static boolean matchesItem(String itemId, int count, WorkshopRecipes.Stack expected) {
        if (count < expected.count()) {
            return false;
        }
        if (expected.id().startsWith("#")) {
            return WorkshopRecipes.knownMember(expected.id().substring(1), itemId);
        }
        return expected.id().equals(itemId);
    }

    private static WorkshopRecipes.Recipe select(
            String itemId, int itemCount, String tankFluid, int tankAmount) {
        return WorkshopPlans.selectEnrichRecipe(
                WorkshopRecipes.forType(WorkshopRecipeRegistry.CANNER_ENRICH),
                recipe -> matchesItem(itemId, itemCount, recipe.inputs().get(1)),
                tankFluid,
                tankAmount,
                EXACT_OR_TAGGED_FLUID);
    }

    @Test
    void waterPlusEightLapisSelectsCoolantFromWaterInsteadOfDistilledWater() {
        var exact = select("mhera:lapis_dust", 8, "minecraft:water", 1000);
        assertNotNull(exact);
        assertEquals("canner_enrich/coolant_from_water", exact.id());
        assertEquals("minecraft:water", exact.inputs().get(0).id());
        assertEquals(1000, exact.inputs().get(0).count());
        assertEquals(8, exact.inputs().get(1).count());
        assertEquals("mhera:coolant", exact.outputs().get(0).id());
        assertEquals(1000, exact.outputs().get(0).count());

        var stack = select("mhera:lapis_dust", 64, "minecraft:water", 8000);
        assertNotNull(stack);
        assertEquals("canner_enrich/coolant_from_water", stack.id());

        var thirdPartyWater = select("mhera:lapis_dust", 8, "othermod:spring_water", 1000);
        assertNotNull(thirdPartyWater);
        assertEquals("canner_enrich/coolant_from_water", thirdPartyWater.id());
    }

    @Test
    void distilledWaterPlusOneOrMoreLapisSelectsDistilledCoolantRecipe() {
        var single = select("mhera:lapis_dust", 1, "mhera:distilled_water", 1000);
        assertNotNull(single);
        assertEquals("canner_enrich/coolant_from_distilled_water", single.id());
        assertEquals("mhera:distilled_water", single.inputs().get(0).id());
        assertEquals(1, single.inputs().get(1).count());
        assertEquals("mhera:coolant", single.outputs().get(0).id());

        var abundant = select("mhera:lapis_dust", 8, "mhera:distilled_water", 1000);
        assertNotNull(abundant);
        assertEquals("canner_enrich/coolant_from_distilled_water", abundant.id());
        assertEquals(1, abundant.inputs().get(1).count());

        var thirdPartyDistilled = select("mhera:lapis_dust", 1, "othermod:distilled_water", 1000);
        assertNotNull(thirdPartyDistilled);
        assertEquals("canner_enrich/coolant_from_distilled_water", thirdPartyDistilled.id());
    }

    @Test
    void rejectsInsufficientLapisEmptyTankAndIncompatibleFluids() {
        assertNull(
                select("mhera:lapis_dust", 1, "minecraft:water", 1000),
                "Normal water with 1 lapis dust must not match distilled water coolant recipe");
        assertNull(
                select("mhera:lapis_dust", 7, "minecraft:water", 1000),
                "Normal water with 7 lapis dust must not match");
        assertNull(
                select("mhera:lapis_dust", 8, "", 0),
                "Empty inlet tank must not lock onto a coolant recipe");
        assertNull(
                select("mhera:lapis_dust", 8, "minecraft:lava", 1000),
                "Incompatible inlet fluid must not match coolant recipes");
        assertNull(
                select("mhera:bio_chaff", 1, "mhera:distilled_water", 1000),
                "Biomass enrichment requires normal water");
    }

    @Test
    void waterEnrichesBiomassAndConstructionFoam() {
        var biomass = select("mhera:bio_chaff", 1, "minecraft:water", 1000);
        assertNotNull(biomass);
        assertEquals("canner_enrich/biomass", biomass.id());
        assertEquals("mhera:biomass", biomass.outputs().get(0).id());

        var foam = select("mhera:cf_powder", 1, "minecraft:water", 1000);
        assertNotNull(foam);
        assertEquals("canner_enrich/construction_foam", foam.id());
        assertEquals("mhera:construction_foam", foam.outputs().get(0).id());
    }

    @Test
    void partialFluidPrefersSatisfiableRecipeAndRetainsWaitingMatch() {
        var waiting = select("mhera:lapis_dust", 8, "minecraft:water", 500);
        assertNotNull(waiting);
        assertEquals("canner_enrich/coolant_from_water", waiting.id());

        try {
            WorkshopRecipeRegistry.registerAddon(
                    WorkshopRecipeRegistry.CANNER_ENRICH,
                    new WorkshopRecipe(
                            "test:canner_enrich/half_batch_coolant",
                            List.of(
                                    new WorkshopIngredient("minecraft:water", 500),
                                    new WorkshopIngredient("#forge:dusts/lapis", 4)),
                            List.of(new WorkshopOutput("mhera:coolant", 500)),
                            Map.of()));

            var halfBatch = select("mhera:lapis_dust", 8, "minecraft:water", 500);
            assertNotNull(halfBatch);
            assertEquals("test:canner_enrich/half_batch_coolant", halfBatch.id());

            var fullBatch = select("mhera:lapis_dust", 8, "minecraft:water", 1000);
            assertNotNull(fullBatch);
            assertEquals("canner_enrich/coolant_from_water", fullBatch.id());
        } finally {
            WorkshopRecipeRegistry.clearAddonsForTest();
        }
    }
}
