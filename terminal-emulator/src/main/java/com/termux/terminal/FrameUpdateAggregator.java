package com.termux.terminal;

/**
 * Collapses a burst of terminal screen updates into one published frame while preserving the
 * total number of rows the emulator scrolled (spec 026 RF-2).
 *
 * <p>The scroll count matters to the Compose canvas: it shifts a text selection and the scroll
 * offset when new output arrives. Suppressing an intermediate update must not discard its scroll
 * count, so it is accumulated until the frame is actually published.</p>
 */
public final class FrameUpdateAggregator {

    private final ScreenUpdateCoalescer mCoalescer;
    private int mPendingScrollCount;

    /**
     * Create an aggregator.
     *
     * @param enabled Whether updates are coalesced.
     */
    public FrameUpdateAggregator(boolean enabled) {
        mCoalescer = new ScreenUpdateCoalescer(enabled);
    }

    /**
     * Register an update and decide whether a frame must be scheduled.
     *
     * @param scrollCount Rows the emulator scrolled for this update.
     * @return {@code true} if the caller should schedule one frame, {@code false} if a frame is
     *         already pending and this update's scroll count has been accumulated into it.
     */
    public boolean onUpdate(int scrollCount) {
        mPendingScrollCount += scrollCount;
        return mCoalescer.requestUpdate();
    }

    /**
     * Return the accumulated scroll count and release the latch. Call this when the scheduled
     * frame is published so later updates can schedule a fresh frame.
     *
     * @return The sum of all scroll counts accumulated since the previous publication.
     */
    public int consumePendingScrollCount() {
        int total = mPendingScrollCount;
        mPendingScrollCount = 0;
        mCoalescer.onFrameDrawn();
        return total;
    }

    /**
     * Clear the latch and the accumulated scroll count when a session is closed.
     */
    public void reset() {
        mCoalescer.reset();
        mPendingScrollCount = 0;
    }
}
