package com.willykez.liturgx.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.willykez.liturgx.core.AppLanguage
import com.willykez.liturgx.data.bible.BilingualPassage
import com.willykez.liturgx.data.bible.BilingualVerse
import com.willykez.liturgx.ui.theme.SansFont
import com.willykez.liturgx.ui.theme.SerifFont

/**
 * Editorial bilingual Scripture view inspired by printed facing-page Roman Missals.
 * On narrow phones, renders paired stacked verses (primary Kiswahili serif + subtly indented
 * italic English beside a thin accent rule). On tablets/foldables (>= 500dp), renders clean
 * side-by-side columns.
 */
@Composable
fun BilingualPassageView(
    passage: BilingualPassage,
    activeLang: AppLanguage,
    accent: Color,
    onSelectLang: (AppLanguage) -> Unit,
    modifier: Modifier = Modifier,
) {
    val onBg = MaterialTheme.colorScheme.onSurface
    val onBgDim = MaterialTheme.colorScheme.onSurfaceVariant
    val ruleColor = MaterialTheme.colorScheme.outlineVariant

    Column(modifier = modifier.fillMaxWidth()) {
        // Subtle inline language focus pills inside the reading
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(bottom = 12.dp),
        ) {
            listOf(AppLanguage.SW, AppLanguage.EN, AppLanguage.BOTH).forEach { option ->
                val selected = activeLang == option
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            if (selected) accent.copy(alpha = 0.16f)
                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                        )
                        .clickable { onSelectLang(option) }
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = option.shortLabel,
                        fontFamily = SansFont,
                        fontSize = 10.5.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        letterSpacing = 0.6.sp,
                        color = if (selected) accent else onBgDim,
                    )
                }
            }
        }

        when (activeLang) {
            AppLanguage.SW -> Text(
                text = passage.swahiliText(),
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontFamily = SerifFont,
                    lineHeight = 24.sp,
                ),
                color = onBg,
            )
            AppLanguage.EN -> Text(
                text = passage.englishText(),
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontFamily = SerifFont,
                    lineHeight = 24.sp,
                ),
                color = onBg,
            )
            AppLanguage.BOTH -> {
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val sideBySide = maxWidth >= 500.dp
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        if (sideBySide) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(bottom = 2.dp),
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                Text(
                                    text = "KISWAHILI",
                                    fontFamily = SansFont,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp,
                                    color = accent,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    text = "ENGLISH",
                                    fontFamily = SansFont,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp,
                                    color = onBgDim,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            HorizontalDivider(color = ruleColor, thickness = 1.dp)
                        }

                        passage.verses.forEachIndexed { idx, verse ->
                            if (idx > 0 && verse.startsNewRange) {
                                HorizontalDivider(
                                    color = ruleColor.copy(alpha = 0.6f),
                                    thickness = 0.8.dp,
                                    modifier = Modifier.padding(vertical = 2.dp),
                                )
                            }
                            if (sideBySide) {
                                SideBySideVerseRow(verse, accent, onBg, onBgDim, ruleColor)
                            } else {
                                StackedVersePair(verse, accent, onBg, onBgDim)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StackedVersePair(
    verse: BilingualVerse,
    accent: Color,
    onBg: Color,
    onBgDim: Color,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
        ) {
            Text(
                text = verse.verse.toString(),
                fontFamily = SansFont,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                color = accent.copy(alpha = 0.85f),
                modifier = Modifier.width(22.dp).padding(top = 4.dp),
            )
            Text(
                text = verse.swahili,
                fontFamily = SerifFont,
                fontSize = 15.5.sp,
                lineHeight = 23.sp,
                color = onBg,
                modifier = Modifier.weight(1f),
            )
        }

        if (verse.english.isNotBlank() && verse.english != verse.swahili) {
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 22.dp)
                    .height(IntrinsicSize.Min),
            ) {
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(2.dp))
                        .background(accent.copy(alpha = 0.38f)),
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = verse.english,
                    fontFamily = SerifFont,
                    fontStyle = FontStyle.Italic,
                    fontSize = 13.8.sp,
                    lineHeight = 20.5.sp,
                    color = onBgDim,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun SideBySideVerseRow(
    verse: BilingualVerse,
    accent: Color,
    onBg: Color,
    onBgDim: Color,
    ruleColor: Color,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(modifier = Modifier.weight(1f)) {
            Text(
                text = verse.verse.toString(),
                fontFamily = SansFont,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                color = accent.copy(alpha = 0.85f),
                modifier = Modifier.width(22.dp).padding(top = 4.dp),
            )
            Text(
                text = verse.swahili,
                fontFamily = SerifFont,
                fontSize = 15.sp,
                lineHeight = 22.sp,
                color = onBg,
                modifier = Modifier.weight(1f),
            )
        }
        Box(
            modifier = Modifier
                .width(1.dp)
                .fillMaxHeight()
                .background(ruleColor.copy(alpha = 0.7f)),
        )
        Text(
            text = verse.english.ifBlank { verse.swahili },
            fontFamily = SerifFont,
            fontStyle = FontStyle.Italic,
            fontSize = 14.sp,
            lineHeight = 21.sp,
            color = onBgDim,
            modifier = Modifier.weight(1f),
        )
    }
}
