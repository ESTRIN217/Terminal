package com.termux.terminal.compose.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Tests for the pure settings catalog (spec 034 RNF-1). No Android runtime is
 * needed: every text is a plain string supplied by the caller (the UI resolves
 * it from string resources before calling the catalog).
 */
class SettingsCatalogTest {

    private val categories = listOf(
        SettingsCategoryDef(
            id = SettingsCategoryId.APPEARANCE,
            title = "Apariencia",
            subtitle = "Fuente y colores",
            section = SettingsSectionId.PERSONALIZACION,
            keywords = listOf("tema", "font")
        ),
        SettingsCategoryDef(
            id = SettingsCategoryId.GPU,
            title = "GPU",
            subtitle = "Estado y aceleración",
            section = SettingsSectionId.SISTEMA,
            keywords = listOf("virgl", "llvmpipe")
        )
    )

    private val entries = listOf(
        SearchableSettingEntry(
            id = "font_size",
            title = "Tamaño de fuente",
            subtitle = "Texto del terminal",
            categoryId = SettingsCategoryId.APPEARANCE,
            keywords = listOf("font", "tipografia")
        ),
        SearchableSettingEntry(
            id = "virgl",
            title = "VirGL",
            subtitle = "Aceleración por GPU",
            categoryId = SettingsCategoryId.GPU,
            keywords = listOf("render", "3d")
        )
    )

    @Test
    fun emptyQueryReturnsNothing() {
        assertTrue(SettingsCatalog.filterCategories(categories, "").isEmpty())
        assertTrue(SettingsCatalog.filterEntries(entries, "   ").isEmpty())
    }

    @Test
    fun matchesTitleSubtitleAndKeywordsIgnoringCaseAndSpaces() {
        assertEquals(
            listOf(SettingsCategoryId.APPEARANCE),
            SettingsCatalog.filterCategories(categories, "  APARIENCIA ").map { it.id }
        )
        assertEquals(
            listOf(SettingsCategoryId.GPU),
            SettingsCatalog.filterCategories(categories, "aceleración").map { it.id }
        )
        assertEquals(
            listOf(SettingsCategoryId.GPU),
            SettingsCatalog.filterCategories(categories, "VIRGL").map { it.id }
        )
    }

    @Test
    fun matchesEntriesAndReturnsEmptyWhenNothingFound() {
        assertEquals(
            listOf("font_size"),
            SettingsCatalog.filterEntries(entries, "tipografía").map { it.id }
        )
        assertEquals(
            listOf("virgl"),
            SettingsCatalog.filterEntries(entries, "RENDER").map { it.id }
        )
        assertTrue(SettingsCatalog.filterEntries(entries, "no-existe").isEmpty())
    }

    @Test
    fun effectiveCategoryIsTheSelectedOneOrTheFirst() {
        assertEquals(
            SettingsCategoryId.APPEARANCE,
            SettingsCatalog.effectiveCategoryId(null, categories)
        )
        assertEquals(
            SettingsCategoryId.GPU,
            SettingsCatalog.effectiveCategoryId(SettingsCategoryId.GPU, categories)
        )
        assertEquals(null, SettingsCatalog.effectiveCategoryId(null, emptyList()))
    }

    @Test
    fun groupsCategoriesBySectionPreservingOrder() {
        val all = categories + SettingsCategoryDef(
            id = SettingsCategoryId.X11,
            title = "X11",
            subtitle = "Display gráfico",
            section = SettingsSectionId.SISTEMA,
            keywords = emptyList()
        )
        assertEquals(
            listOf(SettingsCategoryId.APPEARANCE),
            SettingsCatalog.categoriesForSection(all, SettingsSectionId.PERSONALIZACION).map { it.id }
        )
        assertEquals(
            listOf(SettingsCategoryId.GPU, SettingsCategoryId.X11),
            SettingsCatalog.categoriesForSection(all, SettingsSectionId.SISTEMA).map { it.id }
        )
    }
}
