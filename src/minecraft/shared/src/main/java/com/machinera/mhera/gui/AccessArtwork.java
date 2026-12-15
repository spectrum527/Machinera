package com.machinera.mhera.gui;

import com.machinera.mhera.gui.AccessLayout.Rect;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;

/** Native-pixel steel controls and status lamps on Machinera's common frame. */
final class AccessArtwork {
    static final int TEXT = 0xff203143;
    private static final int WHITE = 0xfff1f8ff;
    private static final int CYAN = 0xff75f5ff;
    private static final int EDGE = 0xff263647;
    private static final int LIGHT = 0xffdbe6ed;

    private AccessArtwork() {}

    private static void tile(PanelCanvas c, int x, int y, int u, int v, int w, int h) {
        c.blit("side_access", x, y, u, v, w, h, 256, 128);
    }

    // Face indicators, channel symbols, information, padlock, check.
    private static void icon(PanelCanvas c, int x, int y, int index) {
        tile(c, x, y, index * 16, 80, 16, 16);
    }

    static void header(
            PanelCanvas c,
            AccessLayout layout,
            Component title,
            Direction front,
            Component facing) {
        int x = layout.start(), y = layout.top() + 7, end = layout.end();
        int divider = end - Math.min(94, (end - x) * 2 / 5);
        c.fill(x, y, end, y + 21, LIGHT);
        c.fill(x, y, end, y + 20, 0xff142130);
        c.fill(x + 1, y + 1, end - 1, y + 19, 0xff2c3e50);
        c.fill(x + 1, y + 1, end - 1, y + 10, 0xff32475b);
        c.blit("icons/side_access_gear", x + 4, y + 2, 0, 0, 16, 16, 16, 16);
        if (divider - x >= 148) {
            c.text(title, x + 25, y + 6, WHITE, false);
            for (int i = 0; i < 4; i++) {
                int vent = divider - 9 - 4 * i;
                c.fill(vent, y + 6, vent + 2, y + 15, 0xff496174);
                c.fill(vent, y + 5, vent + 2, y + 14, 0xff142331);
            }
        } else {
            c.fittedText(title, (x + 22 + divider) / 2, y + 6, divider - x - 26, WHITE);
        }
        c.fill(divider, y + 2, end - 2, y + 18, 0xff162735);
        // The last strip is in the same six-direction order as the synchronized facing.
        tile(c, divider + 4, y + 2, 224, front.get3DDataValue() * 16, 16, 16);
        c.fittedText(facing, (divider + 18 + end) / 2, y + 6, end - divider - 26, CYAN);
    }

    static void channel(
            PanelCanvas c, Rect r, int index, Component label, boolean selected, boolean hot) {
        int u = selected ? 88 : 0;
        int half = r.w() / 2;
        tile(c, r.x(), r.y(), u, 96, half, r.h());
        tile(c, r.x() + half, r.y(), u + 88 - r.w() + half, 96, r.w() - half, r.h());
        if (hot) {
            c.fill(r.x() + 1, r.y() + 1, r.x() + r.w() - 1, r.y() + r.h() - 1, 0x30ffffff);
            c.fill(r.x() + 1, r.y() + 1, r.x() + r.w() - 1, r.y() + 2, WHITE);
        }
        icon(c, r.center() - Math.min(25, half - 3), r.y() + 3, 6 + index);
        c.fittedText(
                label,
                r.center() + 9,
                r.y() + 7,
                Math.min(34, r.w() - 25),
                selected ? WHITE : TEXT);
    }

    static void headings(
            PanelCanvas c, AccessLayout l, Component side, Component world, Component[] modes) {
        int y = l.top() + AccessLayout.FIRST_ROW - 17;
        int split = l.directionStart();
        c.fill(l.start(), y, l.end(), y + 17, 0xff43576a);
        c.fill(l.start(), y + 1, l.end(), y + 2, 0xff657e93);
        c.fill(l.start(), y + 16, l.end(), y + 17, EDGE);
        c.fittedText(side, (l.start() + split) / 2, y + 5, split - l.start() - 4, WHITE);
        c.fittedText(world, (split + l.modesStart()) / 2, y + 5, l.modesStart() - split - 3, LIGHT);
        for (int i = 0; i < modes.length; i++) {
            Rect cell = l.mode(0, i);
            c.fill(cell.x(), y + 3, cell.x() + 1, y + 14, 0xff314355);
            c.fittedText(modes[i], cell.center(), y + 5, cell.w() - 4, WHITE);
        }
    }

    static void face(
            PanelCanvas c,
            AccessLayout l,
            int row,
            int face,
            Component side,
            Component world,
            boolean hot) {
        int x = l.start(), end = l.modesStart(), y = l.mode(row, 0).y();
        int split = l.directionStart();
        c.fill(x, y, end, y + 20, 0xff718598);
        c.fill(x + 1, y, end, y + 19, hot ? 0xffcff9ff : LIGHT);
        c.fill(
                x + 1,
                y + 1,
                end,
                y + 19,
                hot ? 0xffa5dfeb : (row % 2 == 0 ? 0xffc1ceda : 0xffb5c4d3));
        c.fill(split, y + 4, split + 1, y + 15, 0xff8a9fae);
        boolean showIcon = split - x >= 36;
        if (showIcon) icon(c, x + 3, y + 2, face);
        int labelX = showIcon ? x + 21 : x;
        c.fittedText(side, (labelX + split) / 2, y + 6, split - labelX - 3, TEXT);
        c.fittedText(world, (split + end) / 2, y + 6, end - split - 3, 0xff364e68);
    }

    static void mode(
            PanelCanvas c, Rect r, int column, boolean selected, boolean hot, boolean editable) {
        int u = column * AccessLayout.COLUMN;
        int v = (selected ? 40 : 0) + (hot ? 20 : 0);
        if (r.w() == AccessLayout.COLUMN) {
            tile(c, r.x(), r.y(), u, v, r.w(), r.h());
        } else {
            // Remove only blank pixels beside the glyph on narrow screens.
            int edge = Math.max(0, Math.min(5, (r.w() - 14) / 2));
            tile(c, r.x(), r.y(), u, v, edge, r.h());
            tile(
                    c,
                    r.x() + edge,
                    r.y(),
                    u + (AccessLayout.COLUMN - r.w()) / 2 + edge,
                    v,
                    r.w() - 2 * edge,
                    r.h());
            tile(c, r.x() + r.w() - edge, r.y(), u + AccessLayout.COLUMN - edge, v, edge, r.h());
        }
        if (!editable && !selected) c.fill(r.x(), r.y(), r.x() + r.w(), r.y() + r.h(), 0x80253543);
    }

    static void control(
            PanelCanvas c, Rect r, Component text, boolean hot, boolean enabled, boolean done) {
        int x = r.x(), y = r.y(), right = x + r.w(), bottom = y + r.h();
        c.fill(x, y, right, bottom, EDGE);
        c.fill(x + 1, y + 1, right - 1, bottom - 1, hot ? CYAN : 0xff8099ac);
        c.fill(x + 1, y + 2, right - 1, bottom - 1, hot ? 0xff216374 : 0xff344b61);
        c.fill(x + 1, bottom - 3, right - 1, bottom - 1, 0xff1a2c3d);
        if (done) icon(c, x + 6, y + 2, 12);
        c.fittedText(
                text,
                r.center() + (done ? 8 : 0),
                y + 6,
                r.w() - (done ? 28 : 4),
                enabled ? WHITE : 0xff8799a8);
    }

    static void hint(
            PanelCanvas c, AccessLayout l, Component hint, boolean editable, boolean paged) {
        int x = l.start() + (paged ? 83 : 0), end = l.done().x() - 4, y = l.done().y();
        if (end - x < 28) {
            if (!editable && end - x >= 16) icon(c, x, y + 2, 11);
            return;
        }
        icon(c, x, y + 2, editable ? 10 : 11);
        c.fittedText(hint, (x + 16 + end) / 2, y + 6, end - x - 20, TEXT);
    }
}
