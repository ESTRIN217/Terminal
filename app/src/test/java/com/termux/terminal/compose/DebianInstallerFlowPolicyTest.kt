package com.termux.terminal.compose

import org.junit.Assert
import org.junit.Test

/**
 * Unit tests for the pure Debian installer flow policy (spec 028, RF-2, RF-3, RF-4).
 */
class DebianInstallerFlowPolicyTest {

    @Test
    fun testShouldShowConsent_firstInstall() {
        Assert.assertTrue(
            DebianInstallerFlowPolicy.shouldShowConsent(
                consentAccepted = false,
                isFailSafe = false,
                rootfsInstalled = false
            )
        )
    }

    @Test
    fun testShouldShowConsent_failsafeOrInstalledRootfs() {
        Assert.assertFalse(
            DebianInstallerFlowPolicy.shouldShowConsent(
                consentAccepted = false,
                isFailSafe = true,
                rootfsInstalled = false
            )
        )
        Assert.assertFalse(
            DebianInstallerFlowPolicy.shouldShowConsent(
                consentAccepted = false,
                isFailSafe = false,
                rootfsInstalled = true
            )
        )
        Assert.assertFalse(
            DebianInstallerFlowPolicy.shouldShowConsent(
                consentAccepted = true,
                isFailSafe = false,
                rootfsInstalled = false
            )
        )
    }

    @Test
    fun testShouldBlockForWifi_wifiOnlyRequiresWifiTransport() {
        Assert.assertTrue(DebianInstallerFlowPolicy.shouldBlockForWifi(wifiOnly = true, onWifi = false))
        Assert.assertFalse(DebianInstallerFlowPolicy.shouldBlockForWifi(wifiOnly = true, onWifi = true))
        Assert.assertFalse(DebianInstallerFlowPolicy.shouldBlockForWifi(wifiOnly = false, onWifi = false))
        Assert.assertFalse(DebianInstallerFlowPolicy.shouldBlockForWifi(wifiOnly = false, onWifi = true))
    }

    @Test
    fun testShouldBlockForWifi_noActiveNetworkCountsAsNotWifi() {
        Assert.assertTrue(DebianInstallerFlowPolicy.shouldBlockForWifi(wifiOnly = true, onWifi = false))
    }
}
