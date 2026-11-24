package com.termux.terminal.compose

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

/** Regression tests for palette equality (spec 026 RF-4). */
class TerminalPaletteTest {

    @Test
    fun `equal scheme contents are equal regardless of array identity`() {
        val first = TerminalPalette(0xFF000000.toInt(), 0xFFFFFFFF.toInt(), 0xFF00FF00.toInt(),
            intArrayOf(1, 2, 3))
        val second = TerminalPalette(0xFF000000.toInt(), 0xFFFFFFFF.toInt(), 0xFF00FF00.toInt(),
            intArrayOf(1, 2, 3))

        assertNotEquals(first.scheme, second.scheme)
        assertEquals(first, second)
        assertEquals(first.hashCode(), second.hashCode())
    }

    @Test
    fun `different scheme contents are not equal`() {
        val first = TerminalPalette(0xFF000000.toInt(), 0xFFFFFFFF.toInt(), 0xFF00FF00.toInt(),
            intArrayOf(1, 2, 3))
        val second = TerminalPalette(0xFF000000.toInt(), 0xFFFFFFFF.toInt(), 0xFF00FF00.toInt(),
            intArrayOf(1, 2, 4))

        assertNotEquals(first, second)
    }

    @Test
    fun `palettes without scheme stay equal`() {
        val first = TerminalPalette(0xFF000000.toInt(), 0xFFFFFFFF.toInt(), 0xFF00FF00.toInt())
        val second = TerminalPalette(0xFF000000.toInt(), 0xFFFFFFFF.toInt(), 0xFF00FF00.toInt())

        assertEquals(first, second)
    }
}
