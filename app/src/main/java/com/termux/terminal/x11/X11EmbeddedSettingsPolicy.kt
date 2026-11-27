package com.termux.terminal.x11

/**
 * Pure rules for applying lorie preferences to the embedded X11 tab (spec 036).
 *
 * The integer constants match `ActivityInfo.SCREEN_ORIENTATION_*` but are
 * declared here so the mapping stays testable without an Android runtime.
 */
object X11EmbeddedSettingsPolicy {

    const val ORIENTATION_AUTO = -1
    const val ORIENTATION_PORTRAIT = 1
    const val ORIENTATION_LANDSCAPE = 0
    const val ORIENTATION_REVERSE_PORTRAIT = 9
    const val ORIENTATION_REVERSE_LANDSCAPE = 8

    /**
     * Maps a lorie `forceOrientation` value to a request orientation constant.
     *
     * @param value Persisted list value, possibly unknown.
     * @return Orientation constant; auto for anything unrecognized.
     */
    fun orientationFor(value: String): Int = when (value) {
        "portrait" -> ORIENTATION_PORTRAIT
        "landscape" -> ORIENTATION_LANDSCAPE
        "reverse portrait" -> ORIENTATION_REVERSE_PORTRAIT
        "reverse landscape" -> ORIENTATION_REVERSE_LANDSCAPE
        else -> ORIENTATION_AUTO
    }

    /**
     * Fullscreen only belongs to an active X11 tab.
     *
     * @param activeIsX11 Whether the active tab is X11.
     * @param pref Persisted `fullscreen` value.
     * @return Whether system bars must be hidden.
     */
    fun fullscreenFor(activeIsX11: Boolean, pref: Boolean): Boolean = activeIsX11 && pref

    /**
     * Extra keys follow the lorie preference on X11 tabs and the app preference
     * everywhere else.
     *
     * @param activeIsX11 Whether the active tab is X11.
     * @param x11Pref Persisted lorie `showAdditionalKbd` value.
     * @param globalPref App-level `shouldShowTerminalToolbar()` value.
     * @return Whether the extra keys bar must be visible.
     */
    fun extraKeysFor(
        activeIsX11: Boolean,
        x11Pref: Boolean,
        globalPref: Boolean
    ): Boolean = if (activeIsX11) x11Pref else globalPref
}
