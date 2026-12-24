package com.machinera.mhera.equipment;

import static org.junit.jupiter.api.Assertions.*;

import com.machinera.mhera.content.Jetpack.Mode;
import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

class JetpackMotionTest {
    private static final Vec3 FORWARD = new Vec3(0, 0, 1);

    @Test
    void sprintAndStrafeSurviveAllVerticalControlsAndTheWireCodec() {
        var sprint = new Vec3(.34, .06, -.19);
        for (var mode : Mode.values()) {
            for (boolean emergency : new boolean[] {false, true}) {
                for (double vertical : new double[] {-.15, 0, .22}) {
                    var frame = new JetpackFrame(123, mode, emergency, 9, new Vec3(1, vertical, 0));
                    var bytes = new FriendlyByteBuf(Unpooled.buffer());
                    try {
                        frame.write(bytes);
                        var decoded = JetpackFrame.read(bytes);
                        assertFalse(bytes.isReadable());
                        assertEquals(123, decoded.playerId());
                        assertEquals(9, decoded.gauge());
                        assertEquals(mode, decoded.mode());
                        assertEquals(emergency, decoded.emergency());
                        var applied = decoded.apply(sprint);
                        if (mode != Mode.HIGH_SPEED || emergency) {
                            assertEquals(sprint.x, applied.x);
                            assertEquals(sprint.z, applied.z);
                        } else assertEquals(1, applied.x);
                        assertEquals(
                                mode == Mode.NORMAL && !emergency ? .22 : vertical,
                                applied.y,
                                1e-6);
                    } finally {
                        bytes.release();
                    }
                }
            }
        }
    }

    @Test
    void fixedAccelerationCappedGlideAndReverseNeverBackUp() {
        Vec3 v = Vec3.ZERO;
        for (int tick = 1; tick <= 100; tick++) {
            v = JetpackMotion.jet(v, FORWARD, true, false, false);
            assertEquals(Math.min(1.8, .03 * tick), v.z, 1e-6);
        }
        var turn = JetpackMotion.jet(v, new Vec3(1, 0, 0), true, false, false);
        assertTrue(turn.x > 0 && turn.z > 1.5);
        var glide = JetpackMotion.jet(v, FORWARD, false, false, false);
        assertTrue(glide.z > 1.7 && glide.z < 1.8 && glide.y < 0);
        for (int i = 0; i < 300; i++) {
            glide = JetpackMotion.jet(glide, new Vec3(0, -.8, .6), false, false, false);
            assertTrue(glide.length() <= 1.800001);
        }
        for (int tick = 1; tick <= 60; tick++) {
            v = JetpackMotion.jet(v, FORWARD, true, true, false);
            assertEquals(Math.max(0, 1.8 - .06 * tick), v.z, 1e-6);
        }
        assertTrue(JetpackMotion.jet(v, FORWARD, true, false, true).y > 0);
        assertEquals(0, JetpackMotion.impact(.4));
        assertTrue(JetpackMotion.impact(1.8) > JetpackMotion.impact(1.0));
    }
}
