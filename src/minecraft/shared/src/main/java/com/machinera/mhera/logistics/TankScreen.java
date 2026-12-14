package com.machinera.mhera.logistics;

import com.machinera.mhera.gui.AuthoredScreen;
import com.machinera.mhera.gui.PanelCanvas;
import com.machinera.mhera.industrial.WorkshopPlatform;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;

/** Original 176 by 166 frame with the exchangeable fluid well at (79,35) and an empty button. */
final class TankScreen extends AuthoredScreen<TankMenu> {
    static final int WELL_X = 79;
    static final int WELL_Y = 35;
    static final int WELL_SIZE = 18;
    static final int EMPTY_X = 104;
    static final int EMPTY_Y = 37;
    static final int EMPTY_WIDTH = 38;
    static final int EMPTY_HEIGHT = 14;
    static final String EMPTY_LABEL_KEY = "gui.mhera.tank.empty";
    static final String EMPTY_TOOLTIP_KEY = "gui.mhera.tank.empty.tooltip";
    static final String ALREADY_EMPTY_TOOLTIP_KEY = "gui.mhera.tank.empty.already_empty";

    TankScreen(TankMenu menu, Inventory player, Component title) {
        super(menu, player, title, 176, 166);
    }

    static boolean inFluidWell(int x, int y) {
        return x >= WELL_X && x < WELL_X + WELL_SIZE && y >= WELL_Y && y < WELL_Y + WELL_SIZE;
    }

    static boolean inEmptyButton(int x, int y) {
        return x >= EMPTY_X
                && x < EMPTY_X + EMPTY_WIDTH
                && y >= EMPTY_Y
                && y < EMPTY_Y + EMPTY_HEIGHT;
    }

    @Override
    protected void paint(PanelCanvas g) {
        paint(g, Integer.MIN_VALUE, Integer.MIN_VALUE);
    }

    @Override
    protected void paint(PanelCanvas g, int mouseX, int mouseY) {
        g.frame(0, 0, 176, 166);
        g.text(title, 88, 6, 0xff263340, true);
        g.blit("common", WELL_X, WELL_Y, 103, 7, WELL_SIZE, WELL_SIZE);
        if (menu.amount() > 0) g.fluid(menu.fluid(), WELL_X + 1, WELL_Y + 1, 16, 16);
        g.text(WorkshopPlatform.previewFluid(menu.fluid()), 88, 24, 0xff263340, true);
        g.text(
                Component.literal(menu.amount() + " / " + menu.capacity() + " mB"),
                88,
                63,
                0xff263340,
                true);
        drawEmptyButton(g, menu.amount() > 0, inEmptyButton(mouseX, mouseY));
        for (int i = 0; i < menu.upgradeCount; i++) g.slot(152, 8 + 18 * i);
        g.inventory(8, 84, 142);
    }

    private static void drawEmptyButton(PanelCanvas canvas, boolean enabled, boolean hovered) {
        int x0 = EMPTY_X;
        int y0 = EMPTY_Y;
        int x1 = x0 + EMPTY_WIDTH;
        int y1 = y0 + EMPTY_HEIGHT;
        if (!enabled) {
            canvas.fill(x0, y0, x1, y1, 0xff4f5966);
            canvas.fill(x0 + 1, y0 + 1, x1 - 1, y1 - 1, 0xff7d8794);
            canvas.fill(x0 + 1, y0 + 1, x1 - 1, y0 + 2, 0xff66707c);
            canvas.fill(x0 + 1, y0 + 1, x0 + 2, y1 - 1, 0xff66707c);
            canvas.fill(x0 + 1, y1 - 2, x1 - 1, y1 - 1, 0xff98a2ae);
            canvas.fill(x1 - 2, y0 + 1, x1 - 1, y1 - 1, 0xff98a2ae);
            canvas.fittedText(
                    Component.translatable(EMPTY_LABEL_KEY),
                    x0 + EMPTY_WIDTH / 2,
                    y0 + 3,
                    EMPTY_WIDTH - 6,
                    0xff4c5664);
            return;
        }
        int border = hovered ? 0xff263340 : 0xff39424f;
        int highlight = hovered ? 0xfff0f6fa : 0xffdce4ec;
        int shadow = hovered ? 0xff6b7a8c : 0xff5a6675;
        int face = hovered ? 0xffc2ceda : 0xffa6b3c0;
        int ink = hovered ? 0xff8a2020 : 0xff263340;
        canvas.fill(x0, y0, x1, y1, border);
        canvas.fill(x0 + 1, y0 + 1, x1 - 1, y1 - 1, face);
        canvas.fill(x0 + 1, y0 + 1, x1 - 1, y0 + 2, highlight);
        canvas.fill(x0 + 1, y0 + 1, x0 + 2, y1 - 1, highlight);
        canvas.fill(x0 + 1, y1 - 2, x1 - 1, y1 - 1, shadow);
        canvas.fill(x1 - 2, y0 + 1, x1 - 1, y1 - 1, shadow);
        canvas.fittedText(
                Component.translatable(EMPTY_LABEL_KEY),
                x0 + EMPTY_WIDTH / 2,
                y0 + 3,
                EMPTY_WIDTH - 6,
                ink);
    }

    @Override
    protected Component tooltipAt(int x, int y) {
        if (!inEmptyButton(x, y)) return null;
        return Component.translatable(
                menu.amount() > 0 ? EMPTY_TOOLTIP_KEY : ALREADY_EMPTY_TOOLTIP_KEY);
    }

    @Override
    protected int actionAt(int x, int y, int button) {
        if (button != 0) return -1;
        if (inFluidWell(x, y)) return TankMenu.EXCHANGE_ACTION;
        if (inEmptyButton(x, y) && menu.amount() > 0) {
            if (minecraft != null) {
                minecraft
                        .getSoundManager()
                        .play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
            }
            return TankMenu.EMPTY_ACTION;
        }
        return -1;
    }
}
