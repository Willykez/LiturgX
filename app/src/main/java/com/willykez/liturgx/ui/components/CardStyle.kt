package com.willykez.liturgx.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.willykez.liturgx.R
import com.willykez.liturgx.core.AppLanguage
import com.willykez.liturgx.core.AppStrings
import com.willykez.liturgx.core.LiturgicalColor
import com.willykez.liturgx.core.pickCompact
import com.willykez.liturgx.ui.theme.BrandBurgundy
import com.willykez.liturgx.ui.theme.BrandBurgundyDeep
import com.willykez.liturgx.ui.theme.BrandGold
import com.willykez.liturgx.ui.theme.BrandGoldSoft
import com.willykez.liturgx.ui.theme.liturgicalColorValue

/** Luxury posting-ready visual registers for exported 4K share cards. */
enum class CardTheme {
    SANCTUARY,
    BURGUNDY,
    PAPER,
    OBSIDIAN;

    fun labelFor(lang: AppLanguage): String = when (this) {
        SANCTUARY -> pickCompact(lang, "Kioo", "Glass")
        BURGUNDY -> pickCompact(lang, "Divai", "Wine")
        PAPER -> AppStrings.cardPaper(lang)
        OBSIDIAN -> AppStrings.cardNight(lang)
    }

    @get:DrawableRes
    val backgroundRes: Int?
        get() = when (this) {
            SANCTUARY -> R.drawable.img_sanctuary_hero
            BURGUNDY -> R.drawable.img_saints_banner
            else -> null
        }

    val isDark: Boolean
        get() = this != PAPER
}

/** Export aspect ratio formats backed by true 4K / 2K+ offscreen rendering. */
enum class CardFormat(val aspectRatio: Float?) {
    EDITORIAL(null),   // Flexible print poster (2160 px wide, min 2700 px tall)
    SQUARE(1f),        // 1:1 social post (2160 × 2160 px)
    STORY(9f / 16f);   // 9:16 WhatsApp Status / IG Story (2160 × 3840 px — true 4K UHD)

    fun labelFor(lang: AppLanguage): String = when (this) {
        EDITORIAL -> AppStrings.cardFormatPrint(lang)
        SQUARE -> AppStrings.cardFormatSquare(lang)
        STORY -> AppStrings.cardFormatStory(lang)
    }

    val resolutionTag: String
        get() = when (this) {
            EDITORIAL -> "2160px Print"
            SQUARE -> "2160 × 2160"
            STORY -> "4K · 2160 × 3840"
        }
}

internal data class CardPalette(
    val background: Color,
    val backgroundEnd: Color,
    val surface: Color,
    val ink: Color,
    val inkSecondary: Color,
    val inkMuted: Color,
    val rule: Color,
    val frameOuter: Color,
    val frameInner: Color,
    val accent: Color,
    val accentSoft: Color,
    val glow: Color,
    val scrimTop: Color,
    val scrimMid: Color,
    val scrimBottom: Color,
)

internal fun cardPaletteFor(theme: CardTheme, liturgicalColor: LiturgicalColor): CardPalette {
    val season = liturgicalColorValue(liturgicalColor, darkTheme = theme.isDark)
    return when (theme) {
        CardTheme.SANCTUARY -> CardPalette(
            background = Color(0xFF28090F),
            backgroundEnd = Color(0xFF120407),
            surface = Color(0x521C060A),
            ink = Color(0xFFFFF8EE),
            inkSecondary = Color(0xFFEBD7B7),
            inkMuted = Color(0xFFD5BE9E),
            rule = BrandGoldSoft.copy(alpha = 0.34f),
            frameOuter = BrandGoldSoft.copy(alpha = 0.62f),
            frameInner = BrandGoldSoft.copy(alpha = 0.25f),
            accent = BrandGoldSoft,
            accentSoft = BrandGoldSoft.copy(alpha = 0.16f),
            glow = BrandGoldSoft.copy(alpha = 0.18f),
            scrimTop = Color(0xB821060B),
            scrimMid = Color(0xCC2C0910),
            scrimBottom = Color(0xEE140407),
        )
        CardTheme.BURGUNDY -> CardPalette(
            background = BrandBurgundy,
            backgroundEnd = Color(0xFF1F060A),
            surface = Color(0x451A0508),
            ink = Color(0xFFFFF7EB),
            inkSecondary = Color(0xFFEAD4B2),
            inkMuted = Color(0xFFCDB498),
            rule = BrandGoldSoft.copy(alpha = 0.36f),
            frameOuter = BrandGoldSoft.copy(alpha = 0.66f),
            frameInner = BrandGoldSoft.copy(alpha = 0.24f),
            accent = BrandGoldSoft,
            accentSoft = BrandGoldSoft.copy(alpha = 0.16f),
            glow = BrandGoldSoft.copy(alpha = 0.16f),
            scrimTop = BrandBurgundyDeep.copy(alpha = 0.80f),
            scrimMid = Color(0xBA32080F),
            scrimBottom = Color(0xEA180407),
        )
        CardTheme.PAPER -> CardPalette(
            background = Color(0xFFFCF7EE),
            backgroundEnd = Color(0xFFF0E4D2),
            surface = Color(0xB8F4EADB),
            ink = Color(0xFF231814),
            inkSecondary = Color(0xFF5D463D),
            inkMuted = Color(0xFF7A655A),
            rule = Color(0xFFD8C6AE),
            frameOuter = BrandGold.copy(alpha = 0.72f),
            frameInner = BrandBurgundy.copy(alpha = 0.20f),
            accent = BrandBurgundy,
            accentSoft = BrandBurgundy.copy(alpha = 0.08f),
            glow = BrandGoldSoft.copy(alpha = 0.20f),
            scrimTop = Color.Transparent,
            scrimMid = Color.Transparent,
            scrimBottom = Color.Transparent,
        )
        CardTheme.OBSIDIAN -> CardPalette(
            background = Color(0xFF171212),
            backgroundEnd = Color(0xFF0A0808),
            surface = Color(0x66221A19),
            ink = Color(0xFFF7F0E4),
            inkSecondary = Color(0xFFE3CEA9),
            inkMuted = Color(0xFFB5A48F),
            rule = season.copy(alpha = 0.30f),
            frameOuter = season.copy(alpha = 0.56f),
            frameInner = season.copy(alpha = 0.20f),
            accent = season,
            accentSoft = season.copy(alpha = 0.14f),
            glow = season.copy(alpha = 0.16f),
            scrimTop = Color.Transparent,
            scrimMid = Color.Transparent,
            scrimBottom = Color.Transparent,
        )
    }
}

/**
 * Splits a verse/passage into primary (Kiswahili) + optional secondary (English) portions so
 * bilingual share cards render clean typographic pairing (upright primary + italic secondary).
 */
fun splitPrimarySecondary(rawText: String): Pair<String, String?> {
    val trimmed = rawText.trim()
    if (trimmed.isEmpty()) return "" to null
    val lines = trimmed.lines().map { it.trim() }.filter { it.isNotEmpty() }
    if (lines.size < 2) return trimmed to null

    // Detect clean transition from Kiswahili lines into English lines when no explicit blank line separated them.
    val enIndicators = Regex("""\b(the|and|of|is|are|was|were|that|for|from|unto|lord|god|christ|shall|with|his|her|thy|you|have|not|who|all)\b""", RegexOption.IGNORE_CASE)
    val swIndicators = Regex("""\b(na|wa|ya|kwa|ni|si|au|hata|lakini|bali|kwamba|katika|yule|wale|bwana|mungu|kristo|yeye|mimi|wewe|hii|huo)\b""", RegexOption.IGNORE_CASE)

    var splitIdx = -1
    var sawSw = false
    for (i in lines.indices) {
        val enHits = enIndicators.findAll(lines[i]).count()
        val swHits = swIndicators.findAll(lines[i]).count()
        if (swHits > enHits) sawSw = true
        else if (sawSw && enHits >= 2 && enHits > swHits) {
            splitIdx = i
            break
        }
    }

    return if (splitIdx in 1 until lines.size) {
        val primary = lines.subList(0, splitIdx).joinToString("\n")
        val secondary = lines.subList(splitIdx, lines.size).joinToString("\n")
        primary to secondary
    } else {
        trimmed to null
    }
}

/** Removes redundant repeated book prefix when seasonText matches the start of citation. */
fun dedupeEyebrow(seasonText: String, citation: String): String? {
    val s = seasonText.trim()
    val c = citation.trim()
    if (s.isEmpty()) return null
    if (c.startsWith(s, ignoreCase = true) || s.equals(c, ignoreCase = true)) return null
    return s
}

/** Delicate liturgical cross drawn with crisp geometric strokes. */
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

/** Subtle illuminated-manuscript double hairline border with geometric diamond corner ticks. */
@Composable
fun OrnamentalCardFrame(
    outerColor: Color,
    innerColor: Color,
    insetDp: Dp = 12.dp,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val outerInset = insetDp.toPx()
        val innerInset = outerInset + 4.dp.toPx()
        val diamond = 3.5.dp.toPx()

        drawRect(
            color = outerColor,
            topLeft = Offset(outerInset, outerInset),
            size = androidx.compose.ui.geometry.Size(size.width - outerInset * 2, size.height - outerInset * 2),
            style = Stroke(width = 1.dp.toPx()),
        )
        drawRect(
            color = innerColor,
            topLeft = Offset(innerInset, innerInset),
            size = androidx.compose.ui.geometry.Size(size.width - innerInset * 2, size.height - innerInset * 2),
            style = Stroke(width = 0.7.dp.toPx()),
        )

        val corners = listOf(
            Offset(outerInset, outerInset),
            Offset(size.width - outerInset, outerInset),
            Offset(outerInset, size.height - outerInset),
            Offset(size.width - outerInset, size.height - outerInset),
        )
        corners.forEach { (cx, cy) ->
            val p = Path().apply {
                moveTo(cx, cy - diamond)
                lineTo(cx + diamond, cy)
                lineTo(cx, cy + diamond)
                lineTo(cx - diamond, cy)
                close()
            }
            drawPath(p, color = outerColor)
        }
    }
}
