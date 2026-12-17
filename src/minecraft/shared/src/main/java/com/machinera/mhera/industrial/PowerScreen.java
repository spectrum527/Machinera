package com.machinera.mhera.industrial;

import com.machinera.mhera.gui.AuthoredScreen;
import com.machinera.mhera.gui.PanelCanvas;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;

/** Native input and tooltips over the same authored panel used to place inventory slots. */
final class PowerScreen extends AuthoredScreen<PowerMenu> {
    PowerScreen(PowerMenu menu, Inventory player, Component title) {
        super(menu, player, title, menu.layout.width(), menu.layout.height());
    }

    @Override
    protected void paint(PanelCanvas canvas) {
        PowerPanel.draw(menu, title, canvas);
    }

    @Override
    protected void paint(PanelCanvas canvas, int mouseX, int mouseY) {
        PowerPanel.draw(menu, title, canvas, mouseX, mouseY);
    }

    @Override
    protected Component tooltipAt(int x, int y) {
        if (menu.kind == PowerKind.MAGNETIZER) {
            for (int i = 0; i < menu.machineSlots; i++) {
                var slot = menu.getSlot(i);
                if (!slot.hasItem()
                        && x >= slot.x
                        && x < slot.x + 16
                        && y >= slot.y
                        && y < slot.y + 16) {
                    return Component.translatable(
                            switch (i) {
                                case 0 -> "mhera.panel.magnetizer.boots";
                                case 1 -> "gui.mhera.workshop.slot.discharge";
                                default -> "mhera.panel.magnetizer.upgrade";
                            });
                }
            }
        }
        if (menu.core()) return ReactorPanel.tooltip(menu, x, y);
        return PowerPanel.creativeTooltip(menu, x, y);
    }

    @Override
    protected int actionAt(int x, int y, int button) {
        if (button != 0) return -1;
        if (menu.kind == PowerKind.CREATIVE_GENERATOR) {
            int tier = PowerPanel.creativeTierAt(x, y);
            if (tier >= 0) {
                clickSound();
                return PowerMenu.CREATIVE_TIER_BASE + tier;
            }
            return -1;
        }
        if (menu.kind.lowTier() > 0 && x >= 148 && x < 170 && y >= 28 && y < 54) return 0;
        if (menu.kind == PowerKind.ENERGY_O_MAT
                && !menu.guest
                && x >= 102
                && x < 165
                && y >= 37
                && y < 56) return x < 132 ? 0 : 1;
        return -1;
    }

    private static void clickSound() {
        Minecraft.getInstance()
                .getSoundManager()
                .play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
    }
}
