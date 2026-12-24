package com.willykez.liturgx.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.willykez.liturgx.core.AppLanguage
import com.willykez.liturgx.core.AppStrings
import com.willykez.liturgx.core.LiturgicalColor
import com.willykez.liturgx.core.LocalAppLanguage
import com.willykez.liturgx.data.sharing.DayCardReading
import com.willykez.liturgx.ui.theme.SansFont
import com.willykez.liturgx.ui.theme.SerifFont

/**
 * Editorial full-day share card supporting Print (flexible), Square (1:1), and Story (9:16) formats.
 */
@Composable
fun DailyLiturgicalCard(
    dateText: String,
    seasonText: String,
    readings: List<DayCardReading>,
    liturgicalColor: LiturgicalColor,
    cardTheme: CardTheme = CardTheme.PAPER,
    cardFormat: CardFormat = CardFormat.EDITORIAL,
    brandName: String = "LiturgX",
    language: AppLanguage = LocalAppLanguage.current,
    modifier: Modifier = Modifier,
) {
    val palette = cardPaletteFor(cardTheme, liturgicalColor)
    val shape = RoundedCornerShape(if (cardFormat == CardFormat.STORY) 22.dp else 18.dp)
    val colorName = liturgicalColor.labelFor(language).replaceFirstChar { it.uppercase() }
    val fixedRatio = cardFormat.aspectRatio
    val isStory = cardFormat == CardFormat.STORY
    val isSquare = cardFormat == CardFormat.SQUARE

    val frameModifier = if (fixedRatio != null) {
        modifier
            .fillMaxWidth()
            .aspectRatio(fixedRatio)
    } else {
        modifier.fillMaxWidth()
    }

    Column(
        modifier = frameModifier
            .clip(shape)
            .background(palette.background)
            .border(1.dp, palette.rule, shape),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (isStory) 6.dp else 4.dp)
                .background(palette.accent),
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (fixedRatio != null) Modifier.weight(1f) else Modifier)
                .padding(
                    horizontal = if (isSquare) 20.dp else 24.dp,
                    vertical = if (isStory) 26.dp else 20.dp,
                ),
            verticalArrangement = if (fixedRatio != null) Arrangement.SpaceBetween else Arrangement.Top,
        ) {
            // Masthead + Heading
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CrossEmblem(color = palette.accent, size = 16.dp, strokeWidthDp = 1.6f)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = brandName,
                            fontFamily = SerifFont,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp,
                            color = palette.ink,
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(palette.accent),
                        )
                        Text(
                            text = colorName.uppercase(),
                            fontFamily = SansFont,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 9.sp,
                            letterSpacing = 1.sp,
                            color = palette.accent,
                            maxLines = 1,
                        )
                    }
                }

                Spacer(Modifier.height(if (isStory) 16.dp else 12.dp))
                HorizontalDivider(color = palette.rule, thickness = 1.dp)
                Spacer(Modifier.height(if (isStory) 20.dp else 14.dp))

                Text(
                    text = AppStrings.dailyReadingsHeading(language),
                    fontFamily = SansFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.5.sp,
                    letterSpacing = 1.4.sp,
                    color = palette.accent,
                )
                Spacer(Modifier.height(5.dp))
                Text(
                    text = seasonText,
                    fontFamily = SerifFont,
                    fontWeight = FontWeight.Medium,
                    fontSize = if (isSquare) 18.sp else if (isStory) 24.sp else 23.sp,
                    lineHeight = if (isSquare) 23.sp else 29.sp,
                    color = palette.ink,
                    maxLines = if (isSquare) 2 else 3,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = dateText,
                    fontFamily = SansFont,
                    fontSize = if (isSquare) 11.sp else 12.sp,
                    color = palette.inkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            // Unified editorial readings block
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = if (fixedRatio != null) 10.dp else 18.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(palette.surface.copy(alpha = 0.65f))
                    .border(1.dp, palette.rule, RoundedCornerShape(14.dp))
                    .padding(horizontal = if (isSquare) 14.dp else 18.dp, vertical = if (isSquare) 4.dp else 6.dp),
            ) {
                readings.forEachIndexed { index, reading ->
                    DailyCardReadingRow(
                        reading = reading,
                        palette = palette,
                        compact = isSquare,
                        hidePassage = fixedRatio != null,
                    )
                    if (index != readings.lastIndex) {
                        HorizontalDivider(color = palette.rule, thickness = 1.dp)
                    }
                }
            }

            // Footer
            Column {
                HorizontalDivider(color = palette.rule, thickness = 1.dp)
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = AppStrings.dailyReadingsFooter(language),
                        fontFamily = SansFont,
                        fontSize = 9.5.sp,
                        color = palette.inkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = AppStrings.motto(language),
                        fontFamily = SansFont,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 8.5.sp,
                        letterSpacing = 1.sp,
                        color = palette.inkMuted,
                    )
                }
            }
        }
    }
}

@Composable
private fun DailyCardReadingRow(
    reading: DayCardReading,
    palette: CardPalette,
    compact: Boolean,
    hidePassage: Boolean,
) {
    val isGospel = reading.kindLabel.contains("Injili", ignoreCase = true) ||
        reading.kindLabel.contains("Gospel", ignoreCase = true)
    val showBody = !hidePassage && reading.passageText.isNotBlank() &&
        reading.passageText.trim() != reading.citation.trim()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = if (compact) 7.dp else 12.dp),
    ) {
        if (isGospel) {
            Box(
                modifier = Modifier
                    .padding(top = 2.dp, end = 10.dp)
                    .width(2.5.dp)
                    .height(if (showBody) 42.dp else if (compact) 28.dp else 34.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(palette.accent),
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = reading.kindLabel.uppercase(),
                fontFamily = SansFont,
                fontWeight = FontWeight.Bold,
                fontSize = if (compact) 8.5.sp else 9.5.sp,
                letterSpacing = 1.1.sp,
                color = if (isGospel) palette.accent else palette.inkMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = reading.citation,
                fontFamily = SerifFont,
                fontWeight = FontWeight.Medium,
                fontSize = when {
                    compact -> 14.sp
                    isGospel -> 18.sp
                    else -> 16.5.sp
                },
                lineHeight = if (compact) 18.sp else 23.sp,
                color = palette.ink,
                maxLines = if (compact) 1 else 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (showBody) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = reading.passageText.trim(),
                    fontFamily = SerifFont,
                    fontSize = 14.sp,
                    lineHeight = 21.sp,
                    color = palette.ink,
                )
            }
            if (!compact) {
                reading.responseText?.trim()?.takeIf { it.isNotEmpty() }?.let { response ->
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = response.lineSequence().firstOrNull().orEmpty(),
                        fontFamily = SerifFont,
                        fontStyle = FontStyle.Italic,
                        fontSize = 11.sp,
                        color = palette.inkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}