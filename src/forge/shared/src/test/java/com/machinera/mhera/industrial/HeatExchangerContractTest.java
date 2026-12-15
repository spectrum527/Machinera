package com.machinera.mhera.industrial;

import static org.junit.jupiter.api.Assertions.*;

import com.machinera.mhera.content.StirlingPhysics;
import org.junit.jupiter.api.Test;

class HeatExchangerContractTest {
    private final WorkshopNode.Tank inlet =
            new WorkshopNode.Tank(WorkshopKind.HEAT_EXCHANGER.inputVolume());
    private final WorkshopNode.Tank outlet =
            new WorkshopNode.Tank(WorkshopKind.HEAT_EXCHANGER.outputVolume());

    @Test
    void aBucketOfHotWaterReturnsOneBucketOfWaterAnd250Hu() {
        assertTrue(WorkshopThermal.canExchange("mhera:hot_water"));
        inlet.fill("mhera:hot_water", 1000, false);
        assertEquals(100, WorkshopThermal.coolFluid(inlet, outlet, 100, true));
        assertEquals(0, WorkshopThermal.coolFluid(inlet, outlet, 0, false));
        assertEquals(1000, inlet.amount);
        assertEquals(0, outlet.amount);

        int fe = 0;
        int pending = 0;
        for (int expected : new int[] {100, 100, 50, 0}) {
            int hu = WorkshopThermal.coolFluid(inlet, outlet, 100, false);
            assertEquals(expected, hu);
            var generated = StirlingPhysics.generate(4000 - fe, pending, limit -> hu);
            fe += generated.storedFe();
            pending = generated.pendingTenths();
        }
        assertEquals(425, fe);
        assertEquals(0, pending);
        assertEquals(0, inlet.amount);
        assertEquals("minecraft:water", outlet.id);
        assertEquals(1000, outlet.amount);
    }

    @Test
    void hotWaterNeedsFourMillibucketsOnBothSidesAndNeverMixesWithCoolant() {
        inlet.fill("mhera:hot_water", 3, false);
        assertEquals(0, WorkshopThermal.coolFluid(inlet, outlet, 1, false));
        assertEquals(3, inlet.amount);
        inlet.fill("mhera:hot_water", 8, false);
        outlet.fill("mhera:coolant", 1, false);
        assertEquals(0, WorkshopThermal.coolFluid(inlet, outlet, 100, true));
        assertEquals(0, WorkshopThermal.coolFluid(inlet, outlet, 100, false));
        assertEquals(11, inlet.amount);
        assertEquals(1, outlet.drain(1, false));

        outlet.fill("minecraft:water", 1993, false);
        assertEquals(1, WorkshopThermal.coolFluid(inlet, outlet, 100, true));
        assertEquals(1, WorkshopThermal.coolFluid(inlet, outlet, 100, false));
        assertEquals(0, WorkshopThermal.coolFluid(inlet, outlet, 100, false));
        assertEquals(7, inlet.amount);
        assertEquals(1997, outlet.amount);
        outlet.drain(1, false);
        assertEquals(1, WorkshopThermal.coolFluid(inlet, outlet, 1, false));
        assertEquals(3, inlet.amount);
        assertEquals(2000, outlet.amount);
    }

    @Test
    void coolantStillProvidesTenHuPerMillibucketIncludingPartialDraws() {
        assertTrue(WorkshopThermal.canExchange("mhera:hot_coolant"));
        inlet.fill("mhera:hot_coolant", 20, false);
        assertEquals(10, WorkshopThermal.coolFluid(inlet, outlet, 1, false));
        assertEquals(100, WorkshopThermal.coolFluid(inlet, outlet, 100, false));
        assertEquals(9, inlet.amount);
        assertEquals("mhera:coolant", outlet.id);
        assertEquals(11, outlet.amount);
    }
}
