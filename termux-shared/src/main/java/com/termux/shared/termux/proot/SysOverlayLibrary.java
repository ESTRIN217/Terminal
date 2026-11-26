package com.termux.shared.termux.proot;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Pure builder for the synthetic sysfs view served to guest processes when the app uid cannot
 * list the real {@code /sys} directories (spec 033).
 *
 * <p>Android's {@code untrusted_app} can {@code stat} sysfs paths but {@code readdir} is denied.
 * {@code lshw} scans {@code /sys/bus} and {@code /sys/class} with {@code scandir()}; a failed
 * scan leaves its {@code namelist} uninitialized and the later {@code free()} corrupts the heap.
 * A readable empty view avoids that bug without root. When {@code /sys/class} is not listable a
 * synthetic root is served, with specific binds restoring the real subtrees whose individual
 * files are still readable. {@code /sys/bus} is deliberately NOT restored: the real directory
 * reintroduces the crash (spec 033 RF-5).</p>
 */
public final class SysOverlayLibrary {

    private static final String LOG_TAG = "SysOverlayLibrary";

    /** Guest path of the sysfs root. */
    public static final String GUEST_SYS_PATH = "/sys";
    /** Guest path of the sysfs class directory used by lshw's startup check. */
    public static final String GUEST_SYS_CLASS_PATH = "/sys/class";
    /** Guest path of the sysfs bus directory scanned with scandir(). */
    public static final String GUEST_SYS_BUS_PATH = "/sys/bus";

    /**
     * Real sysfs subtrees restored after the synthetic root bind. They hold files that are
     * individually readable (for example the CPU topology read by {@code lscpu}) even though
     * their directories cannot be listed.
     */
    public static final String[] RESTORED_SYS_PATHS = {
        "/sys/devices",
        "/sys/firmware",
        "/sys/kernel",
        "/sys/block",
        "/sys/fs",
        "/sys/module"
    };

    private SysOverlayLibrary() {
        // Static utility class (per project architecture rules).
    }

    /** Whether a synthetic {@code /sys} root is required (spec 033 RF-4). */
    public static boolean rootOverlayNeeded(boolean classListable, boolean busListable) {
        return !classListable;
    }

    /** Whether only {@code /sys/bus} needs an empty view (spec 033 RF-3). */
    public static boolean busOverlayNeeded(boolean classListable, boolean busListable) {
        return classListable && !busListable;
    }

    /**
     * Choose the sysfs binds, in the order {@code buildProotCommand} must emit them (spec 033).
     *
     * @param classListable Whether {@code /sys/class} can be listed by this app's uid.
     * @param busListable Whether {@code /sys/bus} can be listed by this app's uid.
     * @param rootOverlayPath Host path of the synthetic sysfs root, or {@code null} if it could
     *                        not be materialized.
     * @param busOverlayPath Host path of the empty {@code /sys/bus} view, or {@code null} if it
     *                       could not be materialized.
     * @return Returns {@code {host, guest}} bind pairs: the synthetic root followed by the
     * restored subtrees, or just the empty bus; empty for native passthrough (RF-7).
     */
    @NonNull
    public static List<String[]> overlays(boolean classListable, boolean busListable,
                                          @Nullable String rootOverlayPath,
                                          @Nullable String busOverlayPath) {
        List<String[]> binds = new ArrayList<>();
        if (!classListable) {
            if (rootOverlayPath == null)
                return binds; // RF-7: degraded mode, keep the native path
            binds.add(new String[]{rootOverlayPath, GUEST_SYS_PATH});
            for (String path : RESTORED_SYS_PATHS)
                binds.add(new String[]{path, path});
        } else if (!busListable && busOverlayPath != null) {
            binds.add(new String[]{busOverlayPath, GUEST_SYS_BUS_PATH});
        }
        return binds;
    }
}
