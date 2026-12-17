package com.machinera.mhera.content;

import static org.junit.jupiter.api.Assertions.*;

import com.machinera.mhera.reactor.ElectricReactor;
import java.util.Arrays;
import org.junit.jupiter.api.Test;

/** Direct output, fluid cooling, component wear and fuel lifetime on the same reactor grid. */
class ReactorCycleTest {
    static final class Grid implements ElectricReactor.Grid {
        final String[] slots = new String[54];
        final int[] use = new int[54];

        Grid() {
            Arrays.fill(slots, "");
        }

        public String part(int s) {
            return slots[s];
        }

        public int wear(int s) {
            return use[s];
        }

        public void wear(int s, int n) {
            use[s] = n;
        }

        public void replace(int s, String part) {
            slots[s] = part;
            use[s] = 0;
        }
    }

    @Test
    void chamberWidthSelectsColumnsWithoutJoiningDifferentRows() {
        assertTrue(ElectricReactor.exposed(2, 0));
        assertFalse(ElectricReactor.exposed(3, 0));
        assertTrue(ElectricReactor.exposed(53, 6));
        var machine = new ElectricReactor();
        var grid = new Grid();
        grid.slots[2] = grid.slots[9] = "uranium_fuel_rod";
        machine.cycle(grid, 0, true, 1);
        assertEquals(48, machine.output());
        assertEquals(8, machine.heat());
        grid.slots[2] = "";
        grid.slots[0] = "uranium_fuel_rod";
        machine.cycle(grid, 0, true, 1);
        assertEquals(96, machine.output());
        assertEquals(32, machine.heat());
        machine.cycle(grid, 0, false, 1);
        assertEquals(0, machine.output());
        assertEquals(32, machine.heat());
    }

    @Test
    void expiredReflectorStillHandlesTheLastHeatPulseAndSpentRodProducesItsLastPacket() {
        var machine = new ElectricReactor();
        var grid = new Grid();
        grid.slots[0] = "uranium_fuel_rod";
        grid.slots[1] = "neutron_reflector";
        grid.use[1] = 29_998;
        grid.use[0] = 19_998;
        machine.cycle(grid, 0, true, 1);
        assertEquals(12, machine.heat());
        assertEquals(48, machine.output());
        assertEquals(29_999, grid.wear(1));
        machine.cycle(grid, 0, true, 1);
        assertEquals(24, machine.heat());
        assertEquals(24, machine.output());
        assertEquals("", grid.part(1));
        assertEquals("depleted_uranium_fuel_rod", grid.part(0));
        machine.cycle(grid, 0, true, 1);
        assertEquals(0, machine.output());
    }

    @Test
    void reactorAndOverclockedVentsCoolUnpoweredHullAtTheirMeasuredRates() {
        var machine = new ElectricReactor();
        var grid = new Grid();
        machine.restore(100, 0);
        grid.slots[0] = "reactor_heat_vent";
        machine.cycle(grid, 0, false, 1);
        assertEquals(95, machine.heat());
        machine.restore(100, 0);
        grid.slots[0] = "overclocked_heat_vent";
        machine.cycle(grid, 0, false, 1);
        assertEquals(64, machine.heat());
        assertEquals(16, grid.wear(0));
        machine.cycle(grid, 0, false, 1);
        assertEquals(28, machine.heat());
        assertEquals(32, grid.wear(0));
    }

    @Test
    void uraniumOutputRisesWithoutChangingHeatAndMoxKeepsItsTemperatureCurve() {
        String[] prefixes = {"", "dual_", "quad_"};
        int[] unscaled = {24, 96, 288};
        int[] heat = {4, 24, 96};
        int[] hotMox = {84, 336, 1008};
        for (int i = 0; i < prefixes.length; i++) {
            var grid = new Grid();
            var machine = new ElectricReactor();
            grid.slots[0] = prefixes[i] + "uranium_fuel_rod";
            machine.cycle(grid, 6, true, 1);
            assertEquals(unscaled[i], machine.output());
            assertEquals(heat[i], machine.heat());
            machine.cycle(grid, 6, true, 0.5);
            assertEquals(unscaled[i] / 2, machine.output());
            assertEquals(heat[i] * 2, machine.heat());

            grid.slots[0] = prefixes[i] + "mox_fuel_rod";
            machine.restore(8000 - heat[i], 0);
            machine.cycle(grid, 6, true, 1);
            assertEquals(8000, machine.heat());
            assertEquals(hotMox[i], machine.output(), 0.0001);
        }
    }

    private static Grid cooledRod() {
        var grid = new Grid();
        grid.slots[0] = "uranium_fuel_rod";
        grid.slots[1] = "heat_vent";
        return grid;
    }

    @Test
    void baseCoolingHasPriorityOverExtraRecoveryInBothTanks() {
        for (int available = 0; available <= 20; available++) {
            for (boolean limitedByCold : new boolean[] {true, false}) {
                var machine = new ElectricReactor();
                var grid = cooledRod();
                int warmed =
                        machine.fluidCycle(
                                grid,
                                6,
                                true,
                                1,
                                limitedByCold ? available : 1000,
                                limitedByCold ? 1000 : available);
                assertEquals(2 * Math.min(8, available / 2), warmed);
                assertEquals(4, machine.ventedHeat());
                assertEquals(Math.max(0, 4 - available / 2), machine.heat());
                assertEquals(1, grid.wear(0));
            }
        }
    }

    @Test
    void heatpacksAndPreviouslyStoredHeatNeverEarnTheFissionBonus() {
        var machine = new ElectricReactor();
        var grid = cooledRod();
        grid.slots[1] = "reactor_coolant_cell";
        grid.slots[3] = "heatpack";
        grid.slots[4] = "heat_vent";
        assertEquals(2, machine.fluidCycle(grid, 6, true, 1, 1000, 1000));
        assertEquals(4, grid.wear(1));
        grid.slots[2] = "component_heat_vent";
        assertEquals(8, machine.fluidCycle(grid, 6, false, 1, 1000, 1000));
        assertEquals(0, grid.wear(1));
        assertEquals(2, machine.fluidCycle(grid, 6, true, 0, 1000, 1000));
        assertEquals(1, grid.wear(0));

        grid = cooledRod();
        grid.slots[2] = "heatpack";
        grid.use[1] = 2;
        assertEquals(20, machine.fluidCycle(grid, 6, true, 1, 1000, 1000));
        assertEquals(6, machine.ventedHeat());
        assertEquals(2, machine.fluidCycle(grid, 6, false, 1, 1000, 1000));
    }

    @Test
    void freshHeatFollowsExchangersAndHullButCannotBeRecoveredTwice() {
        var machine = new ElectricReactor();
        var grid = new Grid();
        grid.slots[0] = "component_heat_exchanger";
        grid.slots[1] = "heat_vent";
        grid.slots[9] = "mox_fuel_rod";
        // The exchanger passes one of the four heat points to the smaller adjacent vent.
        assertEquals(4, machine.fluidCycle(grid, 6, true, 1, 100, 100));
        assertEquals(3, grid.wear(0));

        grid = new Grid();
        grid.slots[0] = "uranium_fuel_rod";
        grid.slots[2] = "reactor_heat_vent";
        assertEquals(0, machine.fluidCycle(grid, 6, true, 1, 0, 100));
        assertEquals(4, machine.heat());
        assertEquals(8, machine.fluidCycle(grid, 6, false, 1, 100, 100));
        assertEquals(0, machine.heat());
        assertEquals(16, machine.fluidCycle(grid, 6, true, 1, 100, 100));
        assertEquals(0, machine.heat());
    }

    @Test
    void sixQuadRodsKeepTheirCoolingRequirementsAndLastCycleYield() {
        var grid = new Grid();
        for (int i = 0; i < grid.slots.length; i++) {
            boolean x = i % 3 == 1;
            boolean y = i / 9 % 3 == 1;
            grid.slots[i] =
                    x && y
                            ? "quad_uranium_fuel_rod"
                            : x || y ? "overclocked_heat_vent" : "component_heat_vent";
            if (x && y) grid.use[i] = 19_997;
        }
        var machine = new ElectricReactor();
        machine.cycle(grid, 6, true, 1);
        assertEquals(1728, machine.output());
        assertEquals(576, machine.ventedHeat());
        assertEquals(1152, machine.fluidCycle(grid, 6, true, 1, 1152, 10000));
        assertEquals(0, machine.heat());
        assertEquals(2304, machine.fluidCycle(grid, 6, true, 1, 10000, 10000));
        assertEquals(0, machine.heat());
        assertEquals("depleted_quad_uranium_fuel_rod", grid.part(10));
        assertEquals(0, machine.fluidCycle(grid, 6, true, 1, 10000, 10000));
    }
}
