package com.termux.terminal.compose.settings

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Monitor
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumTopAppBar
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.termux.R
import com.termux.shared.termux.proot.GpuDetectionLibrary
import com.termux.shared.termux.proot.LlvmpipeThreadsLibrary
import com.termux.shared.termux.proot.VirglLibrary

/**
 * Adaptive settings shell (specs 034/035). It owns navigation and layout only;
 * each category delegates to its dedicated content composable.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    x11ViewModel: X11SettingsViewModel,
    onNavigateUp: () -> Unit,
    onImportFont: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsState()
    var query by rememberSaveable { mutableStateOf("") }
    var selectedId by rememberSaveable { mutableStateOf<SettingsCategoryId?>(null) }
    var licensesVisible by rememberSaveable { mutableStateOf(false) }

    val sections = settingsSections()
    val categories = settingsCategories()
    val entries = settingsSearchEntries(categories)
    val selected = categories.firstOrNull { it.id == selectedId }
    val effectiveId = SettingsCatalog.effectiveCategoryId(selectedId, categories)
    val effectiveSelected = categories.firstOrNull { it.id == effectiveId }

    fun navigateBack() {
        when {
            licensesVisible -> licensesVisible = false
            selectedId != null -> selectedId = null
            else -> onNavigateUp()
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val isTwoPane = maxWidth >= 600.dp
        val isWide = maxWidth >= 840.dp

        BackHandler {
            if (!isTwoPane) {
                navigateBack()
            } else if (licensesVisible) {
                licensesVisible = false
            } else {
                onNavigateUp()
            }
        }

        if (isTwoPane) {
            TwoPaneSettingsLayout(
                sections = sections,
                categories = categories,
                entries = entries,
                query = query,
                onQueryChange = { query = it },
                selected = effectiveSelected,
                highlightedId = effectiveId,
                licensesVisible = licensesVisible,
                state = state,
                viewModel = viewModel,
                x11ViewModel = x11ViewModel,
                onSelect = { selectedId = it },
                onLicensesChange = { licensesVisible = it },
                onNavigateUp = onNavigateUp,
                onImportFont = onImportFont,
                isWide = isWide,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            val pane = when {
                licensesVisible -> MobilePane.LICENSES
                selectedId == SettingsCategoryId.ABOUT -> MobilePane.ABOUT
                selectedId == SettingsCategoryId.X11 -> MobilePane.X11
                selectedId != null -> MobilePane.DETAIL
                else -> MobilePane.OVERVIEW
            }
            AnimatedContent(
                targetState = pane,
                transitionSpec = {
                    if (targetState != MobilePane.OVERVIEW) {
                        (slideInHorizontally { it / 4 } + fadeIn()) togetherWith
                            (slideOutHorizontally { -it / 6 } + fadeOut())
                    } else {
                        (slideInHorizontally { -it / 4 } + fadeIn()) togetherWith
                            (slideOutHorizontally { it / 6 } + fadeOut())
                    }
                },
                label = "mobileSettingsTransition"
            ) { currentPane ->
                when (currentPane) {
                    MobilePane.OVERVIEW -> SettingsOverviewScreen(
                        sections = sections,
                        categories = categories,
                        entries = entries,
                        query = query,
                        onQueryChange = { query = it },
                        selectedId = null,
                        isTwoPane = false,
                        onSelect = { selectedId = it },
                        onNavigateUp = onNavigateUp,
                        modifier = Modifier.fillMaxSize()
                    )
                    MobilePane.DETAIL -> selected?.let { category ->
                        MobileSettingsDetail(
                            category = category,
                            state = state,
                            viewModel = viewModel,
                            x11ViewModel = x11ViewModel,
                            onBack = { selectedId = null },
                            onImportFont = onImportFont,
                            onOpenX11 = { selectedId = SettingsCategoryId.X11 },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    MobilePane.ABOUT -> AboutScreen(
                        onBack = { selectedId = null },
                        onNavigateToLicenses = { licensesVisible = true }
                    )
                    MobilePane.X11 -> X11SettingsScreen(
                        viewModel = x11ViewModel,
                        onNavigateUp = { selectedId = null }
                    )
                    MobilePane.LICENSES -> LicensesScreen(
                        onBack = { licensesVisible = false }
                    )
                }
            }
        }
    }
}

private enum class MobilePane { OVERVIEW, DETAIL, ABOUT, X11, LICENSES }

/** Sections and their localized titles, in display order. */
@Composable
private fun settingsSections(): List<SettingsSectionDef> = listOf(
    SettingsSectionDef(
        SettingsSectionId.PERSONALIZACION,
        stringResource(R.string.settings_section_personalization)
    ),
    SettingsSectionDef(
        SettingsSectionId.SISTEMA,
        stringResource(R.string.settings_section_system)
    ),
    SettingsSectionDef(
        SettingsSectionId.INFORMACION,
        stringResource(R.string.settings_section_info)
    )
)

/** Categories with localized text; keywords are non-visible search terms. */
@Composable
private fun settingsCategories(): List<SettingsCategoryDef> = listOf(
    SettingsCategoryDef(
        SettingsCategoryId.APPEARANCE,
        stringResource(R.string.settings_category_appearance_title),
        stringResource(R.string.settings_category_appearance_subtitle),
        SettingsSectionId.PERSONALIZACION,
        listOf("font", "fuente", "color", "tema", "appearance", "apariencia")
    ),
    SettingsCategoryDef(
        SettingsCategoryId.TERMINAL,
        stringResource(R.string.settings_category_terminal_title),
        stringResource(R.string.settings_category_terminal_subtitle),
        SettingsSectionId.SISTEMA,
        listOf("extra keys", "margen", "enlaces", "images", "hyperlinks")
    ),
    SettingsCategoryDef(
        SettingsCategoryId.KEYBOARD,
        stringResource(R.string.settings_category_keyboard_title),
        stringResource(R.string.settings_category_keyboard_subtitle),
        SettingsSectionId.SISTEMA,
        listOf("ime", "teclado", "keyboard", "soft")
    ),
    SettingsCategoryDef(
        SettingsCategoryId.DEBUGGING,
        stringResource(R.string.settings_category_debugging_title),
        stringResource(R.string.settings_category_debugging_subtitle),
        SettingsSectionId.SISTEMA,
        listOf("log", "debug", "crash", "plugins", "notificaciones")
    ),
    SettingsCategoryDef(
        SettingsCategoryId.EXPERIMENTAL,
        stringResource(R.string.settings_category_experimental_title),
        stringResource(R.string.settings_category_experimental_subtitle),
        SettingsSectionId.SISTEMA,
        listOf("renderer", "compose", "60hz", "experimental")
    ),
    SettingsCategoryDef(
        SettingsCategoryId.GPU,
        stringResource(R.string.settings_category_gpu_title),
        stringResource(R.string.settings_category_gpu_subtitle),
        SettingsSectionId.SISTEMA,
        listOf("gpu", "virgl", "llvmpipe", "adreno", "mesa")
    ),
    SettingsCategoryDef(
        SettingsCategoryId.X11,
        stringResource(R.string.settings_category_x11_title),
        stringResource(R.string.settings_category_x11_subtitle),
        SettingsSectionId.SISTEMA,
        listOf("x11", "display", "lorie", "fullscreen", "touch")
    ),
    SettingsCategoryDef(
        SettingsCategoryId.ABOUT,
        stringResource(R.string.settings_category_about_title),
        stringResource(R.string.settings_category_about_subtitle),
        SettingsSectionId.INFORMACION,
        listOf("about", "version", "licencias", "licenses")
    )
)

/** Individual settings reachable from search, each jumping to its category. */
@Composable
private fun settingsSearchEntries(categories: List<SettingsCategoryDef>): List<SearchableSettingEntry> {
    fun entry(
        id: String,
        title: String,
        subtitle: String,
        categoryId: SettingsCategoryId,
        vararg keywords: String
    ) = SearchableSettingEntry(id, title, subtitle, categoryId, keywords.toList())

    return listOf(
        entry(
            "font_size", stringResource(R.string.font_size),
            stringResource(R.string.font_size_desc), SettingsCategoryId.APPEARANCE, "fuente", "text"
        ),
        entry(
            "font", stringResource(R.string.terminal_font),
            stringResource(R.string.terminal_font_desc), SettingsCategoryId.APPEARANCE, "ttf", "otf"
        ),
        entry(
            "color_scheme", stringResource(R.string.use_custom_color_scheme),
            stringResource(R.string.use_custom_color_scheme_desc), SettingsCategoryId.APPEARANCE, "theme"
        ),
        entry(
            "extra_keys", stringResource(R.string.show_extra_keys),
            stringResource(R.string.show_extra_keys_desc), SettingsCategoryId.TERMINAL, "toolbar"
        ),
        entry(
            "soft_keyboard", stringResource(R.string.termux_soft_keyboard_enabled_title),
            stringResource(R.string.action_toggle_soft_keyboard), SettingsCategoryId.KEYBOARD, "ime"
        ),
        entry(
            "log_level", stringResource(R.string.termux_log_level_title),
            stringResource(R.string.termux_debugging_preferences_title), SettingsCategoryId.DEBUGGING, "verbose"
        ),
        entry(
            "renderer", stringResource(R.string.native_compose_renderer),
            stringResource(R.string.native_compose_renderer_desc), SettingsCategoryId.EXPERIMENTAL, "canvas"
        ),
        entry(
            "gpu", stringResource(R.string.gpu_section_title),
            stringResource(R.string.gpu_virgl_switch_title), SettingsCategoryId.GPU, "virgl", "llvmpipe"
        ),
        entry(
            "x11", stringResource(R.string.x11_settings_screen_title),
            stringResource(R.string.x11_settings_entry_desc), SettingsCategoryId.X11, "lorie", "display"
        ),
        entry(
            "about", stringResource(R.string.about_preference_title),
            stringResource(R.string.about_preference_desc), SettingsCategoryId.ABOUT, "version"
        )
    )
}

/** Mobile overview: top bar, search field and grouped category cards. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsOverviewScreen(
    sections: List<SettingsSectionDef>,
    categories: List<SettingsCategoryDef>,
    entries: List<SearchableSettingEntry>,
    query: String,
    onQueryChange: (String) -> Unit,
    selectedId: SettingsCategoryId?,
    isTwoPane: Boolean,
    onSelect: (SettingsCategoryId) -> Unit,
    onNavigateUp: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(
        rememberTopAppBarState()
    )
    Scaffold(
        modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = androidx.compose.foundation.layout.WindowInsets(0, 0, 0, 0),
        topBar = {
            MediumTopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.title_activity_termux_settings),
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
    ) { innerPadding ->
        SettingsCategoryListBody(
            sections = sections,
            categories = categories,
            entries = entries,
            query = query,
            onQueryChange = onQueryChange,
            selectedId = selectedId,
            isTwoPane = isTwoPane,
            onSelect = onSelect,
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = innerPadding.calculateTopPadding() + 4.dp,
                bottom = 28.dp
            ),
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        )
    }
}

/** Shared list body for the mobile overview and the left pane of two-pane mode. */
@Composable
private fun SettingsCategoryListBody(
    sections: List<SettingsSectionDef>,
    categories: List<SettingsCategoryDef>,
    entries: List<SearchableSettingEntry>,
    query: String,
    onQueryChange: (String) -> Unit,
    selectedId: SettingsCategoryId?,
    isTwoPane: Boolean,
    onSelect: (SettingsCategoryId) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier
) {
    val matchingCategories = SettingsCatalog.filterCategories(categories, query)
    val matchingEntries = SettingsCatalog.filterEntries(entries, query)
    val isSearching = query.isNotBlank()

    LazyColumn(
        modifier = modifier,
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        item {
            SettingsSearchBar(
                query = query,
                onQueryChange = onQueryChange,
                placeholder = stringResource(R.string.settings_search_placeholder),
                clearLabel = stringResource(R.string.settings_search_clear),
                modifier = Modifier.padding(bottom = 12.dp)
            )
        }

        if (isSearching) {
            if (matchingCategories.isEmpty() && matchingEntries.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.SearchOff,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(40.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = stringResource(R.string.settings_search_empty, query),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 14.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                if (matchingCategories.isNotEmpty()) {
                    item {
                        SettingsSectionHeader(
                            title = stringResource(R.string.settings_search_categories_header)
                        )
                    }
                    itemsIndexed(matchingCategories, key = { _, cat -> cat.id.name }) { index, category ->
                        SettingsCategoryRow(
                            category = category,
                            subtitle = category.subtitle,
                            icon = SettingsCategoryIcon(category.id),
                            isSelected = selectedId == category.id,
                            isTwoPane = isTwoPane,
                            shape = groupedCardShape(index, matchingCategories.size),
                            onClick = { onSelect(category.id) }
                        )
                    }
                }
                if (matchingEntries.isNotEmpty()) {
                    item {
                        SettingsSectionHeader(
                            title = stringResource(R.string.settings_search_results_header)
                        )
                    }
                    itemsIndexed(matchingEntries, key = { _, entry -> entry.id }) { index, setting ->
                        val owner = categories.firstOrNull { it.id == setting.categoryId }
                        SettingsActionRow(
                            title = setting.title,
                            subtitle = setting.subtitle,
                            icon = SettingsCategoryIcon(setting.categoryId),
                            badge = owner?.title.orEmpty(),
                            shape = groupedCardShape(index, matchingEntries.size),
                            onClick = { onSelect(setting.categoryId) }
                        )
                    }
                }
            }
        } else {
            sections.forEach { section ->
                val group = SettingsCatalog.categoriesForSection(categories, section.id)
                if (group.isNotEmpty()) {
                    item(key = "header_${section.id.name}") {
                        SettingsSectionHeader(title = section.title)
                    }
                    itemsIndexed(group, key = { _, cat -> cat.id.name }) { index, category ->
                        SettingsCategoryRow(
                            category = category,
                            subtitle = category.subtitle,
                            icon = SettingsCategoryIcon(category.id),
                            isSelected = selectedId == category.id,
                            isTwoPane = isTwoPane,
                            shape = groupedCardShape(index, group.size),
                            onClick = { onSelect(category.id) }
                        )
                    }
                }
            }
        }
    }
}

/** Mobile detail: the shell owns the top bar, the category owns its content. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MobileSettingsDetail(
    category: SettingsCategoryDef,
    state: SettingsUiState,
    viewModel: SettingsViewModel,
    x11ViewModel: X11SettingsViewModel,
    onBack: () -> Unit,
    onImportFont: () -> Unit,
    onOpenX11: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(
        rememberTopAppBarState()
    )
    Scaffold(
        modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = androidx.compose.foundation.layout.WindowInsets(0, 0, 0, 0),
        topBar = {
            MediumTopAppBar(
                title = {
                    Text(
                        text = category.title,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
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
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = innerPadding.calculateTopPadding() + 4.dp,
                bottom = 32.dp
            )
        ) {
            item {
                SettingsDetailContent(
                    category = category,
                    state = state,
                    viewModel = viewModel,
                    x11ViewModel = x11ViewModel,
                    onImportFont = onImportFont,
                    onOpenX11 = onOpenX11
                )
            }
        }
    }
}

/** Dispatches a category to its single dedicated content composable. */
@Composable
private fun SettingsDetailContent(
    category: SettingsCategoryDef,
    state: SettingsUiState,
    viewModel: SettingsViewModel,
    x11ViewModel: X11SettingsViewModel,
    onImportFont: () -> Unit,
    onOpenX11: () -> Unit
) {
    when (category.id) {
        SettingsCategoryId.APPEARANCE -> AppearanceSettingsScreen(
            state = state,
            viewModel = viewModel,
            onImportFont = onImportFont
        )
        SettingsCategoryId.TERMINAL -> TerminalSettingsScreen(state = state, viewModel = viewModel)
        SettingsCategoryId.KEYBOARD -> KeyboardSettingsScreen(
            state = state,
            viewModel = viewModel,
            onOpenX11 = onOpenX11
        )
        SettingsCategoryId.DEBUGGING -> DebuggingSettingsScreen(state = state, viewModel = viewModel)
        SettingsCategoryId.EXPERIMENTAL -> ExperimentalSettingsScreen(
            state = state,
            viewModel = viewModel
        )
        SettingsCategoryId.GPU -> GpuSettingsScreen(state = state, viewModel = viewModel)
        else -> Unit
    }
}

/** Tablet and PC: category list on the left, detail on the right. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TwoPaneSettingsLayout(
    sections: List<SettingsSectionDef>,
    categories: List<SettingsCategoryDef>,
    entries: List<SearchableSettingEntry>,
    query: String,
    onQueryChange: (String) -> Unit,
    selected: SettingsCategoryDef?,
    highlightedId: SettingsCategoryId?,
    licensesVisible: Boolean,
    state: SettingsUiState,
    viewModel: SettingsViewModel,
    x11ViewModel: X11SettingsViewModel,
    onSelect: (SettingsCategoryId) -> Unit,
    onLicensesChange: (Boolean) -> Unit,
    onNavigateUp: () -> Unit,
    onImportFont: () -> Unit,
    isWide: Boolean,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .navigationBarsPadding()
            .padding(end = 16.dp, bottom = 16.dp)
    ) {
        SettingsOverviewScreen(
            sections = sections,
            categories = categories,
            entries = entries,
            query = query,
            onQueryChange = onQueryChange,
            selectedId = if (licensesVisible) SettingsCategoryId.ABOUT else highlightedId,
            isTwoPane = true,
            onSelect = { id ->
                onLicensesChange(false)
                onSelect(id)
            },
            onNavigateUp = onNavigateUp,
            modifier = Modifier
                .widthIn(min = 280.dp, max = if (isWide) 360.dp else 300.dp)
                .fillMaxHeight()
        )

        Spacer(modifier = Modifier.width(8.dp))

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .statusBarsPadding()
                .padding(top = 12.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (licensesVisible) {
                        stringResource(R.string.licenses_title)
                    } else {
                        selected?.title.orEmpty()
                    },
                    color = MaterialTheme.colorScheme.onBackground,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                IconButton(
                    onClick = {
                        if (licensesVisible) onLicensesChange(false) else onNavigateUp()
                    }
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = stringResource(R.string.action_go_back),
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxSize()
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    val detailModifier = Modifier
                        .fillMaxHeight()
                        .then(if (isWide) Modifier.widthIn(max = 900.dp) else Modifier.fillMaxWidth())
                    // Screens with their own scroll container (About, Licenses,
                    // X11) must NOT be nested inside another verticalScroll:
                    // that gives them infinite height and crashes Compose.
                    when {
                        licensesVisible -> LicensesScreen(
                            onBack = { onLicensesChange(false) },
                            embedded = true,
                            modifier = detailModifier
                        )
                        selected?.id == SettingsCategoryId.ABOUT -> AboutScreen(
                            onBack = {},
                            onNavigateToLicenses = { onLicensesChange(true) },
                            embedded = true,
                            modifier = detailModifier
                        )
                        selected?.id == SettingsCategoryId.X11 -> X11SettingsScreen(
                            viewModel = x11ViewModel,
                            onNavigateUp = {},
                            embedded = true,
                            modifier = detailModifier
                        )
                        else -> LazyColumn(
                            modifier = detailModifier,
                            contentPadding = PaddingValues(if (isWide) 20.dp else 12.dp)
                        ) {
                            item {
                                selected?.let { category ->
                                    SettingsDetailContent(
                                        category = category,
                                        state = state,
                                        viewModel = viewModel,
                                        x11ViewModel = x11ViewModel,
                                        onImportFont = onImportFont,
                                        onOpenX11 = { onSelect(SettingsCategoryId.X11) }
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
