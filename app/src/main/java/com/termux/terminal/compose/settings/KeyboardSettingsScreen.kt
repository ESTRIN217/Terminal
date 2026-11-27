package com.termux.terminal.compose.settings

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.termux.R

/** Dedicated Keyboard screen (spec 035 RF-3). Content only. */
@Composable
fun KeyboardSettingsScreen(
    state: SettingsUiState,
    viewModel: SettingsViewModel,
    onOpenX11: () -> Unit
) {
    SettingsSection(title = stringResource(R.string.settings_category_keyboard_title)) {
        SettingsCardList(count = 2) { index, shape ->
            when (index) {
                0 -> SettingsSwitchRow(
                    title = stringResource(R.string.termux_soft_keyboard_enabled_title),
                    subtitle = if (state.softKeyboardEnabled) stringResource(R.string.termux_soft_keyboard_enabled_on) else stringResource(R.string.termux_soft_keyboard_enabled_off),
                    icon = Icons.Default.Keyboard,
                    checked = state.softKeyboardEnabled,
                    shape = shape,
                    onCheckedChange = viewModel::setSoftKeyboardEnabled
                )
                1 -> SettingsSwitchRow(
                    title = stringResource(R.string.termux_soft_keyboard_enabled_only_if_no_hardware_title),
                    subtitle = if (state.softKeyboardOnlyIfNoHardware) stringResource(R.string.termux_soft_keyboard_enabled_only_if_no_hardware_on) else stringResource(R.string.termux_soft_keyboard_enabled_only_if_no_hardware_off),
                    icon = Icons.Default.Smartphone,
                    checked = state.softKeyboardOnlyIfNoHardware,
                    shape = shape,
                    onCheckedChange = viewModel::setSoftKeyboardOnlyIfNoHardware
                )
            }
        }
    }

    SettingsSection(title = stringResource(R.string.x11_settings_section_keyboard)) {
        SettingsCardList(count = 1) { _, shape ->
            SettingsActionRow(
                icon = Icons.Default.Keyboard,
                title = stringResource(R.string.x11_settings_entry_title),
                subtitle = stringResource(R.string.x11_settings_entry_desc),
                shape = shape,
                onClick = onOpenX11
            )
        }
    }
}
