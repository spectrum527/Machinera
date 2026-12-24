package com.machinera.mhera.gui;

import com.mojang.blaze3d.systems.RenderSystem;

/** The pre-26 GUI uses shader colour for alpha. Restore it before drawing other overlays. */
interface FadingPanelCanvas extends PanelCanvas {
    @Override
    default void blitFaded(
            String gui, int x, int y, int u, int v, int width, int height, int alpha) {
        if (alpha <= 0) return;
        if (alpha >= 255) {
            blit(gui, x, y, u, v, width, height);
            return;
        }
        float[] colour = RenderSystem.getShaderColor();
        float oldAlpha = colour[3];
        boolean blending = org.lwjgl.opengl.GL11.glIsEnabled(org.lwjgl.opengl.GL11.GL_BLEND);
        if (!blending) RenderSystem.enableBlend();
        RenderSystem.setShaderColor(colour[0], colour[1], colour[2], oldAlpha * alpha / 255f);
        try {
            blit(gui, x, y, u, v, width, height);
        } finally {
            RenderSystem.setShaderColor(colour[0], colour[1], colour[2], oldAlpha);
            if (!blending) RenderSystem.disableBlend();
        }
    }
}
