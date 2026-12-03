package com.machinera.mhera.industrial;

import com.machinera.mhera.access.MachineAccess;
import com.machinera.mhera.content.ChemicalOutputRouting;
import com.machinera.mhera.content.ChemicalPoolLogic;
import com.machinera.mhera.content.ChemicalReactionRecipe;
import com.machinera.mhera.content.ChemicalReactionRecipes;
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
 * (Recipe Selector + 6-Face Output Routing) for the Chemical Reaction Pool across all four loaders.
 */
final class ChemicalPoolPanel {
    private static final int DARK = 0xff2b3440;
    private static final int MUTED = 0xff5a6674;
    private static final int LIGHT = 0xffeef4f8;
    private static final int ACCENT = 0xff2b93a8;
    private static final int ACCENT_BRIGHT = 0xff49d4ec;
    private static final int GREEN = 0xff3cb85a;
    private static final int AMBER = 0xffd99b26;
    private static final int RED = 0xffc94c4c;

    private static final Rect ROUTE_BUTTON = new Rect(186, 4, 56, 13);
    private static final Rect ENERGY_BAR = new Rect(12, 26, 8, 42);
    private static final Rect MAGNET_BADGE = new Rect(9, 72, 14, 14);
    private static final Rect[] INPUT_TANKS = {
        new Rect(30, 26, 13, 48), new Rect(45, 26, 13, 48), new Rect(60, 26, 13, 48)
    };
    private static final Rect[] OUTPUT_TANKS = {
        new Rect(148, 26, 13, 48), new Rect(163, 26, 13, 48), new Rect(178, 26, 13, 48)
    };

    // Single-channel center geometry
    private static final Rect SINGLE_PREVIEW = new Rect(107, 28, 18, 18);
    private static final Rect SINGLE_ARROW = new Rect(101, 50, 30, 16);
    private static final Rect SINGLE_PREV = new Rect(93, 72, 14, 14);
    private static final Rect SINGLE_PICK = new Rect(109, 72, 14, 14);
    private static final Rect SINGLE_NEXT = new Rect(125, 72, 14, 14);

    // Dual-channel center geometry (when Rapid Reaction Upgrade is installed)
    private static final Rect[] DUAL_PREVIEW = {new Rect(90, 27, 18, 18), new Rect(90, 70, 18, 18)};
    private static final Rect[] DUAL_ARROW = {new Rect(110, 29, 23, 14), new Rect(110, 72, 23, 14)};
    private static final Rect[] DUAL_TOGGLE = {new Rect(135, 32, 7, 8), new Rect(135, 75, 7, 8)};
    private static final Rect[] DUAL_PREV = {new Rect(92, 48, 13, 12), new Rect(92, 91, 13, 12)};
    private static final Rect[] DUAL_PICK = {new Rect(108, 48, 16, 12), new Rect(108, 91, 16, 12)};
    private static final Rect[] DUAL_NEXT = {new Rect(127, 48, 13, 12), new Rect(127, 91, 13, 12)};

    // Modal overlay bounds: sits cleanly above player inventory (y = 128) so players can still pick
    // up items/buckets from their inventory while configuring routing!
    private static final Rect MODAL = new Rect(6, 5, 238, 119);
    private static final Rect MODAL_CLOSE = new Rect(227, 8, 13, 12);

    // Recipe modal controls
    private static final Rect REC_AUTO = new Rect(12, 23, 44, 13);
    private static final Rect REC_FILTER = new Rect(59, 23, 56, 13);
    private static final Rect REC_ENABLE = new Rect(118, 23, 50, 13);
    private static final Rect REC_PREV_PAGE = new Rect(174, 23, 18, 13);
    private static final Rect REC_NEXT_PAGE = new Rect(221, 23, 18, 13);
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

    // Fluid routing strip (y = 56..86) & Item routing strip (y = 89..119)
    private static final int WL_X = 12;
    private static final int FLUID_WL_Y = 66;
    private static final int ITEM_WL_Y = 100;
    private static final int CAND_X = 114;
    private static final int CAND_PER_PAGE = 6;
    private static final Rect CAND_FLUID_PREV = new Rect(102, 66, 10, 16);
    private static final Rect CAND_FLUID_NEXT = new Rect(228, 66, 10, 16);
    private static final Rect CAND_ITEM_PREV = new Rect(102, 100, 10, 16);
    private static final Rect CAND_ITEM_NEXT = new Rect(228, 100, 10, 16);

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
        canvas.frame(0, 0, ChemicalPoolMenu.PANEL_WIDTH, ChemicalPoolMenu.PANEL_HEIGHT);
        canvas.fittedText(
                Component.translatable("block.mhera.chemical_reaction_pool"), 95, 6, 168, DARK);

        // Top-right Output Routing button
        boolean anyCustom = false;
        var routing = menu.routingView();
        for (int f = 0; f < ChemicalOutputRouting.FACE_COUNT; f++) {
            if (routing.isCustomized(f) || menu.isAutoOutputFace(f)) {
                anyCustom = true;
                break;
            }
        }
        drawChipButton(
                canvas,
                ROUTE_BUTTON,
                Component.translatable("gui.mhera.chemical_pool.routing_btn"),
                modal == Modal.ROUTING,
                anyCustom,
                modal == Modal.NONE && ROUTE_BUTTON.contains(mouseX, mouseY));

        // Left power column
        drawEnergyBar(menu, canvas);
        drawMagnetBadge(menu, canvas);
        canvas.slot(
                ChemicalPoolMenu.slotCoords(ChemicalPoolInventory.POWER_SLOT)[0],
                ChemicalPoolMenu.slotCoords(ChemicalPoolInventory.POWER_SLOT)[1]);

        // Input & output fluid tanks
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

        // Input & output item slots (dimmed if locked behind Item Tray Upgrade)
        boolean tray = menu.hasItemTray();
        for (int s = 0; s < 12; s++) {
            int[] xy = ChemicalPoolMenu.slotCoords(s);
            boolean unlocked = tray || (s != 4 && s != 5 && s != 10 && s != 11);
            if (unlocked) {
                canvas.slot(xy[0], xy[1]);
            } else {
                drawLockedSlot(canvas, xy[0], xy[1]);
            }
        }

        // Center reaction area (1 arrow normally, 2 clickable arrows with Rapid Reaction Upgrade)
        if (!menu.hasRapidReaction()) {
            drawSingleReactionCenter(menu, canvas, mouseX, mouseY);
        } else {
            drawDualReactionCenter(menu, canvas, mouseX, mouseY);
        }

        // Partitioned 8 upgrade slots (4 dedicated + 4 general)
        canvas.fittedText(
                Component.translatable("gui.mhera.chemical_pool.bay_dedicated"),
                216,
                17,
                18,
                ACCENT);
        canvas.fittedText(
                Component.translatable("gui.mhera.chemical_pool.bay_general"), 234, 17, 18, MUTED);
        for (int s = ChemicalPoolInventory.DEDICATED_START;
                s < ChemicalPoolInventory.DEDICATED_END;
                s++) {
            int[] xy = ChemicalPoolMenu.slotCoords(s);
            canvas.fill(xy[0] - 2, xy[1] - 2, xy[0] + 18, xy[1] + 18, 0x402b93a8);
            canvas.slot(xy[0], xy[1]);
        }
        for (int s = ChemicalPoolInventory.GENERAL_START;
                s < ChemicalPoolInventory.GENERAL_END;
                s++) {
            int[] xy = ChemicalPoolMenu.slotCoords(s);
            canvas.slot(xy[0], xy[1]);
        }

        // Player inventory grid
        canvas.inventory(
                ChemicalPoolMenu.PLAYER_INV_X,
                ChemicalPoolMenu.PLAYER_INV_Y,
                ChemicalPoolMenu.PLAYER_HOTBAR_Y);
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
        // Dim the top machine area behind the modal
        canvas.fill(4, 4, ChemicalPoolMenu.PANEL_WIDTH - 4, 125, 0xaa0b1118);
        canvas.frame(MODAL.x, MODAL.y, MODAL.w, MODAL.h);
        drawChipButton(
                canvas,
                MODAL_CLOSE,
                Component.literal("x"),
                false,
                false,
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
                    icons.add(new ItemIcon(stack, 14, REC_ROW_Y + row * REC_ROW_H + 2));
                }
            }
        } else if (modal == Modal.ROUTING) {
            var routing = menu.routingView();
            var itemWl = routing.itemWhitelist(routingFace);
            for (int i = 0; i < Math.min(6, itemWl.size()); i++) {
                var stack = WorkshopPlatform.itemStack(itemWl.get(i), 1);
                if (!stack.isEmpty()) {
                    icons.add(new ItemIcon(stack, WL_X + i * 14, ITEM_WL_Y));
                }
            }
            var candidates = ChemicalPoolMenu.candidateItems();
            int start = candItemPage * CAND_PER_PAGE;
            for (int i = 0; i < CAND_PER_PAGE && start + i < candidates.size(); i++) {
                var stack = WorkshopPlatform.itemStack(candidates.get(start + i), 1);
                if (!stack.isEmpty()) {
                    icons.add(new ItemIcon(stack, CAND_X + i * 19 + 1, ITEM_WL_Y));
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
            if (SINGLE_PICK.contains(x, y)) {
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
                if (globalIndex >= 0 && globalIndex < ChemicalPoolMenu.MAX_DIRECT_RECIPES) {
                    sendButton.accept(ChemicalPoolMenu.BTN_SET_EDIT_CHANNEL_BASE + recipeChannel);
                    sendButton.accept(ChemicalPoolMenu.BTN_SELECT_RECIPE_BASE + globalIndex);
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
            if (new Rect(WL_X + i * 14, FLUID_WL_Y, 13, 16).contains(x, y)) {
                sendButton.accept(ChemicalPoolMenu.BTN_SET_EDIT_FACE_BASE + routingFace);
                sendButton.accept(ChemicalPoolMenu.BTN_REMOVE_FLUID_WL_BASE + i);
                return true;
            }
        }
        // Remove from active item whitelist
        var itemWl = routing.itemWhitelist(routingFace);
        for (int i = 0; i < Math.min(6, itemWl.size()); i++) {
            if (new Rect(WL_X + i * 14, ITEM_WL_Y, 13, 16).contains(x, y)) {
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
            if (new Rect(CAND_X + i * 19, FLUID_WL_Y, 18, 16).contains(x, y)) {
                sendButton.accept(ChemicalPoolMenu.BTN_SET_EDIT_FACE_BASE + routingFace);
                sendButton.accept(ChemicalPoolMenu.BTN_TOGGLE_CAND_FLUID_BASE + (fStart + i));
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
            if (new Rect(CAND_X + i * 19, ITEM_WL_Y, 18, 16).contains(x, y)) {
                sendButton.accept(ChemicalPoolMenu.BTN_SET_EDIT_FACE_BASE + routingFace);
                sendButton.accept(ChemicalPoolMenu.BTN_TOGGLE_CAND_ITEM_BASE + (iStart + i));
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

        if (ROUTE_BUTTON.contains(x, y)) {
            return List.of(
                    Component.translatable("gui.mhera.chemical_pool.routing_title"),
                    Component.translatable("gui.mhera.chemical_pool.routing_hint")
                            .withStyle(ChatFormatting.GRAY));
        }
        if (ENERGY_BAR.contains(x, y)) {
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
            if (SINGLE_ARROW.contains(x, y) || SINGLE_PREVIEW.contains(x, y)) {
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

    private void drawEnergyBar(ChemicalPoolMenu menu, PanelCanvas canvas) {
        canvas.fill(
                ENERGY_BAR.x - 1,
                ENERGY_BAR.y - 1,
                ENERGY_BAR.x + ENERGY_BAR.w + 1,
                ENERGY_BAR.y + ENERGY_BAR.h + 1,
                0xff1c222b);
        canvas.fill(
                ENERGY_BAR.x,
                ENERGY_BAR.y,
                ENERGY_BAR.x + ENERGY_BAR.w,
                ENERGY_BAR.y + ENERGY_BAR.h,
                0xff2e3744);
        if (menu.magneticDepth() > 0) {
            canvas.fill(
                    ENERGY_BAR.x,
                    ENERGY_BAR.y,
                    ENERGY_BAR.x + ENERGY_BAR.w,
                    ENERGY_BAR.y + ENERGY_BAR.h,
                    ACCENT_BRIGHT);
            return;
        }
        int cap = Math.max(1, menu.capacity());
        int fill =
                Math.min(
                        ENERGY_BAR.h,
                        (int) Math.round(ENERGY_BAR.h * (menu.energy() / (double) cap)));
        if (fill > 0) {
            canvas.fill(
                    ENERGY_BAR.x,
                    ENERGY_BAR.y + ENERGY_BAR.h - fill,
                    ENERGY_BAR.x + ENERGY_BAR.w,
                    ENERGY_BAR.y + ENERGY_BAR.h,
                    0xffe53935);
        }
    }

    private void drawMagnetBadge(ChemicalPoolMenu menu, PanelCanvas canvas) {
        int border =
                menu.magneticDepth() > 0
                        ? ACCENT_BRIGHT
                        : menu.hasMagneticStirring() ? AMBER : 0xff5a6674;
        int bg =
                menu.magneticDepth() > 0
                        ? 0xff164a5b
                        : menu.hasMagneticStirring() ? 0xff403622 : 0xff2a323d;
        canvas.fill(
                MAGNET_BADGE.x,
                MAGNET_BADGE.y,
                MAGNET_BADGE.x + MAGNET_BADGE.w,
                MAGNET_BADGE.y + MAGNET_BADGE.h,
                border);
        canvas.fill(
                MAGNET_BADGE.x + 1,
                MAGNET_BADGE.y + 1,
                MAGNET_BADGE.x + MAGNET_BADGE.w - 1,
                MAGNET_BADGE.y + MAGNET_BADGE.h - 1,
                bg);
        canvas.text(
                Component.literal("M"),
                MAGNET_BADGE.x + MAGNET_BADGE.w / 2,
                MAGNET_BADGE.y + 3,
                menu.magneticDepth() > 0 ? LIGHT : 0xffa8b4c0,
                true);
    }

    private void drawFluidTank(
            PanelCanvas canvas,
            Rect rect,
            boolean unlocked,
            int fluidId,
            int amount,
            boolean hovered) {
        int border = !unlocked ? 0xff56606c : hovered ? 0xffdce9f0 : 0xff1c222b;
        canvas.fill(rect.x - 1, rect.y - 1, rect.x + rect.w + 1, rect.y + rect.h + 1, border);
        canvas.fill(
                rect.x,
                rect.y,
                rect.x + rect.w,
                rect.y + rect.h,
                unlocked ? 0xff232b36 : 0xff3b424c);
        if (!unlocked) {
            canvas.text(
                    Component.literal("x"),
                    rect.x + rect.w / 2,
                    rect.y + rect.h / 2 - 4,
                    0xff7d8794,
                    true);
            return;
        }
        if (fluidId != 0 && amount > 0) {
            int filled =
                    Math.max(
                            1,
                            Math.min(
                                    rect.h,
                                    (int)
                                            Math.round(
                                                    rect.h
                                                            * (amount
                                                                    / (double)
                                                                            ChemicalPoolLogic
                                                                                    .TANK_CAPACITY_MB))));
            canvas.fluid(fluidId, rect.x, rect.y + rect.h - filled, rect.w, filled);
        }
        // Subtle gauge ticks
        for (int step = 1; step <= 3; step++) {
            int ty = rect.y + (rect.h * step) / 4;
            canvas.fill(rect.x, ty, rect.x + 4, ty + 1, 0x8010161e);
        }
    }

    private static void drawLockedSlot(PanelCanvas canvas, int x, int y) {
        canvas.fill(x - 1, y - 1, x + 17, y + 17, 0xff5b6470);
        canvas.fill(x, y, x + 16, y + 16, 0xff464f5a);
        canvas.text(Component.literal("x"), x + 8, y + 4, 0xff7e8896, true);
    }

    private void drawSingleReactionCenter(
            ChemicalPoolMenu menu, PanelCanvas canvas, int mouseX, int mouseY) {
        var recipe = menu.channelDisplayRecipe(0);
        drawPreviewFrame(canvas, SINGLE_PREVIEW, recipe, menu.channelSelectedIndex(0) >= 0);
        drawArrow(
                canvas,
                SINGLE_ARROW,
                menu.channelEnabled(0),
                menu.channelProgress(0),
                menu.channelDuration(0),
                modal == Modal.NONE && SINGLE_ARROW.contains(mouseX, mouseY));
        drawChipButton(
                canvas,
                SINGLE_PREV,
                Component.literal("<"),
                false,
                false,
                modal == Modal.NONE && SINGLE_PREV.contains(mouseX, mouseY));
        drawChipButton(
                canvas,
                SINGLE_PICK,
                Component.translatable("gui.mhera.chemical_pool.pick_short"),
                false,
                menu.channelSelectedIndex(0) >= 0,
                modal == Modal.NONE && SINGLE_PICK.contains(mouseX, mouseY));
        drawChipButton(
                canvas,
                SINGLE_NEXT,
                Component.literal(">"),
                false,
                false,
                modal == Modal.NONE && SINGLE_NEXT.contains(mouseX, mouseY));
        Component status =
                !menu.channelEnabled(0)
                        ? Component.translatable("gui.mhera.chemical_pool.state_paused")
                        : menu.channelSelectedIndex(0) >= 0
                                ? Component.translatable("gui.mhera.chemical_pool.state_locked")
                                : Component.translatable("gui.mhera.chemical_pool.state_auto");
        canvas.fittedText(status, 116, 92, 52, menu.channelEnabled(0) ? DARK : RED);
    }

    private void drawDualReactionCenter(
            ChemicalPoolMenu menu, PanelCanvas canvas, int mouseX, int mouseY) {
        canvas.fill(90, 64, 142, 65, 0x80323b48);
        for (int ch = 0; ch < 2; ch++) {
            var recipe = menu.channelDisplayRecipe(ch);
            drawPreviewFrame(canvas, DUAL_PREVIEW[ch], recipe, menu.channelSelectedIndex(ch) >= 0);
            drawArrow(
                    canvas,
                    DUAL_ARROW[ch],
                    menu.channelEnabled(ch),
                    menu.channelProgress(ch),
                    menu.channelDuration(ch),
                    modal == Modal.NONE && DUAL_ARROW[ch].contains(mouseX, mouseY));
            var dot = DUAL_TOGGLE[ch];
            boolean on = menu.channelEnabled(ch);
            canvas.fill(dot.x, dot.y, dot.x + dot.w, dot.y + dot.h, 0xff1c222b);
            canvas.fill(
                    dot.x + 1, dot.y + 1, dot.x + dot.w - 1, dot.y + dot.h - 1, on ? GREEN : RED);
            drawChipButton(
                    canvas,
                    DUAL_PREV[ch],
                    Component.literal("<"),
                    false,
                    false,
                    modal == Modal.NONE && DUAL_PREV[ch].contains(mouseX, mouseY));
            drawChipButton(
                    canvas,
                    DUAL_PICK[ch],
                    Component.literal(Integer.toString(ch + 1)),
                    false,
                    menu.channelSelectedIndex(ch) >= 0,
                    modal == Modal.NONE && DUAL_PICK[ch].contains(mouseX, mouseY));
            drawChipButton(
                    canvas,
                    DUAL_NEXT[ch],
                    Component.literal(">"),
                    false,
                    false,
                    modal == Modal.NONE && DUAL_NEXT[ch].contains(mouseX, mouseY));
        }
    }

    private static void drawPreviewFrame(
            PanelCanvas canvas, Rect rect, ChemicalReactionRecipe recipe, boolean locked) {
        canvas.fill(rect.x, rect.y, rect.x + rect.w, rect.y + rect.h, locked ? ACCENT : 0xff5a6674);
        canvas.fill(rect.x + 1, rect.y + 1, rect.x + rect.w - 1, rect.y + rect.h - 1, 0xff303845);
        if (recipe != null && recipe.itemOutputs().isEmpty() && !recipe.fluidOutputs().isEmpty()) {
            int fluidId = WorkshopPlatform.previewFluidId(recipe.fluidOutputs().get(0).fluidId());
            if (fluidId != 0) {
                canvas.fluid(fluidId, rect.x + 1, rect.y + 1, rect.w - 2, rect.h - 2);
            }
        }
    }

    private static void drawArrow(
            PanelCanvas canvas,
            Rect rect,
            boolean enabled,
            int progress,
            int duration,
            boolean hovered) {
        int border = hovered ? 0xffeef4f8 : enabled ? 0xff2b3440 : RED;
        canvas.fill(rect.x, rect.y, rect.x + rect.w, rect.y + rect.h, border);
        canvas.fill(
                rect.x + 1,
                rect.y + 1,
                rect.x + rect.w - 1,
                rect.y + rect.h - 1,
                enabled ? 0xff3b4552 : 0xff4c3236);
        int innerW = rect.w - 2;
        if (enabled && duration > 0 && progress > 0) {
            int filled =
                    Math.min(innerW, (int) Math.round(innerW * (progress / (double) duration)));
            if (filled > 0) {
                canvas.fill(
                        rect.x + 1,
                        rect.y + 1,
                        rect.x + 1 + filled,
                        rect.y + rect.h - 1,
                        ACCENT_BRIGHT);
            }
        }
        canvas.text(
                Component.literal(enabled ? "->" : "||"),
                rect.x + rect.w / 2,
                rect.y + (rect.h - 8) / 2,
                LIGHT,
                true);
    }

    private void paintRecipeModal(
            ChemicalPoolMenu menu, PanelCanvas canvas, int mouseX, int mouseY) {
        canvas.fittedText(
                Component.translatable("gui.mhera.chemical_pool.recipe_title", recipeChannel + 1),
                115,
                9,
                200,
                DARK);
        boolean isAuto = menu.channelSelectedIndex(recipeChannel) < 0;
        drawChipButton(
                canvas,
                REC_AUTO,
                Component.translatable("gui.mhera.chemical_pool.state_auto"),
                isAuto,
                false,
                REC_AUTO.contains(mouseX, mouseY));
        drawChipButton(
                canvas,
                REC_FILTER,
                Component.translatable(
                        availableOnly
                                ? "gui.mhera.chemical_pool.filter_avail"
                                : "gui.mhera.chemical_pool.filter_all"),
                availableOnly,
                false,
                REC_FILTER.contains(mouseX, mouseY));
        boolean chOn = menu.channelEnabled(recipeChannel);
        drawChipButton(
                canvas,
                REC_ENABLE,
                Component.translatable(
                        chOn
                                ? "gui.mhera.chemical_pool.state_running"
                                : "gui.mhera.chemical_pool.state_paused"),
                chOn,
                false,
                REC_ENABLE.contains(mouseX, mouseY));

        var list = filteredRecipes(menu);
        int maxPage = Math.max(0, (list.size() - 1) / REC_ROWS);
        if (recipePage > maxPage) recipePage = maxPage;
        drawChipButton(
                canvas,
                REC_PREV_PAGE,
                Component.literal("<"),
                false,
                false,
                recipePage > 0 && REC_PREV_PAGE.contains(mouseX, mouseY));
        canvas.text(Component.literal((recipePage + 1) + "/" + (maxPage + 1)), 206, 26, DARK, true);
        drawChipButton(
                canvas,
                REC_NEXT_PAGE,
                Component.literal(">"),
                false,
                false,
                recipePage < maxPage && REC_NEXT_PAGE.contains(mouseX, mouseY));

        int selectedIdx = menu.channelSelectedIndex(recipeChannel);
        int start = recipePage * REC_ROWS;
        if (list.isEmpty()) {
            canvas.fittedText(
                    Component.translatable("gui.mhera.chemical_pool.no_matching_recipes"),
                    125,
                    70,
                    210,
                    MUTED);
            return;
        }
        for (int row = 0; row < REC_ROWS && start + row < list.size(); row++) {
            var recipe = list.get(start + row);
            int globalIdx = ChemicalReactionRecipes.indexOf(recipe.id());
            var rowRect = new Rect(12, REC_ROW_Y + row * REC_ROW_H, 226, REC_ROW_H - 2);
            boolean selected = globalIdx == selectedIdx;
            boolean hovered = rowRect.contains(mouseX, mouseY);
            boolean avail = menu.inputsAvailableClient(recipe);
            int bg = selected ? 0xff285666 : hovered ? 0xff465564 : 0xff36404d;
            canvas.fill(
                    rowRect.x, rowRect.y, rowRect.x + rowRect.w, rowRect.y + rowRect.h, 0xff1e242c);
            canvas.fill(
                    rowRect.x + 1,
                    rowRect.y + 1,
                    rowRect.x + rowRect.w - 1,
                    rowRect.y + rowRect.h - 1,
                    bg);

            // Fluid preview if no item output
            if (recipe.itemOutputs().isEmpty() && !recipe.fluidOutputs().isEmpty()) {
                int fid = WorkshopPlatform.previewFluidId(recipe.fluidOutputs().get(0).fluidId());
                if (fid != 0) canvas.fluid(fid, rowRect.x + 2, rowRect.y + 1, 16, 16);
            }

            // Availability dot
            canvas.fill(
                    rowRect.x + rowRect.w - 9,
                    rowRect.y + 6,
                    rowRect.x + rowRect.w - 4,
                    rowRect.y + 11,
                    avail ? GREEN : 0xff67727f);

            canvas.fittedText(
                    recipeSummary(recipe), rowRect.x + 115, rowRect.y + 5, rowRect.w - 34, LIGHT);
        }
    }

    private void paintRoutingModal(
            ChemicalPoolMenu menu, PanelCanvas canvas, int mouseX, int mouseY) {
        canvas.fittedText(
                Component.translatable("gui.mhera.chemical_pool.routing_title"), 115, 9, 200, DARK);
        var routing = menu.routingView();
        var front = DeviceAccessMenu.accessFront(menu.accessData());

        // 6 relative face tabs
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
            drawChipButton(canvas, tab, label, active, custom, tab.contains(mouseX, mouseY));
        }

        // Control strip for selected face
        boolean autoOut = menu.isAutoOutputFace(routingFace);
        drawChipButton(
                canvas,
                ROUTE_AUTO_OUT,
                Component.translatable(
                        autoOut
                                ? "gui.mhera.chemical_pool.auto_out_on"
                                : "gui.mhera.chemical_pool.auto_out_off"),
                autoOut,
                false,
                ROUTE_AUTO_OUT.contains(mouseX, mouseY));
        drawChipButton(
                canvas,
                ROUTE_ADD_CARRIED,
                Component.translatable("gui.mhera.chemical_pool.add_held"),
                false,
                !menu.getCarried().isEmpty(),
                ROUTE_ADD_CARRIED.contains(mouseX, mouseY));
        drawChipButton(
                canvas,
                ROUTE_CLEAR_FLUID,
                Component.translatable("gui.mhera.chemical_pool.clear_fluid"),
                false,
                false,
                ROUTE_CLEAR_FLUID.contains(mouseX, mouseY));
        drawChipButton(
                canvas,
                ROUTE_CLEAR_ITEM,
                Component.translatable("gui.mhera.chemical_pool.clear_item"),
                false,
                false,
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
            canvas.fill(WL_X, FLUID_WL_Y, WL_X + 86, FLUID_WL_Y + 16, 0xff36404d);
            canvas.fittedText(
                    Component.translatable("gui.mhera.chemical_pool.allow_all"),
                    WL_X + 43,
                    FLUID_WL_Y + 4,
                    82,
                    LIGHT);
        } else {
            for (int i = 0; i < Math.min(6, fluidWl.size()); i++) {
                int x = WL_X + i * 14;
                canvas.fill(x, FLUID_WL_Y, x + 13, FLUID_WL_Y + 16, ACCENT_BRIGHT);
                int fid = WorkshopPlatform.previewFluidId(fluidWl.get(i));
                if (fid != 0) canvas.fluid(fid, x + 1, FLUID_WL_Y + 1, 11, 14);
            }
        }
        var candFluids = ChemicalPoolMenu.candidateFluids();
        int maxFPage = Math.max(0, (candFluids.size() - 1) / CAND_PER_PAGE);
        if (candFluidPage > maxFPage) candFluidPage = maxFPage;
        drawChipButton(
                canvas,
                CAND_FLUID_PREV,
                Component.literal("<"),
                false,
                false,
                candFluidPage > 0 && CAND_FLUID_PREV.contains(mouseX, mouseY));
        drawChipButton(
                canvas,
                CAND_FLUID_NEXT,
                Component.literal(">"),
                false,
                false,
                candFluidPage < maxFPage && CAND_FLUID_NEXT.contains(mouseX, mouseY));
        int fStart = candFluidPage * CAND_PER_PAGE;
        for (int i = 0; i < CAND_PER_PAGE && fStart + i < candFluids.size(); i++) {
            String fidStr = candFluids.get(fStart + i);
            boolean chosen = fluidWl.contains(fidStr);
            int x = CAND_X + i * 19;
            canvas.fill(x, FLUID_WL_Y, x + 18, FLUID_WL_Y + 16, chosen ? GREEN : 0xff2b3440);
            int fid = WorkshopPlatform.previewFluidId(fidStr);
            if (fid != 0) canvas.fluid(fid, x + 1, FLUID_WL_Y + 1, 16, 14);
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
            canvas.fill(WL_X, ITEM_WL_Y, WL_X + 86, ITEM_WL_Y + 16, 0xff36404d);
            canvas.fittedText(
                    Component.translatable("gui.mhera.chemical_pool.allow_all"),
                    WL_X + 43,
                    ITEM_WL_Y + 4,
                    82,
                    LIGHT);
        } else {
            for (int i = 0; i < Math.min(6, itemWl.size()); i++) {
                int x = WL_X + i * 14;
                canvas.fill(x, ITEM_WL_Y, x + 13, ITEM_WL_Y + 16, ACCENT_BRIGHT);
                canvas.fill(x + 1, ITEM_WL_Y + 1, x + 12, ITEM_WL_Y + 15, 0xff303845);
            }
        }
        var candItems = ChemicalPoolMenu.candidateItems();
        int maxIPage = Math.max(0, (candItems.size() - 1) / CAND_PER_PAGE);
        if (candItemPage > maxIPage) candItemPage = maxIPage;
        drawChipButton(
                canvas,
                CAND_ITEM_PREV,
                Component.literal("<"),
                false,
                false,
                candItemPage > 0 && CAND_ITEM_PREV.contains(mouseX, mouseY));
        drawChipButton(
                canvas,
                CAND_ITEM_NEXT,
                Component.literal(">"),
                false,
                false,
                candItemPage < maxIPage && CAND_ITEM_NEXT.contains(mouseX, mouseY));
        int iStart = candItemPage * CAND_PER_PAGE;
        for (int i = 0; i < CAND_PER_PAGE && iStart + i < candItems.size(); i++) {
            String iidStr = candItems.get(iStart + i);
            boolean chosen = itemWl.contains(iidStr);
            int x = CAND_X + i * 19;
            canvas.fill(x, ITEM_WL_Y, x + 18, ITEM_WL_Y + 16, chosen ? GREEN : 0xff2b3440);
            canvas.fill(x + 1, ITEM_WL_Y + 1, x + 17, ITEM_WL_Y + 15, 0xff38424f);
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
            if (new Rect(WL_X + i * 14, FLUID_WL_Y, 13, 16).contains(x, y)) {
                return List.of(
                        fluidDisplayName(fluidWl.get(i)),
                        Component.translatable("gui.mhera.chemical_pool.click_remove")
                                .withStyle(ChatFormatting.GRAY));
            }
        }
        var itemWl = routing.itemWhitelist(routingFace);
        for (int i = 0; i < Math.min(6, itemWl.size()); i++) {
            if (new Rect(WL_X + i * 14, ITEM_WL_Y, 13, 16).contains(x, y)) {
                return List.of(
                        itemDisplayName(itemWl.get(i)),
                        Component.translatable("gui.mhera.chemical_pool.click_remove")
                                .withStyle(ChatFormatting.GRAY));
            }
        }
        var candFluids = ChemicalPoolMenu.candidateFluids();
        int fStart = candFluidPage * CAND_PER_PAGE;
        for (int i = 0; i < CAND_PER_PAGE && fStart + i < candFluids.size(); i++) {
            if (new Rect(CAND_X + i * 19, FLUID_WL_Y, 18, 16).contains(x, y)) {
                return List.of(
                        fluidDisplayName(candFluids.get(fStart + i)),
                        Component.translatable("gui.mhera.chemical_pool.click_toggle")
                                .withStyle(ChatFormatting.GRAY));
            }
        }
        var candItems = ChemicalPoolMenu.candidateItems();
        int iStart = candItemPage * CAND_PER_PAGE;
        for (int i = 0; i < CAND_PER_PAGE && iStart + i < candItems.size(); i++) {
            if (new Rect(CAND_X + i * 19, ITEM_WL_Y, 18, 16).contains(x, y)) {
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
                                recipe.energyPerTick())
                        .withStyle(ChatFormatting.DARK_GRAY));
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
        var all = ChemicalReactionRecipes.all();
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
        // Resolve a clean human name for known tags if possible
        var candidates =
                List.of(
                        "minecraft:cobblestone",
                        "minecraft:sand",
                        "minecraft:gravel",
                        "minecraft:redstone",
                        "mhera:clay_dust",
                        "mhera:coal_dust",
                        "mhera:lapis_dust",
                        "mhera:sulfur_dust",
                        "mhera:stone_dust");
        for (String member : candidates) {
            if (WorkshopPlatform.knownTagMember(tag, member)) {
                return itemDisplayName(member).getString();
            }
        }
        return idOrTag;
    }

    private static void drawChipButton(
            PanelCanvas canvas,
            Rect rect,
            Component label,
            boolean active,
            boolean highlight,
            boolean hovered) {
        int border = active ? ACCENT_BRIGHT : highlight ? AMBER : hovered ? LIGHT : 0xff2b3440;
        int fill = active ? 0xff1e6073 : hovered ? 0xff546577 : 0xff3f4d5c;
        canvas.fill(rect.x, rect.y, rect.x + rect.w, rect.y + rect.h, border);
        canvas.fill(rect.x + 1, rect.y + 1, rect.x + rect.w - 1, rect.y + rect.h - 1, fill);
        canvas.fittedText(label, rect.x + rect.w / 2, rect.y + (rect.h - 8) / 2, rect.w - 4, LIGHT);
    }
}
