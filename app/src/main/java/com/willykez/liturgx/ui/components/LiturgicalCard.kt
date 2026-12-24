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
import com.willykez.liturgx.ui.theme.SansFont
import com.willykez.liturgx.ui.theme.SerifFont

/**
 * Editorial Quiet Missal single-reading share card — crisp typography, generous margins,
 * whisper-thin hairline frame, subtle cross emblem, and optional Ivory Paper / Obsidian registers.
 */
@Composable
fun LiturgicalCard(
    dateText: String,
    seasonText: String,
    kindLabel: String,
    citation: String,
    passage: String,
    responseText: String? = null,
    liturgicalColor: LiturgicalColor,
    cardTheme: CardTheme = CardTheme.PAPER,
    brandName: String = "LiturgX",
    language: AppLanguage = LocalAppLanguage.current,
    modifier: Modifier = Modifier,
) {
    val palette = cardPaletteFor(cardTheme, liturgicalColor)
    val shape = RoundedCornerShape(18.dp)
    val colorName = liturgicalColor.labelFor(language).replaceFirstChar { it.uppercase() }
    val showDistinctBody = passage.isNotBlank() && passage.trim() != citation.trim()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(palette.background)
            .border(1.dp, palette.rule, shape),
    ) {
        // Restrained top liturgical rule
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .background(palette.accent),
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 26.dp, vertical = 24.dp),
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

            Spacer(Modifier.height(18.dp))
            HorizontalDivider(color = palette.rule, thickness = 1.dp)
            Spacer(Modifier.height(22.dp))

            // Season & Date
            Text(
                text = seasonText.uppercase(),
                fontFamily = SansFont,
                fontWeight = FontWeight.SemiBold,
                fontSize = 10.sp,
                letterSpacing = 1.2.sp,
                color = palette.accent,
            )
            Spacer(Modifier.height(5.dp))
            Text(
                text = dateText,
                fontFamily = SansFont,
                fontWeight = FontWeight.Normal,
                fontSize = 12.sp,
                color = palette.inkMuted,
            )

            Spacer(Modifier.height(24.dp))

            // Reading Label & Citation
            Text(
                text = kindLabel.uppercase(),
                fontFamily = SansFont,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                letterSpacing = 1.3.sp,
                color = palette.inkMuted,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = citation,
                fontFamily = SerifFont,
                fontWeight = FontWeight.Medium,
                fontSize = if (showDistinctBody) 22.sp else 28.sp,
                lineHeight = if (showDistinctBody) 28.sp else 34.sp,
                color = palette.ink,
            )

            if (showDistinctBody) {
                Spacer(Modifier.height(16.dp))
                Box(
                    modifier = Modifier
                        .width(28.dp)
                        .height(1.5.dp)
                        .background(palette.accent.copy(alpha = 0.7f)),
                )
                Spacer(Modifier.height(16.dp))
                Text(
                    text = passage.trim(),
                    fontFamily = SerifFont,
                    fontWeight = FontWeight.Normal,
                    fontSize = 16.sp,
                    lineHeight = 25.sp,
                    color = palette.ink,
                )
            } else {
                Spacer(Modifier.height(18.dp))
                Box(
                    modifier = Modifier
                        .width(34.dp)
                        .height(1.5.dp)
                        .background(palette.accent.copy(alpha = 0.75f)),
                )
            }

            if (!responseText.isNullOrBlank()) {
                Spacer(Modifier.height(20.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(palette.surface)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                ) {
                    Text(
                        text = responseText.trim(),
                        fontFamily = SerifFont,
                        fontStyle = FontStyle.Italic,
                        fontSize = 12.5.sp,
                        lineHeight = 18.sp,
                        color = palette.inkMuted,
                    )
                }
            }

            Spacer(Modifier.height(24.dp))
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
