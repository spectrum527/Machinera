package com.machinera.mhera.content;

import static org.junit.jupiter.api.Assertions.*;

import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.Test;

class KineticTransmitterTest {
    private static final int DOWN = 0;
    private static final int UP = 1;
    private static final int NORTH = 2;
    private static final int SOUTH = 3;
    private static final int WEST = 4;
    private static final int EAST = 5;

    @Test
    void inputFaceAndNonPositiveRequestsNeverDrawUpstream() {
        var transmitter = new KineticTransmitter();
        var pulls = new AtomicInteger();

        assertEquals(
                0,
                transmitter.draw(
                        1,
                        WEST,
                        WEST,
                        1000,
                        f -> 0,
                        req -> {
                            pulls.incrementAndGet();
                            return req;
                        }));
        assertEquals(
                0,
                transmitter.draw(
                        1,
                        WEST,
                        EAST,
                        0,
                        f -> 0,
                        req -> {
                            pulls.incrementAndGet();
                            return req;
                        }));
        assertEquals(
                0,
                transmitter.draw(
                        1,
                        WEST,
                        EAST,
                        -50,
                        f -> 0,
                        req -> {
                            pulls.incrementAndGet();
                            return req;
                        }));
        assertEquals(0, pulls.get());
        assertFalse(transmitter.isActive(1));
        assertEquals(0, transmitter.recentOutput(1));
    }

    @Test
    void singleOutputTransfersLosslesslyWithoutCappingSource() {
        var transmitter = new KineticTransmitter();
        int received =
                transmitter.draw(1, WEST, EAST, 1_048_576, f -> 0, req -> Math.min(req, 1_048_576));
        assertEquals(1_048_576, received);
        assertEquals(1_048_576, transmitter.recentOutput(1));
        assertTrue(transmitter.onServerTick(1, WEST));
        assertEquals(0, transmitter.carryover());
    }

    @Test
    void splitsEvenlyAcrossFiveFacesAndRotatesRemaindersWithoutLoss() {
        var transmitter = new KineticTransmitter();
        int[] totals = new int[6];
        int[] faces = {DOWN, UP, NORTH, SOUTH, EAST};
        long totalPulled = 0;

        for (long tick = 1; tick <= 5; tick++) {
            var pulledThisTick = new AtomicInteger();
            var drawnOnce = new AtomicInteger();
            for (int face : faces) {
                int got =
                        transmitter.draw(
                                tick,
                                WEST,
                                face,
                                100,
                                f -> f == WEST ? 0 : 100,
                                req -> {
                                    if (drawnOnce.incrementAndGet() > 1) return 0;
                                    int out = Math.min(req, 12);
                                    pulledThisTick.addAndGet(out);
                                    return out;
                                });
                totals[face] += got;
            }
            totalPulled += pulledThisTick.get();
            assertEquals(12, pulledThisTick.get());
            assertEquals(12, transmitter.recentOutput(tick));
        }
        assertEquals(60, totalPulled);
        for (int face : faces) {
            assertEquals(12, totals[face], "Face " + face + " should receive exact fair share");
        }
        assertEquals(0, transmitter.carryover());
    }

    @Test
    void waterFillingRespectsReceiverUpperLimitsAndRedistributesSurplusEvenly() {
        int[] caps = {20, 35, 100, 100, 0, 100};
        int[] quotas = new int[6];

        // 155 KU: face 0 caps at 20, leaving 135 across 4 faces -> 34, 34, 34, 33 (face 1 < 35).
        KineticTransmitter.distribute(155, caps, quotas, 0);
        assertArrayEquals(new int[] {20, 34, 34, 34, 0, 33}, quotas);

        // 176 KU: face 0 caps at 20 and face 1 caps at 35, leaving 121 across 3 faces -> 41/40/40
        // with remainder rotating fairly across uncapped faces 2, 3, and 5.
        int cursor = KineticTransmitter.distribute(176, caps, quotas, 0);
        assertArrayEquals(new int[] {20, 35, 41, 40, 0, 40}, quotas);
        int[] quotas2 = new int[6];
        int cursor2 = KineticTransmitter.distribute(176, caps, quotas2, cursor);
        int[] quotas3 = new int[6];
        KineticTransmitter.distribute(176, caps, quotas3, cursor2);
        assertEquals(121, quotas[2] + quotas2[2] + quotas3[2]);
        assertEquals(121, quotas[3] + quotas2[3] + quotas3[3]);
        assertEquals(121, quotas[5] + quotas2[5] + quotas3[5]);
        assertEquals(20, quotas2[0]);
        assertEquals(35, quotas2[1]);
    }

    @Test
    void steamTurbineMinimumBatchFeedsTwoSmallerConsumersLosslessly() {
        var transmitter = new KineticTransmitter();
        var turbineUsed = new AtomicInteger();

        // Machinera steam_kinetic_generator outputs 400 KU atomically only if requested >= 400.
        int east =
                transmitter.draw(
                        1,
                        WEST,
                        EAST,
                        150,
                        f -> f == NORTH ? 250 : 0,
                        req -> req >= 400 && turbineUsed.incrementAndGet() == 1 ? 400 : 0);
        int north =
                transmitter.draw(
                        1,
                        WEST,
                        NORTH,
                        250,
                        f -> f == EAST ? 150 : 0,
                        req -> req >= 400 && turbineUsed.incrementAndGet() == 1 ? 400 : 0);

        assertEquals(150, east);
        assertEquals(250, north);
        assertEquals(1, turbineUsed.get());
        assertEquals(400, transmitter.recentOutput(1));
        assertEquals(0, transmitter.carryover());
    }

    @Test
    void chainedTreeSplitsAdvancedSteamTurbineAcrossEightQuantumDynamos() {
        // Topology: S (1,048,576 KU/t multi-draw) -> T0 (input WEST)
        //   T0 NORTH -> T1 (input SOUTH) -> 4 quantum dynamos (131,072 KU/t each)
        //   T0 SOUTH -> T2 (input NORTH) -> 4 quantum dynamos (131,072 KU/t each)
        var t0 = new KineticTransmitter();
        var t1 = new KineticTransmitter();
        var t2 = new KineticTransmitter();
        int[] t1Faces = {DOWN, UP, NORTH, WEST};
        int[] t2Faces = {DOWN, UP, SOUTH, WEST};
        final int quantumCap = 131_072;

        // Test full supply (1,048,576 KU/t) on both tick 1 (cold start) and tick 2 (steady state),
        // then partial supply (600,000 KU/t) on tick 3 (exact 75,000 KU/t per dynamo).
        int[] supplies = {1_048_576, 1_048_576, 600_000};
        for (int i = 0; i < supplies.length; i++) {
            long tick = i + 1;
            var remainingSupply = new AtomicInteger(supplies[i]);

            java.util.function.IntUnaryOperator pullS =
                    req -> {
                        int given = Math.min(req, remainingSupply.get());
                        remainingSupply.addAndGet(-given);
                        return given;
                    };
            java.util.function.IntUnaryOperator t1Lookup = f -> t1.previousDemand(f);
            java.util.function.IntUnaryOperator t2Lookup = f -> t2.previousDemand(f);
            java.util.function.IntUnaryOperator t0Lookup =
                    f -> {
                        if (f == NORTH) return t1.estimateDemand(tick, SOUTH, t1Lookup);
                        if (f == SOUTH) return t2.estimateDemand(tick, NORTH, t2Lookup);
                        return 0;
                    };

            // Simulate T0 ticking before some consumers.
            t0.onServerTick(tick, WEST);

            int[] got1 = new int[4];
            for (int c = 0; c < 4; c++) {
                got1[c] =
                        t1.draw(
                                tick,
                                SOUTH,
                                t1Faces[c],
                                quantumCap,
                                t1Lookup,
                                req -> t0.draw(tick, WEST, NORTH, req, t0Lookup, pullS));
            }
            t1.onServerTick(tick, SOUTH);
            int[] got2 = new int[4];
            for (int c = 0; c < 4; c++) {
                got2[c] =
                        t2.draw(
                                tick,
                                NORTH,
                                t2Faces[c],
                                quantumCap,
                                t2Lookup,
                                req -> t0.draw(tick, WEST, SOUTH, req, t0Lookup, pullS));
            }
            t2.onServerTick(tick, NORTH);

            int expectedEach = supplies[i] / 8;
            for (int c = 0; c < 4; c++) {
                assertEquals(expectedEach, got1[c], "tick " + tick + " T1 consumer " + c);
                assertEquals(expectedEach, got2[c], "tick " + tick + " T2 consumer " + c);
            }
            assertEquals(0, remainingSupply.get(), "tick " + tick + " should use 100% of supply");
            assertEquals(supplies[i], t0.recentOutput(tick));
            assertEquals(supplies[i] / 2, t1.recentOutput(tick));
            assertEquals(supplies[i] / 2, t2.recentOutput(tick));
        }
    }

    @Test
    void asymmetricTreeNeverExceedsSmallerBranchCapAndSpillsSurplusToLargerBranch() {
        var t0 = new KineticTransmitter();
        var t1 = new KineticTransmitter();
        var t2 = new KineticTransmitter();
        int[] t1Faces = {DOWN, UP, NORTH, WEST};
        final int quantumCap = 131_072;

        for (long step = 1; step <= 2; step++) {
            final long tick = step;
            var remainingSupply = new AtomicInteger(500_000);
            java.util.function.IntUnaryOperator pullS =
                    req -> {
                        int given = Math.min(req, remainingSupply.get());
                        remainingSupply.addAndGet(-given);
                        return given;
                    };
            java.util.function.IntUnaryOperator t1Lookup = t1::previousDemand;
            java.util.function.IntUnaryOperator t2Lookup = t2::previousDemand;
            java.util.function.IntUnaryOperator t0Lookup =
                    f -> {
                        if (f == NORTH) return t1.estimateDemand(tick, SOUTH, t1Lookup);
                        if (f == SOUTH) return t2.estimateDemand(tick, NORTH, t2Lookup);
                        return 0;
                    };

            int[] big = new int[4];
            for (int c = 0; c < 4; c++) {
                big[c] =
                        t1.draw(
                                tick,
                                SOUTH,
                                t1Faces[c],
                                quantumCap,
                                t1Lookup,
                                req -> t0.draw(tick, WEST, NORTH, req, t0Lookup, pullS));
            }
            int small =
                    t2.draw(
                            tick,
                            NORTH,
                            SOUTH,
                            quantumCap,
                            t2Lookup,
                            req -> t0.draw(tick, WEST, SOUTH, req, t0Lookup, pullS));

            if (tick == 2) {
                assertEquals(131_072, small);
                for (int c = 0; c < 4; c++) {
                    assertEquals(92_232, big[c]);
                }
                assertEquals(0, remainingSupply.get());
            }
        }
    }

    @Test
    void consumerFillingUpMidTickConservesUnspentQuotaInCarryoverWithZeroLoss() {
        var transmitter = new KineticTransmitter();
        var totalPulled = new AtomicLong();
        long totalDelivered = 0;

        // Tick 1: both EAST and NORTH draw 200 each from a 400 KU/t single-draw source.
        var drawn1 = new AtomicInteger();
        totalDelivered +=
                transmitter.draw(
                        1,
                        WEST,
                        EAST,
                        400,
                        transmitter::previousDemand,
                        req -> {
                            if (drawn1.incrementAndGet() > 1) return 0;
                            int out = Math.min(req, 400);
                            totalPulled.addAndGet(out);
                            return out;
                        });
        totalDelivered +=
                transmitter.draw(
                        1,
                        WEST,
                        NORTH,
                        400,
                        transmitter::previousDemand,
                        req -> {
                            if (drawn1.incrementAndGet() > 1) return 0;
                            int out = Math.min(req, 400);
                            totalPulled.addAndGet(out);
                            return out;
                        });

        // Tick 2: EAST draws 200 (expects NORTH to also want 400), then NORTH only needs 50!
        var drawn2 = new AtomicInteger();
        int e2 =
                transmitter.draw(
                        2,
                        WEST,
                        EAST,
                        400,
                        transmitter::previousDemand,
                        req -> {
                            if (drawn2.incrementAndGet() > 1) return 0;
                            int out = Math.min(req, 400);
                            totalPulled.addAndGet(out);
                            return out;
                        });
        int n2 =
                transmitter.draw(
                        2,
                        WEST,
                        NORTH,
                        50,
                        transmitter::previousDemand,
                        req -> {
                            if (drawn2.incrementAndGet() > 1) return 0;
                            int out = Math.min(req, 400);
                            totalPulled.addAndGet(out);
                            return out;
                        });
        assertEquals(200, e2);
        assertEquals(50, n2);
        totalDelivered += e2 + n2;

        // Tick 3: NORTH is now full (0 demand). Carryover of 150 is delivered to EAST, and only 250
        // is pulled from upstream so EAST receives its full 400 cap with zero KU lost.
        var drawn3 = new AtomicInteger();
        int e3 =
                transmitter.draw(
                        3,
                        WEST,
                        EAST,
                        400,
                        f -> 0,
                        req -> {
                            if (drawn3.incrementAndGet() > 1) return 0;
                            assertEquals(250, req);
                            int out = Math.min(req, 400);
                            totalPulled.addAndGet(out);
                            return out;
                        });
        assertEquals(400, e3);
        totalDelivered += e3;
        assertEquals(0, transmitter.carryover());
        assertEquals(totalPulled.get(), totalDelivered);
    }

    @Test
    void rotationClearsStaleStateAndIdleDeactivatesCleanly() {
        var transmitter = new KineticTransmitter();
        assertEquals(200, transmitter.draw(10, WEST, EAST, 200, f -> 0, req -> 200));
        assertTrue(transmitter.onServerTick(10, WEST));
        assertTrue(transmitter.onServerTick(11, WEST));
        assertEquals(200, transmitter.recentOutput(11));
        assertFalse(transmitter.onServerTick(12, WEST));
        assertEquals(0, transmitter.recentOutput(12));

        // Rotate input face to EAST: EAST is now input (returns 0), WEST becomes output.
        assertEquals(0, transmitter.draw(13, EAST, EAST, 200, f -> 0, req -> 200));
        assertEquals(150, transmitter.draw(13, EAST, WEST, 150, f -> 0, req -> 150));
        assertEquals(150, transmitter.recentOutput(13));
    }

    @Test
    void handlesExtremeCapsWithoutIntegerOverflow() {
        int[] caps = {
            Integer.MAX_VALUE,
            Integer.MAX_VALUE,
            Integer.MAX_VALUE,
            Integer.MAX_VALUE,
            0,
            Integer.MAX_VALUE
        };
        int[] quotas = new int[6];
        KineticTransmitter.distribute(1_000_000L, caps, quotas, 0);
        assertArrayEquals(new int[] {200_000, 200_000, 200_000, 200_000, 0, 200_000}, quotas);

        var transmitter = new KineticTransmitter();
        int got =
                transmitter.draw(
                        1,
                        WEST,
                        EAST,
                        Integer.MAX_VALUE,
                        f -> Integer.MAX_VALUE,
                        req -> {
                            assertEquals(Integer.MAX_VALUE, req);
                            return 1_000_000;
                        });
        assertEquals(200_000, got);
    }
}
