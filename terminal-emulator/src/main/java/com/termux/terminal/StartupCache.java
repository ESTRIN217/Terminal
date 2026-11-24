package com.termux.terminal;

/**
 * Per-process state for the startup work of spec 026 RF-6, RF-7 and RF-8.
 *
 * <p>Wraps the pure decisions in {@link StartupGuard} with the small amount of state needed to
 * remember whether the rootfs was verified and the immutable install artifacts were probed. It has
 * no Android dependencies and is safe to call from multiple threads.</p>
 */
public final class StartupCache {

    private boolean mVerified;
    private long mCachedVersion;
    private boolean mProbed;
    private boolean mRootfsChanged;

    /**
     * Decide whether the rootfs must be verified for the given version, remembering the result.
     *
     * @param rootfsVersion Version identifier of the installed rootfs.
     * @return {@code true} if verification must run now.
     */
    public synchronized boolean shouldVerify(long rootfsVersion) {
        if (!StartupGuard.shouldVerify(mVerified, rootfsVersion, mCachedVersion)) return false;
        mVerified = true;
        mCachedVersion = rootfsVersion;
        return true;
    }

    /**
     * Decide whether immutable install artifacts must be probed, remembering the result.
     *
     * @return {@code true} if the probes must run now.
     */
    public synchronized boolean shouldProbe() {
        if (!StartupGuard.shouldProbe(mProbed, mRootfsChanged)) return false;
        mProbed = true;
        mRootfsChanged = false;
        return true;
    }

    /**
     * Mark that the rootfs was replaced, so the next probe and verification must run again.
     */
    public synchronized void noteRootfsChanged() {
        mRootfsChanged = true;
    }

    /**
     * Compute the next sample time for the {@code /proc} overlay.
     *
     * @param hasConsumer Whether a consumer of the overlay is visible.
     * @param nowMs       Current time in milliseconds, supplied by the caller.
     * @return The absolute time of the next sample.
     */
    public long nextSampleAtMs(boolean hasConsumer, long nowMs) {
        return StartupGuard.nextSampleAtMs(hasConsumer, nowMs);
    }

    /**
     * Clear all cached state, for example after a rootfs upgrade.
     */
    public synchronized void reset() {
        mVerified = false;
        mCachedVersion = 0;
        mProbed = false;
        mRootfsChanged = false;
    }
}
