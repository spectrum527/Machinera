package com.machinera.mhera.content;

import static org.junit.jupiter.api.Assertions.*;

import com.machinera.mhera.content.FluidSpreaderLogic.Status;
import com.machinera.mhera.content.PortableSprayRegistry.ChemicalSprayAgent;
import com.machinera.mhera.content.PortableSprayRegistry.SprayEffectMode;
import com.machinera.mhera.content.PortableSprayRegistry.SprayMedium;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.jar.JarFile;
import org.junit.jupiter.api.Test;

/**
 * Unit and five-target packaging tests for the Fluid Spreader ({@code mhera:fluid_spreader}) and
 * shared chemical spray agent phase/damage rules.
 */
class FluidSpreaderTest {
    @Test
    void gasAndAtomizationModesMatchPhasesAndConsumptionRates() {
        var chlorine = PortableSprayRegistry.findChemicalAgent("mhera:chlorine", tag -> false);
        var naoh = PortableSprayRegistry.findChemicalAgent("mhera:sodium_hydroxide", tag -> false);
        assertNotNull(chlorine);
        assertNotNull(naoh);

        assertEquals(4, FluidSpreaderLogic.energyPerTick(FluidSpreaderLogic.MODE_GAS));
        assertEquals(8, FluidSpreaderLogic.energyPerTick(FluidSpreaderLogic.MODE_ATOMIZE));

        // Roughly 1/4 of Chemical Sprayer's per-tick consumption.
        assertEquals(2, FluidSpreaderLogic.fluidMbPerTick(chlorine));
        assertEquals(3, FluidSpreaderLogic.fluidMbPerTick(naoh));
        assertEquals(0, FluidSpreaderLogic.fluidMbPerTick(null));

        // Explicit GAS and LIQUID phase matching.
        assertTrue(
                FluidSpreaderLogic.matchesMode(FluidSpreaderLogic.MODE_GAS, chlorine, () -> false));
        assertFalse(
                FluidSpreaderLogic.matchesMode(
                        FluidSpreaderLogic.MODE_ATOMIZE, chlorine, () -> true));
        assertFalse(FluidSpreaderLogic.matchesMode(FluidSpreaderLogic.MODE_GAS, naoh, () -> true));
        assertTrue(
                FluidSpreaderLogic.matchesMode(FluidSpreaderLogic.MODE_ATOMIZE, naoh, () -> false));

        // Backward-compatible 14-arg and 15-arg constructors default to AUTO and use runtime hint.
        var auto14 =
                new ChemicalSprayAgent(
                        "addon:auto14",
                        "addon:mist",
                        2,
                        6.0,
                        20.0,
                        1.0f,
                        2.0f,
                        40,
                        2.5,
                        0x80FF80,
                        SprayEffectMode.NONE,
                        0,
                        0,
                        0.0f);
        assertEquals(SprayMedium.AUTO, auto14.medium());
        assertEquals(1, FluidSpreaderLogic.fluidMbPerTick(auto14));
        assertTrue(FluidSpreaderLogic.matchesMode(FluidSpreaderLogic.MODE_GAS, auto14, () -> true));
        assertFalse(
                FluidSpreaderLogic.matchesMode(FluidSpreaderLogic.MODE_GAS, auto14, () -> false));
        assertTrue(
                FluidSpreaderLogic.matchesMode(
                        FluidSpreaderLogic.MODE_ATOMIZE, auto14, () -> false));

        var auto15 =
                new ChemicalSprayAgent(
                        "addon:auto15",
                        "addon:acid",
                        16,
                        8.0,
                        24.0,
                        0.0f,
                        5.0f,
                        40,
                        2.5,
                        0xB84DFF,
                        SprayEffectMode.NONE,
                        0,
                        0,
                        0.2f,
                        0);
        assertEquals(SprayMedium.AUTO, auto15.medium());
        assertEquals(4, FluidSpreaderLogic.fluidMbPerTick(auto15));
    }

    @Test
    void redstoneGatingCloudGeometryAndStatusPriorityBehaveDeterministically() {
        // Default: runs without redstone, pauses on signal.
        assertFalse(FluidSpreaderLogic.isPausedByRedstone(false, false));
        assertTrue(FluidSpreaderLogic.isPausedByRedstone(true, false));
        // Inverted: pauses without redstone, runs on signal.
        assertTrue(FluidSpreaderLogic.isPausedByRedstone(false, true));
        assertFalse(FluidSpreaderLogic.isPausedByRedstone(true, true));

        // Cloud distance clamping and wall pullback.
        assertEquals(0.0, FluidSpreaderLogic.cloudDistance(0.2, true), 1e-6);
        assertEquals(0.0, FluidSpreaderLogic.cloudDistance(Double.NaN, false), 1e-6);
        assertEquals(2.8, FluidSpreaderLogic.cloudDistance(6.5, false), 1e-6);
        assertEquals(1.6, FluidSpreaderLogic.cloudDistance(2.0, true), 1e-6);
        assertEquals(0.25, FluidSpreaderLogic.cloudDistance(0.5, true), 1e-6);

        // Status priority order.
        assertEquals(
                Status.REDSTONE_PAUSED,
                FluidSpreaderLogic.evaluateStatus(true, false, 0, 2, false, 0, 4, 0.0));
        assertEquals(
                Status.EMPTY,
                FluidSpreaderLogic.evaluateStatus(false, false, 0, 2, false, 0, 4, 0.0));
        assertEquals(
                Status.MODE_MISMATCH,
                FluidSpreaderLogic.evaluateStatus(false, true, 1000, 2, false, 0, 4, 0.0));
        assertEquals(
                Status.EMPTY,
                FluidSpreaderLogic.evaluateStatus(false, true, 1, 2, true, 100, 4, 6.5));
        assertEquals(
                Status.LOW_POWER,
                FluidSpreaderLogic.evaluateStatus(false, true, 1000, 2, true, 3.0, 4, 6.5));
        assertEquals(
                Status.NOZZLE_BLOCKED,
                FluidSpreaderLogic.evaluateStatus(false, true, 1000, 2, true, 100, 4, 0.2));
        assertEquals(
                Status.RUNNING,
                FluidSpreaderLogic.evaluateStatus(false, true, 1000, 2, true, 100, 4, 6.5));

        for (var status : Status.values()) {
            assertEquals(status, Status.byCode(status.code()));
        }
        assertEquals(Status.IDLE, Status.byCode(999));
    }

    @Test
    void dataRecipeParserHandlesSprayMediumAndCatalogRegistration() {
        var parsedGas =
                MheraDataRecipes.parseChemicalSpray(
                        "addon:test_gas",
                        """
                        {
                          "fluid": "addon:poison_gas",
                          "mb_per_tick": 12,
                          "range": 7.5,
                          "magic_damage": 6.0,
                          "medium": "gas"
                        }
                        """);
        assertEquals(SprayMedium.GAS, parsedGas.agent().medium());

        var parsedDefault =
                MheraDataRecipes.parseChemicalSpray(
                        "addon:test_default",
                        """
                        {
                          "fluid": "addon:mystery_fluid",
                          "mb_per_tick": 10,
                          "range": 7.0,
                          "magic_damage": 5.0
                        }
                        """);
        assertEquals(SprayMedium.AUTO, parsedDefault.agent().medium());

        assertThrows(
                IllegalArgumentException.class,
                () ->
                        MheraDataRecipes.parseChemicalSpray(
                                "addon:bad_medium",
                                """
                                {
                                  "fluid": "addon:x",
                                  "mb_per_tick": 10,
                                  "range": 7.0,
                                  "medium": "plasma"
                                }
                                """));

        assertEquals(CreativeCategory.MACHINES, CreativeCategory.forItem("fluid_spreader"));
        var tooltip = ElectricalTooltipCatalog.lookup("mhera:fluid_spreader");
        assertNotNull(tooltip);
        assertEquals(ElectricalTooltipCatalog.KEY_MACHINE, tooltip.translationKey());
        assertArrayEquals(new String[] {"1", "32"}, tooltip.args());
    }

    @Test
    void packagedJarsContainFluidSpreaderAssetsRecipesWikiAndBuffedUnstableMana()
            throws IOException {
        var targets = List.of(requiredProperty("mhera.targets").split(",", -1));
        for (String target : targets) {
            boolean forge = target.equals("1.19.2") || target.equals("1.20.1");
            String recipeDir = forge ? "data/mhera/recipes/" : "data/mhera/recipe/";
            String lootDir = forge ? "data/mhera/loot_tables/" : "data/mhera/loot_table/";
            String tagDir = forge ? "data/minecraft/tags/blocks/" : "data/minecraft/tags/block/";
            Path jarPath = Path.of(requiredProperty("mhera.target." + target + ".jar"));
            try (var jar = new JarFile(jarPath.toFile())) {
                // Six-direction blockstate with active states + block/item models + loot table.
                String blockstate = readEntry(jar, "assets/mhera/blockstates/fluid_spreader.json");
                assertTrue(blockstate.contains("\"facing=up,active=false\""), target);
                assertTrue(blockstate.contains("\"facing=down,active=true\""), target);
                assertNotNull(
                        jar.getJarEntry("assets/mhera/models/block/fluid_spreader.json"), target);
                assertNotNull(
                        jar.getJarEntry("assets/mhera/models/block/fluid_spreader_active.json"),
                        target);
                assertNotNull(
                        jar.getJarEntry("assets/mhera/models/item/fluid_spreader.json"), target);
                if (!forge && !target.equals("1.21.1")) {
                    assertNotNull(
                            jar.getJarEntry("assets/mhera/items/fluid_spreader.json"), target);
                }
                assertNotNull(jar.getJarEntry(lootDir + "blocks/fluid_spreader.json"), target);

                // Crafting recipe, pickaxe mineable tag & relocation_not_supported tag.
                String craft = readEntry(jar, recipeDir + "world/fluid_spreader.json");
                assertTrue(craft.contains("\"mhera:fluid_spreader\""), target);
                String pickaxeTag = readEntry(jar, tagDir + "mineable/pickaxe.json");
                assertTrue(pickaxeTag.contains("\"mhera:fluid_spreader\""), target);
                String relocTagPath =
                        forge
                                ? "data/forge/tags/blocks/relocation_not_supported.json"
                                : "data/c/tags/block/relocation_not_supported.json";
                String relocTag = readEntry(jar, relocTagPath);
                assertTrue(relocTag.contains("\"mhera:fluid_spreader\""), target);

                // Buffed Unstable Mana datapack chemical spray agent with explicit LIQUID medium.
                String manaSpray =
                        readEntry(
                                jar, "data/mhera/mhera_recipes/chemical_spray/unstable_mana.json");
                var parsed = MheraDataRecipes.parseChemicalSpray("mhera:unstable_mana", manaSpray);
                assertEquals(10.5f, parsed.agent().magicDamage(), 1e-6f, target);
                assertEquals(SprayMedium.LIQUID, parsed.agent().medium(), target);
                assertEquals(4, FluidSpreaderLogic.fluidMbPerTick(parsed.agent()), target);

                // Original textures & GUI layout.
                for (String tex :
                        List.of(
                                "assets/mhera/textures/blocks/machine/fluid/fluid_spreader_front.png",
                                "assets/mhera/textures/blocks/machine/fluid/fluid_spreader_front_active.png",
                                "assets/mhera/textures/blocks/machine/fluid/fluid_spreader_back.png",
                                "assets/mhera/textures/blocks/machine/fluid/fluid_spreader_sides.png",
                                "assets/mhera/textures/blocks/machine/fluid/fluid_spreader_sides_active.png",
                                "assets/mhera/textures/blocks/machine/fluid/fluid_spreader_bottomtop.png",
                                "assets/mhera/textures/gui/guifluidspreader.png")) {
                    assertNotNull(jar.getJarEntry(tex), target + ": missing " + tex);
                }
                String layouts = readEntry(jar, "assets/mhera/gui/workshop-layouts.json");
                assertTrue(layouts.contains("\"fluid_spreader\""), target);

                // Bilingual lang keys & symmetric Wikiera entries.
                for (String lang : Set.of("en_us", "zh_cn")) {
                    String text = readEntry(jar, "assets/mhera/lang/" + lang + ".json");
                    assertTrue(text.contains("\"block.mhera.fluid_spreader\""), target + lang);
                    assertTrue(text.contains("\"item.mhera.fluid_spreader\""), target + lang);
                    assertTrue(
                            text.contains("\"gui.mhera.workshop.fluid_spreader.0\""),
                            target + lang);
                    assertTrue(
                            text.contains("\"gui.mhera.workshop.fluid_spreader.1\""),
                            target + lang);
                    assertTrue(
                            text.contains("\"jei.mhera.category.chemical_spray\""), target + lang);
                    assertTrue(
                            text.contains("\"emi.category.mhera.chemical_spray\""), target + lang);
                    String wiki =
                            readEntry(
                                    jar,
                                    "assets/mhera/era_wiki/entries/"
                                            + lang
                                            + "/fluid_spreader.json");
                    assertTrue(wiki.contains("\"id\": \"fluid_spreader\""), target + lang);
                    assertTrue(wiki.contains("\"id\": \"overview\""), target + lang);
                    assertTrue(wiki.contains("\"id\": \"modes_agents\""), target + lang);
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
