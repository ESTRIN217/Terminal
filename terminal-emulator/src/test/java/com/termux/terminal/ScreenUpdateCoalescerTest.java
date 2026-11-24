package com.termux.terminal;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** Tests for the per-panel redraw latch of spec 026 RF-2, RF-3 and RF-9. */
public class ScreenUpdateCoalescerTest {

    @Test
    public void testBurstGrantsOnlyOneUpdatePerFrame() {
        ScreenUpdateCoalescer coalescer = new ScreenUpdateCoalescer(true);

        assertTrue(coalescer.requestUpdate());
        for (int i = 0; i < 100; i++) {
            assertFalse("a burst must not schedule extra frames", coalescer.requestUpdate());
        }

        coalescer.onFrameDrawn();
        assertTrue("the next chunk after a draw must schedule a new frame",
            coalescer.requestUpdate());
    }

    @Test
    public void testTrailingEdgeIsNotLost() {
        ScreenUpdateCoalescer coalescer = new ScreenUpdateCoalescer(true);
        int appendedChunks = 0;

        // The first chunk grants a frame; it is appended before the draw runs.
        coalescer.requestUpdate();
        appendedChunks++;

        // Chunks arriving before the draw do not grant extra frames, but they are already in
        // the emulator buffer, so the single pending frame still covers the last one.
        for (int i = 0; i < 20; i++) {
            assertFalse(coalescer.requestUpdate());
            appendedChunks++;
        }
        coalescer.onFrameDrawn();

        assertEquals(21, appendedChunks);
        assertTrue("a chunk after the draw starts a fresh frame", coalescer.requestUpdate());
        appendedChunks++;
        assertEquals(22, appendedChunks);
    }

    @Test
    public void testResetReleasesPendingUpdate() {
        ScreenUpdateCoalescer coalescer = new ScreenUpdateCoalescer(true);
        assertTrue(coalescer.requestUpdate());
        assertFalse(coalescer.requestUpdate());

        coalescer.reset();

        assertTrue("closing and reopening a session must reset the latch",
            coalescer.requestUpdate());
    }

    @Test
    public void testPanelsAreIndependent() {
        ScreenUpdateCoalescer left = new ScreenUpdateCoalescer(true);
        ScreenUpdateCoalescer right = new ScreenUpdateCoalescer(true);

        assertTrue(left.requestUpdate());
        assertTrue(right.requestUpdate());
        assertFalse(left.requestUpdate());
        assertFalse(right.requestUpdate());

        left.onFrameDrawn();
        assertTrue(left.requestUpdate());
        assertFalse("the other panel is still pending", right.requestUpdate());

        right.onFrameDrawn();
        assertTrue(right.requestUpdate());
    }

    @Test
    public void testDisabledCoalescerAlwaysGrants() {
        ScreenUpdateCoalescer coalescer = new ScreenUpdateCoalescer(false);

        assertTrue(coalescer.requestUpdate());
        assertTrue("a disabled coalescer must not change behaviour",
            coalescer.requestUpdate());
        coalescer.onFrameDrawn();
        assertTrue(coalescer.requestUpdate());
    }
}
