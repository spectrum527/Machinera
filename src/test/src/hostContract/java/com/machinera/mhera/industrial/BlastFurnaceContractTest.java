package com.machinera.mhera.industrial;

import static org.junit.jupiter.api.Assertions.*;

import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.BiPredicate;
import java.util.function.Function;
import java.util.stream.Collectors;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import org.junit.jupiter.api.Test;

/**
 * Host-adapter contracts for the multi-gas Blast Furnace overhaul (Compressed Air, Oxygen,
 * Hydrogen), strict gas-feedstock pairing, dry-pause/switch state handling, and Advera Mixin ABI.
 */
class BlastFurnaceContractTest {
    private static final BiPredicate<String, String> EXACT_OR_TAGGED_GAS =
            (fluid, required) -> {
                if (fluid == null || fluid.isEmpty() || required == null || required.isEmpty()) {
                    return false;
                }
                if (fluid.equals(required)) {
                    return true;
                }
                return switch (required) {
                    case "mhera:air" -> fluid.equals("othermod:compressed_air");
                    case "mhera:oxygen" -> fluid.equals("othermod:oxygen");
                    case "mhera:hydrogen" -> fluid.equals("othermod:hydrogen");
                    default -> false;
                };
            };

    private static boolean matchesItem(String itemId, WorkshopRecipes.Stack expected) {
        if (expected.id().startsWith("#")) {
            return WorkshopRecipes.knownMember(expected.id().substring(1), itemId);
        }
        return expected.id().equals(itemId);
    }

    private static WorkshopRecipes.Recipe select(
            String itemId, String tankFluid, int tankAmount, int progress, String lastRecipe) {
        return WorkshopPlans.selectBlastRecipe(
                WorkshopRecipes.forType("blast_furnace"),
                expected -> matchesItem(itemId, expected),
                tankFluid,
                tankAmount,
                progress,
                lastRecipe,
                EXACT_OR_TAGGED_GAS);
    }

    @Test
    void allEightBlastFurnaceRecipesMatchSpecificationExactValues() {
        var recipes = WorkshopRecipes.forType("blast_furnace");
        assertEquals(8, recipes.size(), "Blast Furnace must define exactly 8 multi-gas recipes");

        Map<String, WorkshopRecipes.Recipe> byId =
                recipes.stream()
                        .collect(Collectors.toMap(WorkshopRecipes.Recipe::id, Function.identity()));
        assertEquals(8, byId.size(), "All Blast Furnace recipe IDs must be unique");

        verifyRecipe(
                byId.get("blast_furnace/iron_ingot_air_to_steel_ingot"),
                "mhera:air",
                "#forge:ingots/iron",
                4000);
        verifyRecipe(
                byId.get("blast_furnace/dusts_iron_air_to_steel_ingot"),
                "mhera:air",
                "#forge:dusts/iron",
                4000);
        verifyRecipe(
                byId.get("blast_furnace/iron_ingot_oxygen_to_steel_ingot"),
                "mhera:oxygen",
                "#forge:ingots/iron",
                800);
        verifyRecipe(
                byId.get("blast_furnace/dusts_iron_oxygen_to_steel_ingot"),
                "mhera:oxygen",
                "#forge:dusts/iron",
                800);
        verifyRecipe(
                byId.get("blast_furnace/iron_ore_hydrogen_to_steel_ingot"),
                "mhera:hydrogen",
                "#forge:ores/iron",
                200);
        verifyRecipe(
                byId.get("blast_furnace/raw_iron_hydrogen_to_steel_ingot"),
                "mhera:hydrogen",
                "#forge:raw_materials/iron",
                200);
        verifyRecipe(
                byId.get("blast_furnace/crushed_iron_hydrogen_to_steel_ingot"),
                "mhera:hydrogen",
                "mhera:crushed_iron",
                200);
        verifyRecipe(
                byId.get("blast_furnace/purified_iron_hydrogen_to_steel_ingot"),
                "mhera:hydrogen",
                "mhera:purified_iron",
                150);

        assertEquals(4000, WorkshopKind.BLAST_FURNACE.duration);
        assertEquals(8000, WorkshopKind.BLAST_FURNACE.inputVolume());
        assertEquals(0, WorkshopKind.BLAST_FURNACE.outputVolume());
    }

    private static void verifyRecipe(
            WorkshopRecipes.Recipe recipe, String gasId, String itemSpec, int expectedDuration) {
        assertNotNull(recipe, "Missing recipe for " + itemSpec + " + " + gasId);
        assertEquals(2, recipe.inputs().size(), recipe.id());
        assertEquals(gasId, recipe.inputs().get(0).id(), recipe.id());
        assertEquals(expectedDuration, recipe.inputs().get(0).count(), recipe.id());
        assertEquals(itemSpec, recipe.inputs().get(1).id(), recipe.id());
        assertEquals(1, recipe.inputs().get(1).count(), recipe.id());
        assertEquals(
                List.of(
                        new WorkshopRecipes.Stack("mhera:steel_ingot", 1),
                        new WorkshopRecipes.Stack("mhera:slag", 1)),
                recipe.outputs(),
                recipe.id());
        assertEquals(expectedDuration, recipe.value("duration"), recipe.id());
        assertEquals(1, recipe.value("fluid"), recipe.id());
        assertEquals(
                recipe.inputs().get(0).count(),
                recipe.value("duration") * recipe.value("fluid"),
                recipe.id());
    }

    @Test
    void selectBlastRecipeMatchesAllValidGasFeedstockPairsAndThirdPartyTags() {
        var airIngot = select("minecraft:iron_ingot", "mhera:air", 4000, 0, "");
        assertNotNull(airIngot);
        assertEquals("blast_furnace/iron_ingot_air_to_steel_ingot", airIngot.id());
        assertEquals(4000, airIngot.value("duration"));

        var airDust = select("mhera:iron_dust", "othermod:compressed_air", 1000, 0, "");
        assertNotNull(airDust);
        assertEquals("blast_furnace/dusts_iron_air_to_steel_ingot", airDust.id());
        assertEquals(4000, airDust.value("duration"));

        var oxyIngot = select("minecraft:iron_ingot", "mhera:oxygen", 800, 0, "");
        assertNotNull(oxyIngot);
        assertEquals("blast_furnace/iron_ingot_oxygen_to_steel_ingot", oxyIngot.id());
        assertEquals(800, oxyIngot.value("duration"));

        var oxyDust = select("mhera:iron_dust", "othermod:oxygen", 800, 0, "");
        assertNotNull(oxyDust);
        assertEquals("blast_furnace/dusts_iron_oxygen_to_steel_ingot", oxyDust.id());
        assertEquals(800, oxyDust.value("duration"));

        var hydroOre = select("minecraft:iron_ore", "mhera:hydrogen", 200, 0, "");
        assertNotNull(hydroOre);
        assertEquals("blast_furnace/iron_ore_hydrogen_to_steel_ingot", hydroOre.id());
        assertEquals(200, hydroOre.value("duration"));

        var hydroDeepslate =
                select("minecraft:deepslate_iron_ore", "othermod:hydrogen", 200, 0, "");
        assertNotNull(hydroDeepslate);
        assertEquals("blast_furnace/iron_ore_hydrogen_to_steel_ingot", hydroDeepslate.id());
        assertEquals(200, hydroDeepslate.value("duration"));

        var hydroRaw = select("minecraft:raw_iron", "mhera:hydrogen", 200, 0, "");
        assertNotNull(hydroRaw);
        assertEquals("blast_furnace/raw_iron_hydrogen_to_steel_ingot", hydroRaw.id());
        assertEquals(200, hydroRaw.value("duration"));

        var hydroCrushed = select("mhera:crushed_iron", "mhera:hydrogen", 200, 0, "");
        assertNotNull(hydroCrushed);
        assertEquals("blast_furnace/crushed_iron_hydrogen_to_steel_ingot", hydroCrushed.id());
        assertEquals(200, hydroCrushed.value("duration"));

        var hydroPurified = select("mhera:purified_iron", "mhera:hydrogen", 150, 0, "");
        assertNotNull(hydroPurified);
        assertEquals("blast_furnace/purified_iron_hydrogen_to_steel_ingot", hydroPurified.id());
        assertEquals(150, hydroPurified.value("duration"));
    }

    @Test
    void selectBlastRecipeStrictlyRejectsMismatchedGasAndFeedstock() {
        for (String ore :
                List.of(
                        "minecraft:iron_ore",
                        "minecraft:deepslate_iron_ore",
                        "minecraft:raw_iron",
                        "mhera:crushed_iron",
                        "mhera:purified_iron")) {
            assertNull(
                    select(ore, "mhera:air", 4000, 0, ""),
                    ore + " must be rejected with compressed air");
            assertNull(
                    select(ore, "mhera:oxygen", 800, 0, ""), ore + " must be rejected with oxygen");
        }
        for (String refined : List.of("minecraft:iron_ingot", "mhera:iron_dust")) {
            assertNull(
                    select(refined, "mhera:hydrogen", 200, 0, ""),
                    refined + " must be rejected with hydrogen");
        }
        for (String badFluid : List.of("minecraft:water", "minecraft:lava", "mhera:biogas")) {
            assertNull(select("minecraft:iron_ingot", badFluid, 1000, 0, ""));
            assertNull(select("minecraft:iron_ore", badFluid, 1000, 0, ""));
        }
    }

    @Test
    void dryPauseResumeGasSwitchAndLegacySavesStayConsistent() {
        // Cold / idle empty tank starts no recipe.
        assertNull(select("minecraft:iron_ingot", "", 0, 0, ""));
        assertNull(select("mhera:purified_iron", "", 0, 0, ""));

        // Running dry mid-batch pauses and preserves the active recipe while feedstock matches.
        String airKey = "blast_furnace/iron_ingot_air_to_steel_ingot";
        var paused = select("minecraft:iron_ingot", "", 0, 2000, airKey);
        assertNotNull(paused);
        assertEquals(airKey, paused.id());

        // Swapping feedstock while dry drops the paused recipe so progress resets.
        assertNull(select("minecraft:iron_ore", "", 0, 2000, airKey));
        assertNull(select("mhera:iron_dust", "", 0, 2000, airKey));

        // Refilling with oxygen switches to a distinct recipe key so WorkshopNode resets progress.
        var switched = select("minecraft:iron_ingot", "mhera:oxygen", 800, 2000, airKey);
        assertNotNull(switched);
        assertEquals("blast_furnace/iron_ingot_oxygen_to_steel_ingot", switched.id());
        assertNotEquals(airKey, switched.id());

        // Refilling with wrong gas (hydrogen) cancels the paused air batch cleanly.
        assertNull(select("minecraft:iron_ingot", "mhera:hydrogen", 200, 2000, airKey));

        // Pre-overhaul legacy save IDs reset cleanly whether dry or filled.
        String legacyIngot = "blast_furnace/iron_ingot_to_steel_ingot";
        assertNull(select("minecraft:iron_ingot", "", 0, 3000, legacyIngot));
        var migrated = select("minecraft:iron_ingot", "mhera:air", 4000, 3000, legacyIngot);
        assertNotNull(migrated);
        assertNotEquals(legacyIngot, migrated.id());
        assertNull(
                select(
                        "minecraft:iron_ore",
                        "mhera:air",
                        4000,
                        3000,
                        "blast_furnace/iron_ore_to_steel_ingot"));
    }

    @Test
    void tankPreventsGasMixingUntilDrainedEmpty() {
        var tank = new WorkshopNode.Tank(WorkshopKind.BLAST_FURNACE.inputVolume());
        assertEquals(4000, tank.fill("mhera:air", 4000, false));
        assertEquals(0, tank.fill("mhera:oxygen", 800, false));
        assertEquals(0, tank.fill("mhera:hydrogen", 200, false));

        assertEquals(4000, tank.drain(4000, false));
        assertEquals("", tank.id);
        assertEquals(0, tank.amount);

        assertEquals(800, tank.fill("mhera:oxygen", 800, false));
        assertEquals(0, tank.fill("mhera:hydrogen", 200, false));
        assertEquals(800, tank.drain(800, false));
        assertEquals("", tank.id);

        assertEquals(200, tank.fill("mhera:hydrogen", 200, false));
        assertEquals(0, tank.fill("mhera:air", 1000, false));
    }

    @Test
    void adveraMixinAbiSignaturesRemainIntact() throws Throwable {
        var lookup = MethodHandles.lookup();
        var stackClass = Class.forName("com.machinera.mhera.industrial.WorkshopRecipes$Stack");
        var recipeClass = Class.forName("com.machinera.mhera.industrial.WorkshopRecipes$Recipe");

        var stackCtor =
                lookup.findConstructor(
                        stackClass, MethodType.methodType(void.class, String.class, int.class));
        var recipeCtor =
                lookup.findConstructor(
                        recipeClass,
                        MethodType.methodType(
                                void.class, String.class, List.class, List.class, Map.class));

        Object stack = stackCtor.invoke("minecraft:iron_ingot", 1);
        Object recipe =
                recipeCtor.invoke(
                        "avera:abi_probe", List.of(stack), List.of(stack), Map.of("heat", 100));
        assertNotNull(recipe);

        var forType = WorkshopRecipes.class.getDeclaredMethod("forType", String.class);
        assertEquals(List.class, forType.getReturnType());

        var matchesMethods =
                Arrays.stream(WorkshopPlans.class.getDeclaredMethods())
                        .filter(m -> m.getName().equals("matches"))
                        .toList();
        assertEquals(
                1,
                matchesMethods.size(),
                "WorkshopPlans#matches must never be overloaded (Advera WorkshopPlansMixin targets"
                        + " it by name)");
        assertArrayEquals(
                new Class<?>[] {ItemStack.class, WorkshopRecipes.Stack.class},
                matchesMethods.get(0).getParameterTypes());

        var pullHeat =
                WorkshopNode.class.getDeclaredMethod(
                        "pullHeat", ServerLevel.class, Direction.class, int.class);
        assertEquals(int.class, pullHeat.getReturnType());
    }

    @Test
    void dynamicBlastGasWhitelistFollowsActiveBlastFurnaceRecipes() {
        assertTrue(WorkshopThermal.isBlastGas("mhera:air"));
        assertTrue(WorkshopThermal.isBlastGas("mhera:oxygen"));
        assertTrue(WorkshopThermal.isBlastGas("mhera:hydrogen"));

        try {
            WorkshopRecipeRegistry.replaceDynamicRecipes(
                    MheraRecipeLoader.DATAPACK_OWNER,
                    WorkshopRecipeRegistry.BLAST_FURNACE,
                    List.of(
                            new WorkshopRecipe(
                                    "mhera:mhera_recipes/blast_furnace/iron_ingot_water_gas_to_steel_ingot",
                                    List.of(
                                            new WorkshopIngredient("ecera:water_gas", 1200),
                                            new WorkshopIngredient("#c:ingots/iron", 1)),
                                    List.of(
                                            new WorkshopOutput("mhera:steel_ingot", 1),
                                            new WorkshopOutput("mhera:slag", 1)),
                                    Map.of("duration", 1200, "fluid", 1)),
                            new WorkshopRecipe(
                                    "mhera:mhera_recipes/blast_furnace/crushed_iron_natural_gas_to_steel_ingot",
                                    List.of(
                                            new WorkshopIngredient("ecera:natural_gas", 300),
                                            new WorkshopIngredient("mhera:crushed_iron", 1)),
                                    List.of(
                                            new WorkshopOutput("mhera:steel_ingot", 1),
                                            new WorkshopOutput("mhera:slag", 1)),
                                    Map.of("duration", 300, "fluid", 1))));

            assertTrue(WorkshopThermal.isBlastGas("ecera:water_gas"));
            assertTrue(WorkshopThermal.isBlastGas("ecera:natural_gas"));

            var wg = select("minecraft:iron_ingot", "ecera:water_gas", 1200, 0, "");
            assertNotNull(wg);
            assertEquals(1200, wg.value("duration"));

            var ng = select("mhera:crushed_iron", "ecera:natural_gas", 300, 0, "");
            assertNotNull(ng);
            assertEquals(300, ng.value("duration"));
        } finally {
            MheraRecipeLoader.clearForTest();
        }

        assertEquals(8, WorkshopRecipes.forType("blast_furnace").size());
    }
}
