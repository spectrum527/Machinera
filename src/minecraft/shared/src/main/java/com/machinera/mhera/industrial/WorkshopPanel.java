package com.machinera.mhera.industrial;

import com.machinera.mhera.content.ElectricHeaterPhysics;
import com.machinera.mhera.content.FluidSpreaderLogic;
import com.machinera.mhera.content.StirlingPhysics;
import com.machinera.mhera.gui.PanelCanvas;
import com.machinera.mhera.industrial.WorkshopLayout.Area;
import com.machinera.mhera.industrial.WorkshopLayout.Meter;
import com.machinera.mhera.industrial.WorkshopLayout.Readout;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.BiFunction;
import java.util.function.IntConsumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

final class WorkshopPanel {
    private static final int DARK = 0xff323b48;
    private static final int LCD = 0xff8de6ee;
    private static final int BUTTON_BORDER = 0xff373b42;
    private static final int BUTTON_HIGHLIGHT = 0xffdce2ea;
    private static final int BUTTON_SHADOW = 0xff6a727e;
    private static final int BUTTON_FACE = 0xffa6aeb9;
    private static final Area CANNER_MODE_ICON = new Area(63, 84, 50, 14);

    private WorkshopPanel() {}

    static void background(WorkshopMenu menu, PanelCanvas canvas) {
        background(menu, canvas, -10000, -10000);
    }

    static void background(WorkshopMenu menu, PanelCanvas canvas, int mouseX, int mouseY) {
        if (menu.isElectrolyzer()) {
            ElectrolyzerPanel.background(menu, canvas, mouseX, mouseY);
            return;
        }
        var layout = menu.layout();
        if (layout.atlas.equals("common")) {
            canvas.frame(0, 0, layout.width, layout.height);
            if (layout.player != null) {
                canvas.inventory(layout.player.x(), layout.player.rows(), layout.player.hotbar());
            }
            if (layout.frames.isEmpty()) {
                for (var slot : layout.slots.keySet()) {
                    if (menu.slots.get(slot).isActive()) {
                        var at = layout.slot(slot);
                        canvas.slot(at.x(), at.y());
                    }
                }
            }
        } else {
            canvas.background(layout.atlas, layout.width, layout.height);
        }
        if (menu.device().equals("uu_scanner")) {
            drawScannerRing(canvas, layout.slot(0));
        }
        for (int index : layout.frames) {
            var at = layout.slot(index);
            canvas.slot(at.x(), at.y());
        }
        for (var picture : layout.pictures) {
            var area = picture.area();
            int v = picture.uv().y();
            // Idle parts are painted on the panel. Moving frames run down the atlas.
            if (picture.kineticFrames() > 0) {
                if (menu.motion() <= 0) continue;
                long frameNanos = menu.motion() >= 400 ? 60_000_000L : 120_000_000L;
                int frame = Math.floorMod(System.nanoTime() / frameNanos, picture.kineticFrames());
                v += frame * area.height();
            }
            canvas.blit(
                    picture.atlas(),
                    area.x(),
                    area.y(),
                    picture.uv().x(),
                    v,
                    area.width(),
                    area.height(),
                    picture.textureWidth(),
                    picture.textureHeight());
        }
        for (var meter : layout.meters) {
            meter(menu, canvas, meter);
        }
        for (var control : layout.controls) {
            var area = control.area();
            if (control.icon().equals("heater_current") || control.icon().equals("spreader_mode")) {
                drawBeveledButton(canvas, area.x(), area.y(), area.width(), area.height());
            } else if (control.icon().equals("former")
                    || control.icon().equals("replication")
                    || control.icon().equals("cycle_mode")) {
                boolean selected =
                        control.icon().equals("replication") && control.action() == menu.mode() + 1;
                boolean hovered = area.contains(mouseX, mouseY);
                if (hovered || selected) {
                    int color = hovered ? 0xffbcf8ff : 0xffcf96ff;
                    drawHighlightFrame(
                            canvas,
                            area.x(),
                            area.y(),
                            area.x() + area.width(),
                            area.y() + area.height(),
                            color,
                            color);
                }
            }
        }
        if (menu.device().equals("canner")) {
            var mode = CANNER_MODE_ICON;
            canvas.blit(
                    "guicanner",
                    mode.x(),
                    mode.y(),
                    176,
                    18 + 14 * menu.mode(),
                    mode.width(),
                    mode.height());
            drawCannerHover(layout, canvas, mouseX, mouseY);
        }
        var info = info(layout);
        canvas.blit("infobutton", info.x(), info.y(), 0, 0, 10, 10);
    }

    private static void drawScannerRing(PanelCanvas canvas, WorkshopLayout.Point slot) {
        // Replace the off-center ring with matching brushed steel from the same atlas.
        for (int x = 32; x < 80; x += 16) {
            canvas.blit("guiscanner", x, 21, 80, 21, 16, 39);
        }
        // Input and recorded pattern share this well. Center the eight sensors on it.
        int cx = slot.x() + 8;
        int cy = slot.y() + 8;
        int wire = 0xff6b7786;
        for (int side = -1; side <= 1; side += 2) {
            int x = cx + side * 22;
            int y = cy + side * 17;
            canvas.fill(cx - 9, y, cx + 10, y + 1, wire);
            canvas.fill(x, cy - 4, x + 1, cy + 5, wire);
            for (int corner = -1; corner <= 1; corner += 2) {
                for (int step = 3; step <= 7; step++) {
                    int px = x - side * step;
                    int py = cy + corner * (7 + step);
                    canvas.fill(px, py, px + 1, py + 1, wire);
                }
                canvas.blit("guiscanner", x - 2, cy + corner * 7 - 2, 45, 21, 5, 5);
                canvas.blit("guiscanner", cx + corner * 12 - 2, y - 2, 45, 21, 5, 5);
            }
        }
        canvas.blit("common", slot.x() - 5, slot.y() - 5, 99, 35, 26, 26);
    }

    static boolean mouseClicked(
            WorkshopMenu menu,
            int x,
            int y,
            int button,
            boolean shiftDown,
            IntConsumer sendButton) {
        if (menu.isElectrolyzer()) {
            return ElectrolyzerPanel.handleClick(menu, x, y, button, shiftDown, sendButton);
        }
        if (menu.device().equals("fluid_spreader")) {
            for (var meter : menu.layout().meters) {
                if (meter.value() == Readout.INLET && meter.area().contains(x, y)) {
                    if (button == 1 && shiftDown) {
                        sendButton.accept(WorkshopMenu.BTN_SPREADER_TANK_DUMP);
                        return true;
                    }
                    if (button == 0) {
                        sendButton.accept(WorkshopMenu.BTN_SPREADER_TANK_INTERACT);
                        return true;
                    }
                }
            }
        }
        if (menu.device().equals("fluid_recycler")) {
            for (var meter : menu.layout().meters) {
                if (meter.value() == Readout.INLET && meter.area().contains(x, y)) {
                    if (button == 1 && shiftDown) {
                        sendButton.accept(WorkshopMenu.BTN_FLUID_RECYCLER_TANK_DUMP);
                        return true;
                    }
                    if (button == 0) {
                        sendButton.accept(WorkshopMenu.BTN_FLUID_RECYCLER_TANK_INTERACT);
                        return true;
                    }
                }
            }
        }
        return false;
    }

    static void labels(
            WorkshopMenu menu,
            Component title,
            Component inventoryTitle,
            PanelCanvas canvas,
            BiFunction<Component, Integer, Component> fit) {
        var layout = menu.layout();
        canvas.text(fit.apply(title, layout.width - 32), layout.width / 2, 6, DARK, true);
        if (layout.inventoryTitle && layout.player != null) {
            canvas.text(
                    inventoryTitle, layout.player.x() - 1, layout.player.rows() - 11, DARK, false);
        }
        for (var label : layout.labels) {
            var area = label.area();
            var text =
                    switch (label.value()) {
                        case INLET -> label(menu.tank(0).role());
                        case OUTLET -> label(menu.tank(1).role());
                        case BYPRODUCT -> label(menu.tank(2).role());
                        default -> readout(menu, label.value());
                    };
            int ink = label.light() ? LCD : DARK;
            if (label.value() == Readout.KINETIC_GENERATION) ink = 0xffffcf74;
            if (label.value() == Readout.ACTIVE && menu.overWind()) ink = 0xffff9470;
            if (label.value() == Readout.BOILER_SCALE
                    && menu.boilerScale() == WorkshopThermal.BOILER_SCALE_LIMIT) ink = 0xffff9470;
            var fitted = fit.apply(text, area.width() - 2);
            if (menu.device().equals("uu_scanner")
                    || (fitted != text
                            && label.value() != Readout.RECIPE
                            && label.value() != Readout.PATTERN)) {
                canvas.fittedText(
                        text, area.x() + area.width() / 2, area.y(), area.width() - 2, ink);
            } else if (label.centered()
                    || label.value() == Readout.HEAT_OUTPUT
                    || label.value() == Readout.HEATER_RESISTANCE) {
                canvas.text(fitted, area.x() + area.width() / 2, area.y(), ink, true);
            } else {
                canvas.text(fitted, area.x() + 1, area.y(), ink, false);
            }
        }
        for (var control : layout.controls) {
            var area = control.area();
            if (control.icon().equals("former")) {
                canvas.fittedText(
                        control.caption(menu),
                        area.x() + area.width() / 2 + 6,
                        area.y() + 7,
                        area.width() - 36,
                        LCD);
            } else if (control.icon().equals("cycle_mode")) {
                var caption =
                        menu.device().equals("classic_electrolyzer")
                                ? label("storage_mode." + menu.mode())
                                : control.caption(menu);
                canvas.fittedText(
                        caption,
                        area.x() + area.width() / 2 - 5,
                        area.y() + (area.height() - 8) / 2,
                        area.width() - 22,
                        LCD);
            } else if (control.icon().equals("mode")) {
                canvas.text(
                        fit.apply(control.caption(menu), area.width() - 2),
                        area.x() + area.width() / 2,
                        area.y() + 2,
                        DARK,
                        true);
            } else if (control.icon().equals("heater_current")) {
                var current =
                        label(
                                "heater_current_short",
                                ElectricHeaterPhysics.currentAmps(menu.mode()));
                canvas.text(
                        fit.apply(current, area.width() - 4),
                        area.x() + area.width() / 2,
                        area.y() + 3,
                        DARK,
                        true);
            } else if (control.icon().equals("spreader_mode")) {
                canvas.text(
                        fit.apply(control.caption(menu), area.width() - 4),
                        area.x() + area.width() / 2,
                        area.y() + 3,
                        DARK,
                        true);
            }
        }
    }

    static List<Component> tooltip(WorkshopMenu menu, int x, int y, int slot, boolean hasItem) {
        if (menu.isElectrolyzer()) {
            return ElectrolyzerPanel.tooltip(menu, x, y, slot, hasItem);
        }
        var layout = menu.layout();
        if (info(layout).contains(x, y)) {
            var lines = new ArrayList<Component>();
            lines.add(menu.job());
            if (menu.progressTarget() > 0) lines.add(readout(menu, Readout.PROGRESS));
            if (menu.capacity() > 0) lines.add(readout(menu, Readout.ENERGY));
            if (menu.stirlingPendingTenths() > 0) lines.add(stirlingPending(menu));
            if (menu.heatSource()) {
                lines.addAll(heatSourceTooltip(menu));
            } else if (menu.heatMeter()) {
                lines.add(readout(menu, Readout.HEAT));
                if (menu.device().equals("steam_generator")) {
                    lines.addAll(scaleTooltip(menu));
                }
            }
            for (int i = 0; i < 4; i++) {
                if (menu.tank(i).maximum() > 0) lines.add(tankReadout(menu.tank(i)));
            }
            return lines;
        }
        for (var control : layout.controls) {
            if (control.area().contains(x, y)) {
                if (control.icon().equals("cycle_mode")) {
                    return List.of(
                            control.caption(menu),
                            label("control.cycle_mode").copy().withStyle(ChatFormatting.GRAY));
                }
                if (control.icon().equals("former")) {
                    return List.of(
                            control.caption(menu),
                            label("control.cycle_former").copy().withStyle(ChatFormatting.GRAY));
                }
                if (control.icon().equals("heater_current")) {
                    var lines = new ArrayList<Component>();
                    lines.add(control.caption(menu));
                    lines.add(label("heater_current_hint"));
                    lines.addAll(electricHeaterTelemetry(menu));
                    return lines;
                }
                if (control.icon().equals("spreader_mode")) {
                    return List.of(
                            control.caption(menu),
                            label(
                                    "spreader_mode_eu",
                                    FluidSpreaderLogic.energyPerTick(menu.mode())),
                            label("spreader_mode_hint"));
                }
                if (control.icon().equals("canner_mode")) {
                    return List.of(
                            control.caption(menu),
                            label("control.canner_mode_hint")
                                    .copy()
                                    .withStyle(ChatFormatting.GRAY));
                }
                if (control.icon().equals("canner_swap")) {
                    return List.of(
                            control.caption(menu),
                            label("control.swap_tanks_hint").copy().withStyle(ChatFormatting.GRAY));
                }
                return List.of(control.caption(menu));
            }
        }
        if (!hasItem && slot >= 0 && slot < WorkshopInventory.SIZE) {
            return List.of(menu.slotLabel(slot));
        }
        for (var meter : layout.meters) {
            if (meter.area().contains(x, y)) {
                if (meter.value() == Readout.CRANK_STORED) return crankTooltip(menu);
                if (meter.value() == Readout.HEAT_OUTPUT) return heatSourceTooltip(menu);
                if (meter.value() == Readout.BOILER_SCALE) return scaleTooltip(menu);
                if (meter.value() == Readout.HEAT && menu.device().equals("steam_generator")) {
                    return List.of(
                            readout(menu, Readout.HEAT),
                            label(
                                    "boiling_threshold",
                                    WorkshopThermal.boilingThreshold(menu.mode())));
                }
                if (menu.device().equals("solar_distiller") && meter.value() == Readout.ACTIVE) {
                    return List.of(readout(menu, Readout.ACTIVE), label("distiller_sky"));
                }
                if (menu.device().equals("blast_furnace") && meter.value() == Readout.HEAT) {
                    return List.of(
                            readout(menu, Readout.HEAT),
                            label("blast_threshold", WorkshopNode.BLAST_FURNACE_WORK_HEAT));
                }
                if (meter.value() == Readout.PROGRESS) {
                    if (menu.fabricatesMatter()) {
                        return List.of(
                                menu.job(),
                                readout(menu, Readout.PROGRESS),
                                readout(menu, Readout.ENERGY));
                    }
                    return List.of(menu.job(), readout(menu, Readout.PROGRESS));
                }
                if (menu.device().equals("fluid_spreader") && meter.value() == Readout.INLET) {
                    return List.of(readout(menu, meter.value()), label("spreader_tank_hint"));
                }
                if (menu.device().equals("fluid_recycler") && meter.value() == Readout.INLET) {
                    return List.of(readout(menu, meter.value()), label("fluid_recycler_tank_hint"));
                }
                if (meter.value() == Readout.ENERGY && menu.stirlingPendingTenths() > 0) {
                    return List.of(readout(menu, Readout.ENERGY), stirlingPending(menu));
                }
                return List.of(readout(menu, meter.value()));
            }
        }
        for (var display : layout.labels) {
            if (display.area().contains(x, y)) {
                if (display.value() == Readout.CRANK_STORED
                        || display.value() == Readout.CRANK_YIELD) {
                    return crankTooltip(menu);
                }
                if (display.value() == Readout.STIRLING_CYCLE) {
                    return List.of(
                            readout(menu, Readout.STIRLING_CYCLE),
                            label("heat_buffer", menu.heat(), StirlingPhysics.KINETIC_HU));
                }
                if (display.value() == Readout.BOILER_SCALE) return scaleTooltip(menu);
                if (display.value() == Readout.HEAT_OUTPUT) {
                    return heatSourceTooltip(menu);
                }
                if (display.value() == Readout.HEATER_RESISTANCE) {
                    return electricHeaterTelemetry(menu);
                }
                return List.of(readout(menu, display.value()));
            }
        }
        return List.of();
    }

    static ModePicture modePicture(WorkshopMenu menu) {
        if (!menu.device().equals("metal_former")) return null;
        var area = menu.layout().controls.get(0).area();
        var item =
                WorkshopPlatform.stack(
                        switch (menu.mode()) {
                            case 1 -> "mhera:copper_plate";
                            case 2 -> "mhera:cutter";
                            default -> "mhera:copper_cable";
                        },
                        1);
        return new ModePicture(item, area.x() + 3, area.y() + 3);
    }

    record ModePicture(ItemStack item, int x, int y) {}

    private static Area info(WorkshopLayout layout) {
        return new Area(layout.width + 4, 4, 10, 10);
    }

    private static List<Component> scaleTooltip(WorkshopMenu menu) {
        int limit = WorkshopThermal.BOILER_SCALE_LIMIT;
        return List.of(
                label("boiler_scale", menu.boilerScale() + " / " + limit),
                label(menu.boilerScale() >= limit ? "boiler_blocked" : "boiler_water"));
    }

    private static List<Component> crankTooltip(WorkshopMenu menu) {
        return List.of(
                readout(menu, Readout.CRANK_STORED), label("crank_hint", WorkshopKinetic.CRANK_KU));
    }

    private static Component status(WorkshopMenu menu) {
        boolean wind = menu.device().equals("wind_kinetic_generator");
        if (wind || menu.device().equals("water_kinetic_generator")) {
            if (!menu.slots.get(0).hasItem()) return label("rotor_missing");
            if (menu.overWind()) return label("rotor_overwind");
            if (!menu.active()) return label(wind ? "wind_still" : "water_still");
        }
        return label(menu.active() ? "running" : "waiting");
    }

    private static Component readout(WorkshopMenu menu, Readout readout) {
        return switch (readout) {
            case ACTIVE -> status(menu);
            case PROGRESS ->
                    menu.fabricatesMatter()
                            ? label("matter_progress", matterPercent(menu.progress()))
                            : menu.device().equals("fluid_recycler")
                                    ? label(
                                            "fluid_recycler_progress",
                                            menu.progress(),
                                            menu.duration())
                                    : label("progress", menu.progress(), menu.duration());
            case ENERGY ->
                    menu.fabricatesMatter()
                            ? label(
                                    "energy",
                                    matterFe(menu.progress()),
                                    matterFe(menu.progressTarget()))
                            : label("energy", menu.energy(), menu.capacity());
            case HEAT -> label("heat", menu.heat());
            case BOILER_SCALE -> {
                int scale = menu.boilerScale();
                int percent = scale * 100 / WorkshopThermal.BOILER_SCALE_LIMIT;
                yield label("boiler_scale", scale > 0 && percent == 0 ? "<1%" : percent + "%");
            }
            case HEAT_OUTPUT -> label("heat_output", menu.heatOutput(), menu.maxHeatOutput());
            case HEATER_RESISTANCE ->
                    label(
                            "heater_resistance_short",
                            ElectricHeaterPhysics.resistanceOhms(menu.heaterCoils()));
            case KINETIC -> label("kinetic", menu.motion());
            case KINETIC_AVAILABLE -> label("kinetic_available", menu.motion());
            case KINETIC_INPUT -> label("kinetic_input", menu.motion());
            // WorkshopKinetic.convert adds one FE to the buffer for every KU accepted.
            case KINETIC_GENERATION -> label("kinetic_generation", menu.motion());
            case KINETIC_OUTPUT -> label("kinetic_output", menu.motion());
            case CRANK_STORED -> label("crank_stored", menu.heat(), WorkshopKinetic.CRANK_CAPACITY);
            case CRANK_YIELD -> label("crank_yield", WorkshopKinetic.CRANK_KU);
            case ROTOR_LIFE -> {
                int max = menu.rotorDurability();
                if (max == 0) yield label("rotor_life", menu.slots.get(0).hasItem() ? "∞" : "–");
                int remaining = menu.rotorRemaining();
                long percent = remaining * 100L / max;
                yield label("rotor_life", remaining > 0 && percent == 0 ? "<1%" : percent + "%");
            }
            case STIRLING_CYCLE -> label("stirling_cycle", StirlingPhysics.KINETIC_HU);
            case MODE -> menu.controlLabel();
            case RECIPE -> menu.job();
            case PATTERN -> menu.patternName();
            case INLET -> tankReadout(menu.tank(0));
            case OUTLET -> tankReadout(menu.tank(1));
            case BYPRODUCT -> tankReadout(menu.tank(2));
        };
    }

    private static Component tankReadout(WorkshopMenu.TankReadout tank) {
        return label(
                "detail_tank", label(tank.role()), tank.liquid(), tank.amount(), tank.maximum());
    }

    private static void meter(WorkshopMenu menu, PanelCanvas canvas, Meter meter) {
        var area = meter.area();
        if (meter.value() == Readout.PROGRESS && menu.fabricatesMatter()) {
            matterDisplay(menu, canvas, area);
            return;
        }
        int maximum =
                switch (meter.value()) {
                    case ENERGY -> menu.capacity();
                    case PROGRESS -> menu.duration();
                    case HEAT -> meter.maximum();
                    case CRANK_STORED -> WorkshopKinetic.CRANK_CAPACITY;
                    case ROTOR_LIFE -> menu.rotorDurability();
                    case HEAT_OUTPUT -> menu.maxHeatOutput();
                    case BOILER_SCALE -> WorkshopThermal.BOILER_SCALE_LIMIT;
                    case ACTIVE -> 1;
                    case INLET -> menu.tank(0).maximum();
                    case OUTLET -> menu.tank(1).maximum();
                    case BYPRODUCT -> menu.tank(2).maximum();
                    default -> 0;
                };
        int value =
                switch (meter.value()) {
                    case ENERGY -> menu.energy();
                    case PROGRESS -> menu.progress();
                    case HEAT -> menu.heat();
                    case CRANK_STORED -> menu.heat();
                    case ROTOR_LIFE -> menu.rotorRemaining();
                    case HEAT_OUTPUT -> menu.heatOutput();
                    case BOILER_SCALE -> menu.boilerScale();
                    case ACTIVE -> menu.active() ? 1 : 0;
                    case INLET -> menu.tank(0).amount();
                    case OUTLET -> menu.tank(1).amount();
                    case BYPRODUCT -> menu.tank(2).amount();
                    default -> 0;
                };
        if (menu.atlas().equals("common")
                && meter.value() == Readout.ENERGY
                && !meter.atlas().isEmpty()) {
            canvas.blit("common", area.x(), area.y(), 100, 65, area.width(), area.height());
        }
        int tankIndex =
                switch (meter.value()) {
                    case INLET -> 0;
                    case OUTLET -> 1;
                    case BYPRODUCT -> 2;
                    default -> -1;
                };
        if (maximum > 0 && value > 0) {
            int length = meter.rises() ? area.height() : area.width();
            int visible = Math.max(1, (int) (length * (long) Math.min(value, maximum) / maximum));
            int width = meter.rises() ? area.width() : visible;
            int height = meter.rises() ? visible : area.height();
            int dy = area.height() - height;
            if (!meter.atlas().isEmpty()) {
                canvas.blit(
                        meter.atlas(),
                        area.x(),
                        area.y() + dy,
                        meter.uv().x(),
                        meter.uv().y() + dy,
                        width,
                        height);
            } else if (tankIndex >= 0 && menu.tankFluid(tankIndex) != 0) {
                canvas.fluid(menu.tankFluid(tankIndex), area.x(), area.y() + dy, width, height);
            } else {
                int paint = meter.color() == 0 ? color(menu, meter.value()) : meter.color();
                canvas.fill(
                        area.x(), area.y() + dy, area.x() + width, area.y() + area.height(), paint);
            }
        }
        if (meter.value() == Readout.HEAT
                && menu.device().equals("steam_generator")
                && maximum > 0) {
            int target = WorkshopThermal.boilingThreshold(menu.mode());
            int x = area.x() + area.width() * target / maximum;
            canvas.fill(x - 1, area.y(), x + 1, area.y() + area.height(), 0xff172431);
            canvas.fill(
                    x,
                    area.y(),
                    x + 1,
                    area.y() + area.height(),
                    menu.heat() >= target ? 0xff73efac : LCD);
        }
        var overlay = meter.overlay();
        if (overlay != null) {
            canvas.blit(
                    overlay.atlas(),
                    area.x() + overlay.dx(),
                    area.y() + overlay.dy(),
                    overlay.u(),
                    overlay.v(),
                    overlay.width(),
                    overlay.height());
        }
    }

    private static String matterFe(int value) {
        return String.format(Locale.ROOT, "%,d", value);
    }

    static String matterPercent(int progress) {
        // Truncate so the last few FE never appear as a completed cycle.
        int hundredths = (int) (progress * 10_000L / WorkshopMatter.UU_ENERGY);
        if (progress > 0 && hundredths == 0) return "<0.01";
        return String.format(Locale.ROOT, "%d.%02d", hundredths / 100, hundredths % 100);
    }

    private static void matterDisplay(WorkshopMenu menu, PanelCanvas canvas, Area area) {
        int x = area.x();
        int y = area.y();
        int right = x + area.width();
        int bottom = y + area.height();
        int center = x + area.width() / 2;
        int progress = menu.progress();
        boolean ready = progress == menu.progressTarget();

        // Recessed LCD with the same steel rim and scan lines as the Replicator.
        canvas.fill(x, y, right, bottom, 0xffd6dee6);
        canvas.fill(x, y, right - 1, bottom - 1, 0xff27303c);
        canvas.fill(x + 1, y + 1, right - 2, bottom - 2, 0xff080d12);
        canvas.fill(x + 2, y + 2, right - 2, bottom - 2, 0xff131e28);
        for (int row = y + 2; row < bottom - 2; row += 2) {
            canvas.fill(x + 2, row, right - 2, row + 1, 0xff0d151c);
        }

        int left = x + 4;
        int width = area.width() - 8;
        int top = y + area.height() / 2 - 4;
        canvas.fill(left - 1, top - 1, left + width + 1, top + 9, 0xff080d12);
        canvas.fill(left, top, left + width, top + 8, 0xff2e3d4d);
        if (progress > 0) {
            int end = left + Math.max(1, (int) (width * (long) progress / menu.progressTarget()));
            canvas.fill(left, top, end, top + 8, 0xff8550b5);
            canvas.fill(left, top, end, top + 6, 0xffb471e1);
            canvas.fill(left, top, end, top + 2, 0xffe0afff);
        }
        for (int division = 1; division < 10; division++) {
            int tick = left + width * division / 10;
            canvas.fill(tick, top, tick + 1, top + 8, 0xff101821);
        }
        canvas.fittedText(readout(menu, Readout.PROGRESS), center, y + 6, width, LCD);
        canvas.fittedText(
                ready ? label("matter_ready") : label("matter_credit", matterFe(progress)),
                center,
                bottom - 14,
                width,
                ready ? 0xffffcc72 : 0xffbed2de);
    }

    private static int color(WorkshopMenu menu, Readout value) {
        if (value == Readout.INLET || value == Readout.OUTLET || value == Readout.BYPRODUCT) {
            return switch (menu.device()) {
                case "matter_generator", "replicator" -> 0xaab354d8;
                case "blast_furnace" -> 0x9991d4e6;
                case "semifluid_generator", "fluid_heat_generator" -> 0xaae3a759;
                case "fermenter" -> value == Readout.INLET ? 0x995a9e35 : 0x999ba060;
                default -> value == Readout.BYPRODUCT ? 0x8892cbb1 : 0x99549ddd;
            };
        }
        return value == Readout.HEAT ? 0xbbb45126 : 0xb065d6e4;
    }

    private static void drawBeveledButton(PanelCanvas canvas, int x, int y, int width, int height) {
        canvas.fill(x, y, x + width, y + height, BUTTON_BORDER);
        canvas.fill(x + 1, y + 1, x + width - 1, y + height - 1, BUTTON_HIGHLIGHT);
        canvas.fill(x + 2, y + 2, x + width - 1, y + height - 1, BUTTON_SHADOW);
        canvas.fill(x + 2, y + 2, x + width - 2, y + height - 2, BUTTON_FACE);
    }

    private static void drawCannerHover(
            WorkshopLayout layout, PanelCanvas canvas, int mouseX, int mouseY) {
        for (var control : layout.controls) {
            var area = control.area();
            if (!area.contains(mouseX, mouseY)) {
                continue;
            }
            int x0 = area.x();
            int y0 = area.y();
            int x1 = x0 + area.width();
            int y1 = y0 + area.height();
            if (control.icon().equals("canner_swap")) {
                canvas.fill(x0 + 1, y0 + 1, x1 - 1, y1 - 1, 0x308deeff);
                drawHighlightFrame(canvas, x0 + 1, y0 + 1, x1 - 1, y1 - 1, 0xa0c8f4ff, 0x708deeff);
            } else if (control.icon().equals("canner_mode")) {
                canvas.fill(x0 + 1, y0 + 1, x0 + 6, y1 - 1, 0x28ffffff);
                canvas.fill(x1 - 6, y0 + 1, x1 - 1, y1 - 1, 0x28ffffff);
                drawHighlightFrame(canvas, x0 + 1, y0 + 1, x1 - 1, y1 - 1, 0x90e2eef8, 0x60b8cde0);
            }
        }
        for (var meter : layout.meters) {
            if ((meter.value() == Readout.INLET || meter.value() == Readout.OUTLET)
                    && meter.area().contains(mouseX, mouseY)) {
                var area = meter.area();
                drawHighlightFrame(
                        canvas,
                        area.x(),
                        area.y(),
                        area.x() + area.width(),
                        area.y() + area.height(),
                        0x70ffffff,
                        0x50ffffff);
            }
        }
    }

    private static void drawHighlightFrame(
            PanelCanvas canvas, int x0, int y0, int x1, int y1, int topColor, int bottomColor) {
        canvas.fill(x0, y0, x1, y0 + 1, topColor);
        canvas.fill(x0, y1 - 1, x1, y1, bottomColor);
        canvas.fill(x0, y0, x0 + 1, y1, topColor);
        canvas.fill(x1 - 1, y0, x1, y1, bottomColor);
    }

    private static List<Component> heatSourceTooltip(WorkshopMenu menu) {
        var lines = new ArrayList<Component>();
        lines.add(label("heat_output_detail", menu.heatOutput(), menu.maxHeatOutput()));
        if (menu.device().equals("solid_heat_generator")) {
            lines.add(label("heat_buffer", menu.heat(), WorkshopNode.SOLID_HEAT_BUFFER));
        } else if (menu.device().equals("electric_heat_generator")) {
            lines.addAll(electricHeaterTelemetry(menu));
        }
        return lines;
    }

    private static List<Component> electricHeaterTelemetry(WorkshopMenu menu) {
        int coils = menu.heaterCoils();
        int current = ElectricHeaterPhysics.currentAmps(menu.mode());
        int resistance = ElectricHeaterPhysics.resistanceOhms(coils);
        int rated = ElectricHeaterPhysics.ratedHeatPerTick(coils, menu.mode());
        var lines = new ArrayList<Component>(2);
        lines.add(
                label(
                        "heater_joule",
                        current,
                        resistance,
                        ElectricHeaterPhysics.INTERNAL_RESISTANCE_OHMS,
                        rated));
        if (coils == 0) {
            lines.add(label("heater_no_coils"));
        } else {
            lines.add(
                    label(
                            "heater_efficiency",
                            formatTenths(ElectricHeaterPhysics.efficiency(coils) * 100.0),
                            formatEu(ElectricHeaterPhysics.ratedEuPerTick(coils, menu.mode()))));
        }
        return lines;
    }

    private static Component stirlingPending(WorkshopMenu menu) {
        return label("stirling_pending", formatEu(menu.stirlingPendingTenths() / 10.0));
    }

    private static String formatTenths(double value) {
        return String.format(Locale.ROOT, "%.1f", value);
    }

    private static String formatEu(double value) {
        long rounded = Math.round(value);
        return Math.abs(value - rounded) < 1e-6
                ? Long.toString(rounded)
                : String.format(Locale.ROOT, "%.1f", value);
    }

    private static Component label(String key, Object... args) {
        return Component.translatable("gui.mhera.workshop." + key, args);
    }
}
