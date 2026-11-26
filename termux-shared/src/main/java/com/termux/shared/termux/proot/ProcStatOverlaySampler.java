package com.termux.shared.termux.proot;

import android.app.ActivityManager;
import android.content.Context;
import android.os.Build;
import android.os.SystemClock;
import android.system.Os;
import android.system.OsConstants;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.termux.shared.errors.Error;
import com.termux.shared.file.FileUtils;
import com.termux.shared.logger.Logger;
import com.termux.shared.termux.TermuxConstants;
import com.termux.terminal.RenderMetrics;
import com.termux.terminal.StartupGuard;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

/**
 * Keeps the synthetic procfs snapshots alive: samples the app's own processes
 * ({@code /proc/<pid>/stat}, the only per-process data Android exposes
 * without root), {@code SystemClock} for the boot time and
 * {@code ActivityManager.MemoryInfo} for the memory, then rewrites the snapshot
 * files atomically (temp file + rename, RF-7) every second while there is at
 * least one proot session active (RF-6, NFR-3/NFR-4).
 *
 * <p>Spec 019 adds the session-start static {@code /proc/cpuinfo} enrichment
 * snapshot (host copy plus one {@code model name} line, see
 * {@link ProcCpuInfoOverlayLibrary}); it needs no sampling and is decided by
 * {@link #prepareSessionOverlayBinds} too, so every {@code /proc} bind stays in
 * a single decision point.</p>
 *
 * <p>All rendering and delta math is delegated to the pure
 * {@link ProcStatOverlayLibrary}. Lifecycle counters are static because the
 * sampler is a process-wide singleton owned by {@code TermuxService}.</p>
 *
 * <p>Spec 033 adds the static synthetic sysfs view (see {@link SysOverlayLibrary}):
 * when the app uid cannot list {@code /sys/class} or {@code /sys/bus}, {@code lshw}
 * would corrupt its heap in a failed {@code scandir()}; a readable empty view
 * avoids the crash without root.</p>
 */
public final class ProcStatOverlaySampler {

    private static final String LOG_TAG = "ProcStatOverlaySampler";

    /** Snapshot refresh period; htop polls every 1.5 s by default, so the meters stay alive (NFR-3). */
    private static final long SAMPLE_PERIOD_MS = 1000;
    /** Exponential decays for the 1/5/15 minutes synthetic load averages. */
    private static final double[] LOAD_DECAY = {0.8, 0.95, 0.98};
    /** Host paths of the procfs sources handled by the overlay (spec 010 RF-3). */
    private static final String HOST_PROC_STAT_PATH = "/proc/stat";
    private static final String HOST_PROC_MEMINFO_PATH = "/proc/meminfo";
    private static final String HOST_PROC_LOADAVG_PATH = "/proc/loadavg";
    /**
     * Host path of the cpuinfo source served the enriched snapshot (spec 019).
     * The file itself IS readable by this uid; the overlay adds a
     * {@code model name} line so tools like btop stay on the native path
     * instead of falling back to a denied {@code readdir} of {@code /sys/devices}.
     */
    private static final String HOST_PROC_CPUINFO_PATH = "/proc/cpuinfo";
    /**
     * Host path of the uptime source (spec 019 enmienda RF-9). Same restricted
     * procfs family as {@code /proc/stat}: when the uid cannot read it, btop
     * dies in {@code Shared::init()} with "Failed to get uptime"; served as a
     * live sampler snapshot derived from {@code SystemClock.elapsedRealtime()}.
     */
    private static final String HOST_PROC_UPTIME_PATH = "/proc/uptime";
    /** {@link Build.SOC_MODEL} is populated only from API 31; minSdk is 24, so a guard is mandatory (same pattern as {@link GpuDeviceReader}). */
    private static final int SOC_MODEL_MIN_API = Build.VERSION_CODES.S;
    /** Host path of the PCI procfs source served empty (spec 024). */
    private static final String HOST_PROC_PCI_DEVICES_PATH = "/proc/bus/pci/devices";
    /** Host path of the PCI sysfs source served empty (spec 024). */
    private static final String HOST_SYS_PCI_DEVICES_PATH = "/sys/bus/pci/devices";
    /** Host path of the sysfs class directory whose listability gates the synthetic root (spec 033). */
    private static final String HOST_SYS_CLASS_PATH = "/sys/class";
    /** Host path of the sysfs bus directory whose listability gates the empty bus view (spec 033). */
    private static final String HOST_SYS_BUS_PATH = "/sys/bus";
    /** Guest path bound to the cpuinfo snapshot (spec 019 RF-2). */
    private static final String GUEST_PROC_CPUINFO_PATH = "/proc/cpuinfo";
    /** Guest path bound to the uptime snapshot (spec 019 enmienda RF-9). */
    private static final String GUEST_PROC_UPTIME_PATH = "/proc/uptime";

    /** Samples read from {@code /proc/<pid>/stat} for a single pid. */
    public static final class PidSample {

        /** Process state character from the stat file (R, S, D, I, Z, T, ...). */
        public final char state;
        /** Clock ticks spent in user mode since the process started. */
        public final long utime;
        /** Clock ticks spent in system (kernel) mode since the process started. */
        public final long stime;

        /**
         * @param state State character (stat field 3).
         * @param utime User mode clock ticks (stat field 14).
         * @param stime System mode clock ticks (stat field 15).
         */
        public PidSample(char state, long utime, long stime) {
            this.state = state;
            this.utime = utime;
            this.stime = stime;
        }

        /**
         * Parse a {@code /proc/<pid>/stat} line into a sample.
         *
         * <p>The comm field may contain spaces and parenthesis, so parsing must
         * resume after the LAST ')'. The fields after the state are ppid, pgrp,
         * session, tty_nr, tpgid, flags, minflt, cminflt, majflt, cmajflt (10
         * values) and then utime, stime.</p>
         *
         * @param line The raw stat line.
         * @return Returns the parsed sample, or {@code null} when the line is
         * malformed or misses the cpu time fields.
         */
        @Nullable
        public static PidSample parse(@Nullable String line) {
            if (line == null) return null;
            int stateStart = line.lastIndexOf(')');
            if (stateStart == -1 || stateStart + 2 >= line.length()) return null;
            String[] fields = line.substring(stateStart + 1).trim().split("\\s+");
            // fields[0] is the state (stat field 3); utime is field 14
            // (fields[11]) and stime is field 15 (fields[12]).
            if (fields.length < 13) return null;
            try {
                long utime = Long.parseLong(fields[11]);
                long stime = Long.parseLong(fields[12]);
                return new PidSample(fields[0].charAt(0), utime, stime);
            } catch (NumberFormatException e) {
                Logger.logError(LOG_TAG, "Failed to parse /proc/<pid>/stat cpu times: " + e);
                return null;
            }
        }
    }

    /** Active singleton; {@code null} while no overlay is needed. */
    @Nullable
    private static ProcStatOverlaySampler sSampler;
    /** Count of active proot sessions requesting the overlay (service-managed). */
    private static int sOverlaySessionCount = 0;
    /** Spec 026 RF-8: whether a consumer can be reading the snapshots right now. */
    private static volatile boolean sConsumerVisible;

    /** App context needed for {@code ActivityManager} (device wake-up storage-safe: app context). */
    @Nullable
    private final Context mContext;
    /** Scheduled tick executor; a new one is created for every start. */
    @Nullable
    private ScheduledExecutorService mExecutor;
    /** Handle of the periodic sampling tasks. */
    @Nullable
    private ScheduledFuture<?> mFuture;

    private final boolean mStatOverlayNeeded;
    private final boolean mMemOverlayNeeded;
    private final boolean mLoadOverlayNeeded;
    /** Whether the host {@code /proc/loadavg} itself is readable (real procs running/blocked). */
    private final boolean mHostLoadavgReadable;
    /** Whether the host {@code /proc/uptime} must be served as a live snapshot (spec 019 enmienda RF-9). */
    private final boolean mUptimeOverlayNeeded;

    /** Previous tick's utime/stime samples, keyed by pid, for the delta computation. */
    @NonNull
    private final Map<Integer, long[]> mPrevCpuTimes = new HashMap<>();
    /** Pid keys seen in the previous tick, to count nets of new pids for the fork counter. */
    @NonNull
    private Set<Integer> mPrevSamplePids = new HashSet<>();
    /** Cumulative busy jiffies across ticks — htop diffs consecutive reads, so the snapshot must be monotonic (like real /proc/stat). */
    private long mCumulativeBusy;
    /** Cumulative idle jiffies across ticks (completes the busy budget of each interval). */
    private long mCumulativeIdle;
    /** 1/5/15 minutes exponentially decayed synthetic load averages. */
    private final double[] mLoads = new double[LOAD_DECAY.length];
    /** Cumulative fork count of the synthetic history. */
    private long mProcessesTotal;
    /** Wall clock of the previous tick (uptime ms); 0 before the first tick. */
    private long mPreviousTickMs;

    private ProcStatOverlaySampler(@Nullable Context context, boolean statOverlayNeeded,
                                   boolean memOverlayNeeded, boolean loadOverlayNeeded,
                                   boolean hostLoadavgReadable, boolean uptimeOverlayNeeded) {
        mContext = context;
        mStatOverlayNeeded = statOverlayNeeded;
        mMemOverlayNeeded = memOverlayNeeded;
        mLoadOverlayNeeded = loadOverlayNeeded;
        mHostLoadavgReadable = hostLoadavgReadable;
        mUptimeOverlayNeeded = uptimeOverlayNeeded;
    }

    /**
     * Prepare the overlay for a new proot session: probe the direct readability
     * of the procfs sources, decide the cpuinfo enrichment snapshot (spec 019)
     * and the empty PCI overlay (spec 024), ensure the snapshot directory,
     * write the initial snapshots synchronously and start (or keep) the sampler
     * when any live-stat overlay applies.
     *
     * <p>Spec 019 added a second, semantic kind of overlay: {@code /proc/cpuinfo}
     * is directly readable but Android arm64 kernels omit the {@code model name}
     * line desktop tools look for; its snapshot (host copy verbatim plus one
     * line, {@link ProcCpuInfoOverlayLibrary}) is static per boot and needs no
     * sampler. A session served only that overlay keeps {@code isSampling()}
     * untouched: {@link #onProotSessionRemoved()} is a safe no-op then
     * ({@code sSampler} stays {@code null}).</p>
     *
     * <p>Spec 024 adds a third static overlay for PCI: on arm64 Android neither
     * {@code /proc/bus/pci/devices} nor {@code /sys/bus/pci/devices} is
     * readable by the app uid, so {@code lspci} dies with {@code Permission
     * denied}. Served as empty (see {@link PciOverlayLibrary}): the correct
     * answer on those devices is zero PCI buses. Same static/no-sampler
     * lifecycle as cpuinfo.</p>
     *
     * @param context App context for {@code FileUtils} and {@code ActivityManager}.
     * @return Returns the {@code {host, guest}} bind pairs for
     * {@code ProotShellEnvironment.buildProotCommand}, or {@code null} when
     * everything is directly readable and no overlay applies (NFR-5).
     */
    @Nullable
    public static synchronized List<String[]> prepareSessionOverlayBinds(@NonNull Context context) {
        boolean statRead = isDirectlyReadable(HOST_PROC_STAT_PATH);
        boolean memRead = isDirectlyReadable(HOST_PROC_MEMINFO_PATH);
        boolean loadRead = isDirectlyReadable(HOST_PROC_LOADAVG_PATH);
        boolean uptimeRead = isDirectlyReadable(HOST_PROC_UPTIME_PATH);
        boolean procPciRead = isDirectlyReadable(HOST_PROC_PCI_DEVICES_PATH);
        boolean sysPciRead = isDirectoryReadable(HOST_SYS_PCI_DEVICES_PATH);
        // Spec 033 (RF-2): existence is not enough on Android — access()/stat() succeed on
        // /sys while readdir() is denied. Probe real listability, as for PCI in spec 024.
        boolean sysClassListable = isDirectoryReadable(HOST_SYS_CLASS_PATH);
        boolean sysBusListable = isDirectoryReadable(HOST_SYS_BUS_PATH);

        // Spec 019 (RF-2/RF-3/RF-4): decide the cpuinfo enrichment overlay.
        String[] cpuInfoBind = prepareCpuInfoOverlayBind();

        // Spec 024 (RF-2/RF-3): PCI overlay applies only when a source is blocked.
        boolean pciOverlayNeeded = !procPciRead || !sysPciRead;
        // Spec 033 (RF-2/RF-3/RF-4): synthetic sysfs view for unlistable directories.
        boolean sysOverlayNeeded = SysOverlayLibrary.rootOverlayNeeded(sysClassListable, sysBusListable)
            || SysOverlayLibrary.busOverlayNeeded(sysClassListable, sysBusListable);

        if (statRead && memRead && loadRead && uptimeRead && cpuInfoBind == null
            && !pciOverlayNeeded && !sysOverlayNeeded)
            return null; // nothing is blocked and no enrichment applies: pure native passthrough (RF-3, NFR-5)

        Error directoryError = FileUtils.createDirectoryFile(
            TermuxConstants.DEBIAN_PROC_OVERLAY_DIR_PATH);
        if (directoryError != null) {
            // Degraded mode: log and continue; snapshot writes will fail visibly
            // in the logs if the directory stays broken, sessions keep working.
            Logger.logErrorExtended(LOG_TAG, "Failed to create the proc overlay directory\n"
                + directoryError);
        }

        if (cpuInfoBind != null && !new File(cpuInfoBind[0]).isFile()) {
            // The snapshot write failed and no valid snapshot exists: skip the
            // bind and stay on the native path (RF-4 / RF-7).
            cpuInfoBind = null;
        }

        // Spec 033 (RF-4/RF-6): the synthetic sysfs root must be bound before the specific
        // sysfs binds (restored subtrees and the PCI overlay) that shadow it.
        List<String[]> sysBinds = prepareSysOverlayBinds(sysClassListable, sysBusListable);
        List<String[]> pciBinds = preparePciOverlayBinds(procPciRead, sysPciRead);

        List<String[]> binds = new ArrayList<>();
        if (cpuInfoBind != null)
            binds.add(cpuInfoBind);
        binds.addAll(sysBinds);
        binds.addAll(pciBinds);

        if (statRead && memRead && loadRead && uptimeRead)
            return binds; // only static overlays apply (cpuinfo/PCI): no sampler, no session count

        // At least one live-stat source needs the overlay: run (or keep) the sampler.
        if (sSampler == null) {
            sSampler = new ProcStatOverlaySampler(
                context.getApplicationContext(), !statRead, !memRead, !loadRead, loadRead, !uptimeRead);
            sSampler.sampleOnce(); // synchronous initial snapshot before the guest starts
            sSampler.startExecutor();
        }
        sOverlaySessionCount++;

        binds.addAll(ProcStatOverlayLibrary.overlays(statRead, memRead, loadRead,
            TermuxConstants.DEBIAN_PROC_OVERLAY_STAT_FILE_PATH,
            TermuxConstants.DEBIAN_PROC_OVERLAY_MEMINFO_FILE_PATH,
            TermuxConstants.DEBIAN_PROC_OVERLAY_LOADAVG_FILE_PATH));
        if (!uptimeRead)
            binds.add(new String[]{TermuxConstants.DEBIAN_PROC_OVERLAY_UPTIME_FILE_PATH, GUEST_PROC_UPTIME_PATH});
        return binds;
    }

    /**
     * Decide and materialize the cpuinfo enrichment overlay of spec 019.
     *
     * <p>Reads the host {@code /proc/cpuinfo} (readable by this uid), chooses a
     * presentable model name and, when the btop-style scan would miss it,
     * writes the static snapshot (verbatim copy plus the added line). The
     * snapshot is rewritten on every session start (cpuinfo is static per boot,
     * NFR-2): no sampler, no background thread.</p>
     *
     * @return Returns the {@code {host, guest}} bind pair, or {@code null} when
     * the overlay does not apply (RF-3/RF-4).
     */
    @Nullable
    private static String[] prepareCpuInfoOverlayBind() {
        String cpuInfoText = readWholeProcFile(HOST_PROC_CPUINFO_PATH);
        if (cpuInfoText == null)
            return null; // RF-4: read failure logged below, native path kept
        String cpuName = ProcCpuInfoOverlayLibrary.presentableCpuName(readSocModel(), Build.HARDWARE);
        if (!ProcCpuInfoOverlayLibrary.cpuInfoOverlayNeeded(cpuInfoText, cpuName))
            return null; // RF-3: guest cpuinfo already presentable, or no usable name
        writeSnapshotAtomic(TermuxConstants.DEBIAN_PROC_OVERLAY_CPUINFO_FILE_PATH,
            ProcCpuInfoOverlayLibrary.buildSyntheticCpuInfo(cpuInfoText, cpuName));
        return new String[]{TermuxConstants.DEBIAN_PROC_OVERLAY_CPUINFO_FILE_PATH, GUEST_PROC_CPUINFO_PATH};
    }

    /**
     * Decide and materialize the empty PCI overlays of spec 024.
     *
     * <p>Materializes {@code files/proc-stat-overlay/pci-devices} (empty file)
     * and {@code files/proc-stat-overlay/sys-pci-devices/} (empty directory)
     * only for blocked sources. Both are static per boot: no sampler, no
     * background thread. Existing host files are left intact (idempotent);
     * creation failures log and skip that bind (RF-4).</p>
     *
     * @param procPciRead Whether {@code /proc/bus/pci/devices} is directly readable.
     * @param sysPciRead Whether {@code /sys/bus/pci/devices} is directly readable.
     * @return Returns the PCI bind pairs for blocked sources with valid host
     * snapshots, or an empty list when native (RF-3) or creation failed (RF-4).
     */
    @NonNull
    private static List<String[]> preparePciOverlayBinds(boolean procPciRead, boolean sysPciRead) {
        if (procPciRead && sysPciRead)
            return new ArrayList<>();

        String procHost = null;
        String sysHost = null;

        if (!procPciRead) {
            File procFile = new File(TermuxConstants.DEBIAN_PROC_OVERLAY_PCI_DEVICES_FILE_PATH);
            if (!procFile.isFile() && !procFile.exists()) {
                writeSnapshotAtomic(TermuxConstants.DEBIAN_PROC_OVERLAY_PCI_DEVICES_FILE_PATH, "");
            } else if (procFile.exists() && !procFile.isFile()) {
                Logger.logErrorExtended(LOG_TAG,
                    "Failed to create PCI overlay file (not a file): " + procFile);
            }
            if (procFile.isFile())
                procHost = TermuxConstants.DEBIAN_PROC_OVERLAY_PCI_DEVICES_FILE_PATH;
            else if (procFile.exists())
                Logger.logError(LOG_TAG, "PCI overlay file missing: " + procFile);
        }

        if (!sysPciRead) {
            File sysDir = new File(TermuxConstants.DEBIAN_SYS_OVERLAY_PCI_DEVICES_DIR_PATH);
            if (!sysDir.isDirectory()) {
                Error dirError = FileUtils.createDirectoryFile(
                    TermuxConstants.DEBIAN_SYS_OVERLAY_PCI_DEVICES_DIR_PATH);
                if (dirError != null) {
                    Logger.logErrorExtended(LOG_TAG,
                        "Failed to create PCI sys overlay directory\n" + dirError);
                }
            }
            if (sysDir.isDirectory())
                sysHost = TermuxConstants.DEBIAN_SYS_OVERLAY_PCI_DEVICES_DIR_PATH;
        }

        return PciOverlayLibrary.overlays(procPciRead, sysPciRead, procHost, sysHost);
    }

    /**
     * Decide and materialize the synthetic sysfs view of spec 033.
     *
     * <p>When {@code /sys/class} is not listable, a synthetic root with empty
     * {@code class/} and {@code bus/} directories is served as {@code /sys},
     * followed by binds that restore the real subtrees whose individual files
     * remain readable. When only {@code /sys/bus} is not listable, just an empty
     * directory is served for it. Both views are static per boot: creation is
     * idempotent and needs no sampler (RF-4/RF-7).</p>
     *
     * @param sysClassListable Whether {@code /sys/class} can be listed by this uid.
     * @param sysBusListable Whether {@code /sys/bus} can be listed by this uid.
     * @return Returns the sysfs bind pairs in the order required by
     * {@code ProotShellEnvironment.buildProotCommand}, or an empty list when the
     * native path applies or a directory could not be created (RF-7).
     */
    @NonNull
    private static List<String[]> prepareSysOverlayBinds(boolean sysClassListable,
                                                         boolean sysBusListable) {
        if (sysClassListable && sysBusListable)
            return new ArrayList<>();

        String rootHost = null;
        String busHost = null;

        if (!sysClassListable) {
            String[] paths = {
                TermuxConstants.DEBIAN_SYS_OVERLAY_CLASS_DIR_PATH,
                TermuxConstants.DEBIAN_SYS_OVERLAY_BUS_PCI_DEVICES_DIR_PATH
            };
            boolean ok = true;
            for (String path : paths) {
                Error error = FileUtils.createDirectoryFile(path);
                if (error != null) {
                    Logger.logErrorExtended(LOG_TAG, "Failed to create sysfs overlay directory\n" + error);
                    ok = false;
                }
            }
            File rootDir = new File(TermuxConstants.DEBIAN_SYS_OVERLAY_ROOT_DIR_PATH);
            if (ok && rootDir.isDirectory())
                rootHost = TermuxConstants.DEBIAN_SYS_OVERLAY_ROOT_DIR_PATH;
        } else {
            String path = TermuxConstants.DEBIAN_SYS_OVERLAY_BUS_EMPTY_DIR_PATH;
            Error error = FileUtils.createDirectoryFile(path);
            if (error != null) {
                Logger.logErrorExtended(LOG_TAG, "Failed to create sysfs bus overlay directory\n" + error);
            } else if (new File(path).isDirectory()) {
                busHost = path;
            }
        }

        return SysOverlayLibrary.overlays(sysClassListable, sysBusListable, rootHost, busHost);
    }

    /**
     * Read {@code Build.SOC_MODEL}, guarded by the API level filter required by
     * its {@code API >= 31} availability (same pattern as
     * {@link GpuDeviceReader}, kept private there to avoid widening the spec 011
     * API — plan 019 decision).
     *
     * @return Returns the SoC model label, or {@code null} on older API levels.
     */
    @Nullable
    private static String readSocModel() {
        if (Build.VERSION.SDK_INT < SOC_MODEL_MIN_API)
            return null;
        return Build.SOC_MODEL;
    }

    /**
     * Read a whole procfs file as text: SELinux denials and mid-read issues
     * surface as {@code IOException}/{@code SecurityException} (spec 019 RF-4,
     * never assumed at face value).
     *
     * @param path Host path to read.
     * @return Returns the file text, or {@code null} when unreadable (logged).
     */
    @Nullable
    private static String readWholeProcFile(@NonNull String path) {
        try (FileInputStream in = new FileInputStream(path)) {
            StringBuilder builder = new StringBuilder();
            byte[] buffer = new byte[8192];
            int read;
            while ((read = in.read(buffer, 0, buffer.length)) > 0)
                builder.append(new String(buffer, 0, read, StandardCharsets.UTF_8));
            return builder.toString();
        } catch (IOException | SecurityException e) {
            Logger.logWarnExtended(LOG_TAG, "Failed to read " + path + " (native path kept)\n"
                + e);
            return null;
        }
    }

    /**
     * Bookkeeping of a removed proot session that was served an overlay. Stops
     * the sampler when the last overlay session is gone (RF-6).
     */
    public static synchronized void onProotSessionRemoved() {
        if (sOverlaySessionCount > 0) sOverlaySessionCount--;
        if (sOverlaySessionCount == 0 && sSampler != null) {
            sSampler.stopExecutor();
            sSampler = null;
        }
    }

    /** Whether the sampler is currently running (for lifecycle checks). */
    public static synchronized boolean isSampling() {
        return sSampler != null;
    }

    /**
     * Probe a procfs path for direct readability by this app's uid by actually
     * opening it: SELinux denials surface as {@code IOException}/{@code
     * SecurityException} per spec 010 RF-3 (never assumed at face value).
     *
     * @param path Host path to probe.
     * @return Returns {@code true} if the path could be opened for reading.
     */
    public static boolean isDirectlyReadable(@NonNull String path) {
        try (FileInputStream in = new FileInputStream(path)) {
            in.read();
            return true;
        } catch (IOException | SecurityException e) {
            return false;
        }
    }

    /**
     * Probe a sysfs/procfs directory for direct listability by this app's uid
     * (spec 024). A denied {@code readdir} returns {@code null} from
     * {@code File.list()}; opening a directory as a stream is not meaningful
     * for the PCI probe.
     *
     * @param path Host path to probe.
     * @return Returns {@code true} if the directory could be listed.
     */
    public static boolean isDirectoryReadable(@NonNull String path) {
        try {
            String[] entries = new File(path).list();
            return entries != null;
        } catch (SecurityException e) {
            return false;
        }
    }

    /**
     * Set whether a consumer of the overlay snapshots is visible, so the sampling period can
     * switch between the active and idle values (spec 026 RF-8).
     *
     * @param visible Whether at least one proot session can be reading the snapshots.
     */
    public static void setConsumerVisible(boolean visible) {
        sConsumerVisible = visible;
    }

    private void startExecutor() {
        mExecutor = Executors.newSingleThreadScheduledExecutor(runnable -> {
            Thread thread = new Thread(runnable, "proc-stat-overlay-sampler");
            thread.setDaemon(true);
            thread.setPriority(Thread.MIN_PRIORITY);
            return thread;
        });
        scheduleNextTick(0);
    }

    /** Schedule one tick, then reschedule using the period for the current consumer state. */
    private void scheduleNextTick(long delayMs) {
        final ScheduledExecutorService executor = mExecutor;
        if (executor == null) return;
        mFuture = executor.schedule(() -> {
            sampleOnceSafely();
            RenderMetrics.INSTANCE.onSamplerTick();
            long now = SystemClock.uptimeMillis();
            long nextAt = StartupGuard.nextSampleAtMs(sConsumerVisible, now);
            scheduleNextTick(Math.max(0, nextAt - SystemClock.uptimeMillis()));
        }, delayMs, TimeUnit.MILLISECONDS);
    }

    private void stopExecutor() {
        ScheduledFuture<?> future = mFuture;
        ScheduledExecutorService executor = mExecutor;
        mFuture = null;
        mExecutor = null;
        if (future != null) future.cancel(false);
        if (executor != null) executor.shutdown();
    }

    /** Tick: sample the sources, advance bookkeeping and rewrite the snapshots (RF-2). */
    private void sampleOnceSafely() {
        try {
            sampleOnce();
        } catch (Throwable throwable) {
            // Sampling must never take the process down: log and keep ticking.
            Logger.logErrorExtended(LOG_TAG, "Proc stat overlay tick failed\n"
                + Logger.getStackTraceString(throwable));
        }
    }

    private void sampleOnce() {
        long clockTicks = Os.sysconf(OsConstants._SC_CLK_TCK);
        int cores = Runtime.getRuntime().availableProcessors();
        long bootSec = ProcStatOverlayLibrary.btimeFromBoot(
            System.currentTimeMillis(), SystemClock.elapsedRealtime());

        long tickStartMs = SystemClock.uptimeMillis();
        Map<Integer, PidSample> samples = scanOwnPidSamples();

        Map<Integer, long[]> currentCpuTimes = new HashMap<>();
        for (Map.Entry<Integer, PidSample> entry : samples.entrySet())
            currentCpuTimes.put(entry.getKey(), new long[]{entry.getValue().utime, entry.getValue().stime});

        long elapsedMs = mPreviousTickMs == 0 ? SAMPLE_PERIOD_MS : tickStartMs - mPreviousTickMs;
        mPreviousTickMs = tickStartMs;

        // Pids that appeared during this interval count toward the synthetic fork
        // counter (the first tick only seeds the counter).
        if (mPrevSamplePids.isEmpty()) {
            mProcessesTotal = currentCpuTimes.size();
        } else {
            int newPids = 0;
            for (Integer pid : currentCpuTimes.keySet())
                if (!mPrevSamplePids.contains(pid)) newPids++;
            mProcessesTotal += newPids;
        }
        mPrevSamplePids = new HashSet<>(currentCpuTimes.keySet());

        ProcStatOverlayLibrary.CpuDelta delta = ProcStatOverlayLibrary.advanceCpu(
            mPrevCpuTimes, currentCpuTimes, elapsedMs, cores, clockTicks);
        mPrevCpuTimes.clear();
        mPrevCpuTimes.putAll(delta.next);

        // htop diffs consecutive /proc/stat reads: counters must be cumulative
        // and monotonic across ticks, never reset to the per-tick delta.
        mCumulativeBusy += delta.busy;
        mCumulativeIdle += delta.idle;

        int running;
        int blocked;
        if (mHostLoadavgReadable) {
            int[] counts = parseHostLoadavgCounts();
            running = counts == null ? countOfState(samples, 'R') : counts[0];
            blocked = counts == null ? countOfState(samples, 'D') : counts[1];
        } else {
            running = countOfState(samples, 'R');
            blocked = countOfState(samples, 'D');
        }

        if (mStatOverlayNeeded)
            writeSnapshotAtomic(TermuxConstants.DEBIAN_PROC_OVERLAY_STAT_FILE_PATH,
                ProcStatOverlayLibrary.renderStat(cores, bootSec, mCumulativeBusy, mCumulativeIdle,
                    running, blocked, mProcessesTotal) + "\n");

        if (mMemOverlayNeeded) {
            long[] memoryKb = readMemoryKb();
            if (memoryKb != null)
                writeSnapshotAtomic(TermuxConstants.DEBIAN_PROC_OVERLAY_MEMINFO_FILE_PATH,
                    ProcStatOverlayLibrary.renderMeminfo(memoryKb[0], memoryKb[1]) + "\n");
        }

        if (mLoadOverlayNeeded) {
            double busyLoad = elapsedMs > 0
                ? (double) delta.busy / (clockTicks * cores * elapsedMs / 1000.0d) : 0;
            for (int i = 0; i < LOAD_DECAY.length; i++)
                mLoads[i] = LOAD_DECAY[i] * mLoads[i]
                    + (1 - LOAD_DECAY[i]) * Math.min(cores, busyLoad);
            writeSnapshotAtomic(TermuxConstants.DEBIAN_PROC_OVERLAY_LOADAVG_FILE_PATH,
                ProcStatOverlayLibrary.renderLoadavg(mLoads[0], mLoads[1], mLoads[2],
                    running, samples.size()) + "\n");
        }

        if (mUptimeOverlayNeeded) {
            // Spec 019 enmienda RF-9: exact seconds since boot per tick; btop
            // compares uptimes across reads (per-process CPU, disk activity),
            // so the value must advance with every snapshot.
            double uptimeSec = SystemClock.elapsedRealtime() / 1000.0d;
            writeSnapshotAtomic(TermuxConstants.DEBIAN_PROC_OVERLAY_UPTIME_FILE_PATH,
                ProcStatOverlayLibrary.renderUptime(uptimeSec, uptimeSec * cores) + "\n");
        }
    }

    /**
     * Count the samples whose state equals {@code wanted}.
     *
     * @param samples Samples of the current tick.
     * @param wanted State character to count (e.g. {@code 'R'} run queue, {@code 'D'} blocked).
     * @return Returns the count.
     */
    public static int countOfState(@NonNull Map<Integer, PidSample> samples, char wanted) {
        int count = 0;
        for (PidSample sample : samples.values())
            if (sample != null && sample.state == wanted) count++;
        return count;
    }

    /**
     * Read the stat line of every listed pid the app can access: other uids are
     * expected to be unreadable (hidepid) and those entries are skipped silently.
     *
     * @return Returns samples keyed by pid for all parseable entries.
     */
    @NonNull
    static Map<Integer, PidSample> scanOwnPidSamples() {
        Map<Integer, PidSample> samples = new HashMap<>();
        File[] entries = new File("/proc").listFiles();
        if (entries == null) return samples;
        for (File entry : entries) {
            Integer pid = parsePid(entry.getName());
            if (pid == null || !entry.isDirectory()) continue;
            try (FileInputStream in = new FileInputStream(new File(entry, "stat"))) {
                byte[] bytes = new byte[8192];
                int read = in.read(bytes, 0, bytes.length);
                if (read <= 0) continue;
                PidSample sample = PidSample.parse(new String(bytes, 0, read, StandardCharsets.UTF_8));
                if (sample != null) samples.put(pid, sample);
            } catch (IOException | SecurityException e) {
                // Another uid's entry or a process that died mid-read: skip silently.
            }
        }
        return samples;
    }

    @Nullable
    private static Integer parsePid(@Nullable String name) {
        try {
            return Integer.parseInt(name);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /**
     * Parse the 4th host loadavg field ({@code running/total}) into counts.
     *
     * @return Returns {@code {running, total}}, or {@code null} on unreadable or
     * malformed data.
     */
    @Nullable
    private static int[] parseHostLoadavgCounts() {
        try (FileInputStream in = new FileInputStream(HOST_PROC_LOADAVG_PATH)) {
            byte[] bytes = new byte[256];
            int read = in.read(bytes, 0, bytes.length);
            if (read <= 0) return null;
            String line = new String(bytes, 0, read, StandardCharsets.UTF_8).trim();
            String[] parts = line.split("\\s+");
            if (parts.length < 4) return null;
            String[] counts = parts[3].split("/");
            if (counts.length != 2) return null;
            return new int[]{Integer.parseInt(counts[0]), Integer.parseInt(counts[1])};
        } catch (IOException | SecurityException | IndexOutOfBoundsException | NumberFormatException e) {
            return null;
        }
    }

    /**
     * Memory snapshot values via the Android API (spec 010 RF-4), in kilobytes.
     *
     * @return Returns {@code {totalKb, availableKb}}, or {@code null} if the
     * {@code ActivityManager} did not report them.
     */
    @Nullable
    private long[] readMemoryKb() {
        if (mContext == null) return null;
        ActivityManager activityManager = mContext.getSystemService(ActivityManager.class);
        if (activityManager == null) return null;
        ActivityManager.MemoryInfo info = new ActivityManager.MemoryInfo();
        activityManager.getMemoryInfo(info);
        if (info.totalMem <= 0) return null;
        return new long[]{info.totalMem / 1024L, Math.max(0L, info.availMem) / 1024L};
    }

    /**
     * Write a snapshot as a whole: temp file first, then rename over the target,
     * so htop never parses half a snapshot (RF-7).
     *
     * @param path Target snapshot path.
     * @param content Snapshot content (newline-terminated by the caller).
     */
    private static void writeSnapshotAtomic(@NonNull String path, @NonNull String content) {
        File target = new File(path);
        File temp = new File(target.getParentFile(), target.getName() + ".tmp");
        try (FileOutputStream out = new FileOutputStream(temp)) {
            out.write(content.getBytes(StandardCharsets.UTF_8));
            out.getFD().sync();
        } catch (IOException e) {
            Logger.logErrorExtended(LOG_TAG, String.format(Locale.ROOT,
                "Failed to write snapshot temp file: %s (%s)", temp, e));
            if (!temp.delete()) Logger.logError(LOG_TAG, "Failed to delete temp file: " + temp);
            return;
        }
        if (!temp.renameTo(target))
            Logger.logErrorExtended(LOG_TAG, "Failed to replace snapshot file: " + target);
    }
}
