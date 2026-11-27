package com.termux.app

import android.app.AlertDialog
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.ServiceConnection
import android.content.SharedPreferences
import android.content.res.Configuration
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.SystemClock
import android.view.InputDevice
import android.view.KeyEvent
import android.view.View
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.view.WindowManager
import android.widget.ListView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModelProvider
import com.estrin217.filemanager.FileOperationsHelper
import com.estrin217.filemanager.compose.RunPlan
import com.estrin217.filemanager.compose.RunPolicy
import com.termux.R
import com.termux.app.activities.HelpActivity
import com.termux.app.activities.SettingsComposeActivity
import com.termux.app.api.file.FileReceiverActivity
import com.termux.app.models.UserAction
import com.termux.shared.activity.ActivityUtils
import com.termux.shared.activities.ReportActivity
import com.termux.shared.android.AndroidUtils
import com.termux.shared.android.PermissionUtils
import com.termux.shared.data.DataUtils
import com.termux.shared.errors.Error
import com.termux.shared.file.FileUtils
import com.termux.shared.interact.MessageDialogUtils
import com.termux.shared.interact.ShareUtils
import com.termux.shared.logger.Logger
import com.termux.shared.markdown.MarkdownUtils
import com.termux.shared.models.ReportInfo
import com.termux.shared.shell.ShellUtils
import com.termux.shared.termux.TermuxConstants
import com.termux.shared.termux.TermuxConstants.TERMUX_APP.TERMUX_ACTIVITY
import com.termux.shared.termux.TermuxUtils
import com.termux.shared.termux.crash.TermuxCrashUtils
import com.termux.shared.termux.data.TermuxUrlUtils
import com.termux.shared.termux.settings.preferences.TermuxAppSharedPreferences
import com.termux.shared.termux.settings.properties.TermuxAppSharedProperties
import com.termux.shared.termux.settings.properties.TermuxPropertyConstants
import com.termux.shared.termux.shell.command.environment.ProotShellEnvironment
import com.termux.shared.termux.shell.command.runner.terminal.TermuxSession
import com.termux.shared.termux.theme.TermuxThemeUtils
import com.termux.shared.view.KeyboardUtils
import com.termux.BuildConfig
import com.termux.terminal.DiagnosticsDumper
import com.termux.terminal.RenderMetrics
import com.termux.terminal.TerminalSession
import com.termux.terminal.compose.ComposeTerminalSessionClient
import com.termux.terminal.compose.ComposeTerminalViewClient
import com.termux.terminal.compose.BrowserLogic
import com.termux.terminal.compose.CustomTabsOpener
import com.termux.terminal.compose.DebianInstallerFlowPolicy
import com.termux.terminal.compose.DebianInstallerScreen
import com.termux.terminal.compose.ExtraKeysConfig
import com.termux.terminal.compose.TerminalColorSchemeLoader
import com.termux.terminal.compose.TerminalFontCatalog
import com.termux.terminal.compose.TerminalFontImporter
import com.termux.terminal.compose.TerminalFontLoader
import com.termux.terminal.compose.TerminalMoreAction
import com.termux.terminal.compose.TerminalMoreMenuUiState
import com.termux.terminal.compose.TerminalPalette
import com.termux.terminal.compose.TermuxExpressiveTheme
import com.termux.terminal.compose.TermuxMainScreen
import com.termux.terminal.compose.TermuxSessionUiModel
import com.termux.terminal.compose.TermuxViewModel
import com.termux.terminal.compose.TerminalViewRegistry
import com.termux.terminal.compose.settings.ThemeCatalog
import com.termux.terminal.x11.X11EmbeddedSettingsPolicy
import com.termux.x11.LorieApp
import com.termux.x11.Prefs
import androidx.activity.enableEdgeToEdge
import androidx.core.content.FileProvider
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import java.io.File
import kotlin.math.abs

/**
 * A terminal emulator activity using Jetpack Compose.
 *
 * This activity provides a modern UI for the terminal emulator using:
 * - Jetpack Compose for UI rendering
 * - The native [com.termux.view.TerminalView] hosted via AndroidView for terminal display
 * - Material Design 3 for UI components
 *
 * The activity binds to [TermuxService] for session management and uses
 * [TermuxViewModel] for UI state management.
 */
class TermuxComposeActivity : ComponentActivity(), ServiceConnection {

    companion object {
        private const val LOG_TAG = "TermuxComposeActivity"
        private const val MAX_SESSIONS = 8

        /** Refresh rate targeted by the "force 60 Hz" battery preference, in Hz. */
        private const val FORCE_60HZ_TARGET_REFRESH_RATE = 60f

        /**
         * Build a launch intent for the Compose activity.
         *
         * @param context The [Context] to create the intent with
         * @return An [Intent] targeting [TermuxComposeActivity]
         */
        @JvmStatic
        fun newInstance(context: Context): Intent =
            Intent(context, TermuxComposeActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

        /**
         * Start the Compose activity, bringing it to the foreground.
         *
         * @param context The [Context] to start the activity from
         */
        @JvmStatic
        fun startTermuxActivity(context: Context) {
            ActivityUtils.startActivity(context, newInstance(context))
        }

        /**
         * Broadcast a style reload request to the Compose activity.
         *
         * Works as a proxy for the activity and is called when a new session executes
         * (see {@link TermuxService#createTermuxSession(ExecutionCommand)}).
         *
         * @param context The [Context] to send the broadcast from
         * @param recreateActivity Whether the activity should be recreated after reloading
         */
        @JvmStatic
        fun updateTermuxActivityStyling(context: Context, recreateActivity: Boolean) {
            val stylingIntent = Intent(TERMUX_ACTIVITY.ACTION_RELOAD_STYLE)
                .putExtra(TERMUX_ACTIVITY.EXTRA_RECREATE_ACTIVITY, recreateActivity)
            context.sendBroadcast(stylingIntent)
        }
    }

    private var mTermuxService: TermuxService? = null
    private var mIsBound = false
    private var mIsVisible = false
    private var mIsActivityRecreated = false

    /** Spec 026 RF-1: periodic logcat dump of the diagnostic counters, debug builds only. */
    private val mDiagnosticsDumper = DiagnosticsDumper(10_000L)
    private var mDiagnosticsHandler: Handler? = null
    private val mDiagnosticsRunnable = object : Runnable {
        override fun run() {
            if (mDiagnosticsDumper.shouldDump(SystemClock.uptimeMillis()))
                Logger.logDebug(LOG_TAG, "RenderMetrics: " + RenderMetrics.INSTANCE.dumpAndReset())
            mDiagnosticsHandler?.postDelayed(this, 10_000L)
        }
    }

    /** Compose state mirror of the keep-screen-on preference so the menu checkmark updates. */
    private var mIsKeepScreenOnEnabled by mutableStateOf(false)

    /**
     * Non-null while the terminal "More" bottom sheet is open. Built by [showMoreMenu] with
     * the item visibility/labels (parity with the legacy `onCreateContextMenu` conditions).
     */
    private var mMoreMenuState by mutableStateOf<TerminalMoreMenuUiState?>(null)

    /**
     * Incremented on every resume. Reading it from composition makes the terminal palette
     * recompute when returning from the Settings screen (custom color scheme toggle).
     */
    private var mPaletteRevision by mutableIntStateOf(0)

    /**
     * Incremented on every resume. Reading it from composition makes the terminal font and the
     * ligature setting reload when returning from the Settings screen (font selector).
     */
    private var mFontRevision by mutableIntStateOf(0)

    private lateinit var mProperties: TermuxAppSharedProperties
    private lateinit var mPreferences: TermuxAppSharedPreferences

    private lateinit var mViewModel: TermuxViewModel
    private lateinit var mTerminalSessionClient: ComposeTerminalSessionClient
    private lateinit var mTerminalViewClient: ComposeTerminalViewClient

    /**
     * Lorie preference store used by the embedded X11 tabs (spec 036). The app
     * is hosted by [LorieApp], so this is the same store the tabs read.
     */
    private var mX11Prefs: Prefs? = null

    /** Re-applies window settings when X11 preferences change in Settings. */
    private var mX11PrefsListener: SharedPreferences.OnSharedPreferenceChangeListener? = null

    /** Whether the Volume Down key is currently held (virtual Ctrl). */
    private var mVirtualControlKeyDown = false

    /** Whether the Volume Up key is currently held (virtual Fn). */
    private var mVirtualFnKeyDown = false

    /** Failsafe flag pending a Debian install (used by installer retry). */
    private var mPendingFailSafe = false

    /** Wi-Fi-only flag pending a Debian install (spec 028, used by installer retry). */
    private var mPendingWifiOnly = false

    /** Receiver for style-reload, crash and storage-permission broadcasts while visible. */
    private var mTermuxActivityBroadcastReceiver: BroadcastReceiver? = null

    /** System file picker for importing a font from shared storage into ~/.termux/font.ttf. */
    private val mFontPickerLauncher =
        registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri == null) return@registerForActivityResult
            val error = TerminalFontImporter.importFont(this, uri)
            if (error != null) {
                Logger.logErrorExtended(LOG_TAG, "Font import failed\n" + error)
                Toast.makeText(this, R.string.font_import_failed, Toast.LENGTH_LONG).show()
            } else {
                mPreferences.setTerminalFont(TerminalFontCatalog.CUSTOM_FONT_ID)
                // Reload the Typeface in the active terminal via the composition.
                mFontRevision++
                Toast.makeText(this, R.string.font_import_ok, Toast.LENGTH_SHORT).show()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        Logger.logDebug(LOG_TAG, "onCreate")

        if (BuildConfig.DEBUG) {
            RenderMetrics.INSTANCE.setEnabled(true)
            mDiagnosticsHandler = Handler(Looper.getMainLooper())
            mDiagnosticsHandler?.postDelayed(mDiagnosticsRunnable, 10_000L)
        }

        mIsActivityRecreated = savedInstanceState?.getBoolean("activity_recreated", false) ?: false

        // Delete ReportInfo serialized object files from cache older than 14 days
        ReportActivity.deleteReportInfoFilesOlderThanXDays(this, 14, false)

        mProperties = TermuxAppSharedProperties.getProperties()
        mPreferences = TermuxAppSharedPreferences.build(this, true)
        mViewModel = ViewModelProvider(this)[TermuxViewModel::class.java]
        // Lazily resolved here: `application` is not attached during construction.
        mX11Prefs = (application as? LorieApp)?.getPrefs(application as LorieApp)
        mTerminalSessionClient = ComposeTerminalSessionClient(mViewModel, ::removeSession)
        mTerminalViewClient = ComposeTerminalViewClient(mViewModel, mProperties, ::removeSession, ::showMoreMenu, ::handleOpenLink)

        // Apply keep screen on flag if previously enabled via the more options menu
        mIsKeepScreenOnEnabled = mPreferences.shouldKeepScreenOn()
        if (mIsKeepScreenOnEnabled) {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }

        // Switch to the maximum refresh rate at the current resolution (or 60 Hz if forced)
        applyPreferredRefreshRate()

        // Load configurations from preferences into the ViewModel
        loadExtraKeysConfig()
        applyCurrentX11DisplaySettings()
        mViewModel.setFontSize(mPreferences.getFontSize().toFloat())
        mViewModel.setNativeRenderer(mPreferences.isNativeComposeRendererEnabled())
        mViewModel.setHyperlinksEnabled(mPreferences.isTerminalHyperlinksEnabled())
        mViewModel.setImagesEnabled(mPreferences.isTerminalImagesEnabled())

        // Spec 036: react to X11 preference changes made in the Settings activity.
        mX11PrefsListener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
            runOnUiThread { applyCurrentX11DisplaySettings() }
        }
        mX11Prefs?.get()?.registerOnSharedPreferenceChangeListener(mX11PrefsListener)

        val serviceIntent = Intent(this, TermuxService::class.java)
        startService(serviceIntent)
        bindService(serviceIntent, this, BIND_AUTO_CREATE)

        // The file manager launcher shortcut also cold-starts the app, where
        // onNewIntent never runs (spec 008, RF-16).
        handleIntent(intent)

        setContent {
            // Disk-backed font/palette loads are keyed on revision + pref values so unrelated
            // recompositions (menu state, uiState) do not re-read assets or colors.properties;
            // mFontRevision/mPaletteRevision still force a reload after Settings.
            val fontId = mPreferences.getTerminalFont()
            val terminalTypeface = remember(mFontRevision, fontId) {
                TerminalFontLoader.resolve(this@TermuxComposeActivity, fontId)
            }
            val themeId = mPreferences.getAppTheme()
            TermuxExpressiveTheme(themeId = themeId, terminalTypeface = terminalTypeface) {
                // Spec 036: window effects follow the active tab, including tab switches.
                LaunchedEffect(Unit) {
                    mViewModel.uiState.collect { uiState ->
                        applyX11DisplaySettings(uiState.activeSessionModel is TermuxSessionUiModel.X11)
                    }
                }
                val useCustomColorScheme = mPreferences.shouldUseCustomColorScheme()
                val customColorScheme = remember(mPaletteRevision, useCustomColorScheme) {
                    if (useCustomColorScheme) TerminalColorSchemeLoader.load() else null
                }
                // Spec 037: a valid custom file wins; otherwise use the selected theme's scheme.
                val paletteScheme = ThemeCatalog.paletteFor(themeId, customColorScheme)
                val palette = TerminalPalette.fromTheme(paletteScheme)
                val enableLigatures = mPreferences.isTerminalFontLigaturesEnabled()
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val uiState by mViewModel.uiState.collectAsState()
                    if (uiState.debianInstaller.visible) {
                        DebianInstallerScreen(
                            viewModel = mViewModel,
                            onStart = { wifiOnly -> confirmDebianInstall(wifiOnly) },
                            onRetry = { startDebianInstall(mPendingFailSafe, mPendingWifiOnly) },
                            onFailsafe = {
                                mViewModel.hideDebianInstaller()
                                addNewSession(true, null)
                            }
                        )
                    } else {
                    TermuxMainScreen(
                        viewModel = mViewModel,
                        viewClient = mTerminalViewClient,
                        palette = palette,
                        typeface = terminalTypeface,
                        enableLigatures = enableLigatures,
                        isKeepScreenOnEnabled = mIsKeepScreenOnEnabled,
                        onSetKeepScreenOn = { enabled -> setKeepScreenOn(enabled) },
                        onOpenHelp = {
                            ActivityUtils.startActivity(
                                this@TermuxComposeActivity,
                                Intent(this@TermuxComposeActivity, HelpActivity::class.java)
                            )
                        },
                        onCreateSession = { addNewSession(false, null) },
                        onRemoveSession = { session -> removeSession(session) },
                        onToggleKeyboard = { toggleKeyboard() },
                        onPasteFromClipboard = { pasteFromClipboard() },
                        onOpenFileManager = { addFileManagerSession(null) },
                        onOpenX11 = { addX11Session() },
                        onOpenBrowser = { CustomTabsOpener.open(this@TermuxComposeActivity, CustomTabsOpener.DRAWER_URL) },
                        onOpenLink = { handleOpenLink(it) },
                        onNewFileManagerTab = { addFileManagerSession(null) },
                        onCreateFileManagerShortcut = { createFileManagerLauncherShortcut(it) },
                        onCreateFileShortcut = { createFileLauncherShortcut(it) },
                        onOpenInTerminal = { openTerminalIn(it) },
                        onEditFile = { openFileInEditor(it) },
                        onRunInTerminal = { runFileInTerminal(it) },
                        onOpenSettings = {
                            ActivityUtils.startActivity(
                                this@TermuxComposeActivity,
                                Intent(this@TermuxComposeActivity, SettingsComposeActivity::class.java)
                            )
                        },
                        moreMenuState = mMoreMenuState,
                        onShowMoreMenu = { showMoreMenu() },
                        onMoreMenuAction = { action -> onMoreMenuAction(action) },
                        onDismissMoreMenu = { dismissMoreMenu() }
                    )
                    }
                }
            }
        }
    }

    /** Re-applies X11 display rules using the currently active session. */
    private fun applyCurrentX11DisplaySettings() {
        applyX11DisplaySettings(
            mViewModel.uiState.value.activeSessionModel is TermuxSessionUiModel.X11
        )
    }

    /**
     * Applies lorie preferences that affect the window of the embedded X11 tab
     * (spec 036 RF-1..RF-3). Never recreates the activity or touches sessions.
     *
     * @param activeIsX11 Whether the focused tab is an X11 session.
     */
    private fun applyX11DisplaySettings(activeIsX11: Boolean) {
        val prefs = mX11Prefs ?: return

        val fullscreen = X11EmbeddedSettingsPolicy.fullscreenFor(
            activeIsX11,
            runCatching { prefs.fullscreen.get() }.getOrDefault(false)
        )
        applySystemBars(fullscreen)

        val orientation = if (activeIsX11) {
            runCatching { prefs.forceOrientation.get() }.getOrDefault("auto")
        } else {
            "auto"
        }
        val requested = X11EmbeddedSettingsPolicy.orientationFor(orientation)
        if (requestedOrientation != requested) requestedOrientation = requested

        val x11ExtraKeys = runCatching { prefs.showAdditionalKbd.get() }.getOrDefault(false)
        mViewModel.setExtraKeysVisible(
            X11EmbeddedSettingsPolicy.extraKeysFor(
                activeIsX11, x11ExtraKeys, mPreferences.shouldShowTerminalToolbar()
            )
        )
    }

    /** Hides or shows system bars without changing the app's edge-to-edge layout. */
    private fun applySystemBars(fullscreen: Boolean) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val controller: WindowInsetsController = window.insetsController ?: return
            if (fullscreen) {
                controller.hide(WindowInsets.Type.systemBars())
                controller.systemBarsBehavior =
                    WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            } else {
                controller.show(WindowInsets.Type.systemBars())
            }
        } else {
            @Suppress("DEPRECATION")
            window.decorView.systemUiVisibility = if (fullscreen) {
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
                    View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION or
                    View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
                    View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
                    View.SYSTEM_UI_FLAG_FULLSCREEN or
                    View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
            } else {
                0
            }
        }
    }

    override fun onStart() {
        super.onStart()
        Logger.logDebug(LOG_TAG, "onStart")
        mIsVisible = true
        registerTermuxActivityBroadcastReceiver()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean("activity_recreated", true)
    }

    override fun onResume() {
        super.onResume()
        Logger.logDebug(LOG_TAG, "onResume")

        // Sync SharedPreferences → TermuxViewModel (bridge from Settings screen)
        applyCurrentX11DisplaySettings()
        mViewModel.setFontSize(mPreferences.getFontSize().toFloat())
        mViewModel.setNativeRenderer(mPreferences.isNativeComposeRendererEnabled())
        mViewModel.setHyperlinksEnabled(mPreferences.isTerminalHyperlinksEnabled())
        mViewModel.setImagesEnabled(mPreferences.isTerminalImagesEnabled())
        // Recompute the terminal palette (custom color scheme may have changed in Settings).
        mPaletteRevision++
        // Reload the terminal font and ligature setting (may have changed in Settings).
        mFontRevision++
        // Re-apply the display refresh rate (the 60 Hz preference may have changed in Settings).
        applyPreferredRefreshRate()

        // Check if a crash happened on last run of the app or if a plugin crashed and show a
        // notification with the crash details if it did
        TermuxCrashUtils.notifyAppCrashFromCrashLogFile(this, LOG_TAG)
    }

    override fun onPause() {
        super.onPause()
        Logger.logDebug(LOG_TAG, "onPause")
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        Logger.logDebug(LOG_TAG, "onConfigurationChanged: ${newConfig.orientation}")
        // WebView will auto-resize via Compose layout; trigger fit after layout
        mViewModel.uiState.value.activeSession?.let { session ->
            val cols = session.getEmulator()?.mColumns ?: return
            val rows = session.getEmulator()?.mRows ?: return
            Logger.logDebug(LOG_TAG, "Terminal size: ${cols}x${rows}")
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        if (intent == null) return
        val action = intent.action
        if (Intent.ACTION_RUN == action) {
            val isFailSafe = intent.getBooleanExtra(TERMUX_ACTIVITY.EXTRA_FAILSAFE_SESSION, false)
            if (mTermuxService != null) {
                // Consume the shortcut request so a later activity recreation
                // (rotation) does not re-process the same intent.
                intent.action = null
                addNewSession(isFailSafe, null)
            }
        } else if (TERMUX_ACTIVITY.ACTION_OPEN_FILE_MANAGER == action) {
            // File manager launcher shortcut (spec 008, RF-16): no terminal
            // service needed, so it works cold-started too.
            val path = intent.getStringExtra(TERMUX_ACTIVITY.EXTRA_OPEN_FILE_MANAGER_PATH)
            intent.action = null
            addFileManagerSession(path)
        } else if (TERMUX_ACTIVITY.ACTION_OPEN_FILE == action) {
            // File item launcher shortcut (spec 009, RF-11): opens the file
            // with its Android app; consume the action so a later recreation
            // (rotation) does not re-process the same intent.
            val path = intent.getStringExtra(TERMUX_ACTIVITY.EXTRA_OPEN_FILE_PATH)
            intent.action = null
            val file = path?.let { File(it) }
            if (file != null && file.exists()) {
                openFileWithSystem(file)
            } else {
                // Deleted after pinning (or a bad path): plain file manager
                // tab instead of an error, per spec 009 decision.
                addFileManagerSession(null)
            }
        }
    }

    /**
     * Opens an additional file manager session, honoring the sessions cap
     * (spec 008, RF-10); optionally at a given folder (launcher shortcut).
     *
     * @param initialPath Optional folder the session opens at.
     */
    private fun addFileManagerSession(initialPath: String? = null) {
        if (mViewModel.uiState.value.sessions.size >= MAX_SESSIONS) {
            Toast.makeText(this, R.string.title_max_terminals_reached, Toast.LENGTH_SHORT).show()
        } else {
            mViewModel.createFileManagerSession(
                getString(R.string.title_activity_file_manager), initialPath
            )
        }
    }

    /**
     * Opens a new X11 session tab, honoring the sessions cap (spec 014, RF-2).
     * The tab is purely UI backed: closing it later never touches TermuxService.
     */
    private fun addX11Session() {
        if (mViewModel.uiState.value.sessions.size >= MAX_SESSIONS) {
            Toast.makeText(this, R.string.title_max_terminals_reached, Toast.LENGTH_SHORT).show()
        } else {
            mViewModel.createX11Session()
        }
    }

    /**
     * Routes a link tap per the Custom Tab preference (spec 025, RF-1/RF-3/RF-4):
     * http/s with the preference on opens a Custom Tab; everything else — including
     * when the preference is off — is handed to the system browser (RF-3).
     *
     * @param uri the identified link URI (spec 003 allowlist output)
     */
    private fun handleOpenLink(uri: String) {
        val internal = mPreferences.isLinksInternalBrowserEnabled()
        when (BrowserLogic.routeLink(uri, internal)) {
            BrowserLogic.LinkRoute.CUSTOM_TAB -> CustomTabsOpener.open(this, uri)
            BrowserLogic.LinkRoute.EXTERNAL -> ShareUtils.openUrl(this, uri)
        }
    }

    /**
     * Pins a launcher shortcut that opens the app in a file manager session
     * at [folder] (spec 008, RF-16); announces when the launcher refuses.
     *
     * @param folder The folder to pin.
     */
    private fun createFileManagerLauncherShortcut(folder: File) {
        if (!ShortcutManagerCompat.isRequestPinShortcutSupported(this)) {
            Toast.makeText(this, R.string.error_filemanager_shortcut_unsupported, Toast.LENGTH_LONG).show()
            return
        }
        val label = folder.name.ifBlank { "Root" }
        val shortcutId = "fm_" + Integer.toHexString(folder.absolutePath.hashCode())
        val intent = Intent(this, TermuxComposeActivity::class.java)
            .setAction(TERMUX_ACTIVITY.ACTION_OPEN_FILE_MANAGER)
            .putExtra(TERMUX_ACTIVITY.EXTRA_OPEN_FILE_MANAGER_PATH, folder.absolutePath)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        val shortcut = ShortcutInfoCompat.Builder(this, shortcutId)
            .setShortLabel(label)
            .setIcon(IconCompat.createWithResource(this, R.drawable.ic_folder))
            .setIntent(intent)
            .build()
        ShortcutManagerCompat.requestPinShortcut(this, shortcut, null)
    }

    /**
     * Pins a launcher shortcut that opens [file] with its Android app
     * (spec 009, RF-11); announces when the launcher refuses.
     *
     * @param file The file to pin.
     */
    private fun createFileLauncherShortcut(file: File) {
        if (!ShortcutManagerCompat.isRequestPinShortcutSupported(this)) {
            Toast.makeText(this, R.string.error_filemanager_shortcut_unsupported, Toast.LENGTH_LONG).show()
            return
        }
        val label = file.name.ifBlank { "Root" }
        val shortcutId = "fmf_" + Integer.toHexString(file.absolutePath.hashCode())
        val intent = Intent(this, TermuxComposeActivity::class.java)
            .setAction(TERMUX_ACTIVITY.ACTION_OPEN_FILE)
            .putExtra(TERMUX_ACTIVITY.EXTRA_OPEN_FILE_PATH, file.absolutePath)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        val shortcut = ShortcutInfoCompat.Builder(this, shortcutId)
            .setShortLabel(label)
            .setIcon(IconCompat.createWithResource(this, R.drawable.ic_file))
            .setIntent(intent)
            .build()
        ShortcutManagerCompat.requestPinShortcut(this, shortcut, null)
    }

    /**
     * Opens [file] with its Android app through the {@link FileProvider},
     * the same `ACTION_VIEW` flow the file manager host paints; silent
     * failure falls back to a toast.
     *
     * @param file The host file to open.
     */
    private fun openFileWithSystem(file: File) {
        try {
            val uri = FileProvider.getUriForFile(
                this, "$packageName.fileprovider", file
            )
            val intent = Intent(Intent.ACTION_VIEW)
                .setDataAndType(uri, FileOperationsHelper.getMimeType(file.name))
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            startActivity(Intent.createChooser(intent, file.name))
        } catch (e: Exception) {
            Logger.logStackTraceWithMessage(
                LOG_TAG, "Failed to open file: " + file.absolutePath, e
            )
            Toast.makeText(this, R.string.error_file_open_failed, Toast.LENGTH_SHORT).show()
        }
    }

    override fun onStop() {
        super.onStop()
        Logger.logDebug(LOG_TAG, "onStop")
        mIsVisible = false
        unregisterTermuxActivityBroadcastReceiver()

        // Save current session handle for restoration after rotation
        val session = mViewModel.uiState.value.activeSession
        if (session != null) {
            mPreferences.setCurrentSession(session.mHandle)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        Logger.logDebug(LOG_TAG, "onDestroy")

        mX11PrefsListener?.let { mX11Prefs?.get()?.unregisterOnSharedPreferenceChangeListener(it) }
        mX11PrefsListener = null

        mDiagnosticsHandler?.removeCallbacks(mDiagnosticsRunnable)
        mDiagnosticsHandler = null
        RenderMetrics.INSTANCE.setEnabled(false)

        mTermuxService?.unsetComposeTerminalSessionClient()
        mTermuxService = null

        if (mIsBound) {
            try {
                unbindService(this)
            } catch (e: Exception) {
                Logger.logDebug(LOG_TAG, "Error unbinding service: ${e.message}")
            }
            mIsBound = false
        }
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        // Handle volume keys as virtual Ctrl/Fn
        if (handleVirtualKeys(keyCode, event, down = true)) {
            return true
        }

        // Handle Ctrl+Alt shortcuts
        if (handleCtrlAltShortcuts(keyCode, event)) {
            return true
        }

        return super.onKeyDown(keyCode, event)
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent): Boolean {
        if (handleVirtualKeys(keyCode, event, down = false)) {
            return true
        }

        return super.onKeyUp(keyCode, event)
    }

    /**
     * Handle volume keys as virtual modifier keys.
     * Volume Down = Ctrl, Volume Up = Fn.
     */
    private fun handleVirtualKeys(keyCode: Int, event: KeyEvent, down: Boolean): Boolean {
        if (mProperties.areVirtualVolumeKeysDisabled()) {
            return false
        }

        // Don't steal from full external keyboards
        val inputDevice = event.device
        if (inputDevice != null && inputDevice.keyboardType == InputDevice.KEYBOARD_TYPE_ALPHABETIC) {
            return false
        }

        return when (keyCode) {
            KeyEvent.KEYCODE_VOLUME_DOWN -> {
                mVirtualControlKeyDown = down
                true
            }
            KeyEvent.KEYCODE_VOLUME_UP -> {
                mVirtualFnKeyDown = down
                true
            }
            else -> false
        }
    }

    /**
     * Handle Ctrl+Alt keyboard shortcuts for session management.
     */
    private fun handleCtrlAltShortcuts(keyCode: Int, event: KeyEvent): Boolean {
        val ctrlDown = event.isCtrlPressed
        val altDown = event.isAltPressed

        if (!ctrlDown || !altDown) return false

        when (keyCode) {
            KeyEvent.KEYCODE_N -> {
                addNewSession(false, null)
                return true
            }
            KeyEvent.KEYCODE_P -> {
                mViewModel.previousSession()
                return true
            }
            KeyEvent.KEYCODE_K -> {
                toggleKeyboard()
                return true
            }
            KeyEvent.KEYCODE_C -> {
                addNewSession(false, null)
                return true
            }
            KeyEvent.KEYCODE_V -> {
                pasteFromClipboard()
                return true
            }
            KeyEvent.KEYCODE_W -> {
                val model = mViewModel.uiState.value.activeSessionModel
                if (model != null) {
                    removeSession(model)
                }
                return true
            }
            KeyEvent.KEYCODE_M -> {
                mViewModel.toggleDrawer()
                return true
            }
            KeyEvent.KEYCODE_DPAD_LEFT -> {
                mViewModel.setDrawerOpen(true)
                return true
            }
            KeyEvent.KEYCODE_DPAD_RIGHT -> {
                mViewModel.setDrawerOpen(false)
                return true
            }
            KeyEvent.KEYCODE_MINUS -> {
                adjustFontSize(-1f)
                return true
            }
            KeyEvent.KEYCODE_EQUALS -> {
                adjustFontSize(1f)
                return true
            }
            in KeyEvent.KEYCODE_1..KeyEvent.KEYCODE_9 -> {
                val sessionIndex = keyCode - KeyEvent.KEYCODE_1
                mViewModel.switchSession(sessionIndex)
                return true
            }
            KeyEvent.KEYCODE_0 -> {
                mViewModel.switchSession(9)
                return true
            }
        }

        return false
    }

    /**
     * Get the virtual Ctrl key state (from Volume Down).
     */
    fun isVirtualControlKeyDown(): Boolean = mVirtualControlKeyDown

    /**
     * Get the virtual Fn key state (from Volume Up).
     */
    fun isVirtualFnKeyDown(): Boolean = mVirtualFnKeyDown

    override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
        Logger.logDebug(LOG_TAG, "onServiceConnected")

        val binder = service as? TermuxService.LocalBinder ?: return
        mTermuxService = binder.service
        mIsBound = true

        // Take over session client callbacks from the service client so that the
        // TerminalView gets screen update notifications
        mTermuxService?.setComposeTerminalSessionClient(mTerminalSessionClient)

        if (mTermuxService?.isTermuxSessionsEmpty == true) {
            if (mIsVisible) {
                TermuxInstaller.setupBootstrapIfNeeded(this) {
                    if (mTermuxService == null) return@setupBootstrapIfNeeded
                    // Handle initial intent (e.g., shortcuts with ACTION_RUN)
                    val launchIntent = intent
                    val isFailSafe = launchIntent?.getBooleanExtra(
                        TERMUX_ACTIVITY.EXTRA_FAILSAFE_SESSION, false
                    ) ?: false
                    // Consume the shortcut request so a later activity recreation
                    // (rotation) does not re-process the same intent.
                    if (launchIntent != null && Intent.ACTION_RUN == launchIntent.action) {
                        launchIntent.action = null
                    }
                    ensureProotAndDebian(isFailSafe)
                }
            }
        } else {
            val svc = mTermuxService ?: return
            val sessionsCount = svc.getTermuxSessionsSize()
            for (i in 0 until sessionsCount) {
                val termuxSession = svc.getTermuxSession(i)
                if (termuxSession != null) {
                    val terminalSession = termuxSession.getTerminalSession()
                    // Idempotent: skip sessions already present in the UI (rotation recovery
                    // keeps the ViewModel alive, so re-seeding without a guard would duplicate).
                    val alreadyPresent = mViewModel.uiState.value.sessions.any {
                        it is TermuxSessionUiModel.Terminal && it.session == terminalSession
                    }
                    if (!alreadyPresent) {
                        val sessionName = termuxSession.getExecutionCommand()?.shellName ?: "Session ${i + 1}"
                        mViewModel.addSession(terminalSession, sessionName)
                    }
                }
            }

            // Restore active session from saved handle (rotation recovery)
            if (mIsActivityRecreated) {
                val savedHandle = mPreferences.currentSession
                if (savedHandle != null) {
                    val savedSession = svc.getTerminalSessionForHandle(savedHandle)
                    if (savedSession != null) {
                        val state = mViewModel.uiState.value
                        val index = state.sessions.indexOfFirst {
                            it is TermuxSessionUiModel.Terminal && it.session == savedSession
                        }
                        if (index >= 0) {
                            mViewModel.switchSession(index)
                        }
                    }
                }
            }

            // Honor a shortcut intent delivered on a cold start when sessions already
            // exist (the bootstrap path above only runs when the service has no sessions).
            // handleIntent no-ops for non ACTION_RUN intents and consumes the action so
            // recreation does not re-process it.
            handleIntent(intent)
        }

        // Notify other apps that Termux opened
        TermuxUtils.sendTermuxOpenedBroadcast(this)
    }

    override fun onServiceDisconnected(name: ComponentName?) {
        Logger.logDebug(LOG_TAG, "onServiceDisconnected")
        mTermuxService = null
        mIsBound = false
    }

    /**
     * Ensure the bundled proot binary and the Debian rootfs are installed
     * before opening the first session (Fase 3).
     *
     * @param isFailSafe Whether a failsafe session was requested
     */
    private fun ensureProotAndDebian(isFailSafe: Boolean) {
        mPendingFailSafe = isFailSafe
        Thread {
            val prootError = TermuxInstaller.installProotIfNeeded(this)
            runOnUiThread {
                if (prootError != null) {
                    showProotErrorDialog(prootError)
                } else if (isFailSafe || DebianInstaller.isInstalled()) {
                    addNewSession(isFailSafe, null)
                } else if (DebianInstallerFlowPolicy.shouldShowConsent(
                        consentAccepted = mPreferences.isDebianInstallConsentAccepted(),
                        isFailSafe = isFailSafe,
                        rootfsInstalled = false
                    )
                ) {
                    // Spec 028 RF-1: ask before the very first download.
                    mPendingWifiOnly = false
                    mViewModel.showDebianInstaller(showIntro = true)
                } else {
                    startDebianInstall(isFailSafe, mPreferences.isDebianInstallWifiOnly())
                }
            }
        }.start()
    }

    private fun showProotErrorDialog(error: Error) {
        Logger.logError(LOG_TAG, Error.getMinimalErrorString(error))
        android.app.AlertDialog.Builder(this)
            .setTitle(R.string.bootstrap_error_title)
            .setMessage(Error.getMinimalErrorString(error))
            .setNegativeButton(R.string.bootstrap_error_abort) { dialog, _ ->
                dialog.dismiss()
                finish()
            }
            .setPositiveButton(R.string.bootstrap_error_try_again) { dialog, _ ->
                dialog.dismiss()
                ensureProotAndDebian(mPendingFailSafe)
            }
            .show()
    }

    /**
     * Whether the active network has a Wi-Fi transport (spec 028, RF-3).
     *
     * @return Returns {@code true} only when a Wi-Fi network is active
     */
    private fun isOnWifi(): Boolean {
        val connectivityManager = getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val network = connectivityManager.activeNetwork ?: return false
        val capabilities = connectivityManager.getNetworkCapabilities(network) ?: return false
        return capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
    }

    /**
     * Persist the first-install consent and start the download (spec 028, RF-2, RF-3).
     *
     * A Wi-Fi-only choice with no active Wi-Fi network shows an inline error in the intro
     * and does not record consent, so the user can correct the choice and try again.
     *
     * @param wifiOnly Whether the user restricted downloads to Wi-Fi
     */
    private fun confirmDebianInstall(wifiOnly: Boolean) {
        if (DebianInstallerFlowPolicy.shouldBlockForWifi(wifiOnly, isOnWifi())) {
            mViewModel.setDebianInstallerError(getString(R.string.debian_installer_wifi_required))
            return
        }
        mPreferences.setDebianInstallConsentAccepted(true)
        mPreferences.setDebianInstallWifiOnly(wifiOnly)
        startDebianInstall(mPendingFailSafe, wifiOnly)
    }

    /**
     * Start (or attach to) the Debian rootfs installation with Compose progress.
     *
     * @param isFailSafe Whether to open a failsafe session after install
     * @param wifiOnly Whether downloads are restricted to Wi-Fi
     */
    private fun startDebianInstall(isFailSafe: Boolean, wifiOnly: Boolean) {
        mPendingFailSafe = isFailSafe
        mPendingWifiOnly = wifiOnly
        mViewModel.showDebianInstaller(showIntro = false, wifiOnly = wifiOnly)
        if (DebianInstallerFlowPolicy.shouldBlockForWifi(wifiOnly, isOnWifi())) {
            mViewModel.setDebianInstallerError(getString(R.string.debian_installer_wifi_required))
            return
        }
        DebianInstaller.install(this, object : DebianInstaller.Listener {
            override fun onProgress(phase: DebianInstaller.Phase, done: Long, total: Long) {
                val progress = if (total > 0) done.toFloat() / total.toFloat() else null
                val status = when (phase) {
                    DebianInstaller.Phase.DOWNLOADING ->
                        getString(R.string.debian_installer_downloading, formatMB(done) + " / " + formatMB(total))
                    DebianInstaller.Phase.VERIFYING, DebianInstaller.Phase.CONFIGURING,
                    DebianInstaller.Phase.MOVING ->
                        getString(R.string.debian_installer_configuring)
                    DebianInstaller.Phase.EXTRACTING ->
                        getString(R.string.debian_installer_extracting, done)
                }
                mViewModel.updateDebianInstallerProgress(progress, status)
            }

            override fun onFinished() {
                runOnUiThread {
                    mViewModel.hideDebianInstaller()
                    if (mTermuxService != null) addNewSession(isFailSafe, null)
                }
            }

            override fun onError(error: Error) {
                runOnUiThread {
                    mViewModel.setDebianInstallerError(Error.getMinimalErrorString(error))
                }
            }
        })
    }

    private fun formatMB(bytes: Long): String {
        return String.format(java.util.Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0))
    }

    private fun addNewSession(isFailSafe: Boolean, sessionName: String?) {
        val service = mTermuxService ?: return

        if (mViewModel.uiState.value.sessions.size >= MAX_SESSIONS) {
            Toast.makeText(this, R.string.title_max_terminals_reached, Toast.LENGTH_SHORT).show()
            return
        }

        val currentSession = getCurrentSession()
        // A failsafe session runs a host (/system/bin/sh) shell but intentionally
        // starts in the Debian guest home on the host filesystem (files/debian/root).
        val workingDirectory = if (isFailSafe) {
            TermuxConstants.DEBIAN_GUEST_HOME_DIR_PATH
        } else {
            currentSession?.getCwd() ?: mProperties.getDefaultWorkingDirectory()
        }

        val termuxSession = service.createTermuxSession(
            null, null, null, workingDirectory, isFailSafe, sessionName
        ) ?: return

        val terminalSession = termuxSession.getTerminalSession()
        val name = sessionName ?: "Session ${service.getTermuxSessionsSize()}"

        mViewModel.addSession(terminalSession, name)
    }

    /**
     * Open a new terminal session in a directory chosen from the file manager.
     *
     * @param workingDirectory Host path used as the new session working directory
     */
    private fun openTerminalIn(workingDirectory: String) {
        val service = mTermuxService ?: return

        if (mViewModel.uiState.value.sessions.size >= MAX_SESSIONS) {
            Toast.makeText(this, R.string.title_max_terminals_reached, Toast.LENGTH_SHORT).show()
            return
        }

        val dir = File(workingDirectory)
        if (!dir.isDirectory) {
            Logger.logError(LOG_TAG, "Open in terminal: not a directory: $workingDirectory")
            return
        }

        val termuxSession = service.createTermuxSession(
            null, null, null, workingDirectory, false, null
        ) ?: return

        val terminalSession = termuxSession.getTerminalSession()
        val name = "Session ${service.getTermuxSessionsSize()}"

        mViewModel.addSession(terminalSession, name)
    }

    /**
     * Open a file from the file manager in a Debian rootfs editor (nano, vim, …).
     *
     * The editor runs as `bash --login -c "<editor> '<guest>'; exec bash"` inside proot so the
     * tab stays as an interactive shell after leaving the editor. Does **not** use
     * RUN_COMMAND/`ACTION_SERVICE_EXECUTE` (those validate a host executable and disable the
     * proot branch for plugin commands).
     *
     * @param hostPath Absolute host path of the file to edit
     */
    private fun openFileInEditor(hostPath: String) {
        val service = mTermuxService ?: return

        if (mViewModel.uiState.value.sessions.size >= MAX_SESSIONS) {
            Toast.makeText(this, R.string.title_max_terminals_reached, Toast.LENGTH_SHORT).show()
            return
        }
        if (!DebianInstaller.isInstalled()) {
            Logger.logError(LOG_TAG, "Edit in terminal: Debian rootfs not installed")
            Toast.makeText(this, R.string.debian_installer_title, Toast.LENGTH_SHORT).show()
            return
        }

        val file = File(hostPath)
        if (!file.isFile) {
            Logger.logError(LOG_TAG, "Edit in terminal: not a file: $hostPath")
            return
        }
        // hostPathToGuestPath falls back to /root for unmappable paths; open the wrong
        // guest path silently, so reject before mapping.
        if (!ProotShellEnvironment.isHostPathMappable(hostPath)) {
            Logger.logError(LOG_TAG, "Edit in terminal: unmappable path: $hostPath")
            Toast.makeText(
                this, com.estrin217.filemanager.R.string.filemanager_unmappable_path,
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        val editors = TermuxConstants.DEBIAN_EDITOR_CANDIDATES
            .map { name -> File(TermuxConstants.DEBIAN_ROOTFS_DIR_PATH + "/usr/bin/" + name) }
            .filter { it.canExecute() }
            .map { it.name }

        when (editors.size) {
            0 -> {
                AlertDialog.Builder(this)
                    .setMessage(com.estrin217.filemanager.R.string.filemanager_no_editor)
                    .setPositiveButton(android.R.string.ok, null)
                    .show()
            }
            1 -> launchEditorSession(editors[0], file)
            else -> {
                AlertDialog.Builder(this)
                    .setTitle(com.estrin217.filemanager.R.string.filemanager_choose_editor)
                    .setItems(editors.toTypedArray()) { _, which ->
                        launchEditorSession(editors[which], file)
                    }
                    .setNegativeButton(android.R.string.cancel, null)
                    .show()
            }
        }
    }

    /**
     * Spawn a proot session that runs [editor] on [file] and drops back to a login shell.
     *
     * @param editor Editor binary name found under the rootfs `usr/bin`
     * @param file Host file to open (must already be path-mapped and exist)
     */
    private fun launchEditorSession(editor: String, file: File) {
        val service = mTermuxService ?: return
        val guestPath = ProotShellEnvironment.hostPathToGuestPath(file.absolutePath)
        val escapedGuest = guestPath.replace("'", "'\\''")
        val script = "$editor '$escapedGuest'; exec bash"
        val parentDir = file.parent ?: TermuxConstants.DEBIAN_GUEST_HOME_DIR_PATH

        val termuxSession = service.createTermuxSession(
            null, arrayOf("-c", script), null, parentDir, false, null
        ) ?: return

        mViewModel.addSession(
            termuxSession.getTerminalSession(),
            "$editor: ${file.name}"
        )
    }

    /**
     * Run a file from the file manager in a Debian rootfs terminal session
     * (spec 023, RF-2..RF-4). Mirrors [openFileInEditor]'s pre-checks and
     * session shape; the pure [RunPolicy] decides between a direct
     * `./<name>` execution and an interpreter (`bash`/`python3`) for a
     * non-executable text script. The session stays interactive after the
     * file exits (`exec bash`).
     *
     * @param hostPath Absolute host path of the file to run
     */
    private fun runFileInTerminal(hostPath: String) {
        val service = mTermuxService ?: return

        if (mViewModel.uiState.value.sessions.size >= MAX_SESSIONS) {
            Toast.makeText(this, R.string.title_max_terminals_reached, Toast.LENGTH_SHORT).show()
            return
        }
        if (!DebianInstaller.isInstalled()) {
            Logger.logError(LOG_TAG, "Run in terminal: Debian rootfs not installed")
            Toast.makeText(this, R.string.debian_installer_title, Toast.LENGTH_SHORT).show()
            return
        }

        val file = File(hostPath)
        if (!file.isFile) {
            Logger.logError(LOG_TAG, "Run in terminal: not a file: $hostPath")
            return
        }
        // hostPathToGuestPath falls back to /root for unmappable paths; same
        // rejection as the editor flow (RF-2).
        if (!ProotShellEnvironment.isHostPathMappable(hostPath)) {
            Logger.logError(LOG_TAG, "Run in terminal: unmappable path: $hostPath")
            Toast.makeText(
                this, com.estrin217.filemanager.R.string.filemanager_unmappable_path,
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        // RF-4: interpreter availability is a rootfs fact, probed like the
        // editor candidates (`usr/bin`, host-side canExecute).
        val rootfsBin = TermuxConstants.DEBIAN_ROOTFS_DIR_PATH + "/usr/bin/"
        val interpreters = buildSet {
            if (File(rootfsBin + "bash").canExecute()) add("bash")
            if (File(rootfsBin + "python3").canExecute()) add("python3")
        }

        when (val plan = RunPolicy.decide(file.name, file.canExecute(), interpreters)) {
            is RunPlan.NotExecutable ->
                AlertDialog.Builder(this)
                    .setMessage(com.estrin217.filemanager.R.string.msg_file_not_executable)
                    .setPositiveButton(android.R.string.ok, null)
                    .show()
            else -> launchRunSession(plan, file)
        }
    }

    /**
     * Spawn a rootfs session that `cd`s into [file]'s directory, launches the
     * [RunPlan] command and drops back to a login shell (spec 023, RF-2).
     * The command string inside the plan is already shell-escaped
     * ([RunPolicy] owns that), so it embeds verbatim; the `cd` inside the
     * script makes `./<name>` hit the mapped folder regardless of how the
     * session's working directory maps (plan decision 5).
     *
     * @param plan Decision of [RunPolicy.decide] (direct or interpreter).
     * @param file Host file to run (mappable and existing, RF-2 checked).
     */
    private fun launchRunSession(plan: RunPlan, file: File) {
        val service = mTermuxService ?: return
        val command = when (plan) {
            is RunPlan.Direct -> plan.command
            is RunPlan.Interpreter -> plan.command
            is RunPlan.NotExecutable -> return
        }
        val parentHost = file.parent ?: TermuxConstants.DEBIAN_GUEST_HOME_DIR_PATH
        val guestDir = ProotShellEnvironment.hostPathToGuestPath(parentHost)
        val escapedDir = guestDir.replace("'", "'\\''")
        val script = "cd '$escapedDir'; $command; exec bash"

        val termuxSession = service.createTermuxSession(
            null, arrayOf("-c", script), null, parentHost, false, null
        ) ?: return

        mViewModel.addSession(
            termuxSession.getTerminalSession(),
            "run: ${file.name}"
        )
    }

    /**
     * Remove a terminal session from the UI and the service.
     *
     * Delegates from the typed overload [removeSession] via
     * [com.termux.terminal.compose.ComposeTerminalSessionClient] / ViewClient callbacks.
     */
    private fun removeSession(session: TerminalSession) {
        val model = mViewModel.uiState.value.sessions.find {
            it is TermuxSessionUiModel.Terminal && it.session == session
        } ?: return
        removeSession(model)
    }

    /**
     * Remove any session (terminal or file manager) from the UI.
     *
     * Terminal sessions are killed/removed from [TermuxService] first; file manager sessions
     * are removed from the UI only.
     */
    private fun removeSession(model: TermuxSessionUiModel) {
        if (model is TermuxSessionUiModel.Terminal) {
            val session = model.session
            val service = mTermuxService
            if (service != null) {
                val termuxSession = service.getTermuxSessionForTerminalSession(session)
                if (termuxSession != null) {
                    if (session.isRunning()) {
                        termuxSession.killIfExecuting(this, true)
                    } else {
                        service.removeTermuxSession(session)
                    }
                }
            }
        }

        mViewModel.removeSession(model)

        // Spec 014: X11 tabs are UI-only; dispose their controller (bus leave) here.
        if (model is TermuxSessionUiModel.X11) {
            com.termux.terminal.x11.X11SessionRegistry.release(model.id)
        }

        if (mViewModel.uiState.value.sessions.isEmpty()) {
            finish()
        }
    }

    private fun getCurrentSession(): TerminalSession? {
        return mViewModel.uiState.value.activeSession
    }

    private fun toggleKeyboard() {
        KeyboardUtils.toggleSoftKeyboard(this)
    }

    /**
     * Persist and apply the keep-screen-on preference.
     *
     * @param enabled Whether the screen should be kept on while the activity is visible
     */
    private fun setKeepScreenOn(enabled: Boolean) {
        mIsKeepScreenOnEnabled = enabled
        mPreferences.setKeepScreenOn(enabled)
        if (enabled) {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    /**
     * Apply the display mode with the highest refresh rate among the supported modes that
     * match the current resolution, or the mode closest to [FORCE_60HZ_TARGET_REFRESH_RATE]
     * when [TermuxAppSharedPreferences.shouldForce60Hz] is set. Keeps text sharp by never
     * changing the panel resolution. Any failure falls back silently to the default mode.
     */
    @Suppress("DEPRECATION")
    private fun applyPreferredRefreshRate() {
        try {
            val display = windowManager.defaultDisplay
            val currentMode = display.mode
            val sameResolutionModes = display.supportedModes.filter {
                it.physicalWidth == currentMode.physicalWidth &&
                    it.physicalHeight == currentMode.physicalHeight
            }
            if (sameResolutionModes.isEmpty()) return

            val force60Hz = mPreferences.shouldForce60Hz()
            val targetMode = if (force60Hz) {
                sameResolutionModes.minByOrNull { abs(it.refreshRate - FORCE_60HZ_TARGET_REFRESH_RATE) }
            } else {
                sameResolutionModes.maxByOrNull { it.refreshRate }
            } ?: return

            val shouldApply = if (force60Hz) {
                targetMode.refreshRate < currentMode.refreshRate
            } else {
                targetMode.refreshRate > currentMode.refreshRate
            }
            if (!shouldApply) return

            val attributes = window.attributes
            attributes.preferredDisplayModeId = targetMode.modeId
            attributes.preferredRefreshRate = targetMode.refreshRate
            window.attributes = attributes
            Logger.logDebug(
                LOG_TAG,
                "Applied display mode ${targetMode.modeId} at ${targetMode.refreshRate} Hz"
            )
        } catch (e: Exception) {
            // Optional optimization: display mode selection must never crash startup.
            Logger.logStackTraceWithMessage(LOG_TAG, "Failed to apply preferred refresh rate", e)
        }
    }

    private fun pasteFromClipboard() {
        val clipboard = getSystemService(CLIPBOARD_SERVICE) as android.content.ClipboardManager
        val clip = clipboard.primaryClip
        if (clip != null && clip.itemCount > 0) {
            val text = clip.getItemAt(0).text?.toString()
            if (text != null) {
                val session = mViewModel.uiState.value.activeSession
                session?.write(text)
            }
        }
    }

    private fun adjustFontSize(delta: Float) {
        val currentSize = mViewModel.uiState.value.fontSize
        val newSize = (currentSize + delta).coerceIn(8f, 32f)
        mViewModel.setFontSize(newSize)
    }

    private fun loadExtraKeysConfig() {
        try {
            val extraKeysJson = mProperties.getInternalPropertyValue(
                TermuxPropertyConstants.KEY_EXTRA_KEYS, true
            ) as? String
            val extraKeysStyle = mProperties.getInternalPropertyValue(
                TermuxPropertyConstants.KEY_EXTRA_KEYS_STYLE, true
            ) as? String
            if (extraKeysJson != null) {
                val config = ExtraKeysConfig.parse(extraKeysJson, extraKeysStyle ?: ExtraKeysConfig.DEFAULT_STYLE)
                mViewModel.setExtraKeysConfig(config)
            }
            mViewModel.setExtraKeysAllCaps(mProperties.shouldExtraKeysTextBeAllCaps())
        } catch (e: Exception) {
            Logger.logDebug(LOG_TAG, "Failed to load extra keys config: ${e.message}")
        }
    }

    /**
     * Register the broadcast receiver for app-wide broadcasts that previously
     * targeted the classic activity: style reloads, app crash notifications and
     * storage permission requests.
     */
    private fun registerTermuxActivityBroadcastReceiver() {
        if (mTermuxActivityBroadcastReceiver != null) return
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent?) {
                if (intent == null || !mIsVisible) return
                when (intent.action) {
                    TERMUX_ACTIVITY.ACTION_NOTIFY_APP_CRASH -> {
                        Logger.logDebug(LOG_TAG, "Received intent to notify app crash")
                        TermuxCrashUtils.notifyAppCrashFromCrashLogFile(context, LOG_TAG)
                    }
                    TERMUX_ACTIVITY.ACTION_RELOAD_STYLE -> {
                        Logger.logDebug(LOG_TAG, "Received intent to reload styling")
                        reloadActivityStyling(intent.getBooleanExtra(TERMUX_ACTIVITY.EXTRA_RECREATE_ACTIVITY, true))
                    }
                    TERMUX_ACTIVITY.ACTION_REQUEST_PERMISSIONS -> {
                        Logger.logDebug(LOG_TAG, "Received intent to request storage permissions")
                        requestStoragePermission(false)
                    }
                }
            }
        }
        mTermuxActivityBroadcastReceiver = receiver
        registerReceiver(receiver, IntentFilter().apply {
            addAction(TERMUX_ACTIVITY.ACTION_RELOAD_STYLE)
            addAction(TERMUX_ACTIVITY.ACTION_NOTIFY_APP_CRASH)
            addAction(TERMUX_ACTIVITY.ACTION_REQUEST_PERMISSIONS)
        })
    }

    private fun unregisterTermuxActivityBroadcastReceiver() {
        mTermuxActivityBroadcastReceiver?.let {
            try {
                unregisterReceiver(it)
            } catch (e: Exception) {
                Logger.logDebug(LOG_TAG, "Error unregistering broadcast receiver: ${e.message}")
            }
        }
        mTermuxActivityBroadcastReceiver = null
    }

    /**
     * Reload the terminal styling from termux.properties and re-apply it to the
     * Compose UI. Mirrors the classic activity's reload handling.
     *
     * @param recreateActivity Whether the activity should be recreated after reloading
     */
    private fun reloadActivityStyling(recreateActivity: Boolean) {
        if (::mProperties.isInitialized) {
            mProperties.loadTermuxPropertiesFromDisk()

            // Update NightMode.APP_NIGHT_MODE
            TermuxThemeUtils.setAppNightMode(mProperties.getNightMode())

            // Re-apply extra keys, toolbar and font size preferences to the ViewModel
            loadExtraKeysConfig()
            applyCurrentX11DisplaySettings()
            mViewModel.setFontSize(mPreferences.getFontSize().toFloat())
            // Reload the terminal font and ligature setting (the in-app font selector or an
            // external ~/.termux/font.ttf may have changed).
            mFontRevision++
        }

        FileReceiverActivity.updateFileReceiverActivityComponentsState(this)

        // To change the activity and drawer theme, activity needs to be recreated.
        if (recreateActivity) {
            Logger.logDebug(LOG_TAG, "Recreating activity")
            recreate()
        }
    }

    /**
     * Request legacy or manage-external-storage permission and set up the storage
     * symlinks once granted. Mirrors the classic activity's request handling.
     *
     * @param isPermissionCallback Whether this call is a callback from a previous request
     */
    private fun requestStoragePermission(isPermissionCallback: Boolean) {
        Thread {
            val requestCode = if (isPermissionCallback) -1 else PermissionUtils.REQUEST_GRANT_STORAGE_PERMISSION

            if (PermissionUtils.checkAndRequestLegacyOrManageExternalStoragePermission(
                    this@TermuxComposeActivity, requestCode, !isPermissionCallback)) {
                if (isPermissionCallback)
                    Logger.logInfoAndShowToast(this@TermuxComposeActivity, LOG_TAG,
                        getString(com.termux.shared.R.string.msg_storage_permission_granted_on_request))

                TermuxInstaller.setupStorageSymlinks(this@TermuxComposeActivity)
            } else {
                if (isPermissionCallback)
                    Logger.logInfoAndShowToast(this@TermuxComposeActivity, LOG_TAG,
                        getString(com.termux.shared.R.string.msg_storage_permission_not_granted_on_request))
            }
        }.start()
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        @Suppress("DEPRECATION")
        super.onActivityResult(requestCode, resultCode, data)
        Logger.logVerbose(LOG_TAG, "onActivityResult: requestCode: $requestCode")
        if (requestCode == PermissionUtils.REQUEST_GRANT_STORAGE_PERMISSION) {
            requestStoragePermission(true)
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<String>, grantResults: IntArray) {
        @Suppress("DEPRECATION")
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        Logger.logVerbose(LOG_TAG, "onRequestPermissionsResult: requestCode: $requestCode")
        if (requestCode == PermissionUtils.REQUEST_GRANT_STORAGE_PERMISSION) {
            requestStoragePermission(true)
        }
    }

    /**
     * Open the terminal "More" bottom sheet.
     *
     * Computes the item visibility/labels once (parity with the conditions previously built
     * in `onCreateContextMenu`): stored selection text, autofill availability, kill-process
     * label/enabled for the active session.
     */
    private fun showMoreMenu() {
        val currentSession = getCurrentSession() ?: return

        val terminalView = TerminalViewRegistry.activeView
        val autoFillEnabled = terminalView?.isAutoFillEnabled == true
        // The Compose selection overlay stores its text on the registry (the hidden input
        // view keeps no selection); fall back to the view field for the legacy selection.
        val storedText = TerminalViewRegistry.storedSelectedText ?: terminalView?.storedSelectedText

        mMoreMenuState = TerminalMoreMenuUiState(
            showShareSelectedText = !DataUtils.isNullOrEmpty(storedText),
            showAutofill = autoFillEnabled,
            killProcessLabel = getString(R.string.action_kill_process, currentSession.getPid()),
            killProcessEnabled = currentSession.isRunning()
        )
    }

    /**
     * Dismiss the terminal "More" sheet and clear the stored selection text
     * (parity with the legacy `onContextMenuClosed` cleanup).
     *
     * Note: callers that need the stored selection (share selected text) must capture it
     * before invoking this.
     */
    private fun dismissMoreMenu() {
        mMoreMenuState = null
        TerminalViewRegistry.activeView?.clearMoreMenuSelection()
        TerminalViewRegistry.setStoredSelectedText(null)
    }

    /**
     * Dispatch a selected "More" menu action to the same handlers previously wired in
     * `onContextItemSelected`.
     *
     * @param action The [TerminalMoreAction] chosen in the sheet
     */
    private fun onMoreMenuAction(action: TerminalMoreAction) {
        val session = getCurrentSession()
        // Capture before dismiss: closing the sheet clears the stored selection text.
        val selectedText = TerminalViewRegistry.storedSelectedText
            ?: TerminalViewRegistry.activeView?.storedSelectedText
        // Close first so dialogs/share intents are not stacked under the sheet.
        dismissMoreMenu()

        when (action) {
            TerminalMoreAction.SELECT_URL -> showUrlSelection()
            TerminalMoreAction.SHARE_TRANSCRIPT -> shareSessionTranscript()
            TerminalMoreAction.SHARE_SELECTED_TEXT -> shareSelectedText(selectedText)
            TerminalMoreAction.AUTOFILL_USERNAME ->
                TerminalViewRegistry.activeView?.requestAutoFillUsername()
            TerminalMoreAction.AUTOFILL_PASSWORD ->
                TerminalViewRegistry.activeView?.requestAutoFillPassword()
            TerminalMoreAction.RESET_TERMINAL -> onResetTerminalSession(session)
            TerminalMoreAction.KILL_PROCESS -> showKillSessionDialog(session)
            TerminalMoreAction.STYLE -> showTerminalFontDialog()
            TerminalMoreAction.TOGGLE_KEEP_SCREEN_ON -> setKeepScreenOn(!mIsKeepScreenOnEnabled)
            TerminalMoreAction.HELP ->
                ActivityUtils.startActivity(this, Intent(this, HelpActivity::class.java))
            TerminalMoreAction.SETTINGS ->
                ActivityUtils.startActivity(this, Intent(this, SettingsComposeActivity::class.java))
            TerminalMoreAction.REPORT -> reportIssueFromTranscript()
        }
    }

    private fun showKillSessionDialog(session: TerminalSession?) {
        if (session == null) return

        AlertDialog.Builder(this)
            .setIcon(android.R.drawable.ic_dialog_alert)
            .setMessage(R.string.title_confirm_kill_process)
            .setPositiveButton(getString(com.termux.shared.R.string.action_yes)) { dialog, _ ->
                dialog.dismiss()
                session.finishIfRunning()
            }
            .setNegativeButton(getString(com.termux.shared.R.string.action_no), null)
            .show()
    }

    private fun onResetTerminalSession(session: TerminalSession?) {
        if (session != null) {
            session.reset()
            Toast.makeText(this, R.string.msg_terminal_reset, Toast.LENGTH_SHORT).show()
        }
    }

    /** Show a dialog to pick the terminal font. Mirrors the font selector in Settings. */
    private fun showTerminalFontDialog() {
        val fontOptionIds = mutableListOf("")
        val fontOptionLabels = mutableListOf(getString(R.string.font_default))
        for (entry in TerminalFontCatalog.bundledFonts) {
            fontOptionIds.add(entry.id)
            fontOptionLabels.add(getString(entry.labelRes))
        }
        if (TermuxConstants.TERMUX_FONT_FILE.isFile) {
            fontOptionIds.add(TerminalFontCatalog.CUSTOM_FONT_ID)
            fontOptionLabels.add(getString(R.string.font_custom))
        }
        val selectedIndex = fontOptionIds.indexOf(mPreferences.getTerminalFont()).coerceAtLeast(0)

        val selectedFont = arrayOf(fontOptionIds[selectedIndex])
        AlertDialog.Builder(this)
            .setTitle(R.string.terminal_font)
            .setSingleChoiceItems(fontOptionLabels.toTypedArray(), selectedIndex) { _, which ->
                selectedFont[0] = fontOptionIds[which]
            }
            .setPositiveButton(android.R.string.ok) { _, _ ->
                val fontId = selectedFont[0]
                if (fontId != mPreferences.getTerminalFont()) {
                    mPreferences.setTerminalFont(fontId)
                    // Reload the Typeface in the active terminal via the composition.
                    mFontRevision++
                }
            }
            .setNeutralButton(R.string.font_import) { _, _ ->
                mFontPickerLauncher.launch(TerminalFontImporter.PICKER_MIME_TYPES)
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun shareSessionTranscript() {
        val session = getCurrentSession() ?: return

        var transcriptText = ShellUtils.getTerminalSessionTranscriptText(session, false, true) ?: return

        // See https://github.com/termux/termux-app/issues/1166.
        transcriptText = DataUtils.getTruncatedCommandOutput(
            transcriptText, DataUtils.TRANSACTION_SIZE_LIMIT_IN_BYTES, false, true, false
        ).trim()
        ShareUtils.shareText(this, getString(R.string.title_share_transcript),
            transcriptText, getString(R.string.title_share_transcript_with))
    }

    /**
     * Share the text stored by the selection toolbar "More…" button.
     *
     * @param selectedText Text captured before the more menu dismissed, or null when empty
     */
    private fun shareSelectedText(selectedText: String?) {
        if (DataUtils.isNullOrEmpty(selectedText)) return
        ShareUtils.shareText(this, getString(R.string.title_share_selected_text),
            selectedText, getString(R.string.title_share_selected_text_with))
    }

    private fun showUrlSelection() {
        val session = getCurrentSession() ?: return

        val text = ShellUtils.getTerminalSessionTranscriptText(session, true, true)
        val urlSet = TermuxUrlUtils.extractUrls(text)
        if (urlSet.isEmpty()) {
            AlertDialog.Builder(this).setMessage(R.string.title_select_url_none_found).show()
            return
        }

        // Latest first.
        val urls = urlSet.toTypedArray().reversedArray()

        // Click to copy url to clipboard:
        val dialog = AlertDialog.Builder(this)
            .setItems(urls) { _, which ->
                ShareUtils.copyTextToClipboard(
                    this, urls[which].toString(),
                    getString(R.string.msg_select_url_copied_to_clipboard)
                )
            }
            .setTitle(R.string.title_select_url_dialog)
            .create()

        // Long press to open URL:
        dialog.setOnShowListener {
            val listView = dialog.getListView()
            listView?.setOnItemLongClickListener { _, _, position, _ ->
                dialog.dismiss()
                // Spec 022: route the list URL through the app preference (RF-4/RF-5/RF-7);
                // the long-press copy action below stays untouched.
                handleOpenLink(urls[position].toString())
                true
            }
        }

        dialog.show()
    }

    private fun reportIssueFromTranscript() {
        val session = getCurrentSession() ?: return

        val transcriptText = ShellUtils.getTerminalSessionTranscriptText(session, false, true) ?: return

        MessageDialogUtils.showMessage(this, TermuxConstants.TERMUX_APP_NAME + " Report Issue",
            getString(R.string.msg_add_termux_debug_info),
            getString(com.termux.shared.R.string.action_yes),
            { _, _ -> reportIssueFromTranscript(transcriptText, true) },
            getString(com.termux.shared.R.string.action_no),
            { _, _ -> reportIssueFromTranscript(transcriptText, false) },
            null)
    }

    private fun reportIssueFromTranscript(transcriptText: String, addTermuxDebugInfo: Boolean) {
        Logger.showToast(this, getString(R.string.msg_generating_report), true)

        Thread {
            val reportString = StringBuilder()

            val title = TermuxConstants.TERMUX_APP_NAME + " Report Issue"

            reportString.append("## Transcript\n")
            reportString.append("\n").append(MarkdownUtils.getMarkdownCodeForString(transcriptText, true))
            reportString.append("\n##\n")

            if (addTermuxDebugInfo) {
                reportString.append("\n\n").append(TermuxUtils.getAppInfoMarkdownString(
                    this@TermuxComposeActivity, TermuxUtils.AppInfoMode.TERMUX_AND_PLUGIN_PACKAGES))
            } else {
                reportString.append("\n\n").append(TermuxUtils.getAppInfoMarkdownString(
                    this@TermuxComposeActivity, TermuxUtils.AppInfoMode.TERMUX_PACKAGE))
            }

            reportString.append("\n\n").append(AndroidUtils.getDeviceInfoMarkdownString(this@TermuxComposeActivity, true))

            if (addTermuxDebugInfo) {
                val termuxDebugInfo = TermuxUtils.getTermuxDebugMarkdownString(this@TermuxComposeActivity)
                if (termuxDebugInfo != null)
                    reportString.append("\n\n").append(termuxDebugInfo)
            }

            val userActionName = UserAction.REPORT_ISSUE_FROM_TRANSCRIPT.getName()

            val reportInfo = ReportInfo(userActionName,
                TermuxConstants.TERMUX_APP.TERMUX_ACTIVITY_NAME, title)
            reportInfo.setReportString(reportString.toString())
            reportInfo.setReportStringSuffix("\n\n" + TermuxUtils.getReportIssueMarkdownString(this@TermuxComposeActivity))
            reportInfo.setReportSaveFileLabelAndPath(userActionName,
                Environment.getExternalStorageDirectory().toString() + "/" +
                    FileUtils.sanitizeFileName(TermuxConstants.TERMUX_APP_NAME + "-" + userActionName + ".log", true, true))

            ReportActivity.startReportActivity(this@TermuxComposeActivity, reportInfo)
        }.start()
    }
}
