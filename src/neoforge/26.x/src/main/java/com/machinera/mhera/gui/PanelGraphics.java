package com.machinera.mhera.gui;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/** Client-version binding for the native item and machine panel drawing operations. */
public final class PanelGraphics {
    private static final Map<String, Identifier> TEXTURES = new ConcurrentHashMap<>();

    private PanelGraphics() {}

    /**
     * Resolves a panel texture path, supporting {@code ns:path} (defaulting to {@code mhera} when
     * unqualified). Paths not already starting with {@code textures/} resolve under {@code
     * textures/gui/<name>.png}.
     */
    public static Identifier texture(String path) {
        return TEXTURES.computeIfAbsent(
                path,
                raw -> {
                    int colon = raw.indexOf(':');
                    String namespace = colon > 0 ? raw.substring(0, colon) : "mhera";
                    String local = colon >= 0 ? raw.substring(colon + 1) : raw;
                    String normalized =
                            local.startsWith("textures/")
                                    ? (local.endsWith(".png") ? local : local + ".png")
                                    : "textures/gui/"
                                            + (local.endsWith(".png") ? local : local + ".png");
                    return Identifier.fromNamespaceAndPath(namespace, normalized);
                });
    }

    /** Bind a Machinera panel to a translated origin in a live native screen. */
    public static PanelCanvas at(GuiGraphicsExtractor g, Font font, int left, int top) {
        return new PanelCanvas() {
            public void blit(
                    String gui,
                    int x,
                    int y,
                    int u,
                    int v,
                    int width,
                    int height,
                    int textureWidth,
                    int textureHeight) {
                if (width <= 0 || height <= 0) return;
                g.blit(
                        net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED,
                        texture(gui),
                        left + x,
                        top + y,
                        (float) u,
                        (float) v,
                        width,
                        height,
                        textureWidth,
                        textureHeight);
            }

            @Override
            public void blitFaded(
                    String gui, int x, int y, int u, int v, int width, int height, int alpha) {
                if (alpha <= 0 || width <= 0 || height <= 0) return;
                g.blit(
                        net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED,
                        texture(gui),
                        left + x,
                        top + y,
                        (float) u,
                        (float) v,
                        width,
                        height,
                        256,
                        256,
                        (alpha << 24) | 0xffffff);
            }

            public void fluid(int id, int x, int y, int width, int height) {
                if (width <= 0 || height <= 0) return;
                var fluid = net.minecraft.core.registries.BuiltInRegistries.FLUID.byId(id);
                if (fluid == null) return;
                var state = fluid.defaultFluidState();
                var model =
                        net.minecraft.client.Minecraft.getInstance()
                                .getModelManager()
                                .getFluidStateModelSet()
                                .get(state);
                var still = model.stillMaterial();
                if (still == null) return;
                int color = 0xFFFFFFFF;
                var fTint = model.fluidTintSource();
                if (fTint != null) {
                    color = fTint.color(state);
                } else {
                    var bTint = model.tintSource();
                    if (bTint != null) {
                        color = bTint.color(state.createLegacyBlock());
                    }
                }
                if ((color & 0xFFFFFF) == 0 && (color >>> 24) == 0) {
                    color = 0xFFFFFFFF;
                }
                if ((fluid == net.minecraft.world.level.material.Fluids.WATER
                                || fluid == net.minecraft.world.level.material.Fluids.FLOWING_WATER)
                        && (color & 0xFFFFFF) == 0xFFFFFF) {
                    color = 0xFF3F76E4;
                }
                if ((color & 0xFF000000) == 0) {
                    color |= 0xFF000000;
                }
                var sprite = still.sprite();
                int x0 = left + x;
                int y0 = top + y;
                int bottom = y0 + height;
                g.enableScissor(x0, y0, x0 + width, bottom);
                try {
                    for (int dy = 0; dy < height; dy += 16) {
                        int tileY = bottom - dy - 16;
                        for (int dx = 0; dx < width; dx += 16) {
                            g.blitSprite(
                                    net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED,
                                    sprite,
                                    x0 + dx,
                                    tileY,
                                    16,
                                    16,
                                    color);
                        }
                    }
                } finally {
                    g.disableScissor();
                }
            }

            public void fill(int x, int y, int right, int bottom, int colour) {
                g.fill(left + x, top + y, left + right, top + bottom, colour);
            }

            public void text(Component text, int x, int y, int colour, boolean center) {
                g.text(
                        font,
                        text,
                        left + x - (center ? font.width(text) / 2 : 0),
                        top + y,
                        colour,
                        false);
            }

            @Override
            public void fittedText(Component value, int centerX, int y, int maxWidth, int colour) {
                int width = font.width(value);
                if (width <= maxWidth) {
                    text(value, centerX, y, colour, true);
                    return;
                }
                float scale = (float) maxWidth / width;
                var pose = g.pose();
                pose.pushMatrix();
                try {
                    pose.translate(left + centerX, top + y);
                    pose.scale(scale);
                    g.text(font, value, -width / 2, 0, colour, false);
                } finally {
                    pose.popMatrix();
                }
            }
        };
    }
}
