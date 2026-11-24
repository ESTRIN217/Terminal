package com.termux.terminal.compose

import com.termux.shared.interact.ShareUtils
import com.termux.shared.termux.terminal.TermuxTerminalSessionClientBase
import com.termux.terminal.FrameUpdateAggregator
import com.termux.terminal.TerminalSession
import java.util.concurrent.ConcurrentHashMap

/**
 * [TermuxTerminalSessionClientBase] implementation for the Compose UI.
 *
 * Forwards session events to the currently composed [com.termux.view.TerminalView] (looked
 * up in [TerminalViewRegistry]) and to the [TermuxViewModel] state. It is registered on
 * {@link com.termux.app.TermuxService} when {@link com.termux.app.TermuxComposeActivity}
 * binds, replacing the service client so that the view gets screen update notifications.
 */
class ComposeTerminalSessionClient(
    private val mViewModel: TermuxViewModel,
    private val mOnRemoveSession: (TerminalSession) -> Unit
) : TermuxTerminalSessionClientBase() {

    private val mFrameAggregators = ConcurrentHashMap<String, FrameUpdateAggregator>()

    override fun onTextChanged(changedSession: TerminalSession) {
        // Capture the emulator scroll count BEFORE the hidden input view updates: its own
        // onScreenUpdated() clears the shared emulator counter, but the Compose canvas needs
        // the rows scrolled by this update to shift a text selection on new output.
        val scrollCount = changedSession.emulator?.scrollCounter ?: 0
        // Keep the view's own scrolling/selection bookkeeping on every chunk.
        TerminalViewRegistry.getViewForSession(changedSession)?.onScreenUpdated()
        // Publish at most one Compose frame per animation cycle. The scroll counts of the
        // suppressed chunks are accumulated so the canvas never loses a selection shift.
        requestComposeFrame(changedSession, scrollCount)
    }

    private fun requestComposeFrame(session: TerminalSession, scrollCount: Int) {
        val aggregator = mFrameAggregators.getOrPut(session.mHandle) { FrameUpdateAggregator(true) }
        if (!aggregator.onUpdate(scrollCount)) return

        val view = TerminalViewRegistry.getViewForSession(session)
        if (view == null) {
            TerminalViewRegistry.notifyFrameChanged(session, aggregator.consumePendingScrollCount())
            return
        }
        view.postOnAnimation {
            TerminalViewRegistry.notifyFrameChanged(session, aggregator.consumePendingScrollCount())
        }
    }

    override fun onTitleChanged(updatedSession: TerminalSession) {
        mViewModel.updateSessionTitle(updatedSession, updatedSession.title ?: "")
    }

    override fun onSessionFinished(finishedSession: TerminalSession) {
        mFrameAggregators.remove(finishedSession.mHandle)
        // A clean exit (0) or Ctrl+C (130) removes the session right away.
        val exitCode = finishedSession.exitStatus
        if (exitCode == 0 || exitCode == 130) {
            mOnRemoveSession(finishedSession)
        }
    }

    override fun onCopyTextToClipboard(session: TerminalSession, text: String) {
        val view = TerminalViewRegistry.activeView ?: return
        ShareUtils.copyTextToClipboard(view.context, text)
    }

    override fun onPasteTextFromClipboard(session: TerminalSession?) {
        val view = TerminalViewRegistry.activeView ?: return
        val text = ShareUtils.getTextStringFromClipboardIfSet(view.context, true) ?: return
        (session ?: view.mTermSession)?.getEmulator()?.paste(text)
    }

    override fun onColorsChanged(changedSession: TerminalSession) {
        val scrollCount = changedSession.emulator?.scrollCounter ?: 0
        TerminalViewRegistry.getViewForSession(changedSession)?.onScreenUpdated()
        requestComposeFrame(changedSession, scrollCount)
    }
}
