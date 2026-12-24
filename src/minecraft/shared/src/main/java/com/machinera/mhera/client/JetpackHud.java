package com.machinera.mhera.client;

import com.machinera.mhera.compat.OptionalMods;
import com.machinera.mhera.equipment.JetpackFrame;
import com.machinera.mhera.gui.PanelCanvas;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;

/** The same 116 by 32 instrument is used at every scale and in every flight mode. */
public final class JetpackHud {
    private static final String ATLAS = "jetpack_hud";
    static final int WIDTH = 116, HEIGHT = 32;
    private static final int GAUGE_WIDTH = 49;
    private static final int[] ACCENTS = {0x6ce3fa, 0x6ef0bd, 0xffca61, 0xff8062};

    private JetpackHud() {}

    /** Draws the instrument at a GUI-scaled viewport corner, including its landing fade. */
    public static void draw(
            PanelCanvas canvas,
            Font font,
            JetpackFrame frame,
            int alpha,
            HudCorner corner,
            int screenWidth,
            int screenHeight,
            boolean effects) {
        int x = corner.x(screenWidth);
        boolean probe = corner == HudCorner.TOP_LEFT && OptionalMods.hasTheOneProbe();
        int y = corner.y(screenWidth, screenHeight, effects, probe);
        int row =
                frame.emergency()
                        ? 3
                        : switch (frame.mode()) {
                            case NORMAL -> 0;
                            case HOVER -> 1;
                            case HIGH_SPEED -> 2;
                        };
        int gauge = frame.gauge() < 1000 ? 3 : row;
        int ink = alpha << 24 | 0xe8f2f7;
        int accent = alpha << 24 | ACCENTS[gauge];
        canvas.blitFaded(ATLAS, x, y, 0, row * HEIGHT, WIDTH, HEIGHT, alpha);
        int filled = gaugePixels(frame.gauge());
        if (filled > 0)
            canvas.blitFaded(ATLAS, x + 32, y + 19, 0, 128 + gauge * 8, filled, 6, alpha);
        var label =
                Component.translatable(
                        switch (row) {
                            case 0 -> "item.mhera.jetpack.normal";
                            case 1 -> "item.mhera.jetpack.hover";
                            case 2 -> "hud.mhera.jetpack.high_speed";
                            default -> "hud.mhera.jetpack.reserve";
                        });
        int labelWidth = 62;
        if (frame.vector()) {
            var speed =
                    Component.translatable(
                            "item.mhera.jetpack.speed", Math.round(frame.velocity().length() * 20));
            int speedWidth = Math.min(55, font.width(speed));
            labelWidth = 76 - speedWidth - 3;
            right(canvas, font, speed, x + 108, y + 7, speedWidth, alpha << 24 | ACCENTS[row]);
        }
        if (font.width(label) <= labelWidth) canvas.text(label, x + 32, y + 7, ink, false);
        else canvas.fittedText(label, x + 32 + labelWidth / 2, y + 7, labelWidth, ink);
        String percentage =
                frame.gauge() > 0 && frame.gauge() < 100 ? "<1%" : frame.gauge() / 100 + "%";
        right(canvas, font, Component.literal(percentage), x + 108, y + 18, 25, accent);
    }

    private static void right(
            PanelCanvas canvas, Font font, Component label, int end, int y, int width, int ink) {
        int measured = font.width(label);
        if (measured > width) canvas.fittedText(label, end - width / 2, y, width, ink);
        else canvas.text(label, end - measured, y, ink, false);
    }

    static int gaugePixels(int basisPoints) {
        return basisPoints <= 0
                ? 0
                : Math.max(1, Math.round(Math.min(10000, basisPoints) * GAUGE_WIDTH / 10000f));
    }
}
