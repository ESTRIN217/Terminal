package com.termux.terminal;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** Tests for the periodic logcat dump schedule of spec 026 RF-1. */
public class DiagnosticsDumperTest {

    @Test
    public void testFirstDumpIsImmediateThenThrottled() {
        DiagnosticsDumper dumper = new DiagnosticsDumper(10_000L);

        assertTrue(dumper.shouldDump(1_000L));
        assertFalse(dumper.shouldDump(5_000L));
        assertFalse(dumper.shouldDump(10_999L));
        assertTrue(dumper.shouldDump(11_000L));
    }

    @Test
    public void testResetAllowsAnotherImmediateDump() {
        DiagnosticsDumper dumper = new DiagnosticsDumper(10_000L);
        assertTrue(dumper.shouldDump(1_000L));
        assertFalse(dumper.shouldDump(2_000L));

        dumper.reset();

        assertTrue(dumper.shouldDump(2_001L));
    }
}
