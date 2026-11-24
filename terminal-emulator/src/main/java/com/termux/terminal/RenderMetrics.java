package com.termux.terminal;

/**
 * Plain diagnostic counters for the redraw and startup paths (spec 026 RF-1 and RF-5).
 *
 * <p>The class has no Android dependencies so it can be unit tested with plain JUnit. Counters are
 * synchronized because they are written from the pty reader, the main thread, the Compose draw
 * scope and the overlay sampler. When {@code enabled} is false every mutator is a no-op, so release
 * builds pay no cost.</p>
 */
public final class RenderMetrics {

    /** Shared diagnostics sink for renderers and startup paths. Off by default. */
    public static final RenderMetrics INSTANCE = new RenderMetrics(false);

    private volatile boolean mEnabled;

    private long mOutputChunks;
    private long mHandledUpdates;
    private long mFullRedraws;
    private long mCursorRedraws;
    private long mPtyWakeups;
    private long mRootfsVerifications;
    private long mStartupProbes;
    private long mSamplerTicks;
    private long mUrlScans;
    private long mPlacementScans;
    private long mRenderTotalUs;
    private long mRenderMaxUs;

    /**
     * Create a metrics collector.
     *
     * @param enabled Whether counters should be recorded. Disabled collectors are a no-op.
     */
    public RenderMetrics(boolean enabled) {
        mEnabled = enabled;
    }

    /**
     * Enable or disable recording at runtime. Diagnostics stay off in release builds.
     *
     * @param enabled Whether counters should be recorded.
     */
    public void setEnabled(boolean enabled) {
        mEnabled = enabled;
    }

    /**
     * @return Whether this collector records counters.
     */
    public boolean isEnabled() {
        return mEnabled;
    }

    /**
     * Record one chunk read from the pty.
     */
    public synchronized void onOutputChunk() {
        if (mEnabled) mOutputChunks++;
    }

    /**
     * Record one main-thread handler pass that appended output.
     */
    public synchronized void onHandledUpdate() {
        if (mEnabled) mHandledUpdates++;
    }

    /**
     * Record a repaint of the whole terminal grid.
     */
    public synchronized void onFullRedraw() {
        if (mEnabled) mFullRedraws++;
    }

    /**
     * Record a repaint limited to the cursor cell.
     */
    public synchronized void onCursorRedraw() {
        if (mEnabled) mCursorRedraws++;
    }

    /**
     * Record one wakeup posted to the main thread by the pty reader.
     */
    public synchronized void onPtyWakeup() {
        if (mEnabled) mPtyWakeups++;
    }

    /**
     * Record one byte-by-byte verification of the installed rootfs.
     */
    public synchronized void onRootfsVerification() {
        if (mEnabled) mRootfsVerifications++;
    }

    /**
     * Record one filesystem probe for an immutable install artifact.
     */
    public synchronized void onStartupProbe() {
        if (mEnabled) mStartupProbes++;
    }

    /**
     * Record one sampling tick of the {@code /proc} overlay.
     */
    public synchronized void onSamplerTick() {
        if (mEnabled) mSamplerTicks++;
    }

    /**
     * Record one URL fingerprint scan. Disabled features must not call this.
     */
    public synchronized void onUrlScan() {
        if (mEnabled) mUrlScans++;
    }

    /**
     * Record one image placement scan. Disabled features must not call this.
     */
    public synchronized void onPlacementScan() {
        if (mEnabled) mPlacementScans++;
    }

    /**
     * Record the duration of one render pass.
     *
     * @param elapsedNs Elapsed render time in nanoseconds.
     */
    public synchronized void onRenderCompleted(long elapsedNs) {
        if (!mEnabled || elapsedNs < 0) return;
        long elapsedUs = elapsedNs / 1000L;
        mRenderTotalUs += elapsedUs;
        if (elapsedUs > mRenderMaxUs) mRenderMaxUs = elapsedUs;
    }

    /**
     * Return all counters as a stable, testable {@code key=value} string and reset them to zero.
     *
     * @return The snapshot of all counters, in a fixed field order.
     */
    public synchronized String dumpAndReset() {
        String dump = "chunks=" + mOutputChunks
            + ",handled=" + mHandledUpdates
            + ",redraws=" + mFullRedraws
            + ",cursorRedraws=" + mCursorRedraws
            + ",ptyWakeups=" + mPtyWakeups
            + ",rootfsVerifications=" + mRootfsVerifications
            + ",startupProbes=" + mStartupProbes
            + ",samplerTicks=" + mSamplerTicks
            + ",urlScans=" + mUrlScans
            + ",placementScans=" + mPlacementScans
            + ",renderTotalUs=" + mRenderTotalUs
            + ",renderMaxUs=" + mRenderMaxUs;
        resetLocked();
        return dump;
    }

    private void resetLocked() {
        mOutputChunks = 0;
        mHandledUpdates = 0;
        mFullRedraws = 0;
        mCursorRedraws = 0;
        mPtyWakeups = 0;
        mRootfsVerifications = 0;
        mStartupProbes = 0;
        mSamplerTicks = 0;
        mUrlScans = 0;
        mPlacementScans = 0;
        mRenderTotalUs = 0;
        mRenderMaxUs = 0;
    }
}
