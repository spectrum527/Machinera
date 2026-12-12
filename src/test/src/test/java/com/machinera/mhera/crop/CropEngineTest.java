package com.machinera.mhera.crop;

import static org.junit.jupiter.api.Assertions.*;

import com.machinera.mhera.api.MachineraExtensionProvider;
import com.machinera.mhera.api.MachineraExtensions;
import com.machinera.mhera.api.crop.ActionResult;
import com.machinera.mhera.api.crop.BreedingResult;
import com.machinera.mhera.api.crop.CropCatalog;
import com.machinera.mhera.api.crop.CropContext;
import com.machinera.mhera.api.crop.CropEngine;
import com.machinera.mhera.api.crop.CropEnvironment;
import com.machinera.mhera.api.crop.CropGenome;
import com.machinera.mhera.api.crop.CropModifier;
import com.machinera.mhera.api.crop.CropRandom;
import com.machinera.mhera.api.crop.CropRegistrar;
import com.machinera.mhera.api.crop.GrowthResult;
import com.machinera.mhera.api.crop.HarvestResult;
import com.machinera.mhera.api.crop.PlotSnapshot;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

final class CropEngineTest {
    private static final String FRAME = "mhera:crop_stick";
    private static final String STANDARD = "mhera:standard";
    private static final String WHEAT = "mhera:wheat";
    private static final String REED = "mhera:reed";
    private static final String STICKY = "mhera:sticky_reed";
    private static final String WEED = "mhera:weed";
    private static final List<String> GENES =
            List.of("mhera:growth", "mhera:gain", "mhera:resistance");
    private static final CropRandom NO_RANDOM =
            bound -> {
                throw new AssertionError("Unexpected random draw " + bound);
            };

    @AfterEach
    void reset() {
        MachineraExtensions.resetForTest();
    }

    private static Map<String, Object> data(Object... params) {
        var values = new LinkedHashMap<String, Object>();
        values.put("schema", 1);
        for (int i = 0; i < params.length; i += 2) values.put((String) params[i], params[i + 1]);
        return values;
    }

    private static Map<String, Map<String, Object>> builtins() {
        var files = new LinkedHashMap<String, Map<String, Object>>();
        files.put("mhera:frames/crop_stick", data("material", FRAME));
        for (String trait : GENES)
            files.put(
                    "mhera:traits/" + trait.substring(6),
                    data(
                            "type",
                            "mhera:int",
                            "default",
                            1,
                            "range",
                            List.of(0, 31),
                            "inherit",
                            "mhera:mean_round",
                            "mutation",
                            Map.of("chance", 1, "delta", List.of(-1, 1))));
        files.put(
                "mhera:species/wheat",
                data(
                        "tier",
                        1,
                        "stages",
                        8,
                        "traits",
                        GENES,
                        "tier_pool",
                        true,
                        "seeds",
                        List.of("minecraft:wheat_seeds"),
                        "harvest",
                        Map.of(
                                "outputs",
                                List.of(Map.of("item", "minecraft:wheat", "count", 1)),
                                "regrow_stage",
                                2,
                                "scale_gain",
                                true)));
        files.put(
                "mhera:species/reed",
                data("tier", 2, "stages", 3, "traits", GENES, "tier_pool", true));
        files.put(
                "mhera:species/sticky_reed",
                data("tier", 4, "stages", 4, "traits", GENES, "tier_pool", true));
        files.put("mhera:species/weed", data("stages", 5, "weed", true, "traits", GENES));
        return files;
    }

    private static PlotSnapshot empty(String frame) {
        return new PlotSnapshot(null, frame, true, 0, 0, 0, 0, 0, 0, CropGenome.EMPTY);
    }

    private static PlotSnapshot ripe(String id) {
        int age = WEED.equals(id) ? 4 : REED.equals(id) ? 2 : 7;
        return new PlotSnapshot(
                id,
                FRAME,
                false,
                age,
                0,
                0,
                0,
                0,
                4,
                new CropGenome(
                        Map.of("mhera:growth", "31", "mhera:gain", "0", "mhera:resistance", "11")));
    }

    private static CropContext context(
            CropCatalog catalog, PlotSnapshot plot, PlotSnapshot... neighbors) {
        return new CropContext(
                catalog,
                plot,
                new CropEnvironment(
                        12,
                        4,
                        "minecraft:farmland",
                        "minecraft:dirt",
                        "minecraft:swamp",
                        "minecraft:overworld",
                        true,
                        t -> false,
                        t -> false),
                (x, y, z) -> {
                    int i = x == 1 ? 1 : x == -1 ? 3 : z == -1 ? 0 : 2;
                    return i < neighbors.length ? neighbors[i] : null;
                });
    }

    private static CropRandom draws(int... values) {
        var count = new AtomicInteger();
        return bound -> {
            var value = values[count.getAndIncrement()];
            assertTrue(value >= 0 && value < bound, "Expected a valid draw for " + bound);
            return value;
        };
    }

    @Test
    void builtInProbabilityPathsPreserveRandomDrawOrderAndClamping() {
        var catalog = CropCatalog.load(builtins(), STANDARD);
        var ctx = context(catalog, empty(FRAME), ripe(REED), ripe(WHEAT));
        var sticky = CropEngine.breed(ctx, draws(0, 0, 0, 2, 1, 2, 0, 1));
        assertEquals(STICKY, sticky.speciesId());
        assertEquals(
                Map.of("mhera:growth", "31", "mhera:gain", "0", "mhera:resistance", "11"),
                sticky.genome().values());
        assertEquals(REED, CropEngine.breed(ctx, draws(0, 0, 0, 1, 1, 1, 1, 1)).speciesId());
        assertEquals(WHEAT, CropEngine.breed(ctx, draws(0, 0, 0, 1, 0, 1, 1, 1)).speciesId());
        // Tier pool for reed + wheat includes reed and sticky reed in that order.
        assertEquals(STICKY, CropEngine.breed(ctx, draws(0, 0, 0, 2, 0, 1, 1, 1, 1)).speciesId());
        assertEquals(WEED, CropEngine.breed(ctx, draws(2, 0)).speciesId());
        assertFalse(CropEngine.breed(ctx, draws(1, 119)).produced());
    }

    @Test
    void emptyTierPoolDoesNotDrawZeroAndWeedsAreNotParents() {
        var files = builtins();
        files.values().forEach(data -> data.remove("tier_pool"));
        var catalog = CropCatalog.load(files, STANDARD);
        assertFalse(
                CropEngine.breed(
                                context(catalog, empty(FRAME), ripe(WHEAT), ripe(WHEAT)),
                                draws(0, 0, 0, 4))
                        .produced());
        assertFalse(
                CropEngine.breed(
                                context(catalog, empty(FRAME), ripe(WHEAT), ripe(WEED)), draws(119))
                        .produced());
    }

    @Test
    void growthAndHarvestPreserveCareDecayYieldAndConditionalSeedReturn() {
        var catalog = CropCatalog.load(builtins(), STANDARD);
        var plot =
                new PlotSnapshot(
                        WHEAT,
                        FRAME,
                        false,
                        3,
                        16,
                        100,
                        200,
                        5,
                        2,
                        new CropGenome(Map.of("mhera:growth", "1", "mhera:gain", "31")));
        var ctx = context(catalog, plot);
        assertEquals(new GrowthResult(4, 7, 99, 199, 4, null), CropEngine.grow(ctx, draws(0)));
        assertTrue(CropEngine.harvest(ctx, true, NO_RANDOM).dropSeed());
        assertTrue(CropEngine.harvest(ctx, false, NO_RANDOM).outputs().isEmpty());
        var mature =
                context(
                        catalog,
                        new PlotSnapshot(WHEAT, FRAME, false, 7, 0, 0, 0, 0, 0, plot.genome()));
        var result = CropEngine.harvest(mature, false, NO_RANDOM);
        assertEquals(2, result.regrowStage());
        assertEquals(List.of(new HarvestResult.Output("minecraft:wheat", 16)), result.outputs());
        assertFalse(result.dropSeed());
        assertTrue(CropEngine.harvest(mature, true, NO_RANDOM).dropSeed());
    }

    @Test
    void substrateRuleOnlyRestrictsTheFinalStepAndCanUseTags() {
        var files = builtins();
        files.put(
                "demo:species/gold",
                data(
                        "stages",
                        3,
                        "growth",
                        Map.of(
                                "support",
                                "minecraft:gold_block",
                                "support_tag",
                                "c:storage_blocks/gold")));
        var catalog = CropCatalog.load(files, STANDARD);
        var near =
                new PlotSnapshot("demo:gold", FRAME, false, 1, 200, 1, 3, 0, 0, CropGenome.EMPTY);
        var blocked = context(catalog, near);
        assertEquals(1, CropEngine.grow(blocked, NO_RANDOM).age());
        var tagged =
                new CropEnvironment(
                        14,
                        4,
                        "minecraft:farmland",
                        "other:gold",
                        "minecraft:plains",
                        "minecraft:overworld",
                        false,
                        t -> false,
                        t -> t.equals("c:storage_blocks/gold"));
        assertEquals(
                2,
                CropEngine.grow(new CropContext(catalog, near, tagged, blocked.nearby()), draws(0))
                        .age());
        var early =
                new PlotSnapshot("demo:gold", FRAME, false, 0, 200, 1, 3, 0, 0, CropGenome.EMPTY);
        assertEquals(1, CropEngine.grow(context(catalog, early), draws(0)).age());
    }

    @Test
    void matureWeedsCannotOverwriteRemovedSpeciesOrProtectedNeighbors() {
        var catalog = CropCatalog.load(builtins(), STANDARD);
        var missing = ripe("gone:plant");
        var protectedPlot =
                new PlotSnapshot(WHEAT, FRAME, false, 1, 0, 0, 0, 10, 0, CropGenome.EMPTY);
        assertNull(
                CropEngine.grow(context(catalog, ripe(WEED), missing), draws(0, 0)).propagation());
        assertNull(
                CropEngine.grow(context(catalog, ripe(WEED), protectedPlot), draws(0, 0))
                        .propagation());
        var spread =
                CropEngine.grow(context(catalog, ripe(WEED), empty(FRAME)), draws(0, 0))
                        .propagation();
        assertEquals(
                new GrowthResult.Propagation(0, 0, -1, WEED, catalog.defaultGenome(WEED)), spread);
    }

    @Test
    void declarativeCrossUsesDistinctParentsAndOnlyChildTraits() {
        var files = builtins();
        files.put(
                "orchard:traits/flower",
                data("type", "mhera:enum", "values", List.of("blue", "white"), "default", "blue"));
        files.put(
                "orchard:traits/drought",
                data(
                        "type",
                        "mhera:int",
                        "range",
                        List.of(0, 100),
                        "default",
                        20,
                        "visible_at",
                        7));
        files.put(
                "orchard:species/rain",
                data("stages", 12, "traits", List.of("orchard:drought", "orchard:flower")));
        files.put(
                "orchard:rules/rain",
                data(
                        "stage",
                        "breeding",
                        "when",
                        Map.of("type", "mhera:raining"),
                        "algorithm",
                        "mhera:fixed_cross",
                        "params",
                        Map.of(
                                "parents",
                                List.of(WHEAT, WHEAT, REED),
                                "offspring",
                                "orchard:rain")));
        var catalog = CropCatalog.load(files, STANDARD);
        assertFalse(
                CropEngine.breed(context(catalog, empty(FRAME), ripe(WHEAT), ripe(REED)), NO_RANDOM)
                        .produced());
        var result =
                CropEngine.breed(
                        context(catalog, empty(FRAME), ripe(WHEAT), ripe(REED), ripe(WHEAT)),
                        NO_RANDOM);
        assertEquals(
                Map.of("orchard:drought", "20", "orchard:flower", "blue"),
                result.genome().values());
        assertEquals(7, catalog.species("orchard:rain").scanLevels());
        assertEquals(11, catalog.species("orchard:rain").maxAge());
        assertEquals(result.genome(), catalog.defaultGenome("orchard:rain"));
    }

    private static void registerChoices() {
        CropRegistrar.register(
                "fixture",
                r -> {
                    r.breeding(
                            "fixture:wheat",
                            p ->
                                    (ctx, random) ->
                                            BreedingResult.offspring(
                                                    WHEAT, ctx.catalog().defaultGenome(WHEAT)));
                    r.breeding(
                            "fixture:reed",
                            p ->
                                    (ctx, random) ->
                                            BreedingResult.offspring(
                                                    REED, ctx.catalog().defaultGenome(REED)));
                    r.breeding("fixture:none", p -> (ctx, random) -> BreedingResult.NONE);
                });
    }

    @Test
    void frameBindingOverridesRulesUnlessExplicitlyPermittedAndOnlyOneAlgorithmRuns() {
        registerChoices();
        var files = builtins();
        files.put("orchard:profiles/classic", data("defaults", Map.of("breeding", "fixture:reed")));
        files.put("orchard:frames/trio", data("algorithms", Map.of("breeding", "fixture:none")));
        files.put(
                "orchard:rules/rain",
                data(
                        "stage",
                        "breeding",
                        "when",
                        Map.of("type", "mhera:raining"),
                        "algorithm",
                        "fixture:wheat"));
        var catalog = CropCatalog.load(files, "orchard:classic");
        var frame = empty("orchard:trio");
        assertFalse(CropEngine.breed(context(catalog, frame), NO_RANDOM).produced());
        files.get("orchard:frames/trio").put("allow_override", List.of("breeding"));
        var override = CropCatalog.load(files, "orchard:classic");
        assertEquals(WHEAT, CropEngine.breed(context(override, frame), NO_RANDOM).speciesId());
        files.remove("orchard:rules/rain");
        var dry = CropCatalog.load(files, "orchard:classic");
        assertFalse(CropEngine.breed(context(dry, frame), NO_RANDOM).produced());
        assertEquals(REED, CropEngine.breed(context(dry, empty(FRAME)), NO_RANDOM).speciesId());
        // Each revision is isolated from later edits and from registration reset.
        CropRegistrar.resetForTest();
        assertFalse(CropEngine.breed(context(catalog, frame), NO_RANDOM).produced());
        assertEquals(WHEAT, CropEngine.breed(context(override, frame), NO_RANDOM).speciesId());
    }

    @Test
    void missingProviderPausesOnlyItsFrameEvenIfOtherRulesMatch() {
        var files = builtins();
        files.put(
                "orchard:frames/trio",
                data(
                        "algorithms", Map.of("breeding", "fixture:none"),
                        "allow_override", List.of("breeding")));
        files.put(
                "orchard:rules/any",
                data("stage", "breeding", "algorithm", "mhera:default_breeding"));
        var absent = CropCatalog.load(files, STANDARD);
        assertFalse(absent.frameAvailable("orchard:trio"));
        assertTrue(absent.frameAvailable(FRAME));
        assertFalse(
                CropEngine.breed(
                                context(absent, empty("orchard:trio"), ripe(WHEAT), ripe(REED)),
                                NO_RANDOM)
                        .produced());
        registerChoices();
        assertTrue(CropCatalog.load(files, STANDARD).frameAvailable("orchard:trio"));
        assertFalse(absent.frameAvailable("orchard:trio"));
        files.get("mhera:species/wheat")
                .put("inheritance", Map.of("algorithm", "missing:genetics"));
        var missingInheritance = CropCatalog.load(files, STANDARD);
        assertFalse(missingInheritance.species(WHEAT).available());
        assertTrue(missingInheritance.species(REED).available());
    }

    @Test
    void stableOrderAndExplicitWeightBoundariesRegardlessOfRegistrationOrder() {
        registerChoices();
        var files = builtins();
        var rain = data("stage", "breeding", "priority", 10, "algorithm", "fixture:wheat");
        var swamp = data("stage", "breeding", "priority", 10, "algorithm", "fixture:reed");
        files.put("b:rules/swamp", swamp);
        files.put("a:rules/rain", rain);
        assertEquals(WHEAT, choice(files, NO_RANDOM));
        files.remove("b:rules/swamp");
        files.put("b:rules/swamp", swamp);
        assertEquals(WHEAT, choice(files, NO_RANDOM));
        swamp.put("priority", 20);
        assertEquals(REED, choice(files, NO_RANDOM));
        swamp.put("priority", 10);
        files.put(
                "pack:groups/wet",
                data(
                        "stage",
                        "breeding",
                        "priority",
                        10,
                        "members",
                        List.of(
                                Map.of("rule", "b:swamp", "weight", 1),
                                Map.of("rule", "a:rain", "weight", 3))));
        for (int i = 0; i < 4; i++) assertEquals(i < 3 ? WHEAT : REED, choice(files, draws(i)));
        rain.put("when", Map.of("type", "mhera:light", "min", 14));
        assertEquals(REED, choice(files, NO_RANDOM));
        swamp.put("when", Map.of("type", "mhera:light", "min", 14));
        assertNull(choice(files, draws(119)));
    }

    private static String choice(Map<String, Map<String, Object>> files, CropRandom random) {
        return CropEngine.breed(context(CropCatalog.load(files, STANDARD), empty(FRAME)), random)
                .speciesId();
    }

    @Test
    void malformedDataRejectedAndMissingDefinitionsCanReturnWithoutLosingValues() {
        var files = builtins();
        var old = CropCatalog.load(files, STANDARD);
        var saved = ripe(WHEAT).genome();
        var trait = files.remove("mhera:traits/gain");
        var paused = CropCatalog.load(files, STANDARD);
        assertFalse(paused.available(WHEAT, saved));
        assertFalse(paused.unresolved().isEmpty());
        files.put("mhera:traits/gain", trait);
        assertTrue(CropCatalog.load(files, STANDARD).available(WHEAT, saved));
        files.get("mhera:species/wheat").put("traits", List.of());
        var revised = CropCatalog.load(files, STANDARD);
        assertTrue(revised.available(WHEAT, saved));
        assertEquals(CropGenome.EMPTY, revised.defaultGenome(WHEAT));
        assertEquals(3, saved.values().size());
        assertFalse(old.available(WHEAT, new CropGenome(Map.of("mhera:gain", "pale"))));
        assertThrows(
                UnsupportedOperationException.class, () -> old.data("species").get(WHEAT).clear());
        files.get("mhera:species/reed").put("stages", 0);
        var ex =
                assertThrows(
                        IllegalArgumentException.class, () -> CropCatalog.load(files, STANDARD));
        assertTrue(ex.getMessage().contains("mhera:reed"));
        assertEquals(2, old.species(REED).maxAge());
    }

    @Test
    void duplicateGroupMembershipZeroWeightOverflowAndForeignStagesAreRejected() {
        registerChoices();
        var files = builtins();
        files.put("a:rules/rain", data("stage", "breeding", "algorithm", "fixture:wheat"));
        files.put("a:rules/wet", data("stage", "breeding", "algorithm", "fixture:reed"));
        for (var members :
                List.of(
                        List.of(Map.of("rule", "a:rain", "weight", 0)),
                        List.of(Map.of("rule", "a:rain"), Map.of("rule", "a:rain")),
                        List.of(
                                Map.of("rule", "a:rain", "weight", Integer.MAX_VALUE),
                                Map.of("rule", "a:wet", "weight", 1)),
                        List.of(Map.of("rule", "a:pool")))) {
            files.put("a:groups/pool", data("stage", "breeding", "members", members));
            assertThrows(IllegalArgumentException.class, () -> CropCatalog.load(files, STANDARD));
        }
        files.put(
                "a:groups/pool",
                data("stage", "growth", "members", List.of(Map.of("rule", "a:rain"))));
        assertThrows(IllegalArgumentException.class, () -> CropCatalog.load(files, STANDARD));
    }

    public static final class FaultyProvider implements MachineraExtensionProvider {
        @Override
        public String id() {
            return "faulty";
        }

        @Override
        public void register() {}

        @Override
        public void registerCrops(CropRegistrar r) {
            r.defaults("species", "fixture:ghost", data("stages", 2));
            r.breeding("orchard:three_parent", params -> (ctx, rng) -> BreedingResult.NONE);
            throw new IllegalStateException("rollback");
        }
    }

    public static final class OrchardProvider implements MachineraExtensionProvider {
        private static final AtomicInteger calls = new AtomicInteger();

        @Override
        public String id() {
            return "orchard";
        }

        @Override
        public void register() {}

        @Override
        public void registerCrops(CropRegistrar r) {
            r.defaults(
                    "species",
                    "orchard:rain",
                    data("stages", 9, "traits", List.of("orchard:flower")));
            r.defaults(
                    "traits", "orchard:flower", data("type", "orchard:color", "default", "BLUE"));
            r.traitType("orchard:color", (spec, text) -> text.toLowerCase(java.util.Locale.ROOT));
            r.condition("orchard:storm", params -> ctx -> ctx.environment().raining());
            r.breeding(
                    "orchard:three_parent",
                    params ->
                            (ctx, rng) -> {
                                calls.incrementAndGet();
                                // Use three immature neighbors. The host must not select two ripe
                                // parents first.
                                var parents = ctx.neighbors();
                                if (parents.size() != 3) return BreedingResult.NONE;
                                var genome = CropEngine.inherit(ctx, parents, "orchard:rain", rng);
                                return BreedingResult.offspring("orchard:rain", genome);
                            });
        }
    }

    @Test
    void serviceLoaderRollsBackOnlyFailedCropBatchAndPreservesNextProvider(@TempDir Path directory)
            throws Exception {
        OrchardProvider.calls.set(0);
        Path file =
                directory.resolve(
                        "META-INF/services/" + MachineraExtensionProvider.class.getName());
        Files.createDirectories(file.getParent());
        Files.write(file, List.of(FaultyProvider.class.getName(), OrchardProvider.class.getName()));
        var failed = new ArrayList<String>();
        try (var loader =
                new URLClassLoader(
                        new URL[] {directory.toUri().toURL()}, getClass().getClassLoader())) {
            var loaded = MachineraExtensions.loadFrom(loader, (id, t) -> failed.add(id));
            assertEquals(List.of("orchard"), loaded);
        }
        assertEquals(List.of("faulty"), failed);
        var files = builtins();
        files.put(
                "fixture:rules/trio",
                data(
                        "stage",
                        "breeding",
                        "algorithm",
                        "orchard:three_parent",
                        "when",
                        Map.of("type", "orchard:storm")));
        var catalog = CropCatalog.load(files, STANDARD);
        assertNull(catalog.species("fixture:ghost"));
        assertTrue(catalog.unresolved().isEmpty());
        var seedling = new PlotSnapshot(WHEAT, FRAME, false, 0, 0, 0, 0, 0, 0, CropGenome.EMPTY);
        assertFalse(
                CropEngine.breed(context(catalog, empty(FRAME), seedling, seedling), NO_RANDOM)
                        .produced());
        var offspring =
                CropEngine.breed(
                        context(catalog, empty(FRAME), seedling, seedling, seedling), NO_RANDOM);
        assertEquals("orchard:rain", offspring.speciesId());
        assertEquals(Map.of("orchard:flower", "blue"), offspring.genome().values());
        assertEquals(2, OrchardProvider.calls.get());

        var failure =
                assertThrows(
                        IllegalArgumentException.class,
                        () ->
                                CropRegistrar.register(
                                        "other",
                                        r -> {
                                            r.defaults("species", "other:ghost", data("stages", 1));
                                            r.breeding(
                                                    "orchard:three_parent",
                                                    params -> (ctx, rng) -> BreedingResult.NONE);
                                        }));
        assertTrue(
                failure.getMessage().contains("orchard") && failure.getMessage().contains("other"));
        assertNull(CropCatalog.load(files, STANDARD).species("other:ghost"));
        files.put("orchard:species/rain", data("stages", 12));
        assertEquals(11, CropCatalog.load(files, STANDARD).species("orchard:rain").maxAge());
    }

    @Test
    void growthHarvestInheritanceModifiersAndObserversAreSeparateAndComposable() {
        var calls = new ArrayList<String>();
        CropRegistrar.register(
                "greenhouse",
                r -> {
                    r.growth(
                            "greenhouse:instant",
                            params -> (ctx, rng) -> new GrowthResult(7, 0, 0, 0, 0, null));
                    r.inheritance(
                            "greenhouse:custom",
                            params ->
                                    (ctx, parents, child, rng) ->
                                            new CropGenome(Map.of("mhera:gain", "11")));
                    r.harvest(
                            "greenhouse:fruit",
                            params ->
                                    (ctx, broken, rng) ->
                                            new HarvestResult(
                                                    List.of(
                                                            new HarvestResult.Output(
                                                                    "minecraft:apple", 2),
                                                            new HarvestResult.Output(
                                                                    "minecraft:wheat", 1)),
                                                    1,
                                                    broken));
                    r.modifier(
                            "greenhouse:b",
                            new CropModifier() {
                                @Override
                                public ActionResult action(
                                        CropContext context,
                                        String action,
                                        String input,
                                        ActionResult current) {
                                    return new ActionResult(
                                            false,
                                            Map.of("cost", current.values().get("cost") + 1));
                                }
                            });
                    r.modifier(
                            "greenhouse:a",
                            new CropModifier() {
                                @Override
                                public ActionResult action(
                                        CropContext context,
                                        String action,
                                        String input,
                                        ActionResult current) {
                                    return new ActionResult(
                                            true, Map.of("cost", current.values().get("cost") * 2));
                                }
                            });
                    r.observer("greenhouse:trace", (ctx, id) -> calls.add(id));
                });
        var files = builtins();
        files.put(
                "greenhouse:profiles/override",
                data(
                        "defaults",
                        Map.of(
                                "growth",
                                "greenhouse:instant",
                                "harvest",
                                "greenhouse:fruit",
                                "inheritance",
                                "greenhouse:custom")));
        var catalog = CropCatalog.load(files, "greenhouse:override");
        var ctx =
                context(
                        catalog,
                        new PlotSnapshot(WHEAT, FRAME, false, 0, 0, 0, 0, 0, 0, CropGenome.EMPTY));
        assertEquals(7, CropEngine.grow(ctx, NO_RANDOM).age());
        var harvest = CropEngine.harvest(ctx, false, NO_RANDOM);
        assertEquals(2, harvest.outputs().size());
        assertEquals("minecraft:apple", harvest.outputs().get(0).item());
        assertEquals(
                11,
                CropEngine.inherit(ctx, List.of(ripe(WHEAT)), WHEAT, NO_RANDOM)
                        .integer("mhera:gain", -1));
        var veto = CropEngine.action(ctx, "plant", "minecraft:wheat_seeds", Map.of("cost", 10));
        assertFalse(veto.allowed());
        assertEquals(21, veto.values().get("cost"));
        assertTrue(calls.isEmpty());
        CropEngine.committed(ctx, "harvest");
        assertEquals(List.of("harvest"), calls);
    }

    @Test
    void integerDecimalBooleanAndEnumTypesValidateAndMixOnlyDeclaredValues() {
        var files = builtins();
        files.put(
                "garden:traits/sugar",
                data(
                        "type",
                        "mhera:decimal",
                        "range",
                        List.of(0, 1),
                        "default",
                        0.2,
                        "inherit",
                        "mhera:mean"));
        files.put(
                "garden:traits/lit",
                data(
                        "type",
                        "mhera:boolean",
                        "default",
                        false,
                        "inherit",
                        "mhera:first",
                        "mutation",
                        Map.of("chance", 1.0)));
        files.put(
                "garden:traits/color",
                data("type", "mhera:enum", "values", List.of("white", "pink"), "default", "white"));
        files.put(
                "garden:species/cane",
                data("stages", 3, "traits", List.of("garden:sugar", "garden:lit", "garden:color")));
        var catalog = CropCatalog.load(files, STANDARD);
        var zero =
                new CropGenome(
                        Map.of(
                                "garden:sugar",
                                "0.1",
                                "garden:lit",
                                "true",
                                "garden:color",
                                "pink"));
        var one =
                new CropGenome(
                        Map.of(
                                "garden:sugar",
                                "0.9",
                                "garden:lit",
                                "false",
                                "garden:color",
                                "white"));
        var parents =
                List.of(
                        new PlotSnapshot("garden:cane", FRAME, false, 2, 0, 0, 0, 0, 0, zero),
                        new PlotSnapshot("garden:cane", FRAME, false, 2, 0, 0, 0, 0, 0, one));
        var child =
                CropEngine.inherit(
                        context(catalog, empty(FRAME)), parents, "garden:cane", draws(0));
        assertEquals(
                Map.of("garden:sugar", "0.5", "garden:lit", "false", "garden:color", "pink"),
                child.values());
        assertFalse(
                catalog.available("garden:cane", new CropGenome(Map.of("garden:sugar", "NaN"))));
        assertFalse(catalog.available("garden:cane", new CropGenome(Map.of("garden:lit", "yes"))));
        assertFalse(
                catalog.available("garden:cane", new CropGenome(Map.of("garden:color", "violet"))));
        files.get("garden:traits/color").put("values", List.of("white", "white"));
        assertThrows(IllegalArgumentException.class, () -> CropCatalog.load(files, STANDARD));
    }

    @Test
    void seedAliasTagsAndUnknownDependenciesDoNotHideExistingDefinitions() {
        var files = builtins();
        files.put(
                "garden:species/cane",
                data("stages", 3, "seeds", List.of("#c:seeds", "garden:stem")));
        files.put(
                "garden:rules/optional",
                data("stage", "breeding", "algorithm", "gone:three_parent"));
        files.put(
                "garden:frames/trio", data("algorithms", Map.of("breeding", "gone:three_parent")));
        var catalog = CropCatalog.load(files, STANDARD);
        assertEquals(WHEAT, catalog.bySeed("minecraft:wheat_seeds", tag -> true).id());
        assertEquals(
                "garden:cane", catalog.bySeed("garden:alias", tag -> tag.equals("c:seeds")).id());
        assertEquals("garden:cane", catalog.bySeed("garden:stem").id());
        assertFalse(catalog.unresolved().isEmpty());
        assertFalse(CropEngine.breed(context(catalog, empty("garden:trio")), NO_RANDOM).produced());
        assertEquals(WEED, CropEngine.breed(context(catalog, empty(FRAME)), draws(0)).speciesId());
        assertTrue(CropCatalog.load(Map.of(), STANDARD).species().isEmpty());
    }

    @Test
    void rejectOversizedDefaultsAndOutOfRangeTraitsBeforePublishing() {
        var files = builtins();
        files.put("garden:species/test", data("stages", 2, "traits", List.of("garden:color")));
        var color = "x".repeat(20000);
        files.put(
                "garden:traits/color",
                data("type", "mhera:enum", "default", color, "values", List.of(color)));
        assertThrows(IllegalArgumentException.class, () -> CropCatalog.load(files, STANDARD));
        files.put(
                "garden:traits/color",
                data("type", "mhera:int", "default", 32, "range", List.of(0, 31)));
        assertThrows(IllegalArgumentException.class, () -> CropCatalog.load(files, STANDARD));
        files.put(
                "garden:traits/color",
                data(
                        "type",
                        "mhera:int",
                        "default",
                        0,
                        "range",
                        List.of(0, 31),
                        "mutation",
                        Map.of("chance", Double.NaN)));
        assertThrows(IllegalArgumentException.class, () -> CropCatalog.load(files, STANDARD));
    }

    @Test
    void missingOffspringDoesNotShadowOtherRulesAndNewGenomesUseTargetTraits() {
        registerChoices();
        var files = builtins();
        files.put(
                "garden:rules/optional",
                data(
                        "stage",
                        "breeding",
                        "priority",
                        2,
                        "algorithm",
                        "mhera:fixed_cross",
                        "params",
                        Map.of("parents", List.of(WHEAT, REED), "offspring", "gone:child")));
        files.put("garden:rules/other", data("stage", "breeding", "algorithm", "fixture:reed"));
        assertEquals(REED, choice(files, NO_RANDOM));
        CropRegistrar.register(
                "garden",
                r ->
                        r.breeding(
                                "garden:copy",
                                params ->
                                        (ctx, rng) ->
                                                BreedingResult.offspring(
                                                        "garden:hybrid", ripe(WHEAT).genome())));
        files.put("garden:species/hybrid", data("stages", 2, "traits", List.of("mhera:gain")));
        files.get("garden:rules/other").put("algorithm", "garden:copy");
        var ctx = context(CropCatalog.load(files, STANDARD), empty(FRAME));
        assertEquals(Map.of("mhera:gain", "0"), CropEngine.breed(ctx, NO_RANDOM).genome().values());
    }
}
