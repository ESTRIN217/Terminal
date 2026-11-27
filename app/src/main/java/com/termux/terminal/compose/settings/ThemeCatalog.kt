package com.termux.terminal.compose.settings

import kotlin.math.roundToInt

/**
 * Pure catalog of the ten themes offered by the app (spec 037). It contains
 * no Android types and writes no files: the UI resolves labels from resources
 * and builds Material 3 [ColorScheme] objects from [ThemeColors].
 */
object ThemeCatalog {
    const val MD3_EXPRESSIVE = "md3_expressive"
    const val LIGHT = "light"
    const val TOKYO_NIGHT = "tokyo_night"
    const val DRACULA = "dracula"
    const val ONE_DARK = "one_dark"
    const val NORD = "nord"
    const val SOLARIZED_DARK = "solarized_dark"
    const val MONOKAI = "monokai"
    const val GITHUB_DARK = "github_dark"
    const val BLACK_AMOLED = "black_amoled"

    const val DEFAULT_THEME_ID = MD3_EXPRESSIVE

    /** Material 3 role colors of one theme. */
    data class ThemeColors(
        val isDark: Boolean,
        val primary: Int,
        val onPrimary: Int,
        val primaryContainer: Int,
        val onPrimaryContainer: Int,
        val secondary: Int,
        val onSecondary: Int,
        val secondaryContainer: Int,
        val tertiary: Int,
        val onTertiary: Int,
        val background: Int,
        val onBackground: Int,
        val surface: Int,
        val onSurface: Int,
        val surfaceVariant: Int,
        val onSurfaceVariant: Int,
        val outline: Int,
        val error: Int,
        val onError: Int
    )

    /** One selectable theme: Material roles plus an optional terminal scheme. */
    data class ThemeDefinition(
        val id: String,
        val colors: ThemeColors,
        val terminalScheme: IntArray?
    )

    private fun c(hex: String): Int {
        val raw = hex.removePrefix("#").toLong(16)
        return (if (hex.length <= 7) 0xFF000000L or raw else raw).toInt()
    }

    /** Linear RGB mix; [fractionB] = 1 keeps [b], 0 keeps [a]. Always opaque. */
    fun mix(a: Int, b: Int, fractionB: Float): Int {
        val f = fractionB.coerceIn(0f, 1f)
        fun channel(color: Int, shift: Int) = (color shr shift) and 0xFF
        fun blend(av: Int, bv: Int) = (av + (bv - av) * f).roundToInt().coerceIn(0, 255)
        val r = blend(channel(a, 16), channel(b, 16))
        val g = blend(channel(a, 8), channel(b, 8))
        val bl = blend(channel(a, 0), channel(b, 0))
        return (0xFF000000.toInt()) or (r shl 16) or (g shl 8) or bl
    }

    private fun darkColors(
        background: Int,
        foreground: Int,
        primary: Int,
        secondary: Int,
        tertiary: Int,
        error: Int = 0xFFFF5555.toInt()
    ) = ThemeColors(
        isDark = true,
        primary = primary,
        onPrimary = background,
        primaryContainer = mix(primary, background, 0.78f),
        onPrimaryContainer = foreground,
        secondary = secondary,
        onSecondary = background,
        secondaryContainer = mix(secondary, background, 0.78f),
        tertiary = tertiary,
        onTertiary = background,
        background = background,
        onBackground = foreground,
        surface = background,
        onSurface = foreground,
        // Containers must stay CLOSE TO THE BACKGROUND in dark themes: mix from
        // background towards foreground, not the other way round.
        surfaceVariant = mix(background, foreground, 0.10f),
        onSurfaceVariant = mix(foreground, background, 0.28f),
        outline = mix(foreground, background, 0.45f),
        error = error,
        onError = background
    )

    private val lightThemeColors = ThemeColors(
        isDark = false,
        primary = c("#6750A4"),
        onPrimary = c("#FFFFFF"),
        primaryContainer = c("#EADDFF"),
        onPrimaryContainer = c("#21005D"),
        secondary = c("#625B71"),
        onSecondary = c("#FFFFFF"),
        secondaryContainer = c("#E8DEF8"),
        tertiary = c("#7D5260"),
        onTertiary = c("#FFFFFF"),
        background = c("#FFFBFE"),
        onBackground = c("#1D1B20"),
        surface = c("#FFFBFE"),
        onSurface = c("#1D1B20"),
        surfaceVariant = c("#E7E0EC"),
        onSurfaceVariant = c("#49454F"),
        outline = c("#79747E"),
        error = c("#B3261E"),
        onError = c("#FFFFFF")
    )

    /** All themes in display order. */
    val themes: List<ThemeDefinition> = listOf(
        ThemeDefinition(
            MD3_EXPRESSIVE,
            darkColors(c("#1A1B26"), c("#C0CAF5"), c("#7AA2F7"), c("#BB9AF7"), c("#7DCFFF")),
            null
        ),
        ThemeDefinition(LIGHT, lightThemeColors, null),
        ThemeDefinition(
            TOKYO_NIGHT,
            darkColors(c("#1A1B26"), c("#C0CAF5"), c("#7AA2F7"), c("#BB9AF7"), c("#7DCFFF")),
            intArrayOf(
                c("#15161E"), c("#F7768E"), c("#9ECE6A"), c("#E0AF68"),
                c("#7AA2F7"), c("#BB9AF7"), c("#7DCFFF"), c("#A9B1D6"),
                c("#414868"), c("#F7768E"), c("#9ECE6A"), c("#E0AF68"),
                c("#7AA2F7"), c("#BB9AF7"), c("#7DCFFF"), c("#C0CAF5")
            )
        ),
        ThemeDefinition(
            DRACULA,
            darkColors(c("#282A36"), c("#F8F8F2"), c("#BD93F9"), c("#FF79C6"), c("#8BE9FD")),
            intArrayOf(
                c("#000000"), c("#FF5555"), c("#50FA7B"), c("#F1FA8C"),
                c("#BD93F9"), c("#FF79C6"), c("#8BE9FD"), c("#BFBFBF"),
                c("#555555"), c("#FF6E6E"), c("#69FF94"), c("#FFFFA5"),
                c("#D6ACFF"), c("#FF92DF"), c("#A4FFFF"), c("#FFFFFF")
            )
        ),
        ThemeDefinition(
            ONE_DARK,
            darkColors(c("#282C34"), c("#ABB2BF"), c("#61AFEF"), c("#C678DD"), c("#56B6C2")),
            intArrayOf(
                c("#282C34"), c("#E06C75"), c("#98C379"), c("#E5C07B"),
                c("#61AFEF"), c("#C678DD"), c("#56B6C2"), c("#ABB2BF"),
                c("#4B5263"), c("#E06C75"), c("#98C379"), c("#E5C07B"),
                c("#61AFEF"), c("#C678DD"), c("#56B6C2"), c("#FFFFFF")
            )
        ),
        ThemeDefinition(
            NORD,
            darkColors(c("#2E3440"), c("#D8DEE9"), c("#88C0D0"), c("#B48EAD"), c("#A3BE8C")),
            intArrayOf(
                c("#3B4252"), c("#BF616A"), c("#A3BE8C"), c("#EBCB8B"),
                c("#81A1C1"), c("#B48EAD"), c("#88C0D0"), c("#E5E9F0"),
                c("#4C566A"), c("#BF616A"), c("#A3BE8C"), c("#EBCB8B"),
                c("#81A1C1"), c("#B48EAD"), c("#8FBCBB"), c("#ECEFF4")
            )
        ),
        ThemeDefinition(
            SOLARIZED_DARK,
            darkColors(c("#002B36"), c("#839496"), c("#268BD2"), c("#D33682"), c("#2AA198")),
            intArrayOf(
                c("#073642"), c("#DC322F"), c("#859900"), c("#B58900"),
                c("#268BD2"), c("#D33682"), c("#2AA198"), c("#EEE8D5"),
                c("#002B36"), c("#CB4B16"), c("#586E75"), c("#657B83"),
                c("#839496"), c("#6C71C4"), c("#93A1A1"), c("#FDF6E3")
            )
        ),
        ThemeDefinition(
            MONOKAI,
            darkColors(c("#272822"), c("#F8F8F2"), c("#A6E22E"), c("#AE81FF"), c("#66D9EF")),
            intArrayOf(
                c("#272822"), c("#F92672"), c("#A6E22E"), c("#F4BF75"),
                c("#66D9EF"), c("#AE81FF"), c("#A1EFE4"), c("#F8F8F2"),
                c("#75715E"), c("#F92672"), c("#A6E22E"), c("#F4BF75"),
                c("#66D9EF"), c("#AE81FF"), c("#A1EFE4"), c("#F9F8F5")
            )
        ),
        ThemeDefinition(
            GITHUB_DARK,
            darkColors(c("#0D1117"), c("#C9D1D9"), c("#58A6FF"), c("#BC8CFF"), c("#3FB950")),
            intArrayOf(
                c("#484F58"), c("#FF7B72"), c("#3FB950"), c("#D29922"),
                c("#58A6FF"), c("#BC8CFF"), c("#39C5CF"), c("#B1BAC4"),
                c("#6E7681"), c("#FFA198"), c("#56D364"), c("#E3B341"),
                c("#79C0FF"), c("#D2A8FF"), c("#56D4DD"), c("#F0F6FC")
            )
        ),
        ThemeDefinition(
            BLACK_AMOLED,
            darkColors(c("#000000"), c("#E0E0E0"), c("#55FFFF"), c("#FF55FF"), c("#5555FF")),
            intArrayOf(
                c("#000000"), c("#FF5555"), c("#55FF55"), c("#FFFF55"),
                c("#5555FF"), c("#FF55FF"), c("#55FFFF"), c("#FFFFFF"),
                c("#555555"), c("#FF8888"), c("#88FF88"), c("#FFFF88"),
                c("#8888FF"), c("#FF88FF"), c("#88FFFF"), c("#FFFFFF")
            )
        )
    )

    /**
     * Looks up a theme by id, falling back to MD3 Expressive.
     *
     * @param id Persisted id, possibly unknown.
     * @return The matching definition or the default one.
     */
    fun themeFor(id: String): ThemeDefinition =
        themes.firstOrNull { it.id == id } ?: themes.first { it.id == MD3_EXPRESSIVE }

    /**
     * Resolves the terminal palette: a valid custom scheme wins, otherwise the
     * theme's own scheme, or null when the palette must be derived from M3.
     *
     * @param themeId Selected theme id.
     * @param customScheme Parsed `colors.properties`, or null.
     * @return Palette to apply, or null for theme-derived colors.
     */
    fun paletteFor(themeId: String, customScheme: IntArray?): IntArray? {
        if (customScheme != null && customScheme.isNotEmpty()) return customScheme
        return themeFor(themeId).terminalScheme
    }
}
