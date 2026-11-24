package com.termux.terminal;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** Tests for the shared cursor-cell geometry of spec 027 RF-1 to RF-3. */
public class CursorCellBoundsTest {

    @Test
    public void testVisibleCell() {
        CursorCellBounds bounds = CursorCellBounds.forCursor(
            3, 5, 0, 24, 80, 10, 20f, 4f, 1);

        assertTrue(bounds.isOnScreen());
        assertEquals(5, bounds.rowToRender());
        assertEquals(30f, bounds.left(), 0f);
        assertEquals(40f, bounds.right(), 0f);
        assertEquals(104f, bounds.top(), 0f);
        assertEquals(124f, bounds.bottom(), 0f);
    }

    @Test
    public void testWideGlyphSpansTwoCells() {
        CursorCellBounds bounds = CursorCellBounds.forCursor(
            3, 5, 0, 24, 80, 10, 20f, 4f, 2);

        assertTrue(bounds.isOnScreen());
        assertEquals(30f, bounds.left(), 0f);
        assertEquals(50f, bounds.right(), 0f);
    }

    @Test
    public void testScrolledTopRowShiftsVerticalPosition() {
        CursorCellBounds bounds = CursorCellBounds.forCursor(
            0, 12, 10, 24, 80, 10, 20f, 4f, 1);

        assertTrue(bounds.isOnScreen());
        assertEquals(12, bounds.rowToRender());
        assertEquals(44f, bounds.top(), 0f);
        assertEquals(64f, bounds.bottom(), 0f);
    }

    @Test
    public void testOffScreenCursor() {
        CursorCellBounds above = CursorCellBounds.forCursor(
            0, 5, 10, 24, 80, 10, 20f, 4f, 1);
        assertFalse(above.isOnScreen());
        assertEquals(-1, above.rowToRender());

        CursorCellBounds below = CursorCellBounds.forCursor(
            0, 40, 10, 24, 80, 10, 20f, 4f, 1);
        assertFalse(below.isOnScreen());

        CursorCellBounds outsideColumns = CursorCellBounds.forCursor(
            80, 12, 10, 24, 80, 10, 20f, 4f, 1);
        assertFalse(outsideColumns.isOnScreen());
    }
}
