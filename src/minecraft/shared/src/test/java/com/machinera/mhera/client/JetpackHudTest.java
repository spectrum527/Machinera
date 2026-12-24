package com.machinera.mhera.client;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class JetpackHudTest {
    @Test
    void anchorsStayInsideScaledViewportAndClearTheSurvivalBars() {
        assertEquals(HudCorner.BOTTOM_RIGHT, HudCorner.DEFAULT);
        for (int width : new int[] {320, 427, 479, 480, 640, 1024}) {
            int height = Math.max(240, width * 9 / 16);
            for (var corner : HudCorner.values()) {
                int left = corner.x(width);
                int top = corner.y(width, height, false, false);
                boolean right = corner == HudCorner.BOTTOM_RIGHT || corner == HudCorner.TOP_RIGHT;
                boolean bottom =
                        corner == HudCorner.BOTTOM_RIGHT || corner == HudCorner.BOTTOM_LEFT;
                assertEquals(6, right ? width - left - JetpackHud.WIDTH : left);
                if (bottom) {
                    assertTrue(top > height / 2);
                    assertTrue(
                            left + JetpackHud.WIDTH <= width / 2 - 118
                                    || left >= width / 2 + 118
                                    || top + JetpackHud.HEIGHT <= height - 58);
                } else assertEquals(6, top);
                assertTrue(top + JetpackHud.HEIGHT <= height - 6);
                int effects = corner.y(width, height, true, false);
                if (corner == HudCorner.TOP_RIGHT) assertTrue(effects >= 52);
                else assertEquals(top, effects);
                int probe = corner.y(width, height, false, true);
                if (corner == HudCorner.TOP_LEFT)
                    assertTrue(probe >= 82 && probe + JetpackHud.HEIGHT <= height - 6);
                else assertEquals(top, probe);
            }
        }
    }

    @Test
    void gaugeClipsAndKeepsTheLastDropVisible() {
        assertEquals(0, JetpackHud.gaugePixels(0));
        assertEquals(1, JetpackHud.gaugePixels(1));
        assertEquals(49, JetpackHud.gaugePixels(10000));
        assertEquals(49, JetpackHud.gaugePixels(10001));
        for (int i = 0; i < 10000; i++)
            assertTrue(JetpackHud.gaugePixels(i) <= JetpackHud.gaugePixels(i + 1));
    }
}
