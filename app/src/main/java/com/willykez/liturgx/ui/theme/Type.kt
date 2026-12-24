package com.willykez.liturgx.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.willykez.liturgx.R

/** Editorial serif for liturgical titles, dates, and Scripture passages. */
val SerifFont = FontFamily(
    Font(R.font.newsreader, FontWeight.Normal),
    Font(R.font.newsreader, FontWeight.Medium),
    Font(R.font.newsreader, FontWeight.SemiBold),
    Font(R.font.newsreader, FontWeight.Bold),
)

/** Crisp native sans-serif for navigation, labels, controls, and metadata. */
val SansFont = FontFamily(
    Font(R.font.inter, FontWeight.Normal),
    Font(R.font.inter, FontWeight.Medium),
    Font(R.font.inter, FontWeight.SemiBold),
    Font(R.font.inter, FontWeight.Bold),
)

// Backwards-compatible aliases used by existing share card / dialog components.
val ScriptureFont: FontFamily = SerifFont
val ChromeFont: FontFamily = SansFont

object TextScale {
    const val MIN = 0.85f
    const val MAX = 1.45f
    const val DEFAULT = 1.0f

    fun coerce(value: Float): Float = value.coerceIn(MIN, MAX)

    fun fromLegacyName(name: String): Float? = when (name) {
        "NDOGO" -> 0.9f
        "WASTANI" -> 1.0f
        "KUBWA" -> 1.15f
        "KUBWA_ZAIDI" -> 1.3f
        else -> null
    }
}

val LiturgXTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = SerifFont,
        fontWeight = FontWeight.Medium,
        fontSize = 32.sp,
        lineHeight = 38.sp,
        letterSpacing = (-0.4).sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = SerifFont,
        fontWeight = FontWeight.Medium,
        fontSize = 26.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.25).sp,
    ),
    headlineSmall = TextStyle(
        fontFamily = SerifFont,
        fontWeight = FontWeight.Medium,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.15).sp,
    ),
    titleLarge = TextStyle(
        fontFamily = SansFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 19.sp,
        lineHeight = 25.sp,
        letterSpacing = (-0.2).sp,
    ),
    titleMedium = TextStyle(
        fontFamily = SansFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        letterSpacing = (-0.1).sp,
    ),
    titleSmall = TextStyle(
        fontFamily = SansFont,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = SerifFont,
        fontWeight = FontWeight.Normal,
        fontSize = 18.sp,
        lineHeight = 28.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = SansFont,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 21.sp,
    ),
    bodySmall = TextStyle(
        fontFamily = SansFont,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = SansFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = SansFont,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.25.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = SansFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.7.sp,
    ),
)

fun scaledTypography(scale: Float): Typography {
    if (scale == 1.0f) return LiturgXTypography
    fun TextStyle.scaled() = copy(
        fontSize = fontSize * scale,
        lineHeight = if (lineHeight.isSp) lineHeight * scale else lineHeight,
    )
    return Typography(
        displaySmall = LiturgXTypography.displaySmall.scaled(),
        headlineMedium = LiturgXTypography.headlineMedium.scaled(),
        headlineSmall = LiturgXTypography.headlineSmall.scaled(),
        titleLarge = LiturgXTypography.titleLarge.scaled(),
        titleMedium = LiturgXTypography.titleMedium.scaled(),
        titleSmall = LiturgXTypography.titleSmall.scaled(),
        bodyLarge = LiturgXTypography.bodyLarge.scaled(),
        bodyMedium = LiturgXTypography.bodyMedium.scaled(),
        bodySmall = LiturgXTypography.bodySmall.scaled(),
        labelLarge = LiturgXTypography.labelLarge.scaled(),
        labelMedium = LiturgXTypography.labelMedium.scaled(),
        labelSmall = LiturgXTypography.labelSmall.scaled(),
    )
}
