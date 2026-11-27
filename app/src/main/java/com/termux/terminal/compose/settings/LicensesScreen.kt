package com.termux.terminal.compose.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Description
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.termux.R
import com.termux.shared.interact.ShareUtils

private data class LicenseInfo(
    val name: String,
    val detail: String,
    val url: String
)

@Composable
private fun licenses(): List<LicenseInfo> = listOf(
    LicenseInfo(
        name = stringResource(R.string.license_gplv3),
        detail = stringResource(R.string.license_terminal_project),
        url = "https://www.gnu.org/licenses/gpl-3.0.html"
    ),
    LicenseInfo(
        name = stringResource(R.string.license_apache2),
        detail = stringResource(R.string.license_termux_libraries),
        url = "https://www.apache.org/licenses/LICENSE-2.0"
    ),
    LicenseInfo(
        name = stringResource(R.string.license_mit),
        detail = stringResource(R.string.license_termux_constants),
        url = "https://opensource.org/license/mit"
    ),
    LicenseInfo(
        name = stringResource(R.string.license_gplv2),
        detail = stringResource(R.string.license_proot),
        url = "https://github.com/proot-me/proot/blob/master/COPYING"
    ),
    LicenseInfo(
        name = stringResource(R.string.license_debian),
        detail = stringResource(R.string.license_debian_rootfs),
        url = "https://www.debian.org/legal/licenses/"
    ),
    LicenseInfo(
        name = stringResource(R.string.license_gplv2_classpath),
        detail = stringResource(R.string.license_openjdk),
        url = "https://openjdk.org/legal/gplv2+ce.html"
    )
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LicensesScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    /** True when the adaptive settings shell supplies the top bar and back handling. */
    embedded: Boolean = false
) {
    if (!embedded) BackHandler(onBack = onBack)
    val context = LocalContext.current

    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(
        rememberTopAppBarState()
    )
    Scaffold(
        modifier = modifier.fillMaxSize().then(
            if (embedded) Modifier else Modifier.nestedScroll(scrollBehavior.nestedScrollConnection)
        ),
        topBar = {
            if (!embedded) MediumTopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.licenses_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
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
        },
        containerColor = if (embedded) Color.Transparent else MaterialTheme.colorScheme.background,
        contentWindowInsets = if (embedded) WindowInsets(0) else ScaffoldDefaults.contentWindowInsets,
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(if (embedded) PaddingValues() else innerPadding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            item {
                SettingsSectionHeader(title = stringResource(R.string.open_source_licenses))
                val licenses = licenses()
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    licenses.forEachIndexed { index, license ->
                        SettingsActionRow(
                            icon = Icons.Default.Description,
                            title = license.name,
                            subtitle = license.detail,
                            shape = groupedCardShape(index, licenses.size),
                            onClick = { ShareUtils.openUrl(context, license.url) }
                        )
                    }
                }
            }
            item {
                Text(
                    text = stringResource(R.string.licenses_footer),
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Preview
@Composable
fun LicensesScreenPreview() {
    LicensesScreen(
        onBack = {},
    )
}