package com.termux.terminal.compose.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Tune
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.termux.R
import com.termux.shared.termux.proot.GpuDetectionLibrary
import com.termux.shared.termux.proot.LlvmpipeThreadsLibrary
import com.termux.shared.termux.proot.VirglLibrary

/**
 * Dedicated GPU screen (spec 035 RF-6). Contains the unchanged honest status
 * panel, the install/uninstall action, VirGL and llvmpipe threads. The adaptive
 * shell supplies the top bar and navigation.
 *
 * @param state Current settings state.
 * @param viewModel Settings owner with the GPU actions and setters.
 */
@Composable
fun GpuSettingsScreen(
    state: SettingsUiState,
    viewModel: SettingsViewModel
) {
    SettingsSection(title = stringResource(R.string.gpu_section_title)) {
        Surface(
            shape = groupedCardShape(0, 1),
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier.fillMaxWidth()
        ) {
            GpuStatusPanel(state = state, viewModel = viewModel)
        }
    }

    SettingsSection(title = stringResource(R.string.llvmpipe_threads_title)) {
        val configuredThreads = state.llvmpipeThreadsCount
            .coerceIn(1, LlvmpipeThreadsLibrary.MAX_THREADS)
        val hostCores = state.hostCores.coerceIn(1, LlvmpipeThreadsLibrary.MAX_CORES)
        val effectiveThreads = LlvmpipeSettingsPolicy.computeEffectiveThreads(
            hostCores,
            configuredThreads
        )
        val count = if (state.isGpuSolutionActive) 3 else 2
        SettingsCardList(count = count) { index, shape ->
            when (index) {
                0 -> SettingsSwitchRow(
                    title = stringResource(R.string.llvmpipe_threads_enabled_title),
                    subtitle = stringResource(R.string.llvmpipe_threads_subtitle),
                    icon = Icons.Default.Tune,
                    checked = state.llvmpipeThreadsEnabled,
                    shape = shape,
                    onCheckedChange = viewModel::setLlvmpipeThreadsEnabled
                )
                1 -> SettingsSliderRow(
                    title = stringResource(R.string.llvmpipe_threads_count_title),
                    subtitle = stringResource(
                        R.string.llvmpipe_threads_count_summary,
                        configuredThreads,
                        effectiveThreads,
                        hostCores
                    ),
                    icon = Icons.Default.Tune,
                    value = configuredThreads.toFloat(),
                    valueRange = 1f..LlvmpipeThreadsLibrary.MAX_THREADS.toFloat(),
                    steps = LlvmpipeThreadsLibrary.MAX_THREADS - 2,
                    valueLabel = configuredThreads.toString(),
                    shape = shape,
                    onValueChangeFinished = { viewModel.setLlvmpipeThreadsCount(it.toInt()) }
                )
                2 -> Surface(
                    shape = shape,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.llvmpipe_threads_adreno_active),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp)
                    )
                }
            }
        }
    }

}

/**
 * GPU status panel (spec 011, RF-2, RF-6): the honest state line of the
 * detected family, the only-info motive when the panel is not actionable, the
 * «currently active» marker when a revert (uninstall) is offered, the progress
 * bar while the install/uninstall runs, and the Install/Uninstall buttons ONLY
 * when the action gate offers exactly that action (the buttons are absent, not
 * disabled, in only-information mode).
 */
@Composable
private fun GpuStatusPanel(
    state: SettingsUiState,
    viewModel: SettingsViewModel,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.padding(horizontal = 20.dp, vertical = 14.dp)) {
        Text(
            text = gpuStateText(stateKey = state.gpuStatusLine, model = state.gpuModel),
            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface
        )
        if (state.gpuReasonKey != null) {
            Text(
                text = gpuReasonText(state.gpuReasonKey),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
        if (state.gpuActionType == GpuPanelAction.UNINSTALL) {
            Text(
                text = stringResource(R.string.gpu_solution_active),
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
        if (state.gpuBusy) {
            Text(
                text = stringResource(R.string.gpu_action_running),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp)
            )
            LinearProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
            )
        }
        val buttonLabel = when (state.gpuActionType) {
            GpuPanelAction.INSTALL -> stringResource(R.string.gpu_install_button)
            GpuPanelAction.UNINSTALL -> stringResource(R.string.gpu_uninstall_button)
            else -> null
        }
        if (buttonLabel != null) {
            Button(
                enabled = !state.gpuBusy,
                onClick = {
                    if (state.gpuActionType == GpuPanelAction.INSTALL)
                        viewModel.onGpuInstallRequested()
                    else
                        viewModel.onGpuUninstallRequested()
                },
                modifier = Modifier.padding(top = 12.dp)
            ) {
                Text(text = buttonLabel)
            }
        }

        VirglSwitchRow(state = state, viewModel = viewModel)
    }
}

/**
 * VirGL lever (spec 013, RF-2/RF-6/RF-7): the switch plus the honest liveness
 * line (alive / not running / failed) and the exclusivity gate message when
 * the last toggle was refused. Available on every family — the KGSL route
 * stays marked as preferred by its own state line and install button.
 */
@Composable
private fun VirglSwitchRow(
    state: SettingsUiState,
    viewModel: SettingsViewModel,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.padding(top = 12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.gpu_virgl_switch_title),
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(R.string.gpu_virgl_switch_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
            Switch(
                checked = state.virglSolutionActive,
                enabled = !state.virglBusy && !state.gpuBusy,
                onCheckedChange = { viewModel.onVirglSwitchRequested(it) }
            )
        }
        Text(
            text = virglLivenessText(state),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp)
        )
        Text(
            text = stringResource(R.string.gpu_virgl_switch_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp)
        )
        if (state.virglReasonKey != null) {
            Text(
                text = virglGateReasonText(state.virglReasonKey),
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
        if (state.virglBusy) {
            LinearProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
            )
        }
    }
}

/** Honest liveness line of the VirGL server (RF-2(c)/RF-7, no guessing). */
@Composable
private fun virglLivenessText(state: SettingsUiState): String {
    if (!state.virglSolutionActive)
        return stringResource(R.string.gpu_virgl_switch_subtitle_inactive)
    return when {
        state.virglServerAlive -> stringResource(R.string.gpu_virgl_server_alive)
        state.virglReasonKey != null -> stringResource(R.string.gpu_virgl_server_failed)
        else -> stringResource(R.string.gpu_virgl_server_down)
    }
}

/** Map a [VirglLibrary.REASON_*] onto its gate message (RF-6). */
@Composable
private fun virglGateReasonText(reasonKey: String): String {
    return when (reasonKey) {
        VirglLibrary.REASON_VIRGL_ACTIVE ->
            stringResource(R.string.gpu_virgl_gate_virgl_active)
        else -> stringResource(R.string.gpu_virgl_gate_kgsl_active)
    }
}

/** Map a [GpuDetectionLibrary.STATE_KEY_*] onto the honest panel line (RF-2). */
@Composable
private fun gpuStateText(stateKey: String, model: String): String {
    if (stateKey.isEmpty())
        return stringResource(R.string.gpu_state_evaluating)
    return when (stateKey) {
        GpuDetectionLibrary.STATE_KEY_ADRENO_KGSL ->
            if (model.isEmpty()) stringResource(R.string.gpu_state_adreno_kgsl)
            else stringResource(R.string.gpu_state_adreno_kgsl_model, model)
        GpuDetectionLibrary.STATE_KEY_ADRENO_OTHER ->
            stringResource(R.string.gpu_state_adreno_other)
        GpuDetectionLibrary.STATE_KEY_MALI -> stringResource(R.string.gpu_state_mali)
        GpuDetectionLibrary.STATE_KEY_POWERVR -> stringResource(R.string.gpu_state_powervr)
        else -> stringResource(R.string.gpu_state_unknown)
    }
}

/** Map a [GpuDetectionLibrary.REASON_*] onto its motive line (RF-6). */
@Composable
private fun gpuReasonText(reasonKey: String?): String {
    if (reasonKey == null)
        return stringResource(R.string.gpu_reason_no_gpu_data)
    return when (reasonKey) {
        GpuDetectionLibrary.REASON_ROOTFS_NOT_INSTALLED ->
            stringResource(R.string.gpu_reason_rootfs_not_installed)
        GpuDetectionLibrary.REASON_MESA_VERSION_MISMATCH ->
            stringResource(R.string.gpu_reason_mesa_version_mismatch)
        GpuDetectionLibrary.REASON_FAMILY_UNSUPPORTED ->
            stringResource(R.string.gpu_reason_family_unsupported)
        GpuDetectionLibrary.REASON_UNRECOGNIZED_GPU ->
            stringResource(R.string.gpu_reason_unrecognized_gpu)
        else -> stringResource(R.string.gpu_reason_no_gpu_data)
    }
}
