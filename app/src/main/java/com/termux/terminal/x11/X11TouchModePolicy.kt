package com.termux.terminal.x11

/**
 * Pure rules for touch input in the embedded X11 tab (spec 038). No Android or
 * lorie types are referenced so the gesture thresholds stay unit-testable.
 */
object X11TouchModePolicy {
    const val TRACKPAD = 1
    const val SIMULATED = 2
    const val DIRECT = 3

    private const val TAP_MAX_DISTANCE_DP = 8
    private const val TAP_MAX_MS = 300L
    private const val MIN_SCALE = 30
    private const val MAX_SCALE = 300

    /**
     * Maps the persisted `touchMode` list value to a mode. Unknown values fall
     * back to direct touch, which is the historical embedded behaviour.
     *
     * @param pref Persisted value ("1", "2" or "3").
     * @return One of [TRACKPAD], [SIMULATED] or [DIRECT].
     */
    fun modeFor(pref: String): Int = when (pref.toIntOrNull()) {
        TRACKPAD -> TRACKPAD
        SIMULATED -> SIMULATED
        else -> DIRECT
    }

    /**
     * A short, still gesture is a click rather than a drag.
     *
     * @param totalDx Accumulated horizontal movement in dp.
     * @param totalDy Accumulated vertical movement in dp.
     * @param downMs Time since the finger went down.
     * @return True when the gesture should be treated as a tap.
     */
    fun isTap(totalDx: Int, totalDy: Int, downMs: Long): Boolean =
        kotlin.math.abs(totalDx) <= TAP_MAX_DISTANCE_DP &&
            kotlin.math.abs(totalDy) <= TAP_MAX_DISTANCE_DP &&
            downMs in 0..TAP_MAX_MS

    /**
     * Converts a finger delta into a pointer delta. In native resolution the
     * X viewport matches the view, so no scaling is applied.
     *
     * @param delta Raw delta in view pixels.
     * @param displayScale Persisted display scale percentage.
     * @param nativeResolution Whether resolution mode is native.
     * @return Delta to send to the X server.
     */
    fun scaleDelta(delta: Float, displayScale: Int, nativeResolution: Boolean): Float {
        if (nativeResolution || displayScale <= 0) return delta
        // Lorie computes the X viewport as viewWidth * 100 / scale, so one
        // view pixel becomes 100 / scale X pixels.
        val scale = displayScale.coerceIn(MIN_SCALE, MAX_SCALE).toFloat()
        return delta * 100f / scale
    }
}
