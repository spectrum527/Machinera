package com.machinera.mhera.industrial;

import com.machinera.mhera.content.PowerGrid;
import com.machinera.mhera.gui.PanelCanvas;
import net.minecraft.network.chat.Component;

/** Fills the active regions of the Machinera control panels from synchronized server readings. */
final class PowerPanel {
    private static final int INK = 0xff263340, LIGHT = 0xffcee4e8;
    private static final int LCD = 0xff8de6ee;
    private static final int LCD_SUB = 0xff92a8b8;
    private static final int CREATIVE_BTN_X = 10;
    private static final int CREATIVE_BTN_Y = 48;
    private static final int CREATIVE_BTN_W = 24;
    private static final int CREATIVE_BTN_H = 26;
    private static final int CREATIVE_BTN_STRIDE = 26;
    private static final String[] CREATIVE_TIER_NAMES = {"I", "II", "III", "IV", "V", "VI"};

    private PowerPanel() {}

    static void draw(PowerMenu menu, Component title, PanelCanvas g) {
        draw(menu, title, g, -10000, -10000);
    }

    static void draw(PowerMenu menu, Component title, PanelCanvas g, int mouseX, int mouseY) {
        var layout = menu.layout;
        int width = layout.width(),
                energy = menu.value(2),
                capacity = menu.value(14),
                status = menu.value(12);
        if (layout.assembled()) {
            g.frame(0, 0, width, layout.height());
            for (var slot : menu.slots) if (slot.isActive()) g.slot(slot.x, slot.y);
        } else g.background(layout.texture(), width, layout.height());
        if (menu.kind.chargeSlot() >= 0 && !layout.assembled()) {
            int[] at = layout.origin(8);
            g.slot(at[0], at[1]);
        }
        if (menu.kind != PowerKind.NUKE) {
            int headingWidth = menu.core() ? 125 : width - 16;
            g.fittedText(
                    title, menu.core() ? 105 : width / 2, menu.core() ? 7 : 6, headingWidth, INK);
        }
        if (menu.core()) {
            ReactorPanel.draw(menu, g);
        } else if (menu.kind.lowTier() > 0) {
            splitter(g, menu, energy, capacity, status);
        } else if (menu.kind == PowerKind.GEO_GENERATOR) {
            bar(g, layout.texture(), 112, 27, 176, 0, 24, 8, energy, capacity);
            fluidGauge(g, 72, 22, 15, 50, status, 8000, "minecraft:lava", 0x99d36f26);
            g.blit("guifluidgenerator", 79, 26, 185, 79, 7, 41);
        } else if (menu.kind.trader()) {
            if (menu.guest) {
                g.text(
                        Component.translatable(
                                menu.kind == PowerKind.ENERGY_O_MAT
                                        ? "mhera.panel.credit"
                                        : "mhera.panel.trades",
                                status),
                        10,
                        34,
                        INK,
                        false);
            } else if (menu.kind == PowerKind.ENERGY_O_MAT) {
                g.text(Component.literal((menu.data.get(16) & 0xffff) + " FE"), 133, 25, INK, true);
                g.text(Component.literal("−       +"), 133, 43, INK, true);
            } else g.text(Component.translatable("mhera.panel.trades", status), 116, 39, INK, true);
        } else if (menu.kind == PowerKind.MAGNETIZER) {
            int filled =
                    capacity <= 0 || energy <= 0
                            ? 0
                            : Math.max(1, (int) (36L * Math.min(energy, capacity) / capacity));
            if (filled > 0) g.blit(layout.texture(), 20, 74 - filled, 200, 36 - filled, 8, filled);
            if (menu.data.get(17) != 0) g.blit(layout.texture(), 63, 26, 0, 205, 67, 11);
            g.fittedText(Component.literal(energy + " / " + capacity + " FE"), 96, 86, 98, LCD);
        } else if (menu.kind == PowerKind.REACTOR_FLUID_PORT) {
            moderator(g, menu, 8, 19, 160);
            g.text(Component.literal(menu.data.get(10) + " mB"), 41, 65, INK, true);
            g.text(Component.literal(menu.data.get(11) + " mB"), 135, 65, INK, true);
        } else if (layout.assembled()) {
            if (menu.kind == PowerKind.RT_GENERATOR) {
                g.blit("common", 115, 38, 128, 7, 32, 17);
                bar(g, "common", 119, 42, 132, 43, 24, 8, energy, capacity);
            } else if (menu.kind == PowerKind.RCI_LZH || menu.kind == PowerKind.RCI_RSH) {
                g.blit("common", 8, 40, 100, 64, 12, 14);
            } else if (menu.kind == PowerKind.SOLAR_GENERATOR) {
                g.blit(
                        "overlay/solar_sun",
                        81,
                        47,
                        menu.data.get(17) > 0 ? 14 : 0,
                        0,
                        14,
                        14,
                        28,
                        14);
            } else if (menu.kind == PowerKind.TELEPORTER) {
                g.text(Component.translatable("mhera.panel.teleporter"), width / 2, 40, INK, true);
            } else if (menu.kind == PowerKind.CREATIVE_GENERATOR) {
                drawCreativeGenerator(g, status, mouseX, mouseY);
            } else g.text(Component.literal(energy + " FE"), 44, 39, INK, true);
        }
    }

    private static void moderator(PanelCanvas g, PowerMenu menu, int x, int y, int width) {
        int kind = menu.data.get(22);
        g.fill(x, y - 1, x + width, y + 10, 0xff132431);
        for (int i = 0; i < 2; i++) {
            String label =
                    kind == 0
                            ? "mhera.panel." + (i == 0 ? "moderator" : "isotope")
                            : "fluid.mhera." + (i == 0 ? "heavy_water" : "superheavy_water");
            if (kind == 1) label = i == 0 ? "block.minecraft.water" : "fluid.mhera.heavy_water";
            g.fittedText(
                    Component.translatable(label).append(" " + menu.data.get(23 + i) + " mB"),
                    x + width / 4 + i * width / 2,
                    y,
                    width / 2 - 4,
                    i == 0 ? LCD : LIGHT);
        }
    }

    private static void splitter(
            PanelCanvas g, PowerMenu menu, int energy, int capacity, int mode) {
        int grade = menu.kind.lowTier();
        int direction = menu.data.get(17) == 1 ? 2 : 1;
        Component label = Component.translatable("mhera.panel.transform." + direction);
        if (mode == 0) label = Component.translatable("mhera.panel.splitter.auto", label);
        g.fittedText(label, 93, 16, 138, INK);
        // The stock screen has two 94 x 12 readouts. Keep the labels on the metal frame.
        g.fittedText(Component.translatable("mhera.panel.splitter.main"), 25, 28, 37, INK);
        g.fittedText(Component.translatable("mhera.panel.splitter.branch"), 25, 44, 37, INK);
        g.fittedText(Component.literal(PowerGrid.mainRate(grade) + " FE/t"), 94, 28, 88, LCD);
        g.fittedText(Component.literal(PowerGrid.rate(grade) + " FE/t"), 94, 44, 88, LCD);

        g.fill(6, 64, 170, 126, 0xff647380);
        g.fill(7, 65, 169, 125, 0xff17212b);
        g.fill(7, 65, 169, 66, 0xff0a1118);
        g.fittedText(Component.translatable("mhera.panel.splitter.buffer"), 88, 70, 151, LCD_SUB);
        g.fittedText(Component.literal(energy + " / " + capacity + " FE"), 88, 82, 151, LIGHT);
        g.fill(14, 95, 162, 101, 0xff060d13);
        if (energy > 0 && capacity > 0) {
            int length = (int) Math.min(146L, 146L * energy / capacity);
            g.fill(15, 96, 15 + length, 100, 0xff2a9877);
            g.fill(15, 96, 15 + length, 98, 0xff61dbab);
        }
        long refund = Integer.toUnsignedLong(menu.value(18)) | (long) menu.value(20) << 32;
        if (refund > 0) {
            g.fittedText(
                    Component.translatable("mhera.panel.splitter.refund", refund),
                    88,
                    106,
                    151,
                    0xffffd578);
            g.fittedText(Component.translatable("mhera.panel.splitter.claim"), 88, 116, 151, LIGHT);
        } else {
            g.fittedText(
                    Component.translatable("mhera.panel.splitter.ports." + direction),
                    88,
                    109,
                    151,
                    LCD);
        }
    }

    static int creativeTierAt(int x, int y) {
        if (y < CREATIVE_BTN_Y || y >= CREATIVE_BTN_Y + CREATIVE_BTN_H) return -1;
        for (int i = 0; i < CREATIVE_TIER_NAMES.length; i++) {
            int bx = CREATIVE_BTN_X + i * CREATIVE_BTN_STRIDE;
            if (x >= bx && x < bx + CREATIVE_BTN_W) return i;
        }
        return -1;
    }

    static Component creativeTooltip(PowerMenu menu, int x, int y) {
        if (menu.kind != PowerKind.CREATIVE_GENERATOR) return null;
        int tierIndex = creativeTierAt(x, y);
        if (tierIndex < 0) return null;
        int activeMode = Math.max(0, Math.min(CREATIVE_TIER_NAMES.length - 1, menu.value(12)));
        int eu = (int) PowerGrid.rate(tierIndex + 1);
        String key =
                tierIndex == activeMode
                        ? "mhera.panel.creative_generator.active_tier"
                        : "mhera.panel.creative_generator.select_tier";
        return Component.translatable(key, CREATIVE_TIER_NAMES[tierIndex], tierIndex + 1, eu);
    }

    private static void drawCreativeGenerator(PanelCanvas g, int rawMode, int mouseX, int mouseY) {
        int active = Math.max(0, Math.min(CREATIVE_TIER_NAMES.length - 1, rawMode));
        int activeEu = (int) PowerGrid.rate(active + 1);
        // Recessed LCD status plate (14, 18, 148x25)
        g.fill(14, 18, 162, 43, 0xff181d24);
        g.fill(15, 19, 161, 42, 0xff121a22);
        g.fill(15, 19, 161, 20, 0xff22303e);
        g.fill(15, 19, 16, 42, 0xff22303e);
        g.fittedText(
                Component.translatable("mhera.panel.creative_generator.tier_label", active + 1),
                88,
                21,
                142,
                LCD_SUB);
        g.fittedText(
                Component.translatable(
                        "mhera.panel.creative_generator.output",
                        CREATIVE_TIER_NAMES[active],
                        activeEu),
                88,
                32,
                142,
                LCD);

        int hovered = creativeTierAt(mouseX, mouseY);
        for (int i = 0; i < CREATIVE_TIER_NAMES.length; i++) {
            int x0 = CREATIVE_BTN_X + i * CREATIVE_BTN_STRIDE;
            int y0 = CREATIVE_BTN_Y;
            int x1 = x0 + CREATIVE_BTN_W;
            int y1 = y0 + CREATIVE_BTN_H;
            boolean selected = i == active;
            boolean isHover = i == hovered;
            int eu = (int) PowerGrid.rate(i + 1);

            selector(g, x0, y0, x1, y1, selected, isHover);
            g.fittedText(
                    Component.literal(CREATIVE_TIER_NAMES[i]),
                    x0 + CREATIVE_BTN_W / 2,
                    y0 + 5,
                    CREATIVE_BTN_W - 4,
                    selected ? LCD : INK);
            g.fittedText(
                    Component.literal(Integer.toString(eu)),
                    x0 + CREATIVE_BTN_W / 2,
                    y0 + 15,
                    CREATIVE_BTN_W - 4,
                    selected ? LIGHT : 0xff3b4958);
        }
    }

    static void selector(
            PanelCanvas g, int x0, int y0, int x1, int y1, boolean selected, boolean isHover) {
        g.fill(x0, y0, x1, y1, selected ? 0xff22d3ee : isHover ? 0xffdce4ec : 0xff181d24);
        if (selected) {
            g.fill(x0 + 1, y0 + 1, x1 - 1, y1 - 1, isHover ? 0xff223848 : 0xff1b2b38);
            g.fill(x0 + 1, y0 + 1, x1 - 1, y0 + 3, 0xff22d3ee);
            g.fill(x0 + 1, y1 - 2, x1 - 1, y1 - 1, 0xff12202a);
        } else {
            int faceCol = isHover ? 0xffbecad6 : 0xffa6b3c0;
            int hi = isHover ? 0xffeef4fa : 0xffdce4ec;
            int sh = isHover ? 0xff6b7a8c : 0xff5a6675;
            g.fill(x0 + 1, y0 + 1, x1 - 1, y1 - 1, faceCol);
            g.fill(x0 + 1, y0 + 1, x1 - 1, y0 + 2, hi);
            g.fill(x0 + 1, y0 + 1, x0 + 2, y1 - 1, hi);
            g.fill(x0 + 1, y1 - 2, x1 - 1, y1 - 1, sh);
            g.fill(x1 - 2, y0 + 1, x1 - 1, y1 - 1, sh);
        }
    }

    static void fluidGauge(
            PanelCanvas canvas,
            int x,
            int y,
            int w,
            int h,
            int n,
            int max,
            String fluidName,
            int fallbackColor) {
        if (n <= 0 || max <= 0) return;
        int filled = Math.max(1, (int) ((long) Math.min(n, max) * h / max));
        int fluidId = WorkshopPlatform.previewFluidId(fluidName);
        if (fluidId != 0) {
            canvas.fluid(fluidId, x, y + h - filled, w, filled);
        } else {
            canvas.fill(x, y + h - filled, x + w, y + h, fallbackColor);
        }
    }

    private static void bar(
            PanelCanvas canvas,
            String texture,
            int x,
            int y,
            int u,
            int v,
            int w,
            int h,
            int n,
            int max) {
        int filled = max <= 0 ? 0 : Math.max(0, Math.min(w, (int) ((long) n * w / max)));
        if (filled > 0) canvas.blit(texture, x, y, u, v, filled, h);
    }
}
