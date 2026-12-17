package com.machinera.mhera.gui;

import static org.junit.jupiter.api.Assertions.*;

import com.machinera.mhera.gui.AccessLayout.Rect;
import java.util.ArrayList;
import org.junit.jupiter.api.Test;

class AccessLayoutTest {
    @Test
    void recipeViewersFollowTheVisibleControlAcrossResizes() {
        var panel = AccessLayout.fit(480, 270);
        var entry = AccessLayout.entry(270, 328, 52, 166);
        assertEquals(new Rect(332, 78, 26, 20), entry);
        assertEquals(new Rect(330, 76, 30, 24), panel.exclusion(entry, false));
        assertEquals(new Rect(96, 21, 288, 228), panel.exclusion(entry, true));

        var small = AccessLayout.fit(320, 181);
        var viewport = PanelViewport.fit(320 - AccessPanel.ENTRY_GUTTER, 181, 350, 210);
        int right = viewport.left() + viewport.drawSize(350);
        var scaledEntry = AccessLayout.entry(181, right, viewport.top(), viewport.drawSize(210));
        var closed = small.exclusion(scaledEntry, false);
        assertEquals(right + 2, closed.x());
        assertEquals(viewport.top() + 24, closed.y());
        assertEquals(30, closed.w());
        assertEquals(24, closed.h());
        assertTrue(closed.x() + closed.w() <= 320);
        assertEquals(new Rect(16, 6, 288, 168), small.exclusion(scaledEntry, true));
    }

    @Test
    void allFacesFitEvenAtTheMinimumStandardViewport() {
        var panel = AccessLayout.fit(320, 240);
        assertEquals(6, panel.rows());
        assertEquals(44, panel.columnWidth());
        assertEquals(20, panel.mode(5, 3).h());
    }

    @Test
    void eachPageFitsAndHasDisjointClickTargets() {
        for (int width : new int[] {192, 231, 287, 320, 481}) {
            for (int height : new int[] {132, 152, 181, 231, 232, 240, 359}) {
                var panel = AccessLayout.fit(width, height);
                assertTrue(panel.left() >= 4 && panel.top() >= 4);
                assertEquals(0, 6 % panel.rows());
                assertTrue(panel.directionStart() > panel.start());
                assertTrue(panel.directionStart() < panel.modesStart());
                var rects = new ArrayList<Rect>();
                for (int i = 0; i < 3; i++) rects.add(panel.channel(i));
                for (int row = 0; row < panel.rows(); row++) {
                    for (int col = 0; col < 4; col++) rects.add(panel.mode(row, col));
                }
                if (panel.rows() < 6) {
                    rects.add(panel.pageButton(false));
                    rects.add(panel.pageButton(true));
                }
                rects.add(panel.done());
                for (int i = 0; i < rects.size(); i++) {
                    Rect r = rects.get(i);
                    assertTrue(r.w() >= 20 && r.h() >= 20);
                    assertTrue(r.x() >= panel.start() && r.x() + r.w() <= panel.end());
                    assertTrue(
                            r.y() >= panel.top() && r.y() + r.h() <= panel.top() + panel.height());
                    for (Rect other : rects.subList(0, i)) {
                        assertTrue(
                                r.x() + r.w() <= other.x()
                                        || other.x() + other.w() <= r.x()
                                        || r.y() + r.h() <= other.y()
                                        || other.y() + other.h() <= r.y(),
                                () -> r + " intersects " + other);
                    }
                }
            }
        }
    }
}
