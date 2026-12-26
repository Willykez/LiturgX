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
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.willykez.liturgx.core.AppLanguage
import com.willykez.liturgx.core.AppStrings
import com.willykez.liturgx.core.LiturgicalColor
import com.willykez.liturgx.core.LocalAppLanguage
import com.willykez.liturgx.ui.theme.SansFont
import com.willykez.liturgx.ui.theme.SerifFont

/**
 * Editorial Quiet Missal single-reading share card supporting Print (flexible),
 * Square (1:1 social post), and Story (9:16 WhatsApp Status / Instagram Story) formats.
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
    cardFormat: CardFormat = CardFormat.EDITORIAL,
    brandName: String = "LiturgX",
    language: AppLanguage = LocalAppLanguage.current,
    modifier: Modifier = Modifier,
) {
    val palette = cardPaletteFor(cardTheme, liturgicalColor)
    val shape = RoundedCornerShape(if (cardFormat == CardFormat.STORY) 22.dp else 18.dp)
    val colorName = liturgicalColor.labelFor(language).replaceFirstChar { it.uppercase() }
    val showDistinctBody = passage.isNotBlank() && passage.trim() != citation.trim()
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
        // Restrained top liturgical color rule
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
                    horizontal = if (isSquare) 22.dp else 26.dp,
                    vertical = if (isStory) 30.dp else 22.dp,
                ),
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
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Spacer(Modifier.height(if (isStory) 18.dp else 14.dp))
                HorizontalDivider(color = palette.rule, thickness = 1.dp)
            }

            // Central reading focal area
            Column(
                modifier = if (fixedRatio != null) {
                    Modifier.weight(1f).fillMaxWidth().padding(vertical = 12.dp)
                } else {
                    Modifier.fillMaxWidth().padding(top = 20.dp, bottom = 22.dp)
                },
                verticalArrangement = if (fixedRatio != null) Arrangement.Center else Arrangement.Top,
            ) {
                Text(
                    text = seasonText.uppercase(),
                    fontFamily = SansFont,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 10.sp,
                    letterSpacing = 1.2.sp,
                    color = palette.accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = dateText,
                    fontFamily = SansFont,
                    fontSize = if (isSquare) 11.sp else 12.sp,
                    color = palette.inkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                Spacer(Modifier.height(if (isStory) 28.dp else 16.dp))

                Text(
                    text = kindLabel.uppercase(),
                    fontFamily = SansFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.5.sp,
                    letterSpacing = 1.2.sp,
                    color = palette.inkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(5.dp))
                Text(
                    text = citation,
                    fontFamily = SerifFont,
                    fontWeight = FontWeight.Medium,
                    fontSize = when {
                        isStory && !showDistinctBody -> 32.sp
                        isStory -> 25.sp
                        isSquare && !showDistinctBody -> 26.sp
                        isSquare -> 20.sp
                        showDistinctBody -> 22.sp
                        else -> 28.sp
                    },
                    lineHeight = when {
                        isStory && !showDistinctBody -> 38.sp
                        isStory -> 31.sp
                        isSquare -> 26.sp
                        else -> 32.sp
                    },
                    color = palette.ink,
                )

                if (showDistinctBody) {
                    val bodyText = passage.trim()
                    val isLong = bodyText.length > 520
                    val isMedium = bodyText.length > 260
                    val editorialFontSize = when {
                        isLong -> 12.8.sp
                        isMedium -> 14.sp
                        else -> 15.8.sp
                    }
                    val editorialLineHeight = when {
                        isLong -> 18.8.sp
                        isMedium -> 21.sp
                        else -> 24.sp
                    }

                    Spacer(Modifier.height(if (isSquare) 10.dp else 14.dp))
                    Box(
                        modifier = Modifier
                            .width(28.dp)
                            .height(1.5.dp)
                            .background(palette.accent.copy(alpha = 0.7f)),
                    )
                    Spacer(Modifier.height(if (isSquare) 10.dp else 14.dp))
                    Text(
                        text = bodyText,
                        fontFamily = SerifFont,
                        fontSize = when (cardFormat) {
                            CardFormat.SQUARE -> 13.sp
                            CardFormat.STORY -> if (isLong) 14.sp else 16.sp
                            CardFormat.EDITORIAL -> editorialFontSize
                        },
                        lineHeight = when (cardFormat) {
                            CardFormat.SQUARE -> 19.sp
                            CardFormat.STORY -> if (isLong) 21.sp else 24.5.sp
                            CardFormat.EDITORIAL -> editorialLineHeight
                        },
                        color = palette.ink,
                        maxLines = when (cardFormat) {
                            CardFormat.SQUARE -> 7
                            CardFormat.STORY -> 18
                            CardFormat.EDITORIAL -> Int.MAX_VALUE
                        },
                        overflow = TextOverflow.Ellipsis,
                    )
                } else {
                    Spacer(Modifier.height(16.dp))
                    Box(
                        modifier = Modifier
                            .width(34.dp)
                            .height(1.5.dp)
                            .background(palette.accent.copy(alpha = 0.75f)),
                    )
                }

                if (!responseText.isNullOrBlank() && !isSquare) {
                    Spacer(Modifier.height(if (isStory) 22.dp else 18.dp))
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
                            fontSize = 12.sp,
                            lineHeight = 17.sp,
                            color = palette.inkMuted,
                        )
                    }
                }
            }

            // Footer
            Column {
                HorizontalDivider(color = palette.rule, thickness = 1.dp)
                Spacer(Modifier.height(12.dp))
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
