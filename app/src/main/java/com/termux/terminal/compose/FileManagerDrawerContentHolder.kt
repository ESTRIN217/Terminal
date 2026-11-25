package com.termux.terminal.compose

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Holds the bookmarks/favorites drawer section of the focused FileManager session.
 *
 * Mirrors [FileManagerKeyHandlerHolder]: only the active file-manager pane registers its
 * content, so a split view with two file-manager panes never shows the wrong bookmarks in the
 * global drawer (spec 030, RF-1/RF-3). Backed by Compose state so reading it during composition
 * also recomposes when the focused pane changes while the drawer is already open.
 */
object FileManagerDrawerContentHolder {
    /** Content to render inside the global drawer, or null when no FileManager tab is focused. */
    var content by mutableStateOf<(@Composable () -> Unit)?>(null)
}
