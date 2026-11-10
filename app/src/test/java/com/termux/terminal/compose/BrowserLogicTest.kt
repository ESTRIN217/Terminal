package com.termux.terminal.compose

import org.junit.Assert.assertEquals
import org.junit.Test

class BrowserLogicTest {

    // --- routeLink: RFC 3986, case-insensitive schemes ---

    @Test
    fun `http scheme internal setting on is a custom tab`() {
        assertEquals(
            BrowserLogic.LinkRoute.CUSTOM_TAB,
            BrowserLogic.routeLink("http://example.com", internalEnabled = true)
        )
    }

    @Test
    fun `http scheme internal setting off is external`() {
        assertEquals(
            BrowserLogic.LinkRoute.EXTERNAL,
            BrowserLogic.routeLink("http://example.com", internalEnabled = false)
        )
    }

    @Test
    fun `https scheme internal setting on is a custom tab`() {
        assertEquals(
            BrowserLogic.LinkRoute.CUSTOM_TAB,
            BrowserLogic.routeLink("https://example.com", internalEnabled = true)
        )
    }

    @Test
    fun `https scheme internal setting off is external`() {
        assertEquals(
            BrowserLogic.LinkRoute.EXTERNAL,
            BrowserLogic.routeLink("https://example.com", internalEnabled = false)
        )
    }

    @Test
    fun `mixed case scheme is treated identically to lowercase`() {
        assertEquals(
            BrowserLogic.LinkRoute.CUSTOM_TAB,
            BrowserLogic.routeLink("HTTPS://example.com", internalEnabled = true)
        )
    }

    @Test
    fun `options list http https only internal`() {
        for (uri in listOf(
            "mailto:root@example.com",
            "file:///etc/hosts",
            "about:blank",
            "content://com.termux/foo",
            "ftp://example.com"
        )) {
            assertEquals(uri, BrowserLogic.LinkRoute.EXTERNAL, BrowserLogic.routeLink(uri, true))
            assertEquals(uri, BrowserLogic.LinkRoute.EXTERNAL, BrowserLogic.routeLink(uri, false))
        }
    }

    @Test
    fun `uppercase no web scheme stays external`() {
        assertEquals(
            BrowserLogic.LinkRoute.EXTERNAL,
            BrowserLogic.routeLink("MAILTO:root@example.com", true)
        )
    }

    @Test
    fun `blank and schemeless go external`() {
        assertEquals(BrowserLogic.LinkRoute.EXTERNAL, BrowserLogic.routeLink("", true))
        assertEquals(BrowserLogic.LinkRoute.EXTERNAL, BrowserLogic.routeLink("   ", true))
        assertEquals(BrowserLogic.LinkRoute.EXTERNAL, BrowserLogic.routeLink("example.com", true))
        assertEquals(BrowserLogic.LinkRoute.EXTERNAL, BrowserLogic.routeLink("example.com", false))
    }
}
