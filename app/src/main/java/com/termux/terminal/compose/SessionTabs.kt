package com.termux.terminal.compose

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SecondaryScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults.SecondaryIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.termux.R

/** Fixed width of every session tab (spec 031, RF-1). */
private val FixedTabWidth = 120.dp

/**
 * A scrollable tab row for terminal sessions.
 *
 * @param sessions List of session UI models
 * @param activeSessionIndex Index of the currently active session
 * @param onSessionSelected Callback when a session tab is selected
 * @param onCloseSessionClick Callback when a session close button is clicked
 * @param modifier Modifier to apply
 */
@Composable
fun SessionTabs(
    sessions: List<TermuxSessionUiModel>,
    activeSessionIndex: Int,
    onSessionSelected: (Int) -> Unit,
    onCloseSessionClick: (TermuxSessionUiModel) -> Unit,
    modifier: Modifier = Modifier
) {
    SecondaryScrollableTabRow(
        selectedTabIndex = activeSessionIndex.coerceIn(0, (sessions.size + 1).coerceAtLeast(0)),
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        edgePadding = 0.dp,
        minTabWidth = FixedTabWidth,
        indicator = {
                    SecondaryIndicator(
                        modifier = Modifier.tabIndicatorOffset(activeSessionIndex),
                        color = MaterialTheme.colorScheme.primary
                    )
        },
        divider = { HorizontalDivider() }
    ) {
        sessions.forEachIndexed { index, session ->
            SessionTab(
                session = session,
                isSelected = index == activeSessionIndex,
                onSelect = { onSessionSelected(index) },
                onClose = { onCloseSessionClick(session) }
            )
        }
    }
}

/**
 * A single session tab with a close button.
 *
 * @param session The session UI model
 * @param isSelected Whether this tab is currently selected
 * @param onSelect Callback when the tab is selected
 * @param onClose Callback when the close button is clicked
 * @param modifier Modifier to apply
 */
@Composable
private fun SessionTab(
    session: TermuxSessionUiModel,
    isSelected: Boolean,
    onSelect: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    Tab(
        selected = isSelected,
        onClick = onSelect,
        modifier = modifier.width(FixedTabWidth),
        text = {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = when (session) {
                        is TermuxSessionUiModel.FileManager -> Icons.Default.Folder
                        is TermuxSessionUiModel.X11 -> Icons.Default.DesktopWindows
                        else -> Icons.Default.Terminal
                    },
                    contentDescription = stringResource(R.string.session),
                    modifier = Modifier.size(18.dp).padding(end = 4.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = session.name.ifEmpty { session.title.ifEmpty { stringResource(R.string.application_name) } },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.labelMedium,
                    // Take only the space left by the icon and the close button: without a
                    // weight the text pushes the X outside the fixed 120dp tab (spec 031, RF-2).
                    modifier = Modifier.weight(1f)
                )

                IconButton(
                    onClick = onClose,
                    modifier = Modifier
                        .size(16.dp)
                        .padding(start = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = stringResource(R.string.close_session),
                        modifier = Modifier.size(12.dp),
                        tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                }
            }
        }
    )
}
