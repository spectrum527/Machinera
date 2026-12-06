package com.machinera.mhera.industrial;

import com.machinera.mhera.access.MachineAccess;
import com.machinera.mhera.content.ElectrolyzerFaceRouting;
import com.machinera.mhera.content.ElectrolyzerFaceRouting.Role;
import com.machinera.mhera.content.ThermalProcessRegistry;
import com.machinera.mhera.gui.PanelCanvas;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;

/**
 * Shared client GUI renderer, hit-tester, and tooltip provider for the industrial Electrolyzer
 * across all four loader targets, aligned with {@code guielectrolyzer.png} (250x210).
 */
final class ElectrolyzerPanel {
    private static final String ATLAS = "guielectrolyzer";

    // Brushed-steel Machinera panel palette (aligned with ChemicalPoolPanel / common.png)
    private static final int DARK = 0xff323b48;
    private static final int LCD_ACTIVE = 0xff8de6ee;
    private static final int LCD_STANDBY = 0xff6b8a99;
    private static final int COLOR_INPUT = 0xff38bdf8;
    private static final int COLOR_PROD_1 = 0xff3ce88a;
    private static final int COLOR_PROD_2 = 0xffe8b236;
    private static final int COLOR_PROD_3 = 0xffc084fc;
    private static final int COLOR_ANY_OUT = 0xffe2e8f0;
    private static final int COLOR_NONE = 0xff3e4754;
    private static final int PUSH_DOT_OUTER = 0xff22d3ee;
    private static final int PUSH_DOT_CORE = 0xffa5f3fc;

    private static final Rect ENERGY_BOLT = new Rect(11, 25, 14, 14);
    private static final Rect ENERGY_BAR = new Rect(15, 44, 6, 21);
    private static final Rect ENERGY_HIT = new Rect(10, 24, 16, 44);

    // 4 vertical fluid tanks: Input + Product 1..3 (16x48 outer frame, 12x44 glass interior)
    private static final Rect[] TANKS = {
        new Rect(36, 24, 16, 48),
        new Rect(142, 24, 16, 48),
        new Rect(166, 24, 16, 48),
        new Rect(190, 24, 16, 48)
    };
    private static final int[] TANK_COLORS = {
        COLOR_INPUT, COLOR_PROD_1, COLOR_PROD_2, COLOR_PROD_3
    };
    private static final ChatFormatting[] TANK_STYLES = {
        ChatFormatting.AQUA, ChatFormatting.GREEN, ChatFormatting.GOLD, ChatFormatting.LIGHT_PURPLE
    };
    private static final String[] TANK_TITLE_KEYS = {
        "gui.mhera.electrolyzer.tank.input",
        "gui.mhera.electrolyzer.tank.product_1",
        "gui.mhera.electrolyzer.tank.product_2",
        "gui.mhera.electrolyzer.tank.product_3"
    };

    // Central upper reaction viewport (58, 24, 78x30) & progress arrow (86, 28, 22x15)
    private static final Rect REACT_VIEW = new Rect(58, 24, 78, 30);
    private static final Rect REACT_ARROW = new Rect(86, 28, 22, 15);

    // Central lower 6-face routing unfolded cube (indexed by ElectrolyzerFaceRouting 0..5)
    private static final Rect[] FACE_BUTTONS = {
        new Rect(78, 63, 16, 14), // 0 = UP
        new Rect(78, 95, 16, 14), // 1 = DOWN
        new Rect(61, 79, 16, 14), // 2 = LEFT
        new Rect(95, 79, 16, 14), // 3 = RIGHT
        new Rect(78, 79, 16, 14), // 4 = FRONT
        new Rect(95, 95, 16, 14) // 5 = BACK
    };
    private static final Rect RESET_BUTTON = new Rect(116, 95, 16, 14);
    private static final Rect LEGEND_BOX = new Rect(116, 63, 16, 28);

    private static final String[] FACE_KEYS = {"up", "down", "left", "right", "front", "back"};

    // 3x5 bitmap font glyphs for the compact color legend (I, 1, 2, 3)
    private static final int[][] MINI_GLYPHS = {
        // I
        {0b111, 0b010, 0b010, 0b010, 0b111},
        // 1
        {0b010, 0b110, 0b010, 0b010, 0b111},
        // 2
        {0b111, 0b001, 0b111, 0b100, 0b111},
        // 3
        {0b111, 0b001, 0b111, 0b001, 0b111}
    };

    private ElectrolyzerPanel() {}

    record Rect(int x, int y, int w, int h) {
        boolean contains(int px, int py) {
            return px >= x && py >= y && px < x + w && py < y + h;
        }
    }

    static void background(WorkshopMenu menu, PanelCanvas canvas, int mouseX, int mouseY) {
        var layout = menu.layout();
        canvas.background(ATLAS, layout.width, layout.height);

        drawPowerColumn(menu, canvas);

        var recipe = currentRecipe(menu);
        for (int i = 0; i < TANKS.length; i++) {
            boolean unusedThird =
                    i == 3 && recipe != null && !recipe.hasTertiary() && menu.tank(3).amount() == 0;
            drawTank(
                    canvas,
                    TANKS[i],
                    TANK_COLORS[i],
                    menu.tank(i),
                    menu.tankFluid(i),
                    unusedThird,
                    TANKS[i].contains(mouseX, mouseY));
        }

        drawReactionViewport(menu, canvas, recipe);
        drawRoutingDeck(menu, canvas, mouseX, mouseY);

        var info = infoRect(layout);
        canvas.blit("infobutton", info.x, info.y, 0, 0, info.w, info.h);
    }

    static boolean handleClick(
            WorkshopMenu menu,
            int x,
            int y,
            int mouseButton,
            boolean shiftDown,
            IntConsumer sendButton) {
        for (int i = 0; i < TANKS.length; i++) {
            if (TANKS[i].contains(x, y)) {
                if (shiftDown && mouseButton == 1) {
                    sendButton.accept(WorkshopMenu.BTN_ELEC_TANK_DUMP_BASE + i);
                    return true;
                }
                if (mouseButton == 0) {
                    sendButton.accept(WorkshopMenu.BTN_ELEC_TANK_INTERACT_BASE + i);
                    return true;
                }
                return false;
            }
        }
        for (int face = 0; face < FACE_BUTTONS.length; face++) {
            if (FACE_BUTTONS[face].contains(x, y)) {
                if (shiftDown && (mouseButton == 0 || mouseButton == 1)) {
                    sendButton.accept(WorkshopMenu.BTN_ELEC_PUSH_TOGGLE_BASE + face);
                    return true;
                }
                if (mouseButton == 1) {
                    sendButton.accept(WorkshopMenu.BTN_ELEC_ROLE_PREV_BASE + face);
                    return true;
                }
                if (mouseButton == 0) {
                    sendButton.accept(WorkshopMenu.BTN_ELEC_ROLE_NEXT_BASE + face);
                    return true;
                }
                return false;
            }
        }
        if (RESET_BUTTON.contains(x, y) && mouseButton == 0) {
            sendButton.accept(WorkshopMenu.BTN_ELEC_RESET_ROUTING);
            return true;
        }
        return false;
    }

    static List<Component> tooltip(
            WorkshopMenu menu, int x, int y, int hoveredSlot, boolean hasSlotItem) {
        var layout = menu.layout();
        if (infoRect(layout).contains(x, y)) {
            return infoTooltip(menu);
        }
        if (ENERGY_HIT.contains(x, y)) {
            return List.of(
                    Component.translatable(
                            "gui.mhera.workshop.energy", menu.energy(), menu.capacity()));
        }
        var recipe = currentRecipe(menu);
        for (int i = 0; i < TANKS.length; i++) {
            if (TANKS[i].contains(x, y)) {
                return tankTooltip(menu, i, recipe);
            }
        }
        if (REACT_VIEW.contains(x, y)) {
            return reactionTooltip(menu, recipe);
        }
        var routing = menu.electrolyzerRouting();
        for (int face = 0; face < FACE_BUTTONS.length; face++) {
            if (FACE_BUTTONS[face].contains(x, y)) {
                return faceTooltip(menu, routing, face);
            }
        }
        if (RESET_BUTTON.contains(x, y)) {
            return List.of(
                    Component.translatable("gui.mhera.electrolyzer.reset"),
                    Component.translatable("gui.mhera.electrolyzer.reset_hint")
                            .withStyle(ChatFormatting.GRAY));
        }
        if (LEGEND_BOX.contains(x, y)) {
            return legendTooltip();
        }
        if (!hasSlotItem && hoveredSlot >= 0 && hoveredSlot < WorkshopInventory.SIZE) {
            return List.of(menu.slotLabel(hoveredSlot));
        }
        return List.of();
    }

    private static Rect infoRect(WorkshopLayout layout) {
        return new Rect(layout.width + 4, 4, 10, 10);
    }

    private static void drawPowerColumn(WorkshopMenu menu, PanelCanvas canvas) {
        int cap = Math.max(1, menu.capacity());
        int energy = Math.max(0, menu.energy());
        if (energy <= 0) {
            return;
        }
        double ratio = Math.min(1.0, energy / (double) cap);
        int boltH = Math.max(1, (int) Math.round(ENERGY_BOLT.h * ratio));
        int boltDy = ENERGY_BOLT.h - boltH;
        canvas.blit(
                ATLAS,
                ENERGY_BOLT.x,
                ENERGY_BOLT.y + boltDy,
                16,
                210 + boltDy,
                ENERGY_BOLT.w,
                boltH);

        int barH = Math.max(1, (int) Math.round(ENERGY_BAR.h * ratio));
        int barDy = ENERGY_BAR.h - barH;
        canvas.blit(ATLAS, ENERGY_BAR.x, ENERGY_BAR.y + barDy, 32, 210 + barDy, ENERGY_BAR.w, barH);
    }

    private static void drawTank(
            PanelCanvas canvas,
            Rect rect,
            int accentColor,
            WorkshopMenu.TankReadout tank,
            int fluidId,
            boolean unusedShutter,
            boolean hovered) {
        // Top accent LED strip aligned above tank header
        int ledColor = unusedShutter ? COLOR_NONE : accentColor;
        canvas.fill(rect.x + 2, rect.y - 3, rect.x + rect.w - 2, rect.y - 1, ledColor);

        if (unusedShutter) {
            canvas.blit(ATLAS, rect.x + 1, rect.y + 1, 68, 210, 14, 46);
            return;
        }

        int innerX = rect.x + 2;
        int innerY = rect.y + 2;
        int innerW = 12;
        int innerH = 44;
        if (fluidId != 0 && tank.amount() > 0 && tank.maximum() > 0) {
            int filled =
                    Math.max(
                            1,
                            Math.min(
                                    innerH,
                                    (int)
                                            Math.round(
                                                    innerH
                                                            * (tank.amount()
                                                                    / (double) tank.maximum()))));
            canvas.fluid(fluidId, innerX, innerY + innerH - filled, innerW, filled);
        }
        // Green glass graduation ticks always overlaid on top of the fluid column
        canvas.blit(ATLAS, innerX, innerY, 0, 210, innerW, innerH);
        if (hovered) {
            canvas.fill(innerX, innerY, innerX + innerW, innerY + 1, 0x70ffffff);
            canvas.fill(innerX, innerY + innerH - 1, innerX + innerW, innerY + innerH, 0x50ffffff);
            canvas.fill(innerX, innerY, innerX + 1, innerY + innerH, 0x60ffffff);
            canvas.fill(innerX + innerW - 1, innerY, innerX + innerW, innerY + innerH, 0x60ffffff);
        }
    }

    private static void drawReactionViewport(
            WorkshopMenu menu,
            PanelCanvas canvas,
            ThermalProcessRegistry.ElectrolyzerRecipe recipe) {
        int duration = menu.duration();
        int progress = menu.progress();
        if (duration > 0 && progress > 0) {
            int filledW =
                    Math.max(
                            1,
                            Math.min(
                                    REACT_ARROW.w,
                                    (int)
                                            Math.round(
                                                    REACT_ARROW.w
                                                            * (Math.min(progress, duration)
                                                                    / (double) duration))));
            canvas.blit(ATLAS, REACT_ARROW.x, REACT_ARROW.y, 42, 210, filledW, REACT_ARROW.h);
        }
        Component statusText;
        int ink;
        if (recipe != null) {
            statusText =
                    Component.translatable(
                            "gui.mhera.electrolyzer.status.ratio", formatRatio(recipe));
            ink = menu.active() ? LCD_ACTIVE : 0xffbfe6ec;
        } else {
            statusText = Component.translatable("gui.mhera.electrolyzer.status.idle");
            ink = LCD_STANDBY;
        }
        canvas.fittedText(
                statusText,
                REACT_VIEW.x + REACT_VIEW.w / 2,
                REACT_VIEW.y + 20,
                REACT_VIEW.w - 6,
                ink);
    }

    private static void drawRoutingDeck(
            WorkshopMenu menu, PanelCanvas canvas, int mouseX, int mouseY) {
        var routing = menu.electrolyzerRouting();
        for (int face = 0; face < FACE_BUTTONS.length; face++) {
            var rect = FACE_BUTTONS[face];
            var role = routing.role(face);
            boolean autoPush = routing.isAutoPush(face);
            boolean hovered = rect.contains(mouseX, mouseY);
            drawFaceButton(canvas, rect, face, role, autoPush, hovered);
        }
        drawResetButton(canvas, routing.isDefault(), RESET_BUTTON.contains(mouseX, mouseY));
        drawLegend(canvas);
    }

    private static void drawFaceButton(
            PanelCanvas canvas, Rect rect, int face, Role role, boolean autoPush, boolean hovered) {
        int x0 = rect.x;
        int y0 = rect.y;
        int x1 = rect.x + rect.w;
        int y1 = rect.y + rect.h;
        int roleColor = roleColor(role);
        boolean disabled = role == Role.NONE;

        // Crisp 1px chassis border (brightens slightly on hover)
        canvas.fill(x0, y0, x1, y1, hovered ? 0xffdce4ec : 0xff181d24);
        if (disabled) {
            // Recessed slate button when port is disabled
            canvas.fill(x0 + 1, y0 + 1, x1 - 1, y1 - 1, hovered ? 0xff3b4452 : 0xff2b333e);
            canvas.fill(x0 + 1, y0 + 1, x1 - 1, y0 + 2, 0xff20262f);
            canvas.fill(x0 + 1, y0 + 1, x0 + 2, y1 - 1, 0xff20262f);
            canvas.fill(x0 + 1, y1 - 2, x1 - 1, y1 - 1, 0xff495363);
            canvas.fill(x1 - 2, y0 + 1, x1 - 1, y1 - 1, 0xff495363);
        } else {
            // Raised brushed-steel bevel button (matching ChemicalPoolPanel.drawBevelFrame)
            int faceCol = hovered ? 0xffbecad6 : 0xffa6b3c0;
            int hi = hovered ? 0xffeef4fa : 0xffdce4ec;
            int sh = hovered ? 0xff6b7a8c : 0xff5a6675;
            canvas.fill(x0 + 1, y0 + 1, x1 - 1, y1 - 1, faceCol);
            canvas.fill(x0 + 1, y0 + 1, x1 - 1, y0 + 2, hi);
            canvas.fill(x0 + 1, y0 + 1, x0 + 2, y1 - 1, hi);
            canvas.fill(x0 + 1, y1 - 2, x1 - 1, y1 - 1, sh);
            canvas.fill(x1 - 2, y0 + 1, x1 - 1, y1 - 1, sh);
            // Role color top stripe (2px high)
            canvas.fill(x0 + 1, y0 + 1, x1 - 1, y0 + 3, roleColor);
        }

        // Auto-push cyan LED dot in bottom-right corner
        if (autoPush) {
            canvas.fill(x1 - 4, y1 - 4, x1 - 1, y1 - 1, PUSH_DOT_OUTER);
            canvas.fill(x1 - 3, y1 - 3, x1 - 2, y1 - 2, PUSH_DOT_CORE);
        }

        // Centered short face label
        canvas.fittedText(
                Component.translatable("gui.mhera.electrolyzer.face.short." + FACE_KEYS[face]),
                x0 + rect.w / 2,
                y0 + 4,
                rect.w - 4,
                disabled ? 0xff8c97a6 : DARK);
    }

    private static void drawResetButton(PanelCanvas canvas, boolean isDefault, boolean hovered) {
        int x0 = RESET_BUTTON.x;
        int y0 = RESET_BUTTON.y;
        int x1 = x0 + RESET_BUTTON.w;
        int y1 = y0 + RESET_BUTTON.h;
        canvas.fill(x0, y0, x1, y1, hovered ? 0xffdce4ec : 0xff181d24);
        int faceCol = hovered ? 0xffbecad6 : isDefault ? 0xff8f9aa6 : 0xffa6b3c0;
        int hi = hovered ? 0xffeef4fa : 0xffdce4ec;
        int sh = hovered ? 0xff6b7a8c : 0xff5a6675;
        canvas.fill(x0 + 1, y0 + 1, x1 - 1, y1 - 1, faceCol);
        canvas.fill(x0 + 1, y0 + 1, x1 - 1, y0 + 2, hi);
        canvas.fill(x0 + 1, y0 + 1, x0 + 2, y1 - 1, hi);
        canvas.fill(x0 + 1, y1 - 2, x1 - 1, y1 - 1, sh);
        canvas.fill(x1 - 2, y0 + 1, x1 - 1, y1 - 1, sh);
        canvas.fittedText(
                Component.translatable("gui.mhera.electrolyzer.reset_short"),
                x0 + RESET_BUTTON.w / 2,
                y0 + 3,
                RESET_BUTTON.w - 4,
                isDefault ? 0xff4e5b6b : DARK);
    }

    private static void drawLegend(PanelCanvas canvas) {
        int x0 = LEGEND_BOX.x;
        int y0 = LEGEND_BOX.y;
        int x1 = x0 + LEGEND_BOX.w;
        int y1 = y0 + LEGEND_BOX.h;
        // Recessed dark legend plate
        canvas.fill(x0, y0, x1, y1, 0xff181d24);
        canvas.fill(x0 + 1, y0 + 1, x1 - 1, y1 - 1, 0xff16202a);
        canvas.fill(x0 + 1, y0 + 1, x1 - 1, y0 + 2, 0xff283544);
        canvas.fill(x0 + 1, y0 + 1, x0 + 2, y1 - 1, 0xff283544);

        // 4 color dots + crisp 3x5 pixel glyphs: IN, 1, 2, 3
        for (int row = 0; row < 4; row++) {
            int rowY = y0 + 2 + row * 6;
            canvas.fill(x0 + 3, rowY + 1, x0 + 7, rowY + 5, TANK_COLORS[row]);
            drawMiniGlyph(canvas, MINI_GLYPHS[row], x0 + 10, rowY, 0xffd8e4ee);
        }
    }

    private static void drawMiniGlyph(PanelCanvas canvas, int[] bitmap, int x, int y, int argb) {
        for (int r = 0; r < bitmap.length; r++) {
            int bits = bitmap[r];
            for (int c = 0; c < 3; c++) {
                if (((bits >>> (2 - c)) & 1) != 0) {
                    canvas.fill(x + c, y + r, x + c + 1, y + r + 1, argb);
                }
            }
        }
    }

    private static List<Component> infoTooltip(WorkshopMenu menu) {
        var lines = new ArrayList<Component>();
        lines.add(menu.job());
        if (menu.duration() > 0) {
            lines.add(
                    Component.translatable(
                            "gui.mhera.workshop.progress", menu.progress(), menu.duration()));
        }
        if (menu.capacity() > 0) {
            lines.add(
                    Component.translatable(
                            "gui.mhera.workshop.energy", menu.energy(), menu.capacity()));
        }
        for (int i = 0; i < TANKS.length; i++) {
            var tank = menu.tank(i);
            if (tank.maximum() > 0) {
                lines.add(
                        Component.translatable(
                                "gui.mhera.workshop.detail_tank",
                                Component.translatable(TANK_TITLE_KEYS[i]),
                                tank.liquid(),
                                tank.amount(),
                                tank.maximum()));
            }
        }
        return lines;
    }

    private static List<Component> tankTooltip(
            WorkshopMenu menu, int index, ThermalProcessRegistry.ElectrolyzerRecipe recipe) {
        var lines = new ArrayList<Component>();
        var tank = menu.tank(index);
        lines.add(Component.translatable(TANK_TITLE_KEYS[index]).withStyle(TANK_STYLES[index]));
        lines.add(
                Component.translatable(
                        "gui.mhera.electrolyzer.fluid_line",
                        tank.liquid(),
                        tank.amount(),
                        tank.maximum()));
        if (index >= 1 && recipe != null) {
            int prodSlot = index - 1;
            String expectedId = recipe.outputFluid(prodSlot);
            int expectedMb = recipe.outputMb(prodSlot);
            if (expectedId.isEmpty() || expectedMb <= 0) {
                if (tank.amount() == 0) {
                    lines.add(
                            Component.translatable("gui.mhera.electrolyzer.tank.unused")
                                    .withStyle(ChatFormatting.DARK_GRAY));
                }
            } else {
                lines.add(
                        Component.translatable(
                                        "gui.mhera.electrolyzer.tank.expected",
                                        fluidName(expectedId),
                                        expectedMb)
                                .withStyle(ChatFormatting.GRAY));
            }
        }
        lines.add(
                Component.translatable("gui.mhera.electrolyzer.tank.hint")
                        .withStyle(ChatFormatting.GRAY));
        return lines;
    }

    private static List<Component> reactionTooltip(
            WorkshopMenu menu, ThermalProcessRegistry.ElectrolyzerRecipe recipe) {
        var lines = new ArrayList<Component>();
        lines.add(menu.job());
        if (menu.duration() > 0) {
            lines.add(
                    Component.translatable(
                            "gui.mhera.workshop.progress", menu.progress(), menu.duration()));
        }
        if (recipe != null) {
            var outputs = new ArrayList<String>(3);
            for (int slot = 0; slot < ElectrolyzerFaceRouting.PRODUCT_SLOT_COUNT; slot++) {
                String outId = recipe.outputFluid(slot);
                int outMb = recipe.outputMb(slot);
                if (!outId.isEmpty() && outMb > 0) {
                    outputs.add(fluidName(outId).getString() + " " + outMb + "mB");
                }
            }
            lines.add(
                    Component.translatable(
                                    "gui.mhera.electrolyzer.status.recipe",
                                    fluidName(recipe.inputFluid()),
                                    recipe.inputMb(),
                                    String.join(" + ", outputs))
                            .withStyle(ChatFormatting.AQUA));
            int eu =
                    recipe.energyPerTick() > 0
                            ? recipe.energyPerTick()
                            : WorkshopKind.ELECTROLYZER.workingEu;
            int dur =
                    recipe.durationTicks() > 0
                            ? recipe.durationTicks()
                            : WorkshopKind.ELECTROLYZER.duration;
            lines.add(
                    Component.translatable("gui.mhera.electrolyzer.status.power", eu, dur)
                            .withStyle(ChatFormatting.GRAY));
        } else {
            lines.add(
                    Component.translatable("gui.mhera.electrolyzer.status.idle_hint")
                            .withStyle(ChatFormatting.GRAY));
        }
        return lines;
    }

    private static List<Component> faceTooltip(
            WorkshopMenu menu, ElectrolyzerFaceRouting routing, int face) {
        var lines = new ArrayList<Component>();
        Direction worldSide = MachineAccess.worldSide(menu.facing(), face);
        lines.add(
                Component.translatable(
                                "gui.mhera.access.face",
                                Component.translatable(
                                        "gui.mhera.access.relative." + FACE_KEYS[face]),
                                Component.translatable(
                                        "gui.mhera.access.world." + worldSide.getSerializedName()))
                        .withStyle(ChatFormatting.WHITE));

        var role = routing.role(face);
        lines.add(
                Component.translatable(
                                "gui.mhera.electrolyzer.role_line",
                                Component.translatable(roleKey(role)))
                        .withStyle(roleStyle(role)));

        int tankIdx =
                switch (role) {
                    case INPUT -> 0;
                    case PRODUCT_1 -> 1;
                    case PRODUCT_2 -> 2;
                    case PRODUCT_3 -> 3;
                    default -> -1;
                };
        if (tankIdx >= 0) {
            var tank = menu.tank(tankIdx);
            lines.add(
                    Component.translatable(
                                    "gui.mhera.electrolyzer.fluid_line",
                                    tank.liquid(),
                                    tank.amount(),
                                    tank.maximum())
                            .withStyle(ChatFormatting.GRAY));
        } else if (role == Role.ANY_OUTPUT) {
            for (int t = 1; t <= 3; t++) {
                var tank = menu.tank(t);
                if (tank.amount() > 0) {
                    lines.add(
                            Component.translatable(
                                            "gui.mhera.electrolyzer.fluid_line",
                                            tank.liquid(),
                                            tank.amount(),
                                            tank.maximum())
                                    .withStyle(ChatFormatting.GRAY));
                }
            }
        }

        if (role.allowsOutput()) {
            boolean push = routing.isAutoPush(face);
            lines.add(
                    Component.translatable(
                                    push
                                            ? "gui.mhera.electrolyzer.autopush.on"
                                            : "gui.mhera.electrolyzer.autopush.off")
                            .withStyle(push ? ChatFormatting.AQUA : ChatFormatting.DARK_GRAY));
        }

        lines.add(
                Component.translatable("gui.mhera.electrolyzer.face.hint_cycle")
                        .withStyle(ChatFormatting.GRAY));
        if (role.allowsOutput()) {
            lines.add(
                    Component.translatable("gui.mhera.electrolyzer.face.hint_push")
                            .withStyle(ChatFormatting.GRAY));
        }
        return lines;
    }

    private static List<Component> legendTooltip() {
        return List.of(
                Component.translatable("gui.mhera.electrolyzer.legend.title")
                        .withStyle(ChatFormatting.WHITE),
                Component.translatable("gui.mhera.electrolyzer.role.input")
                        .withStyle(ChatFormatting.AQUA),
                Component.translatable("gui.mhera.electrolyzer.role.product_1")
                        .withStyle(ChatFormatting.GREEN),
                Component.translatable("gui.mhera.electrolyzer.role.product_2")
                        .withStyle(ChatFormatting.GOLD),
                Component.translatable("gui.mhera.electrolyzer.role.product_3")
                        .withStyle(ChatFormatting.LIGHT_PURPLE),
                Component.translatable("gui.mhera.electrolyzer.role.any_output")
                        .withStyle(ChatFormatting.WHITE),
                Component.translatable("gui.mhera.electrolyzer.role.none")
                        .withStyle(ChatFormatting.DARK_GRAY));
    }

    private static ThermalProcessRegistry.ElectrolyzerRecipe currentRecipe(WorkshopMenu menu) {
        int inFluidRegId = menu.tankFluid(0);
        if (inFluidRegId == 0 || menu.tank(0).amount() <= 0) {
            return null;
        }
        String fluidId = ChemicalPoolPlatform.fluidIdByRegistry(inFluidRegId);
        if (fluidId.isEmpty()) {
            return null;
        }
        return ThermalProcessRegistry.findElectrolyzer(
                fluidId, tag -> WorkshopPlatform.fluidTagged(fluidId, tag));
    }

    private static String formatRatio(ThermalProcessRegistry.ElectrolyzerRecipe recipe) {
        int a = recipe.primaryMb();
        int b = recipe.hasSecondary() ? recipe.secondaryMb() : 0;
        int c = recipe.hasTertiary() ? recipe.tertiaryMb() : 0;
        if (b <= 0 && c <= 0) {
            return a + " mB";
        }
        if (c <= 0) {
            int g = gcd(a, b);
            return (a / g) + ":" + (b / g);
        }
        int g = gcd(gcd(a, b), c);
        return (a / g) + ":" + (b / g) + ":" + (c / g);
    }

    private static int gcd(int a, int b) {
        int x = Math.abs(a);
        int y = Math.abs(b);
        while (y != 0) {
            int t = x % y;
            x = y;
            y = t;
        }
        return Math.max(1, x);
    }

    private static Component fluidName(String fluidId) {
        int id = WorkshopPlatform.previewFluidId(fluidId);
        return id != 0 ? WorkshopPlatform.previewFluid(id) : Component.literal(fluidId);
    }

    private static int roleColor(Role role) {
        return switch (role) {
            case INPUT -> COLOR_INPUT;
            case PRODUCT_1 -> COLOR_PROD_1;
            case PRODUCT_2 -> COLOR_PROD_2;
            case PRODUCT_3 -> COLOR_PROD_3;
            case ANY_OUTPUT -> COLOR_ANY_OUT;
            case NONE -> COLOR_NONE;
        };
    }

    private static ChatFormatting roleStyle(Role role) {
        return switch (role) {
            case INPUT -> ChatFormatting.AQUA;
            case PRODUCT_1 -> ChatFormatting.GREEN;
            case PRODUCT_2 -> ChatFormatting.GOLD;
            case PRODUCT_3 -> ChatFormatting.LIGHT_PURPLE;
            case ANY_OUTPUT -> ChatFormatting.WHITE;
            case NONE -> ChatFormatting.DARK_GRAY;
        };
    }

    private static String roleKey(Role role) {
        return switch (role) {
            case INPUT -> "gui.mhera.electrolyzer.role.input";
            case PRODUCT_1 -> "gui.mhera.electrolyzer.role.product_1";
            case PRODUCT_2 -> "gui.mhera.electrolyzer.role.product_2";
            case PRODUCT_3 -> "gui.mhera.electrolyzer.role.product_3";
            case ANY_OUTPUT -> "gui.mhera.electrolyzer.role.any_output";
            case NONE -> "gui.mhera.electrolyzer.role.none";
        };
    }
}
