package com.machinera.mhera.industrial;

import com.machinera.mhera.gui.AuthoredScreen;
import com.machinera.mhera.gui.PanelCanvas;
import com.machinera.mhera.gui.PanelGraphics;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import org.lwjgl.glfw.GLFW;

/** NeoForge 26.x container screen for the Chemical Reaction Pool. */
public final class ChemicalPoolScreen extends AuthoredScreen<ChemicalPoolMenu> {
    private final ChemicalPoolPanel panel = new ChemicalPoolPanel();

    /** Creates the 26.x screen bound to the live synchronized ChemicalPoolMenu. */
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
    public void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float tick) {
        super.extractContents(graphics, mouseX, mouseY, tick);
        for (var icon : panel.mainIcons(menu)) {
            graphics.item(icon.stack(), leftPos + icon.x(), topPos + icon.y());
        }
        if (panel.isModalOpen()) {
            graphics.nextStratum();
            panel.paintModal(
                    menu,
                    PanelGraphics.at(graphics, font, leftPos, topPos),
                    mouseX - leftPos,
                    mouseY - topPos);
            for (var icon : panel.modalIcons(menu)) {
                graphics.item(icon.stack(), leftPos + icon.x(), topPos + icon.y());
            }
        }
    }

    @Override
    protected boolean panelMouseClicked(MouseButtonEvent event, boolean twice) {
        int localX = panelLocalX(event.x());
        int localY = panelLocalY(event.y());
        boolean shiftDown = (event.modifiers() & GLFW.GLFW_MOD_SHIFT) != 0;
        boolean handled =
                panel.handleClick(
                        menu,
                        localX,
                        localY,
                        event.button(),
                        shiftDown,
                        id -> {
                            if (minecraft != null && minecraft.gameMode != null) {
                                minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
                            }
                        });
        if (handled) return true;
        if (panel.blocksSlotsAt(localX, localY)) return true;
        return super.panelMouseClicked(event, twice);
    }

    @Override
    protected boolean panelKeyPressed(KeyEvent event) {
        if (event.key() == GLFW.GLFW_KEY_ESCAPE && panel.handleEscape()) {
            return true;
        }
        return super.panelKeyPressed(event);
    }

    @Override
    protected void extractTooltip(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        int localX = mouseX - leftPos;
        int localY = mouseY - topPos;
        boolean hasItem =
                !panel.blocksSlotsAt(localX, localY)
                        && hoveredSlot != null
                        && hoveredSlot.hasItem();
        int slotIdx =
                panel.blocksSlotsAt(localX, localY) || hoveredSlot == null ? -1 : hoveredSlot.index;
        var details = panel.tooltip(menu, localX, localY, slotIdx, hasItem);
        if (!details.isEmpty()) {
            graphics.setComponentTooltipForNextFrame(
                    font, details, panelScreenX(mouseX), panelScreenY(mouseY));
        } else if (!panel.blocksSlotsAt(localX, localY)) {
            super.extractTooltip(graphics, mouseX, mouseY);
        }
    }
}
