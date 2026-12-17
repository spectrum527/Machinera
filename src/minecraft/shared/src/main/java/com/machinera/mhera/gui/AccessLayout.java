package com.machinera.mhera.gui;

/** Logical-pixel geometry shared by painting and native button hit areas. */
record AccessLayout(int left, int top, int width, int rows) {
    static final int ENTRY_WIDTH = 26;
    static final int ENTRY_HEIGHT = 20;
    private static final int CLEARANCE = 2;
    static final int ROW = 20;
    static final int COLUMN = 44;
    static final int FIRST_ROW = 72;
    private static final int FOOTER = 32;
    private static final int PADDING = 8;

    record Rect(int x, int y, int w, int h) {
        int center() {
            return x + w / 2;
        }
    }

    static Rect entry(int screenHeight, int panelRight, int panelTop, int panelHeight) {
        int y = panelTop + Math.min(26, panelHeight - ENTRY_HEIGHT);
        y = Math.max(CLEARANCE, Math.min(screenHeight - ENTRY_HEIGHT - CLEARANCE, y));
        return new Rect(panelRight + 4, y, ENTRY_WIDTH, ENTRY_HEIGHT);
    }

    Rect exclusion(Rect entry, boolean open) {
        Rect area = open ? new Rect(left, top, width, height()) : entry;
        return new Rect(
                area.x() - CLEARANCE,
                area.y() - CLEARANCE,
                area.w() + 2 * CLEARANCE,
                area.h() + 2 * CLEARANCE);
    }

    static AccessLayout fit(int screenWidth, int screenHeight) {
        int width = Math.min(284, screenWidth - 8);
        int available = (screenHeight - 8 - FIRST_ROW - FOOTER) / ROW;
        // Keep both pages balanced when only four or five rows fit.
        int rows = available >= 6 ? 6 : Math.max(1, Math.min(3, available));
        int height = FIRST_ROW + rows * ROW + FOOTER;
        return new AccessLayout(
                (screenWidth - width) / 2, (screenHeight - height) / 2, width, rows);
    }

    int height() {
        return FIRST_ROW + rows * ROW + FOOTER;
    }

    int start() {
        return left + PADDING;
    }

    int end() {
        return left + width - PADDING;
    }

    int columnWidth() {
        return Math.min(COLUMN, (end() - start()) / 6);
    }

    int modesStart() {
        return end() - 4 * columnWidth();
    }

    int directionStart() {
        return modesStart() - columnWidth() + (columnWidth() >= 34 ? 9 : 4);
    }

    Rect channel(int index) {
        int span = end() - start() + 2;
        int x = start() + span * index / 3;
        return new Rect(x, top + 30, start() + span * (index + 1) / 3 - x - 2, 22);
    }

    Rect mode(int row, int column) {
        return new Rect(
                modesStart() + column * columnWidth(),
                top + FIRST_ROW + row * ROW,
                columnWidth(),
                ROW);
    }

    Rect pageButton(boolean next) {
        return new Rect(start() + (next ? 59 : 0), top + height() - 27, 20, 20);
    }

    Rect done() {
        return new Rect(end() - 62, top + height() - 27, 62, 20);
    }
}
