package com.machinera.mhera.logistics;

import com.machinera.mhera.gui.AuthoredScreen;
import com.machinera.mhera.gui.PanelCanvas;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

final class PipeSorterScreen extends AuthoredScreen<PipeSorterMenu> {
    PipeSorterScreen(PipeSorterMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, 176, 180);
    }

    private static Component label(String name) {
        return Component.translatable("gui.mhera.sorter." + name);
    }

    private static Component color(int value) {
        return value == 0
                ? label("plain")
                : Component.translatable("color.minecraft." + PipeSettings.COLORS[value]);
    }

    @Override
    protected void paint(PanelCanvas g) {
        paint(g, -1, -1);
    }

    @Override
    protected void paint(PanelCanvas g, int mx, int my) {
        g.frame(0, 0, 176, 180);
        g.fittedText(title, 88, 6, 158, 0xff253245);
        g.fittedText(label("samples"), 88, 17, 158, 0xff445364);
        for (int i = 0; i < 9; i++) {
            int x = 8 + 18 * i;
            g.slot(x, 28);
            int c = menu.data.get(i);
            g.fill(x, 48, x + 16, 62, actionAt(mx, my, 0) == 18 + i ? 0xffffffff : 0xff333e4f);
            g.fill(x + 1, 49, x + 15, 61, 0xff000000 | PipeSettings.RGB[c]);
            if (c == 0) g.text(Component.literal("×"), x + 8, 51, 0xffffffff, true);
        }
        g.fill(7, 66, 169, 81, 0xff394758);
        g.fill(8, 67, 168, 80, actionAt(mx, my, 0) == 36 ? 0xffe3f4fd : 0xffbfceda);
        g.fittedText(
                menu.data.get(9) == 1
                        ? label("strict")
                        : Component.translatable(
                                "gui.mhera.sorter.fallback", color(menu.data.get(10))),
                88,
                69,
                152,
                0xff233142);
        g.text(Component.translatable("container.inventory"), 8, 86, 0xff374659, false);
        g.inventory(8, 98, 156);
    }

    @Override
    protected Component tooltipAt(int x, int y) {
        int button = actionAt(x, y, 0);
        if (button == 36) return label("toggle");
        if (button >= 18)
            return Component.translatable(
                    "gui.mhera.sorter.cycle", color(menu.data.get(button - 18)));
        return null;
    }

    @Override
    protected int actionAt(int x, int y, int button) {
        if (button < 0 || button > 1 || x < 7 || x >= 169) return -1;
        int col = (x - 7) / 18;
        if (y >= 27 && y < 45) return col + 9 * button;
        if (y >= 48 && y < 62) return 18 + col + 9 * button;
        return y >= 66 && y < 81 ? 36 : -1;
    }
}
