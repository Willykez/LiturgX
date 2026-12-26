package com.willykez.liturgx.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.willykez.liturgx.core.AppLanguage
import com.willykez.liturgx.core.LiturgicalColor

/** User-facing theme mode, persisted via SettingsStore. */
enum class ThemeMode(val label: String, val englishLabel: String) {
    SYSTEM("Mfumo", "System"),
    LIGHT("Mwanga", "Light"),
    DARK("Giza", "Dark");

    fun labelFor(lang: AppLanguage): String = if (lang == AppLanguage.EN) englishLabel else label
}

// Signature Brand Tokens — Liturgical Burgundy, Antique Gold & Warm Parchment Cream.
val BrandBurgundy = Color(0xFF5B141F)
val BrandBurgundyDeep = Color(0xFF3E0C14)
val BrandBurgundyDarkBar = Color(0xFF380D15)
val BrandGold = Color(0xFFC99A3B)
val BrandGoldSoft = Color(0xFFE0B85A)
val BrandGoldOnDark = Color(0xFFE2BE6B)

// Warm Parchment Light — soft antique cream, warm sepia ink, parchment borders.
val IvoryBackground = Color(0xFFFAF5EE)
val IvorySurface = Color(0xFFF2EAE0)
val IvorySurfaceElevated = Color(0xFFFFFDF9)
val IvoryInk = Color(0xFF231A16)
val IvoryInkMuted = Color(0xFF6D5D54)
val IvoryOutline = Color(0xFFD8CBB9)
val IvoryOutlineVariant = Color(0xFFE8DDD0)

// Nocturne Sanctuary Dark — deep warm espresso-obsidian, wine accents, warm cream ink.
val ObsidianBackground = Color(0xFF141010)
val ObsidianSurface = Color(0xFF1E1717)
val ObsidianSurfaceElevated = Color(0xFF281F1F)
val ObsidianInk = Color(0xFFF4EDE3)
val ObsidianInkMuted = Color(0xFFAE9F94)
val ObsidianOutline = Color(0xFF473737)
val ObsidianOutlineVariant = Color(0xFF302424)

// Backwards-compatible aliases referenced by existing utility files.
val DarkBackground = ObsidianBackground
val DarkSurface = ObsidianSurface
val DarkOnBackground = ObsidianInk
val DarkOnSurfaceVariant = ObsidianInkMuted
val LightBackground = IvoryBackground
val LightSurface = IvorySurface
val LightOnBackground = IvoryInk
val LightOnSurfaceVariant = IvoryInkMuted

private val LocalLiturgicalDark = staticCompositionLocalOf { false }

/** High-contrast, dignified liturgical pigments calibrated to harmonize with burgundy & parchment. */
fun liturgicalColorValue(color: LiturgicalColor, darkTheme: Boolean): Color = when (color) {
    LiturgicalColor.ZAMBARAU -> if (darkTheme) Color(0xFFC0A2F0) else Color(0xFF5D348E)
    LiturgicalColor.NYEUPE -> if (darkTheme) Color(0xFFE2BE6B) else Color(0xFF9C721A)
    LiturgicalColor.NYEKUNDU -> if (darkTheme) Color(0xFFE27A8A) else Color(0xFF8C1D2E)
    LiturgicalColor.KIJANI -> if (darkTheme) Color(0xFF72C598) else Color(0xFF1F6B47)
    LiturgicalColor.WARIDI -> if (darkTheme) Color(0xFFE79DC0) else Color(0xFFB04A76)
}

/** Composable-friendly accent lookup matching current theme polarity. */
@Composable
fun seasonAccent(color: LiturgicalColor): Color =
    liturgicalColorValue(color, LocalLiturgicalDark.current)

@Composable
fun seasonAccentSoft(color: LiturgicalColor): Color {
    val dark = LocalLiturgicalDark.current
    return liturgicalColorValue(color, dark).copy(alpha = if (dark) 0.16f else 0.10f)
}

@Composable
fun isDarkThemeActive(mode: ThemeMode): Boolean = when (mode) {
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
}

@Composable
fun LiturgXTheme(
    accent: LiturgicalColor,
    darkTheme: Boolean,
    textScale: Float = TextScale.DEFAULT,
    content: @Composable () -> Unit,
) {
    val seasonColor = liturgicalColorValue(accent, darkTheme)
    val primaryColor = if (darkTheme) BrandGoldOnDark else BrandBurgundy
    val scheme = if (darkTheme) {
        darkColorScheme(
            primary = primaryColor,
            onPrimary = Color(0xFF2B1805),
            primaryContainer = BrandBurgundy,
            onPrimaryContainer = Color(0xFFF6E7D0),
            secondary = seasonColor,
            onSecondary = ObsidianBackground,
            secondaryContainer = ObsidianSurfaceElevated,
            onSecondaryContainer = ObsidianInk,
            tertiary = BrandBurgundy,
            onTertiary = Color(0xFFF8EDE0),
            background = ObsidianBackground,
            onBackground = ObsidianInk,
            surface = ObsidianSurface,
            onSurface = ObsidianInk,
            surfaceVariant = ObsidianSurfaceElevated,
            onSurfaceVariant = ObsidianInkMuted,
            surfaceContainerLowest = ObsidianBackground,
            surfaceContainerLow = ObsidianSurface,
            surfaceContainer = ObsidianSurface,
            surfaceContainerHigh = ObsidianSurfaceElevated,
            surfaceContainerHighest = Color(0xFF332626),
            outline = ObsidianOutline,
            outlineVariant = ObsidianOutlineVariant,
        )
    } else {
        lightColorScheme(
            primary = primaryColor,
            onPrimary = Color(0xFFFFFAF2),
            primaryContainer = Color(0xFFF0DFD8),
            onPrimaryContainer = BrandBurgundyDeep,
            secondary = BrandGold,
            onSecondary = Color(0xFF2A1905),
            secondaryContainer = IvorySurface,
            onSecondaryContainer = IvoryInk,
            tertiary = seasonColor,
            onTertiary = Color.White,
            background = IvoryBackground,
            onBackground = IvoryInk,
            surface = IvorySurfaceElevated,
            onSurface = IvoryInk,
            surfaceVariant = IvorySurface,
            onSurfaceVariant = IvoryInkMuted,
            surfaceContainerLowest = IvorySurfaceElevated,
            surfaceContainerLow = IvoryBackground,
            surfaceContainer = IvorySurface,
            surfaceContainerHigh = Color(0xFFEDE2D4),
            surfaceContainerHighest = Color(0xFFE4D6C5),
            outline = IvoryOutline,
            outlineVariant = IvoryOutlineVariant,
        )
    }

    CompositionLocalProvider(LocalLiturgicalDark provides darkTheme) {
        MaterialTheme(
            colorScheme = scheme,
            typography = scaledTypography(textScale),
            shapes = LiturgXShapes,
            content = content,
        )
    }
}
