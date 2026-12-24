package com.machinera.mhera.gui;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.client.extensions.common.IClientFluidTypeExtensions;

/** Client-version binding for the native item and machine panel drawing operations on 1.20.1. */
public final class PanelGraphics {
    private static final Map<String, ResourceLocation> TEXTURES = new ConcurrentHashMap<>();

    private PanelGraphics() {}

    /**
     * Resolves a panel texture path, supporting {@code ns:path} (defaulting to {@code mhera} when
     * unqualified). Paths not already starting with {@code textures/} resolve under {@code
     * textures/gui/<name>.png}.
     */
    public static ResourceLocation texture(String path) {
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
                    return ResourceLocation.fromNamespaceAndPath(namespace, normalized);
                });
    }

    /** Bind a Machinera panel to a translated origin in a live native screen. */
    public static PanelCanvas at(GuiGraphics g, Font font, int left, int top) {
        return new FadingPanelCanvas() {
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

            public void fluid(int id, int x, int y, int width, int height) {
                if (width <= 0 || height <= 0) return;
                var fluid = BuiltInRegistries.FLUID.byId(id);
                if (fluid == null) return;
                var appearance = IClientFluidTypeExtensions.of(fluid);
                var texture = appearance.getStillTexture();
                if (texture == null) return;
                var atlas = net.minecraft.world.inventory.InventoryMenu.BLOCK_ATLAS;
                var sprite =
                        net.minecraft.client.Minecraft.getInstance()
                                .getTextureAtlas(atlas)
                                .apply(texture);
                int tint = appearance.getTintColor();
                if (tint == 0) tint = 0xFFFFFFFF;
                float red = (tint >> 16 & 255) / 255f,
                        green = (tint >> 8 & 255) / 255f,
                        blue = (tint & 255) / 255f,
                        alpha = (tint >>> 24) == 0 ? 1f : (tint >>> 24) / 255f;
                com.mojang.blaze3d.systems.RenderSystem.setShader(
                        net.minecraft.client.renderer.GameRenderer::getPositionColorTexShader);
                com.mojang.blaze3d.systems.RenderSystem.setShaderTexture(0, atlas);
                com.mojang.blaze3d.systems.RenderSystem.enableBlend();
                var matrix = g.pose().last().pose();
                var builder = com.mojang.blaze3d.vertex.Tesselator.getInstance().getBuilder();
                builder.begin(
                        com.mojang.blaze3d.vertex.VertexFormat.Mode.QUADS,
                        com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION_COLOR_TEX);
                float u0 = sprite.getU0();
                float uSpan = sprite.getU1() - u0;
                float v0 = sprite.getV0();
                float v1 = sprite.getV1();
                float vSpan = v1 - v0;
                int bottom = top + y + height;
                for (int dy = 0; dy < height; dy += 16) {
                    int tileH = Math.min(16, height - dy);
                    float y1 = bottom - dy;
                    float y0 = y1 - tileH;
                    float tv0 = v1 - vSpan * (tileH / 16f);
                    for (int dx = 0; dx < width; dx += 16) {
                        int tileW = Math.min(16, width - dx);
                        float x0 = left + x + dx;
                        float x1 = x0 + tileW;
                        float tu1 = u0 + uSpan * (tileW / 16f);
                        builder.vertex(matrix, x0, y1, 0f)
                                .color(red, green, blue, alpha)
                                .uv(u0, v1)
                                .endVertex();
                        builder.vertex(matrix, x1, y1, 0f)
                                .color(red, green, blue, alpha)
                                .uv(tu1, v1)
                                .endVertex();
                        builder.vertex(matrix, x1, y0, 0f)
                                .color(red, green, blue, alpha)
                                .uv(tu1, tv0)
                                .endVertex();
                        builder.vertex(matrix, x0, y0, 0f)
                                .color(red, green, blue, alpha)
                                .uv(u0, tv0)
                                .endVertex();
                    }
                }
                com.mojang.blaze3d.vertex.BufferUploader.drawWithShader(builder.end());
            }

            public void fill(int x, int y, int right, int bottom, int colour) {
                g.fill(left + x, top + y, left + right, top + bottom, colour);
            }

            public void text(Component text, int x, int y, int colour, boolean center) {
                g.drawString(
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
                pose.pushPose();
                try {
                    pose.translate(left + centerX, top + y, 0);
                    pose.scale(scale, scale, 1);
                    g.drawString(font, value, -width / 2, 0, colour, false);
                } finally {
                    pose.popPose();
                }
            }
        };
    }
}
