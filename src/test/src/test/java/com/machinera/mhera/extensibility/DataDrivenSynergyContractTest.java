package com.machinera.mhera.extensibility;

import static org.junit.jupiter.api.Assertions.*;

import com.machinera.mhera.content.ChemicalReactionRecipes;
import com.machinera.mhera.content.MheraDataRecipes;
import com.machinera.mhera.content.PortableSprayRegistry;
import com.machinera.mhera.content.RecipePresenceFilter;
import com.machinera.mhera.content.ThermalProcessRegistry;
import com.machinera.mhera.content.UuValues;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/**
 * Pure-Java and five-target JAR contract tests for data-driven cross-mod synergy recipes, load-time
 * {@link RecipePresenceFilter} pruning, anti-arbitrage UU amplifier bounds, and Wikiera SPI
 * packaging isolation.
 */
class DataDrivenSynergyContractTest {
    @AfterEach
    void cleanupOverlays() {
        ChemicalReactionRecipes.resetToBuiltin();
        ThermalProcessRegistry.clearDatapackForTest();
        ThermalProcessRegistry.clearAddonsForTest();
        PortableSprayRegistry.clearDatapackForTest();
        PortableSprayRegistry.clearAddonsForTest();
        UuValues.setPresenceFilter(null);
        UuValues.clearAddonsForTest();
    }

    @Test
    void chemicalReactionRequiredModsAndPresencePruningDropAbsentAndPartialRecipes() {
        String singleModJson =
                """
                {
                  "required_mod": "avera",
                  "fluid_inputs": [
                    {"fluid": "avera:healing_hot_spring", "amount": 500},
                    {"fluid": "mhera:distilled_water", "amount": 500}
                  ],
                  "item_inputs": [
                    {"tag": "c:dusts/lapis", "count": 2}
                  ],
                  "fluid_outputs": [
                    {"fluid": "mhera:coolant", "amount": 1000}
                  ],
                  "item_outputs": [],
                  "duration": 100,
                  "fe_per_tick": 12
                }
                """;
        String dualModJson =
                """
                {
                  "required_mods": ["ecera", "avera"],
                  "fluid_inputs": [
                    {"fluid": "avera:inorganic_mana", "amount": 500},
                    {"fluid": "avera:organic_mana", "amount": 500},
                    {"fluid": "ecera:natural_gas", "amount": 500}
                  ],
                  "item_inputs": [],
                  "fluid_outputs": [
                    {"fluid": "avera:unstable_mana", "amount": 1200},
                    {"fluid": "mhera:hot_water", "amount": 250}
                  ],
                  "item_outputs": [],
                  "duration": 160,
                  "fe_per_tick": 24
                }
                """;

        var rSingle =
                ChemicalReactionRecipes.parseJson(
                        "mhera:chemical_reaction/hot_spring_coolant", singleModJson);
        var rDual =
                ChemicalReactionRecipes.parseJson(
                        "mhera:chemical_reaction/natural_gas_unstable_mana", dualModJson);

        assertEquals(List.of("avera"), rSingle.requiredMods());
        assertEquals(List.of("ecera", "avera"), rDual.requiredMods());

        // Standalone (neither avera nor ecera loaded): both pruned, built-ins preserved.
        var standalone = filterFor(Set.of("mhera"), Set.of(), Set.of(), Set.of());
        assertFalse(ChemicalReactionRecipes.matchesPresence(rSingle, standalone));
        assertFalse(ChemicalReactionRecipes.matchesPresence(rDual, standalone));

        // Only avera loaded + its fluids registered: rSingle activates, rDual stays pruned.
        var averaOnly =
                filterFor(
                        Set.of("mhera", "avera"),
                        Set.of(
                                "avera:healing_hot_spring",
                                "mhera:distilled_water",
                                "mhera:coolant"),
                        Set.of(),
                        Set.of("c:dusts/lapis"));
        assertTrue(ChemicalReactionRecipes.matchesPresence(rSingle, averaOnly));
        assertFalse(ChemicalReactionRecipes.matchesPresence(rDual, averaOnly));

        // Partial missing fluid or empty tag rejects entire recipe.
        var missingTag =
                filterFor(
                        Set.of("mhera", "avera"),
                        Set.of(
                                "avera:healing_hot_spring",
                                "mhera:distilled_water",
                                "mhera:coolant"),
                        Set.of(),
                        Set.of());
        assertFalse(ChemicalReactionRecipes.matchesPresence(rSingle, missingTag));

        var missingFluid =
                filterFor(
                        Set.of("mhera", "ecera", "avera"),
                        Set.of(
                                "avera:inorganic_mana",
                                "avera:organic_mana",
                                "ecera:natural_gas",
                                "mhera:hot_water"),
                        Set.of(),
                        Set.of());
        assertFalse(
                ChemicalReactionRecipes.matchesPresence(rDual, missingFluid),
                "Missing output fluid avera:unstable_mana must reject recipe");

        // Applying datapack with filter prunes in one pass and updates cleanly on reapply.
        var allPresent =
                filterFor(
                        Set.of("mhera", "ecera", "avera"),
                        Set.of(
                                "minecraft:water",
                                "minecraft:lava",
                                "mhera:distilled_water",
                                "mhera:coolant",
                                "mhera:hot_water",
                                "mhera:steam",
                                "mhera:heavy_water",
                                "mhera:hydrogen",
                                "mhera:oxygen",
                                "mhera:biomass",
                                "mhera:biogas",
                                "mhera:creosote",
                                "mhera:weed_ex",
                                "mhera:brine",
                                "mhera:sodium_hydroxide",
                                "mhera:chlorine",
                                "avera:healing_hot_spring",
                                "avera:inorganic_mana",
                                "avera:organic_mana",
                                "avera:unstable_mana",
                                "ecera:natural_gas"),
                        Set.of(),
                        Set.of("c:dusts/lapis"));
        ChemicalReactionRecipes.applyDatapack(List.of(rSingle, rDual), standalone);
        assertNull(ChemicalReactionRecipes.byId("mhera:chemical_reaction/hot_spring_coolant"));
        assertNull(
                ChemicalReactionRecipes.byId("mhera:chemical_reaction/natural_gas_unstable_mana"));

        // Re-pruning with allPresent immediately restores both without re-parsing.
        ChemicalReactionRecipes.setPresenceFilter(
                new RecipePresenceFilter() {
                    @Override
                    public boolean isModLoaded(String modId) {
                        return allPresent.isModLoaded(modId);
                    }

                    @Override
                    public boolean itemExists(String itemId) {
                        return true;
                    }

                    @Override
                    public boolean fluidExists(String fluidId) {
                        return allPresent.fluidExists(fluidId);
                    }

                    @Override
                    public boolean itemTagHasEntries(String tagName) {
                        return true;
                    }

                    @Override
                    public boolean fluidTagHasEntries(String tagName) {
                        return true;
                    }
                });
        assertNotNull(ChemicalReactionRecipes.byId("mhera:chemical_reaction/hot_spring_coolant"));
        assertNotNull(
                ChemicalReactionRecipes.byId("mhera:chemical_reaction/natural_gas_unstable_mana"));
    }

    @Test
    void mheraDataRecipesParsePruneAndOverlayWithoutDisturbingBuiltinsOrAddons() {
        var electrolyzer =
                MheraDataRecipes.parseElectrolyzer(
                        "mhera:mhera_recipes/electrolyzer/organic_mana_electrolysis",
                        """
                        {
                          "required_mods": ["avera"],
                          "input_fluid": "avera:organic_mana",
                          "input_mb": 200,
                          "primary_fluid": "avera:inorganic_mana",
                          "primary_mb": 80,
                          "secondary_fluid": "mhera:hydrogen",
                          "secondary_mb": 100,
                          "tertiary_fluid": "mhera:oxygen",
                          "tertiary_mb": 50,
                          "duration": 200,
                          "fe_per_tick": 32
                        }
                        """);
        var fermenter =
                MheraDataRecipes.parseFermenter(
                        "mhera:mhera_recipes/fermenter/organic_mana_fermentation",
                        """
                        {
                          "required_mods": ["avera"],
                          "input_fluid": "avera:organic_mana",
                          "input_mb": 100,
                          "output_fluid": "mhera:biogas",
                          "output_mb": 400,
                          "heat_cost": 1000,
                          "byproduct_item": "mhera:fertilizer",
                          "byproduct_count": 1,
                          "byproduct_interval_cycles": 4
                        }
                        """);
        var spray =
                MheraDataRecipes.parseChemicalSpray(
                        "mhera:mhera_recipes/chemical_spray/unstable_mana",
                        """
                        {
                          "required_mods": ["avera"],
                          "fluid": "avera:unstable_mana",
                          "mb_per_tick": 16,
                          "range": 8.0,
                          "cone_half_angle_deg": 24.0,
                          "physical_damage": 0.0,
                          "magic_damage": 8.5,
                          "cloud_duration_ticks": 40,
                          "cloud_radius": 2.5,
                          "particle_color": "0xB84DFF",
                          "effect_mode": "NONE",
                          "effect_duration_ticks": 0,
                          "effect_amplifier": 0,
                          "suit_damage_multiplier": 0.2,
                          "armor_corrosion_durability": 0
                        }
                        """);
        var blast =
                MheraDataRecipes.parseBlastFurnace(
                        "mhera:mhera_recipes/blast_furnace/iron_ingot_natural_gas_to_steel_ingot",
                        """
                        {
                          "required_mods": ["ecera"],
                          "gas": "ecera:natural_gas",
                          "fluid_per_tick": 1,
                          "input": {"tag": "c:ingots/iron", "count": 1},
                          "outputs": [
                            {"item": "mhera:steel_ingot", "count": 1},
                            {"item": "mhera:slag", "count": 1}
                          ],
                          "duration": 300
                        }
                        """);
        var ampDust =
                MheraDataRecipes.parseUuAmplifier(
                        "mhera:mhera_recipes/uu_amplifier/divine_crystal_dust",
                        """
                        {
                          "required_mods": ["avera"],
                          "item": "avera:divine_crystal_dust",
                          "value": 180000
                        }
                        """);
        var ampSun =
                MheraDataRecipes.parseUuAmplifier(
                        "mhera:mhera_recipes/uu_amplifier/sunnarium",
                        """
                        {
                          "required_mods": ["ecera"],
                          "item": "ecera:sunnarium",
                          "value": 800000
                        }
                        """);

        assertEquals(0xB84DFF, spray.agent().particleColorRgb());
        assertEquals(8.5f, spray.agent().magicDamage(), 1e-6f);
        assertEquals(300, blast.gasAmount());
        assertEquals("#c:ingots/iron", blast.inputItemOrTag());

        // Standalone filter prunes everything cleanly.
        var standalone = filterFor(Set.of("mhera"), Set.of(), Set.of(), Set.of());
        assertTrue(MheraDataRecipes.pruneElectrolyzer(List.of(electrolyzer), standalone).isEmpty());
        assertTrue(MheraDataRecipes.pruneFermenter(List.of(fermenter), standalone).isEmpty());
        assertTrue(MheraDataRecipes.pruneBlastFurnace(List.of(blast), standalone).isEmpty());
        assertTrue(MheraDataRecipes.pruneChemicalSpray(List.of(spray), standalone).isEmpty());
        assertTrue(
                MheraDataRecipes.pruneUuAmplifiers(List.of(ampDust, ampSun), standalone).isEmpty());

        // With mods & registries present, datapack overlays apply cleanly alongside built-ins &
        // addons.
        ThermalProcessRegistry.registerAmplifier("custom:addon_amp", 50_000);
        ThermalProcessRegistry.applyDatapackElectrolyzer(
                MheraDataRecipes.pruneElectrolyzer(
                        List.of(electrolyzer), RecipePresenceFilter.ALLOW_ALL));
        ThermalProcessRegistry.applyDatapackFermenter(
                MheraDataRecipes.pruneFermenter(
                        List.of(fermenter), RecipePresenceFilter.ALLOW_ALL));
        ThermalProcessRegistry.applyDatapackAmplifiers(
                MheraDataRecipes.pruneUuAmplifiers(
                        List.of(ampDust, ampSun), RecipePresenceFilter.ALLOW_ALL));
        PortableSprayRegistry.applyDatapackChemicalAgents(
                MheraDataRecipes.pruneChemicalSpray(
                        List.of(spray), RecipePresenceFilter.ALLOW_ALL));

        assertEquals(6, ThermalProcessRegistry.allElectrolyzerRecipes().size());
        assertNotNull(ThermalProcessRegistry.findElectrolyzer("avera:organic_mana", t -> false));
        assertEquals(2, ThermalProcessRegistry.allFermenterRecipes().size());
        assertNotNull(ThermalProcessRegistry.findFermenter("avera:organic_mana", t -> false));
        assertEquals(180_000, ThermalProcessRegistry.amplifierValue("avera:divine_crystal_dust"));
        assertEquals(800_000, ThermalProcessRegistry.amplifierValue("ecera:sunnarium"));
        assertEquals(50_000, ThermalProcessRegistry.amplifierValue("custom:addon_amp"));
        assertEquals(4, PortableSprayRegistry.allChemicalAgents().size());
        assertNotNull(PortableSprayRegistry.findChemicalAgent("avera:unstable_mana", t -> false));

        // Clearing datapack preserves addon and built-in registrations.
        ThermalProcessRegistry.clearDatapackForTest();
        PortableSprayRegistry.clearDatapackForTest();
        assertEquals(5, ThermalProcessRegistry.allElectrolyzerRecipes().size());
        assertEquals(1, ThermalProcessRegistry.allFermenterRecipes().size());
        assertEquals(0, ThermalProcessRegistry.amplifierValue("avera:divine_crystal_dust"));
        assertEquals(50_000, ThermalProcessRegistry.amplifierValue("custom:addon_amp"));
        assertEquals(3, PortableSprayRegistry.allChemicalAgents().size());
    }

    @Test
    void packagedJarsShipAllCrossModDataJsonAndWikieraSpiWithoutBundlingWikieraClasses()
            throws IOException {
        var targets = List.of(requiredProperty("mhera.targets").split(",", -1));
        var crossChem =
                Map.of(
                        "alkali_mana_slag_leaching", List.of("avera"),
                        "hot_spring_coolant", List.of("avera"),
                        "natural_gas_unstable_mana", List.of("ecera", "avera"),
                        "chloralkali_mana_sunnarium", List.of("ecera", "avera"));
        var blastStems =
                List.of(
                        "iron_ingot_water_gas_to_steel_ingot",
                        "dusts_iron_water_gas_to_steel_ingot",
                        "crushed_iron_water_gas_to_steel_ingot",
                        "iron_ingot_natural_gas_to_steel_ingot",
                        "dusts_iron_natural_gas_to_steel_ingot",
                        "crushed_iron_natural_gas_to_steel_ingot");

        for (String target : targets) {
            boolean forge = target.equals("1.19.2") || target.equals("1.20.1");
            String expectedTagPrefix = forge ? "#forge:" : "#c:";
            Path jarPath = Path.of(requiredProperty("mhera.target." + target + ".jar"));
            try (var jar = new JarFile(jarPath.toFile())) {
                // 1. Cross-mod chemical reactions parse cleanly with exact required_mods & loader
                // tag prefix.
                for (var e : crossChem.entrySet()) {
                    String path = "data/mhera/chemical_reaction/" + e.getKey() + ".json";
                    var parsed =
                            ChemicalReactionRecipes.parseJson(
                                    "mhera:chemical_reaction/" + e.getKey(), readEntry(jar, path));
                    assertEquals(e.getValue(), parsed.requiredMods(), target + ": " + path);
                    for (var in : parsed.itemInputs()) {
                        if (in.isTag()) {
                            assertTrue(
                                    in.idOrTag().startsWith(expectedTagPrefix),
                                    target + ": expected " + expectedTagPrefix + " in " + path);
                        }
                    }
                }

                // 2. Electrolyzer, Fermenter, Chemical Spray, UU Amplifiers (with anti-arbitrage
                // check).
                var elec =
                        MheraDataRecipes.parseElectrolyzer(
                                "mhera:mhera_recipes/electrolyzer/organic_mana_electrolysis",
                                readEntry(
                                        jar,
                                        "data/mhera/mhera_recipes/electrolyzer/organic_mana_electrolysis.json"));
                assertEquals(List.of("avera"), elec.requiredMods(), target);
                assertEquals(3, elec.recipe().outputCount(), target);

                var ferm =
                        MheraDataRecipes.parseFermenter(
                                "mhera:mhera_recipes/fermenter/organic_mana_fermentation",
                                readEntry(
                                        jar,
                                        "data/mhera/mhera_recipes/fermenter/organic_mana_fermentation.json"));
                assertEquals(List.of("avera"), ferm.requiredMods(), target);
                assertEquals(400, ferm.recipe().outputMb(), target);

                var spray =
                        MheraDataRecipes.parseChemicalSpray(
                                "mhera:mhera_recipes/chemical_spray/unstable_mana",
                                readEntry(
                                        jar,
                                        "data/mhera/mhera_recipes/chemical_spray/unstable_mana.json"));
                assertEquals(List.of("avera"), spray.requiredMods(), target);
                assertEquals(0xB84DFF, spray.agent().particleColorRgb(), target);

                var ampDust =
                        MheraDataRecipes.parseUuAmplifier(
                                "mhera:mhera_recipes/uu_amplifier/divine_crystal_dust",
                                readEntry(
                                        jar,
                                        "data/mhera/mhera_recipes/uu_amplifier/divine_crystal_dust.json"));
                assertEquals(180_000, ampDust.value(), target);
                assertTrue(
                        ampDust.value() * 5L < 1_000_000L,
                        "Divine Crystal Dust amplifier must remain strictly below 1M EU UU cost");

                var ampSun =
                        MheraDataRecipes.parseUuAmplifier(
                                "mhera:mhera_recipes/uu_amplifier/sunnarium",
                                readEntry(
                                        jar,
                                        "data/mhera/mhera_recipes/uu_amplifier/sunnarium.json"));
                assertEquals(800_000, ampSun.value(), target);
                assertTrue(
                        ampSun.value() * 5L < 9_000_000L,
                        "Sunnarium amplifier must remain strictly below 9M EU Molecular Transformer cost");

                // 3. Blast furnace clean-gas recipes.
                for (String stem : blastStems) {
                    String path = "data/mhera/mhera_recipes/blast_furnace/" + stem + ".json";
                    var entry =
                            MheraDataRecipes.parseBlastFurnace(
                                    "mhera:mhera_recipes/blast_furnace/" + stem,
                                    readEntry(jar, path));
                    assertEquals(List.of("ecera"), entry.requiredMods(), target + ": " + path);
                    if (entry.inputItemOrTag().startsWith("#")) {
                        assertTrue(
                                entry.inputItemOrTag().startsWith(expectedTagPrefix),
                                target + ": expected " + expectedTagPrefix + " in " + path);
                    }
                }

                // 4. Wikiera SPI registered and compiled without ever bundling com/wikiera/*.
                String spiText =
                        readEntry(jar, "META-INF/services/com.wikiera.core.api.EraRecipeProvider");
                assertTrue(
                        spiText.contains("com.machinera.mhera.compat.wikiera.MheraRecipeProvider"),
                        target);
                assertNotNull(
                        jar.getJarEntry(
                                "com/machinera/mhera/compat/wikiera/MheraRecipeProvider.class"),
                        target);
                var leakedWikiera =
                        jar.stream()
                                .map(JarEntry::getName)
                                .filter(name -> name.startsWith("com/wikiera/"))
                                .toList();
                assertTrue(
                        leakedWikiera.isEmpty(),
                        target
                                + ": must never bundle compileOnly Wikiera classes: "
                                + leakedWikiera);
            }
        }
    }

    @Test
    void uuCatalogDefaultsToBaseItemsUntilTheLoaderProvidesPresence() {
        UuValues.setPresenceFilter(null);
        assertEquals(58, UuValues.allAssemblyRecipes().size());
        assertEquals(84, UuValues.allReplicationRecipes().size());
        assertEquals(10000, UuValues.scanCostMicroliters("mhera:circuit", null));
        assertEquals(0, UuValues.scanCostMicroliters("create:zinc_ingot", tag -> true));
        assertNull(UuValues.assemblyRecipe("twilightforest:liveroot", tag -> true));
    }

    @Test
    void everyOptionalUuRecipeRequiresItsOwnerAndTheCorrectEraAddon() {
        UuValues.setPresenceFilter(RecipePresenceFilter.ALLOW_ALL);
        var recipes = UuValues.allReplicationRecipes();
        var templates = UuValues.allAssemblyRecipes();
        var items = new HashSet<String>();
        var mods = new HashSet<String>();
        for (var recipe : recipes) {
            items.add(recipe.itemId());
            mods.add(recipe.itemId().split(":")[0]);
        }
        items.add("mhera:uu_matter");
        var adventure = Set.of("twilightforest", "aether", "cataclysm", "iceandfire");
        var farming = Set.of("farmersdelight", "kaleidoscope_cookery", "kaleidoscope_tavern");
        assertTrue(mods.containsAll(adventure));
        assertTrue(mods.containsAll(farming));

        // Keep every item registered even when its source mod is absent to test both gates.
        for (String absent : mods) {
            if (absent.equals("minecraft") || absent.equals("mhera")) continue;
            var installed = new HashSet<>(mods);
            installed.remove(absent);
            UuValues.setPresenceFilter(filterFor(installed, Set.of(), items, Set.of()));
            var hidden = new HashSet<>(Set.of(absent));
            if (absent.equals("avera")) hidden.addAll(adventure);
            if (absent.equals("cvera")) hidden.addAll(farming);
            assertEquals(
                    recipes.stream()
                            .filter(r -> !hidden.contains(r.itemId().split(":")[0]))
                            .toList(),
                    UuValues.allReplicationRecipes(),
                    absent);
            assertEquals(
                    templates.stream()
                            .filter(r -> !hidden.contains(r.templateId().split(":")[0]))
                            .toList(),
                    UuValues.allAssemblyRecipes(),
                    absent);
            for (var recipe : recipes) {
                String id = recipe.itemId();
                if (!hidden.contains(id.split(":")[0])) continue;
                assertEquals(0, UuValues.scanCostMicroliters(id, tag -> true), id);
                assertNull(UuValues.assemblyRecipe(id, tag -> true), id);
            }
        }
        UuValues.setPresenceFilter(filterFor(mods, Set.of(), items, Set.of()));
        assertEquals(recipes, UuValues.allReplicationRecipes());
        assertEquals(templates, UuValues.allAssemblyRecipes());
    }

    @Test
    void uuOverridesAndFallbackTagsCannotRestoreDisabledInputsOrOutputs() {
        String rice = "farmersdelight:rice";
        String root = "twilightforest:liveroot";
        String log = "twilightforest:twilight_oak_log";
        String vanilla = "minecraft:stone";
        var items = Set.of(rice, root, log, vanilla);
        UuValues.setPresenceFilter(
                filterFor(Set.of("farmersdelight", "twilightforest"), Set.of(), items, Set.of()));
        UuValues.registerAssemblyRecipe(vanilla, 1, rice, 10);
        UuValues.registerAssemblyRecipe(root, 1, vanilla, 10);
        UuValues.registerScanCost(rice, 99);
        UuValues.registerTagScanCost("c:gems/test", 12);
        UuValues.registerTagAssembly("c:gems/test", 1, 3);
        assertEquals(0, UuValues.scanCostMicroliters(rice, "c:gems/test"::equals));
        assertEquals(0, UuValues.scanCostMicroliters(log, "minecraft:logs"::equals));
        assertNull(UuValues.assemblyRecipe(log, "minecraft:logs"::equals));
        assertNull(UuValues.assemblyRecipe(root, "c:gems/test"::equals));
        assertEquals(vanilla, UuValues.assemblyRecipe(vanilla, null).outputId());
        assertEquals(
                List.of(UuValues.assemblyRecipe(vanilla, null)), UuValues.allAssemblyRecipes());
        assertEquals(1, UuValues.allReplicationRecipes().size());

        UuValues.setPresenceFilter(
                filterFor(
                        Set.of("farmersdelight", "twilightforest", "cvera", "avera"),
                        Set.of(),
                        items,
                        Set.of()));
        assertEquals(99, UuValues.scanCostMicroliters(rice, null));
        assertEquals(rice, UuValues.assemblyRecipe(vanilla, null).outputId());
        assertEquals(8, UuValues.assemblyRecipe(log, "minecraft:logs"::equals).outputCount());
        assertEquals(50, UuValues.scanCostMicroliters(log, "minecraft:logs"::equals));
        assertNull(UuValues.assemblyRecipe("farmersdelight:onion", tag -> true));
        assertEquals(0, UuValues.scanCostMicroliters("twilightforest:steeleaf_ingot", tag -> true));
    }

    @Test
    void optionalUuPricesFollowRegisteredItemsAcrossReloadAndPreserveAddonOverrides() {
        var partial =
                filterFor(
                        Set.of("mhera", "create"),
                        Set.of(),
                        Set.of("mhera:circuit", "create:zinc_ingot"),
                        Set.of());
        UuValues.setPresenceFilter(partial);
        assertEquals(1, UuValues.allAssemblyRecipes().size());
        assertEquals(2, UuValues.allReplicationRecipes().size());
        assertEquals(4, UuValues.assemblyRecipe("create:zinc_ingot", null).outputCount());
        assertNull(UuValues.assemblyRecipe("create:andesite_alloy", null));
        assertEquals(0, UuValues.scanCostMicroliters("ae2:fluix_crystal", null));
        UuValues.registerScanCost("mhera:circuit", 13_000);
        UuValues.registerAssemblyRecipe("create:zinc_ingot", 3, "create:zinc_ingot", 5);
        UuValues.setPresenceFilter(RecipePresenceFilter.ALLOW_ALL);
        assertEquals(6000, UuValues.scanCostMicroliters("ae2:fluix_crystal", null));
        assertEquals(13000, UuValues.scanCostMicroliters("mhera:circuit", null));
        assertTrue(
                UuValues.allReplicationRecipes()
                        .contains(new UuValues.ReplicationRecipe("mhera:circuit", 13000, 13, 1)));
        assertEquals(5, UuValues.assemblyRecipe("create:zinc_ingot", null).outputCount());
    }

    private static RecipePresenceFilter filterFor(
            Set<String> mods, Set<String> fluids, Set<String> items, Set<String> itemTags) {
        return new RecipePresenceFilter() {
            @Override
            public boolean isModLoaded(String modId) {
                return mods.contains(modId);
            }

            @Override
            public boolean itemExists(String itemId) {
                return items.contains(itemId);
            }

            @Override
            public boolean fluidExists(String fluidId) {
                return fluids.contains(fluidId);
            }

            @Override
            public boolean itemTagHasEntries(String tagName) {
                return itemTags.contains(tagName);
            }

            @Override
            public boolean fluidTagHasEntries(String tagName) {
                return false;
            }
        };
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
