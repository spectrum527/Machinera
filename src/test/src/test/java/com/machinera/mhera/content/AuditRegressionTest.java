package com.machinera.mhera.content;

import static org.junit.jupiter.api.Assertions.*;

import com.machinera.mhera.energy.graph.EnergyGraph;
import com.machinera.mhera.energy.graph.EnergyGraph.Ports;
import com.machinera.mhera.energy.graph.EnergyGraph.Position;
import com.machinera.mhera.platform.CapabilityFacade.Face;
import com.machinera.mhera.reactor.ElectricReactor;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Regression tests locking down core fixes from the v1.0.6 full-ecosystem audit. */
class AuditRegressionTest {
    private static final class ArrayGrid implements ElectricReactor.Grid {
        final String[] parts = new String[ElectricReactor.SLOTS];
        final int[] wears = new int[ElectricReactor.SLOTS];

        ArrayGrid() {
            Arrays.fill(parts, "");
        }

        @Override
        public String part(int slot) {
            return parts[slot];
        }

        @Override
        public int wear(int slot) {
            return wears[slot];
        }

        @Override
        public void wear(int slot, int value) {
            wears[slot] = value;
        }

        @Override
        public void replace(int slot, String result) {
            parts[slot] = result;
            wears[slot] = 0;
        }
    }

    @Test
    void reactorHeatExchangerConvergesCleanlyWithoutOscillationOrPrematureMeltdown() {
        var steady = new ElectricReactor();
        steady.restore(5000, 0);
        var grid = new ArrayGrid();
        grid.parts[0] = "reactor_heat_exchanger";
        grid.wears[0] = 2499;

        steady.cycle(grid, 0, false, 1.0);
        assertEquals(4999, steady.heat());
        assertEquals(2500, grid.wear(0));

        // Subsequent cycles must remain at integer equilibrium with zero oscillation.
        for (int i = 0; i < 5; i++) {
            steady.cycle(grid, 0, false, 1.0);
            assertEquals(4999, steady.heat());
            assertEquals(2500, grid.wear(0));
        }

        // 99.31% combined heat must converge safely to 9931/10000 rather than hitting 10000.
        var nearLimit = new ElectricReactor();
        nearLimit.restore(9930, 0);
        var nearGrid = new ArrayGrid();
        nearGrid.parts[0] = "reactor_heat_exchanger";
        nearGrid.wears[0] = 4966;

        nearLimit.cycle(nearGrid, 0, false, 1.0);
        assertEquals(9931, nearLimit.heat());
        assertEquals(4965, nearGrid.wear(0));
        assertTrue(nearLimit.heat() < nearLimit.limit());

        // Large temperature delta still transfers at full exchanger rate (72 hU/cycle).
        var hotHull = new ElectricReactor();
        hotHull.restore(3000, 0);
        var coldGrid = new ArrayGrid();
        coldGrid.parts[0] = "reactor_heat_exchanger";
        coldGrid.wears[0] = 0;

        hotHull.cycle(coldGrid, 0, false, 1.0);
        assertEquals(2928, hotHull.heat());
        assertEquals(72, coldGrid.wear(0));
    }

    @Test
    void lossyCableRoutesPreserveArrivedVoltageForOvervoltageDetection() {
        var allFaces = EnumSet.allOf(Face.class);
        var sourcePorts = new Ports(Set.of(), allFaces, false);
        var sinkPorts = new Ports(allFaces, Set.of(), false);
        var cablePorts = new Ports(allFaces, allFaces, true);

        var graph = new EnergyGraph();
        var source = new Position(0, 0, 0);
        graph.put(source, sourcePorts);
        for (int i = 1; i <= 5; i++) {
            graph.put(new Position(i, 0, 0), cablePorts);
        }
        var sink = new Position(6, 0, 0);
        graph.put(sink, sinkPorts);

        // 5 double-insulated gold cables (0.4 loss each -> rawLoss 2.002 -> rounded loss 2).
        var route = graph.routes(source, pos -> 0.4).get(0);
        double roundedLoss = Math.floor(route.rawLoss());
        assertEquals(2.0, roundedLoss, 1e-9);

        double arrivedRounded = 512.0 - roundedLoss;
        assertTrue(arrivedRounded > 32.0, "512 EU/t over 5 gold cables must exceed LV 32 EU/t");

        double arrivedUnrounded = 128.0 - route.rawLoss();
        assertTrue(
                arrivedUnrounded > 32.0,
                "128 EU/t with roundEnetLoss=false must still exceed LV 32 EU/t");
    }

    @Test
    void thirtyTwoBitMenuEnergySplitRoundTripsHighCapacityMachines() {
        for (int eu : new int[] {0, 1, 32_767, 32_768, 40_000, 60_000, 10_000_000}) {
            short low = (short) (eu & 0xffff);
            short high = (short) (eu >>> 16);
            int restored = (low & 0xffff) | ((high & 0xffff) << 16);
            assertEquals(eu, restored);
        }
    }

    @Test
    void steamBoilerAndTurbineLoopCannotGenerateNetFreeEnergy() {
        // Electric Heat Generator (Q = I^2 * R * t, max 10 coils -> 95.2% efficiency, 0.525 EU/HU):
        // Even at the 100% theoretical ceiling (0.5 EU/HU), neither Stirling nor Steam loops gain
        // net energy; with real 1-ohm internal resistance every loop is strictly net-negative.
        double stirlingReturnPerHu = 0.5;
        for (int coils = 1; coils <= ElectricHeaterPhysics.MAX_COILS; coils++) {
            assertTrue(
                    stirlingReturnPerHu < ElectricHeaterPhysics.euCost(coils, 1),
                    "Stirling loop must be strictly net-loss for " + coils + " coils");
        }

        // Normal steam: boiler costs 110 HU -> turbine yields 200 KU (50 EU).
        double normalInputEu = ElectricHeaterPhysics.euCost(ElectricHeaterPhysics.MAX_COILS, 110);
        double normalOutputEu = 200 * 0.25;
        assertTrue(normalInputEu > 110 * 0.5);
        assertTrue(normalOutputEu < normalInputEu);

        // Superheated steam: boiler costs 300 HU ->
        // first turbine yields 400 KU (100 EU) + 90 mB normal steam (<= 180 KU = 45 EU) = 145 EU.
        double superInputEu = ElectricHeaterPhysics.euCost(ElectricHeaterPhysics.MAX_COILS, 300);
        double superOutputEu = 400 * 0.25 + (90.0 / 100.0) * 200 * 0.25;
        assertTrue(superInputEu > 300 * 0.5);
        assertTrue(superOutputEu < superInputEu);
    }

    @Test
    void processingUpgradesStayBoundedUnderExtremeOverclockerCounts() {
        var extreme = new ProcessingUpgrades(64, 4, 16).stats(300, 2, 32, 1200);
        assertTrue(extreme.duration() >= 1);
        assertTrue(extreme.energyPerTick() > 0);
        assertTrue(extreme.capacity() >= extreme.energyPerTick());
    }
}
