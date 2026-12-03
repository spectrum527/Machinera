package com.machinera.mhera.industrial;

import com.machinera.mhera.gui.AuthoredScreen;
import com.machinera.mhera.gui.PanelCanvas;
import com.machinera.mhera.gui.PanelGraphics;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import org.lwjgl.glfw.GLFW;

/** NeoForge 1.21.1 container screen for the Chemical Reaction Pool. */
public final class ChemicalPoolScreen extends AuthoredScreen<ChemicalPoolMenu> {
    private final ChemicalPoolPanel panel = new ChemicalPoolPanel();

    /** Creates the 1.21.1 screen bound to the live synchronized ChemicalPoolMenu. */
    public ChemicalPoolScreen(ChemicalPoolMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, ChemicalPoolMenu.PANEL_WIDTH, ChemicalPoolMenu.PANEL_HEIGHT);
    }

    @Override
    protected void paint(PanelCanvas canvas) {
        panel.paintBackground(menu, canvas, -10000, -10000);
    }

    @Override
    protected void paint(PanelCanvas canvas, int mouseX, int mouseY) {
        panel.paintBackground(menu, canvas, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float tick, int mouseX, int mouseY) {
        super.renderBg(graphics, tick, mouseX, mouseY);
        for (var icon : panel.mainIcons(menu)) {
            graphics.renderItem(icon.stack(), leftPos + icon.x(), topPos + icon.y());
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        if (panel.isModalOpen()) {
            graphics.pose().pushPose();
            graphics.pose().translate(0, 0, 260);
            panel.paintModal(
                    menu,
                    PanelGraphics.at(graphics, font, 0, 0),
                    mouseX - leftPos,
                    mouseY - topPos);
            for (var icon : panel.modalIcons(menu)) {
                graphics.renderItem(icon.stack(), icon.x(), icon.y());
            }
            graphics.pose().popPose();
        }
    }

    @Override
    protected boolean panelMouseClicked(double mouseX, double mouseY, int button) {
        int localX = panelLocalX((int) Math.floor(mouseX));
        int localY = panelLocalY((int) Math.floor(mouseY));
        boolean handled =
                panel.handleClick(
                        menu,
                        localX,
                        localY,
                        button,
                        Screen.hasShiftDown(),
                        id -> {
                            if (minecraft != null && minecraft.gameMode != null) {
                                minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
                            }
                        });
        if (handled) return true;
        if (panel.blocksSlotsAt(localX, localY)) return true;
        return super.panelMouseClicked(mouseX, mouseY, button);
    }

    @Override
    protected boolean panelKeyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ESCAPE && panel.handleEscape()) {
            return true;
        }
        return super.panelKeyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    protected void renderTooltip(GuiGraphics graphics, int mouseX, int mouseY) {
        int localX = panelLocalX(mouseX);
        int localY = panelLocalY(mouseY);
        boolean hasItem =
                !panel.blocksSlotsAt(localX, localY)
                        && hoveredSlot != null
                        && hoveredSlot.hasItem();
        int slotIdx =
                panel.blocksSlotsAt(localX, localY) || hoveredSlot == null ? -1 : hoveredSlot.index;
        var details = panel.tooltip(menu, localX, localY, slotIdx, hasItem);
        if (!details.isEmpty()) {
            graphics.renderComponentTooltip(font, details, mouseX, mouseY);
        } else if (!panel.blocksSlotsAt(localX, localY)) {
            super.renderTooltip(graphics, mouseX, mouseY);
        }
    }
}
