package com.termux.terminal.compose

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DesktopWindows
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import kotlinx.coroutines.launch
import com.termux.R

/**
 * Navigation drawer content for the Termux main screen.
 *
 * @param isOpen Whether the drawer is open
 * @param onOpenChange Callback when the drawer open state changes
 * @param onFileManagerClick Callback when the file manager button is clicked
 * @param onX11Click Callback when the X11 button is clicked (spec 014)
 * @param onOpenBrowserClick Callback for the trailing "open browser" action (spec 025, RF-5)
 * @param onSettingsClick Callback when the settings button is clicked
 * @param onToggleKeyboardClick Callback when the toggle keyboard button is clicked
 * @param onCreateSession Callback when the new session button is clicked
 * @param bookmarks Optional bookmarks/favorites section of the focused FileManager tab (spec 030)
 * @param modifier Modifier to apply
 * @param content The content to display inside the drawer
 */
@Composable
fun TermuxNavigationDrawer(
    isOpen: Boolean,
    onOpenChange: (Boolean) -> Unit,
    onFileManagerClick: () -> Unit,
    onX11Click: () -> Unit,
    onOpenBrowserClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onToggleKeyboardClick: () -> Unit,
    onCreateSession: () -> Unit,
    bookmarks: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val drawerState = rememberDrawerState(
        initialValue = if (isOpen) DrawerValue.Open else DrawerValue.Closed
    )
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val edgeWidthPx = with(density) { DrawerEdgeGesture.STRIP_WIDTH_DP.dp.roundToPx() }
    val minDragPx = with(density) { DrawerEdgeGesture.MIN_DRAG_DP.dp.roundToPx() }

    LaunchedEffect(isOpen) {
        if (isOpen && drawerState.isClosed) {
            scope.launch { drawerState.open() }
        } else if (!isOpen && drawerState.isOpen) {
            scope.launch { drawerState.close() }
        }
    }

    LaunchedEffect(drawerState.currentValue) {
        onOpenChange(drawerState.currentValue == DrawerValue.Open)
    }

    BackHandler(enabled = drawerState.isOpen) {
        scope.launch { drawerState.close() }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = false,
        modifier = modifier,
        drawerContent = {
            ModalDrawerSheet(
                modifier = Modifier.width(280.dp),
                drawerShape = RoundedCornerShape(topEnd = 16.dp, bottomEnd = 16.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxHeight()
                        .padding(16.dp)
                ) {
                    // Spec 032 (RF-3/RF-4): only this upper area scrolls, so the two
                    // bottom actions stay pinned regardless of the number of favorites.
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                    ) {
                        Text(
                            text = stringResource(R.string.application_name),
                            style = MaterialTheme.typography.headlineMedium,
                            modifier = Modifier.padding(bottom = 16.dp)
                        )

                        NavigationDrawerItem(
                            label = { Text(stringResource(R.string.title_activity_file_manager)) },
                            selected = false,
                            onClick = onFileManagerClick,
                            icon = {
                                Icon(
                                    imageVector = Icons.Default.Folder,
                                    contentDescription = stringResource(R.string.title_activity_file_manager)
                                )
                            },
                            modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                        )

                        NavigationDrawerItem(
                            label = { Text(stringResource(R.string.action_open_x11)) },
                            selected = false,
                            onClick = onX11Click,
                            icon = {
                                Icon(
                                    imageVector = Icons.Default.DesktopWindows,
                                    contentDescription = stringResource(R.string.action_open_x11)
                                )
                            },
                            modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                        )

                        // Spec 025 (RF-5): the trailing "open browser" drawer action.
                        NavigationDrawerItem(
                            label = { Text(stringResource(R.string.action_open_browser)) },
                            selected = false,
                            onClick = onOpenBrowserClick,
                            icon = {
                                Icon(
                                    imageVector = Icons.Default.Public,
                                    contentDescription = stringResource(R.string.action_open_browser)
                                )
                            },
                            modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                        )

                        NavigationDrawerItem(
                            label = { Text(stringResource(R.string.action_open_settings)) },
                            selected = false,
                            onClick = onSettingsClick,
                            icon = {
                                Icon(
                                    imageVector = Icons.Default.Settings,
                                    contentDescription = stringResource(R.string.action_open_settings)
                                )
                            },
                            modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                        )

                        // Spec 030: the focused FileManager tab contributes its bookmarks here
                        // instead of mounting a second drawer of its own.
                        if (bookmarks != null) {
                            bookmarks()
                        }

                    }

                    NavigationDrawerItem(
                        label = { Text(stringResource(R.string.action_new_session)) },
                        selected = false,
                        onClick = onCreateSession,
                        icon = {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = stringResource(R.string.action_new_session)
                            )
                        },
                        modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                    )

                    NavigationDrawerItem(
                        label = { Text(stringResource(R.string.toggle_keyboard)) },
                        selected = false,
                        onClick = onToggleKeyboardClick,
                        icon = {
                            Icon(
                                imageVector = Icons.Default.Keyboard,
                                contentDescription = stringResource(R.string.toggle_keyboard)
                            )
                        },
                        modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                    )
                }
            }
        },
        content = {
            // Spec 029 (RF-10): a transparent 16dp strip over the left edge is the only
            // gesture target. Drawn above the content, it receives the raw drag instead of
            // competing with the terminal through an ancestor pointerInput modifier.
            Box(modifier = Modifier.fillMaxSize()) {
                content()
                if (!drawerState.isOpen) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .fillMaxHeight()
                            .width(DrawerEdgeGesture.STRIP_WIDTH_DP.dp)
                            // The top area holds the session tabs and the file-manager
                            // hamburger (spec 030); the gesture strip must not overlay it.
                            .padding(
                                start = DrawerEdgeGesture.STRIP_START_DP.dp,
                                top = DrawerEdgeGesture.STRIP_TOP_DP.dp
                            )
                            .pointerInput(edgeWidthPx, minDragPx) {
                                awaitEachGesture {
                                    val down = awaitFirstDown(requireUnconsumed = false)
                                    var dragPx = 0f
                                    var opened = false
                                    while (true) {
                                        val event = awaitPointerEvent()
                                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                        if (!change.pressed) break
                                        dragPx += change.positionChange().x
                                        if (!opened && DrawerEdgeGesture.shouldOpen(
                                                down.position.x, dragPx, edgeWidthPx, minDragPx
                                            )
                                        ) {
                                            opened = true
                                            scope.launch { drawerState.open() }
                                        }
                                        if (opened) change.consume()
                                    }
                                }
                            }
                    )
                }
            }
        }
    )
}
