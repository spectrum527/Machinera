package com.machinera.mhera.content;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** Reload and yield checks using the same TSV definitions as the server. */
final class OreProcessingTest {
    private static final class Tags implements RecipePresenceFilter {
        final Map<String, List<String>> members = new LinkedHashMap<>();

        @Override
        public boolean isModLoaded(String id) {
            return !id.equals("missing");
        }

        @Override
        public boolean itemExists(String id) {
            return !id.startsWith("missing:");
        }

        @Override
        public boolean fluidExists(String id) {
            return true;
        }

        @Override
        public boolean itemTagHasEntries(String name) {
            return members.containsKey(name);
        }

        @Override
        public boolean fluidTagHasEntries(String name) {
            return false;
        }

        @Override
        public List<String> itemTagMembers(String name) {
            return members.getOrDefault(name, List.of());
        }
    }

    @Test
    void allMetalsUseRealTagsAndNeitherIngotNorCreateCrushedOreDoubles() {
        var tags = new Tags();
        for (String metal : CompatMaterialVisibility.METALS) {
            tags.members.put(
                    "forge:ingots/" + metal,
                    List.of("a:ingot", "thermal:" + metal + "_ingot", "mekanism:ingot_" + metal));
            tags.members.put(
                    "c:raw_materials/" + metal,
                    List.of(
                            "src:raw_" + metal,
                            "create:crushed_raw_" + metal,
                            "mekanism:ingot_" + metal));
            tags.members.put(
                    "c:crushed_raw_materials/" + metal,
                    List.of("mhera:crushed_" + metal, "create:crushed_raw_" + metal));
            tags.members.put("c:purified_ores/" + metal, List.of("mhera:purified_" + metal));
            tags.members.put("c:tiny_dusts/" + metal, List.of("mhera:small_" + metal + "_dust"));
        }
        var diagnostics = new ArrayList<String>();
        var catalog = CompatMaterialVisibility.resolve(tags, List.of(), diagnostics::add);
        assertEquals(3, catalog.ingots().size());
        assertEquals(9, catalog.smelting().size());
        assertTrue(diagnostics.stream().anyMatch(s -> s.contains("cannot double")));
        for (String metal : CompatMaterialVisibility.METALS) {
            String dust = "mhera:" + metal + "_dust";
            assertEquals("mekanism:ingot_" + metal, catalog.smelting().get(dust));
            var macerating = catalog.forMachine("macerator");
            assertEquals(1, macerating.get("mekanism:ingot_" + metal).processing().outputCount());
            assertEquals(
                    1, macerating.get("create:crushed_raw_" + metal).processing().outputCount());
            var crush = macerating.get("src:raw_" + metal).processing();
            var wash = catalog.forMachine("ore_washer").get(crush.output());
            var spin = catalog.forMachine("centrifuge").get(wash.outputs().get(0).id());
            var shortcut = catalog.forMachine("centrifuge").get(crush.output());
            var compress =
                    catalog.forMachine("compressor").get(wash.outputs().get(1).id()).processing();
            int runs = 9 * crush.outputCount();
            assertEquals(18, runs);
            assertEquals(1800, runs * wash.requirements().get("amount"));
            assertEquals(3, wash.outputs().size());
            assertEquals("mhera:stone_dust", wash.outputs().get(2).id());
            assertEquals(dust, spin.outputs().get(0).id());
            assertEquals(dust, compress.output());
            assertEquals(2, shortcut.outputs().size());
            assertEquals("mhera:stone_dust", shortcut.outputs().get(1).id());
            int presses = runs * wash.outputs().get(1).count() / compress.inputCount();
            assertEquals(
                    22, runs * spin.outputs().get(0).count() + presses * compress.outputCount());
            assertEquals(2_335_200, 9 * 2400 + runs * (32000 + 96000) + presses * 2400);
        }
    }

    @Test
    void removedProviderHidesButDoesNotUnregisterMaterials() {
        var tags = new Tags();
        tags.members.put("c:raw_materials/osmium", List.of("mod:raw_osmium"));
        tags.members.put("c:crushed_raw_materials/osmium", List.of("mhera:crushed_osmium"));
        var previous = CompatMaterialVisibility.current();
        try {
            for (boolean enabled : List.of(false, true, false, true)) {
                tags.members.put(
                        "forge:ingots/osmium", enabled ? List.of("other:osmium") : List.of());
                var catalog = CompatMaterialVisibility.resolve(tags, List.of(), unused -> {});
                CompatMaterialVisibility.publish(catalog);
                assertEquals(enabled, catalog.visible("mhera:crushed_osmium"));
                assertEquals(
                        enabled, ProcessingMachine.recipe("macerator", "mod:raw_osmium") != null);
                assertTrue(catalog.visible("mhera:silver_dust"));
                assertTrue(catalog.visible("mhera:sulfur_dust"));
                assertEquals(12, CompatMaterialVisibility.itemIds().size());
            }
        } finally {
            CompatMaterialVisibility.publish(previous);
        }
    }

    @Test
    void invalidResultInvalidatesWholeRecipeAndOverridesAreReversible() {
        var tags = new Tags();
        tags.members.put("c:gems/fluorite", List.of("create:fluorite", "mekanism:fluorite"));
        tags.members.put("forge:ores/fluorite", List.of("mod:ore"));
        String id = "pack:mhera_recipes/ore_washer/sample";
        String json =
                """
                {"input":{"item":"mod:input"},"water_mb":200,
                "outputs":[{"output_tag":"c:gems/fluorite","count":2},{"item":"missing:dust"}]}
                """;
        assertThrows(
                IllegalArgumentException.class,
                () ->
                        MheraDataRecipes.parseProcessing(
                                "ore_washer", id, json.replace("missing:dust", "#c:dusts/tin")));
        var bad = MheraDataRecipes.parseProcessing("ore_washer", id, json);
        var catalog = CompatMaterialVisibility.resolve(tags, List.of(bad), ignored -> {});
        assertTrue(catalog.forMachine("ore_washer").isEmpty());
        assertEquals(
                "mekanism:fluorite",
                catalog.forMachine("macerator").get("mod:ore").processing().output());
        var good =
                MheraDataRecipes.parseProcessing(
                        "ore_washer", id, json.replace("missing:dust", "mod:dust"));
        var remove = MheraDataRecipes.parseProcessing("ore_washer", id, "{\"remove\":true}");
        assertEquals(
                1,
                CompatMaterialVisibility.resolve(tags, List.of(good), ignored -> {})
                        .forMachine("ore_washer")
                        .size());
        assertTrue(
                CompatMaterialVisibility.resolve(tags, List.of(good, remove), ignored -> {})
                        .forMachine("ore_washer")
                        .isEmpty());
        assertThrows(
                IllegalArgumentException.class,
                () ->
                        MheraDataRecipes.parseProcessing(
                                "ore_washer",
                                id,
                                json.replace("\"count\":2", "\"item\":\"mod:both\"")));
        assertThrows(
                IllegalArgumentException.class,
                () ->
                        MheraDataRecipes.parseProcessing(
                                "ore_washer", id, json.replace("\"count\":2", "\"count\":1.5")));
    }
}
