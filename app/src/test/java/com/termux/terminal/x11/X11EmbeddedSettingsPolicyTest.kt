package com.termux.terminal.x11

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Tests for the pure X11 embedded-effect rules (spec 036 RNF-1). */
class X11EmbeddedSettingsPolicyTest {

    @Test
    fun mapsEveryOrientationIncludingUnknown() {
        assertEquals(
            X11EmbeddedSettingsPolicy.ORIENTATION_AUTO,
            X11EmbeddedSettingsPolicy.orientationFor("auto")
        )
        assertEquals(
            X11EmbeddedSettingsPolicy.ORIENTATION_PORTRAIT,
            X11EmbeddedSettingsPolicy.orientationFor("portrait")
        )
        assertEquals(
            X11EmbeddedSettingsPolicy.ORIENTATION_LANDSCAPE,
            X11EmbeddedSettingsPolicy.orientationFor("landscape")
        )
        assertEquals(
            X11EmbeddedSettingsPolicy.ORIENTATION_REVERSE_PORTRAIT,
            X11EmbeddedSettingsPolicy.orientationFor("reverse portrait")
        )
        assertEquals(
            X11EmbeddedSettingsPolicy.ORIENTATION_REVERSE_LANDSCAPE,
            X11EmbeddedSettingsPolicy.orientationFor("reverse landscape")
        )
        assertEquals(
            X11EmbeddedSettingsPolicy.ORIENTATION_AUTO,
            X11EmbeddedSettingsPolicy.orientationFor("9")
        )
    }

    @Test
    fun fullscreenOnlyAppliesToTheActiveX11Tab() {
        assertFalse(X11EmbeddedSettingsPolicy.fullscreenFor(activeIsX11 = false, pref = true))
        assertTrue(X11EmbeddedSettingsPolicy.fullscreenFor(activeIsX11 = true, pref = true))
        assertFalse(X11EmbeddedSettingsPolicy.fullscreenFor(activeIsX11 = true, pref = false))
    }

    @Test
    fun extraKeysUseX11PreferenceOnlyForX11Tabs() {
        assertTrue(
            X11EmbeddedSettingsPolicy.extraKeysFor(
                activeIsX11 = true, x11Pref = true, globalPref = false
            )
        )
        assertFalse(
            X11EmbeddedSettingsPolicy.extraKeysFor(
                activeIsX11 = true, x11Pref = false, globalPref = true
            )
        )
        assertTrue(
            X11EmbeddedSettingsPolicy.extraKeysFor(
                activeIsX11 = false, x11Pref = false, globalPref = true
            )
        )
        assertFalse(
            X11EmbeddedSettingsPolicy.extraKeysFor(
                activeIsX11 = false, x11Pref = true, globalPref = false
            )
        )
    }
}
