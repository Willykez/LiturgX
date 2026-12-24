package com.willykez.liturgx.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
 * Editorial full-day share card — clean printed-missal sheet with Newsreader serif typography,
 * whisper-thin dividers, zero heavy shadows or clutter, and selectable Paper / Obsidian registers.
 */
@Composable
fun DailyLiturgicalCard(
    dateText: String,
    seasonText: String,
    readings: List<DayCardReading>,
    liturgicalColor: LiturgicalColor,
    cardTheme: CardTheme = CardTheme.PAPER,
    brandName: String = "LiturgX",
    language: AppLanguage = LocalAppLanguage.current,
    modifier: Modifier = Modifier,
) {
    val palette = cardPaletteFor(cardTheme, liturgicalColor)
    val shape = RoundedCornerShape(18.dp)
    val colorName = liturgicalColor.labelFor(language).replaceFirstChar { it.uppercase() }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(palette.background)
            .border(1.dp, palette.rule, shape),
    ) {
        // Restrained top liturgical color rule
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .background(palette.accent),
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 22.dp),
        ) {
            // Masthead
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
                        fontSize = 9.5.sp,
                        letterSpacing = 1.sp,
                        color = palette.accent,
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
            HorizontalDivider(color = palette.rule, thickness = 1.dp)
            Spacer(Modifier.height(20.dp))

            // Hero Day Heading
            Text(
                text = AppStrings.dailyReadingsHeading(language),
                fontFamily = SansFont,
                fontWeight = FontWeight.Bold,
                fontSize = 9.5.sp,
                letterSpacing = 1.4.sp,
                color = palette.accent,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = seasonText,
                fontFamily = SerifFont,
                fontWeight = FontWeight.Medium,
                fontSize = 24.sp,
                lineHeight = 30.sp,
                color = palette.ink,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = dateText,
                fontFamily = SansFont,
                fontSize = 12.sp,
                color = palette.inkMuted,
            )

            Spacer(Modifier.height(20.dp))

            // Unified editorial readings block
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(palette.surface.copy(alpha = 0.65f))
                    .border(1.dp, palette.rule, RoundedCornerShape(14.dp))
                    .padding(horizontal = 18.dp, vertical = 6.dp),
            ) {
                readings.forEachIndexed { index, reading ->
                    DailyCardReadingRow(reading = reading, palette = palette)
                    if (index != readings.lastIndex) {
                        HorizontalDivider(color = palette.rule, thickness = 1.dp)
                    }
                }
            }

            Spacer(Modifier.height(20.dp))
            HorizontalDivider(color = palette.rule, thickness = 1.dp)
            Spacer(Modifier.height(12.dp))

            // Footer
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = AppStrings.dailyReadingsFooter(language),
                    fontFamily = SansFont,
                    fontSize = 10.sp,
                    color = palette.inkMuted,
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

@Composable
private fun DailyCardReadingRow(
    reading: DayCardReading,
    palette: CardPalette,
) {
    val isGospel = reading.kindLabel.contains("Injili", ignoreCase = true) ||
        reading.kindLabel.contains("Gospel", ignoreCase = true)
    val showBody = reading.passageText.isNotBlank() &&
        reading.passageText.trim() != reading.citation.trim()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 13.dp),
    ) {
        if (isGospel) {
            Box(
                modifier = Modifier
                    .padding(top = 2.dp, end = 10.dp)
                    .width(2.5.dp)
                    .height(if (showBody) 44.dp else 34.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(palette.accent),
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = reading.kindLabel.uppercase(),
                    fontFamily = SansFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.5.sp,
                    letterSpacing = 1.1.sp,
                    color = if (isGospel) palette.accent else palette.inkMuted,
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(Modifier.height(3.dp))
            Text(
                text = reading.citation,
                fontFamily = SerifFont,
                fontWeight = FontWeight.Medium,
                fontSize = if (isGospel) 18.sp else 16.5.sp,
                lineHeight = 23.sp,
                color = palette.ink,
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
            reading.responseText?.trim()?.takeIf { it.isNotEmpty() }?.let { response ->
                Spacer(Modifier.height(5.dp))
                Text(
                    text = response.lineSequence().firstOrNull().orEmpty(),
                    fontFamily = SerifFont,
                    fontStyle = FontStyle.Italic,
                    fontSize = 11.sp,
                    color = palette.inkMuted,
                )
            }
        }
    }
}