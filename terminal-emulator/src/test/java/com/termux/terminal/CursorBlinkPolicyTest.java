package com.termux.terminal;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** Tests for the blink repaint decisions of spec 027 RF-1, RF-2 and RF-5. */
public class CursorBlinkPolicyTest {

    @Test
    public void testBlinkUsesCellRepaintUntilStopped() {
        CursorBlinkPolicy policy = new CursorBlinkPolicy();

        assertTrue(policy.onBlink());
        assertTrue(policy.onBlink());

        assertTrue("stopping the blinker needs one final full redraw", policy.onStop());
        assertFalse("only one final full redraw", policy.onStop());
        assertFalse("no blink ticks after stopping", policy.onBlink());
    }

    @Test
    public void testOutputConsumesPendingFinalRedraw() {
        CursorBlinkPolicy policy = new CursorBlinkPolicy();
        assertTrue(policy.onStop());

        assertTrue("output always needs a full redraw", policy.onOutput());
        assertTrue("the consumed stop may be issued again later", policy.onStop());
    }

    @Test
    public void testResetClearsPendingStop() {
        CursorBlinkPolicy policy = new CursorBlinkPolicy();
        assertTrue(policy.onStop());

        policy.reset();

        assertTrue(policy.onBlink());
        assertTrue(policy.onStop());
    }
}
