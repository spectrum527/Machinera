package com.machinera.mhera.crop;

import static org.junit.jupiter.api.Assertions.*;

import com.machinera.mhera.api.crop.CropCatalog;
import com.machinera.mhera.api.crop.HarvestResult.Output;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class CropCareRecipesTest {
    private static Map<String, Object> dose(int priority, int amount) {
        return Map.of(
                "schema", 1,
                "priority", priority,
                "inputs",
                        List.of(
                                Map.of("item", "orchard:compost", "count", 2),
                                Map.of("tag", "c:compost"),
                                Map.of("fluid", "orchard:tea", "amount", 125)),
                "cost", Map.of("machine_eu", 9),
                "effects",
                        List.of(
                                Map.of("type", "mhera:nutrients", "amount", amount),
                                Map.of("type", "mhera:hydration", "amount", 10)),
                "remainder", List.of(Map.of("item", "minecraft:bucket")));
    }

    @Test
    void sharedCareSourceResolvesSolidTagAndLiquidWithoutDuplicatingContainers() {
        var catalog = CropCatalog.load(Map.of("orchard:care/blend", dose(1, 35)), "mhera:standard");
        var recipes = catalog.care();
        var solid = recipes.item("orchard:compost", tag -> true);
        assertEquals(2, solid.quantity());
        assertEquals("orchard:blend", solid.id());
        assertEquals(9, solid.cost());
        assertEquals(35, solid.nutrients());
        assertEquals(10, solid.hydration());
        assertEquals(0, solid.protection());
        assertEquals(List.of(new Output("minecraft:bucket", 1)), solid.remainders());
        assertEquals(1, recipes.item("other:leaves", "c:compost"::equals).quantity());
        assertNull(recipes.item("other:leaves", tag -> false));
        var fluid = recipes.fluids().get("orchard:tea");
        assertEquals(125, fluid.quantity());
        assertEquals(solid.id(), fluid.id());
        assertTrue(fluid.remainders().isEmpty());
        assertThrows(UnsupportedOperationException.class, recipes.fluids()::clear);
    }

    @Test
    void recipeSelectionIsStableAndSnapshotsAreIsolated() {
        var definitions = new LinkedHashMap<String, Map<String, Object>>();
        definitions.put("z:care/first", dose(8, 55));
        definitions.put("a:care/same", dose(8, 40));
        definitions.put("a:care/lower", dose(3, 75));
        var catalog = CropCatalog.load(definitions, "mhera:standard");
        assertEquals("a:same", catalog.care().item("orchard:compost", tag -> false).id());
        assertEquals("a:same", catalog.care().fluids().get("orchard:tea").id());
        definitions.clear();
        var next = CropCatalog.load(definitions, "mhera:standard");
        assertNull(next.care().item("orchard:compost", tag -> false));
        assertTrue(next.care().fluids().isEmpty());
        assertEquals(40, catalog.care().fluids().get("orchard:tea").nutrients());
    }

    @Test
    void invalidDosesRejectTheWholeCandidateWithTheSourceId() {
        for (var override :
                List.of(
                        Map.of("effects", List.of()),
                        Map.of("effects", List.of(Map.of("type", "mhera:unknown", "amount", 1))),
                        Map.of(
                                "effects",
                                List.of(Map.of("type", "mhera:hydration", "amount", 201))),
                        Map.of("inputs", List.of(Map.of("fluid", "orchard:tea", "amount", 0))),
                        Map.of("inputs", List.of(Map.of("fluid", "orchard:tea", "amount", 4001))),
                        Map.of("inputs", List.of(Map.of("item", "orchard:pulp", "count", 0.5))),
                        Map.of(
                                "inputs",
                                List.of(Map.of("item", "orchard:pulp", "tag", "c:compost"))),
                        Map.of("cost", Map.of("machine_eu", -1)),
                        Map.of("remainder", List.of(Map.of("item", "bad ID"))))) {
            var bad = new LinkedHashMap<>(dose(1, 11));
            bad.putAll(override);
            var failure =
                    assertThrows(
                            IllegalArgumentException.class,
                            () -> CropCatalog.load(Map.of("x:care/broken", bad), "mhera:standard"));
            assertTrue(failure.getMessage().contains("x:broken"), failure.getMessage());
        }
    }
}
