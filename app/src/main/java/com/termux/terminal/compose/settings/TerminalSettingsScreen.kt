package com.termux.terminal.compose.settings

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Monitor
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.termux.R

/** Dedicated Terminal screen (spec 035 RF-2). Content only. */
@Composable
fun TerminalSettingsScreen(
    state: SettingsUiState,
    viewModel: SettingsViewModel
) {
    SettingsSection(title = stringResource(R.string.settings_category_terminal_title)) {
        SettingsCardList(count = 3) { index, shape ->
            when (index) {
                0 -> SettingsSwitchRow(
                    title = stringResource(R.string.show_extra_keys),
                    subtitle = stringResource(R.string.show_extra_keys_desc),
                    icon = Icons.Default.Keyboard,
                    checked = state.showTerminalToolbar,
                    shape = shape,
                    onCheckedChange = viewModel::setShowTerminalToolbar
                )
                1 -> SettingsSwitchRow(
                    title = stringResource(R.string.termux_terminal_view_terminal_margin_adjustment_title),
                    subtitle = if (state.terminalMarginAdjustment) stringResource(R.string.termux_terminal_view_terminal_margin_adjustment_on) else stringResource(R.string.termux_terminal_view_terminal_margin_adjustment_off),
                    icon = Icons.Default.Monitor,
                    checked = state.terminalMarginAdjustment,
                    shape = shape,
                    onCheckedChange = viewModel::setTerminalMarginAdjustment
                )
                2 -> SettingsSwitchRow(
                    title = stringResource(R.string.action_toggle_keep_screen_on),
                    subtitle = stringResource(R.string.action_toggle_keep_screen_on_desc),
                    icon = Icons.Default.Visibility,
                    checked = state.keepScreenOn,
                    shape = shape,
                    onCheckedChange = viewModel::setKeepScreenOn
                )
            }
        }
    }
}
