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
    void builtinCatalogContainsAllTwentyOneRecipesWithExactWaterLavaRatios() {
        var all = ChemicalReactionRecipes.builtin();
        assertEquals(21, all.size(), "Expected 21 built-in chemical reaction recipes");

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

        // Upgrade-gated high-slot recipes
        var cracking =
                ChemicalReactionRecipes.byId("mhera:chemical_reaction/catalytic_biogas_cracking");
        assertNotNull(cracking);
        assertTrue(cracking.requiresFluidExpansion());
        assertFalse(cracking.requiresItemTray());

        var leaching = ChemicalReactionRecipes.byId("mhera:chemical_reaction/slag_leaching");
        assertNotNull(leaching);
        assertFalse(leaching.requiresFluidExpansion());
        assertTrue(leaching.requiresItemTray());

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
        assertEquals(4, brineFromSalt.energyPerTick());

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
        assertEquals(8, brineFromBlock.energyPerTick());
    }

    @Test
    void datapackJsonParsingOverridesAndRestoresCatalog() {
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
                  "energy_per_tick": 12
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
            assertEquals(22, ChemicalReactionRecipes.all().size());
            assertNotNull(ChemicalReactionRecipes.byId("pack:custom_coal_wash"));

            var addon =
                    ChemicalReactionRecipes.parseJson(
                            "ecera:chemical_reaction/addon_test", customJson);
            ChemicalReactionRecipes.registerAddon(addon);
            assertEquals(23, ChemicalReactionRecipes.all().size());
            assertNotNull(ChemicalReactionRecipes.byId("ecera:chemical_reaction/addon_test"));
        } finally {
            ChemicalReactionRecipes.clearAddons();
            ChemicalReactionRecipes.resetToBuiltin();
        }
        assertEquals(21, ChemicalReactionRecipes.all().size());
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

        // Catalytic Biogas Cracking needs 3 input fluids & 3 output fluids -> blocked at 2, ready
        // at 3
        var cracking =
                ChemicalReactionRecipes.byId("mhera:chemical_reaction/catalytic_biogas_cracking");
        var threeFluids =
                List.of(
                        new TankView("mhera:biomass", 1000, 8000),
                        new TankView("mhera:steam", 1000, 8000),
                        new TankView("mhera:oxygen", 1000, 8000));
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
                        "assets/mhera/textures/blocks/machine/processing/basic/chemical_reaction_pool_bottom.png",
                        "assets/mhera/textures/blocks/machine/processing/basic/chemical_reaction_pool_side.png",
                        "assets/mhera/textures/items/upgrade/fluid_tank_expansion.png",
                        "assets/mhera/textures/items/upgrade/item_tray.png",
                        "assets/mhera/textures/items/upgrade/rapid_reaction.png",
                        "assets/mhera/textures/items/upgrade/magnetic_stirring.png");
        var craftingRecipes =
                List.of(
                        "chemical_reaction_pool.json",
                        "fluid_tank_expansion_upgrade.json",
                        "item_tray_upgrade.json",
                        "rapid_reaction_upgrade.json",
                        "magnetic_stirring_upgrade.json");
        var classes =
                List.of(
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
                        jar.getJarEntry("assets/mhera/models/item/chemical_reaction_pool.json"),
                        target);
                assertNotNull(
                        jar.getJarEntry(lootDir + "blocks/chemical_reaction_pool.json"), target);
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
                        assertEquals(16, img.getHeight(), target + ": " + tex);
                    }
                }
                var guiEntry = jar.getJarEntry("assets/mhera/textures/gui/guichemicalpool.png");
                assertNotNull(guiEntry, target + ": missing guichemicalpool.png");
                try (var stream = jar.getInputStream(guiEntry)) {
                    var img = ImageIO.read(stream);
                    assertNotNull(img, target + ": unreadable guichemicalpool.png");
                    assertEquals(256, img.getWidth(), target + ": guichemicalpool.png width");
                    assertEquals(256, img.getHeight(), target + ": guichemicalpool.png height");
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
                    assertEquals(
                            recipe.fluidOutputs(), parsed.fluidOutputs(), target + ": " + stem);
                    assertEquals(recipe.itemOutputs(), parsed.itemOutputs(), target + ": " + stem);
                    assertEquals(recipe.duration(), parsed.duration(), target + ": " + stem);
                    assertEquals(
                            recipe.energyPerTick(), parsed.energyPerTick(), target + ": " + stem);
                }
                assertNotNull(
                        jar.getJarEntry(
                                "assets/mhera/era_wiki/entries/zh_cn/chemical_reaction_pool.json"),
                        target);
                assertNotNull(
                        jar.getJarEntry(
                                "assets/mhera/era_wiki/entries/en_us/chemical_reaction_pool.json"),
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
                            text.contains("\"jei.mhera.category.chemical_reaction_pool\""),
                            target + " " + lang);
                    assertTrue(
                            text.contains("\"emi.category.mhera.chemical_reaction_pool\""),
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
