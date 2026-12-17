package com.machinera.mhera.content;

import static org.junit.jupiter.api.Assertions.*;

import com.machinera.mhera.reactor.*;
import org.junit.jupiter.api.Test;

class ModeratorTest {
    @Test
    void feedControlsWearAndProductButNotPowerOrCooling() {
        for (int grade = 1; grade <= 2; grade++) {
            String feed = grade == 1 ? "minecraft:water" : "mhera:heavy_water";
            var moderator = new ReactorModerator();
            assertEquals(10000, moderator.fill(feed, 13000, true));
            assertEquals(0, moderator.amount(false));
            moderator.fill(feed, 10000, false);
            assertEquals(
                    0,
                    moderator.fill(grade == 1 ? "mhera:heavy_water" : "minecraft:water", 1, false));
            var grid =
                    new ElectricReactor.Grid() {
                        int used, heat;

                        public String part(int s) {
                            return s == 0 ? "uranium_fuel_rod" : s == 1 ? "heat_vent" : "";
                        }

                        public int wear(int s) {
                            return s == 0 ? used : heat;
                        }

                        public void wear(int s, int v) {
                            if (s == 0) used = v;
                            else heat = v;
                        }

                        public void replace(int s, String id) {
                            fail();
                        }

                        public boolean spendFuel(int count) {
                            return moderator.spendFuel(count);
                        }
                    };
            var machine = new ElectricReactor();
            machine.cycle(grid, 0, false, 1);
            machine.cycle(grid, 0, true, 0);
            for (int i = 0; i < 100; i++) {
                if (i % 2 == 0) machine.cycle(grid, 0, true, 1);
                else assertEquals(16, machine.fluidCycle(grid, 6, true, 1, 1000, 1000));
                assertEquals(24, machine.output());
                if (i == 12)
                    moderator.restore(
                            moderator.kind(),
                            moderator.amount(false),
                            moderator.amount(true),
                            moderator.credit());
            }
            assertEquals(100 - 20 * grade, grid.used);
            assertEquals(100, moderator.amount(true));
            assertEquals(9900, moderator.amount(false));
            assertEquals(
                    grade == 1 ? "mhera:heavy_water" : "mhera:superheavy_water",
                    moderator.fluid(true));
            assertEquals(100, moderator.drain(true, 1000, true));
            assertEquals(100, moderator.drain(true, 1000, false));
            moderator.restore(grade, 10000, 10000, 4);
            assertTrue(moderator.spendFuel(24));
            assertEquals(10000, moderator.amount(false));
        }
    }

    @Test
    void isotopeElectrolysisProducesOxygen() {
        for (String id : new String[] {"heavy_water", "superheavy_water"}) {
            var r = ThermalProcessRegistry.findElectrolyzer("mhera:" + id, t -> false);
            assertEquals("mhera:oxygen", r.secondaryFluid());
            assertEquals(
                    id.startsWith("super") ? "mhera:tritium" : "mhera:deuterium", r.primaryFluid());
            assertEquals(r.inputMb(), r.primaryMb());
            assertEquals(r.inputMb(), r.secondaryMb() * 2);
        }
    }
}
