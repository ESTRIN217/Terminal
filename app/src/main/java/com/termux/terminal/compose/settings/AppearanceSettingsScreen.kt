package com.termux.terminal.compose.settings

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.termux.R
import com.termux.shared.termux.TermuxConstants
import com.termux.terminal.compose.TerminalFontCatalog

/** Localized label of one theme id (spec 037 RF-1). */
@Composable
private fun themeLabel(id: String): String = when (id) {
    ThemeCatalog.MD3_EXPRESSIVE -> stringResource(R.string.theme_md3_expressive)
    ThemeCatalog.LIGHT -> stringResource(R.string.theme_light)
    ThemeCatalog.TOKYO_NIGHT -> stringResource(R.string.theme_tokyo_night)
    ThemeCatalog.DRACULA -> stringResource(R.string.theme_dracula)
    ThemeCatalog.ONE_DARK -> stringResource(R.string.theme_one_dark)
    ThemeCatalog.NORD -> stringResource(R.string.theme_nord)
    ThemeCatalog.SOLARIZED_DARK -> stringResource(R.string.theme_solarized_dark)
    ThemeCatalog.MONOKAI -> stringResource(R.string.theme_monokai)
    ThemeCatalog.GITHUB_DARK -> stringResource(R.string.theme_github_dark)
    ThemeCatalog.BLACK_AMOLED -> stringResource(R.string.theme_black_amoled)
    else -> stringResource(R.string.theme_md3_expressive)
}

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

    SettingsSection(title = stringResource(R.string.settings_theme_title)) {
        SettingsCardList(count = 1) { _, shape ->
            SettingsChoiceRow(
                icon = Icons.Default.Palette,
                title = stringResource(R.string.settings_theme_title),
                options = ThemeCatalog.themes.map { themeLabel(it.id) },
                selectedIndex = ThemeCatalog.themes.indexOfFirst { it.id == state.themeId }
                    .coerceAtLeast(0),
                shape = shape,
                onSelected = { viewModel.setThemeId(ThemeCatalog.themes[it].id) }
            )
        }
    }

}
