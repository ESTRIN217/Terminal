package com.termux.shared.termux.proot;

import org.junit.Assert;
import org.junit.Test;

import java.util.List;

/**
 * Tests for {@link PciOverlayLibrary} (spec 024).
 */
public class PciOverlayLibraryTest {

    private static final String PROC_PATH = "/host/pci-devices";
    private static final String SYS_PATH = "/host/sys-pci-devices";

    @Test
    public void testOverlays_bothReadable_nativePassthrough() {
        Assert.assertTrue(PciOverlayLibrary.overlays(true, true, PROC_PATH, SYS_PATH).isEmpty());
    }

    @Test
    public void testOverlays_bothBlocked_bindsInOrder() {
        List<String[]> binds = PciOverlayLibrary.overlays(false, false, PROC_PATH, SYS_PATH);

        Assert.assertEquals(2, binds.size());
        Assert.assertArrayEquals(new String[]{PROC_PATH, "/proc/bus/pci/devices"}, binds.get(0));
        Assert.assertArrayEquals(new String[]{SYS_PATH, "/sys/bus/pci/devices"}, binds.get(1));
    }

    @Test
    public void testOverlays_partial_onlyBlockedOnes() {
        List<String[]> procOnly = PciOverlayLibrary.overlays(false, true, PROC_PATH, SYS_PATH);
        Assert.assertEquals(1, procOnly.size());
        Assert.assertArrayEquals(new String[]{PROC_PATH, "/proc/bus/pci/devices"}, procOnly.get(0));

        List<String[]> sysOnly = PciOverlayLibrary.overlays(true, false, PROC_PATH, SYS_PATH);
        Assert.assertEquals(1, sysOnly.size());
        Assert.assertArrayEquals(new String[]{SYS_PATH, "/sys/bus/pci/devices"}, sysOnly.get(0));
    }

    @Test
    public void testOverlays_blockedWithoutPath_isSkipped() {
        List<String[]> binds = PciOverlayLibrary.overlays(false, false, null, SYS_PATH);
        Assert.assertEquals(1, binds.size());
        Assert.assertArrayEquals(new String[]{SYS_PATH, "/sys/bus/pci/devices"}, binds.get(0));

        List<String[]> binds2 = PciOverlayLibrary.overlays(false, false, PROC_PATH, null);
        Assert.assertEquals(1, binds2.size());
        Assert.assertArrayEquals(new String[]{PROC_PATH, "/proc/bus/pci/devices"}, binds2.get(0));
    }

    @Test
    public void testOverlays_nullPaths_nativePassthrough() {
        Assert.assertTrue(PciOverlayLibrary.overlays(false, false, null, null).isEmpty());
    }
}
