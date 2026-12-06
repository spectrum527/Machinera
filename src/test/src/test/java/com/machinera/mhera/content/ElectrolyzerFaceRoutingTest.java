package com.machinera.mhera.content;

import static org.junit.jupiter.api.Assertions.*;

import com.machinera.mhera.content.ElectrolyzerFaceRouting.Role;
import org.junit.jupiter.api.Test;

/** Unit tests for the industrial Electrolyzer six-face relative fluid routing model. */
class ElectrolyzerFaceRoutingTest {
    @Test
    void defaultSixFaceLayoutPreservesBackwardsCompatibility() {
        var routing = new ElectrolyzerFaceRouting();

        assertTrue(routing.isDefault());
        assertEquals(ElectrolyzerFaceRouting.DEFAULT_PACKED, routing.pack());
        assertEquals(0, routing.pack() & ~ElectrolyzerFaceRouting.PACKED_MASK);

        // DOWN = PRODUCT_1 (autoPush)
        assertEquals(Role.PRODUCT_1, routing.role(ElectrolyzerFaceRouting.FACE_DOWN));
        assertTrue(routing.isAutoPush(ElectrolyzerFaceRouting.FACE_DOWN));
        assertFalse(routing.allowsInput(ElectrolyzerFaceRouting.FACE_DOWN));
        assertTrue(routing.allowsOutput(ElectrolyzerFaceRouting.FACE_DOWN));
        assertEquals(0, routing.outputSlot(ElectrolyzerFaceRouting.FACE_DOWN));
        assertTrue(routing.allowsOutputSlot(ElectrolyzerFaceRouting.FACE_DOWN, 0));
        assertFalse(routing.allowsOutputSlot(ElectrolyzerFaceRouting.FACE_DOWN, 1));
        assertFalse(routing.allowsOutputSlot(ElectrolyzerFaceRouting.FACE_DOWN, 2));

        // UP = PRODUCT_2 (autoPush)
        assertEquals(Role.PRODUCT_2, routing.role(ElectrolyzerFaceRouting.FACE_UP));
        assertTrue(routing.isAutoPush(ElectrolyzerFaceRouting.FACE_UP));
        assertFalse(routing.allowsInput(ElectrolyzerFaceRouting.FACE_UP));
        assertTrue(routing.allowsOutput(ElectrolyzerFaceRouting.FACE_UP));
        assertEquals(1, routing.outputSlot(ElectrolyzerFaceRouting.FACE_UP));
        assertFalse(routing.allowsOutputSlot(ElectrolyzerFaceRouting.FACE_UP, 0));
        assertTrue(routing.allowsOutputSlot(ElectrolyzerFaceRouting.FACE_UP, 1));
        assertFalse(routing.allowsOutputSlot(ElectrolyzerFaceRouting.FACE_UP, 2));

        // BACK = PRODUCT_3 (autoPush)
        assertEquals(Role.PRODUCT_3, routing.role(ElectrolyzerFaceRouting.FACE_BACK));
        assertTrue(routing.isAutoPush(ElectrolyzerFaceRouting.FACE_BACK));
        assertFalse(routing.allowsInput(ElectrolyzerFaceRouting.FACE_BACK));
        assertTrue(routing.allowsOutput(ElectrolyzerFaceRouting.FACE_BACK));
        assertEquals(2, routing.outputSlot(ElectrolyzerFaceRouting.FACE_BACK));
        assertFalse(routing.allowsOutputSlot(ElectrolyzerFaceRouting.FACE_BACK, 0));
        assertFalse(routing.allowsOutputSlot(ElectrolyzerFaceRouting.FACE_BACK, 1));
        assertTrue(routing.allowsOutputSlot(ElectrolyzerFaceRouting.FACE_BACK, 2));

        // LEFT / RIGHT / FRONT = INPUT (!autoPush)
        for (int face :
                new int[] {
                    ElectrolyzerFaceRouting.FACE_LEFT,
                    ElectrolyzerFaceRouting.FACE_RIGHT,
                    ElectrolyzerFaceRouting.FACE_FRONT
                }) {
            assertEquals(Role.INPUT, routing.role(face));
            assertFalse(routing.isAutoPush(face));
            assertTrue(routing.allowsInput(face));
            assertFalse(routing.allowsOutput(face));
            assertEquals(ElectrolyzerFaceRouting.NO_OUTPUT_SLOT, routing.outputSlot(face));
            assertFalse(routing.allowsOutputSlot(face, 0));
            assertFalse(routing.allowsOutputSlot(face, 1));
            assertFalse(routing.allowsOutputSlot(face, 2));
        }

        // Out-of-range face indices return safe defaults and ignore mutations.
        for (int invalidFace : new int[] {-1, 6, 42}) {
            assertEquals(Role.NONE, routing.role(invalidFace));
            assertFalse(routing.isAutoPush(invalidFace));
            assertFalse(routing.allowsInput(invalidFace));
            assertFalse(routing.allowsOutput(invalidFace));
            assertEquals(ElectrolyzerFaceRouting.NO_OUTPUT_SLOT, routing.outputSlot(invalidFace));
            assertFalse(routing.allowsOutputSlot(invalidFace, 0));
            assertFalse(routing.setRole(invalidFace, Role.PRODUCT_1));
            assertFalse(routing.cycleRole(invalidFace, 1));
            assertFalse(routing.setAutoPush(invalidFace, true));
            assertFalse(routing.toggleAutoPush(invalidFace));
        }
    }

    @Test
    void cycleRoleForwardAndBackwardManagesAutoPushTransitions() {
        var routing = new ElectrolyzerFaceRouting();
        int face = ElectrolyzerFaceRouting.FACE_LEFT;
        assertEquals(Role.INPUT, routing.role(face));
        assertFalse(routing.isAutoPush(face));

        // Stepping into an output role from INPUT enables autoPush automatically.
        assertTrue(routing.cycleRole(face, 1));
        assertEquals(Role.PRODUCT_1, routing.role(face));
        assertTrue(routing.isAutoPush(face));
        assertFalse(routing.isDefault());

        // Manually turning off autoPush persists while cycling across output roles.
        assertTrue(routing.toggleAutoPush(face));
        assertFalse(routing.isAutoPush(face));
        assertTrue(routing.cycleRole(face, 1));
        assertEquals(Role.PRODUCT_2, routing.role(face));
        assertFalse(routing.isAutoPush(face));
        assertTrue(routing.cycleRole(face, 1));
        assertEquals(Role.PRODUCT_3, routing.role(face));
        assertFalse(routing.isAutoPush(face));
        assertTrue(routing.cycleRole(face, 1));
        assertEquals(Role.ANY_OUTPUT, routing.role(face));
        assertFalse(routing.isAutoPush(face));

        // Re-enable autoPush, then wrap forward into NONE -> autoPush is forced off.
        assertTrue(routing.setAutoPush(face, true));
        assertTrue(routing.isAutoPush(face));
        assertTrue(routing.cycleRole(face, 1));
        assertEquals(Role.NONE, routing.role(face));
        assertFalse(routing.isAutoPush(face));
        assertFalse(routing.setAutoPush(face, true));
        assertFalse(routing.toggleAutoPush(face));

        // Backward wrap from NONE -> ANY_OUTPUT re-enables autoPush automatically.
        assertTrue(routing.cycleRole(face, -1));
        assertEquals(Role.ANY_OUTPUT, routing.role(face));
        assertTrue(routing.isAutoPush(face));

        // Backward steps through PRODUCT_3 -> PRODUCT_2 -> PRODUCT_1 -> INPUT disable autoPush on
        // INPUT.
        assertTrue(routing.cycleRole(face, -1));
        assertEquals(Role.PRODUCT_3, routing.role(face));
        assertTrue(routing.isAutoPush(face));
        assertTrue(routing.cycleRole(face, -1));
        assertEquals(Role.PRODUCT_2, routing.role(face));
        assertTrue(routing.cycleRole(face, -1));
        assertEquals(Role.PRODUCT_1, routing.role(face));
        assertTrue(routing.cycleRole(face, -1));
        assertEquals(Role.INPUT, routing.role(face));
        assertFalse(routing.isAutoPush(face));

        // Zero or full-period cycle is a no-op.
        assertFalse(routing.cycleRole(face, 0));
        assertFalse(routing.cycleRole(face, Role.values().length));

        // setRole(null) normalizes to NONE and clears autoPush.
        assertTrue(routing.setRole(ElectrolyzerFaceRouting.FACE_DOWN, null));
        assertEquals(Role.NONE, routing.role(ElectrolyzerFaceRouting.FACE_DOWN));
        assertFalse(routing.isAutoPush(ElectrolyzerFaceRouting.FACE_DOWN));
        assertFalse(routing.setRole(ElectrolyzerFaceRouting.FACE_DOWN, Role.NONE));
    }

    @Test
    void packUnpackAndFromPackedRoundTripAllFacesAndSanitizeDirtyBits() {
        var routing = new ElectrolyzerFaceRouting();
        var roles = Role.values();

        // Exhaustively test every face x role x autoPush combination.
        for (int face = 0; face < ElectrolyzerFaceRouting.FACE_COUNT; face++) {
            for (Role role : roles) {
                for (boolean push : new boolean[] {false, true}) {
                    routing.resetDefaults();
                    routing.setRole(face, role);
                    routing.setAutoPush(face, push);

                    int packed = routing.pack();
                    assertEquals(0, packed & ~ElectrolyzerFaceRouting.PACKED_MASK);

                    var decoded = ElectrolyzerFaceRouting.fromPacked(packed);
                    assertEquals(routing, decoded);
                    assertEquals(routing.hashCode(), decoded.hashCode());
                    assertEquals(role, decoded.role(face));
                    assertEquals(role.allowsOutput() && push, decoded.isAutoPush(face));

                    var unpacked = new ElectrolyzerFaceRouting();
                    unpacked.setRole(ElectrolyzerFaceRouting.FACE_UP, Role.NONE);
                    unpacked.unpack(packed);
                    assertEquals(routing, unpacked);
                }
            }
        }

        // Simultaneous multi-face custom combination round-trip.
        var mixed = new ElectrolyzerFaceRouting();
        mixed.setRole(ElectrolyzerFaceRouting.FACE_UP, Role.ANY_OUTPUT);
        mixed.setAutoPush(ElectrolyzerFaceRouting.FACE_UP, true);
        mixed.setRole(ElectrolyzerFaceRouting.FACE_DOWN, Role.NONE);
        mixed.setRole(ElectrolyzerFaceRouting.FACE_LEFT, Role.PRODUCT_3);
        mixed.setAutoPush(ElectrolyzerFaceRouting.FACE_LEFT, false);
        mixed.setRole(ElectrolyzerFaceRouting.FACE_RIGHT, Role.PRODUCT_1);
        mixed.setAutoPush(ElectrolyzerFaceRouting.FACE_RIGHT, true);
        mixed.setRole(ElectrolyzerFaceRouting.FACE_FRONT, Role.PRODUCT_2);
        mixed.setAutoPush(ElectrolyzerFaceRouting.FACE_FRONT, true);
        mixed.setRole(ElectrolyzerFaceRouting.FACE_BACK, Role.INPUT);
        assertEquals(mixed, ElectrolyzerFaceRouting.fromPacked(mixed.pack()));

        // High dirty bits (bits 24..31) are ignored safely.
        var withHighDirtyBits =
                ElectrolyzerFaceRouting.fromPacked(
                        ElectrolyzerFaceRouting.DEFAULT_PACKED | 0xFF000000);
        assertTrue(withHighDirtyBits.isDefault());
        assertEquals(ElectrolyzerFaceRouting.DEFAULT_PACKED, withHighDirtyBits.pack());

        // Illegal 3-bit role codes 6 and 7 with autoPush bits set fall back to NONE / !autoPush.
        int illegalRolesWithPush = 0;
        for (int face = 0; face < ElectrolyzerFaceRouting.FACE_COUNT; face++) {
            int illegalCode = (face % 2 == 0) ? 6 : 7;
            illegalRolesWithPush |= illegalCode << (face * 3);
            illegalRolesWithPush |= 1 << (18 + face);
        }
        var sanitized = ElectrolyzerFaceRouting.fromPacked(illegalRolesWithPush);
        for (int face = 0; face < ElectrolyzerFaceRouting.FACE_COUNT; face++) {
            assertEquals(Role.NONE, sanitized.role(face));
            assertFalse(sanitized.isAutoPush(face));
        }
        assertEquals(0, sanitized.pack());

        // AutoPush bit set on NONE or INPUT faces is sanitized to false.
        int inputWithPush =
                (Role.INPUT.ordinal() << (ElectrolyzerFaceRouting.FACE_FRONT * 3))
                        | (1 << (18 + ElectrolyzerFaceRouting.FACE_FRONT))
                        | (1 << (18 + ElectrolyzerFaceRouting.FACE_UP));
        var cleanInput = ElectrolyzerFaceRouting.fromPacked(inputWithPush);
        assertEquals(Role.INPUT, cleanInput.role(ElectrolyzerFaceRouting.FACE_FRONT));
        assertFalse(cleanInput.isAutoPush(ElectrolyzerFaceRouting.FACE_FRONT));
        assertEquals(Role.NONE, cleanInput.role(ElectrolyzerFaceRouting.FACE_UP));
        assertFalse(cleanInput.isAutoPush(ElectrolyzerFaceRouting.FACE_UP));
        assertEquals(
                Role.INPUT.ordinal() << (ElectrolyzerFaceRouting.FACE_FRONT * 3),
                cleanInput.pack());

        // Role.fromCode bounds safety.
        assertEquals(Role.NONE, Role.fromCode(-1));
        assertEquals(Role.NONE, Role.fromCode(6));
        assertEquals(Role.NONE, Role.fromCode(7));
    }

    @Test
    void rolePredicatesOutputSlotsCopyAndResetDefaultsBehaveCorrectly() {
        var routing = new ElectrolyzerFaceRouting();

        routing.setRole(ElectrolyzerFaceRouting.FACE_FRONT, Role.ANY_OUTPUT);
        assertFalse(routing.allowsInput(ElectrolyzerFaceRouting.FACE_FRONT));
        assertTrue(routing.allowsOutput(ElectrolyzerFaceRouting.FACE_FRONT));
        assertEquals(
                ElectrolyzerFaceRouting.ANY_OUTPUT_SLOT,
                routing.outputSlot(ElectrolyzerFaceRouting.FACE_FRONT));
        assertTrue(routing.allowsOutputSlot(ElectrolyzerFaceRouting.FACE_FRONT, 0));
        assertTrue(routing.allowsOutputSlot(ElectrolyzerFaceRouting.FACE_FRONT, 1));
        assertTrue(routing.allowsOutputSlot(ElectrolyzerFaceRouting.FACE_FRONT, 2));
        assertFalse(routing.allowsOutputSlot(ElectrolyzerFaceRouting.FACE_FRONT, -1));
        assertFalse(routing.allowsOutputSlot(ElectrolyzerFaceRouting.FACE_FRONT, 3));

        routing.setRole(ElectrolyzerFaceRouting.FACE_RIGHT, Role.NONE);
        assertFalse(routing.allowsInput(ElectrolyzerFaceRouting.FACE_RIGHT));
        assertFalse(routing.allowsOutput(ElectrolyzerFaceRouting.FACE_RIGHT));
        assertEquals(
                ElectrolyzerFaceRouting.NO_OUTPUT_SLOT,
                routing.outputSlot(ElectrolyzerFaceRouting.FACE_RIGHT));
        for (int slot = -1; slot <= 3; slot++) {
            assertFalse(routing.allowsOutputSlot(ElectrolyzerFaceRouting.FACE_RIGHT, slot));
        }

        // copy() produces an independent snapshot.
        var copy = routing.copy();
        assertEquals(routing, copy);
        copy.setRole(ElectrolyzerFaceRouting.FACE_UP, Role.INPUT);
        assertNotEquals(routing, copy);
        assertEquals(Role.PRODUCT_2, routing.role(ElectrolyzerFaceRouting.FACE_UP));

        // resetDefaults() restores every face back to DEFAULT_PACKED.
        for (int face = 0; face < ElectrolyzerFaceRouting.FACE_COUNT; face++) {
            routing.setRole(face, Role.NONE);
        }
        assertFalse(routing.isDefault());
        routing.resetDefaults();
        assertTrue(routing.isDefault());
        assertEquals(ElectrolyzerFaceRouting.DEFAULT_PACKED, routing.pack());
    }
}
