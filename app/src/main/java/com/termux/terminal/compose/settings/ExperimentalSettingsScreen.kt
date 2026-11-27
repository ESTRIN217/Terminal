package com.termux.terminal.compose.settings

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.termux.R

/** Dedicated Experimental screen (spec 035 RF-5). Content only. */
@Composable
fun ExperimentalSettingsScreen(
    state: SettingsUiState,
    viewModel: SettingsViewModel
) {
    SettingsSection(title = stringResource(R.string.settings_category_experimental_title)) {
        SettingsCardList(count = 5) { index, shape ->
            when (index) {
                0 -> SettingsSwitchRow(
                    title = stringResource(R.string.native_compose_renderer),
                    subtitle = stringResource(R.string.native_compose_renderer_desc),
                    icon = Icons.Default.Terminal,
                    checked = state.nativeComposeRenderer,
                    shape = shape,
                    onCheckedChange = viewModel::setNativeComposeRenderer
                )
                1 -> SettingsSwitchRow(
                    title = stringResource(R.string.force_60hz),
                    subtitle = stringResource(R.string.force_60hz_desc),
                    icon = Icons.Default.Refresh,
                    checked = state.force60Hz,
                    shape = shape,
                    onCheckedChange = viewModel::setForce60Hz
                )
                2 -> SettingsSwitchRow(
                    title = stringResource(R.string.terminal_hyperlinks),
                    subtitle = stringResource(R.string.terminal_hyperlinks_desc),
                    icon = Icons.Default.Link,
                    checked = state.terminalHyperlinks,
                    shape = shape,
                    onCheckedChange = viewModel::setTerminalHyperlinks
                )
                3 -> SettingsSwitchRow(
                    title = stringResource(R.string.terminal_images),
                    subtitle = stringResource(R.string.terminal_images_desc),
                    icon = Icons.Default.Image,
                    checked = state.terminalImages,
                    shape = shape,
                    onCheckedChange = viewModel::setTerminalImages
                )
                4 -> SettingsSwitchRow(
                    title = stringResource(R.string.links_internal_browser),
                    subtitle = stringResource(R.string.links_internal_browser_desc),
                    icon = Icons.Default.Public,
                    checked = state.linksInternalBrowser,
                    shape = shape,
                    onCheckedChange = viewModel::setLinksInternalBrowser
                )
            }
        }
    }
}
