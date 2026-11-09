package com.termux.shared.termux.proot;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Pure builder for the empty PCI overlays served to guest processes when
 * SELinux hides {@code /proc/bus/pci/devices} and
 * {@code /sys/bus/pci/devices} from an {@code untrusted_app} uid (spec 024).
 *
 * <p>On arm64 Android phones there is no PCI bus to enumerate, so an empty
 * (readable) view is the correct answer: {@code lspci} exits 0 printing
 * nothing instead of dying with {@code Permission denied}. The overlay is
 * static (created once per session start) and needs no sampling.</p>
 */
public final class PciOverlayLibrary {

    private static final String LOG_TAG = "PciOverlayLibrary";

    /** Guest path of the procfs PCI devices file. */
    public static final String GUEST_PROC_PCI_DEVICES_PATH = "/proc/bus/pci/devices";
    /** Guest path of the sysfs PCI devices directory. */
    public static final String GUEST_SYS_PCI_DEVICES_PATH = "/sys/bus/pci/devices";

    private PciOverlayLibrary() {
        // Static utility class (per project architecture rules).
    }

    /**
     * Choose the PCI sources to overlay: every source that is NOT readable
     * directly gets a {@code {host, guest}} pair for
     * {@code ProotShellEnvironment.buildProotCommand} (spec 024 RF-2). A fully
     * readable set returns an empty list (native passthrough, RF-3).
     *
     * @param procReadable Whether {@code /proc/bus/pci/devices} is directly readable.
     * @param sysReadable Whether {@code /sys/bus/pci/devices} is directly readable.
     * @param procOverlayPath Host path of the empty procfs snapshot, or {@code null}
     *                        if there will be no snapshot.
     * @param sysOverlayPath Host path of the empty sysfs directory, or {@code null}
     *                       if there will be no snapshot.
     * @return Returns bind pairs as {@code String[]{host, guest}} only for the
     * blocked sources whose overlay path is non-null.
     */
    @NonNull
    public static List<String[]> overlays(boolean procReadable, boolean sysReadable,
                                          @Nullable String procOverlayPath,
                                          @Nullable String sysOverlayPath) {
        List<String[]> binds = new ArrayList<>();
        if (!procReadable && procOverlayPath != null)
            binds.add(new String[]{procOverlayPath, GUEST_PROC_PCI_DEVICES_PATH});
        if (!sysReadable && sysOverlayPath != null)
            binds.add(new String[]{sysOverlayPath, GUEST_SYS_PCI_DEVICES_PATH});
        return binds;
    }
}
