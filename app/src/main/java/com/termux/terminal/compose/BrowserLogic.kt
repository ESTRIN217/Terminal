package com.termux.terminal.compose

/**
 * Pure helpers for opening links (spec 025).
 *
 * Deterministic and UI-free so they run in plain JUnit (see [BrowserLogicTest]);
 * link taps, the More-menu and the drawer all route through [routeLink].
 */
object BrowserLogic {

    /** Where a tapped link goes (spec 025 RF-1..RF-4). */
    enum class LinkRoute {
        /** A Custom Tab of the system browser (androidx.browser), not a session tab. */
        CUSTOM_TAB,

        /** The previous behavior: hand the URI to the system (ACTION_VIEW). */
        EXTERNAL
    }

    /**
     * Decide whether a link opens in a Custom Tab or is delegated to the system.
     *
     * Only http/https follow the user setting (RF-1/RF-3); every other scheme —
     * including blank or scheme-less URIs — goes external (RF-4).
     *
     * @param uri the URI as printed/tapped in the terminal or chosen in the More-menu
     * @param internalEnabled whether the "open links in a Custom Tab" preference is on
     * @return the route for the URI
     */
    fun routeLink(uri: String, internalEnabled: Boolean): LinkRoute {
        val scheme = schemeOf(uri)
        return if (scheme in listOf("http", "https") && internalEnabled) {
            LinkRoute.CUSTOM_TAB
        } else {
            LinkRoute.EXTERNAL
        }
    }

    /**
     * Lowercased scheme part of {@code uri} ("", "http", "mailto"…). Case-insensitive
     * (RF schemes are, RFC 3986 §3.1).
     */
    private fun schemeOf(uri: String): String {
        val colon = uri.trim().indexOf(':')
        if (colon <= 0) return ""
        return uri.trim().take(colon).lowercase()
    }
}
