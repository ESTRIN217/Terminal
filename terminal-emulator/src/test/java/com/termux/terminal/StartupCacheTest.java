package com.termux.terminal;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** Tests for the per-process startup cache of spec 026 RF-6, RF-7 and RF-8. */
public class StartupCacheTest {

    @Test
    public void testRootfsVerifiedOncePerVersion() {
        StartupCache cache = new StartupCache();

        assertTrue(cache.shouldVerify(1L));
        assertFalse(cache.shouldVerify(1L));
        assertFalse(cache.shouldVerify(1L));

        assertTrue("a new rootfs version must be verified again", cache.shouldVerify(2L));
        assertFalse(cache.shouldVerify(2L));
    }

    @Test
    public void testImmutableArtifactsProbedOnceUntilRootfsChanges() {
        StartupCache cache = new StartupCache();

        assertTrue(cache.shouldProbe());
        assertFalse(cache.shouldProbe());
        assertFalse(cache.shouldProbe());

        cache.noteRootfsChanged();

        assertTrue("a replaced rootfs invalidates the probe result", cache.shouldProbe());
        assertFalse(cache.shouldProbe());
    }

    @Test
    public void testSamplerPeriodFollowsConsumer() {
        StartupCache cache = new StartupCache();

        assertEquals(1000L, cache.nextSampleAtMs(true, 0L));
        assertEquals(2000L, cache.nextSampleAtMs(false, 0L));
        assertEquals(5_002_000L, cache.nextSampleAtMs(false, 5_000_000L));
    }

    @Test
    public void testResetClearsAllState() {
        StartupCache cache = new StartupCache();
        cache.shouldVerify(7L);
        cache.shouldProbe();
        cache.noteRootfsChanged();

        cache.reset();

        assertTrue(cache.shouldVerify(7L));
        assertTrue(cache.shouldProbe());
    }
}
