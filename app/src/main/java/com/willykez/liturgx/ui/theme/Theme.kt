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

// Quiet Missal Light — warm ivory paper, deep ink, crisp hairlines.
val IvoryBackground = Color(0xFFFCFBF8)
val IvorySurface = Color(0xFFF5F3EE)
val IvorySurfaceElevated = Color(0xFFFFFFFF)
val IvoryInk = Color(0xFF181715)
val IvoryInkMuted = Color(0xFF666159)
val IvoryOutline = Color(0xFFD9D4CA)
val IvoryOutlineVariant = Color(0xFFEAE6DD)

// Quiet Missal Dark — calm obsidian, soft parchment ink, restrained borders.
val ObsidianBackground = Color(0xFF101012)
val ObsidianSurface = Color(0xFF19191C)
val ObsidianSurfaceElevated = Color(0xFF212126)
val ObsidianInk = Color(0xFFF2EFE9)
val ObsidianInkMuted = Color(0xFFA09A90)
val ObsidianOutline = Color(0xFF3A3840)
val ObsidianOutlineVariant = Color(0xFF27262B)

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

/** High-contrast, dignified liturgical pigments tuned per polarity. */
fun liturgicalColorValue(color: LiturgicalColor, darkTheme: Boolean): Color = when (color) {
    LiturgicalColor.ZAMBARAU -> if (darkTheme) Color(0xFFB394E8) else Color(0xFF5B3691)
    LiturgicalColor.NYEUPE -> if (darkTheme) Color(0xFFDAB659) else Color(0xFF916E14)
    LiturgicalColor.NYEKUNDU -> if (darkTheme) Color(0xFFE07385) else Color(0xFF9C1E33)
    LiturgicalColor.KIJANI -> if (darkTheme) Color(0xFF6AC093) else Color(0xFF1C6B47)
    LiturgicalColor.WARIDI -> if (darkTheme) Color(0xFFE597BD) else Color(0xFFB24E79)
}

/** Composable-friendly accent lookup matching current theme polarity. */
@Composable
fun seasonAccent(color: LiturgicalColor): Color =
    liturgicalColorValue(color, LocalLiturgicalDark.current)

@Composable
fun seasonAccentSoft(color: LiturgicalColor): Color {
    val dark = LocalLiturgicalDark.current
    return liturgicalColorValue(color, dark).copy(alpha = if (dark) 0.14f else 0.09f)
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
    val primaryColor = liturgicalColorValue(accent, darkTheme)
    val scheme = if (darkTheme) {
        darkColorScheme(
            primary = primaryColor,
            onPrimary = ObsidianBackground,
            primaryContainer = primaryColor.copy(alpha = 0.18f),
            onPrimaryContainer = primaryColor,
            secondary = primaryColor,
            onSecondary = ObsidianBackground,
            secondaryContainer = ObsidianSurfaceElevated,
            onSecondaryContainer = ObsidianInk,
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
            surfaceContainerHighest = Color(0xFF28282E),
            outline = ObsidianOutline,
            outlineVariant = ObsidianOutlineVariant,
        )
    } else {
        lightColorScheme(
            primary = primaryColor,
            onPrimary = Color.White,
            primaryContainer = primaryColor.copy(alpha = 0.12f),
            onPrimaryContainer = primaryColor,
            secondary = primaryColor,
            onSecondary = Color.White,
            secondaryContainer = IvorySurface,
            onSecondaryContainer = IvoryInk,
            background = IvoryBackground,
            onBackground = IvoryInk,
            surface = IvorySurfaceElevated,
            onSurface = IvoryInk,
            surfaceVariant = IvorySurface,
            onSurfaceVariant = IvoryInkMuted,
            surfaceContainerLowest = IvorySurfaceElevated,
            surfaceContainerLow = IvoryBackground,
            surfaceContainer = IvorySurface,
            surfaceContainerHigh = Color(0xFFEFEDE7),
            surfaceContainerHighest = Color(0xFFE7E3DA),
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
