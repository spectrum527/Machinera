package com.machinera.mhera.logistics;

import static org.junit.jupiter.api.Assertions.*;

import com.machinera.mhera.content.TransportSpec;
import com.machinera.mhera.logistics.ItemPipeRouter.Edge;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Random;
import net.minecraft.core.Direction;
import org.junit.jupiter.api.Test;

/** Routing, physical limits and per-side control contracts, shared by both loader families. */
class ItemPipeRouterContractTest {
    @Test
    void longerFastRouteBeatsShortSlowRouteAndCannotLoop() {
        var graph =
                Map.of(
                        "root", List.of(new Edge<>("a", 3, false), new Edge<>("b", 2, false)),
                        "a", List.of(new Edge<>("aa", 3, false)),
                        "aa", List.of(new Edge<>("aaa", 3, false)),
                        "aaa", List.of(new Edge<>("end", 2, false)),
                        "b", List.of(new Edge<>("c", 2, false), new Edge<>("root", 2, false)),
                        "c", List.of(new Edge<>("d", 2, false)),
                        "d", List.of(new Edge<>("e", 2, false)),
                        "e", List.of(new Edge<>("end", 2, false)));
        var paths = ItemPipeRouter.search("root", n -> graph.getOrDefault(n, List.of()));
        assertEquals(List.of("root", "b", "c", "d", "e", "end"), paths.get("end").path());
        assertEquals(10, paths.get("end").cost().ticks());
        assertFalse(paths.containsKey("missing"));
    }

    @Test
    void restrictivePipesAllowOverflowButNeverShortCircuitAPrimaryRoute() {
        var result =
                ItemPipeRouter.search(
                        0,
                        n ->
                                switch (n) {
                                    case 0 ->
                                            List.of(
                                                    new Edge<>(3, 2, true),
                                                    new Edge<>(1, 3, false));
                                    case 1 -> List.of(new Edge<>(2, 3, false));
                                    case 2 -> List.of(new Edge<>(3, 2, false));
                                    case 3 -> List.of(new Edge<>(4, 2, true));
                                    default -> List.of();
                                });
        assertEquals(List.of(0, 1, 2, 3), result.get(3).path());
        assertEquals(1, result.get(4).cost().restrictions());
    }

    @Test
    void longPathsKeepTheirLastHop() {
        var paths =
                ItemPipeRouter.search(
                        0, n -> n == 5000 ? List.of() : List.of(new Edge<>(n + 1, 2, false)));
        assertEquals(5001, paths.get(5000).path().size());
    }

    @Test
    void eachBoreSharesTheSameBatchLimitAndSteelTakesTwoTicks() {
        for (int i = 0; i < 4; i++) {
            String size = List.of("tiny", "small", "medium", "large").get(i);
            for (String prefix :
                    List.of(
                            "steel_item_pipe",
                            "bronze_item_pipe",
                            "restrictive_item_pipe",
                            "diversion_item_pipe",
                            "item_sorter")) {
                var spec = TransportSpec.DEVICES.get(prefix + "_" + size);
                assertEquals(i, spec.size());
                assertEquals(1 << (2 * i), spec.rate());
                assertEquals(prefix.startsWith("bronze") ? 3 : 2, spec.travelTicks());
            }
        }
    }

    @Test
    void sidePowerAndColorsAreIndependent() {
        var settings = new PipeSettings(TransportSpec.DEVICES.get("diversion_item_pipe_medium"));
        settings.modes = 1 << (Direction.UP.ordinal() * 2) | 2 << (Direction.NORTH.ordinal() * 2);
        assertTrue(settings.enabled(Direction.WEST));
        assertTrue(settings.enabled(Direction.NORTH));
        assertFalse(settings.enabled(Direction.UP));
        settings.powered = true;
        assertFalse(settings.enabled(Direction.NORTH));
        assertTrue(settings.enabled(Direction.UP));
        assertTrue(settings.matches(7));
        settings.color = 2;
        assertFalse(settings.matches(0));
        assertFalse(settings.matches(3));
        assertTrue(settings.matches(2));
    }

    @Test
    void fluidOutletsShareDemandAcrossDistanceAndRedistributeShortfall() {
        assertArrayEquals(
                new int[] {100, 450, 450},
                FluidAllocation.split(1000, new int[] {100, 900, 900}, new int[] {1, 1, 1}, 0));
        assertArrayEquals(
                new int[] {40, 80},
                FluidAllocation.split(120, new int[] {120, 120}, new int[] {1, 2}, 0));
        int[] sums = new int[3];
        for (int t = 0; t < 30; t++) {
            int[] share = FluidAllocation.split(1, new int[] {1, 1, 1}, new int[] {1, 1, 1}, t);
            for (int i = 0; i < 3; i++) sums[i] += share[i];
        }
        assertArrayEquals(new int[] {10, 10, 10}, sums);
    }

    @Test
    void allocationConservesMillibucketsWithMixedIndustrialRatings() {
        var random = new Random(34813);
        for (int t = 0; t < 5000; t++) {
            int budget = random.nextInt(4194305);
            int[] limits = random.ints(6, 0, 524289).toArray();
            int[] weights = random.ints(6, 1, 2500).toArray();
            int[] shares = FluidAllocation.split(budget, limits, weights, t);
            for (int i = 0; i < 6; i++) assertTrue(shares[i] >= 0 && shares[i] <= limits[i]);
            assertEquals(
                    Math.min(budget, Arrays.stream(limits).sum()), Arrays.stream(shares).sum());
        }
    }

    @Test
    void biogasCellBelongsToUniversalCellFamily() {
        assertEquals("mhera:biogas", CellFamily.UNIVERSAL.namedLiquids().get("biogas_cell"));
        assertSame(CellFamily.UNIVERSAL, CellFamily.of("biogas_cell"));
        assertTrue(CellFamily.UNIVERSAL.admits("mhera:biogas"));
        assertFalse(CellFamily.BASIC.admits("mhera:biogas"));
        assertEquals("biogas_cell", CellFamily.UNIVERSAL.resultingPath("mhera:biogas", 1000));
        assertEquals("fluid_cell", CellFamily.UNIVERSAL.resultingPath("mhera:biogas", 500));
        assertFalse(CellFamily.BASIC.namedLiquids().containsKey("biogas_cell"));
    }

    @Test
    void allIndustrialFluidsMapToNamedUniversalCellsAtFullVolume() {
        for (var fluid : com.machinera.mhera.content.IndustrialFluid.ALL) {
            String cellPath = fluid.path() + "_cell";
            String fluidId = "mhera:" + fluid.path();
            assertEquals(fluidId, CellFamily.UNIVERSAL.namedLiquids().get(cellPath), cellPath);
            assertSame(CellFamily.UNIVERSAL, CellFamily.of(cellPath), cellPath);
            assertTrue(CellFamily.UNIVERSAL.admits(fluidId), fluidId);
            assertFalse(CellFamily.BASIC.admits(fluidId), fluidId);
            assertEquals(
                    cellPath,
                    CellFamily.UNIVERSAL.resultingPath(fluidId, CellFamily.CAPACITY),
                    fluidId);
            assertEquals("fluid_cell", CellFamily.UNIVERSAL.resultingPath(fluidId, 500), fluidId);
            assertFalse(CellFamily.BASIC.namedLiquids().containsKey(cellPath), cellPath);
        }
    }
}
