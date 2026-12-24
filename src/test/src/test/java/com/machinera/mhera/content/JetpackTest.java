package com.machinera.mhera.content;

import static com.machinera.mhera.content.Jetpack.*;
import static com.machinera.mhera.content.Jetpack.Mode.*;
import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class JetpackTest {
    @Test
    void modesCapacitiesAndReserve() {
        assertEquals(8000, AIR.capacity);
        assertEquals(30000, GAS.capacity);
        assertEquals(400000, ELECTRIC.capacity);
        assertEquals(4000000, HIGH_VOLTAGE.capacity);
        assertEquals(48000000, PortableEquipment.QUANTUM_CHESTPLATE.capacity);
        for (var pack : Jetpack.values()) {
            assertEquals(HOVER, pack.next(NORMAL));
            assertEquals(100 * pack.cost(HOVER), pack.reserve());
            if (pack == AIR || pack == ELECTRIC) {
                assertEquals(NORMAL, pack.next(HOVER));
                assertEquals(HOVER, pack.supported(HIGH_SPEED));
                assertEquals(0, pack.cost(HIGH_SPEED));
            } else {
                assertEquals(HIGH_SPEED, pack.next(HOVER));
                assertEquals(NORMAL, pack.next(HIGH_SPEED));
            }
        }
    }

    @Test
    void gasHeatIsConservedThroughMixedModesAndExactEndOfTank() {
        for (int heat : new int[] {24, 40, 64}) {
            for (var mode : Mode.values()) {
                var fuel = new Fuel(GAS.capacity, heat, 0);
                int ticks = 0;
                int cost = GAS.cost(mode);
                for (Debit d; (d = fuel.pay(cost)) != null; ) {
                    fuel = new Fuel(fuel.volume() - d.millibuckets(), heat, d.credit());
                    ticks++;
                }
                assertEquals(GAS.capacity * heat / cost, ticks);
                assertNull(fuel.pay(cost));
            }
            var f = new Fuel(GAS.capacity, heat, 0);
            for (int i = 0; i < 500; i++) {
                int price = GAS.cost(Mode.values()[i % 3]);
                var d = f.pay(price);
                assertTrue(d.credit() >= 0 && d.credit() < heat);
                var next = new Fuel(f.volume() - d.millibuckets(), heat, d.credit());
                assertEquals(f.available() - price, next.available());
                f = next;
            }
        }
        assertNull(new Fuel(30000, 0, 0).pay(64));
    }
}
