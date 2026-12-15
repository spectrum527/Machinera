package com.machinera.mhera.industrial;

import static org.junit.jupiter.api.Assertions.*;

import java.util.HashSet;
import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import org.junit.jupiter.api.Test;

class PumpSourceContractTest {
    private static final BlockPos INTAKE = new BlockPos(-16, 40, 15);

    @Test
    void countsFaceConnectedSourcesOnceAndStopsAtTheThreshold() {
        var pump = new PumpSource();
        var blocks = new HashSet<BlockPos>();
        blocks.add(INTAKE);
        for (var side : Direction.values()) blocks.add(INTAKE.relative(side));
        blocks.add(INTAKE.above().north().east());
        assertFalse(pump.connected(INTAKE, 8, blocks::contains));
        assertTrue(pump.connected(INTAKE, 7, blocks::contains));
        assertTrue(pump.connected(INTAKE, 1, pos -> fail("The intake is already a source")));
    }

    @Test
    void cachedPoolRespondsToCuttingAndRestoringABridgeAndMovingTheIntake() {
        var pump = new PumpSource();
        var blocks = new HashSet<>(Set.of(INTAKE, INTAKE.east(), INTAKE.east(2), INTAKE.east(3)));
        assertTrue(pump.connected(INTAKE, 4, blocks::contains));
        blocks.remove(INTAKE.east(2));
        assertFalse(pump.connected(INTAKE, 4, blocks::contains));
        blocks.add(INTAKE.east(2));
        assertTrue(pump.connected(INTAKE, 4, blocks::contains));
        blocks.add(INTAKE.above(2));
        assertFalse(pump.connected(INTAKE.above(2), 4, blocks::contains));
    }

    @Test
    void anOceanNeverExpandsBeyondTheConfiguredNumberOfSources() {
        var visited = new HashSet<BlockPos>();
        var pump = new PumpSource();
        assertTrue(pump.connected(INTAKE, 4096, pos -> visited.add(pos.immutable())));
        assertEquals(4095, visited.size());
        assertFalse(visited.contains(INTAKE));
    }

    @Test
    void repeatedDrawsCheckOnlyKnownSourcesOrTheSmallPoolBoundary() {
        var pump = new PumpSource();
        var reads = new HashSet<BlockPos>();
        Predicate<BlockPos> line =
                pos -> {
                    assertTrue(reads.add(pos.immutable()), "Revisited " + pos);
                    return pos.getX() == INTAKE.getX() && pos.getY() == INTAKE.getY();
                };
        assertTrue(pump.connected(INTAKE, 256, line));
        assertTrue(reads.size() > 256);
        reads.clear();
        assertTrue(pump.connected(INTAKE, 256, line));
        assertTrue(reads.size() <= 256);
        assertTrue(
                reads.stream()
                        .allMatch(
                                pos -> pos.getX() == INTAKE.getX() && pos.getY() == INTAKE.getY()));

        var small = Set.of(INTAKE, INTAKE.north(), INTAKE.west(), INTAKE.north().west());
        assertFalse(pump.connected(INTAKE, 256, small::contains));
        assertFalse(
                pump.connected(
                        INTAKE,
                        256,
                        pos -> {
                            assertFalse(small.contains(pos));
                            return false;
                        }));
    }
}
