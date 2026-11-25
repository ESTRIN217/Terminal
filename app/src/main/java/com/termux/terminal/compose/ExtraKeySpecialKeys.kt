package com.termux.terminal.compose

/**
 * App-level actions that an extra key can trigger instead of sending a key to the session.
 *
 * These are the keys intercepted by `handleExtraKeysSpecialKey` in `TermuxMainScreen`. Keeping
 * the mapping in a pure object makes it testable with plain JUnit (no Android, no Compose).
 */
enum class ExtraKeySpecialAction {
    /** Toggle the soft keyboard. */
    KEYBOARD,

    /** Open or close the navigation drawer. */
    DRAWER,

    /** Paste the clipboard into the active terminal. */
    PASTE,

    /** Toggle auto-scroll of the active terminal. */
    SCROLL,

    /** Open the terminal "More" sheet. */
    MORE,

    /** Toggle the two-pane split view. */
    SPLIT,

    /** Not a special key: send it to the active session. */
    NONE
}

/**
 * Resolves an extra-key name to its app-level action.
 *
 * A name with a sticky-modifier prefix (for example `CTRL DRAWER`) is a macro and is never a
 * special action, matching the classic Termux behaviour.
 */
object ExtraKeySpecialKeys {
    /**
     * @param key The extra-key identifier, possibly expanded into a macro by a sticky modifier
     * @return The matching action, or [ExtraKeySpecialAction.NONE] for ordinary keys
     */
    fun actionFor(key: String): ExtraKeySpecialAction = when (key) {
        "KEYBOARD" -> ExtraKeySpecialAction.KEYBOARD
        "DRAWER" -> ExtraKeySpecialAction.DRAWER
        "PASTE" -> ExtraKeySpecialAction.PASTE
        "SCROLL" -> ExtraKeySpecialAction.SCROLL
        "MORE" -> ExtraKeySpecialAction.MORE
        "SPLIT" -> ExtraKeySpecialAction.SPLIT
        else -> ExtraKeySpecialAction.NONE
    }
}
