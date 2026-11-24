package com.termux.terminal;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** Tests for the preference-gated URL/image scans of spec 026 RF-5. */
public class FeatureScanGateTest {

    @Test
    public void testDisabledFeaturesAreNotScannedOrCounted() {
        RenderMetrics metrics = new RenderMetrics(true);
        FeatureScanGate gate = new FeatureScanGate();

        assertFalse(gate.scanUrls(false, metrics));
        assertFalse(gate.scanPlacements(false, metrics));

        assertEquals("chunks=0,handled=0,redraws=0,cursorRedraws=0,ptyWakeups=0,"
                + "rootfsVerifications=0,startupProbes=0,samplerTicks=0,urlScans=0,"
                + "placementScans=0,renderTotalUs=0,renderMaxUs=0",
            metrics.dumpAndReset());
    }

    @Test
    public void testEnabledFeaturesAreScannedAndCounted() {
        RenderMetrics metrics = new RenderMetrics(true);
        FeatureScanGate gate = new FeatureScanGate();

        assertTrue(gate.scanUrls(true, metrics));
        assertTrue(gate.scanUrls(true, metrics));
        assertTrue(gate.scanPlacements(true, metrics));

        assertEquals("chunks=0,handled=0,redraws=0,cursorRedraws=0,ptyWakeups=0,"
                + "rootfsVerifications=0,startupProbes=0,samplerTicks=0,urlScans=2,"
                + "placementScans=1,renderTotalUs=0,renderMaxUs=0",
            metrics.dumpAndReset());
    }
}
