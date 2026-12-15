package com.machinera.mhera.content;

import static org.junit.jupiter.api.Assertions.*;

import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class StirlingPhysicsTest {
    @Test
    void tenSingleHeatDrawsAndOneBatchProduceExactlySeventeenFe() {
        int delivered = 0;
        int pending = 0;
        for (int tick = 0; tick < 10; tick++) {
            var step = StirlingPhysics.generate(4000 - delivered, pending, limit -> 1);
            delivered += step.storedFe();
            pending = StirlingPhysics.restorePending(step.pendingTenths());
            assertEquals(17 * (tick + 1), delivered * 10 + pending);
        }
        assertEquals(17, delivered);
        assertEquals(0, pending);
        assertEquals(
                new StirlingPhysics.Generation(17, 0),
                StirlingPhysics.generate(4000, 0, limit -> 10));
        assertEquals(
                new StirlingPhysics.Generation(170, 0),
                StirlingPhysics.generate(4000, 0, limit -> limit));
    }

    @Test
    void aSingleBiogasChargeSurvivesBackpressureAndIsNotPurchasedTwice() {
        var burns = new AtomicInteger();
        var first =
                StirlingPhysics.generate(
                        2,
                        0,
                        limit -> {
                            assertEquals(100, limit);
                            burns.incrementAndGet();
                            return Math.min(40, limit);
                        });
        assertEquals(new StirlingPhysics.Generation(2, 660), first);
        int pending = StirlingPhysics.restorePending(first.pendingTenths());
        for (int room : new int[] {0, 1, 2, 8, 55}) {
            var step = StirlingPhysics.generate(room, pending, limit -> fail("already paid"));
            assertEquals(room, step.storedFe());
            pending = step.pendingTenths();
        }
        assertEquals(0, pending);
        assertEquals(1, burns.get());
        assertEquals(
                new StirlingPhysics.Generation(0, 0), StirlingPhysics.generate(1, pending, n -> 0));
    }

    @Test
    void everyReachableBalanceIsConservedAndFitsTheSaveField() {
        for (int pending = 0; pending < 1700; pending++) {
            for (int room : new int[] {0, 1, 2, 68, 169, 170, 4000}) {
                for (int offered : new int[] {0, 1, 6, 20, 40, 100}) {
                    var step = StirlingPhysics.generate(room, pending, limit -> offered);
                    int heat = room * 10 > pending ? offered : 0;
                    assertEquals(pending + 17 * heat, step.storedFe() * 10 + step.pendingTenths());
                    assertEquals(
                            step.pendingTenths(),
                            StirlingPhysics.restorePending(step.pendingTenths()));
                    assertTrue(step.storedFe() <= room);
                }
            }
        }
        assertEquals(0, StirlingPhysics.restorePending(-1));
        assertEquals(0, StirlingPhysics.restorePending(1700));
        assertEquals(0, StirlingPhysics.restorePending(Integer.MAX_VALUE));
    }

    @Test
    void neitherRouteCanRunItsOwnTenCoilHeater() {
        assertEquals(170, StirlingPhysics.MAX_FE);
        assertEquals(6, StirlingPhysics.KINETIC_HU);
        assertEquals(12, StirlingPhysics.KINETIC_KU);
        var heater = ElectricHeaterPhysics.supply(10, 2, 40000, 0, StirlingPhysics.MAX_HU, 0);
        assertEquals(-40, StirlingPhysics.MAX_FE - heater.feSpent());
        long electric = 0;
        int credit = 0;
        for (int cycle = 0; cycle < 1000; cycle++) {
            var paid =
                    ElectricHeaterPhysics.supply(
                            10, 2, 40000, 0, StirlingPhysics.KINETIC_HU, credit);
            electric += paid.feSpent();
            credit = paid.credit();
        }
        assertEquals(0, credit);
        assertEquals(12600, electric);
        assertEquals(-760, 1000L * StirlingPhysics.KINETIC_KU - electric - 160);
    }
}
