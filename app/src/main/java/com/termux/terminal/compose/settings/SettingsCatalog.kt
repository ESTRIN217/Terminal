package com.termux.terminal.compose.settings

import java.text.Normalizer

/** Stable section identifier used to group the settings categories. */
enum class SettingsSectionId { PERSONALIZACION, SISTEMA, INFORMACION }

/** Pure section definition; the UI supplies the already localized title. */
data class SettingsSectionDef(
    val id: SettingsSectionId,
    val title: String
)

/** Stable category identifier; survives rotations and catalog reordering. */
enum class SettingsCategoryId {
    APPEARANCE,
    TERMINAL,
    KEYBOARD,
    DEBUGGING,
    EXPERIMENTAL,
    GPU,
    X11,
    ABOUT
}

/**
 * Pure category definition. Text fields are resolved from string resources by
 * the caller, so this type and all catalog operations run without Android.
 */
data class SettingsCategoryDef(
    val id: SettingsCategoryId,
    val title: String,
    val subtitle: String,
    val section: SettingsSectionId,
    val keywords: List<String> = emptyList()
)

/** A single searchable setting that jumps to its owning category. */
data class SearchableSettingEntry(
    val id: String,
    val title: String,
    val subtitle: String,
    val categoryId: SettingsCategoryId,
    val keywords: List<String> = emptyList()
)

/**
 * Pure catalog operations for the adaptive settings shell (spec 034).
 *
 * Every visible string is supplied by the Compose layer from `strings.xml`;
 * this object only compares plain text, so it can be unit-tested without an
 * Android runtime.
 */
object SettingsCatalog {

    /**
     * Lowercases, trims and removes diacritics so "Aceleración" and
     * "aceleracion" match equally.
     *
     * @param query Raw text to normalize.
     * @return Normalized text, empty when the input was blank.
     */
    fun normalize(query: String): String {
        val plain = Normalizer.normalize(query.trim().lowercase(), Normalizer.Form.NFD)
        return plain.replace(Regex("\\p{M}"), "")
    }

    /**
     * Builds the searchable haystack of an item.
     *
     * @param title Localized title.
     * @param subtitle Localized subtitle.
     * @param keywords Extra localized search terms.
     * @return Normalized text containing all three.
     */
    fun searchText(title: String, subtitle: String, keywords: List<String>): String =
        buildString {
            append(normalize(title)).append(' ')
            append(normalize(subtitle))
            keywords.forEach { append(' ').append(normalize(it)) }
        }

    /**
     * Filters categories by their title, subtitle and keywords.
     *
     * @param categories Full category list.
     * @param query Raw search query.
     * @return Matching categories, or an empty list for a blank query.
     */
    fun filterCategories(
        categories: List<SettingsCategoryDef>,
        query: String
    ): List<SettingsCategoryDef> {
        val q = normalize(query)
        if (q.isEmpty()) return emptyList()
        return categories.filter {
            searchText(it.title, it.subtitle, it.keywords).contains(q)
        }
    }

    /**
     * Filters searchable entries by title, subtitle and keywords.
     *
     * @param entries Full entry list.
     * @param query Raw search query.
     * @return Matching entries, or an empty list for a blank query.
     */
    fun filterEntries(
        entries: List<SearchableSettingEntry>,
        query: String
    ): List<SearchableSettingEntry> {
        val q = normalize(query)
        if (q.isEmpty()) return emptyList()
        return entries.filter {
            searchText(it.title, it.subtitle, it.keywords).contains(q)
        }
    }

    /**
     * Category that owns the two-pane detail pane. When the user has not picked
     * one yet, the first category is effective so the detail is never empty;
     * the same value drives the single highlighted card in the list.
     *
     * @param selectedId Explicitly selected category, or null.
     * @param categories Ordered category list.
     * @return The effective category id, or null for an empty list.
     */
    fun effectiveCategoryId(
        selectedId: SettingsCategoryId?,
        categories: List<SettingsCategoryDef>
    ): SettingsCategoryId? = selectedId ?: categories.firstOrNull()?.id

    /**
     * Keeps the categories of one section in their original order.
     *
     * @param categories Full category list.
     * @param section Section to select.
     * @return Categories belonging to [section].
     */
    fun categoriesForSection(
        categories: List<SettingsCategoryDef>,
        section: SettingsSectionId
    ): List<SettingsCategoryDef> = categories.filter { it.section == section }
}
