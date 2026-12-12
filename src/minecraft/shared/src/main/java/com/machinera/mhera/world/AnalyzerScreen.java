package com.machinera.mhera.world;

import com.machinera.mhera.gui.AuthoredScreen;
import com.machinera.mhera.gui.PanelCanvas;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

final class AnalyzerScreen extends AuthoredScreen<AnalyzerMenu> {
    private static final int TEXT = 0xffb6e8e7;
    private static final int ROWS = 3;
    private static final int FIRST_ROW = 70;
    private static final int ROW_HEIGHT = 13;
    private int offset;
    private String lastSpecies = "";
    private List<Component> rows = List.of();
    private Component name;

    AnalyzerScreen(AnalyzerMenu menu, Inventory player, Component title) {
        super(menu, player, title, 176, 223);
    }

    @Override
    protected void paint(PanelCanvas c) {
        c.background("guicropnalyzer", 176, 223);
        c.fittedText(Component.translatable("item.mhera.cropnalyzer"), 104, 9, 86, 0xff303030);
        var seed = CropSeed.read(menu.getSlot(1).getItem());
        if (seed == null) seed = CropSeed.read(menu.getSlot(0).getItem());
        String id = seed == null ? "" : seed.speciesId();
        if (!id.equals(lastSpecies)) offset = 0;
        lastSpecies = id;
        name = null;
        rows = List.of();
        if (seed != null) {
            int max = CropDisplay.maxScan(id);
            if (!CropDisplay.available(id)) {
                name = Component.translatable("mhera.world.crop.missing", id);
            } else {
                line(
                        c,
                        Component.translatable("mhera.world.analyzer.stage", seed.scan(), max),
                        39,
                        146);
                if (seed.scan() > 0) name = CropDisplay.name(id);
                rows = CropDisplay.traits(id, seed.genes(), seed.scan());
            }
            if (name != null) line(c, name, 54, 146);
            boolean scrollable = rows.size() > ROWS;
            offset = Math.max(0, Math.min(offset, rows.size() - ROWS));
            for (int i = 0; i < ROWS && offset + i < rows.size(); i++) {
                line(c, rows.get(offset + i), FIRST_ROW + i * ROW_HEIGHT, scrollable ? 136 : 146);
            }
            if (scrollable) {
                int y = FIRST_ROW + offset * 27 / (rows.size() - ROWS);
                c.fill(155, FIRST_ROW, 158, FIRST_ROW + 35, 0xff496769);
                c.fill(155, y, 158, y + 8, TEXT);
                c.text(
                        Component.literal((offset + 1) + "-" + (offset + ROWS) + "/" + rows.size()),
                        133,
                        116,
                        TEXT,
                        true);
            }
        }
        c.text(
                Component.literal(((menu.data.get(0) & 0xffff) | (menu.data.get(1) << 16)) + " EU"),
                14,
                116,
                TEXT,
                false);
    }

    private void line(PanelCanvas c, Component value, int y, int width) {
        if (font.width(value) <= width) c.text(value, 14, y, TEXT, false);
        else c.fittedText(value, 14 + width / 2, y, width, TEXT);
    }

    @Override
    protected Component tooltipAt(int x, int y) {
        if (x < 12 || x >= 163) return null;
        if (y >= 53 && y < 65 && name != null && font.width(name) > 146) return name;
        if (y < FIRST_ROW || y >= FIRST_ROW + ROW_HEIGHT * ROWS) return null;
        if (x >= 151 && rows.size() > ROWS)
            return Component.translatable("mhera.world.analyzer.scroll");
        int index = offset + (y - FIRST_ROW) / ROW_HEIGHT;
        if (index >= rows.size()) return null;
        var value = rows.get(index);
        return font.width(value) > (rows.size() > ROWS ? 136 : 146) ? value : null;
    }

    // Forge and NeoForge use different scroll callback signatures.
    protected boolean panelMouseScrolled(double x, double y, double delta) {
        if (rows.size() <= ROWS || delta == 0) return false;
        int localX = panelLocalX((int) x), localY = panelLocalY((int) y);
        if (localX < 8 || localX >= 167 || localY < 37 || localY >= 134) return false;
        offset = Math.max(0, Math.min(rows.size() - ROWS, offset + (delta < 0 ? 1 : -1)));
        return true;
    }

    protected boolean panelMouseScrolled(double x, double y, double dx, double dy) {
        return panelMouseScrolled(x, y, dy);
    }

    @Override
    protected int actionAt(int x, int y, int button) {
        return button == 0 && x >= 25 && x < 41 && y >= 7 && y < 23 ? 0 : -1;
    }
}
