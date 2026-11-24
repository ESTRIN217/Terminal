package com.termux.terminal;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** Tests for the startup and sampler scheduling decisions of spec 026 RF-6, RF-7 and RF-8. */
public class StartupGuardTest {

    @Test
    public void testShouldVerifyOncePerProcessUnlessRootfsChanged() {
        assertTrue("the first session must verify the rootfs",
            StartupGuard.shouldVerify(false, 1L, 0L));
        assertFalse("later sessions with the same rootfs must not verify again",
            StartupGuard.shouldVerify(true, 1L, 1L));
        assertTrue("a rootfs upgrade invalidates the cached verification",
            StartupGuard.shouldVerify(true, 2L, 1L));
        assertFalse(StartupGuard.shouldVerify(true, 2L, 2L));
    }

    @Test
    public void testShouldProbeImmutableArtifactsOnlyOnce() {
        assertTrue("the first session must probe linkfix and timezone",
            StartupGuard.shouldProbe(false, false));
        assertFalse("later sessions must reuse the probe result",
            StartupGuard.shouldProbe(true, false));
        assertTrue("a replaced rootfs invalidates the probe result",
            StartupGuard.shouldProbe(true, true));
        assertFalse(StartupGuard.shouldProbe(true, false));
    }

    @Test
    public void testNextSampleAtMsUsesOneOrTwoSecondPeriod() {
        assertEquals(1000L, StartupGuard.nextSampleAtMs(true, 0L));
        assertEquals(2000L, StartupGuard.nextSampleAtMs(false, 0L));
        assertEquals(5_001_000L, StartupGuard.nextSampleAtMs(true, 5_000_000L));
        assertEquals(5_002_000L, StartupGuard.nextSampleAtMs(false, 5_000_000L));
    }
}
