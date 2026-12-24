package com.willykez.liturgx.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.willykez.liturgx.core.AppLanguage
import com.willykez.liturgx.core.AppStrings
import com.willykez.liturgx.core.LiturgicalColor
import com.willykez.liturgx.ui.theme.liturgicalColorValue

/** Selectable visual register for exported share cards. */
enum class CardTheme(val label: String) {
    PAPER("Karatasi"),
    OBSIDIAN("Usiku");

    fun labelFor(lang: AppLanguage): String = when (this) {
        PAPER -> AppStrings.cardPaper(lang)
        OBSIDIAN -> AppStrings.cardNight(lang)
    }
}

/** Selectable aspect ratio format for exported share cards. */
enum class CardFormat(val aspectRatio: Float?) {
    EDITORIAL(null),   // Flexible print-style editorial card
    SQUARE(1f),        // 1:1 social post
    STORY(9f / 16f);   // 9:16 WhatsApp Status / Instagram Story

    fun labelFor(lang: AppLanguage): String = when (this) {
        EDITORIAL -> AppStrings.cardFormatPrint(lang)
        SQUARE -> AppStrings.cardFormatSquare(lang)
        STORY -> AppStrings.cardFormatStory(lang)
    }
}

internal data class CardPalette(
    val background: Color,
    val surface: Color,
    val ink: Color,
    val inkMuted: Color,
    val rule: Color,
    val accent: Color,
    val accentSoft: Color,
)

internal fun cardPaletteFor(theme: CardTheme, liturgicalColor: LiturgicalColor): CardPalette {
    val isDark = theme == CardTheme.OBSIDIAN
    val accent = liturgicalColorValue(liturgicalColor, darkTheme = isDark)
    return if (isDark) {
        CardPalette(
            background = Color(0xFF111113),
            surface = Color(0xFF18181C),
            ink = Color(0xFFF3F0E9),
            inkMuted = Color(0xFF9F998F),
            rule = Color(0xFF2B2A30),
            accent = accent,
            accentSoft = accent.copy(alpha = 0.14f),
        )
    } else {
        CardPalette(
            background = Color(0xFFFCFBF7),
            surface = Color(0xFFF4F1EA),
            ink = Color(0xFF191815),
            inkMuted = Color(0xFF6B655B),
            rule = Color(0xFFE6E1D6),
            accent = accent,
            accentSoft = accent.copy(alpha = 0.09f),
        )
    }
}

/** Delicate liturgical cross drawn with crisp geometric strokes — replaces generic leaf icons. */
@Composable
fun CrossEmblem(
    color: Color,
    size: Dp = 18.dp,
    strokeWidthDp: Float = 1.6f,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.size(size)) {
        val stroke = strokeWidthDp.dp.toPx()
        val cx = this.size.width / 2f
        val topY = stroke
        val bottomY = this.size.height - stroke
        val armY = this.size.height * 0.34f
        val halfArm = this.size.width * 0.28f

        drawLine(
            color = color,
            start = Offset(cx, topY),
            end = Offset(cx, bottomY),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = color,
            start = Offset(cx - halfArm, armY),
            end = Offset(cx + halfArm, armY),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )
    }
}
