package com.termux.terminal.compose

import android.app.Activity
import android.content.ActivityNotFoundException
import android.net.Uri
import android.widget.Toast
import androidx.browser.customtabs.CustomTabsIntent
import com.termux.R
import com.termux.shared.logger.Logger

/**
 * Opens links in a Custom Tab of the system browser (spec 025, RF-1/RF-2/RF-5).
 *
 * The Custom Tab is owned by the system browser (its own UID, cookies, logout state), so
 * nothing is persisted in this app and it does not enter the session tab system. If no
 * browser can handle the intent, the user gets a short toast instead of a crash (RF-2).
 */
object CustomTabsOpener {

    private const val LOG_TAG = "CustomTabsOpener"

    /** Initial URL of the drawer "open browser" action (spec 025 RF-5). */
    const val DRAWER_URL = "https://www.google.com"

    /**
     * Launch a Custom Tab pointing at [uri].
     *
     * @param activity the calling activity (the Custom Tab returns to it with back)
     * @param uri target URI (routed by the caller via [BrowserLogic.routeLink])
     * @return true if the intent was launched, false when no handler exists
     */
    fun open(activity: Activity, uri: String): Boolean {
        return try {
            CustomTabsIntent.Builder().build().launchUrl(activity, Uri.parse(uri))
            true
        } catch (e: ActivityNotFoundException) {
            Logger.logWarn(LOG_TAG, "No browser available for $uri")
            Toast.makeText(activity, R.string.links_open_no_browser, Toast.LENGTH_SHORT).show()
            false
        }
    }
}
