package com.machinera.mhera.industrial;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Random;
import org.junit.jupiter.api.Test;

final class AdapterBufferTest {
    @Test
    void fiveTiersLimitAggregateTrafficEvenAcrossModeChanges() {
        int[] rates = {32, 128, 512, 2048, 8192};
        assertEquals(
                rates.length, com.machinera.mhera.industrial.LegacyAdapters.ENERGY_ADAPTERS.size());
        for (int i = 0; i < rates.length; i++) {
            var buffer = new AdapterBuffer(i + 1);
            int eu = rates[i];
            assertEquals(eu, buffer.rate);
            assertEquals(8 * eu, buffer.capacity);
            assertEquals(0, buffer.offer(3));
            assertEquals(0, buffer.transferFe(true, 5, 3, false));
            assertEquals(1.75, buffer.transferEu(true, 1.75, 3));
            assertEquals(eu - 1.75, buffer.transferEu(true, eu, 3));
            assertEquals(0, buffer.transferEu(true, 1, 3));
            assertEquals(0, buffer.transferEu(false, 1, 3));
            var full = buffer.snapshot();
            assertEquals(4 * eu, buffer.transferFe(false, Integer.MAX_VALUE, 3, true));
            assertEquals(full, buffer.snapshot());
            assertEquals(3, buffer.transferFe(false, 3, 3, false));
            buffer.setToEu(true);
            assertEquals(0, buffer.transferFe(true, 4, 3, false));
            assertEquals(eu - .75, buffer.offer(3));
            assertEquals(eu - .75, buffer.transferEu(false, eu, 3));
            assertEquals(0, buffer.storedEu());
            assertEquals(4 * eu, buffer.transferFe(true, Integer.MAX_VALUE, 4, false));
            assertEquals(0, buffer.transferFe(false, 4, 4, false));
            assertEquals(0, buffer.transferEu(true, 1, 4));
            assertEquals(eu, buffer.transferEu(false, eu, 4));
            assertEquals(0, buffer.offer(4));
            assertEquals(0, buffer.storedEu());
        }
    }

    @Test
    void blockedOutputAndFractionalLineLossNeverCreateFe() {
        var buffer = new AdapterBuffer(1);
        for (int i = 0; i < 8; i++) assertEquals(32, buffer.transferEu(true, 32, i));
        assertEquals(0, buffer.transferEu(true, 1, 8));
        assertEquals(128, buffer.transferFe(false, 1000, 8, false));
        assertEquals(0, buffer.transferFe(false, 1000, 8, false));
        assertEquals(32, buffer.transferEu(true, 32, 8));
        assertFalse(buffer.active(10));
        buffer.load(0, 0);
        // Frozen 3.9.9 fixture including the 0.2 EU that was lost before delivery.
        assertEquals(0.8, buffer.transferEu(true, 0.8, 9), 1e-12);
        assertEquals(3, buffer.transferFe(false, 4, 9, false));
        assertEquals(0.05, buffer.storedEu(), 1e-12);
        assertEquals(0, buffer.transferFe(false, 1, 10, false));
        buffer.load(buffer.storedEu(), 1);
        assertEquals(1, buffer.transferFe(true, 1, 11, false));
        assertEquals(.30, buffer.offer(11), 1e-12);
    }

    @Test
    void transactionAbortRestoresEnergyAndThroughput() {
        var b = new AdapterBuffer(1);
        b.load(255.75, 1);
        var before = b.snapshot();
        assertEquals(1, b.transferFe(true, 128, 100, false));
        assertEquals(0, b.transferFe(true, 128, 100, false));
        b.restore(before);
        assertEquals(255.75, b.storedEu());
        assertEquals(1, b.transferFe(true, 128, 100, false));
        b.setToEu(false);
        before = b.snapshot();
        assertEquals(128, b.transferFe(false, 128, 100, false));
        b.restore(before);
        assertEquals(128, b.transferFe(false, 128, 100, false));
        assertEquals(224, b.storedEu());
        for (double invalid :
                new double[] {Double.NEGATIVE_INFINITY, Double.POSITIVE_INFINITY, Double.NaN, -3}) {
            assertEquals(0, b.transferEu(true, invalid, 101));
            b.load(invalid, 6);
            assertEquals(0, b.storedEu());
            assertFalse(b.toEu());
        }
        b.load(999999, 0);
        assertEquals(256, b.storedEu());
    }

    @Test
    void randomTrafficConservesEveryQuarterEu() {
        var b = new AdapterBuffer(1);
        var rng = new Random(7231);
        long netFe = 0;
        for (int i = 0; i < 20000; i++) {
            long tick = i / 7;
            boolean input = rng.nextBoolean();
            if (rng.nextInt(5) == 0) b.setToEu(!b.toEu());
            int wanted = rng.nextInt(257);
            if (b.toEu() == input) {
                int simulated = b.transferFe(input, wanted, tick, true);
                assertEquals(netFe, b.storedFe());
                assertEquals(simulated, b.transferFe(input, wanted, tick, false));
                netFe += input ? simulated : -simulated;
            } else {
                double moved = b.transferEu(input, wanted * .25, tick);
                netFe += Math.round((input ? 4 : -4) * moved);
            }
            assertEquals(netFe, b.storedFe());
            assertEquals(netFe * .25, b.storedEu());
            assertTrue(netFe >= 0 && netFe <= 1024);
            assertTrue(b.snapshot().received() <= 32 && b.snapshot().sent() <= 32);
        }
    }
}
