package com.machinera.mhera.industrial;

import com.machinera.mhera.gui.PanelCanvas;
import com.machinera.mhera.reactor.ReactorModerator;
import net.minecraft.network.chat.Component;

/** Live instruments shared by the uncovered reactor and the pressure vessel access hatch. */
final class ReactorPanel {
    private static final int INK = 0xff324050, ICE = 0xff8de6ee, AMBER = 0xffffc06c;

    private ReactorPanel() {}

    private static Component label(String name, Object... args) {
        return Component.translatable("mhera.panel.reactor." + name, args);
    }

    static void draw(PowerMenu menu, PanelCanvas g) {
        String sheet = menu.layout.texture();
        boolean fluid = menu.machineSlots == 58;
        int chambers = Math.max(0, menu.data.get(0) - 3);
        for (int i = 0; i < 54; i++) {
            if (menu.exposed(i)) continue;
            var slot = menu.getSlot(i);
            for (int half = 0; half < 2; half++)
                g.blit(sheet, slot.x - 1, slot.y - 1 + half * 9, 18 * half, 244, 18, 9);
        }
        int heat = menu.value(4), limit = menu.value(6), output = menu.value(8);
        int percent = limit > 0 ? (int) Math.min(100, 100L * heat / limit) : 0;
        int temp = percent >= 85 ? 0xffff715c : percent >= 50 ? AMBER : ICE;
        int lamp = output > 0 ? 0xff64dd9c : 0xff627580;
        g.fill(41, 8, 47, 14, INK);
        g.fill(42, 9, 46, 13, lamp);
        g.fittedText(label(fluid ? "fluid" : "electric"), 187, 7, 46, INK);
        if (fluid) {
            for (int i = 0; i < 2; i++) {
                boolean cold = i == 0;
                PowerPanel.fluidGauge(
                        g,
                        cold ? 15 : 221,
                        53,
                        14,
                        50,
                        menu.data.get(10 + i),
                        ReactorVessel.TANK_CAPACITY,
                        cold ? "mhera:coolant" : "mhera:hot_coolant",
                        cold ? 0xff32a7c6 : 0xffb45339);
            }
        } else {
            int pixels = (int) (percent * .60);
            for (int i = 0; i < pixels; i++) {
                if (i % 5 != 4)
                    g.fill(15, 110 - i, 29, 111 - i, i >= 50 ? 0xffff715c : i >= 30 ? AMBER : ICE);
            }
            g.fittedText(Component.literal(percent + "%"), 22, 118, 32, INK);
            g.fittedText(label("chambers"), 228, 29, 34, INK);
            for (int j = 0; j < chambers; j++) {
                int y = 102 - j * 11;
                g.fill(221, y, 235, y + 5, 0xff319684);
                g.fill(221, y, 235, y + 2, 0xff6de4cb);
            }
            g.fittedText(Component.literal(chambers + " / 6"), 228, 118, 32, INK);
        }
        g.fittedText(label("heat", heat, limit), 65, 140, 106, temp);
        int hi = 12 + 106 * percent / 100;
        if (hi > 12) g.fill(12, 151, hi, 153, temp);
        g.fittedText(
                label("output", fluid ? output + " mB/s" : output / 10.0 + " FE/t"),
                185,
                140,
                106,
                fluid ? AMBER : ICE);
        if (output > 0) g.fill(132, 151, 238, 153, fluid ? 0xffc8874a : 0xff379d9d);
        for (int i = 0; i < 2; i++) {
            int x = i == 0 ? 22 : 228;
            int amount = menu.data.get(23 + i);
            String id = liquid(menu.data.get(22), i);
            g.fittedText(liquidLabel(id, i), x, 161, 34, INK);
            if (amount > 0)
                PowerPanel.fluidGauge(
                        g, x - 7, 176, 14, 40, amount, ReactorModerator.CAPACITY, id, 0xff57b7cd);
            g.fittedText(Component.literal(amount + " mB"), x, 226, 36, INK);
        }
    }

    private static String liquid(int grade, int i) {
        if (grade == 0) return "";
        if (grade == 1) return i == 0 ? "minecraft:water" : "mhera:heavy_water";
        return i == 0 ? "mhera:heavy_water" : "mhera:superheavy_water";
    }

    private static Component liquidLabel(String id, int i) {
        if (id.isEmpty())
            return Component.translatable(i == 0 ? "mhera.panel.moderator" : "mhera.panel.isotope");
        return Component.translatable(
                id.equals("minecraft:water")
                        ? "block.minecraft.water"
                        : "fluid.mhera." + id.substring(6));
    }

    static Component tooltip(PowerMenu menu, int x, int y) {
        if (x < 6 || x >= 244) return null;
        if (y >= 136 && y < 156) {
            if (x < 124) return label("heat", menu.value(4), menu.value(6));
            return label(
                    menu.machineSlots == 58 ? "hot_rate" : "power_rate",
                    menu.machineSlots == 58
                            ? Integer.toString(menu.value(8))
                            : Double.toString(menu.value(8) / 10.0));
        }
        if (x >= 42 && x < 208) return null;
        int i = x < 42 ? 0 : 1;
        if (y >= 158 && y <= 237) {
            int grade = menu.data.get(22);
            return label(
                    "tank",
                    liquidLabel(liquid(grade, i), i),
                    menu.data.get(23 + i),
                    ReactorModerator.CAPACITY);
        }
        if (menu.machineSlots == 58 && y >= 50 && y <= 105)
            return label(
                    "tank",
                    Component.translatable(
                            i == 0 ? "fluid.mhera.coolant" : "fluid.mhera.hot_coolant"),
                    menu.data.get(10 + i),
                    ReactorVessel.TANK_CAPACITY);
        if (menu.machineSlots == 54 && y >= 24 && y <= 132)
            return i == 0
                    ? label("heat", menu.value(4), menu.value(6))
                    : label("attached", Math.max(0, menu.data.get(0) - 3));
        return null;
    }
}
