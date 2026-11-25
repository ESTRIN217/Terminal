package com.termux.terminal.compose

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Unit tests for the pure mapping from extra-key names to app-level actions.
 *
 * Plain JUnit (no Robolectric): the resolver must not depend on Android or Compose.
 */
class ExtraKeySpecialKeysTest {

    @Test
    fun actionFor_mapsEverySpecialKey() {
        assertEquals(ExtraKeySpecialAction.KEYBOARD, ExtraKeySpecialKeys.actionFor("KEYBOARD"))
        assertEquals(ExtraKeySpecialAction.DRAWER, ExtraKeySpecialKeys.actionFor("DRAWER"))
        assertEquals(ExtraKeySpecialAction.PASTE, ExtraKeySpecialKeys.actionFor("PASTE"))
        assertEquals(ExtraKeySpecialAction.SCROLL, ExtraKeySpecialKeys.actionFor("SCROLL"))
        assertEquals(ExtraKeySpecialAction.MORE, ExtraKeySpecialKeys.actionFor("MORE"))
        assertEquals(ExtraKeySpecialAction.SPLIT, ExtraKeySpecialKeys.actionFor("SPLIT"))
    }

    @Test
    fun actionFor_unknownOrPrefixedKey_isNone() {
        assertEquals(ExtraKeySpecialAction.NONE, ExtraKeySpecialKeys.actionFor("ESC"))
        // A sticky modifier expands the key into a macro, which is never a special action.
        assertEquals(ExtraKeySpecialAction.NONE, ExtraKeySpecialKeys.actionFor("CTRL DRAWER"))
        assertEquals(ExtraKeySpecialAction.NONE, ExtraKeySpecialKeys.actionFor(""))
    }
}
