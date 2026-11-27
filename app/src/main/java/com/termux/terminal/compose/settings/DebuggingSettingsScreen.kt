package com.termux.terminal.compose.settings

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.termux.R

/** Log level labels shared with the plugin rows (spec 035 RF-4). */
@Composable
internal fun logLevelLabels(): List<String> = listOf(
    stringResource(R.string.log_level_off),
    stringResource(R.string.log_level_normal),
    stringResource(R.string.log_level_debug),
    stringResource(R.string.log_level_verbose)
)

/** Dedicated Debugging screen (spec 035 RF-4). Content only. */
@Composable
fun DebuggingSettingsScreen(
    state: SettingsUiState,
    viewModel: SettingsViewModel
) {
    SettingsSection(title = stringResource(R.string.termux_debugging_preferences_title)) {
        SettingsCardList(count = 4) { index, shape ->
            when (index) {
                0 -> SettingsChoiceRow(
                    icon = Icons.Default.BugReport,
                    title = stringResource(R.string.termux_log_level_title),
                    options = logLevelLabels(),
                    selectedIndex = state.logLevel.coerceIn(0, 3),
                    shape = shape,
                    onSelected = viewModel::setLogLevel
                )
                1 -> SettingsSwitchRow(
                    title = stringResource(R.string.termux_terminal_view_key_logging_enabled_title),
                    subtitle = if (state.terminalViewKeyLogging) stringResource(R.string.termux_terminal_view_key_logging_enabled_on) else stringResource(R.string.termux_terminal_view_key_logging_enabled_off),
                    icon = Icons.Default.Tune,
                    checked = state.terminalViewKeyLogging,
                    shape = shape,
                    onCheckedChange = viewModel::setTerminalViewKeyLogging
                )
                2 -> SettingsSwitchRow(
                    title = stringResource(R.string.termux_plugin_error_notifications_enabled_title),
                    subtitle = if (state.pluginErrorNotifications) stringResource(R.string.termux_plugin_error_notifications_enabled_on) else stringResource(R.string.termux_plugin_error_notifications_enabled_off),
                    icon = Icons.Default.ErrorOutline,
                    checked = state.pluginErrorNotifications,
                    shape = shape,
                    onCheckedChange = viewModel::setPluginErrorNotifications
                )
                3 -> SettingsSwitchRow(
                    title = stringResource(R.string.termux_crash_report_notifications_enabled_title),
                    subtitle = if (state.crashReportNotifications) stringResource(R.string.termux_crash_report_notifications_enabled_on) else stringResource(R.string.termux_crash_report_notifications_enabled_off),
                    icon = Icons.Default.BugReport,
                    checked = state.crashReportNotifications,
                    shape = shape,
                    onCheckedChange = viewModel::setCrashReportNotifications
                )
            }
        }
    }

    val plugins = buildList {
        if (state.apiInstalled) add("api")
        if (state.floatInstalled) add("float")
        if (state.taskerInstalled) add("tasker")
        if (state.widgetInstalled) add("widget")
    }
    if (plugins.isNotEmpty()) {
        SettingsSection(title = stringResource(R.string.settings_plugins)) {
            SettingsCardList(count = plugins.size) { index, shape ->
                when (val plugin = plugins[index]) {
                    "api" -> SettingsChoiceRow(
                        icon = Icons.Default.Extension,
                        title = stringResource(R.string.settings_plugin_api_log_level),
                        options = logLevelLabels(),
                        selectedIndex = state.apiLogLevel.coerceIn(0, 3),
                        shape = shape,
                        onSelected = { viewModel.setPluginLogLevel(plugin, it) }
                    )
                    "float" -> SettingsChoiceRow(
                        icon = Icons.Default.Widgets,
                        title = stringResource(R.string.settings_plugin_float_log_level),
                        options = logLevelLabels(),
                        selectedIndex = state.floatLogLevel.coerceIn(0, 3),
                        shape = shape,
                        onSelected = { viewModel.setPluginLogLevel(plugin, it) }
                    )
                    "tasker" -> SettingsChoiceRow(
                        icon = Icons.Default.Tune,
                        title = stringResource(R.string.settings_plugin_tasker_log_level),
                        options = logLevelLabels(),
                        selectedIndex = state.taskerLogLevel.coerceIn(0, 3),
                        shape = shape,
                        onSelected = { viewModel.setPluginLogLevel(plugin, it) }
                    )
                    else -> SettingsChoiceRow(
                        icon = Icons.Default.Extension,
                        title = stringResource(R.string.settings_plugin_widget_log_level),
                        options = logLevelLabels(),
                        selectedIndex = state.widgetLogLevel.coerceIn(0, 3),
                        shape = shape,
                        onSelected = { viewModel.setPluginLogLevel(plugin, it) }
                    )
                }
            }
        }
    }
}
