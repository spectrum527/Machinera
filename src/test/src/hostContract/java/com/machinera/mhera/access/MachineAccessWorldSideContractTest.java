package com.machinera.mhera.access;

import static org.junit.jupiter.api.Assertions.*;

import java.util.EnumSet;
import net.minecraft.core.Direction;
import org.junit.jupiter.api.Test;

/**
 * Verifies that {@link MachineAccess#worldSide(Direction, int)} maps relative faces (Up, Down,
 * Left, Right, Front, Back) as viewed by a player standing in front of the machine for all six
 * block facings.
 */
class MachineAccessWorldSideContractTest {
    private static final int UP = 0;
    private static final int DOWN = 1;
    private static final int LEFT = 2;
    private static final int RIGHT = 3;
    private static final int FRONT = 4;
    private static final int BACK = 5;

    @Test
    void horizontalFacingsResolveLeftAndRightFromViewerStandingInFront() {
        // Facing NORTH: player looks SOUTH -> Left=EAST, Right=WEST
        assertFaceTable(
                Direction.NORTH,
                Direction.UP,
                Direction.DOWN,
                Direction.EAST,
                Direction.WEST,
                Direction.NORTH,
                Direction.SOUTH);
        // Facing SOUTH: player looks NORTH -> Left=WEST, Right=EAST
        assertFaceTable(
                Direction.SOUTH,
                Direction.UP,
                Direction.DOWN,
                Direction.WEST,
                Direction.EAST,
                Direction.SOUTH,
                Direction.NORTH);
        // Facing EAST: player looks WEST -> Left=SOUTH, Right=NORTH
        assertFaceTable(
                Direction.EAST,
                Direction.UP,
                Direction.DOWN,
                Direction.SOUTH,
                Direction.NORTH,
                Direction.EAST,
                Direction.WEST);
        // Facing WEST: player looks EAST -> Left=NORTH, Right=SOUTH
        assertFaceTable(
                Direction.WEST,
                Direction.UP,
                Direction.DOWN,
                Direction.NORTH,
                Direction.SOUTH,
                Direction.WEST,
                Direction.EAST);
    }

    @Test
    void verticalFacingsResolveLeftAndRightFromViewerStandingInFront() {
        // Facing UP (model x=270, top=SOUTH): viewer looks DOWN with head toward SOUTH ->
        // Left=EAST,
        // Right=WEST
        assertFaceTable(
                Direction.UP,
                Direction.SOUTH,
                Direction.NORTH,
                Direction.EAST,
                Direction.WEST,
                Direction.UP,
                Direction.DOWN);
        // Facing DOWN (model x=90, top=NORTH): viewer looks UP with head toward NORTH -> Left=EAST,
        // Right=WEST
        assertFaceTable(
                Direction.DOWN,
                Direction.NORTH,
                Direction.SOUTH,
                Direction.EAST,
                Direction.WEST,
                Direction.DOWN,
                Direction.UP);
    }

    @Test
    void everyFacingFormsRightHandedViewerBasisAndBijection() {
        for (Direction front : Direction.values()) {
            var seen = EnumSet.noneOf(Direction.class);
            for (int face = 0; face < 6; face++) {
                seen.add(MachineAccess.worldSide(front, face));
            }
            assertEquals(6, seen.size(), "Bijection failed for facing " + front);

            Direction look = front.getOpposite();
            Direction up = MachineAccess.worldSide(front, UP);
            Direction right = MachineAccess.worldSide(front, RIGHT);
            // Cross product (look x up) must equal viewer's right in Minecraft's right-handed world
            int cx = look.getStepY() * up.getStepZ() - look.getStepZ() * up.getStepY();
            int cy = look.getStepZ() * up.getStepX() - look.getStepX() * up.getStepZ();
            int cz = look.getStepX() * up.getStepY() - look.getStepY() * up.getStepX();
            assertEquals(right.getStepX(), cx, "Right X mismatch for facing " + front);
            assertEquals(right.getStepY(), cy, "Right Y mismatch for facing " + front);
            assertEquals(right.getStepZ(), cz, "Right Z mismatch for facing " + front);
        }
    }

    private static void assertFaceTable(
            Direction front,
            Direction expectedUp,
            Direction expectedDown,
            Direction expectedLeft,
            Direction expectedRight,
            Direction expectedFront,
            Direction expectedBack) {
        assertEquals(expectedUp, MachineAccess.worldSide(front, UP));
        assertEquals(expectedDown, MachineAccess.worldSide(front, DOWN));
        assertEquals(expectedLeft, MachineAccess.worldSide(front, LEFT));
        assertEquals(expectedRight, MachineAccess.worldSide(front, RIGHT));
        assertEquals(expectedFront, MachineAccess.worldSide(front, FRONT));
        assertEquals(expectedBack, MachineAccess.worldSide(front, BACK));
    }
}
