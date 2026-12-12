package com.machinera.mhera.world;

import com.machinera.mhera.content.CropMatronLogic;
import com.machinera.mhera.gui.AuthoredScreen;
import com.machinera.mhera.gui.PanelCanvas;
import com.machinera.mhera.industrial.WorkshopPlatform;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/** Uses the artist's original atlas and the same physical slots as its native menu. */
final class WorldScreen extends AuthoredScreen<WorldMenu> {
    WorldScreen(WorldMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, menu.layout.width, menu.layout.height);
    }

    @Override
    protected void paint(PanelCanvas c) {
        var l = menu.layout;
        if (l.texture == null) {
            c.frame(0, 0, l.width, l.height);
            c.inventory(8, l.playerY, l.hotbarY);
            c.slot(l.x[0], l.y[0]);
            c.slot(l.x[8], l.y[8]);
            c.text(Component.translatable("mhera.world.blueprint"), 53, 23, 0xff303030, false);
        } else c.background(l.texture, l.width, l.height);
        if (menu.kind == WorldMachineBlock.Kind.WEIGHTED_DISTRIBUTOR && menu.data.get(0) == 2) {
            for (int i = 18; i < 24; i++) c.slot(l.x[i], l.y[i]);
            c.slot(l.x[25], l.y[25]);
            String[] sides = {"D", "U", "N", "S", "W", "E"};
            for (int i = 0; i < 6; i++)
                c.text(Component.literal(sides[i]), 130, 14 + 16 * i, 0xff303030, true);
        }
        if (menu.kind == WorldMachineBlock.Kind.CROPMATRON) {
            drawCropmatronTank(
                    c,
                    12,
                    24,
                    12,
                    44,
                    menu.data.get(2),
                    CropMatronLogic.TANK_CAPACITY_MB,
                    WorkshopPlatform.previewFluidId(CropMatronLogic.WATER_ID),
                    0xff4289df,
                    0xff8bceee,
                    0xff3caee0);
            drawCropmatronTank(
                    c,
                    54,
                    24,
                    12,
                    44,
                    menu.data.get(9),
                    CropMatronLogic.TANK_CAPACITY_MB,
                    WorkshopPlatform.previewFluidId(CropMatronLogic.FERTILIZER_SLURRY_ID),
                    0xff6d4e28,
                    0xffe8c67a,
                    0xffc89a4a);
            int hFluid = menu.careFluidId();
            int hFallback =
                    hFluid == WorkshopPlatform.previewFluidId(CropMatronLogic.SODIUM_CHLORATE_ID)
                            ? 0xff8ce3dc
                            : 0xff4f8c36;
            drawCropmatronTank(
                    c,
                    96,
                    24,
                    12,
                    44,
                    menu.data.get(3),
                    CropMatronLogic.TANK_CAPACITY_MB,
                    hFluid,
                    hFallback,
                    0xff8beea9,
                    0xff3ce862);
            int eu = menu.storedEnergy();
            if (eu > 0) {
                int lit = Math.max(1, Math.min(14, (int) Math.round(14.0 * eu / 10_000.0)));
                int dy = 14 - lit;
                c.blit("guicropmatron", 135, 58 + dy, 176, dy, 14, lit);
            }
        }
        if (menu.kind == WorldMachineBlock.Kind.CHUNK_LOADER) {
            int x = 24 + 16 * menu.data.get(5), y = 15 + 16 * menu.data.get(6);
            int color = menu.data.get(7) == 0 ? 0xffa34747 : 0xff65e06e;
            c.fill(x, y, x + 15, y + 1, color);
            c.fill(x, y + 14, x + 15, y + 15, color);
            c.fill(x, y, x + 1, y + 15, color);
            c.fill(x + 14, y, x + 15, y + 15, color);
            c.text(
                    Component.translatable(
                            menu.data.get(7) == 0
                                    ? "mhera.world.toggle.off"
                                    : "mhera.world.toggle.on"),
                    14,
                    121,
                    color,
                    true);
        }
        if (menu.kind == WorldMachineBlock.Kind.MINER) {
            c.fill(111, 4, 169, 17, 0xff536a7a);
            c.text(
                    Component.translatable(
                            menu.data.get(4) != 0 ? "mhera.world.withdraw" : "mhera.world.mine"),
                    140,
                    6,
                    0xffffffff,
                    true);
        }
        if (menu.kind == WorldMachineBlock.Kind.ADVANCED_MINER) {
            c.text(
                    Component.translatable(
                            menu.data.get(4) != 0
                                    ? "mhera.world.blacklist"
                                    : "mhera.world.whitelist"),
                    87,
                    29,
                    0xffc8e9ed,
                    true);
        }
        if (l.pages > 1) {
            for (int i = 0; i < l.pages; i++) {
                int x = 5 + 15 * i;
                c.fill(x, 4, x + 12, 15, menu.data.get(0) == i ? 0xff536a7a : 0xff303a43);
                c.text(Component.literal(Integer.toString(i + 1)), x + 6, 6, 0xffffffff, true);
            }
            String role =
                    menu.kind == WorldMachineBlock.Kind.WEIGHTED_DISTRIBUTOR
                                    && menu.data.get(0) == 2
                            ? "mhera.world.page.weights"
                            : "mhera.world.page.buffer";
            c.text(Component.translatable(role, menu.data.get(0) + 1), 52, 6, 0xff303030, false);
        } else if (menu.kind != WorldMachineBlock.Kind.CHUNK_LOADER) {
            c.text(
                    Component.translatable("block.mhera." + menu.kind.path),
                    8,
                    6,
                    0xff303030,
                    false);
        }
    }

    @Override
    protected Component tooltipAt(int x, int y) {
        if (menu.kind != WorldMachineBlock.Kind.CROPMATRON) return null;
        if (x >= 10 && x < 26 && y >= 22 && y < 70) {
            return tankTip(
                    "gui.mhera.cropmatron.tank_water",
                    WorkshopPlatform.previewFluidId(CropMatronLogic.WATER_ID),
                    menu.data.get(2));
        }
        if (x >= 52 && x < 68 && y >= 22 && y < 70) {
            return tankTip(
                    "gui.mhera.cropmatron.tank_slurry",
                    WorkshopPlatform.previewFluidId(CropMatronLogic.FERTILIZER_SLURRY_ID),
                    menu.data.get(9));
        }
        if (x >= 94 && x < 110 && y >= 22 && y < 70) {
            int amount = menu.data.get(3);
            int id = menu.careFluidId();
            boolean custom =
                    amount > 0
                            && id
                                    != WorkshopPlatform.previewFluidId(
                                            CropMatronLogic.SODIUM_CHLORATE_ID)
                            && id
                                    != WorkshopPlatform.previewFluidId(
                                            CropMatronLogic.ORGANIC_HERBICIDE_ID);
            return tankTip(
                    custom
                            ? "gui.mhera.cropmatron.tank_care"
                            : "gui.mhera.cropmatron.tank_herbicide",
                    id,
                    amount);
        }
        if (x >= 134 && x < 150 && y >= 58 && y < 73) {
            return Component.translatable("gui.mhera.workshop.energy", menu.storedEnergy(), 10_000);
        }
        return null;
    }

    private static Component tankTip(String roleKey, int fluidId, int amount) {
        var name =
                amount <= 0 || fluidId == 0
                        ? Component.translatable("gui.mhera.workshop.empty")
                        : WorkshopPlatform.previewFluid(fluidId);
        return Component.translatable(
                "gui.mhera.workshop.detail_tank",
                Component.translatable(roleKey),
                name,
                amount,
                CropMatronLogic.TANK_CAPACITY_MB);
    }

    @Override
    protected int actionAt(int x, int y, int button) {
        if (button != 0) return -1;
        if (menu.layout.pages > 1 && y >= 4 && y < 15 && x >= 5 && x < 5 + 15 * menu.layout.pages) {
            int page = (x - 5) / 15;
            if ((x - 5) % 15 < 12) return page;
        }
        if (menu.kind == WorldMachineBlock.Kind.CHUNK_LOADER) {
            if (x >= 24 && x < 168 && y >= 15 && y < 159)
                return 100 + (x - 24) / 16 + 9 * ((y - 15) / 16);
            if (x >= 7 && x < 23 && y >= 116 && y < 138) return 22;
        }
        if (menu.kind == WorldMachineBlock.Kind.MINER && x >= 111 && x < 169 && y >= 4 && y < 17)
            return 21;
        if (menu.kind == WorldMachineBlock.Kind.ADVANCED_MINER
                && x >= 36
                && x < 120
                && y >= 26
                && y < 42) return 20;
        return -1;
    }

    private static void drawCropmatronTank(
            PanelCanvas c,
            int x,
            int y,
            int w,
            int h,
            int amount,
            int max,
            int fluidId,
            int fallbackColor,
            int majorTick,
            int minorTick) {
        if (amount > 0 && max > 0) {
            int filled = Math.max(1, (int) ((long) Math.min(amount, max) * h / max));
            if (fluidId != 0) {
                c.fluid(fluidId, x, y + h - filled, w, filled);
            } else {
                c.fill(x, y + h - filled, x + w, y + h, fallbackColor);
            }
        }
        for (int row = 0; row < 15; row++) {
            int ty = y + 1 + row * 3;
            boolean major = row % 3 == 0;
            c.fill(x + w - (major ? 4 : 2), ty, x + w, ty + 1, major ? majorTick : minorTick);
        }
    }
}
