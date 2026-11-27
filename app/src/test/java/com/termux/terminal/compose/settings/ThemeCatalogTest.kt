package com.termux.terminal.compose.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Pure theme catalog tests (spec 037 RNF-1). No Android runtime needed. */
class ThemeCatalogTest {

    @Test
    fun hasAllRequestedThemesWithUniqueIds() {
        assertEquals(10, ThemeCatalog.themes.size)
        assertEquals(
            10,
            ThemeCatalog.themes.map { it.id }.toSet().size
        )
        assertTrue(ThemeCatalog.themes.any { it.id == ThemeCatalog.BLACK_AMOLED })
        assertTrue(ThemeCatalog.themes.any { it.id == ThemeCatalog.MD3_EXPRESSIVE })
    }

    @Test
    fun terminalSchemesAreCompleteOrExplicitlyDerived() {
        ThemeCatalog.themes.forEach { theme ->
            val scheme = theme.terminalScheme
            if (scheme != null) assertEquals(16, scheme.size)
        }
        assertNull(ThemeCatalog.themeFor(ThemeCatalog.MD3_EXPRESSIVE).terminalScheme)
        assertNull(ThemeCatalog.themeFor(ThemeCatalog.LIGHT).terminalScheme)
        assertNotNull(ThemeCatalog.themeFor(ThemeCatalog.DRACULA).terminalScheme)
    }

    @Test
    fun customSchemeWinsAndUnknownIdFallsBackToDynamic() {
        assertEquals(0xFF010203.toInt(), ThemeCatalog.paletteFor("nope", intArrayOf(0xFF010203.toInt()))!![0])
        assertNull(ThemeCatalog.paletteFor("nope", null))
        assertEquals(
            ThemeCatalog.themeFor(ThemeCatalog.NORD).terminalScheme,
            ThemeCatalog.paletteFor(ThemeCatalog.NORD, null)
        )
    }

    @Test
    fun amoledUsesPureBlackBackground() {
        val theme = ThemeCatalog.themeFor(ThemeCatalog.BLACK_AMOLED)
        assertEquals(0xFF000000.toInt(), theme.colors.background)
        assertEquals(0xFF000000.toInt(), theme.colors.surface)
        assertEquals(0xFF000000.toInt(), theme.terminalScheme!![0])
    }

    @Test
    fun darkThemeContainersStayCloseToBackground() {
        ThemeCatalog.themes
            .filter { it.id != ThemeCatalog.LIGHT && it.id != ThemeCatalog.MD3_EXPRESSIVE }
            .forEach { theme ->
                val background = brightness(theme.colors.background)
                val container = brightness(theme.colors.surfaceVariant)
                val text = brightness(theme.colors.onSurface)
                assertTrue("${theme.id}: container must stay dark", container < text)
                assertTrue("${theme.id}: container too light", container - background < 40)
            }
    }

    private fun brightness(color: Int): Int {
        val r = (color shr 16) and 0xFF
        val g = (color shr 8) and 0xFF
        val b = color and 0xFF
        return (r * 299 + g * 587 + b * 114) / 1000
    }

    @Test
    fun colorMixingKeepsOpaqueAlpha() {
        val mixed = ThemeCatalog.mix(0xFFFFFFFF.toInt(), 0xFF000000.toInt(), 0.5f)
        assertEquals(0xFF808080.toInt(), mixed)
    }
}
