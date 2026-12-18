package com.machinera.mhera.content;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.jar.JarFile;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/**
 * Regression tests covering copper_ingot removal, biogas_cell addition, dynamic c:/forge: tag
 * matching, transparent cutout pipe assets, standard common tags, and optional compat plugins.
 */
class EcosystemAuditRegressionTest {
    @AfterEach
    void resetUuRegistry() {
        UuValues.setPresenceFilter(null);
    }

    @Test
    void copperIngotRemovedAndBiogasCellRegisteredInMaterialsAndCreativeCatalog() {
        assertFalse(
                IndustrialMaterials.ADDITIONAL.contains("copper_ingot"),
                "mhera:copper_ingot must be removed from industrial-materials.tsv");
        assertThrows(
                IllegalArgumentException.class,
                () -> CreativeCategory.forItem("copper_ingot"),
                "mhera:copper_ingot must not belong to any creative category");
        for (var category : CreativeCategory.values()) {
            assertFalse(
                    category.entries().contains("copper_ingot"),
                    "copper_ingot must be absent from " + category);
        }
        for (var fluid : IndustrialFluid.ALL) {
            String cellPath = fluid.path() + "_cell";
            assertEquals(
                    CreativeCategory.FLUIDS,
                    CreativeCategory.forItem(cellPath),
                    "mhera:" + cellPath + " must be listed under FLUIDS");
            assertTrue(CreativeCategory.FLUIDS.entries().contains(cellPath), cellPath);
        }
    }

    @Test
    void dynamicTagAliasesMatchForgeCommonRawAndStorageBlockVariants() {
        // c: <-> forge:
        assertTrue(ProcessingMachine.matchesTagAlias("forge:ingots/tin", "c:ingots/tin"::equals));
        assertTrue(ProcessingMachine.matchesTagAlias("c:ingots/tin", "forge:ingots/tin"::equals));

        // raw_ores <-> raw_materials across c: and forge:
        assertTrue(
                ProcessingMachine.matchesTagAlias(
                        "forge:raw_ores/tin", "c:raw_materials/tin"::equals));
        assertTrue(
                ProcessingMachine.matchesTagAlias(
                        "forge:raw_ores/tin", "forge:raw_materials/tin"::equals));
        assertTrue(
                ProcessingMachine.matchesTagAlias("forge:raw_ores/tin", "c:raw_ores/tin"::equals));
        assertTrue(
                ProcessingMachine.matchesTagAlias(
                        "c:raw_materials/lead", "forge:raw_ores/lead"::equals));
        assertTrue(ProcessingMachine.matchesTagAlias("forge:raw_ores", "c:raw_materials"::equals));
        assertTrue(ProcessingMachine.matchesTagAlias("c:raw_materials", "forge:raw_ores"::equals));

        // blocks <-> storage_blocks across c: and forge:
        assertTrue(
                ProcessingMachine.matchesTagAlias(
                        "forge:blocks/bronze", "c:storage_blocks/bronze"::equals));
        assertTrue(
                ProcessingMachine.matchesTagAlias(
                        "forge:blocks/bronze", "forge:storage_blocks/bronze"::equals));
        assertTrue(
                ProcessingMachine.matchesTagAlias(
                        "forge:blocks/bronze", "c:blocks/bronze"::equals));
        assertTrue(
                ProcessingMachine.matchesTagAlias(
                        "c:storage_blocks/steel", "forge:blocks/steel"::equals));
        assertTrue(ProcessingMachine.matchesTagAlias("forge:blocks", "c:storage_blocks"::equals));
        assertTrue(ProcessingMachine.matchesTagAlias("c:storage_blocks", "forge:blocks"::equals));

        // tiny_dusts <-> small_dusts, rubbers <-> rubber, coal_coke <-> fuels/coal_coke,
        // tools/wrench <-> wrenches, vanilla/loader diff tags, and minecraft:*_ores <-> ores/*
        assertTrue(
                ProcessingMachine.matchesTagAlias(
                        "forge:small_dusts/tin", "c:tiny_dusts/tin"::equals));
        assertTrue(
                ProcessingMachine.matchesTagAlias(
                        "c:tiny_dusts/lead", "forge:small_dusts/lead"::equals));
        assertTrue(ProcessingMachine.matchesTagAlias("forge:rubbers", "c:rubber"::equals));
        assertTrue(ProcessingMachine.matchesTagAlias("c:rubber", "forge:rubbers"::equals));
        assertTrue(
                ProcessingMachine.matchesTagAlias("forge:coal_coke", "c:fuels/coal_coke"::equals));
        assertTrue(ProcessingMachine.matchesTagAlias("forge:tools/wrench", "c:wrenches"::equals));
        assertTrue(ProcessingMachine.matchesTagAlias("forge:obsidian", "c:obsidians"::equals));
        assertTrue(ProcessingMachine.matchesTagAlias("forge:glass", "c:glass_blocks"::equals));
        assertTrue(ProcessingMachine.matchesTagAlias("forge:sand", "c:sands"::equals));
        assertTrue(ProcessingMachine.matchesTagAlias("forge:stone", "c:stones"::equals));
        assertTrue(
                ProcessingMachine.matchesTagAlias("forge:cobblestone", "c:cobblestones"::equals));
        assertTrue(
                ProcessingMachine.matchesTagAlias(
                        "minecraft:copper_ores", "c:ores/copper"::equals));
        assertTrue(
                ProcessingMachine.matchesTagAlias(
                        "forge:ores/iron", "minecraft:iron_ores"::equals));

        // Non-aliased namespace stays exact
        assertTrue(ProcessingMachine.matchesTagAlias("minecraft:wool", "minecraft:wool"::equals));
        assertFalse(ProcessingMachine.matchesTagAlias("minecraft:wool", "c:wool"::equals));
        assertFalse(ProcessingMachine.matchesTagAlias("forge:ingots/tin", "c:ingots/lead"::equals));
        assertFalse(ProcessingMachine.matchesTagAlias("", tag -> true));
        assertFalse(ProcessingMachine.matchesTagAlias(null, tag -> true));
        assertFalse(ProcessingMachine.matchesTagAlias("c:ingots/tin", null));
    }

    @Test
    void processingRecipesResolveExternalItemsThroughDynamicCommonTagsAndFallback() {
        var maceratedRawTin =
                ProcessingMachine.recipe(
                        "macerator", "othermod:raw_tin", "c:raw_materials/tin"::equals);
        assertNotNull(maceratedRawTin);
        assertEquals("othermod:raw_tin", maceratedRawTin.input());
        assertEquals("mhera:crushed_tin", maceratedRawTin.output());
        assertEquals(2, maceratedRawTin.outputCount());

        var maceratedTinIngot =
                ProcessingMachine.recipe("macerator", "othermod:tin_ingot", "c:ingots/tin"::equals);
        assertNotNull(maceratedTinIngot);
        assertEquals("mhera:tin_dust", maceratedTinIngot.output());
        assertEquals(1, maceratedTinIngot.outputCount());

        var compressedBronze =
                ProcessingMachine.recipe(
                        "compressor", "othermod:bronze_ingot", "c:ingots/bronze"::equals);
        assertNotNull(compressedBronze);
        assertEquals(9, compressedBronze.inputCount());
        assertEquals("mhera:bronze_block", compressedBronze.output());

        var extrudedSteelShaft =
                ProcessingMachine.recipe(
                        "metal_former_extruding",
                        "othermod:steel_block",
                        "c:storage_blocks/steel"::equals);
        assertNotNull(extrudedSteelShaft);
        assertEquals("mhera:steel_shaft", extrudedSteelShaft.output());
        assertEquals(1, extrudedSteelShaft.outputCount());

        // Built-in reference fallback remains active even if the live tag predicate returns false.
        var fallback = ProcessingMachine.recipe("macerator", "mhera:raw_tin", tag -> false);
        assertNotNull(fallback);
        assertEquals("mhera:crushed_tin", fallback.output());
        assertEquals(2, fallback.outputCount());

        assertNull(ProcessingMachine.recipe("macerator", "othermod:unknown", tag -> false));

        // Running the tag-matched recipe through ProcessingMachine completes in 300 ticks.
        var macerator = new ProcessingMachine("macerator");
        macerator.receive(4800);
        for (int tick = 1; tick <= 300; tick++) {
            assertEquals(tick == 300, macerator.tick(maceratedRawTin, 1, 64));
        }
        assertEquals(1, macerator.completedOperations());

        var allMacerator = ProcessingMachine.allRecipes("macerator");
        assertTrue(allMacerator.stream().anyMatch(r -> r.input().equals("#forge:raw_ores/tin")));
        assertTrue(allMacerator.stream().anyMatch(r -> r.input().equals("#forge:ingots/copper")));
        assertTrue(allMacerator.stream().anyMatch(r -> r.input().equals("#forge:ores/tin")));
        assertTrue(allMacerator.stream().anyMatch(r -> r.input().equals("#minecraft:copper_ores")));

        // Weighted ore-block maceration resolves both built-in ores and third-party c:/forge: ores.
        var maceratedTinOre = ProcessingMachine.recipe("macerator", "mhera:tin_ore", tag -> false);
        assertNotNull(maceratedTinOre);
        assertEquals("mhera:raw_tin", maceratedTinOre.output());
        assertEquals(2, maceratedTinOre.outputCount());
        assertEquals(4, maceratedTinOre.maxOutputCount());
        assertEquals(2, maceratedTinOre.rollOutputCount(1, bound -> 0));
        assertEquals(3, maceratedTinOre.rollOutputCount(1, bound -> 6));
        assertEquals(4, maceratedTinOre.rollOutputCount(1, bound -> 9));

        var externalTinOre =
                ProcessingMachine.recipe("macerator", "othermod:tin_ore", "c:ores/tin"::equals);
        assertNotNull(externalTinOre);
        assertEquals("mhera:raw_tin", externalTinOre.output());

        var externalCopperOre =
                ProcessingMachine.recipe(
                        "macerator", "othermod:copper_ore", "c:ores/copper"::equals);
        assertNotNull(externalCopperOre);
        assertEquals("minecraft:raw_copper", externalCopperOre.output());
        assertEquals(10, externalCopperOre.maxOutputCount());

        var externalCopperIngot =
                ProcessingMachine.recipe(
                        "macerator", "othermod:copper_ingot", "c:ingots/copper"::equals);
        assertNotNull(externalCopperIngot);
        assertEquals("mhera:copper_dust", externalCopperIngot.output());

        var compressedTinyTin =
                ProcessingMachine.recipe(
                        "compressor", "othermod:tiny_tin_dust", "c:tiny_dusts/tin"::equals);
        assertNotNull(compressedTinyTin);
        assertEquals("mhera:tin_dust", compressedTinyTin.output());
        assertEquals(9, compressedTinyTin.inputCount());
    }

    @Test
    void multiCandidateTagAliasesCoverWrenchesShearsVanillaOresAndNeoForgeRenames() {
        var wrenchTags =
                List.of(
                        "c:tools/wrench",
                        "c:tools/wrenches",
                        "c:wrenches",
                        "forge:tools/wrench",
                        "forge:tools/wrenches",
                        "forge:wrenches");
        for (String a : wrenchTags) {
            for (String b : wrenchTags) {
                assertTrue(
                        ProcessingMachine.matchesTagAlias(a, b::equals), a + " must alias to " + b);
            }
        }
        assertTrue(ProcessingMachine.tagAliasCandidates("c:tools/wrench").containsAll(wrenchTags));

        var shearTags =
                List.of(
                        "c:shears",
                        "c:tools/shear",
                        "c:tools/shears",
                        "forge:shears",
                        "forge:tools/shear",
                        "forge:tools/shears");
        for (String a : shearTags) {
            for (String b : shearTags) {
                assertTrue(
                        ProcessingMachine.matchesTagAlias(a, b::equals), a + " must alias to " + b);
            }
        }

        for (String ore :
                List.of(
                        "coal",
                        "copper",
                        "iron",
                        "gold",
                        "lapis",
                        "redstone",
                        "diamond",
                        "emerald")) {
            assertTrue(
                    ProcessingMachine.matchesTagAlias(
                            "minecraft:" + ore + "_ores", ("c:ores/" + ore)::equals));
            assertTrue(
                    ProcessingMachine.matchesTagAlias(
                            "minecraft:" + ore + "_ores", ("forge:ores/" + ore)::equals));
            assertTrue(
                    ProcessingMachine.matchesTagAlias(
                            "c:ores/" + ore, ("minecraft:" + ore + "_ores")::equals));
            assertTrue(
                    ProcessingMachine.matchesTagAlias(
                            "forge:ores/" + ore, ("minecraft:" + ore + "_ores")::equals));
        }

        assertTrue(ProcessingMachine.matchesTagAlias("forge:gravel", "c:gravels"::equals));
        assertTrue(ProcessingMachine.matchesTagAlias("c:gravels", "forge:gravel"::equals));
        assertTrue(ProcessingMachine.matchesTagAlias("forge:slimeballs", "c:slime_balls"::equals));
        assertTrue(ProcessingMachine.matchesTagAlias("c:slime_balls", "forge:slimeball"::equals));
        assertTrue(ProcessingMachine.matchesTagAlias("forge:netherrack", "c:netherracks"::equals));
        assertTrue(
                ProcessingMachine.matchesTagAlias("forge:sandstone", "c:sandstone/blocks"::equals));
        assertTrue(
                ProcessingMachine.matchesTagAlias("c:sandstone/blocks", "forge:sandstone"::equals));
        assertTrue(ProcessingMachine.matchesTagAlias("forge:leather", "c:leathers"::equals));
        assertTrue(ProcessingMachine.matchesTagAlias("forge:string", "c:strings"::equals));
        assertTrue(ProcessingMachine.matchesTagAlias("forge:bone", "c:bones"::equals));
        assertTrue(ProcessingMachine.matchesTagAlias("forge:feather", "c:feathers"::equals));
        assertTrue(ProcessingMachine.matchesTagAlias("forge:gunpowder", "c:gunpowders"::equals));
        assertTrue(
                ProcessingMachine.matchesTagAlias(
                        "forge:dense_plates/iron", "c:plates/dense/iron"::equals));
        assertTrue(
                ProcessingMachine.matchesTagAlias(
                        "c:plates/dense/copper", "forge:dense_plates/copper"::equals));
        assertTrue(
                ProcessingMachine.matchesTagAlias(
                        "forge:sand/colorless", "c:sands/colorless"::equals));
        assertTrue(
                ProcessingMachine.matchesTagAlias("forge:ingots/brick", "c:bricks/normal"::equals));
        assertTrue(
                ProcessingMachine.matchesTagAlias(
                        "c:bricks/nether", "forge:ingots/nether_brick"::equals));
    }

    @Test
    void tagPriorityPreventsBroadStoneAndCobblestoneTagsFromShadowingSpecificOres() {
        var silverCobbleOre =
                ProcessingMachine.recipe(
                        "macerator",
                        "othermod:cobbled_silver_ore",
                        tag -> tag.equals("c:cobblestones") || tag.equals("c:ores/silver"));
        assertNotNull(silverCobbleOre);
        assertEquals("mhera:crushed_silver", silverCobbleOre.output());
        assertEquals(2, silverCobbleOre.outputCount());

        var tinStoneOre =
                ProcessingMachine.recipe(
                        "macerator",
                        "othermod:stone_tin_ore",
                        tag -> tag.equals("c:stones") || tag.equals("c:ores/tin"));
        assertNotNull(tinStoneOre);
        assertEquals("mhera:raw_tin", tinStoneOre.output());

        var plainCobble =
                ProcessingMachine.recipe(
                        "macerator", "othermod:cobbled_slate", "c:cobblestones"::equals);
        assertNotNull(plainCobble);
        assertEquals("minecraft:sand", plainCobble.output());

        var plainStone =
                ProcessingMachine.recipe("macerator", "othermod:limestone", "c:stones"::equals);
        assertNotNull(plainStone);
        assertEquals("minecraft:cobblestone", plainStone.output());
    }

    @Test
    void expandedTagRecipesCoverCommonMaterialsOresCropsAndStorageBlocks() {
        var gravel = ProcessingMachine.recipe("macerator", "othermod:gravel", "c:gravels"::equals);
        assertNotNull(gravel);
        assertEquals("minecraft:flint", gravel.output());

        var netherrack =
                ProcessingMachine.recipe(
                        "macerator", "othermod:netherrack", "c:netherracks"::equals);
        assertNotNull(netherrack);
        assertEquals("mhera:netherrack_dust", netherrack.output());

        var sandstone =
                ProcessingMachine.recipe(
                        "macerator", "othermod:sandstone", "c:sandstone/blocks"::equals);
        assertNotNull(sandstone);
        assertEquals("minecraft:sand", sandstone.output());

        var bone = ProcessingMachine.recipe("macerator", "othermod:bone", "c:bones"::equals);
        assertNotNull(bone);
        assertEquals("minecraft:white_dye", bone.output());
        assertEquals(4, bone.outputCount());

        var carrot =
                ProcessingMachine.recipe("macerator", "othermod:carrot", "c:crops/carrot"::equals);
        assertNotNull(carrot);
        assertEquals("mhera:bio_chaff", carrot.output());
        assertEquals(8, carrot.inputCount());

        var beetroot =
                ProcessingMachine.recipe(
                        "macerator", "othermod:beetroot", "c:crops/beetroot"::equals);
        assertNotNull(beetroot);
        assertEquals("mhera:bio_chaff", beetroot.output());
        assertEquals(8, beetroot.inputCount());

        var beetrootSeeds =
                ProcessingMachine.recipe(
                        "macerator", "othermod:beetroot_seeds", "c:seeds/beetroot"::equals);
        assertNotNull(beetrootSeeds);
        assertEquals("mhera:bio_chaff", beetrootSeeds.output());
        assertEquals(16, beetrootSeeds.inputCount());

        var rawSilver =
                ProcessingMachine.recipe(
                        "macerator", "othermod:raw_silver", "c:raw_materials/silver"::equals);
        assertNotNull(rawSilver);
        assertEquals("mhera:crushed_silver", rawSilver.output());
        assertEquals(2, rawSilver.outputCount());

        var coalOre =
                ProcessingMachine.recipe("macerator", "othermod:coal_ore", "c:ores/coal"::equals);
        assertNotNull(coalOre);
        assertEquals("minecraft:coal", coalOre.output());
        assertEquals(2, coalOre.outputCount());

        var diamondOre =
                ProcessingMachine.recipe(
                        "macerator", "othermod:diamond_ore", "c:ores/diamond"::equals);
        assertNotNull(diamondOre);
        assertEquals("minecraft:diamond", diamondOre.output());
        assertEquals(2, diamondOre.outputCount());

        var emeraldOre =
                ProcessingMachine.recipe(
                        "macerator", "othermod:emerald_ore", "c:ores/emerald"::equals);
        assertNotNull(emeraldOre);
        assertEquals("minecraft:emerald", emeraldOre.output());
        assertEquals(2, emeraldOre.outputCount());

        var lapisOre =
                ProcessingMachine.recipe("macerator", "othermod:lapis_ore", "c:ores/lapis"::equals);
        assertNotNull(lapisOre);
        assertEquals("minecraft:lapis_lazuli", lapisOre.output());
        assertEquals(10, lapisOre.outputCount());

        var redstoneOre =
                ProcessingMachine.recipe(
                        "macerator", "othermod:redstone_ore", "c:ores/redstone"::equals);
        assertNotNull(redstoneOre);
        assertEquals("minecraft:redstone", redstoneOre.output());
        assertEquals(10, redstoneOre.outputCount());

        var quartzOre =
                ProcessingMachine.recipe(
                        "macerator", "othermod:quartz_ore", "c:ores/quartz"::equals);
        assertNotNull(quartzOre);
        assertEquals("minecraft:quartz", quartzOre.output());
        assertEquals(2, quartzOre.outputCount());

        var expectedBlocks =
                java.util.Map.of(
                        "bronze", "mhera:bronze_ingot",
                        "copper", "minecraft:copper_ingot",
                        "gold", "minecraft:gold_ingot",
                        "iron", "minecraft:iron_ingot",
                        "silver", "mhera:silver_ingot",
                        "steel", "mhera:steel_ingot");
        for (var entry : expectedBlocks.entrySet()) {
            var block =
                    ProcessingMachine.recipe(
                            "macerator",
                            "othermod:" + entry.getKey() + "_block",
                            ("c:storage_blocks/" + entry.getKey())::equals);
            assertNotNull(block, "Missing macerator storage block recipe for " + entry.getKey());
            assertEquals(entry.getValue(), block.output());
            assertEquals(9, block.outputCount());
        }

        var gunpowder =
                ProcessingMachine.recipe("extractor", "othermod:gunpowder", "c:gunpowders"::equals);
        assertNotNull(gunpowder);
        assertEquals("mhera:sulfur_dust", gunpowder.output());

        var extNetherrack =
                ProcessingMachine.recipe(
                        "extractor", "othermod:netherrack", "c:netherracks"::equals);
        assertNotNull(extNetherrack);
        assertEquals("mhera:small_sulfur_dust", extNetherrack.output());
    }

    @Test
    void recyclerRulesApplyActiveConfigBlacklistWhitelistAndTagPrecedence() {
        assertEquals("balance/recyclerBlacklist", RecyclerRules.BLACKLIST.name());
        assertEquals("balance/recyclerWhitelist", RecyclerRules.WHITELIST.name());

        for (String blocked : RecyclerRules.DEFAULT_BLACKLIST) {
            assertTrue(
                    RecyclerRules.isExcluded(
                            blocked, tag -> false, RecyclerRules.DEFAULT_BLACKLIST, List.of()),
                    blocked + " must be excluded by default blacklist");
        }
        assertFalse(
                RecyclerRules.isExcluded(
                        "minecraft:cobblestone",
                        tag -> false,
                        RecyclerRules.DEFAULT_BLACKLIST,
                        List.of()));

        // Built-in tags exclude third-party panes, wooden rods, and custom
        // mhera:recycler_blacklist.
        assertTrue(
                RecyclerRules.isExcluded(
                        "othermod:stained_pane",
                        "forge:glass_panes"::equals,
                        List.of(),
                        List.of()));
        assertTrue(
                RecyclerRules.isExcluded(
                        "othermod:oak_rod", "c:rods/wooden"::equals, List.of(), List.of()));
        assertTrue(
                RecyclerRules.isExcluded(
                        "othermod:junk", "mhera:recycler_blacklist"::equals, List.of(), List.of()));

        // Configured Tag: entries expand across c:/forge: aliases; Fluid: entries do not match.
        assertTrue(
                RecyclerRules.isExcluded(
                        "othermod:cobbled_basalt",
                        "forge:cobblestone"::equals,
                        List.of("Tag:c:cobblestones", "Fluid:minecraft:water"),
                        List.of()));
        assertFalse(
                RecyclerRules.matchesEntry(
                        "minecraft:water_bucket", tag -> true, "Fluid:minecraft:water"));

        // Non-empty whitelist takes strict precedence over blacklist and built-in tag exclusions.
        var whitelist = List.of("Tag:c:rods/wooden", "minecraft:stick");
        assertFalse(
                RecyclerRules.isExcluded(
                        "minecraft:stick",
                        "c:rods/wooden"::equals,
                        RecyclerRules.DEFAULT_BLACKLIST,
                        whitelist));
        assertFalse(
                RecyclerRules.isExcluded(
                        "othermod:bamboo_rod",
                        "forge:rods/wooden"::equals,
                        RecyclerRules.DEFAULT_BLACKLIST,
                        whitelist));
        assertTrue(
                RecyclerRules.isExcluded(
                        "minecraft:cobblestone",
                        tag -> false,
                        RecyclerRules.DEFAULT_BLACKLIST,
                        whitelist));
    }

    @Test
    void uuValuesResolveExactAndCommonTagEquivalentsForScannerAndAssemblyBench() {
        UuValues.setPresenceFilter(RecipePresenceFilter.ALLOW_ALL);
        assertEquals(40_000, UuValues.scanCostMicroliters("minecraft:diamond", tag -> false));
        assertEquals(2_000, UuValues.scanCostMicroliters("mhera:tin_ore", tag -> false));
        assertEquals(120_000, UuValues.scanCostMicroliters("mhera:iridium_ore", tag -> false));

        assertEquals(2_000, UuValues.scanCostMicroliters("othermod:tin_ore", "c:ores/tin"::equals));
        assertEquals(
                3_000,
                UuValues.scanCostMicroliters("othermod:raw_lead", "forge:raw_ores/lead"::equals));
        assertEquals(
                6_000,
                UuValues.scanCostMicroliters("othermod:silver_ingot", "c:ingots/silver"::equals));
        assertEquals(
                15_000,
                UuValues.scanCostMicroliters("othermod:uranium_ingot", "c:ingots/uranium"::equals));
        assertEquals(
                8_000,
                UuValues.scanCostMicroliters(
                        "othermod:gold_stone_ore",
                        tag -> tag.equals("c:stones") || tag.equals("c:ores/gold")));
        assertEquals(0, UuValues.scanCostMicroliters("othermod:unknown", tag -> false));

        var canonical = UuValues.assemblyRecipe("mhera:uu_matter", tag -> false);
        assertNotNull(canonical);
        assertEquals(1, canonical.uuCost());
        assertEquals("minecraft:oak_log", canonical.outputId());
        assertEquals(8, canonical.outputCount());

        var moddedTin = UuValues.assemblyRecipe("othermod:tin_ore", "c:ores/tin"::equals);
        assertNotNull(moddedTin);
        assertEquals(2, moddedTin.uuCost());
        assertEquals("othermod:tin_ore", moddedTin.outputId());
        assertEquals(5, moddedTin.outputCount());

        assertNull(UuValues.assemblyRecipe("othermod:unknown", tag -> false));
        assertEquals(97, UuValues.allAssemblyRecipes().size());
    }

    @Test
    void uuPricesRespectSamplesStackLimitsAndExactViewerRatios() {
        UuValues.setPresenceFilter(RecipePresenceFilter.ALLOW_ALL);
        var copies = UuValues.allReplicationRecipes();
        assertEquals(144, copies.size());
        for (var price : copies) {
            assertEquals(price.microliters(), UuValues.scanCostMicroliters(price.itemId(), null));
            assertEquals(
                    1000L * price.batchMb(),
                    (long) price.microliters() * price.batchCount(),
                    price.itemId());
            assertTrue(price.batchCount() <= 128);
        }
        assertTrue(copies.contains(new UuValues.ReplicationRecipe("cvera:grape", 375, 3, 8)));
        assertTrue(copies.contains(new UuValues.ReplicationRecipe("mhera:coil", 7500, 15, 2)));
        for (var recipe : UuValues.allAssemblyRecipes()) {
            assertEquals(recipe, UuValues.assemblyRecipe(recipe.templateId(), null));
            if (!recipe.templateId().equals("mhera:uu_matter")) {
                assertEquals(recipe.templateId(), recipe.outputId());
            }
        }
        assertEquals(1, UuValues.assemblyRecipe("trera:rf_chip_1", null).outputCount());
        assertEquals(
                8, UuValues.assemblyRecipe("mhera:insulated_copper_cable", null).outputCount());
        assertEquals(22_000, UuValues.scanCostMicroliters("mhera:advanced_circuit", null));
        assertNull(UuValues.assemblyRecipe("mhera:advanced_circuit", null));
        assertEquals(0, UuValues.scanCostMicroliters("mhera:uu_matter", null));
        for (String id :
                List.of(
                        "mhera:uu_matter_cell",
                        "mhera:scrap",
                        "mhera:crystal_memory",
                        "mhera:coin",
                        "mnera:coin_1000",
                        "cpera:punched_card",
                        "trera:dimension_rift_upgrade",
                        "ecera:sunnarium",
                        "avera:tf_lich_seal",
                        "minecraft:nether_star",
                        "aether:gold_dungeon_key")) {
            assertNull(UuValues.assemblyRecipe(id, null), id);
            assertEquals(0, UuValues.scanCostMicroliters(id, null), id);
        }
    }

    @Test
    void uuTableAndFiveIndependentCraftingShortcutsShipOnEveryTarget() throws IOException {
        for (String target : requiredProperty("mhera.targets").split(",")) {
            String prefix =
                    "data/mhera/"
                            + (target.equals("1.19.2") || target.equals("1.20.1")
                                    ? "recipes"
                                    : "recipe")
                            + "/uu/";
            try (var jar = new JarFile(requiredProperty("mhera.target." + target + ".jar"))) {
                var table = readEntry(jar, "com/machinera/mhera/content/uu-values.tsv");
                assertEquals(
                        IndustrialMaterials.rows("uu-values.tsv"), table.lines().skip(1).toList());
                for (String item :
                        List.of(
                                "circuit",
                                "advanced_circuit",
                                "electric_motor",
                                "carbon_mesh",
                                "raw_crystal_memory")) {
                    String json = readEntry(jar, prefix + item + ".json");
                    assertTrue(json.contains("minecraft:crafting_shapeless"), target);
                    assertTrue(json.contains("mhera:uu_matter"), target);
                    assertTrue(json.contains("mhera:" + item), target);
                }
            }
        }
    }

    @Test
    void ironChainMacerationUsesOnlyTheTargetVersionsIronChain() throws IOException {
        for (String target : requiredProperty("mhera.targets").split(",")) {
            boolean modern = target.startsWith("26.");
            String chain = modern ? "minecraft:iron_chain" : "minecraft:chain";
            String other = modern ? "minecraft:chain" : "minecraft:iron_chain";
            String items = target.equals("1.19.2") || target.equals("1.20.1") ? "items" : "item";
            try (var jar = new JarFile(requiredProperty("mhera.target." + target + ".jar"))) {
                String tag = readEntry(jar, "data/mhera/tags/" + items + "/iron_chains.json");
                assertTrue(tag.contains("\"" + chain + "\""), target);
                assertFalse(tag.contains("\"" + other + "\""), target);
            }
            var recipe = ProcessingMachine.recipe("macerator", chain);
            assertNotNull(recipe, target);
            assertEquals(1, recipe.inputCount());
            assertEquals("minecraft:iron_nugget", recipe.output());
            assertEquals(11, recipe.outputCount());
        }
        assertNull(ProcessingMachine.recipe("macerator", "minecraft:copper_chain"));
    }

    @Test
    void sulfurBlockRecipesUseSeparateItemTagsOnlyOn262() throws IOException {
        String sulfur = "data/mhera/tags/item/sulfur_blocks.json";
        String potent = "data/mhera/tags/item/potent_sulfur_blocks.json";
        String extract = "data/mhera/mhera_recipes/extractor/sulfur_to_sulfur_dust.json";
        String spin = "data/mhera/mhera_recipes/centrifuge/potent_sulfur_to_sulfur_dust.json";
        for (String target : requiredProperty("mhera.targets").split(",")) {
            try (var jar = new JarFile(requiredProperty("mhera.target." + target + ".jar"))) {
                if (!target.equals("26.2")) {
                    for (String path : List.of(sulfur, potent, extract, spin)) {
                        assertNull(jar.getJarEntry(path), target + " " + path);
                    }
                    continue;
                }
                assertTrue(readEntry(jar, sulfur).contains("\"minecraft:sulfur\""));
                assertTrue(readEntry(jar, potent).contains("\"minecraft:potent_sulfur\""));
                var extraction =
                        MheraDataRecipes.parseProcessing(
                                "extractor", extract, readEntry(jar, extract));
                var separation =
                        MheraDataRecipes.parseProcessing("centrifuge", spin, readEntry(jar, spin));
                var dust = new CompatMaterialVisibility.Stack("mhera:sulfur_dust", 1);
                assertEquals(
                        new CompatMaterialVisibility.Stack("#mhera:sulfur_blocks", 4),
                        extraction.input());
                assertEquals(List.of(dust), extraction.outputs());
                assertEquals(
                        new CompatMaterialVisibility.Stack("#mhera:potent_sulfur_blocks", 1),
                        separation.input());
                assertEquals(
                        List.of(dust, new CompatMaterialVisibility.Stack("minecraft:gunpowder", 1)),
                        separation.outputs());
            }
        }
    }

    @Test
    void alloyFurnaceShipsWithDistinctTinInputsAndMachineOnlyNetherite() throws IOException {
        assertEquals(CreativeCategory.MACHINES, CreativeCategory.forItem("alloy_furnace"));
        for (String target : requiredProperty("mhera.targets").split(",")) {
            boolean forge = target.equals("1.19.2") || target.equals("1.20.1");
            String recipes = forge ? "recipes/" : "recipe/";
            String tags = "data/mhera/tags/" + (forge ? "items/" : "item/") + "alloying/";
            try (var jar = new JarFile(requiredProperty("mhera.target." + target + ".jar"))) {
                assertTrue(
                        readEntry(jar, "data/mhera/" + recipes + "alloy_furnace.json")
                                .contains("\"mhera:alloy_furnace\""),
                        target);
                assertNull(
                        jar.getEntry("data/minecraft/" + recipes + "netherite_ingot.json"), target);
                var table = readEntry(jar, "com/machinera/mhera/content/workshop-recipes.tsv");
                assertTrue(
                        table.contains(
                                "alloy_furnace/netherite\tminecraft:netherite_scrap@2,#forge:ingots/gold@2\tminecraft:netherite_ingot@1\t"),
                        target);
                String copper = readEntry(jar, tags + "copper.json");
                for (String form : List.of("ingots", "dusts")) {
                    assertTrue(
                            copper.contains((forge ? "#forge:" : "#c:") + form + "/copper"),
                            target);
                }
                for (String supplier : List.of("mhera", "mekanism", "thermal")) {
                    boolean mek = supplier.equals("mekanism");
                    String tin = readEntry(jar, tags + supplier + "_tin.json");
                    assertTrue(
                            tin.contains(supplier + (mek ? ":ingot_tin" : ":tin_ingot")), target);
                    assertTrue(tin.contains(supplier + (mek ? ":dust_tin" : ":tin_dust")), target);
                    assertTrue(
                            table.contains(
                                    "#mhera:alloying/copper@3,#mhera:alloying/"
                                            + supplier
                                            + "_tin@1\t"
                                            + supplier
                                            + (mek ? ":ingot_bronze@4" : ":bronze_ingot@4")),
                            target);
                }
                for (String lang : List.of("en_us", "zh_cn")) {
                    String labels = readEntry(jar, "assets/mhera/lang/" + lang + ".json");
                    for (String prefix :
                            List.of(
                                    "block.mhera.",
                                    "item.mhera.",
                                    "emi.category.mhera.",
                                    "jei.mhera.category.")) {
                        assertTrue(
                                labels.contains("\"" + prefix + "alloy_furnace\""), target + lang);
                    }
                    assertNotNull(
                            jar.getEntry(
                                    "assets/mhera/era_wiki/entries/"
                                            + lang
                                            + "/alloy_furnace.json"),
                            target);
                }
            }
        }
    }

    @Test
    void rawRubberLogHasOneSmeltingRouteAndKeepsItsLogTags() throws IOException {
        for (String target : requiredProperty("mhera.targets").split(",")) {
            boolean forge = target.equals("1.19.2") || target.equals("1.20.1");
            String items = "data/minecraft/tags/" + (forge ? "items/" : "item/");
            String blocks = "data/minecraft/tags/" + (forge ? "blocks/" : "block/");
            String recipes = forge ? "data/mhera/recipes/" : "data/mhera/recipe/";
            try (var jar = new JarFile(requiredProperty("mhera.target." + target + ".jar"))) {
                String rawLog = "\"mhera:rubber_log\"";
                String smelt = readEntry(jar, recipes + "observed/jungle_log_from_rubber_log.json");
                assertTrue(
                        smelt.contains(rawLog) && smelt.contains("\"minecraft:jungle_log\""),
                        target);
                assertTrue(readEntry(jar, items + "logs.json").contains(rawLog), target);
                assertTrue(readEntry(jar, blocks + "logs_that_burn.json").contains(rawLog), target);
                String charcoal = readEntry(jar, items + "logs_that_burn.json");
                assertFalse(charcoal.contains(rawLog), target);
                assertTrue(charcoal.contains("\"mhera:stripped_rubber_log\""), target);
                assertTrue(charcoal.contains("\"mhera:rubber_wood\""), target);
                assertTrue(charcoal.contains("\"mhera:stripped_rubber_wood\""), target);
            }
        }
    }

    @Test
    void packagedJarsReflectCopperRemovalBiogasCellCutoutPipesCommonTagsAndCompatPlugins()
            throws IOException {
        var targets = List.of(requiredProperty("mhera.targets").split(",", -1));
        var pipeTextures =
                List.of(
                        "bronze/fluid_pipe_arm.png",
                        "bronze/fluid_pipe_core.png",
                        "bronze/fluid_pipe_end.png",
                        "bronze/item_pipe_arm.png",
                        "bronze/item_pipe_core.png",
                        "bronze/item_pipe_end.png",
                        "bronze/item_pipe_outlet.png",
                        "steel/fluid_pipe_arm.png",
                        "steel/fluid_pipe_core.png",
                        "steel/fluid_pipe_end.png",
                        "steel/item_pipe_arm.png",
                        "steel/item_pipe_core.png",
                        "steel/item_pipe_end.png",
                        "steel/item_pipe_outlet.png");
        var neoCommonTags =
                List.of(
                        "data/c/tags/item/ingots/tin.json",
                        "data/c/tags/item/raw_materials/tin.json",
                        "data/c/tags/item/raw_ores/tin.json",
                        "data/c/tags/item/storage_blocks/bronze.json",
                        "data/c/tags/item/plates/copper.json",
                        "data/c/tags/item/dusts/copper.json",
                        "data/c/tags/fluid/steam.json",
                        "data/c/tags/fluid/biogas.json",
                        "data/c/tags/fluid/creosote.json",
                        "data/forge/tags/fluid/steam.json",
                        "data/forge/tags/fluid/biogas.json",
                        "data/forge/tags/fluid/creosote.json",
                        "data/c/tags/item/small_dusts.json",
                        "data/c/tags/item/dense_plates.json",
                        "data/c/tags/item/gems.json",
                        "data/c/tags/item/nuggets.json",
                        "data/c/tags/item/raw_ores.json",
                        "data/c/tags/item/wrenches.json",
                        "data/mhera/tags/item/alloys.json",
                        "data/mhera/tags/item/recycler_blacklist.json");
        var forgeCommonTags =
                List.of(
                        "data/forge/tags/items/ingots/tin.json",
                        "data/forge/tags/items/dusts/copper.json",
                        "data/forge/tags/items/plates/bronze.json",
                        "data/forge/tags/items/raw_ores/tin.json",
                        "data/forge/tags/items/raw_materials/tin.json",
                        "data/forge/tags/blocks/ores/tin.json",
                        "data/forge/tags/blocks/storage_blocks/steel.json",
                        "data/forge/tags/blocks/blocks/steel.json",
                        "data/forge/tags/items/blocks.json",
                        "data/forge/tags/items/small_dusts.json",
                        "data/forge/tags/items/dense_plates.json",
                        "data/forge/tags/items/gems.json",
                        "data/forge/tags/items/nuggets.json",
                        "data/forge/tags/items/wrenches.json",
                        "data/mhera/tags/items/alloys.json",
                        "data/mhera/tags/items/recycler_blacklist.json",
                        "data/forge/tags/fluids/steam.json",
                        "data/forge/tags/fluids/biogas.json",
                        "data/forge/tags/fluids/creosote.json",
                        "data/c/tags/fluids/steam.json",
                        "data/c/tags/fluids/biogas.json",
                        "data/c/tags/fluids/creosote.json");
        var compatClasses =
                List.of(
                        "com/machinera/mhera/logistics/ItemPipeRouter.class",
                        "com/machinera/mhera/compat/ProbeNbt.class",
                        "com/machinera/mhera/compat/MheraProbeData.class",
                        "com/machinera/mhera/compat/MheraRecipeCatalog.class",
                        "com/machinera/mhera/compat/MheraJeiPlugin.class",
                        "com/machinera/mhera/compat/MheraEmiPlugin.class",
                        "com/machinera/mhera/compat/MheraJadePlugin.class",
                        "com/machinera/mhera/compat/MheraWthitCommonPlugin.class",
                        "com/machinera/mhera/compat/MheraWthitClientPlugin.class",
                        "wthit_plugins.json");

        for (String target : targets) {
            boolean forge = target.equals("1.19.2") || target.equals("1.20.1");
            String recipeDir = forge ? "data/mhera/recipes/" : "data/mhera/recipe/";
            Path jarPath = Path.of(requiredProperty("mhera.target." + target + ".jar"));
            try (var jar = new JarFile(jarPath.toFile())) {
                // mhera:copper_ingot removed
                assertNull(jar.getJarEntry("assets/mhera/models/item/copper_ingot.json"), target);
                assertNull(jar.getJarEntry("assets/mhera/items/copper_ingot.json"), target);
                assertNull(jar.getJarEntry(recipeDir + "classic/copper_ingot.json"), target);

                // All industrial fluid cells present with fill + recover recipes
                assertEquals(34, IndustrialFluid.ALL.size(), target + ": industrial fluid count");
                for (var fluid : IndustrialFluid.ALL) {
                    String cellPath = fluid.path() + "_cell";
                    assertNotNull(
                            jar.getJarEntry("assets/mhera/models/item/" + cellPath + ".json"),
                            target + ": " + cellPath);
                    if (!forge && !target.equals("1.21.1")) {
                        assertNotNull(
                                jar.getJarEntry("assets/mhera/items/" + cellPath + ".json"),
                                target + ": " + cellPath);
                    }
                    String fillRecipe =
                            readEntry(jar, recipeDir + "cells/fill_" + fluid.path() + ".json");
                    assertTrue(
                            fillRecipe.contains("\"mhera:" + cellPath + "\""),
                            target + ": fill_" + fluid.path());
                    String recoverRecipe =
                            readEntry(jar, recipeDir + "cells/recover_" + cellPath + ".json");
                    assertTrue(
                            recoverRecipe.contains("\"mhera:fluid_cell\""),
                            target + ": recover_" + cellPath);
                }
                for (String tankPath :
                        List.of("tank", "bronze_tank", "iron_tank", "steel_tank", "iridium_tank")) {
                    String emptyRecipe =
                            readEntry(jar, recipeDir + "tanks/empty_" + tankPath + ".json");
                    assertTrue(
                            emptyRecipe.contains("\"cell_use\": \"empty_tank\"")
                                    && emptyRecipe.contains("\"mhera:" + tankPath + "\""),
                            target + ": empty_" + tankPath);
                }
                assertNotNull(
                        jar.getJarEntry("assets/mhera/textures/items/cell/biogas_cell.png"),
                        target);
                for (String cellTex :
                        List.of(
                                "brine_cell.png",
                                "sodium_hydroxide_cell.png",
                                "chlorine_cell.png")) {
                    assertNotNull(
                            jar.getJarEntry("assets/mhera/textures/items/cell/" + cellTex),
                            target + ": missing " + cellTex);
                }

                // Bilingual lang keys
                for (String lang : Set.of("en_us", "zh_cn")) {
                    String text = readEntry(jar, "assets/mhera/lang/" + lang + ".json");
                    assertFalse(
                            text.contains("\"item.mhera.copper_ingot\""),
                            target + " " + lang + " must not contain item.mhera.copper_ingot");
                    for (var fluid : IndustrialFluid.ALL) {
                        String langKey = "\"item.mhera." + fluid.path() + "_cell\"";
                        assertTrue(
                                text.contains(langKey),
                                target + " " + lang + " must contain " + langKey);
                    }
                    assertTrue(text.contains("\"tooltip.mhera.rotor.durability\""), target + lang);
                    assertTrue(
                            text.contains("\"tooltip.mhera.rotor.max_safe_wind\""), target + lang);
                    assertTrue(text.contains("\"jei.mhera.category.macerator\""), target + lang);
                    assertTrue(text.contains("\"emi.category.mhera.macerator\""), target + lang);
                    assertTrue(text.contains("\"config.jade.plugin_mhera.device\""), target + lang);
                    assertTrue(text.contains("\"config.waila.plugin_mhera\""), target + lang);
                    String sortLabel = lang.equals("zh_cn") ? "自动整理" : "Sort";
                    assertTrue(
                            text.contains("\"gui.mhera.box.sort\": \"" + sortLabel + "\""),
                            target + " " + lang);
                    String emptyTankLabel = lang.equals("zh_cn") ? "倒空" : "Empty";
                    assertTrue(
                            text.contains("\"gui.mhera.tank.empty\": \"" + emptyTankLabel + "\""),
                            target + " " + lang);
                    assertTrue(text.contains("\"gui.mhera.tank.empty.tooltip\""), target + lang);
                    assertTrue(
                            text.contains("\"gui.mhera.tank.empty.already_empty\""), target + lang);
                    assertTrue(text.contains("\"tooltip.mhera.tank.stored\""), target + lang);
                    assertTrue(text.contains("\"tooltip.mhera.tank.empty_hint\""), target + lang);
                    String storageUnitLabel =
                            lang.equals("zh_cn") ? "电解储能器" : "Electrolytic Storage Unit";
                    assertTrue(
                            text.contains(
                                    "\"block.mhera.classic_electrolyzer\": \""
                                            + storageUnitLabel
                                            + "\""),
                            target + " " + lang);
                    assertTrue(
                            text.contains("\"gui.mhera.jei.classic_electrolyzer\""),
                            target + " " + lang);
                }

                // 14 transparent cutout pipe textures + culled cutout pipe models
                for (String rel : pipeTextures) {
                    var entry = jar.getJarEntry("assets/mhera/textures/blocks/transport/" + rel);
                    assertNotNull(entry, target + ": missing " + rel);
                    try (var stream = jar.getInputStream(entry)) {
                        var image = ImageIO.read(stream);
                        assertNotNull(image, target + ": unreadable " + rel);
                        assertTrue(image.getColorModel().hasAlpha(), target + ": alpha " + rel);
                    }
                }
                String pipeModel =
                        readEntry(
                                jar,
                                "assets/mhera/models/block/transport/bronze_item_small_east.json");
                assertTrue(pipeModel.contains("\"minecraft:cutout\""), target + ": cutout model");
                String northArmModel =
                        readEntry(
                                jar,
                                "assets/mhera/models/block/transport/bronze_item_small_north.json");
                assertTrue(
                        northArmModel.contains("\"minecraft:cutout\""),
                        target + ": north arm cutout");
                assertFalse(
                        northArmModel.contains("\"south\""),
                        target + ": north pipe arm must cull its inner south face");
                String coreModel =
                        readEntry(
                                jar,
                                "assets/mhera/models/block/transport/bronze_item_small_core_north.json");
                assertTrue(coreModel.contains("\"minecraft:cutout\""), target + ": core cutout");

                // Waterlogged mining pipe blockstates
                for (String miningPipe : List.of("mining_pipe", "mining_pipe_tip")) {
                    String stateJson =
                            readEntry(jar, "assets/mhera/blockstates/" + miningPipe + ".json");
                    assertTrue(
                            stateJson.contains("\"waterlogged=false\""),
                            target + ": " + miningPipe + " missing waterlogged=false");
                    assertTrue(
                            stateJson.contains("\"waterlogged=true\""),
                            target + ": " + miningPipe + " missing waterlogged=true");
                }

                // Standard c:/forge: tags
                for (String tagPath : (forge ? forgeCommonTags : neoCommonTags)) {
                    assertNotNull(jar.getJarEntry(tagPath), target + ": missing " + tagPath);
                }
                String commonNs = forge ? "forge" : "c";
                String bronzeBoots = readEntry(jar, recipeDir + "bronze_boots.json");
                assertTrue(
                        bronzeBoots.contains(commonNs + ":ingots/bronze"),
                        target + ": bronze_boots must use common bronze ingot tag");
                String insulatedCopper = readEntry(jar, recipeDir + "insulated_copper_cable.json");
                assertTrue(
                        insulatedCopper.contains(commonNs + ":rubbers"),
                        target + ": insulated_copper_cable must use common rubbers tag");
                String smeltTin = readEntry(jar, recipeDir + "tin_ingot_from_raw_tin.json");
                assertTrue(
                        smeltTin.contains(commonNs + ":raw_materials/tin"),
                        target + ": tin smelting must use common raw_materials/tin tag");

                // Compat plugins
                for (String compat : compatClasses) {
                    assertNotNull(jar.getJarEntry(compat), target + ": missing " + compat);
                }
                String wthit = readEntry(jar, "wthit_plugins.json");
                assertTrue(wthit.contains("\"entrypoints\""), target);
                assertFalse(wthit.contains("\"initializer\""), target);
                assertTrue(wthit.contains("MheraWthitCommonPlugin"), target);
                assertTrue(wthit.contains("MheraWthitClientPlugin"), target);
            }
        }
    }

    @Test
    void kineticTransmitterShipsAcrossAllFiveTargets() throws IOException {
        assertEquals(CreativeCategory.POWER, CreativeCategory.forItem("kinetic_transmitter"));
        for (String target : requiredProperty("mhera.targets").split(",")) {
            boolean forge = target.equals("1.19.2") || target.equals("1.20.1");
            boolean modern = target.startsWith("26.");
            String recipes = forge ? "data/mhera/recipes/" : "data/mhera/recipe/";
            String loot =
                    forge ? "data/mhera/loot_tables/blocks/" : "data/mhera/loot_table/blocks/";
            String pickaxeTag =
                    "data/minecraft/tags/"
                            + (forge ? "blocks" : "block")
                            + "/mineable/pickaxe.json";
            try (var jar = new JarFile(requiredProperty("mhera.target." + target + ".jar"))) {
                assertNotNull(
                        jar.getJarEntry("com/machinera/mhera/content/KineticTransmitter.class"),
                        target);
                String recipe = readEntry(jar, recipes + "kinetic_transmitter.json");
                assertTrue(recipe.contains("\"mhera:kinetic_transmitter\""), target);
                assertTrue(recipe.contains("mhera:iron_shaft"), target);
                assertTrue(recipe.contains("mhera:machine"), target);
                assertTrue(
                        readEntry(jar, loot + "kinetic_transmitter.json")
                                .contains("\"mhera:kinetic_transmitter\""),
                        target);
                assertTrue(
                        readEntry(jar, pickaxeTag).contains("\"mhera:kinetic_transmitter\""),
                        target);
                String relocTag =
                        forge
                                ? "data/forge/tags/blocks/relocation_not_supported.json"
                                : "data/c/tags/block/relocation_not_supported.json";
                assertTrue(
                        readEntry(jar, relocTag).contains("\"mhera:kinetic_transmitter\""), target);
                String blockstate =
                        readEntry(jar, "assets/mhera/blockstates/kinetic_transmitter.json");
                for (String dir : List.of("north", "south", "east", "west", "up", "down")) {
                    assertTrue(blockstate.contains("\"facing=" + dir + ",active=false\""), target);
                    assertTrue(blockstate.contains("\"facing=" + dir + ",active=true\""), target);
                }
                assertNotNull(
                        jar.getJarEntry("assets/mhera/models/item/kinetic_transmitter.json"),
                        target);
                if (modern) {
                    assertNotNull(
                            jar.getJarEntry("assets/mhera/items/kinetic_transmitter.json"), target);
                }
                for (String lang : List.of("en_us", "zh_cn")) {
                    String labels = readEntry(jar, "assets/mhera/lang/" + lang + ".json");
                    assertTrue(labels.contains("\"block.mhera.kinetic_transmitter\""), target);
                    assertTrue(labels.contains("\"item.mhera.kinetic_transmitter\""), target);
                    assertNotNull(
                            jar.getJarEntry(
                                    "assets/mhera/era_wiki/entries/"
                                            + lang
                                            + "/kinetic_transmitter.json"),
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
