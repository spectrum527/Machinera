package com.machinera.mhera.industrial;

import com.machinera.mhera.access.MachineAccess;
import com.machinera.mhera.content.ChemicalOutputRouting;
import com.machinera.mhera.content.ChemicalPoolLogic;
import com.machinera.mhera.content.ChemicalReactionRecipe;
import com.machinera.mhera.content.ChemicalReactionRecipes;
import com.machinera.mhera.content.HeatTier;
import com.machinera.mhera.gui.DeviceAccessMenu;
import com.machinera.mhera.gui.PanelCanvas;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/**
 * Shared client GUI renderer, hit-tester, tooltip provider, and interactive modal controller
 * (Recipe Selector + 6-Face Output Routing) for the Chemical Reaction Pool across all four loaders,
 * authored in Machinera's brushed-steel industrial panel style ({@code guichemicalpool.png}).
 */
final class ChemicalPoolPanel {
    private static final String ATLAS = "guichemicalpool";
    private static final String HEATED_ATLAS = "guiheatedchemicalpool";

    // Authentic Machinera panel palette (matching WorkshopPanel / PowerPanel / common.png)
    private static final int DARK = 0xff323b48;
    private static final int MUTED = 0xff4e5b6b;
    private static final int LCD = 0xff8de6ee;
    private static final int LCD_LIGHT = 0xffcee4e8;
    private static final int TEAL_INK = 0xff1c687c;
    private static final int LED_GREEN = 0xff3ce862;
    private static final int LED_AMBER = 0xffe8b236;
    private static final int LED_ORANGE = 0xfff27c26;
    private static final int LED_RED = 0xffe24c4c;
    private static final int CYAN_GLOW = 0xff48daf2;

    // Analog 3-tier thermal pointer dial in the bottom-left bay of guiheatedchemicalpool.png
    private static final Rect HEAT_DIAL = new Rect(6, 128, 36, 74);
    private static final int DIAL_CX = 24;
    private static final int DIAL_CY = 155;

    // 6-face accent colors echoing guisortingmachine.png (Up, Down, Left, Right, Front, Back)
    private static final int[] FACE_ACCENTS = {
        0xff46d46a, // UP
        0xff42b8e8, // DOWN
        0xffa46be8, // LEFT
        0xff3ad0c4, // RIGHT
        0xffe8be42, // FRONT
        0xffe87d3a // BACK
    };

    // Main panel widget geometry aligned with guichemicalpool.png (250 x 210)
    private static final Rect INFO_BUTTON = new Rect(ChemicalPoolMenu.PANEL_WIDTH + 4, 4, 10, 10);
    private static final Rect ROUTE_BUTTON = new Rect(207, 101, 36, 15);
    private static final Rect ENERGY_BOLT = new Rect(9, 26, 14, 14);
    private static final Rect ENERGY_WELL = new Rect(13, 45, 6, 21);
    private static final Rect ENERGY_HIT = new Rect(9, 25, 14, 44);
    private static final Rect MAGNET_BADGE = new Rect(8, 72, 16, 15);

    // Fluid tanks aligned pixel-for-pixel above the 3 input & 3 output item columns
    private static final Rect[] INPUT_TANKS = {
        new Rect(31, 25, 16, 48), new Rect(49, 25, 16, 48), new Rect(67, 25, 16, 48)
    };
    private static final Rect[] OUTPUT_TANKS = {
        new Rect(149, 25, 16, 48), new Rect(167, 25, 16, 48), new Rect(185, 25, 16, 48)
    };

    // Single-channel center console geometry (inside x=89..142, y=25..113)
    private static final Rect SINGLE_PREVIEW = new Rect(107, 30, 18, 18);
    private static final Rect SINGLE_ARROW = new Rect(105, 52, 22, 15);
    private static final Rect SINGLE_PREV = new Rect(93, 72, 14, 13);
    private static final Rect SINGLE_PICK = new Rect(109, 72, 14, 13);
    private static final Rect SINGLE_NEXT = new Rect(125, 72, 14, 13);
    private static final Rect SINGLE_STATUS_LCD = new Rect(93, 91, 46, 13);

    // Dual-channel center console geometry (when Rapid Reaction Upgrade is installed)
    private static final Rect[] DUAL_PREVIEW = {new Rect(92, 29, 18, 18), new Rect(92, 73, 18, 18)};
    private static final Rect[] DUAL_ARROW = {new Rect(112, 31, 22, 15), new Rect(112, 75, 22, 15)};
    private static final Rect[] DUAL_TOGGLE = {new Rect(135, 34, 6, 9), new Rect(135, 78, 6, 9)};
    private static final Rect[] DUAL_PREV = {new Rect(93, 51, 13, 13), new Rect(93, 95, 13, 13)};
    private static final Rect[] DUAL_PICK = {new Rect(108, 51, 16, 13), new Rect(108, 95, 16, 13)};
    private static final Rect[] DUAL_NEXT = {new Rect(126, 51, 13, 13), new Rect(126, 95, 13, 13)};

    // Modal overlay bounds: sits cleanly above player inventory (y = 128) so players can still pick
    // up items/buckets/cells from their inventory while configuring routing!
    private static final Rect MODAL = new Rect(6, 5, 238, 119);
    private static final Rect MODAL_CLOSE = new Rect(227, 8, 13, 12);

    // Recipe modal controls
    private static final Rect REC_AUTO = new Rect(12, 23, 44, 13);
    private static final Rect REC_FILTER = new Rect(59, 23, 56, 13);
    private static final Rect REC_ENABLE = new Rect(118, 23, 50, 13);
    private static final Rect REC_PREV_PAGE = new Rect(174, 23, 16, 13);
    private static final Rect REC_NEXT_PAGE = new Rect(223, 23, 16, 13);
    private static final int REC_ROWS = 4;
    private static final int REC_ROW_Y = 39;
    private static final int REC_ROW_H = 20;

    // Routing modal controls
    private static final int ROUTE_TAB_Y = 22;
    private static final int ROUTE_TAB_W = 37;
    private static final Rect ROUTE_AUTO_OUT = new Rect(12, 38, 76, 13);
    private static final Rect ROUTE_ADD_CARRIED = new Rect(91, 38, 60, 13);
    private static final Rect ROUTE_CLEAR_FLUID = new Rect(154, 38, 41, 13);
    private static final Rect ROUTE_CLEAR_ITEM = new Rect(198, 38, 41, 13);

    // Fluid routing strip (y = 55..85) & Item routing strip (y = 89..119)
    private static final int WL_X = 12;
    private static final int FLUID_WL_Y = 65;
    private static final int ITEM_WL_Y = 99;
    private static final int CAND_X = 114;
    private static final int CAND_PER_PAGE = 6;
    private static final Rect CAND_FLUID_PREV = new Rect(101, 65, 11, 18);
    private static final Rect CAND_FLUID_NEXT = new Rect(229, 65, 11, 18);
    private static final Rect CAND_ITEM_PREV = new Rect(101, 99, 11, 18);
    private static final Rect CAND_ITEM_NEXT = new Rect(229, 99, 11, 18);

    private static final String[] FACE_KEYS = {"up", "down", "left", "right", "front", "back"};

    enum Modal {
        NONE,
        RECIPE,
        ROUTING
    }

    record Rect(int x, int y, int w, int h) {
        boolean contains(int px, int py) {
            return px >= x && py >= y && px < x + w && py < y + h;
        }
    }

    record ItemIcon(ItemStack stack, int x, int y) {}

    private Modal modal = Modal.NONE;
    private int recipeChannel;
    private boolean availableOnly;
    private int recipePage;
    private int routingFace;
    private int candFluidPage;
    private int candItemPage;
    private boolean needleInitialized;
    private double needleAngleDeg = 164.0;

    private static String atlas(ChemicalPoolMenu menu) {
        return menu.isHeated() ? HEATED_ATLAS : ATLAS;
    }

    private static String blockTitleKey(ChemicalPoolMenu menu) {
        return menu.isHeated()
                ? "block.mhera.heated_chemical_reaction_pool"
                : "block.mhera.chemical_reaction_pool";
    }

    boolean isModalOpen() {
        return modal != Modal.NONE;
    }

    boolean blocksSlotsAt(int localX, int localY) {
        return modal != Modal.NONE && MODAL.contains(localX, localY);
    }

    boolean handleEscape() {
        if (modal != Modal.NONE) {
            modal = Modal.NONE;
            return true;
        }
        return false;
    }

    void paintBackground(ChemicalPoolMenu menu, PanelCanvas canvas, int mouseX, int mouseY) {
        String tex = atlas(menu);
        // 1. Authored 250x210 brushed-steel Machinera panel background
        canvas.background(tex, ChemicalPoolMenu.PANEL_WIDTH, ChemicalPoolMenu.PANEL_HEIGHT);

        // 2. Centered machine title (matching WorkshopPanel / PowerPanel header grammar)
        canvas.fittedText(
                Component.translatable(blockTitleKey(menu)),
                ChemicalPoolMenu.PANEL_WIDTH / 2,
                6,
                224,
                DARK);

        // 3. External Machinera info badge (top-right gutter above side-access gear)
        canvas.blit("infobutton", INFO_BUTTON.x, INFO_BUTTON.y, 0, 0, 10, 10);

        // 4. Left power column (classic lightning bolt + compact recessed EU bar + dipole magnet)
        drawPowerColumn(menu, canvas);

        // 5. Input & output fluid tanks (aligned over item columns, with green graduation ticks
        //    and riveted steel shutter on locked 3rd tanks)
        int activeFluids = menu.activeFluidSlots();
        for (int i = 0; i < ChemicalPoolLogic.EXPANDED_FLUID_SLOTS; i++) {
            drawFluidTank(
                    canvas,
                    INPUT_TANKS[i],
                    i < activeFluids,
                    menu.tankFluidId(true, i),
                    menu.tankAmount(true, i),
                    modal == Modal.NONE && INPUT_TANKS[i].contains(mouseX, mouseY));
            drawFluidTank(
                    canvas,
                    OUTPUT_TANKS[i],
                    i < activeFluids,
                    menu.tankFluidId(false, i),
                    menu.tankAmount(false, i),
                    modal == Modal.NONE && OUTPUT_TANKS[i].contains(mouseX, mouseY));
        }

        // 6. Riveted steel cover plates over locked extra item slots (4, 5, 10, 11)
        if (!menu.hasItemTray()) {
            for (int s : new int[] {4, 5, 10, 11}) {
                int[] xy = ChemicalPoolMenu.slotCoords(s);
                canvas.blit(tex, xy[0] - 1, xy[1] - 1, 0, 210, 18, 18);
            }
        }

        // 7. Central reaction console (1 lane normally, 2 concurrent lanes with Rapid Reaction)
        if (!menu.hasRapidReaction()) {
            drawSingleReactionCenter(menu, canvas, mouseX, mouseY);
        } else {
            drawDualReactionCenter(menu, canvas, mouseX, mouseY);
        }

        // 8. Partitioned upgrade bay column captions (slots + emblems baked into atlas)
        canvas.fittedText(
                Component.translatable("gui.mhera.chemical_pool.bay_dedicated"),
                216,
                16,
                18,
                TEAL_INK);
        canvas.fittedText(
                Component.translatable("gui.mhera.chemical_pool.bay_general"), 234, 16, 18, DARK);

        // 9. Raised Machinera steel Output Routing button directly beneath the upgrade bay
        drawRouteButton(menu, canvas, modal == Modal.NONE && ROUTE_BUTTON.contains(mouseX, mouseY));

        // 10. Heated pool analog 3-tier thermal pointer dial + LCD readout
        if (menu.isHeated()) {
            drawHeatDial(menu, canvas);
        }
    }

    List<ItemIcon> mainIcons(ChemicalPoolMenu menu) {
        if (modal != Modal.NONE) return List.of();
        var icons = new ArrayList<ItemIcon>(2);
        if (!menu.hasRapidReaction()) {
            var recipe = menu.channelDisplayRecipe(0);
            var preview = primaryItemIcon(recipe);
            if (!preview.isEmpty()) {
                icons.add(new ItemIcon(preview, SINGLE_PREVIEW.x + 1, SINGLE_PREVIEW.y + 1));
            }
        } else {
            for (int ch = 0; ch < 2; ch++) {
                var recipe = menu.channelDisplayRecipe(ch);
                var preview = primaryItemIcon(recipe);
                if (!preview.isEmpty()) {
                    icons.add(
                            new ItemIcon(preview, DUAL_PREVIEW[ch].x + 1, DUAL_PREVIEW[ch].y + 1));
                }
            }
        }
        return icons;
    }

    void paintModal(ChemicalPoolMenu menu, PanelCanvas canvas, int mouseX, int mouseY) {
        if (modal == Modal.NONE) return;
        // Dim the upper machine deck behind the modal while leaving the player inventory usable
        canvas.fill(4, 4, ChemicalPoolMenu.PANEL_WIDTH - 4, 121, 0x990a1018);
        canvas.frame(MODAL.x, MODAL.y, MODAL.w, MODAL.h);
        drawBevelButton(
                canvas,
                MODAL_CLOSE,
                Component.literal("x"),
                false,
                0,
                MODAL_CLOSE.contains(mouseX, mouseY));
        if (modal == Modal.RECIPE) {
            paintRecipeModal(menu, canvas, mouseX, mouseY);
        } else if (modal == Modal.ROUTING) {
            paintRoutingModal(menu, canvas, mouseX, mouseY);
        }
    }

    List<ItemIcon> modalIcons(ChemicalPoolMenu menu) {
        if (modal == Modal.NONE) return List.of();
        var icons = new ArrayList<ItemIcon>();
        if (modal == Modal.RECIPE) {
            var list = filteredRecipes(menu);
            int start = recipePage * REC_ROWS;
            for (int row = 0; row < REC_ROWS && start + row < list.size(); row++) {
                var recipe = list.get(start + row);
                var stack = primaryItemIcon(recipe);
                if (!stack.isEmpty()) {
                    icons.add(new ItemIcon(stack, 14, REC_ROW_Y + row * REC_ROW_H + 1));
                }
            }
        } else if (modal == Modal.ROUTING) {
            var routing = menu.routingView();
            var itemWl = routing.itemWhitelist(routingFace);
            for (int i = 0; i < Math.min(6, itemWl.size()); i++) {
                var stack = WorkshopPlatform.itemStack(itemWl.get(i), 1);
                if (!stack.isEmpty()) {
                    icons.add(new ItemIcon(stack, WL_X + i * 14, ITEM_WL_Y + 1));
                }
            }
            var candidates = ChemicalPoolMenu.candidateItems();
            int start = candItemPage * CAND_PER_PAGE;
            for (int i = 0; i < CAND_PER_PAGE && start + i < candidates.size(); i++) {
                var stack = WorkshopPlatform.itemStack(candidates.get(start + i), 1);
                if (!stack.isEmpty()) {
                    icons.add(new ItemIcon(stack, CAND_X + i * 19 + 1, ITEM_WL_Y + 1));
                }
            }
        }
        return icons;
    }

    boolean handleClick(
            ChemicalPoolMenu menu,
            int x,
            int y,
            int mouseButton,
            boolean shiftDown,
            IntConsumer sendButton) {
        if (modal != Modal.NONE) {
            if (MODAL_CLOSE.contains(x, y)) {
                modal = Modal.NONE;
                return true;
            }
            if (!MODAL.contains(x, y)) {
                // Allow interacting with player inventory while routing modal is open so the player
                // can grab items or buckets/cells and click [+ Held]!
                if (y >= ChemicalPoolMenu.PLAYER_INV_Y - 2) {
                    return false;
                }
                modal = Modal.NONE;
                return true;
            }
            if (modal == Modal.RECIPE) {
                return clickRecipeModal(menu, x, y, sendButton);
            }
            if (modal == Modal.ROUTING) {
                return clickRoutingModal(menu, x, y, sendButton);
            }
            return true;
        }

        if (ROUTE_BUTTON.contains(x, y)) {
            modal = Modal.ROUTING;
            sendButton.accept(ChemicalPoolMenu.BTN_SET_EDIT_FACE_BASE + routingFace);
            return true;
        }

        // Fluid tanks interaction (bucket/cell fill-drain or Shift+Right-Click clear)
        int activeFluids = menu.activeFluidSlots();
        for (int i = 0; i < activeFluids; i++) {
            if (INPUT_TANKS[i].contains(x, y)) {
                int base =
                        (shiftDown && mouseButton == 1)
                                ? ChemicalPoolMenu.BTN_TANK_CLEAR_BASE
                                : ChemicalPoolMenu.BTN_TANK_INTERACT_BASE;
                sendButton.accept(base + i);
                return true;
            }
            if (OUTPUT_TANKS[i].contains(x, y)) {
                int base =
                        (shiftDown && mouseButton == 1)
                                ? ChemicalPoolMenu.BTN_TANK_CLEAR_BASE
                                : ChemicalPoolMenu.BTN_TANK_INTERACT_BASE;
                sendButton.accept(base + 3 + i);
                return true;
            }
        }

        // Center reaction controls
        if (!menu.hasRapidReaction()) {
            if (SINGLE_ARROW.contains(x, y) || SINGLE_PREVIEW.contains(x, y)) {
                if (mouseButton == 1) {
                    sendButton.accept(ChemicalPoolMenu.BTN_TOGGLE_CHANNEL_BASE);
                } else {
                    openRecipeModal(0, sendButton);
                }
                return true;
            }
            if (SINGLE_PREV.contains(x, y)) {
                sendButton.accept(ChemicalPoolMenu.BTN_PREV_RECIPE_BASE);
                return true;
            }
            if (SINGLE_PICK.contains(x, y) || SINGLE_STATUS_LCD.contains(x, y)) {
                openRecipeModal(0, sendButton);
                return true;
            }
            if (SINGLE_NEXT.contains(x, y)) {
                sendButton.accept(ChemicalPoolMenu.BTN_NEXT_RECIPE_BASE);
                return true;
            }
        } else {
            for (int ch = 0; ch < 2; ch++) {
                if (DUAL_ARROW[ch].contains(x, y) || DUAL_PREVIEW[ch].contains(x, y)) {
                    if (mouseButton == 1) {
                        sendButton.accept(ChemicalPoolMenu.BTN_TOGGLE_CHANNEL_BASE + ch);
                    } else {
                        openRecipeModal(ch, sendButton);
                    }
                    return true;
                }
                if (DUAL_TOGGLE[ch].contains(x, y)) {
                    sendButton.accept(ChemicalPoolMenu.BTN_TOGGLE_CHANNEL_BASE + ch);
                    return true;
                }
                if (DUAL_PREV[ch].contains(x, y)) {
                    sendButton.accept(ChemicalPoolMenu.BTN_PREV_RECIPE_BASE + ch);
                    return true;
                }
                if (DUAL_PICK[ch].contains(x, y)) {
                    openRecipeModal(ch, sendButton);
                    return true;
                }
                if (DUAL_NEXT[ch].contains(x, y)) {
                    sendButton.accept(ChemicalPoolMenu.BTN_NEXT_RECIPE_BASE + ch);
                    return true;
                }
            }
        }
        return false;
    }

    private void openRecipeModal(int channel, IntConsumer sendButton) {
        recipeChannel = channel;
        recipePage = 0;
        modal = Modal.RECIPE;
        sendButton.accept(ChemicalPoolMenu.BTN_SET_EDIT_CHANNEL_BASE + channel);
    }

    private boolean clickRecipeModal(ChemicalPoolMenu menu, int x, int y, IntConsumer sendButton) {
        if (REC_AUTO.contains(x, y)) {
            sendButton.accept(ChemicalPoolMenu.BTN_AUTO_CHANNEL_BASE + recipeChannel);
            modal = Modal.NONE;
            return true;
        }
        if (REC_FILTER.contains(x, y)) {
            availableOnly = !availableOnly;
            recipePage = 0;
            return true;
        }
        if (REC_ENABLE.contains(x, y)) {
            sendButton.accept(ChemicalPoolMenu.BTN_TOGGLE_CHANNEL_BASE + recipeChannel);
            return true;
        }
        var list = filteredRecipes(menu);
        int maxPage = Math.max(0, (list.size() - 1) / REC_ROWS);
        if (REC_PREV_PAGE.contains(x, y) && recipePage > 0) {
            recipePage--;
            return true;
        }
        if (REC_NEXT_PAGE.contains(x, y) && recipePage < maxPage) {
            recipePage++;
            return true;
        }
        int start = recipePage * REC_ROWS;
        for (int row = 0; row < REC_ROWS && start + row < list.size(); row++) {
            var rowRect = new Rect(12, REC_ROW_Y + row * REC_ROW_H, 226, REC_ROW_H - 2);
            if (rowRect.contains(x, y)) {
                var chosen = list.get(start + row);
                int globalIndex = ChemicalReactionRecipes.indexOf(chosen.id());
                if (globalIndex >= 0) {
                    sendButton.accept(ChemicalPoolMenu.BTN_SET_EDIT_CHANNEL_BASE + recipeChannel);
                    ChemicalPoolMenu.sendIndex(
                            sendButton, ChemicalPoolMenu.BTN_SELECT_RECIPE_BASE, globalIndex);
                    modal = Modal.NONE;
                }
                return true;
            }
        }
        return true;
    }

    private boolean clickRoutingModal(ChemicalPoolMenu menu, int x, int y, IntConsumer sendButton) {
        // 6 face tabs
        for (int f = 0; f < ChemicalOutputRouting.FACE_COUNT; f++) {
            var tab = new Rect(12 + f * (ROUTE_TAB_W + 1), ROUTE_TAB_Y, ROUTE_TAB_W, 13);
            if (tab.contains(x, y)) {
                routingFace = f;
                sendButton.accept(ChemicalPoolMenu.BTN_SET_EDIT_FACE_BASE + f);
                return true;
            }
        }
        if (ROUTE_AUTO_OUT.contains(x, y)) {
            sendButton.accept(ChemicalPoolMenu.BTN_TOGGLE_AUTO_OUT_BASE + routingFace);
            return true;
        }
        if (ROUTE_ADD_CARRIED.contains(x, y)) {
            sendButton.accept(ChemicalPoolMenu.BTN_ADD_CARRIED_ROUTE_BASE + routingFace);
            return true;
        }
        if (ROUTE_CLEAR_FLUID.contains(x, y)) {
            sendButton.accept(ChemicalPoolMenu.BTN_CLEAR_FLUID_ROUTE_BASE + routingFace);
            return true;
        }
        if (ROUTE_CLEAR_ITEM.contains(x, y)) {
            sendButton.accept(ChemicalPoolMenu.BTN_CLEAR_ITEM_ROUTE_BASE + routingFace);
            return true;
        }

        // Remove from active fluid whitelist
        var routing = menu.routingView();
        var fluidWl = routing.fluidWhitelist(routingFace);
        for (int i = 0; i < Math.min(6, fluidWl.size()); i++) {
            if (new Rect(WL_X + i * 14, FLUID_WL_Y, 13, 18).contains(x, y)) {
                sendButton.accept(ChemicalPoolMenu.BTN_SET_EDIT_FACE_BASE + routingFace);
                sendButton.accept(ChemicalPoolMenu.BTN_REMOVE_FLUID_WL_BASE + i);
                return true;
            }
        }
        // Remove from active item whitelist
        var itemWl = routing.itemWhitelist(routingFace);
        for (int i = 0; i < Math.min(6, itemWl.size()); i++) {
            if (new Rect(WL_X + i * 14, ITEM_WL_Y, 13, 18).contains(x, y)) {
                sendButton.accept(ChemicalPoolMenu.BTN_SET_EDIT_FACE_BASE + routingFace);
                sendButton.accept(ChemicalPoolMenu.BTN_REMOVE_ITEM_WL_BASE + i);
                return true;
            }
        }

        // Candidate fluid paging & toggle
        var candFluids = ChemicalPoolMenu.candidateFluids();
        int maxFluidPage = Math.max(0, (candFluids.size() - 1) / CAND_PER_PAGE);
        if (CAND_FLUID_PREV.contains(x, y) && candFluidPage > 0) {
            candFluidPage--;
            return true;
        }
        if (CAND_FLUID_NEXT.contains(x, y) && candFluidPage < maxFluidPage) {
            candFluidPage++;
            return true;
        }
        int fStart = candFluidPage * CAND_PER_PAGE;
        for (int i = 0; i < CAND_PER_PAGE && fStart + i < candFluids.size(); i++) {
            if (new Rect(CAND_X + i * 19, FLUID_WL_Y, 18, 18).contains(x, y)) {
                sendButton.accept(ChemicalPoolMenu.BTN_SET_EDIT_FACE_BASE + routingFace);
                ChemicalPoolMenu.sendIndex(
                        sendButton, ChemicalPoolMenu.BTN_TOGGLE_CAND_FLUID_BASE, fStart + i);
                return true;
            }
        }

        // Candidate item paging & toggle
        var candItems = ChemicalPoolMenu.candidateItems();
        int maxItemPage = Math.max(0, (candItems.size() - 1) / CAND_PER_PAGE);
        if (CAND_ITEM_PREV.contains(x, y) && candItemPage > 0) {
            candItemPage--;
            return true;
        }
        if (CAND_ITEM_NEXT.contains(x, y) && candItemPage < maxItemPage) {
            candItemPage++;
            return true;
        }
        int iStart = candItemPage * CAND_PER_PAGE;
        for (int i = 0; i < CAND_PER_PAGE && iStart + i < candItems.size(); i++) {
            if (new Rect(CAND_X + i * 19, ITEM_WL_Y, 18, 18).contains(x, y)) {
                sendButton.accept(ChemicalPoolMenu.BTN_SET_EDIT_FACE_BASE + routingFace);
                ChemicalPoolMenu.sendIndex(
                        sendButton, ChemicalPoolMenu.BTN_TOGGLE_CAND_ITEM_BASE, iStart + i);
                return true;
            }
        }
        return true;
    }

    List<Component> tooltip(
            ChemicalPoolMenu menu, int x, int y, int hoveredSlot, boolean hasSlotItem) {
        if (modal == Modal.RECIPE) {
            return recipeModalTooltip(menu, x, y);
        }
        if (modal == Modal.ROUTING) {
            return routingModalTooltip(menu, x, y);
        }

        if (INFO_BUTTON.contains(x, y)) {
            return infoTooltip(menu);
        }
        if (menu.isHeated() && HEAT_DIAL.contains(x, y)) {
            return heatDialTooltip(menu);
        }
        if (ROUTE_BUTTON.contains(x, y)) {
            return List.of(
                    Component.translatable("gui.mhera.chemical_pool.routing_title"),
                    Component.translatable("gui.mhera.chemical_pool.routing_hint")
                            .withStyle(ChatFormatting.GRAY));
        }
        if (ENERGY_HIT.contains(x, y)) {
            var lines = new ArrayList<Component>();
            lines.add(
                    Component.translatable(
                            "gui.mhera.workshop.energy", menu.energy(), menu.capacity()));
            if (menu.magneticDepth() > 0) {
                lines.add(
                        Component.translatable(
                                        "gui.mhera.chemical_pool.magnetic_active",
                                        menu.magneticDepth())
                                .withStyle(ChatFormatting.AQUA));
            }
            return lines;
        }
        if (MAGNET_BADGE.contains(x, y)) {
            if (!menu.hasMagneticStirring()) {
                return List.of(
                        Component.translatable("gui.mhera.chemical_pool.magnetic_missing")
                                .withStyle(ChatFormatting.GRAY));
            }
            if (menu.magneticDepth() > 0) {
                return List.of(
                        Component.translatable(
                                        "gui.mhera.chemical_pool.magnetic_active",
                                        menu.magneticDepth())
                                .withStyle(ChatFormatting.AQUA));
            }
            return List.of(
                    Component.translatable("gui.mhera.chemical_pool.magnetic_standby")
                            .withStyle(ChatFormatting.YELLOW));
        }

        int activeFluids = menu.activeFluidSlots();
        for (int i = 0; i < ChemicalPoolLogic.EXPANDED_FLUID_SLOTS; i++) {
            if (INPUT_TANKS[i].contains(x, y)) {
                return tankTooltip(menu, true, i, i < activeFluids);
            }
            if (OUTPUT_TANKS[i].contains(x, y)) {
                return tankTooltip(menu, false, i, i < activeFluids);
            }
        }

        if (!menu.hasRapidReaction()) {
            if (SINGLE_ARROW.contains(x, y)
                    || SINGLE_PREVIEW.contains(x, y)
                    || SINGLE_STATUS_LCD.contains(x, y)) {
                return channelTooltip(menu, 0);
            }
            if (SINGLE_PREV.contains(x, y)) {
                return List.of(Component.translatable("gui.mhera.chemical_pool.prev_recipe"));
            }
            if (SINGLE_PICK.contains(x, y)) {
                return List.of(Component.translatable("gui.mhera.chemical_pool.pick_recipe"));
            }
            if (SINGLE_NEXT.contains(x, y)) {
                return List.of(Component.translatable("gui.mhera.chemical_pool.next_recipe"));
            }
        } else {
            for (int ch = 0; ch < 2; ch++) {
                if (DUAL_ARROW[ch].contains(x, y) || DUAL_PREVIEW[ch].contains(x, y)) {
                    return channelTooltip(menu, ch);
                }
                if (DUAL_TOGGLE[ch].contains(x, y)) {
                    return List.of(
                            Component.translatable(
                                    menu.channelEnabled(ch)
                                            ? "gui.mhera.chemical_pool.channel_on"
                                            : "gui.mhera.chemical_pool.channel_off",
                                    ch + 1));
                }
                if (DUAL_PREV[ch].contains(x, y)) {
                    return List.of(Component.translatable("gui.mhera.chemical_pool.prev_recipe"));
                }
                if (DUAL_PICK[ch].contains(x, y)) {
                    return List.of(Component.translatable("gui.mhera.chemical_pool.pick_recipe"));
                }
                if (DUAL_NEXT[ch].contains(x, y)) {
                    return List.of(Component.translatable("gui.mhera.chemical_pool.next_recipe"));
                }
            }
        }

        // Locked extra item slots tooltip
        if (!menu.hasItemTray()) {
            for (int s : new int[] {4, 5, 10, 11}) {
                int[] xy = ChemicalPoolMenu.slotCoords(s);
                if (new Rect(xy[0] - 1, xy[1] - 1, 18, 18).contains(x, y)) {
                    return List.of(
                            Component.translatable("gui.mhera.chemical_pool.locked_tray")
                                    .withStyle(ChatFormatting.YELLOW));
                }
            }
        }

        if (!hasSlotItem && hoveredSlot >= 0 && hoveredSlot < ChemicalPoolMenu.MACHINE_SLOTS) {
            if (hoveredSlot == ChemicalPoolInventory.POWER_SLOT) {
                return List.of(Component.translatable("gui.mhera.workshop.slot.discharge"));
            }
            if (hoveredSlot >= ChemicalPoolInventory.DEDICATED_START
                    && hoveredSlot < ChemicalPoolInventory.DEDICATED_END) {
                return List.of(
                        Component.translatable("gui.mhera.chemical_pool.slot_dedicated"),
                        Component.translatable("gui.mhera.chemical_pool.slot_dedicated_hint")
                                .withStyle(ChatFormatting.GRAY));
            }
            if (hoveredSlot >= ChemicalPoolInventory.GENERAL_START
                    && hoveredSlot < ChemicalPoolInventory.GENERAL_END) {
                return List.of(Component.translatable("gui.mhera.workshop.slot.upgrade"));
            }
            if (hoveredSlot < ChemicalPoolInventory.OUTPUT_START) {
                return List.of(Component.translatable("gui.mhera.workshop.slot.input"));
            }
            return List.of(Component.translatable("gui.mhera.workshop.slot.output"));
        }
        return List.of();
    }

    private List<Component> infoTooltip(ChemicalPoolMenu menu) {
        var lines = new ArrayList<Component>();
        lines.add(Component.translatable(blockTitleKey(menu)));
        lines.add(
                Component.translatable(
                        "gui.mhera.workshop.energy", menu.energy(), menu.capacity()));
        if (menu.isHeated()) {
            var tier = menu.heatTier();
            lines.add(
                    Component.translatable(
                                    "gui.mhera.chemical_pool.heat_current", heatTierLabel(tier))
                            .withStyle(heatTierFormat(tier)));
        }
        if (menu.magneticDepth() > 0) {
            lines.add(
                    Component.translatable(
                                    "gui.mhera.chemical_pool.magnetic_active", menu.magneticDepth())
                            .withStyle(ChatFormatting.AQUA));
        }
        int channels = menu.hasRapidReaction() ? 2 : 1;
        for (int ch = 0; ch < channels; ch++) {
            var recipe = menu.channelDisplayRecipe(ch);
            if (recipe != null) {
                lines.add(
                        Component.literal("#" + (ch + 1) + ": ")
                                .append(recipeSummary(recipe))
                                .withStyle(ChatFormatting.GRAY));
            }
        }
        return lines;
    }

    private List<Component> heatDialTooltip(ChemicalPoolMenu menu) {
        var tier = menu.heatTier();
        var lines = new ArrayList<Component>();
        lines.add(
                Component.translatable("gui.mhera.chemical_pool.heat_current", heatTierLabel(tier))
                        .withStyle(heatTierFormat(tier)));
        lines.add(
                Component.translatable(
                                "gui.mhera.chemical_pool.heat_draw",
                                menu.activeEuPerTick(),
                                tier.heatingEnergyPerTick())
                        .withStyle(ChatFormatting.GRAY));
        lines.add(
                Component.translatable(
                                "gui.mhera.chemical_pool.heat_tiers_summary",
                                HeatTier.LOW.heatingEnergyPerTick(),
                                HeatTier.MEDIUM.heatingEnergyPerTick(),
                                HeatTier.HIGH.heatingEnergyPerTick())
                        .withStyle(ChatFormatting.DARK_GRAY));
        lines.add(
                Component.translatable("gui.mhera.chemical_pool.heat_auto_hint")
                        .withStyle(ChatFormatting.DARK_GRAY));
        return lines;
    }

    private void drawHeatDial(ChemicalPoolMenu menu, PanelCanvas canvas) {
        var tier = menu.heatTier();
        double targetDeg =
                switch (tier) {
                    case NONE -> 164.0;
                    case LOW -> 128.0;
                    case MEDIUM -> 84.0;
                    case HIGH -> 34.0;
                };
        if (!needleInitialized) {
            needleAngleDeg = targetDeg;
            needleInitialized = true;
        } else {
            needleAngleDeg += (targetDeg - needleAngleDeg) * 0.22;
            if (Math.abs(targetDeg - needleAngleDeg) < 0.25) {
                needleAngleDeg = targetDeg;
            }
        }
        double rad = Math.toRadians(needleAngleDeg);
        double cos = Math.cos(rad);
        double sin = Math.sin(rad);
        int tipColor = heatTierColor(tier);
        // Drop shadow + crisp industrial pointer needle extending from brass pivot (DIAL_CX,
        // DIAL_CY)
        for (double r = 2.0; r <= 11.2; r += 0.5) {
            int px = (int) Math.round(DIAL_CX + r * cos);
            int py = (int) Math.round(DIAL_CY - r * sin);
            canvas.fill(px, py + 1, px + 1, py + 2, 0x880a0e14);
        }
        for (double r = 2.0; r <= 11.2; r += 0.5) {
            int px = (int) Math.round(DIAL_CX + r * cos);
            int py = (int) Math.round(DIAL_CY - r * sin);
            int col = r >= 8.2 ? tipColor : 0xfff2e8dc;
            canvas.fill(px, py, px + 1, py + 1, col);
        }
        // Brass hub cap over needle root
        canvas.fill(DIAL_CX - 1, DIAL_CY - 1, DIAL_CX + 2, DIAL_CY + 2, 0xffe2ae5c);
        canvas.fill(DIAL_CX, DIAL_CY, DIAL_CX + 1, DIAL_CY + 1, 0xfffce4a0);

        // Recessed LCD readout below dial: tier name + live EU/t
        canvas.fittedText(heatTierLabel(tier), 24, 175, 30, heatTierColor(tier));
        long shownEu = menu.activeEuPerTick();
        String euText =
                shownEu > 0
                        ? shownEu + " FE/t"
                        : (tier.isHeated() ? "+" + tier.heatingEnergyPerTick() + " FE" : "0 FE/t");
        canvas.fittedText(Component.literal(euText), 24, 190, 30, shownEu > 0 ? LCD : LCD_LIGHT);
    }

    private static Component heatTierLabel(HeatTier tier) {
        return Component.translatable("gui.mhera.chemical_pool.heat_tier." + tier.id());
    }

    private static int heatTierColor(HeatTier tier) {
        return switch (tier) {
            case NONE -> 0xff94a4b4;
            case LOW -> LED_AMBER;
            case MEDIUM -> LED_ORANGE;
            case HIGH -> LED_RED;
        };
    }

    private static ChatFormatting heatTierFormat(HeatTier tier) {
        return switch (tier) {
            case NONE -> ChatFormatting.GRAY;
            case LOW -> ChatFormatting.YELLOW;
            case MEDIUM -> ChatFormatting.GOLD;
            case HIGH -> ChatFormatting.RED;
        };
    }

    private void drawPowerColumn(ChemicalPoolMenu menu, PanelCanvas canvas) {
        boolean magnetic = menu.magneticDepth() > 0;
        int cap = Math.max(1, menu.capacity());
        double ratio = magnetic ? 1.0 : Math.min(1.0, menu.energy() / (double) cap);

        // 1. Classic Machinera lightning bolt (fiery EU bolt from common.png or cyan magnetic bolt)
        if (magnetic) {
            canvas.blit(ATLAS, ENERGY_BOLT.x, ENERGY_BOLT.y, 52, 227, 14, 14);
        } else if (menu.energy() > 0) {
            int litH = Math.max(1, (int) Math.round(ENERGY_BOLT.h * ratio));
            int dy = ENERGY_BOLT.h - litH;
            canvas.blit("common", ENERGY_BOLT.x, ENERGY_BOLT.y + dy, 115, 65 + dy, 14, litH);
        }

        // 2. Compact vertical EU / magnetic gauge inside recessed housing (13, 45, 6x21)
        if (magnetic) {
            canvas.fill(
                    ENERGY_WELL.x,
                    ENERGY_WELL.y,
                    ENERGY_WELL.x + ENERGY_WELL.w,
                    ENERGY_WELL.y + ENERGY_WELL.h,
                    0xff22a8cc);
            canvas.fill(
                    ENERGY_WELL.x + 1,
                    ENERGY_WELL.y,
                    ENERGY_WELL.x + 3,
                    ENERGY_WELL.y + ENERGY_WELL.h,
                    CYAN_GLOW);
        } else if (menu.energy() > 0) {
            int fill = Math.max(1, (int) Math.round(ENERGY_WELL.h * ratio));
            int topY = ENERGY_WELL.y + ENERGY_WELL.h - fill;
            canvas.fill(
                    ENERGY_WELL.x,
                    topY,
                    ENERGY_WELL.x + ENERGY_WELL.w,
                    ENERGY_WELL.y + ENERGY_WELL.h,
                    0xffd64526);
            canvas.fill(
                    ENERGY_WELL.x + 1,
                    topY,
                    ENERGY_WELL.x + 3,
                    ENERGY_WELL.y + ENERGY_WELL.h,
                    0xfff49a30);
        }
        // Subtle horizontal segment ticks across the gauge
        for (int ty = ENERGY_WELL.y + 4; ty < ENERGY_WELL.y + ENERGY_WELL.h; ty += 4) {
            canvas.fill(ENERGY_WELL.x, ty, ENERGY_WELL.x + ENERGY_WELL.w, ty + 1, 0x5510161e);
        }

        // 3. Magnetizer dipole coupling sprite (off / standby amber / active red-blue + cyan lines)
        int magU = magnetic ? 104 : menu.hasMagneticStirring() ? 86 : 68;
        canvas.blit(ATLAS, MAGNET_BADGE.x, MAGNET_BADGE.y, magU, 227, 16, 15);
    }

    private void drawFluidTank(
            PanelCanvas canvas,
            Rect rect,
            boolean unlocked,
            int fluidId,
            int amount,
            boolean hovered) {
        if (!unlocked) {
            // Riveted steel shutter covering inner 14x46 inside the 16x48 dark frame
            canvas.blit(ATLAS, rect.x + 1, rect.y + 1, 34, 210, 14, 46);
            return;
        }
        int innerX = rect.x + 2;
        int innerY = rect.y + 2;
        int innerW = 12;
        int innerH = 44;
        if (fluidId != 0 && amount > 0) {
            int filled =
                    Math.max(
                            1,
                            Math.min(
                                    innerH,
                                    (int)
                                            Math.round(
                                                    innerH
                                                            * (amount
                                                                    / (double)
                                                                            ChemicalPoolLogic
                                                                                    .TANK_CAPACITY_MB))));
            canvas.fluid(fluidId, innerX, innerY + innerH - filled, innerW, filled);
        }
        // Classic Machinera bright green graduation ticks always overlaid on top of fluid
        canvas.blit(ATLAS, innerX, innerY, 20, 210, innerW, innerH);
        if (hovered) {
            // Subtle crisp light highlight inside glass rim on hover
            canvas.fill(innerX, innerY, innerX + innerW, innerY + 1, 0x70ffffff);
            canvas.fill(innerX, innerY + innerH - 1, innerX + innerW, innerY + innerH, 0x50ffffff);
            canvas.fill(innerX, innerY, innerX + 1, innerY + innerH, 0x60ffffff);
            canvas.fill(innerX + innerW - 1, innerY, innerX + innerW, innerY + innerH, 0x60ffffff);
        }
    }

    private void drawRouteButton(ChemicalPoolMenu menu, PanelCanvas canvas, boolean hovered) {
        boolean anyCustom = false;
        var routing = menu.routingView();
        for (int f = 0; f < ChemicalOutputRouting.FACE_COUNT; f++) {
            if (routing.isCustomized(f) || menu.isAutoOutputFace(f)) {
                anyCustom = true;
                break;
            }
        }
        boolean active = modal == Modal.ROUTING;
        drawBevelFrame(canvas, ROUTE_BUTTON, active, hovered);
        // Directional routing dual-arrow icon on the left side of the button
        canvas.blit(ATLAS, ROUTE_BUTTON.x + 2, ROUTE_BUTTON.y + 3, 124, 229, 10, 9);
        canvas.fittedText(
                Component.translatable("gui.mhera.chemical_pool.routing_btn"),
                ROUTE_BUTTON.x + 23,
                ROUTE_BUTTON.y + 4,
                21,
                active ? LCD : DARK);
        if (anyCustom) {
            // Tiny Machinera status LED dot in top-right bezel corner when routing is customized
            canvas.fill(
                    ROUTE_BUTTON.x + ROUTE_BUTTON.w - 4,
                    ROUTE_BUTTON.y + 2,
                    ROUTE_BUTTON.x + ROUTE_BUTTON.w - 2,
                    ROUTE_BUTTON.y + 4,
                    LED_GREEN);
        }
    }

    private void drawSingleReactionCenter(
            ChemicalPoolMenu menu, PanelCanvas canvas, int mouseX, int mouseY) {
        var recipe = menu.channelDisplayRecipe(0);
        drawPreviewWell(canvas, SINGLE_PREVIEW, recipe, menu.channelSelectedIndex(0) >= 0);
        drawProgressArrow(
                canvas,
                SINGLE_ARROW,
                menu.channelEnabled(0),
                menu.channelProgress(0),
                menu.channelDuration(0),
                modal == Modal.NONE && SINGLE_ARROW.contains(mouseX, mouseY));
        drawBevelButton(
                canvas,
                SINGLE_PREV,
                Component.literal("<"),
                false,
                0,
                modal == Modal.NONE && SINGLE_PREV.contains(mouseX, mouseY));
        drawBevelButton(
                canvas,
                SINGLE_PICK,
                Component.translatable("gui.mhera.chemical_pool.pick_short"),
                false,
                menu.channelSelectedIndex(0) >= 0 ? LED_AMBER : 0,
                modal == Modal.NONE && SINGLE_PICK.contains(mouseX, mouseY));
        drawBevelButton(
                canvas,
                SINGLE_NEXT,
                Component.literal(">"),
                false,
                0,
                modal == Modal.NONE && SINGLE_NEXT.contains(mouseX, mouseY));

        // Dark recessed Machinera LCD status readout bar
        canvas.blit(ATLAS, SINGLE_STATUS_LCD.x, SINGLE_STATUS_LCD.y, 192, 210, 46, 13);
        Component status =
                !menu.channelEnabled(0)
                        ? Component.translatable("gui.mhera.chemical_pool.state_paused")
                        : menu.channelSelectedIndex(0) >= 0
                                ? Component.translatable("gui.mhera.chemical_pool.state_locked")
                                : Component.translatable("gui.mhera.chemical_pool.state_auto");
        int ink =
                !menu.channelEnabled(0)
                        ? 0xfff07a7a
                        : menu.channelSelectedIndex(0) >= 0 ? LED_AMBER : LCD;
        canvas.fittedText(
                status,
                SINGLE_STATUS_LCD.x + SINGLE_STATUS_LCD.w / 2,
                SINGLE_STATUS_LCD.y + 3,
                SINGLE_STATUS_LCD.w - 6,
                ink);
    }

    private void drawDualReactionCenter(
            ChemicalPoolMenu menu, PanelCanvas canvas, int mouseX, int mouseY) {
        // Subtle horizontal etched groove splitting Lane 1 and Lane 2
        canvas.fill(92, 68, 140, 69, 0xff6b7786);
        canvas.fill(92, 69, 140, 70, 0xffd6dee6);

        for (int ch = 0; ch < 2; ch++) {
            var recipe = menu.channelDisplayRecipe(ch);
            drawPreviewWell(canvas, DUAL_PREVIEW[ch], recipe, menu.channelSelectedIndex(ch) >= 0);
            drawProgressArrow(
                    canvas,
                    DUAL_ARROW[ch],
                    menu.channelEnabled(ch),
                    menu.channelProgress(ch),
                    menu.channelDuration(ch),
                    modal == Modal.NONE && DUAL_ARROW[ch].contains(mouseX, mouseY));
            // Recessed Machinera green/red LED toggle switch beside arrow
            var led = DUAL_TOGGLE[ch];
            canvas.blit(ATLAS, led.x, led.y, menu.channelEnabled(ch) ? 138 : 146, 229, 6, 9);
            drawBevelButton(
                    canvas,
                    DUAL_PREV[ch],
                    Component.literal("<"),
                    false,
                    0,
                    modal == Modal.NONE && DUAL_PREV[ch].contains(mouseX, mouseY));
            drawBevelButton(
                    canvas,
                    DUAL_PICK[ch],
                    Component.literal(Integer.toString(ch + 1)),
                    false,
                    menu.channelSelectedIndex(ch) >= 0 ? LED_AMBER : 0,
                    modal == Modal.NONE && DUAL_PICK[ch].contains(mouseX, mouseY));
            drawBevelButton(
                    canvas,
                    DUAL_NEXT[ch],
                    Component.literal(">"),
                    false,
                    0,
                    modal == Modal.NONE && DUAL_NEXT[ch].contains(mouseX, mouseY));
        }
    }

    private static void drawPreviewWell(
            PanelCanvas canvas, Rect rect, ChemicalReactionRecipe recipe, boolean locked) {
        canvas.blit(ATLAS, rect.x, rect.y, locked ? 170 : 150, 210, 18, 18);
        if (recipe != null && recipe.itemOutputs().isEmpty() && !recipe.fluidOutputs().isEmpty()) {
            int fluidId = WorkshopPlatform.previewFluidId(recipe.fluidOutputs().get(0).fluidId());
            if (fluidId != 0) {
                canvas.fluid(fluidId, rect.x + 2, rect.y + 2, rect.w - 4, rect.h - 4);
            }
        }
    }

    private static void drawProgressArrow(
            PanelCanvas canvas,
            Rect rect,
            boolean enabled,
            int progress,
            int duration,
            boolean hovered) {
        if (!enabled) {
            canvas.blit(ATLAS, rect.x, rect.y, 100, 210, 22, 15);
            return;
        }
        canvas.blit(ATLAS, rect.x, rect.y, hovered ? 124 : 52, 210, 22, 15);
        if (duration > 0 && progress > 0) {
            int filled =
                    Math.max(
                            1, Math.min(22, (int) Math.round(22 * (progress / (double) duration))));
            canvas.blit(ATLAS, rect.x, rect.y, 76, 210, filled, 15);
        }
    }

    private void paintRecipeModal(
            ChemicalPoolMenu menu, PanelCanvas canvas, int mouseX, int mouseY) {
        canvas.fittedText(
                Component.translatable("gui.mhera.chemical_pool.recipe_title", recipeChannel + 1),
                118,
                9,
                200,
                DARK);
        boolean isAuto = menu.channelSelectedIndex(recipeChannel) < 0;
        drawBevelButton(
                canvas,
                REC_AUTO,
                Component.translatable("gui.mhera.chemical_pool.state_auto"),
                isAuto,
                0,
                REC_AUTO.contains(mouseX, mouseY));
        drawBevelButton(
                canvas,
                REC_FILTER,
                Component.translatable(
                        availableOnly
                                ? "gui.mhera.chemical_pool.filter_avail"
                                : "gui.mhera.chemical_pool.filter_all"),
                availableOnly,
                0,
                REC_FILTER.contains(mouseX, mouseY));
        boolean chOn = menu.channelEnabled(recipeChannel);
        drawBevelButton(
                canvas,
                REC_ENABLE,
                Component.translatable(
                        chOn
                                ? "gui.mhera.chemical_pool.state_running"
                                : "gui.mhera.chemical_pool.state_paused"),
                chOn,
                chOn ? LED_GREEN : LED_RED,
                REC_ENABLE.contains(mouseX, mouseY));

        var list = filteredRecipes(menu);
        int maxPage = Math.max(0, (list.size() - 1) / REC_ROWS);
        if (recipePage > maxPage) recipePage = maxPage;
        drawBevelButton(
                canvas,
                REC_PREV_PAGE,
                Component.literal("<"),
                false,
                0,
                recipePage > 0 && REC_PREV_PAGE.contains(mouseX, mouseY));
        // Mini recessed LCD page counter
        drawLcdBox(canvas, 192, 23, 29, 13, false, false);
        canvas.text(Component.literal((recipePage + 1) + "/" + (maxPage + 1)), 206, 26, LCD, true);
        drawBevelButton(
                canvas,
                REC_NEXT_PAGE,
                Component.literal(">"),
                false,
                0,
                recipePage < maxPage && REC_NEXT_PAGE.contains(mouseX, mouseY));

        int selectedIdx = menu.channelSelectedIndex(recipeChannel);
        int start = recipePage * REC_ROWS;
        if (list.isEmpty()) {
            drawLcdBox(canvas, 12, REC_ROW_Y, 226, 78, false, false);
            canvas.fittedText(
                    Component.translatable("gui.mhera.chemical_pool.no_matching_recipes"),
                    125,
                    74,
                    210,
                    LCD_LIGHT);
            return;
        }
        for (int row = 0; row < REC_ROWS && start + row < list.size(); row++) {
            var recipe = list.get(start + row);
            int globalIdx = ChemicalReactionRecipes.indexOf(recipe.id());
            var rowRect = new Rect(12, REC_ROW_Y + row * REC_ROW_H, 226, REC_ROW_H - 2);
            boolean selected = globalIdx == selectedIdx;
            boolean hovered = rowRect.contains(mouseX, mouseY);
            boolean avail = menu.inputsAvailableClient(recipe);
            drawLcdBox(canvas, rowRect.x, rowRect.y, rowRect.w, rowRect.h, selected, hovered);

            // Fluid preview if no item output
            if (recipe.itemOutputs().isEmpty() && !recipe.fluidOutputs().isEmpty()) {
                int fid = WorkshopPlatform.previewFluidId(recipe.fluidOutputs().get(0).fluidId());
                if (fid != 0) canvas.fluid(fid, rowRect.x + 2, rowRect.y + 1, 16, 16);
            }

            // Recessed availability LED indicator
            canvas.fill(
                    rowRect.x + rowRect.w - 10,
                    rowRect.y + 5,
                    rowRect.x + rowRect.w - 4,
                    rowRect.y + 11,
                    0xff10151c);
            canvas.fill(
                    rowRect.x + rowRect.w - 9,
                    rowRect.y + 6,
                    rowRect.x + rowRect.w - 5,
                    rowRect.y + 10,
                    avail ? LED_GREEN : 0xff5a6674);

            canvas.fittedText(
                    recipeSummary(recipe),
                    rowRect.x + 116,
                    rowRect.y + 5,
                    rowRect.w - 36,
                    selected ? LCD : LCD_LIGHT);
        }
    }

    private void paintRoutingModal(
            ChemicalPoolMenu menu, PanelCanvas canvas, int mouseX, int mouseY) {
        canvas.fittedText(
                Component.translatable("gui.mhera.chemical_pool.routing_title"), 118, 9, 200, DARK);
        var routing = menu.routingView();
        var front = DeviceAccessMenu.accessFront(menu.accessData());

        // 6 relative face tabs with guisortingmachine.png-style colored face accent markers
        for (int f = 0; f < ChemicalOutputRouting.FACE_COUNT; f++) {
            var tab = new Rect(12 + f * (ROUTE_TAB_W + 1), ROUTE_TAB_Y, ROUTE_TAB_W, 13);
            var world = MachineAccess.worldSide(front, f);
            var label =
                    Component.translatable(
                            "gui.mhera.chemical_pool.face_tab",
                            Component.translatable("gui.mhera.access.relative." + FACE_KEYS[f]),
                            Component.translatable("gui.mhera.access.world." + world.getName()));
            boolean active = routingFace == f;
            boolean custom = routing.isCustomized(f) || menu.isAutoOutputFace(f);
            drawBevelButton(
                    canvas,
                    tab,
                    label,
                    active,
                    custom ? LED_GREEN : 0,
                    tab.contains(mouseX, mouseY));
            // Left colored face bar
            canvas.fill(tab.x + 2, tab.y + 2, tab.x + 4, tab.y + tab.h - 2, FACE_ACCENTS[f]);
        }

        // Control strip for selected face
        boolean autoOut = menu.isAutoOutputFace(routingFace);
        drawBevelButton(
                canvas,
                ROUTE_AUTO_OUT,
                Component.translatable(
                        autoOut
                                ? "gui.mhera.chemical_pool.auto_out_on"
                                : "gui.mhera.chemical_pool.auto_out_off"),
                autoOut,
                autoOut ? LED_GREEN : 0,
                ROUTE_AUTO_OUT.contains(mouseX, mouseY));
        drawBevelButton(
                canvas,
                ROUTE_ADD_CARRIED,
                Component.translatable("gui.mhera.chemical_pool.add_held"),
                false,
                !menu.getCarried().isEmpty() ? LED_AMBER : 0,
                ROUTE_ADD_CARRIED.contains(mouseX, mouseY));
        drawBevelButton(
                canvas,
                ROUTE_CLEAR_FLUID,
                Component.translatable("gui.mhera.chemical_pool.clear_fluid"),
                false,
                0,
                ROUTE_CLEAR_FLUID.contains(mouseX, mouseY));
        drawBevelButton(
                canvas,
                ROUTE_CLEAR_ITEM,
                Component.translatable("gui.mhera.chemical_pool.clear_item"),
                false,
                0,
                ROUTE_CLEAR_ITEM.contains(mouseX, mouseY));

        // Fluid whitelist section
        canvas.text(
                Component.translatable("gui.mhera.chemical_pool.wl_fluid"), WL_X, 55, DARK, false);
        canvas.text(
                Component.translatable("gui.mhera.chemical_pool.pick_fluid"),
                CAND_X,
                55,
                MUTED,
                false);
        var fluidWl = routing.fluidWhitelist(routingFace);
        if (fluidWl.isEmpty()) {
            drawLcdBox(canvas, WL_X, FLUID_WL_Y, 86, 18, false, false);
            canvas.fittedText(
                    Component.translatable("gui.mhera.chemical_pool.allow_all"),
                    WL_X + 43,
                    FLUID_WL_Y + 5,
                    80,
                    LCD_LIGHT);
        } else {
            for (int i = 0; i < Math.min(6, fluidWl.size()); i++) {
                int x = WL_X + i * 14;
                drawLcdBox(canvas, x, FLUID_WL_Y, 13, 18, true, false);
                int fid = WorkshopPlatform.previewFluidId(fluidWl.get(i));
                if (fid != 0) canvas.fluid(fid, x + 2, FLUID_WL_Y + 2, 9, 14);
            }
        }
        var candFluids = ChemicalPoolMenu.candidateFluids();
        int maxFPage = Math.max(0, (candFluids.size() - 1) / CAND_PER_PAGE);
        if (candFluidPage > maxFPage) candFluidPage = maxFPage;
        drawBevelButton(
                canvas,
                CAND_FLUID_PREV,
                Component.literal("<"),
                false,
                0,
                candFluidPage > 0 && CAND_FLUID_PREV.contains(mouseX, mouseY));
        drawBevelButton(
                canvas,
                CAND_FLUID_NEXT,
                Component.literal(">"),
                false,
                0,
                candFluidPage < maxFPage && CAND_FLUID_NEXT.contains(mouseX, mouseY));
        int fStart = candFluidPage * CAND_PER_PAGE;
        for (int i = 0; i < CAND_PER_PAGE && fStart + i < candFluids.size(); i++) {
            String fidStr = candFluids.get(fStart + i);
            boolean chosen = fluidWl.contains(fidStr);
            int x = CAND_X + i * 19;
            drawLcdBox(
                    canvas,
                    x,
                    FLUID_WL_Y,
                    18,
                    18,
                    chosen,
                    new Rect(x, FLUID_WL_Y, 18, 18).contains(mouseX, mouseY));
            int fid = WorkshopPlatform.previewFluidId(fidStr);
            if (fid != 0) canvas.fluid(fid, x + 2, FLUID_WL_Y + 2, 14, 14);
            if (chosen) {
                canvas.fill(x + 13, FLUID_WL_Y + 2, x + 16, FLUID_WL_Y + 5, LED_GREEN);
            }
        }

        // Item whitelist section
        canvas.text(
                Component.translatable("gui.mhera.chemical_pool.wl_item"), WL_X, 89, DARK, false);
        canvas.text(
                Component.translatable("gui.mhera.chemical_pool.pick_item"),
                CAND_X,
                89,
                MUTED,
                false);
        var itemWl = routing.itemWhitelist(routingFace);
        if (itemWl.isEmpty()) {
            drawLcdBox(canvas, WL_X, ITEM_WL_Y, 86, 18, false, false);
            canvas.fittedText(
                    Component.translatable("gui.mhera.chemical_pool.allow_all"),
                    WL_X + 43,
                    ITEM_WL_Y + 5,
                    80,
                    LCD_LIGHT);
        } else {
            for (int i = 0; i < Math.min(6, itemWl.size()); i++) {
                int x = WL_X + i * 14;
                drawLcdBox(canvas, x, ITEM_WL_Y, 13, 18, true, false);
            }
        }
        var candItems = ChemicalPoolMenu.candidateItems();
        int maxIPage = Math.max(0, (candItems.size() - 1) / CAND_PER_PAGE);
        if (candItemPage > maxIPage) candItemPage = maxIPage;
        drawBevelButton(
                canvas,
                CAND_ITEM_PREV,
                Component.literal("<"),
                false,
                0,
                candItemPage > 0 && CAND_ITEM_PREV.contains(mouseX, mouseY));
        drawBevelButton(
                canvas,
                CAND_ITEM_NEXT,
                Component.literal(">"),
                false,
                0,
                candItemPage < maxIPage && CAND_ITEM_NEXT.contains(mouseX, mouseY));
        int iStart = candItemPage * CAND_PER_PAGE;
        for (int i = 0; i < CAND_PER_PAGE && iStart + i < candItems.size(); i++) {
            String iidStr = candItems.get(iStart + i);
            boolean chosen = itemWl.contains(iidStr);
            int x = CAND_X + i * 19;
            // Standard Machinera recessed item slot well + crisp green selected rim
            canvas.slot(x + 1, ITEM_WL_Y + 1);
            if (chosen) {
                canvas.fill(x, ITEM_WL_Y, x + 18, ITEM_WL_Y + 1, LED_GREEN);
                canvas.fill(x, ITEM_WL_Y + 17, x + 18, ITEM_WL_Y + 18, LED_GREEN);
                canvas.fill(x, ITEM_WL_Y, x + 1, ITEM_WL_Y + 18, LED_GREEN);
                canvas.fill(x + 17, ITEM_WL_Y, x + 18, ITEM_WL_Y + 18, LED_GREEN);
            }
        }
    }

    private List<Component> recipeModalTooltip(ChemicalPoolMenu menu, int x, int y) {
        var list = filteredRecipes(menu);
        int start = recipePage * REC_ROWS;
        for (int row = 0; row < REC_ROWS && start + row < list.size(); row++) {
            var rowRect = new Rect(12, REC_ROW_Y + row * REC_ROW_H, 226, REC_ROW_H - 2);
            if (rowRect.contains(x, y)) {
                return recipeDetailLines(menu, list.get(start + row));
            }
        }
        return List.of();
    }

    private List<Component> routingModalTooltip(ChemicalPoolMenu menu, int x, int y) {
        if (ROUTE_ADD_CARRIED.contains(x, y)) {
            return List.of(
                    Component.translatable("gui.mhera.chemical_pool.add_held_hint")
                            .withStyle(ChatFormatting.GRAY));
        }
        var routing = menu.routingView();
        var fluidWl = routing.fluidWhitelist(routingFace);
        for (int i = 0; i < Math.min(6, fluidWl.size()); i++) {
            if (new Rect(WL_X + i * 14, FLUID_WL_Y, 13, 18).contains(x, y)) {
                return List.of(
                        fluidDisplayName(fluidWl.get(i)),
                        Component.translatable("gui.mhera.chemical_pool.click_remove")
                                .withStyle(ChatFormatting.GRAY));
            }
        }
        var itemWl = routing.itemWhitelist(routingFace);
        for (int i = 0; i < Math.min(6, itemWl.size()); i++) {
            if (new Rect(WL_X + i * 14, ITEM_WL_Y, 13, 18).contains(x, y)) {
                return List.of(
                        itemDisplayName(itemWl.get(i)),
                        Component.translatable("gui.mhera.chemical_pool.click_remove")
                                .withStyle(ChatFormatting.GRAY));
            }
        }
        var candFluids = ChemicalPoolMenu.candidateFluids();
        int fStart = candFluidPage * CAND_PER_PAGE;
        for (int i = 0; i < CAND_PER_PAGE && fStart + i < candFluids.size(); i++) {
            if (new Rect(CAND_X + i * 19, FLUID_WL_Y, 18, 18).contains(x, y)) {
                return List.of(
                        fluidDisplayName(candFluids.get(fStart + i)),
                        Component.translatable("gui.mhera.chemical_pool.click_toggle")
                                .withStyle(ChatFormatting.GRAY));
            }
        }
        var candItems = ChemicalPoolMenu.candidateItems();
        int iStart = candItemPage * CAND_PER_PAGE;
        for (int i = 0; i < CAND_PER_PAGE && iStart + i < candItems.size(); i++) {
            if (new Rect(CAND_X + i * 19, ITEM_WL_Y, 18, 18).contains(x, y)) {
                return List.of(
                        itemDisplayName(candItems.get(iStart + i)),
                        Component.translatable("gui.mhera.chemical_pool.click_toggle")
                                .withStyle(ChatFormatting.GRAY));
            }
        }
        return List.of();
    }

    private List<Component> tankTooltip(
            ChemicalPoolMenu menu, boolean input, int index, boolean unlocked) {
        if (!unlocked) {
            return List.of(
                    Component.translatable("gui.mhera.chemical_pool.locked_tank")
                            .withStyle(ChatFormatting.YELLOW));
        }
        int fluidId = menu.tankFluidId(input, index);
        int amount = menu.tankAmount(input, index);
        var role =
                Component.translatable(
                        input
                                ? "gui.mhera.chemical_pool.tank_in"
                                : "gui.mhera.chemical_pool.tank_out",
                        index + 1);
        var name =
                fluidId == 0 || amount <= 0
                        ? Component.translatable("gui.mhera.workshop.empty")
                        : WorkshopPlatform.previewFluid(fluidId);
        return List.of(
                Component.translatable(
                        "gui.mhera.workshop.detail_tank",
                        role,
                        name,
                        amount,
                        ChemicalPoolLogic.TANK_CAPACITY_MB),
                Component.translatable("gui.mhera.chemical_pool.tank_hint")
                        .withStyle(ChatFormatting.GRAY));
    }

    private List<Component> channelTooltip(ChemicalPoolMenu menu, int channel) {
        var lines = new ArrayList<Component>();
        boolean on = menu.channelEnabled(channel);
        lines.add(
                Component.translatable(
                        on
                                ? "gui.mhera.chemical_pool.channel_on"
                                : "gui.mhera.chemical_pool.channel_off",
                        channel + 1));
        var recipe = menu.channelDisplayRecipe(channel);
        if (recipe != null) {
            lines.addAll(recipeDetailLines(menu, recipe));
        } else {
            lines.add(
                    Component.translatable("gui.mhera.chemical_pool.state_auto")
                            .withStyle(ChatFormatting.GRAY));
        }
        if (menu.channelDuration(channel) > 0) {
            lines.add(
                    Component.translatable(
                            "gui.mhera.workshop.progress",
                            menu.channelProgress(channel),
                            menu.channelDuration(channel)));
        }
        lines.add(
                Component.translatable("gui.mhera.chemical_pool.arrow_hint")
                        .withStyle(ChatFormatting.DARK_GRAY));
        return lines;
    }

    private List<Component> recipeDetailLines(
            ChemicalPoolMenu menu, ChemicalReactionRecipe recipe) {
        var lines = new ArrayList<Component>();
        lines.add(recipeSummary(recipe).copy().withStyle(ChatFormatting.AQUA));
        var inParts = new ArrayList<String>();
        for (var f : recipe.fluidInputs()) {
            inParts.add(fluidDisplayName(f.fluidId()).getString() + " " + f.amountMb() + "mB");
        }
        for (var it : recipe.itemInputs()) {
            inParts.add(ingredientDisplayName(it.idOrTag()) + " x" + it.count());
        }
        var outParts = new ArrayList<String>();
        for (var f : recipe.fluidOutputs()) {
            outParts.add(fluidDisplayName(f.fluidId()).getString() + " " + f.amountMb() + "mB");
        }
        for (var it : recipe.itemOutputs()) {
            outParts.add(itemDisplayName(it.itemId()).getString() + " x" + it.count());
        }
        lines.add(
                Component.translatable(
                                "gui.mhera.chemical_pool.tooltip_in", String.join(" + ", inParts))
                        .withStyle(ChatFormatting.GRAY));
        lines.add(
                Component.translatable(
                                "gui.mhera.chemical_pool.tooltip_out", String.join(" + ", outParts))
                        .withStyle(ChatFormatting.GREEN));
        lines.add(
                Component.translatable(
                                "gui.mhera.chemical_pool.tooltip_cost",
                                recipe.duration(),
                                recipe.effectiveEnergyPerTick())
                        .withStyle(ChatFormatting.DARK_GRAY));
        if (recipe.isHeated()) {
            lines.add(
                    Component.translatable(
                                    "gui.mhera.chemical_pool.tooltip_heat",
                                    heatTierLabel(recipe.heatTier()),
                                    recipe.heatTier().heatingEnergyPerTick())
                            .withStyle(heatTierFormat(recipe.heatTier())));
        }
        if (recipe.requiresFluidExpansion() && !menu.hasFluidExpansion()) {
            lines.add(
                    Component.translatable("gui.mhera.chemical_pool.needs_fluid_upgrade")
                            .withStyle(ChatFormatting.RED));
        }
        if (recipe.requiresItemTray() && !menu.hasItemTray()) {
            lines.add(
                    Component.translatable("gui.mhera.chemical_pool.needs_tray_upgrade")
                            .withStyle(ChatFormatting.RED));
        }
        return lines;
    }

    private List<ChemicalReactionRecipe> filteredRecipes(ChemicalPoolMenu menu) {
        var all = ChemicalReactionRecipes.all(menu.isHeated());
        if (!availableOnly) return all;
        var filtered = new ArrayList<ChemicalReactionRecipe>();
        for (var r : all) {
            if (menu.inputsAvailableClient(r)) filtered.add(r);
        }
        return filtered;
    }

    private static Component recipeSummary(ChemicalReactionRecipe recipe) {
        var outParts = new ArrayList<String>();
        for (var it : recipe.itemOutputs()) {
            outParts.add(itemDisplayName(it.itemId()).getString() + " x" + it.count());
        }
        for (var f : recipe.fluidOutputs()) {
            outParts.add(fluidDisplayName(f.fluidId()).getString() + " " + f.amountMb() + "mB");
        }
        String suffix = "";
        if (recipe.isHeated()) {
            suffix += " [" + heatTierLabel(recipe.heatTier()).getString() + "]";
        }
        if (recipe.requiresFluidExpansion()) suffix += " [3L]";
        if (recipe.requiresItemTray()) suffix += " [6I]";
        return Component.literal(String.join(", ", outParts) + suffix);
    }

    private static ItemStack primaryItemIcon(ChemicalReactionRecipe recipe) {
        if (recipe == null || recipe.itemOutputs().isEmpty()) return ItemStack.EMPTY;
        return WorkshopPlatform.itemStack(recipe.itemOutputs().get(0).itemId(), 1);
    }

    private static Component fluidDisplayName(String fluidId) {
        int fid = WorkshopPlatform.previewFluidId(fluidId);
        return fid != 0 ? WorkshopPlatform.previewFluid(fid) : Component.literal(fluidId);
    }

    private static Component itemDisplayName(String itemId) {
        var stack = WorkshopPlatform.itemStack(itemId, 1);
        return stack.isEmpty() ? Component.literal(itemId) : stack.getHoverName();
    }

    private static String ingredientDisplayName(String idOrTag) {
        if (!idOrTag.startsWith("#")) return itemDisplayName(idOrTag).getString();
        String tag = idOrTag.substring(1);
        var candidates =
                List.of(
                        "minecraft:cobblestone",
                        "minecraft:sand",
                        "minecraft:gravel",
                        "minecraft:redstone",
                        "mhera:clay_dust",
                        "mhera:coal_dust",
                        "mhera:diamond_dust",
                        "mhera:lapis_dust",
                        "mhera:obsidian_dust",
                        "mhera:silicon_dioxide_dust",
                        "mhera:sulfur_dust",
                        "mhera:stone_dust",
                        "mhera:ashes",
                        "mhera:fertilizer",
                        "mhera:mineral_salt");
        for (String member : candidates) {
            if (WorkshopPlatform.knownTagMember(tag, member)) {
                return itemDisplayName(member).getString();
            }
        }
        return idOrTag;
    }

    /**
     * Draws an authentic Machinera raised brushed-steel button (or depressed dark LCD toggle when
     * active), matching {@code guifluiddistributor.png} and {@code guicanner.png}.
     */
    private static void drawBevelButton(
            PanelCanvas canvas,
            Rect rect,
            Component label,
            boolean active,
            int ledColor,
            boolean hovered) {
        drawBevelFrame(canvas, rect, active, hovered);
        if (ledColor != 0) {
            canvas.fill(rect.x + rect.w - 4, rect.y + 2, rect.x + rect.w - 2, rect.y + 4, ledColor);
        }
        canvas.fittedText(
                label,
                rect.x + rect.w / 2,
                rect.y + (rect.h - 7) / 2,
                rect.w - (ledColor != 0 ? 7 : 4),
                active ? LCD : DARK);
    }

    private static void drawBevelFrame(
            PanelCanvas canvas, Rect rect, boolean active, boolean hovered) {
        int x0 = rect.x;
        int y0 = rect.y;
        int x1 = rect.x + rect.w;
        int y1 = rect.y + rect.h;
        // 1px dark outer chassis border
        canvas.fill(x0, y0, x1, y1, 0xff181d24);
        if (active) {
            // Depressed dark LCD switch state
            canvas.fill(x0 + 1, y0 + 1, x1 - 1, y1 - 1, hovered ? 0xff223848 : 0xff1a2b38);
            canvas.fill(x0 + 1, y0 + 1, x1 - 1, y0 + 2, 0xff2c5d72);
            canvas.fill(x0 + 1, y0 + 1, x0 + 2, y1 - 1, 0xff244658);
            canvas.fill(x0 + 1, y1 - 2, x1 - 1, y1 - 1, 0xff3b4c5e);
            canvas.fill(x1 - 2, y0 + 1, x1 - 1, y1 - 1, 0xff3b4c5e);
        } else {
            // Raised brushed-steel hardware button
            int face = hovered ? 0xffbecad6 : 0xffa6b3c0;
            int hi = hovered ? 0xffeef4fa : 0xffdce4ec;
            int sh = hovered ? 0xff6b7a8c : 0xff5a6675;
            canvas.fill(x0 + 1, y0 + 1, x1 - 1, y1 - 1, face);
            canvas.fill(x0 + 1, y0 + 1, x1 - 1, y0 + 2, hi);
            canvas.fill(x0 + 1, y0 + 1, x0 + 2, y1 - 1, hi);
            canvas.fill(x0 + 1, y1 - 2, x1 - 1, y1 - 1, sh);
            canvas.fill(x1 - 2, y0 + 1, x1 - 1, y1 - 1, sh);
        }
    }

    /** Draws a recessed dark Machinera LCD readout panel matching {@code guicanner.png}. */
    private static void drawLcdBox(
            PanelCanvas canvas, int x, int y, int w, int h, boolean selected, boolean hovered) {
        canvas.fill(x, y, x + w, y + h, selected ? 0xff2e9eb8 : 0xff181d24);
        canvas.fill(
                x + 1,
                y + 1,
                x + w - 1,
                y + h - 1,
                selected ? 0xff1d3d4d : hovered ? 0xff22303e : 0xff16202a);
        // Subtle top-left bevel inside LCD well
        canvas.fill(x + 1, y + 1, x + w - 1, y + 2, selected ? 0xff34758c : 0xff283544);
        canvas.fill(x + 1, y + 1, x + 2, y + h - 1, selected ? 0xff2c6378 : 0xff283544);
    }
}
