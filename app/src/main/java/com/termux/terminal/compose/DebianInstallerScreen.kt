package com.termux.terminal.compose

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.termux.R

/**
 * Full-screen Material 3 Expressive Debian rootfs installer overlay (Fase 3, spec 028).
 *
 * Shown instead of the terminal while the Debian rootfs is being downloaded, verified or
 * extracted. The first install shows a consent intro with a Wi-Fi-only checkbox; later
 * installs go straight to the progress view. On failure it offers retry and failsafe options.
 *
 * @param viewModel The TermuxViewModel instance holding installer state
 * @param onStart Callback invoked with the Wi-Fi-only choice when the user confirms the intro
 * @param onRetry Callback to restart installation
 * @param onFailsafe Callback to open a failsafe shell instead
 * @param modifier Modifier to apply
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun DebianInstallerScreen(
    viewModel: TermuxViewModel,
    onStart: (wifiOnly: Boolean) -> Unit,
    onRetry: () -> Unit,
    onFailsafe: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()
    DebianInstallerContent(
        installer = uiState.debianInstaller,
        onWifiOnlyChange = { viewModel.setDebianInstallerWifiOnly(it) },
        onStart = onStart,
        onRetry = onRetry,
        onFailsafe = onFailsafe,
        modifier = modifier
    )
}

/**
 * Stateless content of the installer overlay, extractable for previews (spec 028).
 *
 * @param installer Current installer UI state
 * @param onWifiOnlyChange Callback for the Wi-Fi-only checkbox
 * @param onStart Callback invoked with the Wi-Fi-only choice when the intro is confirmed
 * @param onRetry Callback to restart installation
 * @param onFailsafe Callback to open a failsafe shell
 * @param modifier Modifier to apply
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun DebianInstallerContent(
    installer: DebianInstallerUiState,
    onWifiOnlyChange: (Boolean) -> Unit,
    onStart: (Boolean) -> Unit,
    onRetry: () -> Unit,
    onFailsafe: () -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (installer.step == DebianInstallerStep.PROGRESS) {
                val progress = installer.progress
                val indicatorModifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                if (progress != null) {
                    LinearWavyProgressIndicator(
                        progress = { progress },
                        modifier = indicatorModifier,
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                    )
                } else {
                    LinearWavyProgressIndicator(
                        modifier = indicatorModifier,
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                    )
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = ">_",
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(20.dp))
                Text(
                    text = if (installer.step == DebianInstallerStep.INTRO) {
                        stringResource(R.string.debian_installer_intro_title)
                    } else {
                        stringResource(R.string.debian_installer_title)
                    },
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(28.dp))
                Text(
                    text = if (installer.step == DebianInstallerStep.INTRO) {
                        stringResource(R.string.debian_installer_intro_body)
                    } else {
                        installer.statusText.ifBlank { stringResource(R.string.debian_installer_hint) }
                    },
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                if (installer.step == DebianInstallerStep.PROGRESS && installer.statusText.isNotBlank()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = stringResource(R.string.debian_installer_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 20.dp)
            ) {
                when (installer.step) {
                    DebianInstallerStep.INTRO -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .toggleable(
                                    value = installer.wifiOnly,
                                    role = Role.Checkbox,
                                    onValueChange = onWifiOnlyChange
                                )
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Checkbox(checked = installer.wifiOnly, onCheckedChange = null)
                            Text(
                                text = stringResource(R.string.debian_installer_wifi_only),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        val error = installer.error
                        if (error != null) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = error,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error,
                                textAlign = TextAlign.Center
                            )
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            Button(
                                onClick = { onStart(installer.wifiOnly) },
                                modifier = Modifier.height(52.dp),
                                shape = CircleShape
                            ) {
                                Text(
                                    text = stringResource(R.string.debian_installer_download),
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }

                    DebianInstallerStep.PROGRESS -> {
                        val error = installer.error
                        if (error != null) {
                            Surface(
                                color = MaterialTheme.colorScheme.errorContainer,
                                contentColor = MaterialTheme.colorScheme.onErrorContainer,
                                shape = MaterialTheme.shapes.medium
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp)
                                ) {
                                    Text(
                                        text = stringResource(R.string.debian_installer_error_title),
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(text = error, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                            Spacer(modifier = Modifier.height(16.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                Button(
                                    onClick = onRetry,
                                    modifier = Modifier.height(52.dp),
                                    shape = CircleShape
                                ) {
                                    Text(
                                        text = stringResource(R.string.debian_installer_retry),
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                OutlinedButton(
                                    onClick = onFailsafe,
                                    modifier = Modifier.height(52.dp),
                                    shape = CircleShape
                                ) {
                                    Text(
                                        text = stringResource(R.string.debian_installer_failsafe),
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Preview of the consent intro (spec 028).
 */
@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun DebianInstallerIntroPreview() {
    TermuxExpressiveTheme {
        DebianInstallerContent(
            installer = DebianInstallerUiState(
                visible = true,
                step = DebianInstallerStep.INTRO
            ),
            onWifiOnlyChange = {},
            onStart = {},
            onRetry = {},
            onFailsafe = {}
        )
    }
}

/**
 * Preview of the determinate progress view (spec 028).
 */
@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun DebianInstallerProgressPreview() {
    TermuxExpressiveTheme {
        DebianInstallerContent(
            installer = DebianInstallerUiState(
                visible = true,
                step = DebianInstallerStep.PROGRESS,
                progress = 0.5f,
                statusText = stringResource(
                    R.string.debian_installer_downloading,
                    "20.0 / 40.0 MB"
                )
            ),
            onWifiOnlyChange = {},
            onStart = {},
            onRetry = {},
            onFailsafe = {}
        )
    }
}
