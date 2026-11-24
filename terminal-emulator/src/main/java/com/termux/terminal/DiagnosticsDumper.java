package com.termux.terminal;

/**
 * Throttles the periodic logcat dump of {@link RenderMetrics} (spec 026 RF-1).
 *
 * <p>The clock is supplied by the caller so the schedule is testable without Android. No strings
 * or preferences are added: diagnostics are visible only through {@code Logger} in debug builds.</p>
 */
public final class DiagnosticsDumper {

    private final long mIntervalMs;
    private long mLastDumpMs;

    /**
     * Create a dumper.
     *
     * @param intervalMs Minimum milliseconds between two dumps.
     */
    public DiagnosticsDumper(long intervalMs) {
        mIntervalMs = intervalMs;
    }

    /**
     * Decide whether a dump is due at the given time.
     *
     * @param nowMs Current time in milliseconds, supplied by the caller.
     * @return {@code true} on the first call and once per interval afterwards.
     */
    public boolean shouldDump(long nowMs) {
        if (mLastDumpMs == 0L || nowMs - mLastDumpMs >= mIntervalMs) {
            mLastDumpMs = nowMs;
            return true;
        }
        return false;
    }

    /**
     * Forget the last dump time, for example when the activity is recreated.
     */
    public void reset() {
        mLastDumpMs = 0L;
    }
}
