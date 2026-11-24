package com.termux.terminal;

/**
 * Pure decisions for per-process startup work and overlay sampling (spec 026 RF-6, RF-7 and RF-8).
 *
 * <p>Every method takes all of its inputs as parameters, including the current time, so the
 * behaviour can be unit tested without Android or a clock. This class has no Android
 * dependencies.</p>
 */
public final class StartupGuard {

    /** Sampling period while a consumer of the {@code /proc} overlay is visible. */
    private static final long ACTIVE_SAMPLE_PERIOD_MS = 1000L;

    /** Sampling period while no consumer of the {@code /proc} overlay is visible. */
    private static final long IDLE_SAMPLE_PERIOD_MS = 2000L;

    private StartupGuard() {
    }

    /**
     * Decide whether the byte-by-byte rootfs verification must run.
     *
     * @param verifiedThisProcess Whether it already ran successfully in this process.
     * @param rootfsVersion       Version identifier of the currently installed rootfs.
     * @param cachedVersion       Version identifier at the time of the last verification.
     * @return {@code true} if verification is needed: it never ran, or the rootfs was upgraded.
     */
    public static boolean shouldVerify(boolean verifiedThisProcess, long rootfsVersion,
            long cachedVersion) {
        return !verifiedThisProcess || rootfsVersion != cachedVersion;
    }

    /**
     * Decide whether immutable install artifacts (linkfix shim, guest timezone) must be probed.
     *
     * @param probedThisProcess Whether the probes already ran in this process.
     * @param rootfsChanged     Whether the rootfs was replaced since the last probe.
     * @return {@code true} if the probes must run again.
     */
    public static boolean shouldProbe(boolean probedThisProcess, boolean rootfsChanged) {
        return !probedThisProcess || rootfsChanged;
    }

    /**
     * Compute the absolute time of the next overlay sample.
     *
     * @param hasConsumer Whether a consumer of the overlay is currently visible.
     * @param nowMs       Current time in milliseconds, supplied by the caller.
     * @return {@code nowMs + 1000} with a consumer, {@code nowMs + 2000} without one.
     */
    public static long nextSampleAtMs(boolean hasConsumer, long nowMs) {
        return nowMs + (hasConsumer ? ACTIVE_SAMPLE_PERIOD_MS : IDLE_SAMPLE_PERIOD_MS);
    }
}
