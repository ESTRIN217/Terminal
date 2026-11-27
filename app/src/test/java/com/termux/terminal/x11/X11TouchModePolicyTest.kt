package com.termux.terminal.x11

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Pure touch-mode rules for embedded X11 tabs (spec 038 RNF-1). */
class X11TouchModePolicyTest {

    @Test
    fun mapsPreferenceToModeWithSafeFallback() {
        assertEquals(X11TouchModePolicy.TRACKPAD, X11TouchModePolicy.modeFor("1"))
        assertEquals(X11TouchModePolicy.SIMULATED, X11TouchModePolicy.modeFor("2"))
        assertEquals(X11TouchModePolicy.DIRECT, X11TouchModePolicy.modeFor("3"))
        assertEquals(X11TouchModePolicy.DIRECT, X11TouchModePolicy.modeFor("9"))
        assertEquals(X11TouchModePolicy.DIRECT, X11TouchModePolicy.modeFor("nope"))
    }

    @Test
    fun recognisesTapOnlyForShortStillGestures() {
        assertTrue(X11TouchModePolicy.isTap(totalDx = 3, totalDy = 2, downMs = 120))
        assertFalse(X11TouchModePolicy.isTap(totalDx = 30, totalDy = 0, downMs = 120))
        assertFalse(X11TouchModePolicy.isTap(totalDx = 0, totalDy = 30, downMs = 120))
        assertFalse(X11TouchModePolicy.isTap(totalDx = 3, totalDy = 2, downMs = 500))
    }

    @Test
    fun scalesDeltasOnlyForScaledResolution() {
        assertEquals(10f, X11TouchModePolicy.scaleDelta(10f, 100, nativeResolution = false), 0.001f)
        assertEquals(5f, X11TouchModePolicy.scaleDelta(10f, 200, nativeResolution = false), 0.001f)
        assertEquals(10f, X11TouchModePolicy.scaleDelta(10f, 200, nativeResolution = true), 0.001f)
        assertEquals(10f, X11TouchModePolicy.scaleDelta(10f, 0, nativeResolution = false), 0.001f)
    }
}
