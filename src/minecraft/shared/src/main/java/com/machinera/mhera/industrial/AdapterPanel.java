package com.machinera.mhera.industrial;

import static com.machinera.mhera.content.PowerGrid.FE_PER_EU;

import com.machinera.mhera.content.ElectricalTooltipCatalog;
import com.machinera.mhera.energy.graph.PacketBudget;
import com.machinera.mhera.gui.DeviceAccessMenu;
import com.machinera.mhera.gui.PanelCanvas;
import net.minecraft.network.chat.Component;

/** Two fixed port labels and two explicit choices, so concurrent viewers never toggle blindly. */
final class AdapterPanel {
    private static final int EU = 0xff8de6ee, FE = 0xffff987c, INK = 0xff263340;
    private static final int LEFT = 10, TOP = 81, WIDTH = 76, HEIGHT = 20, STRIDE = 80;
    private static final String KEY = "mhera.panel.adapter.";

    private AdapterPanel() {}

    static int buttonAt(int x, int y) {
        if (y < TOP || y >= TOP + HEIGHT) return -1;
        if (x >= LEFT && x < LEFT + WIDTH) return 0;
        return x >= LEFT + STRIDE && x < LEFT + STRIDE + WIDTH ? 1 : -1;
    }

    static Component tooltip(PowerMenu menu, int x, int y) {
        int button = buttonAt(x, y);
        if (button >= 0) {
            if (!DeviceAccessMenu.accessEditable(menu.accessData()))
                return Component.translatable("gui.mhera.access.readonly");
            return Component.translatable(KEY + "mode." + button);
        }
        if (x >= 10 && x < 166 && y >= 48 && y < 77) {
            return Component.literal(
                    ElectricalTooltipCatalog.formatDecimal((double) menu.value(2) / FE_PER_EU)
                            + " / "
                            + menu.value(14) / FE_PER_EU
                            + " EU");
        }
        return null;
    }

    static void draw(PowerMenu menu, PanelCanvas g, int mouseX, int mouseY) {
        int mode = menu.value(12), stored = menu.value(2), capacity = menu.value(14);
        int eu = (int) PacketBudget.packetSize(menu.kind.adapterTier);
        var front = DeviceAccessMenu.accessFront(menu.accessData());
        var compass = Component.translatable("gui.mhera.access.world." + front.getSerializedName());
        g.fill(10, 18, 166, 77, 0xff181d24);
        g.fill(11, 19, 165, 76, 0xff22303e);
        g.fill(12, 20, 165, 76, 0xff121a22);
        g.fittedText(Component.translatable(KEY + "sides"), 44, 24, 61, 0xffc3d1dc);
        g.fittedText(Component.translatable(KEY + "front", compass), 132, 24, 61, 0xffc3d1dc);
        g.fittedText(Component.literal(eu + " EU/t"), 44, 36, 61, EU);
        g.fittedText(Component.literal(eu * FE_PER_EU + " FE/t"), 132, 36, 61, FE);
        int arrow = mode == 0 ? FE : EU;
        g.fill(81, 33, 95, 35, arrow);
        for (int i = 0; i < 5; i++) {
            int x = mode == 0 ? 90 + i : 85 - i;
            g.fill(x, 29 + i, x + 1, 39 - i, arrow);
        }
        g.fill(16, 48, 160, 49, 0xff304352);
        g.fittedText(
                Component.translatable(KEY + "buffer", stored, capacity), 88, 53, 144, 0xffcee4e8);
        g.fill(16, 66, 160, 72, 0xff304352);
        int filled = capacity <= 0 ? 0 : (int) (144L * stored / capacity);
        if (filled > 0) {
            g.fill(16, 66, 16 + filled, 72, 0xff159cb7);
            g.fill(16, 66, 16 + filled, 68, EU);
        }
        for (int i = 1; i < 24; i++) g.fill(15 + 6 * i, 66, 16 + 6 * i, 72, 0xff121a22);

        int hovered =
                DeviceAccessMenu.accessEditable(menu.accessData()) ? buttonAt(mouseX, mouseY) : -1;
        for (int i = 0; i < 2; i++) {
            int left = LEFT + STRIDE * i;
            PowerPanel.selector(g, left, TOP, left + WIDTH, TOP + HEIGHT, mode == i, hovered == i);
            g.fittedText(
                    Component.literal(i == 0 ? "EU → FE" : "FE → EU"),
                    left + WIDTH / 2,
                    TOP + 6,
                    WIDTH - 6,
                    mode == i ? EU : INK);
        }
        g.fittedText(Component.literal("1 EU = " + FE_PER_EU + " FE"), 88, 106, 148, INK);
    }
}
