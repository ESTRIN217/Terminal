package com.termux.terminal.compose

/**
 * Pure decision policy for the Debian rootfs installer flow (spec 028).
 *
 * Kept free of Android dependencies so it can be unit tested without a device.
 * The activity only adapts the result to preferences and connectivity state.
 */
object DebianInstallerFlowPolicy {

    /**
     * Whether the installer must show the consent intro before downloading.
     *
     * A failsafe session never installs the rootfs, and an installed rootfs only needs
     * a permission repair, so neither asks for consent.
     *
     * @param consentAccepted Whether the user already accepted the download
     * @param isFailSafe Whether a failsafe session was requested
     * @param rootfsInstalled Whether a usable Debian rootfs already exists
     * @return Returns `true` only for a fresh install that has not been consented yet
     */
    fun shouldShowConsent(
        consentAccepted: Boolean,
        isFailSafe: Boolean,
        rootfsInstalled: Boolean
    ): Boolean = !isFailSafe && !rootfsInstalled && !consentAccepted

    /**
     * Whether the download must be blocked because the user asked for Wi-Fi only.
     *
     * A missing active network (`onWifi = false`) is treated as not being on Wi-Fi.
     *
     * @param wifiOnly Whether the "download over Wi-Fi only" preference is enabled
     * @param onWifi Whether the active network has a Wi-Fi transport
     * @return Returns `true` when Wi-Fi is required but unavailable
     */
    fun shouldBlockForWifi(wifiOnly: Boolean, onWifi: Boolean): Boolean =
        wifiOnly && !onWifi
}
