package com.termux.terminal;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** Tests for the plain diagnostic counters used by spec 026 RF-1 and RF-5. */
public class RenderMetricsTest {

    private static final String ZERO_DUMP = "chunks=0,handled=0,redraws=0,cursorRedraws=0,"
        + "ptyWakeups=0,rootfsVerifications=0,startupProbes=0,samplerTicks=0,"
        + "urlScans=0,placementScans=0,renderTotalUs=0,renderMaxUs=0";

    @Test
    public void testCountersAccumulateAndDumpResets() {
        RenderMetrics metrics = new RenderMetrics(true);
        assertTrue(metrics.isEnabled());

        metrics.onOutputChunk();
        metrics.onOutputChunk();
        metrics.onOutputChunk();
        metrics.onHandledUpdate();
        metrics.onHandledUpdate();
        metrics.onFullRedraw();
        metrics.onFullRedraw();
        metrics.onCursorRedraw();
        metrics.onPtyWakeup();
        metrics.onPtyWakeup();
        metrics.onPtyWakeup();
        metrics.onRootfsVerification();
        metrics.onStartupProbe();
        metrics.onSamplerTick();
        metrics.onSamplerTick();
        metrics.onRenderCompleted(1_200_000L);
        metrics.onRenderCompleted(3_400_000L);

        assertEquals("chunks=3,handled=2,redraws=2,cursorRedraws=1,ptyWakeups=3,"
                + "rootfsVerifications=1,startupProbes=1,samplerTicks=2,urlScans=0,"
                + "placementScans=0,renderTotalUs=4600,renderMaxUs=3400",
            metrics.dumpAndReset());

        assertEquals(ZERO_DUMP, metrics.dumpAndReset());
    }

    @Test
    public void testFeatureGatingCounters() {
        RenderMetrics metrics = new RenderMetrics(true);
        metrics.onUrlScan();
        metrics.onUrlScan();
        metrics.onPlacementScan();

        assertEquals("chunks=0,handled=0,redraws=0,cursorRedraws=0,ptyWakeups=0,"
                + "rootfsVerifications=0,startupProbes=0,samplerTicks=0,urlScans=2,"
                + "placementScans=1,renderTotalUs=0,renderMaxUs=0",
            metrics.dumpAndReset());
    }

    @Test
    public void testDisabledMetricsAreNoOp() {
        RenderMetrics metrics = new RenderMetrics(false);
        assertFalse(metrics.isEnabled());

        metrics.onOutputChunk();
        metrics.onHandledUpdate();
        metrics.onFullRedraw();
        metrics.onCursorRedraw();
        metrics.onPtyWakeup();
        metrics.onRootfsVerification();
        metrics.onStartupProbe();
        metrics.onSamplerTick();
        metrics.onUrlScan();
        metrics.onPlacementScan();
        metrics.onRenderCompleted(5_000_000L);

        assertEquals(ZERO_DUMP, metrics.dumpAndReset());
    }
}
