package com.machinera.mhera.content;

import static org.junit.jupiter.api.Assertions.*;

import com.machinera.mhera.content.ChemicalPoolLogic.ItemView;
import com.machinera.mhera.content.ChemicalPoolLogic.TankView;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.jar.JarFile;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

/** Unit and packaged-JAR contract tests for the Chemical Reaction Pool and its 4 upgrades. */
class ChemicalReactionPoolTest {
    @Test
    void sugarFermentationIsStandaloneAndAccountsForHeating() {
        var recipe = ChemicalReactionRecipes.byId("mhera:chemical_reaction/sugar_fermentation");
        assertNotNull(recipe);
        assertTrue(recipe.requiredMods().isEmpty());
        assertEquals(HeatTier.LOW, recipe.heatTier());
        assertEquals(
                List.of(new ChemicalReactionRecipe.FluidAmount("minecraft:water", 1000)),
                recipe.fluidInputs());
        assertEquals(
                List.of(new ChemicalReactionRecipe.ItemIngredient("minecraft:sugar", 8)),
                recipe.itemInputs());
        assertEquals(
                List.of(new ChemicalReactionRecipe.FluidAmount("mhera:ethanol", 160)),
                recipe.fluidOutputs());
        assertTrue(recipe.itemOutputs().isEmpty());
        assertEquals(11_520, recipe.totalEnergy());
        var fuel = FluidFuelRegistry.findSemifluid("mhera:ethanol", t -> false);
        assertEquals(
                3840,
                recipe.fluidOutputs().get(0).amountMb() * fuel.euPerMb() - recipe.totalEnergy());
    }

    @Test
    void kelpToIodineUsesOneBrineBatchAndFitsUnexpandedPools() {
        var brine = ThermalProcessRegistry.findElectrolyzer("mhera:brine", tag -> false);
        var extract =
                ChemicalReactionRecipes.byId("mhera:chemical_reaction/kelp_alkali_extraction");
        var oxidize = ChemicalReactionRecipes.byId("mhera:chemical_reaction/iodine_from_kelp");
        for (var step : List.of(extract, oxidize)) {
            assertTrue(step.requiredMods().isEmpty());
            assertFalse(step.requiresFluidExpansion());
            assertFalse(step.requiresItemTray());
            assertTrue(step.fluidOutputs().isEmpty());
        }
        assertEquals(HeatTier.LOW, extract.heatTier());
        assertEquals(
                List.of(new ChemicalReactionRecipe.ItemIngredient("minecraft:dried_kelp", 8)),
                extract.itemInputs());
        assertEquals(
                List.of(
                        new ChemicalReactionRecipe.FluidAmount(
                                brine.primaryFluid(), brine.primaryMb())),
                extract.fluidInputs());
        assertEquals(
                List.of(new ChemicalReactionRecipe.ItemOutput("mhera:kelp_extract", 1)),
                extract.itemOutputs());
        assertEquals(9_600, extract.totalEnergy());

        var intermediate = extract.itemOutputs().get(0);
        assertEquals(HeatTier.NONE, oxidize.heatTier());
        assertEquals(
                List.of(
                        new ChemicalReactionRecipe.ItemIngredient(
                                intermediate.itemId(), intermediate.count())),
                oxidize.itemInputs());
        assertEquals(
                List.of(
                        new ChemicalReactionRecipe.FluidAmount("mhera:sulfuric_acid", 100),
                        new ChemicalReactionRecipe.FluidAmount(
                                brine.secondaryFluid(), brine.secondaryMb())),
                oxidize.fluidInputs());
        assertEquals(
                List.of(new ChemicalReactionRecipe.ItemOutput("mhera:iodine", 4)),
                oxidize.itemOutputs());
        assertEquals(2_560, oxidize.totalEnergy());

        assertFalse(IndustrialMaterials.ADDITIONAL.contains("hydrated_tin_dust"));
        assertThrows(
                IllegalArgumentException.class,
                () -> CreativeCategory.forItem("hydrated_tin_dust"));
        assertNull(ProcessingMachine.recipe("extractor", "mhera:hydrated_tin_dust"));
        assertNull(
                ProcessingMachine.recipe(
                        "extractor", "other:wet_tin", "c:dusts/hydrated_tin"::equals));
        assertTrue(
                IndustrialMaterials.rows("workshop-recipes.tsv").stream()
                        .noneMatch(
                                row ->
                                        row.startsWith("extractor\t")
                                                && row.contains("\tmhera:iodine@")));
    }

    @Test
    void acidCirculationConsumesTheEntireSeedAndNeedsRoomForTheGrossOutput() {
        var circulation =
                ChemicalReactionRecipes.byId("mhera:chemical_reaction/sulfuric_acid_circulation");
        var dilute =
                ChemicalReactionRecipes.byId("mhera:chemical_reaction/sulfur_trioxide_absorption");
        assertTrue(
                ChemicalReactionRecipes.indexOf(circulation.id())
                        < ChemicalReactionRecipes.indexOf(dilute.id()));
        assertEquals(1280, circulation.totalEnergy());
        var so3 = new TankView("mhera:sulfur_trioxide", 200, 8000);
        var water = new TankView("mhera:distilled_water", 200, 8000);
        var acid = "mhera:sulfuric_acid";
        var items = java.util.Collections.nCopies(4, new ItemView("", 0, 64));
        var other = new TankView("minecraft:water", 8000, 8000);
        for (int slots : new int[] {2, 3}) {
            for (int seed : new int[] {799, 800}) {
                for (int space : new int[] {999, 1000}) {
                    var match =
                            ChemicalPoolLogic.match(
                                    circulation,
                                    slots,
                                    4,
                                    List.of(so3, water, new TankView(acid, seed, 8000)),
                                    List.of(new TankView(acid, 8000 - space, 8000), other, other),
                                    items,
                                    items,
                                    String::equals,
                                    (i, t) -> false);
                    assertEquals(slots == 3 && seed == 800 && space == 1000, match.ready());
                    if (match.ready()) {
                        assertEquals(
                                new ChemicalPoolLogic.FluidDebit(2, 800),
                                match.fluidDebits().get(2));
                        assertEquals(
                                List.of(new ChemicalPoolLogic.FluidCredit(0, acid, 1000)),
                                match.fluidCredits());
                    }
                }
            }
        }
        var enriched = ChemicalReactionRecipes.byId("mhera:chemical_reaction/culture_ethanol");
        assertEquals(List.of("ecera"), enriched.requiredMods());
        assertTrue(
                ChemicalReactionRecipes.indexOf(enriched.id())
                        < ChemicalReactionRecipes.indexOf(
                                "mhera:chemical_reaction/hydrolysate_ethanol"));
    }

    @Test
    void steelRecyclingRetainsSteelAndCannotSubstituteForIronDust() {
        for (String part :
                List.of("steel_ingot", "steel_plate", "dense_steel_plate", "steel_casing")) {
            var result = ProcessingMachine.recipe("macerator", "mhera:" + part);
            assertNotNull(result, part);
            assertEquals(part.equals("steel_casing") ? 2 : 1, result.inputCount());
            assertEquals("mhera:steel_dust", result.output());
            assertEquals(part.equals("dense_steel_plate") ? 9 : 1, result.outputCount());
        }
        assertEquals(
                "mhera:steel_dust",
                ProcessingMachine.recipe("macerator", "other:steel_ingot", "c:ingots/steel"::equals)
                        .output());
        assertNull(ProcessingMachine.recipe("macerator", "mhera:steel_dust"));
        assertNull(FluidFuelRegistry.findSemifluid("mhera:sulfuric_acid", t -> false));
        assertNull(FluidFuelRegistry.findSemifluid("mhera:hydrolysate", t -> false));
    }

    private ChemicalPoolLogic.MatchResult matchItems(
            List<ChemicalReactionRecipe.ItemIngredient> ingredients,
            List<ItemView> input,
            int yield,
            List<ItemView> output,
            int maxStack) {
        var recipe =
                new ChemicalReactionRecipe(
                        "test:batch",
                        List.of(),
                        ingredients,
                        List.of(),
                        List.of(
                                new ChemicalReactionRecipe.ItemOutput(
                                        "minecraft:ender_pearl", yield)),
                        10,
                        4);
        return ChemicalPoolLogic.match(
                recipe,
                2,
                4,
                List.of(),
                List.of(),
                input,
                output,
                String::equals,
                (slot, tag) -> tag.equals("test:fruit") || (tag.equals("test:red") && slot == 0),
                (slot, id) -> maxStack);
    }

    @Test
    void overlappingTagsDoNotConsumeAnExactIngredientsOnlySlot() {
        var apple = new ChemicalReactionRecipe.ItemIngredient("minecraft:apple", 1);
        var red = new ChemicalReactionRecipe.ItemIngredient("#test:red", 1);
        var fruit = new ChemicalReactionRecipe.ItemIngredient("#test:fruit", 3);
        var inputs =
                List.of(
                        new ItemView("minecraft:apple", 2, 64),
                        new ItemView("minecraft:melon_slice", 2, 64));
        var out = List.of(new ItemView("", 0, 64));
        for (var needs :
                List.of(
                        List.of(fruit, apple),
                        List.of(apple, fruit),
                        List.of(fruit, red),
                        List.of(red, fruit))) {
            var match = matchItems(needs, inputs, 1, out, 16);
            assertTrue(match.ready());
            assertEquals(
                    List.of(
                            new ChemicalPoolLogic.ItemDebit(0, 2),
                            new ChemicalPoolLogic.ItemDebit(1, 2)),
                    match.itemDebits());
        }
        assertFalse(matchItems(List.of(fruit, fruit), inputs, 1, out, 16).inputsSatisfied());
    }

    @Test
    void outputPlanHonorsNewStackLimitsAndRejectsIncompatibleStacks() {
        var inputs = List.of(new ItemView("minecraft:apple", 1, 64));
        var needs = List.of(new ChemicalReactionRecipe.ItemIngredient("minecraft:apple", 1));
        var empty = new ItemView("", 0, 64);
        var blocked = matchItems(needs, inputs, 32, List.of(empty), 16);
        assertTrue(blocked.inputsSatisfied());
        assertFalse(blocked.ready());
        assertTrue(blocked.itemCredits().isEmpty());
        var split = matchItems(needs, inputs, 32, List.of(empty, empty), 16);
        assertTrue(split.ready());
        assertEquals(
                List.of(16, 16),
                split.itemCredits().stream().map(ChemicalPoolLogic.ItemCredit::count).toList());
        assertFalse(matchItems(needs, inputs, 2, List.of(empty), 1).ready());
        assertFalse(
                matchItems(
                                needs,
                                inputs,
                                1,
                                List.of(new ItemView("minecraft:ender_pearl", 1, 16)),
                                0)
                        .ready());
        assertFalse(matchItems(needs, inputs, 9, List.of(new ItemView("", 0, 8)), 16).ready());
    }

    @Test
    void builtinCatalogHasExpectedRatiosAndHeatTiers() {
        var all = ChemicalReactionRecipes.builtin();
        assertEquals(75, all.size());
        assertEquals(42, ChemicalReactionRecipes.ambient().size());
        assertEquals(33, ChemicalReactionRecipes.heated().size());

        var cobble = ChemicalReactionRecipes.byId("mhera:chemical_reaction/cobblestone");
        assertNotNull(cobble);
        assertEquals(2, cobble.fluidInputs().size());
        assertEquals("minecraft:water", cobble.fluidInputs().get(0).fluidId());
        assertEquals(100, cobble.fluidInputs().get(0).amountMb());
        assertEquals("minecraft:lava", cobble.fluidInputs().get(1).fluidId());
        assertEquals(2, cobble.fluidInputs().get(1).amountMb());
        assertEquals("minecraft:cobblestone", cobble.itemOutputs().get(0).itemId());
        assertEquals(1, cobble.itemOutputs().get(0).count());

        var stone = ChemicalReactionRecipes.byId("mhera:chemical_reaction/stone");
        assertNotNull(stone);
        assertEquals(100, stone.fluidInputs().get(0).amountMb());
        assertEquals(4, stone.fluidInputs().get(1).amountMb());
        assertEquals("minecraft:stone", stone.itemOutputs().get(0).itemId());

        var obsidian = ChemicalReactionRecipes.byId("mhera:chemical_reaction/obsidian");
        assertNotNull(obsidian);
        assertEquals(200, obsidian.fluidInputs().get(0).amountMb());
        assertEquals(200, obsidian.fluidInputs().get(1).amountMb());
        assertEquals("minecraft:obsidian", obsidian.itemOutputs().get(0).itemId());

        var magma = ChemicalReactionRecipes.byId("mhera:chemical_reaction/magma_block");
        assertNotNull(magma);
        assertEquals(50, magma.fluidInputs().get(0).amountMb());
        assertEquals(200, magma.fluidInputs().get(1).amountMb());
        assertEquals(1, magma.itemInputs().size());
        assertEquals("#forge:cobblestone", magma.itemInputs().get(0).idOrTag());
        assertEquals("minecraft:magma_block", magma.itemOutputs().get(0).itemId());

        var stoneDust = ChemicalReactionRecipes.byId("mhera:chemical_reaction/stone_dust");
        assertNotNull(stoneDust);
        assertEquals(2, stoneDust.fluidInputs().get(0).amountMb());
        assertEquals(2, stoneDust.fluidInputs().get(1).amountMb());
        assertEquals("mhera:stone_dust", stoneDust.itemOutputs().get(0).itemId());

        // Same-input different-output pair: hydrogen + oxygen -> distilled_water vs steam
        var distilled =
                ChemicalReactionRecipes.byId("mhera:chemical_reaction/distilled_water_synthesis");
        var steam = ChemicalReactionRecipes.byId("mhera:chemical_reaction/steam_synthesis");
        assertNotNull(distilled);
        assertNotNull(steam);
        assertEquals(distilled.fluidInputs(), steam.fluidInputs());
        assertNotEquals(distilled.fluidOutputs(), steam.fluidOutputs());

        // Upgrade-gated high-slot recipes (migrated to Heated Pool)
        var cracking =
                ChemicalReactionRecipes.byId("mhera:chemical_reaction/catalytic_biogas_cracking");
        assertNotNull(cracking);
        assertTrue(cracking.isHeated());
        assertEquals(HeatTier.HIGH, cracking.heatTier());
        assertEquals(416, cracking.effectiveEnergyPerTick());
        assertEquals(120, cracking.duration());
        assertEquals(2, cracking.fluidInputs().size());
        assertEquals(3, cracking.fluidOutputs().size());
        assertEquals(3800, cracking.fluidOutputs().get(0).amountMb());
        assertTrue(cracking.requiresFluidExpansion());
        assertFalse(cracking.requiresItemTray());

        var leaching = ChemicalReactionRecipes.byId("mhera:chemical_reaction/slag_leaching");
        assertNotNull(leaching);
        assertTrue(leaching.isHeated());
        assertEquals(HeatTier.MEDIUM, leaching.heatTier());
        assertEquals(224, leaching.effectiveEnergyPerTick());
        assertFalse(leaching.requiresFluidExpansion());
        assertTrue(leaching.requiresItemTray());

        var vulcanized = ChemicalReactionRecipes.byId("mhera:chemical_reaction/vulcanized_rubber");
        assertNotNull(vulcanized);
        assertEquals(HeatTier.LOW, vulcanized.heatTier());
        assertEquals(2, vulcanized.itemInputs().get(0).count());
        assertEquals(8, vulcanized.itemOutputs().get(0).count());

        var heavyWater =
                ChemicalReactionRecipes.byId("mhera:chemical_reaction/heavy_water_enrichment");
        assertNotNull(heavyWater);
        assertEquals(HeatTier.MEDIUM, heavyWater.heatTier());

        var pahoehoe = ChemicalReactionRecipes.byId("mhera:chemical_reaction/pahoehoe_cracking");
        assertNotNull(pahoehoe);
        assertFalse(pahoehoe.isHeated());
        assertEquals(400, pahoehoe.fluidInputs().get(0).amountMb());
        assertEquals(3600, pahoehoe.fluidOutputs().get(0).amountMb());

        // Mineral salt dissolution into brine (salt item & salt block)
        var brineFromSalt =
                ChemicalReactionRecipes.byId("mhera:chemical_reaction/mineral_brine_from_salt");
        assertNotNull(brineFromSalt);
        assertEquals("minecraft:water", brineFromSalt.fluidInputs().get(0).fluidId());
        assertEquals(250, brineFromSalt.fluidInputs().get(0).amountMb());
        assertEquals("#forge:dusts/salt", brineFromSalt.itemInputs().get(0).idOrTag());
        assertEquals(1, brineFromSalt.itemInputs().get(0).count());
        assertEquals("mhera:brine", brineFromSalt.fluidOutputs().get(0).fluidId());
        assertEquals(250, brineFromSalt.fluidOutputs().get(0).amountMb());
        assertEquals(40, brineFromSalt.duration());
        assertEquals(16, brineFromSalt.energyPerTick());

        var brineFromBlock =
                ChemicalReactionRecipes.byId(
                        "mhera:chemical_reaction/mineral_brine_from_salt_block");
        assertNotNull(brineFromBlock);
        assertEquals("minecraft:water", brineFromBlock.fluidInputs().get(0).fluidId());
        assertEquals(1000, brineFromBlock.fluidInputs().get(0).amountMb());
        assertEquals("mhera:mineral_salt_block", brineFromBlock.itemInputs().get(0).idOrTag());
        assertEquals(1, brineFromBlock.itemInputs().get(0).count());
        assertEquals("mhera:brine", brineFromBlock.fluidOutputs().get(0).fluidId());
        assertEquals(1000, brineFromBlock.fluidOutputs().get(0).amountMb());
        assertEquals(120, brineFromBlock.duration());
        assertEquals(32, brineFromBlock.energyPerTick());

        // Organic herbicide (replaced weed_ex / grin_powder), Fertilizer slurry, and Heated 5:1
        // Sodium Chlorate
        assertNull(ChemicalReactionRecipes.byId("mhera:chemical_reaction/weed_ex_solution"));
        var orgHerb =
                ChemicalReactionRecipes.byId("mhera:chemical_reaction/organic_herbicide_solution");
        assertNotNull(orgHerb);
        assertFalse(orgHerb.isHeated());
        assertEquals("mhera:organic_toxic_powder", orgHerb.itemInputs().get(0).idOrTag());
        assertEquals(2, orgHerb.itemInputs().get(0).count());
        assertEquals("mhera:organic_herbicide", orgHerb.fluidOutputs().get(0).fluidId());
        assertEquals(500, orgHerb.fluidOutputs().get(0).amountMb());

        var slurry = ChemicalReactionRecipes.byId("mhera:chemical_reaction/fertilizer_slurry");
        assertNotNull(slurry);
        assertFalse(slurry.isHeated());
        assertEquals("minecraft:water", slurry.fluidInputs().get(0).fluidId());
        assertEquals(1000, slurry.fluidInputs().get(0).amountMb());
        assertEquals("#forge:fertilizers", slurry.itemInputs().get(0).idOrTag());
        assertEquals(4, slurry.itemInputs().get(0).count());
        assertEquals("mhera:fertilizer_slurry", slurry.fluidOutputs().get(0).fluidId());
        assertEquals(1000, slurry.fluidOutputs().get(0).amountMb());

        var chlorate =
                ChemicalReactionRecipes.byId("mhera:chemical_reaction/sodium_chlorate_synthesis");
        assertNotNull(chlorate);
        assertTrue(chlorate.isHeated());
        assertEquals(HeatTier.MEDIUM, chlorate.heatTier());
        assertEquals("mhera:chlorine", chlorate.fluidInputs().get(0).fluidId());
        assertEquals(300, chlorate.fluidInputs().get(0).amountMb());
        assertEquals("mhera:sodium_hydroxide", chlorate.fluidInputs().get(1).fluidId());
        assertEquals(600, chlorate.fluidInputs().get(1).amountMb());
        assertEquals("mhera:sodium_chloride_solution", chlorate.fluidOutputs().get(0).fluidId());
        assertEquals(500, chlorate.fluidOutputs().get(0).amountMb());
        assertEquals("mhera:sodium_chlorate_solution", chlorate.fluidOutputs().get(1).fluidId());
        assertEquals(100, chlorate.fluidOutputs().get(1).amountMb());
        assertEquals(
                chlorate.fluidOutputs().get(0).amountMb(),
                chlorate.fluidOutputs().get(1).amountMb() * 5,
                "Sodium chloride to sodium chlorate output ratio must be 5:1");
        assertEquals(192, chlorate.effectiveEnergyPerTick());

        // New low / medium / high heated chemical recipes & solid fuel burn-time contracts
        assertEquals(3_200, IndustrialMaterials.COKE_BURN_TIME_TICKS);
        assertEquals(176, IndustrialMaterials.SCRAP_BURN_TIME_TICKS);
        assertEquals(1_600, IndustrialMaterials.SCRAP_BOX_BURN_TIME_TICKS);
        assertEquals(
                HeatTier.LOW,
                ChemicalReactionRecipes.byId("mhera:chemical_reaction/alkali_lithium_leaching")
                        .heatTier());
        assertEquals(
                HeatTier.LOW,
                ChemicalReactionRecipes.byId("mhera:chemical_reaction/alkali_biomass_extraction")
                        .heatTier());
        assertEquals(
                HeatTier.LOW,
                ChemicalReactionRecipes.byId("mhera:chemical_reaction/hydrothermal_quartz_growth")
                        .heatTier());
        assertEquals(
                HeatTier.LOW,
                ChemicalReactionRecipes.byId("mhera:chemical_reaction/alkali_softened_coolant")
                        .heatTier());
        assertEquals(
                HeatTier.MEDIUM,
                ChemicalReactionRecipes.byId("mhera:chemical_reaction/chlorine_precious_refining")
                        .heatTier());
        assertEquals(
                HeatTier.MEDIUM,
                ChemicalReactionRecipes.byId("mhera:chemical_reaction/creosote_coal_gasification")
                        .heatTier());
        assertEquals(
                HeatTier.MEDIUM,
                ChemicalReactionRecipes.byId("mhera:chemical_reaction/hydrodesulfurization_coking")
                        .heatTier());
        assertEquals(
                HeatTier.MEDIUM,
                ChemicalReactionRecipes.byId("mhera:chemical_reaction/chlorinated_carbon_fibre")
                        .heatTier());
        assertEquals(
                HeatTier.HIGH,
                ChemicalReactionRecipes.byId("mhera:chemical_reaction/chlorate_industrial_tnt")
                        .heatTier());
        assertEquals(
                HeatTier.HIGH,
                ChemicalReactionRecipes.byId(
                                "mhera:chemical_reaction/biogas_steam_reforming_hydrogen")
                        .heatTier());
        var deepHeavy =
                ChemicalReactionRecipes.byId("mhera:chemical_reaction/deep_heavy_water_enrichment");
        assertNull(deepHeavy);
        var fusion = ChemicalReactionRecipes.byId("mhera:chemical_reaction/fusion_fuel");
        assertFalse(fusion.isHeated());
        assertEquals("mhera:fusion_fuel", fusion.fluidOutputs().get(0).fluidId());
        var iridium =
                ChemicalReactionRecipes.byId(
                        "mhera:chemical_reaction/molten_salt_iridium_extraction");
        assertNotNull(iridium);
        assertEquals(HeatTier.HIGH, iridium.heatTier());
        assertTrue(iridium.requiresFluidExpansion());
        assertTrue(iridium.requiresItemTray());
    }

    @Test
    void standardPoolMakesOneBucketOfPahoehoeLavaFromBasalt() {
        var recipe =
                ChemicalReactionRecipes.byId("mhera:chemical_reaction/pahoehoe_lava_from_basalt");
        assertNotNull(recipe);
        assertTrue(ChemicalReactionRecipes.ambient().contains(recipe));
        assertFalse(ChemicalReactionRecipes.heated().contains(recipe));
        assertEquals(120, recipe.duration());
        assertEquals(32, recipe.effectiveEnergyPerTick());

        var basalt = new ItemView("mhera:basalt", 1, 64);
        var powder = new ItemView("minecraft:blaze_powder", 1, 64);
        var lava = new TankView("minecraft:lava", 1000, ChemicalPoolLogic.TANK_CAPACITY_MB);
        var empty = new TankView("", 0, ChemicalPoolLogic.TANK_CAPACITY_MB);
        var match =
                ChemicalPoolLogic.match(
                        recipe,
                        ChemicalPoolLogic.BASE_FLUID_SLOTS,
                        ChemicalPoolLogic.BASE_ITEM_SLOTS,
                        List.of(lava),
                        List.of(empty),
                        List.of(powder, basalt),
                        List.of(),
                        String::equals,
                        (slot, tag) -> false);
        assertTrue(match.ready());
        assertEquals(List.of(new ChemicalPoolLogic.FluidDebit(0, 1000)), match.fluidDebits());
        assertEquals(
                List.of(
                        new ChemicalPoolLogic.ItemDebit(0, 1),
                        new ChemicalPoolLogic.ItemDebit(1, 1)),
                match.itemDebits());
        assertEquals(
                List.of(new ChemicalPoolLogic.FluidCredit(0, "mhera:pahoehoe_lava", 1000)),
                match.fluidCredits());

        var emptySlot = new ItemView("", 0, 64);
        for (var missing : List.of(List.of(basalt, emptySlot), List.of(emptySlot, powder))) {
            assertFalse(
                    ChemicalPoolLogic.match(
                                    recipe,
                                    ChemicalPoolLogic.BASE_FLUID_SLOTS,
                                    ChemicalPoolLogic.BASE_ITEM_SLOTS,
                                    List.of(lava),
                                    List.of(empty),
                                    missing,
                                    List.of(),
                                    String::equals,
                                    (slot, tag) -> false)
                            .inputsSatisfied());
        }
    }

    @Test
    void datapackJsonParsingOverridesAndRestoresCatalog() {
        int builtinCount = ChemicalReactionRecipes.builtin().size();
        String customJson =
                """
                {
                  "fluid_inputs": [
                    {"fluid": "minecraft:water", "amount": 500}
                  ],
                  "item_inputs": [
                    {"tag": "forge:dusts/coal", "count": 2}
                  ],
                  "fluid_outputs": [
                    {"fluid": "mhera:distilled_water", "amount": 250}
                  ],
                  "item_outputs": [
                    {"item": "minecraft:charcoal", "count": 1}
                  ],
                  "duration": 60,
                  "fe_per_tick": 12
                }
                """;
        var parsed = ChemicalReactionRecipes.parseJson("pack:custom_coal_wash", customJson);
        assertEquals("pack:custom_coal_wash", parsed.id());
        assertEquals(500, parsed.fluidInputs().get(0).amountMb());
        assertTrue(parsed.itemInputs().get(0).isTag());
        assertEquals("forge:dusts/coal", parsed.itemInputs().get(0).tagName());
        assertEquals(250, parsed.fluidOutputs().get(0).amountMb());
        assertEquals("minecraft:charcoal", parsed.itemOutputs().get(0).itemId());
        assertEquals(60, parsed.duration());
        assertEquals(12, parsed.energyPerTick());

        try {
            ChemicalReactionRecipes.applyDatapack(List.of(parsed));
            assertEquals(builtinCount + 1, ChemicalReactionRecipes.all().size());
            assertNotNull(ChemicalReactionRecipes.byId("pack:custom_coal_wash"));

            var addon =
                    ChemicalReactionRecipes.parseJson(
                            "ecera:chemical_reaction/addon_test", customJson);
            ChemicalReactionRecipes.registerAddon(addon);
            assertEquals(builtinCount + 2, ChemicalReactionRecipes.all().size());
            assertNotNull(ChemicalReactionRecipes.byId("ecera:chemical_reaction/addon_test"));
        } finally {
            ChemicalReactionRecipes.clearAddons();
            ChemicalReactionRecipes.resetToBuiltin();
        }
        assertEquals(builtinCount, ChemicalReactionRecipes.all().size());
        assertNull(ChemicalReactionRecipes.byId("pack:custom_coal_wash"));
        assertNull(ChemicalReactionRecipes.byId("ecera:chemical_reaction/addon_test"));
    }

    @Test
    void recipeMatcherSupportsSameInputsAndEnforcesSlotExpansionLimits() {
        var waterLavaIn =
                List.of(
                        new TankView("minecraft:water", 1000, 8000),
                        new TankView("minecraft:lava", 1000, 8000),
                        new TankView("", 0, 8000));
        var emptyFluids =
                List.of(
                        new TankView("", 0, 8000),
                        new TankView("", 0, 8000),
                        new TankView("", 0, 8000));
        var emptyItems =
                List.of(
                        new ItemView("", 0, 64),
                        new ItemView("", 0, 64),
                        new ItemView("", 0, 64),
                        new ItemView("", 0, 64),
                        new ItemView("", 0, 64),
                        new ItemView("", 0, 64));

        var matches =
                ChemicalPoolLogic.matchingInputs(
                        ChemicalReactionRecipes.builtin(),
                        ChemicalPoolLogic.BASE_FLUID_SLOTS,
                        ChemicalPoolLogic.BASE_ITEM_SLOTS,
                        waterLavaIn,
                        emptyFluids,
                        emptyItems,
                        emptyItems,
                        String::equals,
                        (slot, tag) -> false);
        assertEquals(
                Set.of(
                        "mhera:chemical_reaction/cobblestone",
                        "mhera:chemical_reaction/stone",
                        "mhera:chemical_reaction/obsidian",
                        "mhera:chemical_reaction/stone_dust",
                        "mhera:chemical_reaction/lava_quench_steam"),
                Set.copyOf(matches.stream().map(ChemicalReactionRecipe::id).toList()));

        // Catalytic Biogas Cracking needs 3 output fluids -> blocked at 2, ready at 3
        var cracking =
                ChemicalReactionRecipes.byId("mhera:chemical_reaction/catalytic_biogas_cracking");
        var threeFluids =
                List.of(
                        new TankView("mhera:biomass", 1000, 8000),
                        new TankView("mhera:steam", 1000, 8000),
                        new TankView("", 0, 8000));
        var coalDustInput =
                List.of(
                        new ItemView("mhera:coal_dust", 4, 64),
                        new ItemView("", 0, 64),
                        new ItemView("", 0, 64),
                        new ItemView("", 0, 64),
                        new ItemView("", 0, 64),
                        new ItemView("", 0, 64));
        assertFalse(
                ChemicalPoolLogic.match(
                                cracking,
                                ChemicalPoolLogic.BASE_FLUID_SLOTS,
                                ChemicalPoolLogic.BASE_ITEM_SLOTS,
                                threeFluids,
                                emptyFluids,
                                coalDustInput,
                                emptyItems,
                                String::equals,
                                (slot, tag) -> slot == 0 && tag.equals("forge:dusts/coal"))
                        .ready());
        assertTrue(
                ChemicalPoolLogic.match(
                                cracking,
                                ChemicalPoolLogic.EXPANDED_FLUID_SLOTS,
                                ChemicalPoolLogic.BASE_ITEM_SLOTS,
                                threeFluids,
                                emptyFluids,
                                coalDustInput,
                                emptyItems,
                                String::equals,
                                (slot, tag) -> slot == 0 && tag.equals("forge:dusts/coal"))
                        .ready());

        // Industrial Slag Leaching needs 5 item inputs & 6 item outputs -> blocked at 4, ready at 6
        var leaching = ChemicalReactionRecipes.byId("mhera:chemical_reaction/slag_leaching");
        var leachFluids =
                List.of(
                        new TankView("mhera:distilled_water", 1000, 8000),
                        new TankView("mhera:oxygen", 1000, 8000),
                        new TankView("", 0, 8000));
        var fiveItems =
                List.of(
                        new ItemView("mhera:slag", 4, 64),
                        new ItemView("mhera:stone_dust", 2, 64),
                        new ItemView("mhera:coal_dust", 1, 64),
                        new ItemView("mhera:sulfur_dust", 1, 64),
                        new ItemView("minecraft:sand", 2, 64),
                        new ItemView("", 0, 64));
        assertFalse(
                ChemicalPoolLogic.match(
                                leaching,
                                ChemicalPoolLogic.BASE_FLUID_SLOTS,
                                ChemicalPoolLogic.BASE_ITEM_SLOTS,
                                leachFluids,
                                emptyFluids,
                                fiveItems,
                                emptyItems,
                                String::equals,
                                (slot, tag) ->
                                        (slot == 2 && tag.equals("forge:dusts/coal"))
                                                || (slot == 3 && tag.equals("forge:dusts/sulfur"))
                                                || (slot == 4 && tag.equals("forge:sand")))
                        .ready());
        assertTrue(
                ChemicalPoolLogic.match(
                                leaching,
                                ChemicalPoolLogic.BASE_FLUID_SLOTS,
                                ChemicalPoolLogic.EXPANDED_ITEM_SLOTS,
                                leachFluids,
                                emptyFluids,
                                fiveItems,
                                emptyItems,
                                String::equals,
                                (slot, tag) ->
                                        (slot == 2 && tag.equals("forge:dusts/coal"))
                                                || (slot == 3 && tag.equals("forge:dusts/sulfur"))
                                                || (slot == 4 && tag.equals("forge:sand")))
                        .ready());

        // Fluid expansion upgrade safety lock
        assertTrue(ChemicalPoolLogic.canRemoveFluidExpansion(0, 0));
        assertFalse(ChemicalPoolLogic.canRemoveFluidExpansion(100, 0));
        assertFalse(ChemicalPoolLogic.canRemoveFluidExpansion(0, 50));
    }

    @Test
    void outputRoutingFiltersPerFaceAndRoundTripsSerialization() {
        var routing = new ChemicalOutputRouting();
        // Default: empty whitelist allows everything on every face; auto-output off
        assertTrue(routing.allowsFluidOutput(0, "minecraft:water", String::equals));
        assertTrue(routing.allowsItemOutput(3, "minecraft:stone"));
        assertEquals(0, routing.autoOutputMask());

        assertTrue(routing.toggleAutoOutput(2));
        assertTrue(routing.toggleFluid(2, "mhera:distilled_water"));
        assertTrue(routing.toggleItem(3, "minecraft:obsidian"));
        assertTrue(routing.allowsFluidOutput(2, "mhera:distilled_water", String::equals));
        assertFalse(routing.allowsFluidOutput(2, "mhera:steam", String::equals));
        assertTrue(routing.allowsItemOutput(3, "minecraft:obsidian"));
        assertFalse(routing.allowsItemOutput(3, "minecraft:cobblestone"));
        assertEquals(1 << 2, routing.autoOutputMask());

        // Cap at MAX_WHITELIST_PER_FACE (6)
        for (int i = 0; i < 6; i++) {
            assertTrue(routing.toggleItem(0, "mhera:item_" + i));
        }
        assertFalse(routing.toggleItem(0, "mhera:item_overflow"));
        assertFalse(routing.toggleFluid(0, "not a valid id"));

        // Serialization roundtrip
        String encoded = routing.serialize();
        var restored = new ChemicalOutputRouting();
        restored.deserialize(encoded);
        assertEquals(encoded, restored.serialize());
        assertTrue(restored.isAutoOutput(2));
        assertEquals(List.of("mhera:distilled_water"), restored.fluidWhitelist(2));
        assertEquals(List.of("minecraft:obsidian"), restored.itemWhitelist(3));
        assertEquals(6, restored.itemWhitelist(0).size());
    }

    @Test
    void creativeCategoryAndUpgradeClassificationIncludePoolAndAllFourUpgrades() {
        var expected =
                List.of(
                        "chemical_reaction_pool",
                        "heated_chemical_reaction_pool",
                        "fluid_tank_expansion_upgrade",
                        "item_tray_upgrade",
                        "rapid_reaction_upgrade",
                        "magnetic_stirring_upgrade");
        for (String path : expected) {
            assertEquals(
                    CreativeCategory.MACHINES,
                    CreativeCategory.forItem(path),
                    "mhera:" + path + " must be in MACHINES creative category");
        }
        assertTrue(ChemicalPoolLogic.isDedicatedUpgrade("mhera:fluid_tank_expansion_upgrade"));
        assertTrue(ChemicalPoolLogic.isDedicatedUpgrade("mhera:item_tray_upgrade"));
        assertTrue(ChemicalPoolLogic.isDedicatedUpgrade("mhera:rapid_reaction_upgrade"));
        assertTrue(ChemicalPoolLogic.isDedicatedUpgrade("mhera:magnetic_stirring_upgrade"));
        assertFalse(ChemicalPoolLogic.isDedicatedUpgrade("mhera:overclocker_upgrade"));
        assertTrue(ChemicalPoolLogic.isGeneralUpgrade("mhera:overclocker_upgrade"));
        assertTrue(ChemicalPoolLogic.isGeneralUpgrade("mhera:fluid_ejector_upgrade"));
    }

    @Test
    void packagedJarsIncludeChemicalPoolAssetsRecipesWikiAndClasses() throws IOException {
        var targets = List.of(requiredProperty("mhera.targets").split(",", -1));
        var textures =
                List.of(
                        "assets/mhera/textures/blocks/machine/processing/basic/chemical_reaction_pool_front.png",
                        "assets/mhera/textures/blocks/machine/processing/basic/chemical_reaction_pool_front_active.png",
                        "assets/mhera/textures/blocks/machine/processing/basic/chemical_reaction_pool_top.png",
                        "assets/mhera/textures/blocks/machine/processing/basic/chemical_reaction_pool_top_active.png",
                        "assets/mhera/textures/blocks/machine/processing/basic/chemical_reaction_pool_bottom.png",
                        "assets/mhera/textures/blocks/machine/processing/basic/chemical_reaction_pool_side.png",
                        "assets/mhera/textures/blocks/machine/processing/basic/heated_chemical_reaction_pool_front.png",
                        "assets/mhera/textures/blocks/machine/processing/basic/heated_chemical_reaction_pool_front_active.png",
                        "assets/mhera/textures/blocks/machine/processing/basic/heated_chemical_reaction_pool_top.png",
                        "assets/mhera/textures/blocks/machine/processing/basic/heated_chemical_reaction_pool_top_active.png",
                        "assets/mhera/textures/blocks/machine/processing/basic/heated_chemical_reaction_pool_bottom.png",
                        "assets/mhera/textures/blocks/machine/processing/basic/heated_chemical_reaction_pool_side.png",
                        "assets/mhera/textures/items/crop/organic_toxic_powder.png",
                        "assets/mhera/textures/items/upgrade/fluid_tank_expansion.png",
                        "assets/mhera/textures/items/upgrade/item_tray.png",
                        "assets/mhera/textures/items/upgrade/rapid_reaction.png",
                        "assets/mhera/textures/items/upgrade/magnetic_stirring.png");
        var craftingRecipes =
                List.of(
                        "chemical_reaction_pool.json",
                        "heated_chemical_reaction_pool.json",
                        "fluid_tank_expansion_upgrade.json",
                        "item_tray_upgrade.json",
                        "rapid_reaction_upgrade.json",
                        "magnetic_stirring_upgrade.json");
        var classes =
                List.of(
                        "com/machinera/mhera/content/HeatTier.class",
                        "com/machinera/mhera/content/CropMatronLogic.class",
                        "com/machinera/mhera/content/ChemicalReactionRecipe.class",
                        "com/machinera/mhera/content/ChemicalReactionRecipes.class",
                        "com/machinera/mhera/content/ChemicalOutputRouting.class",
                        "com/machinera/mhera/content/ChemicalPoolLogic.class",
                        "com/machinera/mhera/industrial/ChemicalPoolBlock.class",
                        "com/machinera/mhera/industrial/ChemicalPoolNode.class",
                        "com/machinera/mhera/industrial/ChemicalPoolMenu.class",
                        "com/machinera/mhera/industrial/ChemicalPoolPanel.class",
                        "com/machinera/mhera/industrial/ChemicalPoolScreen.class");

        for (String target : targets) {
            boolean forge = target.equals("1.19.2") || target.equals("1.20.1");
            String recipeDir = forge ? "data/mhera/recipes/" : "data/mhera/recipe/";
            String lootDir = forge ? "data/mhera/loot_tables/" : "data/mhera/loot_table/";
            Path jarPath = Path.of(requiredProperty("mhera.target." + target + ".jar"));
            try (var jar = new JarFile(jarPath.toFile())) {
                assertNotNull(
                        jar.getJarEntry("assets/mhera/blockstates/chemical_reaction_pool.json"),
                        target);
                assertNotNull(
                        jar.getJarEntry(
                                "assets/mhera/blockstates/heated_chemical_reaction_pool.json"),
                        target);
                assertNotNull(
                        jar.getJarEntry("assets/mhera/models/item/chemical_reaction_pool.json"),
                        target);
                assertNotNull(
                        jar.getJarEntry(
                                "assets/mhera/models/item/heated_chemical_reaction_pool.json"),
                        target);
                assertNotNull(
                        jar.getJarEntry(lootDir + "blocks/chemical_reaction_pool.json"), target);
                assertNotNull(
                        jar.getJarEntry(lootDir + "blocks/heated_chemical_reaction_pool.json"),
                        target);
                assertTrue(
                        jar.stream()
                                .noneMatch(
                                        entry ->
                                                entry.getName().contains("hydrated_tin")
                                                        || entry.getName()
                                                                .endsWith("/tin_hydrated.png")),
                        target + ": obsolete hydrated tin recipe, tag or asset");
                assertNotNull(
                        jar.getJarEntry(recipeDir + "industry/shapeless/iodine_tablet.json"),
                        target);
                assertNull(
                        jar.getJarEntry("assets/mhera/models/item/grin_powder.json"),
                        target + ": grin_powder must be removed");
                assertNull(
                        jar.getJarEntry("assets/mhera/models/item/weed_ex_cell.json"),
                        target + ": weed_ex_cell must be removed");
                assertNull(
                        jar.getJarEntry("assets/mhera/models/item/weed_ex_bucket.json"),
                        target + ": weed_ex_bucket must be removed");
                assertNull(
                        jar.getJarEntry("assets/mhera/blockstates/classic_cropmatron.json"),
                        target + ": classic_cropmatron must be removed");
                if (!forge) {
                    String fuelsJson =
                            readEntry(jar, "data/neoforge/data_maps/item/furnace_fuels.json");
                    assertTrue(
                            fuelsJson.contains("\"mhera:coke\"") && fuelsJson.contains("3200"),
                            target + ": missing mhera:coke 3200 burn_time in furnace_fuels.json");
                    assertTrue(
                            fuelsJson.contains("\"mhera:scrap\"") && fuelsJson.contains("176"),
                            target + ": missing mhera:scrap 176 burn_time in furnace_fuels.json");
                    assertTrue(
                            fuelsJson.contains("\"mhera:scrap_box\"") && fuelsJson.contains("1600"),
                            target
                                    + ": missing mhera:scrap_box 1600 burn_time in"
                                    + " furnace_fuels.json");
                }
                if (!forge && !target.equals("1.21.1")) {
                    assertNotNull(
                            jar.getJarEntry("assets/mhera/items/chemical_reaction_pool.json"),
                            target);
                    assertNotNull(
                            jar.getJarEntry("assets/mhera/items/magnetic_stirring_upgrade.json"),
                            target);
                }
                for (String tex : textures) {
                    var entry = jar.getJarEntry(tex);
                    assertNotNull(entry, target + ": missing " + tex);
                    try (var stream = jar.getInputStream(entry)) {
                        var img = ImageIO.read(stream);
                        assertNotNull(img, target + ": unreadable " + tex);
                        assertEquals(16, img.getWidth(), target + ": " + tex);
                        boolean animated = tex.endsWith("_active.png");
                        assertEquals(animated ? 8 * 16 : 16, img.getHeight(), target + ": " + tex);
                        assertEquals(animated, jar.getJarEntry(tex + ".mcmeta") != null, tex);
                    }
                }
                for (String guiTex : List.of("guichemicalpool.png", "guiheatedchemicalpool.png")) {
                    var guiEntry = jar.getJarEntry("assets/mhera/textures/gui/" + guiTex);
                    assertNotNull(guiEntry, target + ": missing " + guiTex);
                    try (var stream = jar.getInputStream(guiEntry)) {
                        var img = ImageIO.read(stream);
                        assertNotNull(img, target + ": unreadable " + guiTex);
                        assertEquals(256, img.getWidth(), target + ": " + guiTex + " width");
                        assertEquals(256, img.getHeight(), target + ": " + guiTex + " height");
                    }
                }
                for (String craft : craftingRecipes) {
                    assertNotNull(
                            jar.getJarEntry(recipeDir + craft), target + ": missing " + craft);
                }
                for (var recipe : ChemicalReactionRecipes.builtin()) {
                    String stem = recipe.id().substring("mhera:chemical_reaction/".length());
                    String rawJson =
                            readEntry(jar, "data/mhera/chemical_reaction/" + stem + ".json");
                    var parsed = ChemicalReactionRecipes.parseJson(recipe.id(), rawJson);
                    assertEquals(recipe.fluidInputs(), parsed.fluidInputs(), target + ": " + stem);
                    // Tag names vary by loader, but exact item IDs and counts must match.
                    if (recipe.itemInputs().stream()
                            .noneMatch(ChemicalReactionRecipe.ItemIngredient::isTag)) {
                        assertEquals(
                                recipe.itemInputs(), parsed.itemInputs(), target + ": " + stem);
                    }
                    assertEquals(
                            recipe.fluidOutputs(), parsed.fluidOutputs(), target + ": " + stem);
                    assertEquals(recipe.itemOutputs(), parsed.itemOutputs(), target + ": " + stem);
                    assertEquals(
                            recipe.requiredMods(), parsed.requiredMods(), target + ": " + stem);
                    if (recipe.itemInputs().stream().noneMatch(i -> i.idOrTag().startsWith("#"))) {
                        assertEquals(
                                recipe.itemInputs(), parsed.itemInputs(), target + ": " + stem);
                    }
                    assertEquals(recipe.duration(), parsed.duration(), target + ": " + stem);
                    assertEquals(
                            recipe.energyPerTick(), parsed.energyPerTick(), target + ": " + stem);
                    assertEquals(recipe.heatTier(), parsed.heatTier(), target + ": " + stem);
                }
                assertNotNull(
                        jar.getJarEntry(
                                "assets/mhera/era_wiki/entries/zh_cn/chemical_reaction_pool.json"),
                        target);
                assertNotNull(
                        jar.getJarEntry(
                                "assets/mhera/era_wiki/entries/en_us/chemical_reaction_pool.json"),
                        target);
                assertNotNull(
                        jar.getJarEntry(
                                "assets/mhera/era_wiki/entries/zh_cn/heated_chemical_reaction_pool.json"),
                        target);
                assertNotNull(
                        jar.getJarEntry(
                                "assets/mhera/era_wiki/entries/en_us/heated_chemical_reaction_pool.json"),
                        target);
                for (String cls : classes) {
                    assertNotNull(jar.getJarEntry(cls), target + ": missing " + cls);
                }
                for (String lang : Set.of("zh_cn", "en_us")) {
                    String text = readEntry(jar, "assets/mhera/lang/" + lang + ".json");
                    assertTrue(
                            text.contains("\"block.mhera.chemical_reaction_pool\""),
                            target + " " + lang);
                    assertTrue(
                            text.contains("\"item.mhera.fluid_tank_expansion_upgrade\""),
                            target + " " + lang);
                    assertTrue(
                            text.contains("\"item.mhera.magnetic_stirring_upgrade\""),
                            target + " " + lang);
                    assertTrue(
                            text.contains("\"block.mhera.heated_chemical_reaction_pool\""),
                            target + " " + lang);
                    assertTrue(
                            text.contains("\"jei.mhera.category.chemical_reaction_pool\""),
                            target + " " + lang);
                    assertTrue(
                            text.contains("\"jei.mhera.category.heated_chemical_reaction_pool\""),
                            target + " " + lang);
                    assertTrue(
                            text.contains("\"emi.category.mhera.chemical_reaction_pool\""),
                            target + " " + lang);
                    assertTrue(
                            text.contains("\"emi.category.mhera.heated_chemical_reaction_pool\""),
                            target + " " + lang);
                }
            }
        }
    }

    private static String readEntry(JarFile jar, String path) throws IOException {
        var entry = jar.getJarEntry(path);
        assertNotNull(entry, "Missing JAR entry " + path);
        try (var stream = jar.getInputStream(entry)) {
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static String requiredProperty(String key) {
        String value = System.getProperty(key);
        assertNotNull(value, "Missing system property " + key);
        assertFalse(value.isBlank(), "Blank system property " + key);
        return value;
    }
}
