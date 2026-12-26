package com.willykez.liturgx.ui.components

import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.willykez.liturgx.core.AppLanguage
import com.willykez.liturgx.core.AppStrings
import com.willykez.liturgx.core.LiturgicalColor
import com.willykez.liturgx.core.LocalAppLanguage
import com.willykez.liturgx.ui.theme.SansFont
import com.willykez.liturgx.ui.theme.SerifFont

/**
 * Live preview mirroring [com.willykez.liturgx.data.sharing.ShareCardRenderer.renderSingleCard]
 * with sanctuary artwork, ornamental manuscript framing, warm radial glow, deduplicated book
 * eyebrows, and upright-SW / italic-EN bilingual pairing.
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
    cardTheme: CardTheme = CardTheme.SANCTUARY,
    cardFormat: CardFormat = CardFormat.STORY,
    brandName: String = "LiturgX",
    language: AppLanguage = LocalAppLanguage.current,
    modifier: Modifier = Modifier,
) {
    val palette = cardPaletteFor(cardTheme, liturgicalColor)
    val previewShape = RoundedCornerShape(6.dp)
    val colorName = liturgicalColor.labelFor(language).replaceFirstChar { it.uppercase() }
    val distinctSeason = dedupeEyebrow(seasonText, citation)
    val showDistinctBody = passage.isNotBlank() && passage.trim() != citation.trim()
    val (primaryBody, secondaryBody) = if (showDistinctBody) splitPrimarySecondary(passage) else "" to null
    val totalLen = passage.trim().length

    val fixedRatio = cardFormat.aspectRatio
    val isStory = cardFormat == CardFormat.STORY
    val isSquare = cardFormat == CardFormat.SQUARE
    val isCentered = isSquare || isStory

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
        // Full-bleed sanctuary artwork backdrop for photo-rich themes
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

        // Subtle warm sanctuary radial spotlight glow behind centerpiece text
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

        // Illuminated-manuscript double hairline border with diamond corner ticks
        OrnamentalCardFrame(
            outerColor = palette.frameOuter,
            innerColor = palette.frameInner,
            insetDp = 12.dp,
            modifier = Modifier.matchParentSize(),
        )

        // Foreground typography layout
        Column(
            modifier = Modifier
                .then(if (fixedRatio != null) Modifier.fillMaxSize() else Modifier.fillMaxWidth())
                .padding(horizontal = 30.dp, vertical = 28.dp),
            verticalArrangement = if (fixedRatio != null) Arrangement.SpaceBetween else Arrangement.Top,
        ) {
            // Masthead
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
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                HorizontalDivider(color = palette.rule, thickness = 0.8.dp)
            }

            // Centerpiece Scripture block (optically centered on Square & Story)
            Column(
                modifier = if (fixedRatio != null) {
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(vertical = 12.dp)
                } else {
                    Modifier
                        .fillMaxWidth()
                        .padding(top = 26.dp, bottom = 28.dp)
                },
                horizontalAlignment = if (isCentered) Alignment.CenterHorizontally else Alignment.Start,
                verticalArrangement = if (fixedRatio != null) Arrangement.Center else Arrangement.Top,
            ) {
                if (distinctSeason != null) {
                    Text(
                        text = distinctSeason.uppercase(),
                        fontFamily = SansFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.sp,
                        letterSpacing = 1.2.sp,
                        color = palette.accent,
                        textAlign = if (isCentered) TextAlign.Center else TextAlign.Start,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(4.dp))
                }

                Text(
                    text = dateText,
                    fontFamily = SansFont,
                    fontSize = if (isSquare) 10.sp else 11.sp,
                    color = palette.inkMuted,
                    textAlign = if (isCentered) TextAlign.Center else TextAlign.Start,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                Spacer(Modifier.height(if (isSquare) 14.dp else 22.dp))

                Text(
                    text = kindLabel.uppercase(),
                    fontFamily = SansFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.sp,
                    letterSpacing = 1.4.sp,
                    color = palette.accent,
                    textAlign = if (isCentered) TextAlign.Center else TextAlign.Start,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(6.dp))

                val citationSize = when {
                    isStory && totalLen < 180 -> 26.sp
                    isStory && totalLen < 420 -> 23.sp
                    isSquare && totalLen < 200 -> 22.sp
                    totalLen > 650 -> 19.sp
                    else -> 21.5.sp
                }
                Text(
                    text = citation,
                    fontFamily = SerifFont,
                    fontWeight = FontWeight.Medium,
                    fontSize = citationSize,
                    lineHeight = citationSize * 1.18f,
                    color = palette.ink,
                    textAlign = if (isCentered) TextAlign.Center else TextAlign.Start,
                )

                Spacer(Modifier.height(if (isSquare) 10.dp else 14.dp))
                CenterOrnamentRule(
                    color = palette.frameOuter,
                    halfWidthDp = if (isCentered) 30f else 22f,
                )
                Spacer(Modifier.height(if (isSquare) 10.dp else 14.dp))

                val bodySize = when {
                    isStory && totalLen < 160 -> 17.sp
                    isStory && totalLen < 320 -> 15.sp
                    isStory && totalLen < 620 -> 13.5.sp
                    isStory -> 12.sp
                    isSquare && totalLen < 160 -> 14.sp
                    isSquare && totalLen < 320 -> 12.5.sp
                    isSquare -> 11.sp
                    totalLen < 220 -> 15.sp
                    totalLen < 600 -> 13.5.sp
                    else -> 12.sp
                }

                if (primaryBody.isNotEmpty()) {
                    Text(
                        text = primaryBody,
                        fontFamily = SerifFont,
                        fontSize = bodySize,
                        lineHeight = bodySize * 1.38f,
                        color = palette.ink,
                        textAlign = if (isCentered) TextAlign.Center else TextAlign.Start,
                        maxLines = when (cardFormat) {
                            CardFormat.SQUARE -> if (secondaryBody != null) 5 else 8
                            CardFormat.STORY -> 16
                            CardFormat.EDITORIAL -> Int.MAX_VALUE
                        },
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                if (!secondaryBody.isNullOrBlank()) {
                    Spacer(Modifier.height(if (isSquare) 8.dp else 11.dp))
                    Box(
                        modifier = Modifier
                            .width(24.dp)
                            .height(0.8.dp)
                            .background(palette.rule),
                    )
                    Spacer(Modifier.height(if (isSquare) 8.dp else 10.dp))
                    val secSize = bodySize * 0.84f
                    Text(
                        text = secondaryBody,
                        fontFamily = SerifFont,
                        fontStyle = FontStyle.Italic,
                        fontSize = secSize,
                        lineHeight = secSize * 1.4f,
                        color = palette.inkSecondary,
                        textAlign = if (isCentered) TextAlign.Center else TextAlign.Start,
                        maxLines = when (cardFormat) {
                            CardFormat.SQUARE -> 4
                            CardFormat.STORY -> 12
                            CardFormat.EDITORIAL -> Int.MAX_VALUE
                        },
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                if (!responseText.isNullOrBlank() && !isSquare) {
                    Spacer(Modifier.height(if (isStory) 18.dp else 16.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(palette.surface)
                            .border(0.8.dp, palette.rule, RoundedCornerShape(8.dp))
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                    ) {
                        Text(
                            text = responseText.trim(),
                            fontFamily = SerifFont,
                            fontStyle = FontStyle.Italic,
                            fontSize = 11.sp,
                            lineHeight = 15.5.sp,
                            color = palette.inkSecondary,
                            textAlign = if (isCentered) TextAlign.Center else TextAlign.Start,
                            modifier = Modifier.fillMaxWidth(),
                        )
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

/** Delicate gold divider line interrupted by a centered geometric diamond. */
@Composable
private fun CenterOrnamentRule(
    color: Color,
    halfWidthDp: Float,
) {
    Canvas(
        modifier = Modifier
            .width((halfWidthDp * 2).dp)
            .height(8.dp),
    ) {
        val cy = size.height / 2f
        val cx = size.width / 2f
        val gap = 6.dp.toPx()
        val stroke = 1.dp.toPx()

        drawLine(
            color = color,
            start = Offset(0f, cy),
            end = Offset(cx - gap, cy),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = color,
            start = Offset(cx + gap, cy),
            end = Offset(size.width, cy),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )
        val d = 2.6.dp.toPx()
        val p = Path().apply {
            moveTo(cx, cy - d)
            lineTo(cx + d, cy)
            lineTo(cx, cy + d)
            lineTo(cx - d, cy)
            close()
        }
        drawPath(p, color = color)
    }
}
