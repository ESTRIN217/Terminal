package com.termux.terminal;

/**
 * Per-panel latch that collapses a burst of screen updates into at most one frame (spec 026 RF-2,
 * RF-3 and RF-9).
 *
 * <p>A caller invokes {@link #requestUpdate()} whenever new output has been appended. Only the
 * first call while no frame is pending returns {@code true}, so the view should schedule a redraw.
 * The view calls {@link #onFrameDrawn()} once its draw pass finishes, releasing the latch.</p>
 *
 * <p>The trailing edge is safe: output appended while a frame is pending is already in the emulator
 * buffer when the draw runs, so the last chunk of a burst is always painted. Output appended after
 * the draw finds the latch free and schedules a fresh frame.</p>
 *
 * <p>Use one instance per panel so independent splits cannot suppress each other. This is a plain
 * Java class with no Android dependencies and is safe to call from multiple threads.</p>
 */
public final class ScreenUpdateCoalescer {

    private final boolean mEnabled;
    private boolean mScheduled;

    /**
     * Create a coalescer.
     *
     * @param enabled Whether updates are coalesced. A disabled coalescer always grants a frame,
     *                preserving the uncoalesced behaviour.
     */
    public ScreenUpdateCoalescer(boolean enabled) {
        mEnabled = enabled;
    }

    /**
     * Request a screen update after output has been appended.
     *
     * @return {@code true} when a redraw should be scheduled, {@code false} when one is already
     *         pending and the current draw will cover this output.
     */
    public synchronized boolean requestUpdate() {
        if (!mEnabled) return true;
        if (mScheduled) return false;
        mScheduled = true;
        return true;
    }

    /**
     * Release the latch after the draw pass has consumed the pending output.
     */
    public synchronized void onFrameDrawn() {
        if (mEnabled) mScheduled = false;
    }

    /**
     * Clear the latch when the owning panel or session is closed.
     */
    public synchronized void reset() {
        if (mEnabled) mScheduled = false;
    }
}
