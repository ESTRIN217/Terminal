package com.termux.terminal.compose.settings

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.termux.R
import com.termux.shared.termux.TermuxConstants
import com.termux.terminal.compose.TerminalFontCatalog

/** Dedicated Appearance screen (spec 035 RF-1). Content only. */
@Composable
fun AppearanceSettingsScreen(
    state: SettingsUiState,
    viewModel: SettingsViewModel,
    onImportFont: () -> Unit
) {
    SettingsSection(title = stringResource(R.string.settings_category_appearance_title)) {
        SettingsCardList(count = 5) { index, shape ->
            when (index) {
                0 -> SettingsSliderRow(
                    title = stringResource(R.string.font_size),
                    subtitle = stringResource(R.string.font_size_desc),
                    icon = Icons.Default.TextFields,
                    value = state.fontSize.toFloat(),
                    valueRange = state.minFontSize.toFloat()..state.maxFontSize.toFloat(),
                    valueLabel = state.fontSize.toString(),
                    shape = shape,
                    onValueChangeFinished = { viewModel.setFontSize(it.toInt()) }
                )
                1 -> {
                    val customFontFile = TermuxConstants.TERMUX_FONT_FILE
                    val labels = buildList {
                        add(stringResource(R.string.font_default))
                        TerminalFontCatalog.bundledFonts.forEach { add(stringResource(it.labelRes)) }
                        if (customFontFile.isFile) add(stringResource(R.string.font_custom))
                    }
                    val ids = buildList {
                        add("")
                        TerminalFontCatalog.bundledFonts.forEach { add(it.id) }
                        if (customFontFile.isFile) add(TerminalFontCatalog.CUSTOM_FONT_ID)
                    }
                    SettingsChoiceRow(
                        icon = Icons.Default.Code,
                        title = stringResource(R.string.terminal_font),
                        options = labels,
                        selectedIndex = ids.indexOf(state.terminalFontId).coerceAtLeast(0),
                        shape = shape,
                        onSelected = { viewModel.setTerminalFont(ids[it]) }
                    )
                }
                2 -> SettingsActionRow(
                    icon = Icons.Default.FileUpload,
                    title = stringResource(R.string.font_import),
                    subtitle = stringResource(R.string.font_import_desc),
                    shape = shape,
                    onClick = onImportFont
                )
                3 -> SettingsSwitchRow(
                    title = stringResource(R.string.terminal_font_ligatures),
                    subtitle = stringResource(R.string.terminal_font_ligatures_desc),
                    icon = Icons.Default.Code,
                    checked = state.terminalFontLigatures,
                    shape = shape,
                    onCheckedChange = viewModel::setTerminalFontLigatures
                )
                4 -> SettingsSwitchRow(
                    title = stringResource(R.string.use_custom_color_scheme),
                    subtitle = stringResource(R.string.use_custom_color_scheme_desc),
                    icon = Icons.Default.Palette,
                    checked = state.useCustomColorScheme,
                    shape = shape,
                    onCheckedChange = viewModel::setUseCustomColorScheme
                )
            }
        }
    }
}
