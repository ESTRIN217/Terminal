package com.termux.terminal;

/**
 * Decides which kind of repaint each cursor blink event needs (spec 027 RF-1, RF-2 and RF-5).
 *
 * <p>A blink tick only repaints the cursor cell. Stopping the blinker emits exactly one full
 * redraw so the cell is restored even if no further output arrives. New output consumes that
 * pending final redraw because it causes a full redraw anyway.</p>
 */
public final class CursorBlinkPolicy {

    private boolean mFinalRedrawPending;

    /**
     * Register a blink tick.
     *
     * @return {@code true} if a cell repaint should be scheduled.
     */
    public boolean onBlink() {
        return !mFinalRedrawPending;
    }

    /**
     * Register that the blinker stopped.
     *
     * @return {@code true} only the first time, when the final full redraw must run.
     */
    public boolean onStop() {
        if (mFinalRedrawPending) return false;
        mFinalRedrawPending = true;
        return true;
    }

    /**
     * Register new terminal output.
     *
     * @return {@code true} always: a full redraw is needed, consuming any pending final redraw.
     */
    public boolean onOutput() {
        mFinalRedrawPending = false;
        return true;
    }

    /**
     * Clear the pending state when the session or view is reinitialized.
     */
    public void reset() {
        mFinalRedrawPending = false;
    }
}
