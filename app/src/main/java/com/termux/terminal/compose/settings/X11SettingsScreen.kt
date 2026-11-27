package com.termux.terminal.compose.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.BlurOn
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Monitor
import androidx.compose.material.icons.filled.Mouse
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumTopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.termux.R
import kotlin.math.roundToInt

/**
 * X11 settings screen (spec 017). Reads and dispatches through
 * [X11SettingsViewModel]; every value shown is the sanitized result of the
 * lorie preference store, and every change persists through it, keeping the
 * live-refresh wiring of the X11 tabs intact (RF-8).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun X11SettingsScreen(
    viewModel: X11SettingsViewModel,
    onNavigateUp: () -> Unit,
    modifier: Modifier = Modifier,
    /** True when the adaptive settings shell supplies the top bar and back handling. */
    embedded: Boolean = false
) {
    val state by viewModel.uiState.collectAsState()
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(
        rememberTopAppBarState()
    )

    Scaffold(
        modifier = modifier.fillMaxSize().then(
            if (embedded) Modifier else Modifier.nestedScroll(scrollBehavior.nestedScrollConnection)
        ),
        containerColor = if (embedded) Color.Transparent else MaterialTheme.colorScheme.background,
        contentWindowInsets = if (embedded) WindowInsets(0) else ScaffoldDefaults.contentWindowInsets,
        topBar = {
            if (!embedded) MediumTopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.x11_settings_screen_title),
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateUp) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = stringResource(R.string.action_go_back)
                        )
                    }
                },
                scrollBehavior = scrollBehavior,
                colors = TopAppBarDefaults.mediumTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    titleContentColor = MaterialTheme.colorScheme.onBackground,
                    navigationIconContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = if (embedded) {
                PaddingValues(horizontal = 16.dp, vertical = 16.dp)
            } else {
                PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = paddingValues.calculateTopPadding() + 4.dp,
                    bottom = 32.dp
                )
            }
        ) {
            item {
                var showCustomDialog by rememberSaveable { mutableStateOf(false) }
            val exactVisible = X11SettingsPolicy.isExactResolutionVisible(state.resolutionMode)
            val customVisible = X11SettingsPolicy.isCustomResolutionVisible(state.resolutionMode)
            val outputRows = buildList {
                add("mode")
                if (exactVisible) add("exact")
                if (customVisible) add("custom")
                add("scale")
                add("filter")
                add("fullscreen")
                add("orientation")
            }

            SettingsSection(title = stringResource(R.string.x11_settings_section_output)) {
                SettingsCardList(count = outputRows.size) { index, shape ->
                    when (outputRows[index]) {
                        "mode" -> {
                            val modeLabels = listOf(
                                stringResource(R.string.x11_settings_resolution_mode_native),
                                stringResource(R.string.x11_settings_resolution_mode_scaled),
                                stringResource(R.string.x11_settings_resolution_mode_exact),
                                stringResource(R.string.x11_settings_resolution_mode_custom)
                            )
                            SettingsChoiceRow(
                                icon = Icons.Default.Monitor,
                                title = stringResource(R.string.x11_settings_resolution_mode_title),
                                options = modeLabels,
                                selectedIndex = X11SettingsPolicy.selectedIndexFor(
                                    X11SettingsPolicy.OUTPUT_MODES, state.resolutionMode
                                ),
                                shape = shape,
                                onSelected = { viewModel.setResolutionMode(X11SettingsPolicy.OUTPUT_MODES[it]) }
                            )
                        }
                        "exact" -> {
                            val exactOptions = state.exactResolutionOptions.ifEmpty {
                                listOf(state.exactResolution)
                            }
                            SettingsChoiceRow(
                                icon = Icons.Default.ZoomIn,
                                title = stringResource(R.string.x11_settings_resolution_exact_title),
                                options = exactOptions,
                                selectedIndex = X11SettingsPolicy.selectedIndexFor(
                                    exactOptions, state.exactResolution
                                ),
                                shape = shape,
                                onSelected = {
                                    X11SettingsPolicy.sanitizeListValue(
                                        exactOptions.getOrNull(it), exactOptions, state.exactResolution
                                    ).let(viewModel::setExactResolution)
                                }
                            )
                        }
                        "custom" -> {
                            SettingsActionRow(
                                icon = Icons.Default.Edit,
                                title = stringResource(R.string.x11_settings_resolution_custom_title),
                                subtitle = state.customResolution,
                                shape = shape,
                                onClick = { showCustomDialog = true }
                            )
                        }
                        "scale" -> SettingsSliderRow(
                            title = stringResource(R.string.x11_settings_display_scale_title),
                            subtitle = stringResource(R.string.x11_settings_display_scale_subtitle),
                            icon = Icons.Default.ZoomIn,
                            value = state.scale.toFloat(),
                            valueRange = X11SettingsPolicy.SCALE_MIN.toFloat()..X11SettingsPolicy.SCALE_MAX.toFloat(),
                            steps = (X11SettingsPolicy.SCALE_MAX - X11SettingsPolicy.SCALE_MIN) /
                                X11SettingsPolicy.SCALE_STEP - 1,
                            valueLabel = state.scale.toString(),
                            shape = shape,
                            onValueChangeFinished = { viewModel.setScale(it.roundToInt()) }
                        )
                        "filter" -> {
                            val filteringLabels = listOf(
                                stringResource(R.string.x11_settings_filtering_bilinear),
                                stringResource(R.string.x11_settings_filtering_nearest)
                            )
                            SettingsChoiceRow(
                                icon = Icons.Default.BlurOn,
                                title = stringResource(R.string.x11_settings_filtering_title),
                                options = filteringLabels,
                                selectedIndex = X11SettingsPolicy.selectedIndexFor(
                                    X11SettingsPolicy.FILTERING_MODES, state.filteringMode
                                ),
                                shape = shape,
                                onSelected = { viewModel.setFilteringMode(X11SettingsPolicy.FILTERING_MODES[it]) }
                            )
                        }
                        "fullscreen" -> SettingsSwitchRow(
                            title = stringResource(R.string.x11_settings_fullscreen_title),
                            subtitle = stringResource(R.string.x11_settings_fullscreen_desc),
                            icon = Icons.Default.Fullscreen,
                            checked = state.fullscreen,
                            shape = shape,
                            onCheckedChange = viewModel::setFullscreen
                        )
                        "orientation" -> {
                            val orientationLabels = listOf(
                                stringResource(R.string.x11_settings_orientation_auto),
                                stringResource(R.string.x11_settings_orientation_portrait),
                                stringResource(R.string.x11_settings_orientation_landscape),
                                stringResource(R.string.x11_settings_orientation_reverse_portrait),
                                stringResource(R.string.x11_settings_orientation_reverse_landscape)
                            )
                            SettingsChoiceRow(
                                icon = Icons.Default.ScreenRotation,
                                title = stringResource(R.string.x11_settings_orientation_title),
                                options = orientationLabels,
                                selectedIndex = X11SettingsPolicy.selectedIndexFor(
                                    X11SettingsPolicy.ORIENTATION_MODES, state.orientation
                                ),
                                shape = shape,
                                onSelected = { viewModel.setOrientation(X11SettingsPolicy.ORIENTATION_MODES[it]) }
                            )
                        }
                    }
                }
            }

            if (showCustomDialog) {
                X11CustomResolutionDialog(
                    state = state,
                    viewModel = viewModel,
                    onDismiss = {
                        showCustomDialog = false
                        viewModel.setCustomResolutionDraft(state.customResolution)
                    },
                    onAccept = {
                        viewModel.applyCustomResolution()
                        if (!viewModel.uiState.value.customResolutionError) showCustomDialog = false
                    }
                )
            }

            SettingsSection(title = stringResource(R.string.x11_settings_section_pointer)) {
                SettingsCardList(count = 5) { index, shape ->
                    when (index) {
                        0 -> {
                            val touchModeLabels = listOf(
                                stringResource(R.string.x11_settings_touch_mode_trackpad),
                                stringResource(R.string.x11_settings_touch_mode_simulated),
                                stringResource(R.string.x11_settings_touch_mode_direct)
                            )
                            SettingsChoiceRow(
                                icon = Icons.Default.TouchApp,
                                title = stringResource(R.string.x11_settings_touch_mode_title),
                                options = touchModeLabels,
                                selectedIndex = X11SettingsPolicy.selectedIndexFor(
                                    X11SettingsPolicy.TOUCH_MODES, state.touchMode
                                ),
                                shape = shape,
                                onSelected = { viewModel.setTouchMode(X11SettingsPolicy.TOUCH_MODES[it]) }
                            )
                        }
                        1 -> SettingsInfoRow(
                            title = stringResource(R.string.x11_settings_touch_advanced_title),
                            note = stringResource(R.string.x11_settings_touch_mode_embedded_note),
                            icon = Icons.Default.TouchApp,
                            shape = shape
                        )
                        2 -> SettingsSwitchRow(
                            title = stringResource(R.string.x11_settings_scale_touchpad_title),
                            subtitle = stringResource(R.string.x11_settings_scale_touchpad_desc),
                            icon = Icons.Default.Mouse,
                            checked = state.scaleTouchpad,
                            shape = shape,
                            onCheckedChange = viewModel::setScaleTouchpad
                        )
                        3 -> SettingsSwitchRow(
                            title = stringResource(R.string.x11_settings_tap_to_move_title),
                            subtitle = stringResource(R.string.x11_settings_tap_to_move_desc),
                            icon = Icons.Default.Mouse,
                            checked = state.tapToMove,
                            shape = shape,
                            onCheckedChange = viewModel::setTapToMove
                        )
                        4 -> SettingsSwitchRow(
                            title = stringResource(R.string.x11_settings_zoom_follows_cursor_title),
                            subtitle = stringResource(R.string.x11_settings_zoom_follows_cursor_desc),
                            icon = Icons.Default.ZoomIn,
                            checked = state.zoomFollowsCursor,
                            shape = shape,
                            onCheckedChange = viewModel::setZoomFollowsCursor
                        )
                    }
                }
            }

            SettingsSection(title = stringResource(R.string.x11_settings_section_keyboard)) {
                SettingsCardList(count = 5) { index, shape ->
                    when (index) {
                        0 -> SettingsSwitchRow(
                            title = stringResource(R.string.x11_settings_show_additional_kbd_title),
                            subtitle = stringResource(R.string.x11_settings_show_additional_kbd_desc),
                            icon = Icons.Default.Keyboard,
                            checked = state.showAdditionalKbd,
                            shape = shape,
                            onCheckedChange = viewModel::setShowAdditionalKbd
                        )
                        1 -> SettingsSwitchRow(
                            title = stringResource(R.string.x11_settings_show_ime_while_external_title),
                            subtitle = stringResource(R.string.x11_settings_show_ime_while_external_desc),
                            icon = Icons.Default.Keyboard,
                            checked = state.showImeWhileExternalConnected,
                            shape = shape,
                            onCheckedChange = viewModel::setShowImeWhileExternalConnected
                        )
                        2 -> SettingsSwitchRow(
                            title = stringResource(R.string.x11_settings_prefer_scancodes_title),
                            subtitle = stringResource(R.string.x11_settings_prefer_scancodes_desc),
                            icon = Icons.Default.Keyboard,
                            checked = state.preferScancodes,
                            shape = shape,
                            onCheckedChange = viewModel::setPreferScancodes
                        )
                        3 -> SettingsSwitchRow(
                            title = stringResource(R.string.x11_settings_scancodes_workaround_title),
                            subtitle = stringResource(R.string.x11_settings_scancodes_workaround_desc),
                            icon = Icons.Default.Keyboard,
                            checked = state.hardwareKbdScancodesWorkaround,
                            shape = shape,
                            onCheckedChange = viewModel::setHardwareKbdScancodesWorkaround
                        )
                        4 -> SettingsSwitchRow(
                            title = stringResource(R.string.x11_settings_filter_winkey_title),
                            subtitle = stringResource(R.string.x11_settings_filter_winkey_desc),
                            icon = Icons.Default.Keyboard,
                            checked = state.filterOutWinkey,
                            shape = shape,
                            onCheckedChange = viewModel::setFilterOutWinkey
                        )
                    }
                }
            }
            }
        }
    }
}

/**
 * Text dialog for the custom resolution (RF-7): it only persists on accept,
 * and the error text comes from the resources while the ViewModel keeps the
 * draft through configuration changes.
 */
@Composable
private fun X11CustomResolutionDialog(
    state: X11SettingsUiState,
    viewModel: X11SettingsViewModel,
    onDismiss: () -> Unit,
    onAccept: () -> Unit,
    modifier: Modifier = Modifier
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = modifier,
        title = { Text(stringResource(R.string.x11_settings_resolution_custom_title)) },
        text = {
            Column {
                OutlinedTextField(
                    value = state.customResolutionDraft,
                    onValueChange = viewModel::setCustomResolutionDraft,
                    label = { Text(stringResource(R.string.x11_settings_resolution_custom_hint)) },
                    singleLine = true,
                    isError = state.customResolutionError,
                    keyboardOptions = KeyboardOptions(imeAction = androidx.compose.ui.text.input.ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { onAccept() }),
                    modifier = Modifier.fillMaxWidth()
                )
                if (state.customResolutionError) {
                    Text(
                        text = stringResource(R.string.x11_settings_resolution_custom_error),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onAccept) {
                Text(stringResource(R.string.action_accept))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}
