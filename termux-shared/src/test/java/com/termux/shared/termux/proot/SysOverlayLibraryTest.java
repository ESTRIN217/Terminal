package com.termux.shared.termux.proot;

import org.junit.Assert;
import org.junit.Test;

import java.util.List;

/**
 * Tests for {@link SysOverlayLibrary} (spec 033).
 */
public class SysOverlayLibraryTest {

    private static final String ROOT_PATH = "/host/sys-root";
    private static final String BUS_PATH = "/host/sys-bus-empty";

    @Test
    public void testDecisions_onlyWhenDirectoryIsNotListable() {
        Assert.assertFalse(SysOverlayLibrary.rootOverlayNeeded(true, true));
        Assert.assertFalse(SysOverlayLibrary.rootOverlayNeeded(true, false));
        Assert.assertTrue(SysOverlayLibrary.rootOverlayNeeded(false, true));
        Assert.assertTrue(SysOverlayLibrary.rootOverlayNeeded(false, false));

        Assert.assertFalse(SysOverlayLibrary.busOverlayNeeded(true, true));
        Assert.assertTrue(SysOverlayLibrary.busOverlayNeeded(true, false));
        Assert.assertFalse(SysOverlayLibrary.busOverlayNeeded(false, true));
        Assert.assertFalse(SysOverlayLibrary.busOverlayNeeded(false, false));
    }

    @Test
    public void testOverlays_bothListable_nativePassthrough() {
        Assert.assertTrue(SysOverlayLibrary.overlays(true, true, ROOT_PATH, BUS_PATH).isEmpty());
    }

    @Test
    public void testOverlays_classNotListable_rootThenRestoredSubtrees() {
        List<String[]> binds = SysOverlayLibrary.overlays(false, false, ROOT_PATH, BUS_PATH);

        Assert.assertEquals(1 + SysOverlayLibrary.RESTORED_SYS_PATHS.length, binds.size());
        Assert.assertArrayEquals(new String[]{ROOT_PATH, "/sys"}, binds.get(0));
        for (int i = 0; i < SysOverlayLibrary.RESTORED_SYS_PATHS.length; i++) {
            String path = SysOverlayLibrary.RESTORED_SYS_PATHS[i];
            Assert.assertArrayEquals(new String[]{path, path}, binds.get(i + 1));
        }
        for (String[] bind : binds)
            Assert.assertNotEquals("/sys/bus", bind[1]);
    }

    @Test
    public void testOverlays_onlyBusBlocked_bindsEmptyBus() {
        List<String[]> binds = SysOverlayLibrary.overlays(true, false, ROOT_PATH, BUS_PATH);

        Assert.assertEquals(1, binds.size());
        Assert.assertArrayEquals(new String[]{BUS_PATH, "/sys/bus"}, binds.get(0));
    }

    @Test
    public void testOverlays_missingSnapshotPath_isSkipped() {
        Assert.assertTrue(SysOverlayLibrary.overlays(false, false, null, BUS_PATH).isEmpty());

        List<String[]> busOnly = SysOverlayLibrary.overlays(true, false, ROOT_PATH, null);
        Assert.assertTrue(busOnly.isEmpty());
    }

    @Test
    public void testRestoredPaths_keepUsefulSysfsAndSkipBus() {
        List<String> restored = java.util.Arrays.asList(SysOverlayLibrary.RESTORED_SYS_PATHS);
        Assert.assertTrue(restored.contains("/sys/devices"));
        Assert.assertTrue(restored.contains("/sys/firmware"));
        Assert.assertTrue(restored.contains("/sys/kernel"));
        Assert.assertTrue(restored.contains("/sys/block"));
        Assert.assertTrue(restored.contains("/sys/fs"));
        Assert.assertTrue(restored.contains("/sys/module"));
        Assert.assertFalse(restored.contains("/sys/bus"));
    }
}
