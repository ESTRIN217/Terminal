package com.termux.terminal.x11

import android.content.ClipboardManager
import android.content.Context
import android.content.SharedPreferences
import android.graphics.PointF
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.ParcelFileDescriptor
import android.os.RemoteException
import android.view.KeyEvent
import android.view.MotionEvent
import com.termux.shared.errors.Error
import com.termux.shared.logger.Logger
import com.termux.x11.ICmdEntryInterface
import com.termux.x11.LorieView
import com.termux.x11.Prefs
import com.termux.x11.input.InputEventSender
import com.termux.x11.input.InputStub
import com.termux.x11.utils.TermuxX11ExtraKeys
import kotlinx.coroutines.flow.MutableStateFlow

import com.termux.x11.extrakeys.ExtraKeysConstants.PRIMARY_KEY_CODES_FOR_STRINGS
import java.util.function.Consumer

/** Connection state surfaced by [X11TabController.stateFlow]. */
enum class X11ConnectionState {
    /** No server offered itself yet; the companion start command is the way out. */
    NO_SERVER,
    /** LorieView holds an X connection fd and is rendering the display. */
    CONNECTED,
    /** The binder died after a working connection; falls back to no-server UI. */
    DISCONNECTED,
}

/**
 * Per-tab surrogate of MainActivity's host role (spec 014): implements
 * [LorieView.Client] so an embedded [LorieView] works inside a Compose session
 * tab, and [X11SessionBus.Handler] so the companion X server process (started with
 * the copy-paste `app_process` command) binds this tab when it broadcasts
 * `ACTION_START`.
 *
 * UI-free except for the state flow the Compose host observes; connection flow
 * mirrors lorie's MainActivity.tryConnect loop (retry every 250 ms until the
 * server answers getXConnection()).
 */
class X11TabController(
    val tag: String,
    private val context: Context,
    private val prefsSettings: Prefs,
    /** Invoked when the companion asks the display window to stop (ACTION_STOP). */
    private val onStopRequested: () -> Unit,
) : X11SessionBus.Handler, LorieView.Client {

    private val mainHandler = Handler(Looper.getMainLooper())
    private var service: ICmdEntryInterface? = null
    private val retryRunnable = Runnable { tryConnect() }
    private var view: LorieView? = null

    /** Shared key processor (lorie's standalone implementation, spec 016). */
    private var keyInput: InputEventSender? = null

    /** Per-tab gesture state; reset whenever the mode, view or connection changes. */
    private var touchMode = X11TouchModePolicy.DIRECT
    private var touchPointerId = -1
    private var touchPointerCount = 0
    private var touchStartX = 0f
    private var touchStartY = 0f
    private var touchLastX = 0f
    private var touchLastY = 0f
    private var touchDownTime = 0L
    private var touchMovedX = 0f
    private var touchMovedY = 0f
    private var touchButtonDown = false

    private val prefsListener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
        runWithView {
            it.reloadPreferences(prefsSettings)
            // Spec 036 RF-5: like lorie's standalone, re-measure so a resolution
            // or scale change is applied to an already connected tab.
            it.triggerCallback()
        }
        syncKeyInputPrefs()
        resetTouchState()
    }

    val connectionState = MutableStateFlow(X11ConnectionState.NO_SERVER)

    /** Attach: join the bus and listen for preference changes (view comes via [bindView]). */
    fun attach() {
        prefsSettings.get().registerOnSharedPreferenceChangeListener(prefsListener)
        X11SessionBus.registerHandler(this)
    }

    /** Detach: leave the bus and stop retrying. Call when the tab closes. */
    fun detach() {
        X11SessionBus.unregisterHandler(this)
        prefsSettings.get().unregisterOnSharedPreferenceChangeListener(prefsListener)
        mainHandler.removeCallbacks(retryRunnable)
        view = null
        service = null
        keyInput = null
        setConnectionState(X11ConnectionState.DISCONNECTED)
    }

    /**
     * Binds the view being composed for this tab (a fresh [LorieView] after every
     * rotation) and starts/restarts the connection flow, mirroring MainActivity's
     * activity recreation behavior.
     *
     * Also wires the standalone key path (spec 016, RF-01/RF-02): the view's
     * [LorieView.setOnKeyListener] (fed by hardware dispatch and the IME
     * `InputConnection.sendKeyEvent`) routes through lorie's [InputEventSender],
     * the same processor MainActivity uses via TouchInputHandler.
     */
    fun bindView(newView: LorieView) {
        view = newView
        newView.setClient(this)
        val sender = InputEventSender(newView, Consumer<Boolean> { /* capturing is standalone-only */ })
        keyInput = sender
        newView.setOnKeyListener { _, _, event -> sender.sendKeyEvent(event) }
        syncKeyInputPrefs()
        syncTouchMode()
        resetTouchState()
        startConnecting()
    }

    /** Mirrors TouchInputHandler's preference sync onto the shared key processor. */
    private fun syncKeyInputPrefs() {
        keyInput?.preferScancodes = prefsSettings.preferScancodes.get()
    }

    /** Reads the persisted touch mode and resets an in-flight gesture on change. */
    private fun syncTouchMode() {
        val next = X11TouchModePolicy.modeFor(
            runCatching { prefsSettings.touchMode.get() }.getOrDefault("3")
        )
        if (next != touchMode) resetTouchState()
        touchMode = next
    }

    private fun resetTouchState() {
        if (touchButtonDown) {
            keyInput?.sendMouseUp(InputStub.BUTTON_LEFT, touchMode == X11TouchModePolicy.TRACKPAD)
        }
        touchPointerId = -1
        touchPointerCount = 0
        touchMovedX = 0f
        touchMovedY = 0f
        touchButtonDown = false
    }

    private fun touchScale(): Int {
        val scaleTouchpad = runCatching { prefsSettings.scaleTouchpad.get() }.getOrDefault(false)
        if (!scaleTouchpad) return 100
        return runCatching { prefsSettings.displayScale.get() }.getOrDefault(100)
    }

    private fun nativeResolution(): Boolean =
        "native" == runCatching { prefsSettings.displayResolutionMode.get() }.getOrDefault("native")

    /**
     * Routes a touch event according to the persisted `touchMode` (spec 038).
     * Direct keeps the raw XInput2 path; simulated maps one finger to an
     * absolute pointer plus left button; trackpad maps movement to relative
     * pointer motion, tap to click and two fingers to the scroll wheel.
     *
     * @param view The view that received the gesture.
     * @param event The Android touch event.
     */
    fun handleTouch(view: LorieView, event: MotionEvent) {
        syncTouchMode()
        when (touchMode) {
            X11TouchModePolicy.DIRECT -> forwardRawTouch(view, event)
            X11TouchModePolicy.SIMULATED -> handleSimulatedTouch(event)
            X11TouchModePolicy.TRACKPAD -> handleTrackpadTouch(event, view)
        }
    }

    private fun forwardRawTouch(view: LorieView, event: MotionEvent) {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> {
                val index = event.actionIndex
                view.requestFocus()
                view.sendTouchEvent(18, event.getPointerId(index), event.getX(index).toInt(), event.getY(index).toInt())
            }
            MotionEvent.ACTION_MOVE -> {
                for (p in 0 until event.pointerCount)
                    view.sendTouchEvent(19, event.getPointerId(p), event.getX(p).toInt(), event.getY(p).toInt())
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP -> {
                val index = event.actionIndex
                val id = event.getPointerId(index)
                view.sendTouchEvent(19, id, event.getX(index).toInt(), event.getY(index).toInt())
                view.sendTouchEvent(20, id, event.getX(index).toInt(), event.getY(index).toInt())
            }
            MotionEvent.ACTION_CANCEL -> {
                for (p in 0 until event.pointerCount)
                    view.sendTouchEvent(20, event.getPointerId(p), event.getX(p).toInt(), event.getY(p).toInt())
            }
        }
    }

    private fun handleSimulatedTouch(event: MotionEvent) {
        val sender = keyInput ?: return
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                touchPointerId = event.getPointerId(0)
                touchButtonDown = true
                sender.sendMouseEvent(PointF(event.x, event.y), InputStub.BUTTON_LEFT, true, false)
            }
            MotionEvent.ACTION_MOVE -> {
                val index = event.findPointerIndex(touchPointerId)
                if (index >= 0) sender.sendCursorMove(event.getX(index), event.getY(index), false)
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                if (touchButtonDown) {
                    val index = event.findPointerIndex(touchPointerId).coerceAtLeast(0)
                    sender.sendMouseEvent(
                        PointF(event.getX(index), event.getY(index)),
                        InputStub.BUTTON_LEFT, false, false
                    )
                }
                resetTouchState()
            }
        }
    }

    private fun handleTrackpadTouch(event: MotionEvent, view: LorieView) {
        val sender = keyInput ?: return
        val density = view.resources.displayMetrics.density.coerceAtLeast(1f)
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                touchPointerId = event.getPointerId(0)
                touchPointerCount = 1
                touchStartX = event.x
                touchStartY = event.y
                touchLastX = event.x
                touchLastY = event.y
                touchDownTime = event.eventTime
                touchMovedX = 0f
                touchMovedY = 0f
                view.requestFocus()
            }
            MotionEvent.ACTION_POINTER_DOWN -> {
                touchPointerCount = event.pointerCount
                val index = event.actionIndex
                touchLastX = event.getX(index)
                touchLastY = event.getY(index)
            }
            MotionEvent.ACTION_MOVE -> {
                if (touchPointerCount >= 2 && event.pointerCount >= 2) {
                    val dy = event.getY(1) - touchLastY
                    touchLastY = event.getY(1)
                    sender.sendMouseWheelEvent(0f, -dy)
                } else {
                    val index = event.findPointerIndex(touchPointerId).coerceAtLeast(0)
                    val dx = event.getX(index) - touchLastX
                    val dy = event.getY(index) - touchLastY
                    touchLastX = event.getX(index)
                    touchLastY = event.getY(index)
                    touchMovedX += dx
                    touchMovedY += dy
                    val scale = touchScale()
                    val native = nativeResolution()
                    sender.sendCursorMove(
                        X11TouchModePolicy.scaleDelta(dx, scale, native),
                        X11TouchModePolicy.scaleDelta(dy, scale, native),
                        true
                    )
                }
            }
            MotionEvent.ACTION_UP -> {
                val dxDp = (touchMovedX / density).toInt()
                val dyDp = (touchMovedY / density).toInt()
                val duration = event.eventTime - touchDownTime
                if (touchPointerCount == 1 && X11TouchModePolicy.isTap(dxDp, dyDp, duration)) {
                    sender.sendMouseClick(InputStub.BUTTON_LEFT, true)
                }
                resetTouchState()
            }
            MotionEvent.ACTION_POINTER_UP -> {
                touchPointerCount = (event.pointerCount - 1).coerceAtLeast(1)
                val remaining = if (event.getPointerId(event.actionIndex) == touchPointerId) {
                    (0 until event.pointerCount).firstOrNull { it != event.actionIndex }
                } else null
                if (remaining != null) {
                    touchPointerId = event.getPointerId(remaining)
                    touchLastX = event.getX(remaining)
                    touchLastY = event.getY(remaining)
                }
            }
            MotionEvent.ACTION_CANCEL -> resetTouchState()
        }
    }

    private fun runWithView(block: (LorieView) -> Unit) {
        val v = view ?: return
        if (Looper.myLooper() == Looper.getMainLooper()) block(v) else mainHandler.post { block(v) }
    }

    /**
     * Start the companion X server from the app itself (spec 014, enmienda B).
     * Fire-and-forget: when the server comes up it announces the display via
     * broadcast and the tab flips out of the NO_SERVER state. Safe to tap again:
     * a live server gets re-announced instead of racing for the socket.
     *
     * @param displayArg display argument; defaults to the current tag-less display
     * @return null on spawn, otherwise the [Error] to show
     */
    fun startCompanion(displayArg: String = ":0"): Error? =
        X11CompanionSpawner.spawn(context, displayArg, tag.ifEmpty { null })

    override fun onServerBinder(tag: String, binder: IBinder): Boolean {
        val current = service
        val sameBinder = current != null && current.asBinder() === binder
        if (current != null && current.asBinder().isBinderAlive && !sameBinder) {
            try {
                ICmdEntryInterface.Stub.asInterface(binder)
                    .reportFatalError("Terminal already has an active X server connection.")
            } catch (ignored: RemoteException) {}
            return true
        }
        if (sameBinder) return true

        service = ICmdEntryInterface.Stub.asInterface(binder)
        startConnecting()
        return true
    }

    override fun onServerDead(tag: String) {
        disconnect()
    }

    override fun onStopRequested(tag: String) {
        if (!matches(tag)) return
        onMainThreadSave { onStopRequested() }
    }

    override fun onPreferencesChanged(tag: String, key: String?) {
        if (!matches(tag)) return
        runWithView {
            it.reloadPreferences(prefsSettings)
            it.triggerCallback()
        }
    }

    override fun onCustomAction(tag: String, what: String?) {
        // The notification-driven custom actions live in the standalone flow;
        // embedded tabs only need the connection lifecycle.
    }

    // ---- LorieView.Client (also mirrors MainActivity behavior) ----

    override fun getPrefs(): Prefs = prefsSettings

    override fun clientConnectedStateChanged() {
        // The native side noticed a connection state change (e.g. server hangup);
        // resync the tab state for the "no server" overlay.
        runWithView { view ->
            connectionState.value =
                if (view.connected()) X11ConnectionState.CONNECTED
                else X11ConnectionState.DISCONNECTED
        }
    }

    override fun getExtraKeys(): TermuxX11ExtraKeys? {
        // The extra keys bar of embedded tabs is hosted by the Compose screen;
        // no Termux-style modifier controller is attached in this iteration.
        return null
    }

    override fun useTermuxEKBarBehaviour(): Boolean = false

    override fun handleKey(event: KeyEvent): Boolean {
        // Mirrors MainActivity.handleKey (spec 016, RF-01): win-key filter by
        // preference, then the shared key processor (text vs key event, AltGr,
        // autorepeat suppression, FLAG_CANCELED, lock-key sync).
        val sender = keyInput ?: return false
        if (prefsSettings.filterOutWinkey.get() && (event.keyCode == KeyEvent.KEYCODE_META_LEFT
                    || event.keyCode == KeyEvent.KEYCODE_META_RIGHT || event.isMetaPressed))
            return false
        return sender.sendKeyEvent(event)
    }

    override fun refreshInputDevices() {
        // The input handler is owned by the standalone MainActivity; embedded
        // tabs connect devices implicitly through the view.
    }

    override fun isCharBasedInputEnforced(): Boolean = prefsSettings.enforceCharBasedInput.get()

    // ---- extra keys of the Compose bar (spec 016, RF-03) ----

    /**
     * Blueprints of the last modifier press state sent to the X server, so each
     * extra key step only flips what actually changed (TermuxX11ExtraKeys
     * semantics: modifiers follow the delta between clicks).
     */
    private var extraCtrlDown = false
    private var extraAltDown = false
    private var extraShiftDown = false

    /**
     * Handles an extra keys bar tap for this tab: specializes standalone
     * specials (KEYBOARD/KEYBOARD zooms) and injects key presses/text mirroring
     * [TermuxX11ExtraKeys.onTerminalExtraKeyButtonClick].
     *
     * @param key Button name or macro string from the extra keys config
     * @param isMacro Whether the bar marked the button as a multi-key macro
     * @param stickyModifiers Sticky modifier names currently toggled in the bar
     */
    fun sendExtraKey(key: String, isMacro: Boolean, stickyModifiers: Set<String> = emptySet()) {
        val v = view ?: return
        val result = X11ExtraKeys.parse(key, isMacro, stickyModifiers)
        when (result.special?.key) {
            "KEYBOARD" -> runWithView { it.toggleKeyboardVisible() }
            "PASTE" -> sendExtraKeyPaste()
            "ZOOM_IN" -> runWithView { it.adjustRendererZoom(25) }
            "ZOOM_OUT" -> runWithView { it.adjustRendererZoom(-25) }
            "ZOOM_RESET" -> runWithView { it.resetRendererZoom() }
            // DRAWER/PREFERENCES/EXIT/MOUSE_HELPER/STYLUS_HELPER are standalone-only:
            // the embedded tab has no lorie drawer/preferences to open.
        }
        if (result.special != null) return

        for (step in result.presses) sendExtraKeyStep(step)
    }

    /** Mirrors the upstream click handler: modifier deltas, then key or raw text. */
    private fun sendExtraKeyStep(step: X11ExtraKeys.KeyStep) {
        val v = view ?: return
        if (extraCtrlDown != step.ctrlActive) {
            extraCtrlDown = step.ctrlActive
            v.sendKeyEvent(0, KeyEvent.KEYCODE_CTRL_LEFT, step.ctrlActive)
        }
        if (extraAltDown != step.altActive) {
            extraAltDown = step.altActive
            v.sendKeyEvent(0, KeyEvent.KEYCODE_ALT_LEFT, step.altActive)
        }
        if (extraShiftDown != step.shiftActive) {
            extraShiftDown = step.shiftActive
            v.sendKeyEvent(0, KeyEvent.KEYCODE_SHIFT_LEFT, step.shiftActive)
        }

        val keyCode = PRIMARY_KEY_CODES_FOR_STRINGS[step.key]
        if (keyCode != null) {
            v.sendKeyEvent(0, keyCode, true)
            v.sendKeyEvent(0, keyCode, false)
        } else {
            // Not a control key: upstream sends the bare text as a text event.
            v.sendTextEvent(step.key.toByteArray(Charsets.UTF_8))
        }
    }

    /** Mirrors the upstream PASTE special: clipboard text goes in as a text event. */
    private fun sendExtraKeyPaste() {
        val v = view ?: return
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            ?: return
        val clipData = clipboard.primaryClip ?: return
        val pasted = clipData.getItemAt(0).coerceToText(context) ?: return
        if (!pasted.isEmpty())
            v.sendTextEvent(pasted.toString().toByteArray(Charsets.UTF_8))
    }

    override fun postOnUiThread(runnable: Runnable) {
        mainHandler.post(runnable)
    }

    override fun getClientContext(): Context = context

    // ---- connection mechanics (mirrors MainActivity) ----

    private fun startConnecting() {
        val s = service ?: return
        try {
            if (s.asBinder().isBinderAlive) {
                val logcatOutput: ParcelFileDescriptor? = s.logcatOutput
                if (logcatOutput != null) runWithView { it.startLogcat(logcatOutput.detachFd()) }
            }
        } catch (e: Exception) {
            Logger.logStackTraceWithMessage(LOG_TAG, "Logcat fd extraction skipped", e)
        }
        cancelRetry()
        tryConnect()
    }

    private fun tryConnect() {
        var connected = false
        runWithView { v -> connected = v.connected() }
        if (connected) {
            cancelRetry()
            setConnectionState(X11ConnectionState.CONNECTED)
            return
        }
        val s = service
        if (s == null) {
            runWithView { it.requestConnection() }
            scheduleConnect()
            return
        }
        try {
            val fd = s.xConnection
            if (fd != null) {
                val fdNumber = fd.detachFd()
                runWithView { v ->
                    v.connect(fdNumber)
                    v.triggerCallback()
                    v.reloadPreferences(prefsSettings)
                }
                syncKeyInputPrefs()
                setConnectionState(X11ConnectionState.CONNECTED)
                cancelRetry()
            } else {
                scheduleConnect()
            }
        } catch (e: Exception) {
            Logger.logStackTraceWithMessage(LOG_TAG, "getXConnection failed; server may still be starting", e)
            service = null
            setConnectionState(X11ConnectionState.DISCONNECTED)
            scheduleConnect()
        }
    }

    private fun scheduleConnect() {
        mainHandler.removeCallbacks(retryRunnable)
        mainHandler.postDelayed(retryRunnable, CONNECT_RETRY_MS)
    }

    private fun cancelRetry() {
        mainHandler.removeCallbacks(retryRunnable)
    }

    private fun disconnect() {
        service = null
        onMainThreadSave {
            view?.connect(-1)
            setConnectionState(X11ConnectionState.DISCONNECTED)
        }
    }

    private fun setConnectionState(state: X11ConnectionState) {
        if (Looper.myLooper() == Looper.getMainLooper())
            connectionState.value = state
        else
            mainHandler.post { connectionState.value = state }
    }

    private fun matches(tag: String): Boolean {
        // Untagged tabs follow the shared default channel; named tabs exact-match.
        return this.tag.isEmpty() || tag.isEmpty() || this.tag == tag
    }

    private fun onMainThreadSave(block: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) block() else mainHandler.post(block)
    }

    companion object {
        private const val LOG_TAG = "X11TabController"
        private const val CONNECT_RETRY_MS = 250L
    }
}
