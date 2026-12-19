package com.machinera.mhera.content;

import static org.junit.jupiter.api.Assertions.*;

import com.machinera.mhera.compat.MheraRecipeViewerApi;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.jar.JarFile;
import org.junit.jupiter.api.Test;

/**
 * Unit and five-target packaging tests for the Fluid Recycler ({@code mhera:fluid_recycler}):
 * Recycler-matched power draw and expected 1,440 FE per Scrap, 1,000 mB/t base destruction,
 * overclocker throughput scaling, proportional FE with brownout, output backpressure, exact 360,000
 * mB Scrap emission, and cross-version JAR assets/data/wiki symmetry.
 */
class FluidRecyclerTest {
    private static ProcessingUpgrades.Stats baseStats(ProcessingUpgrades upgrades) {
        int reserve =
                FluidRecyclerLogic.BASE_ENERGY_CAPACITY
                        - FluidRecyclerLogic.BASE_CYCLE_TICKS
                                * FluidRecyclerLogic.BASE_ENERGY_PER_TICK;
        return upgrades.stats(
                FluidRecyclerLogic.BASE_CYCLE_TICKS,
                FluidRecyclerLogic.BASE_ENERGY_PER_TICK,
                reserve,
                FluidRecyclerLogic.BASE_ENERGY_TIER);
    }

    @Test
    void baseSpecsAndCycleMatchRecyclerExpectedFeAndEmitOneScrap() {
        var none = ProcessingUpgrades.NONE;
        var stats = baseStats(none);
        assertTrue(stats.operable());
        assertEquals("mhera:scrap", FluidRecyclerLogic.OUTPUT_ITEM_ID);
        assertEquals(360_000, FluidRecyclerLogic.FLUID_PER_SCRAP_MB);
        assertEquals(360, FluidRecyclerLogic.BASE_CYCLE_TICKS);
        assertEquals(4, stats.energyPerTick());
        assertEquals(1_440, stats.capacity());
        assertEquals(1, stats.tier());
        assertEquals(4096L, none.inputLimit(FluidRecyclerLogic.BASE_ENERGY_PER_TICK));
        assertEquals(1_000, FluidRecyclerLogic.maxDestroyPerTickMb(none, stats));

        int destroyed = 0;
        int totalDestroyed = 0;
        int totalEnergy = 0;
        int scrap = 0;
        for (int tick = 0; tick < 360; tick++) {
            var outcome = FluidRecyclerLogic.tick(32_000, 1_440.0, destroyed, 64, none, stats);
            assertTrue(outcome.active());
            assertEquals(1_000, outcome.destroyedMb());
            assertEquals(4, outcome.energySpent());
            totalDestroyed += outcome.destroyedMb();
            totalEnergy += outcome.energySpent();
            scrap += outcome.scrapProduced();
            destroyed = outcome.nextDestroyedFluidMb();
        }
        assertEquals(360_000, totalDestroyed);
        assertEquals(1_440, totalEnergy);
        assertEquals(1, scrap);
        assertEquals(0, destroyed);
    }

    @Test
    void partialFluidCarryOverProportionalFeAndBrownoutAreExact() {
        var none = ProcessingUpgrades.NONE;
        var stats = baseStats(none);

        // Partial fluid below 1,000 mB/t consumes available fluid and pays proportional FE.
        var half = FluidRecyclerLogic.tick(500, 1_440.0, 359_700, 64, none, stats);
        assertTrue(half.active());
        assertEquals(500, half.destroyedMb());
        assertEquals(2, half.energySpent());
        assertEquals(1, half.scrapProduced());
        assertEquals(200, half.nextDestroyedFluidMb());

        // Tiny trickle still pays at least 1 FE (no free-fluid exploit).
        var trickle = FluidRecyclerLogic.tick(10, 1_440.0, 0, 64, none, stats);
        assertTrue(trickle.active());
        assertEquals(10, trickle.destroyedMb());
        assertEquals(1, trickle.energySpent());
        assertEquals(0, trickle.scrapProduced());
        assertEquals(10, trickle.nextDestroyedFluidMb());

        // Brownout scales destruction down to what stored FE can pay for.
        var brownout = FluidRecyclerLogic.tick(1_000, 2.0, 0, 64, none, stats);
        assertTrue(brownout.active());
        assertEquals(500, brownout.destroyedMb());
        assertEquals(2, brownout.energySpent());
        assertEquals(500, brownout.nextDestroyedFluidMb());

        // Below 1 FE stalls cleanly with zero fluid or FE spent.
        var starved = FluidRecyclerLogic.tick(1_000, 0.9, 12_345, 64, none, stats);
        assertFalse(starved.active());
        assertEquals(0, starved.destroyedMb());
        assertEquals(0, starved.energySpent());
        assertEquals(12_345, starved.nextDestroyedFluidMb());
    }

    @Test
    void outputBackpressureStopsWithoutWastingFluidOrPower() {
        var none = ProcessingUpgrades.NONE;
        var stats = baseStats(none);

        // Full output slot pauses cleanly and preserves accumulated progress.
        var blocked = FluidRecyclerLogic.tick(5_000, 1_440.0, 359_500, 0, none, stats);
        assertFalse(blocked.active());
        assertEquals(0, blocked.destroyedMb());
        assertEquals(0, blocked.energySpent());
        assertEquals(0, blocked.scrapProduced());
        assertEquals(359_500, blocked.nextDestroyedFluidMb());

        // Last remaining Scrap slot caps destruction so excess fluid stays in tank.
        var lastScrap = FluidRecyclerLogic.tick(5_000, 1_440.0, 359_500, 1, none, stats);
        assertTrue(lastScrap.active());
        assertEquals(500, lastScrap.destroyedMb());
        assertEquals(2, lastScrap.energySpent());
        assertEquals(1, lastScrap.scrapProduced());
        assertEquals(0, lastScrap.nextDestroyedFluidMb());
    }

    @Test
    void overclockersIoAndStorageUpgradesScaleAndClampSafely() {
        var oc1 = new ProcessingUpgrades(1, 0, 0);
        var s1 = baseStats(oc1);
        assertEquals(6, s1.energyPerTick());
        assertEquals(1_429, FluidRecyclerLogic.maxDestroyPerTickMb(oc1, s1));

        var oc2 = new ProcessingUpgrades(2, 0, 0);
        var s2 = baseStats(oc2);
        assertEquals(10, s2.energyPerTick());
        assertEquals(2_041, FluidRecyclerLogic.maxDestroyPerTickMb(oc2, s2));

        var oc4 = new ProcessingUpgrades(4, 0, 0);
        var s4 = baseStats(oc4);
        assertEquals(4_165, FluidRecyclerLogic.maxDestroyPerTickMb(oc4, s4));

        var oc8 = new ProcessingUpgrades(8, 0, 0);
        var s8 = baseStats(oc8);
        assertEquals(17_347, FluidRecyclerLogic.maxDestroyPerTickMb(oc8, s8));

        // High overclocker count caps per-tick rate at internal tank capacity (32,000 mB/t).
        var oc12 = new ProcessingUpgrades(12, 0, 2);
        var s12 = baseStats(oc12);
        assertTrue(s12.operable());
        assertEquals(
                FluidRecyclerLogic.TANK_CAPACITY_MB,
                FluidRecyclerLogic.maxDestroyPerTickMb(oc12, s12));
        var burst = FluidRecyclerLogic.tick(32_000, s12.capacity(), 340_000, 64, oc12, s12);
        assertTrue(burst.active());
        assertEquals(32_000, burst.destroyedMb());
        assertEquals(s12.energyPerTick(), burst.energySpent());
        assertEquals(1, burst.scrapProduced());
        assertEquals(12_000, burst.nextDestroyedFluidMb());

        // Extreme overclockers (> 92) become inoperable and stall safely.
        var excessive = new ProcessingUpgrades(95, 0, 0);
        var sExcessive = baseStats(excessive);
        assertFalse(sExcessive.operable());
        var stalled =
                FluidRecyclerLogic.tick(32_000, 1_000_000.0, 5_000, 64, excessive, sExcessive);
        assertFalse(stalled.active());
        assertEquals(5_000, stalled.nextDestroyedFluidMb());

        // I/O upgrades multiply input throughput by 4^T up to 4 upgrades; storage adds 40k FE each.
        var io4 = new ProcessingUpgrades(0, 4, 2);
        assertEquals(4096L * 256L, io4.inputLimit(FluidRecyclerLogic.BASE_ENERGY_PER_TICK));
        assertEquals(1_440 + 80_000, baseStats(io4).capacity());

        // NBT load clamping rejects negative and oversized values.
        assertEquals(0, FluidRecyclerLogic.clampDestroyedFluidMb(-500));
        assertEquals(0, FluidRecyclerLogic.clampDestroyedFluidMb(0));
        assertEquals(359_999, FluidRecyclerLogic.clampDestroyedFluidMb(359_999));
        assertEquals(359_999, FluidRecyclerLogic.clampDestroyedFluidMb(400_000));
    }

    @Test
    void creativeCategoryTooltipAndViewerCatalystApiIncludeFluidRecycler() {
        assertEquals(CreativeCategory.MACHINES, CreativeCategory.forItem("fluid_recycler"));
        var tooltip = ElectricalTooltipCatalog.lookup("mhera:fluid_recycler");
        assertNotNull(tooltip);
        assertEquals(ElectricalTooltipCatalog.KEY_MACHINE, tooltip.translationKey());
        assertArrayEquals(new String[] {"4096"}, tooltip.args());

        MheraRecipeViewerApi.clearForTest();
        try {
            MheraRecipeViewerApi.registerCatalyst(
                    "fluid_recycler", "ecera:giant_fluid_recycler_unit");
            assertEquals(
                    List.of("ecera:giant_fluid_recycler_unit"),
                    MheraRecipeViewerApi.catalystsFor("fluid_recycler"));
        } finally {
            MheraRecipeViewerApi.clearForTest();
        }
    }

    @Test
    void packagedJarsContainFluidRecyclerAssetsRecipesTagsLayoutLangAndWiki() throws IOException {
        var targets = List.of(requiredProperty("mhera.targets").split(",", -1));
        for (String target : targets) {
            boolean forge = target.equals("1.19.2") || target.equals("1.20.1");
            String recipeDir = forge ? "data/mhera/recipes/" : "data/mhera/recipe/";
            String lootDir = forge ? "data/mhera/loot_tables/" : "data/mhera/loot_table/";
            String tagDir = forge ? "data/minecraft/tags/blocks/" : "data/minecraft/tags/block/";
            Path jarPath = Path.of(requiredProperty("mhera.target." + target + ".jar"));
            try (var jar = new JarFile(jarPath.toFile())) {
                String blockstate = readEntry(jar, "assets/mhera/blockstates/fluid_recycler.json");
                assertTrue(blockstate.contains("\"facing=north,active=false\""), target);
                assertTrue(blockstate.contains("\"facing=east,active=true\""), target);
                assertFalse(blockstate.contains("\"facing=up"), target);
                assertNotNull(
                        jar.getJarEntry("assets/mhera/models/block/fluid_recycler.json"), target);
                assertNotNull(
                        jar.getJarEntry("assets/mhera/models/block/fluid_recycler_active.json"),
                        target);
                assertNotNull(
                        jar.getJarEntry("assets/mhera/models/item/fluid_recycler.json"), target);
                if (!forge && !target.equals("1.21.1")) {
                    assertNotNull(
                            jar.getJarEntry("assets/mhera/items/fluid_recycler.json"), target);
                }
                assertNotNull(jar.getJarEntry(lootDir + "blocks/fluid_recycler.json"), target);

                String craft = readEntry(jar, recipeDir + "world/fluid_recycler.json");
                assertTrue(craft.contains("\"mhera:fluid_recycler\""), target);
                assertTrue(craft.contains("\"mhera:recycler\""), target);
                String pickaxeTag = readEntry(jar, tagDir + "mineable/pickaxe.json");
                assertTrue(pickaxeTag.contains("\"mhera:fluid_recycler\""), target);
                String relocTagPath =
                        forge
                                ? "data/forge/tags/blocks/relocation_not_supported.json"
                                : "data/c/tags/block/relocation_not_supported.json";
                String relocTag = readEntry(jar, relocTagPath);
                assertTrue(relocTag.contains("\"mhera:fluid_recycler\""), target);

                for (String tex :
                        List.of(
                                "assets/mhera/textures/blocks/machine/fluid/fluid_recycler_bottom.png",
                                "assets/mhera/textures/blocks/machine/fluid/fluid_recycler_back.png",
                                "assets/mhera/textures/blocks/machine/fluid/fluid_recycler_top.png",
                                "assets/mhera/textures/blocks/machine/fluid/fluid_recycler_top_active.png",
                                "assets/mhera/textures/blocks/machine/fluid/fluid_recycler_top_active.png.mcmeta",
                                "assets/mhera/textures/blocks/machine/fluid/fluid_recycler_front.png",
                                "assets/mhera/textures/blocks/machine/fluid/fluid_recycler_front_active.png",
                                "assets/mhera/textures/blocks/machine/fluid/fluid_recycler_front_active.png.mcmeta",
                                "assets/mhera/textures/blocks/machine/fluid/fluid_recycler_leftright.png",
                                "assets/mhera/textures/blocks/machine/fluid/fluid_recycler_leftright_active.png",
                                "assets/mhera/textures/blocks/machine/fluid/fluid_recycler_leftright_active.png.mcmeta",
                                "assets/mhera/textures/gui/guifluidrecycler.png")) {
                    assertNotNull(jar.getJarEntry(tex), target + ": missing " + tex);
                }

                String layouts = readEntry(jar, "assets/mhera/gui/workshop-layouts.json");
                assertTrue(layouts.contains("\"fluid_recycler\""), target);
                assertTrue(layouts.contains("\"guifluidrecycler\""), target);

                for (String lang : Set.of("en_us", "zh_cn")) {
                    String text = readEntry(jar, "assets/mhera/lang/" + lang + ".json");
                    assertTrue(text.contains("\"block.mhera.fluid_recycler\""), target + lang);
                    assertTrue(text.contains("\"item.mhera.fluid_recycler\""), target + lang);
                    assertTrue(
                            text.contains("\"gui.mhera.workshop.fluid_recycler_progress\""),
                            target + lang);
                    assertTrue(
                            text.contains("\"gui.mhera.workshop.fluid_recycler_tank_hint\""),
                            target + lang);
                    assertTrue(
                            text.contains("\"top.mhera.fluid_recycler_progress\""), target + lang);
                    assertTrue(
                            text.contains("\"emi.category.mhera.fluid_recycler\""), target + lang);
                    String wiki =
                            readEntry(
                                    jar,
                                    "assets/mhera/era_wiki/entries/"
                                            + lang
                                            + "/fluid_recycler.json");
                    assertTrue(wiki.contains("\"id\": \"fluid_recycler\""), target + lang);
                    assertTrue(wiki.contains("\"id\": \"overview\""), target + lang);
                    assertTrue(wiki.contains("\"id\": \"operation\""), target + lang);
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
