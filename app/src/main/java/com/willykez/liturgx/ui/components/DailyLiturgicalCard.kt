package com.willykez.liturgx.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.willykez.liturgx.core.AppLanguage
import com.willykez.liturgx.core.AppStrings
import com.willykez.liturgx.core.LiturgicalColor
import com.willykez.liturgx.core.LocalAppLanguage
import com.willykez.liturgx.data.sharing.DayCardReading
import com.willykez.liturgx.ui.theme.SansFont
import com.willykez.liturgx.ui.theme.SerifFont

/**
 * Live preview mirroring [com.willykez.liturgx.data.sharing.ShareCardRenderer.renderDailyCard]
 * with sanctuary artwork, ornamental manuscript framing, warm radial glow, and Gospel accent bar.
 */
@Composable
fun DailyLiturgicalCard(
    dateText: String,
    seasonText: String,
    readings: List<DayCardReading>,
    liturgicalColor: LiturgicalColor,
    cardTheme: CardTheme = CardTheme.SANCTUARY,
    cardFormat: CardFormat = CardFormat.STORY,
    brandName: String = "LiturgX",
    language: AppLanguage = LocalAppLanguage.current,
    modifier: Modifier = Modifier,
) {
    val palette = cardPaletteFor(cardTheme, liturgicalColor)
    val previewShape = RoundedCornerShape(6.dp)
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

    Box(
        modifier = frameModifier
            .clip(previewShape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(palette.background, palette.backgroundEnd),
                ),
            ),
    ) {
        val bgRes = cardTheme.backgroundRes
        if (bgRes != null) {
            val isPreview = LocalInspectionMode.current
            AsyncImage(
                model = bgRes,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                placeholder = if (isPreview) painterResource(bgRes) else null,
                error = if (isPreview) painterResource(bgRes) else null,
                modifier = Modifier.matchParentSize(),
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            0f to palette.scrimTop,
                            0.50f to palette.scrimMid,
                            1f to palette.scrimBottom,
                        ),
                    ),
            )
        }

        Box(
            modifier = Modifier
                .matchParentSize()
                .drawBehind {
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(palette.glow, Color.Transparent),
                            center = Offset(size.width * 0.5f, size.height * 0.44f),
                            radius = size.width * 0.62f,
                        ),
                    )
                },
        )

        OrnamentalCardFrame(
            outerColor = palette.frameOuter,
            innerColor = palette.frameInner,
            insetDp = 12.dp,
            modifier = Modifier.matchParentSize(),
        )

        Column(
            modifier = Modifier
                .then(if (fixedRatio != null) Modifier.fillMaxSize() else Modifier.fillMaxWidth())
                .padding(horizontal = if (isSquare) 24.dp else 28.dp, vertical = if (isStory) 28.dp else 26.dp),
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
                        CrossEmblem(color = palette.accent, size = 15.dp, strokeWidthDp = 1.6f)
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
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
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
                            fontSize = 8.5.sp,
                            letterSpacing = 1.sp,
                            color = palette.accent,
                            maxLines = 1,
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))
                HorizontalDivider(color = palette.rule, thickness = 0.8.dp)
                Spacer(Modifier.height(if (isStory) 18.dp else 14.dp))

                Text(
                    text = AppStrings.dailyReadingsHeading(language),
                    fontFamily = SansFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.sp,
                    letterSpacing = 1.4.sp,
                    color = palette.accent,
                )
                Spacer(Modifier.height(5.dp))
                Text(
                    text = seasonText,
                    fontFamily = SerifFont,
                    fontWeight = FontWeight.Medium,
                    fontSize = if (isSquare) 16.5.sp else 21.sp,
                    lineHeight = if (isSquare) 21.sp else 26.sp,
                    color = palette.ink,
                    maxLines = if (isSquare) 2 else 3,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = dateText,
                    fontFamily = SansFont,
                    fontSize = if (isSquare) 10.sp else 11.sp,
                    color = palette.inkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            // Framed translucent readings panel
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = if (fixedRatio != null) 10.dp else 16.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(palette.surface)
                    .border(0.8.dp, palette.rule, RoundedCornerShape(10.dp))
                    .padding(horizontal = if (isSquare) 12.dp else 16.dp, vertical = if (isSquare) 4.dp else 6.dp),
            ) {
                readings.forEachIndexed { index, reading ->
                    DailyCardReadingRow(
                        reading = reading,
                        palette = palette,
                        compact = isSquare,
                        hidePassage = fixedRatio != null,
                    )
                    if (index != readings.lastIndex) {
                        HorizontalDivider(color = palette.rule, thickness = 0.8.dp)
                    }
                }
            }

            // Footer
            Column {
                HorizontalDivider(color = palette.rule, thickness = 0.8.dp)
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = AppStrings.dailyReadingsFooter(language),
                        fontFamily = SansFont,
                        fontSize = 8.5.sp,
                        color = palette.inkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = AppStrings.motto(language),
                        fontFamily = SansFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 8.sp,
                        letterSpacing = 1.sp,
                        color = palette.accent,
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
            .padding(vertical = if (compact) 6.dp else 10.dp),
    ) {
        if (isGospel) {
            Box(
                modifier = Modifier
                    .padding(top = 2.dp, end = 9.dp)
                    .width(2.5.dp)
                    .height(if (showBody) 40.dp else if (compact) 26.dp else 32.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(palette.accent),
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = reading.kindLabel.uppercase(),
                fontFamily = SansFont,
                fontWeight = FontWeight.Bold,
                fontSize = if (compact) 8.sp else 9.sp,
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
                    compact -> 13.sp
                    isGospel -> 16.5.sp
                    else -> 15.sp
                },
                lineHeight = if (compact) 17.sp else 21.sp,
                color = palette.ink,
                maxLines = if (compact) 1 else 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (showBody) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = reading.passageText.trim(),
                    fontFamily = SerifFont,
                    fontSize = 12.5.sp,
                    lineHeight = 18.5.sp,
                    color = palette.inkSecondary,
                )
            }
            if (!compact) {
                reading.responseText?.trim()?.takeIf { it.isNotEmpty() }?.let { response ->
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = response.lineSequence().firstOrNull().orEmpty(),
                        fontFamily = SerifFont,
                        fontStyle = FontStyle.Italic,
                        fontSize = 10.5.sp,
                        color = palette.inkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}