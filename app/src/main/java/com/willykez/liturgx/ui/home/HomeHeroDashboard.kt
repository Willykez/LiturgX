package com.willykez.liturgx.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.willykez.liturgx.R
import com.willykez.liturgx.core.AppStrings
import com.willykez.liturgx.core.LocalAppLanguage
import com.willykez.liturgx.core.ReadingPresenter
import com.willykez.liturgx.core.SwahiliDate
import com.willykez.liturgx.data.DayResult
import com.willykez.liturgx.ui.theme.BrandBurgundy
import com.willykez.liturgx.ui.theme.BrandBurgundyDeep
import com.willykez.liturgx.ui.theme.BrandGoldSoft
import com.willykez.liturgx.ui.theme.SansFont
import com.willykez.liturgx.ui.theme.SerifFont
import com.willykez.liturgx.ui.theme.seasonAccent

/**
 * Rich stained-glass Gospel Hero Card + real 4-tile Quick-Access Strip inspired by the
 * warm burgundy, antique gold, and parchment aesthetic.
 */
@Composable
fun HomeHeroDashboard(
    todayResult: DayResult,
    onOpenTab: (route: String) -> Unit,
    onOpenSaint: (saintId: Int) -> Unit,
    onScrollToReadings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val lang = LocalAppLanguage.current
    val resolved = todayResult.resolved
    val accent = seasonAccent(resolved.color)
    val d = resolved.date
    val dateLine = "${SwahiliDate.weekdayName(d.dayOfWeek, lang)}, ${d.dayOfMonth} ${SwahiliDate.monthName(d.monthValue, lang)} ${d.year}"
    val title = resolved.overridingSaint?.jina ?: resolved.label
    val colorName = resolved.color.labelFor(lang).replaceFirstChar { it.uppercase() }
    val gospelItem = ReadingPresenter.present(todayResult.readings).firstOrNull { it.kindKey == "INJILI" }
    val eyebrow = buildString {
        append(resolved.season.labelFor(lang))
        resolved.cycleYear?.let { append(" \u00b7 ${AppStrings.yearCycleLabel(lang, it)}") }
        resolved.weekdayCycle?.let { append(" \u00b7 ${AppStrings.weekdayCycleLabel(lang, it)}") }
    }

    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_sanctuary_hero)
    } else null

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Hero Cathedral Sanctuary Card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = BrandBurgundyDeep,
            border = BorderStroke(1.dp, BrandGoldSoft.copy(alpha = 0.28f)),
            shadowElevation = 4.dp,
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                AsyncImage(
                    model = R.drawable.img_sanctuary_hero,
                    contentDescription = "Sanctuary stained glass",
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize(),
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    BrandBurgundyDeep.copy(alpha = 0.72f),
                                    BrandBurgundy.copy(alpha = 0.80f),
                                    Color(0xFF28080E).copy(alpha = 0.94f),
                                ),
                            ),
                        ),
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = eyebrow.uppercase(),
                            fontFamily = SansFont,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp,
                            color = BrandGoldSoft,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.30f),
                            border = BorderStroke(0.8.dp, BrandGoldSoft.copy(alpha = 0.45f)),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(accent),
                                )
                                Text(
                                    text = colorName,
                                    fontFamily = SansFont,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color(0xFFFAF2E5),
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    Text(
                        text = title,
                        fontFamily = SerifFont,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 26.sp,
                        lineHeight = 31.sp,
                        color = Color(0xFFFFF8EE),
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = dateLine,
                        fontFamily = SansFont,
                        fontSize = 12.5.sp,
                        color = Color(0xFFE7D8C5),
                    )

                    resolved.overridingSaint?.let { saint ->
                        Spacer(Modifier.height(10.dp))
                        Surface(
                            onClick = { onOpenSaint(saint.id) },
                            shape = RoundedCornerShape(10.dp),
                            color = Color.White.copy(alpha = 0.14f),
                            border = BorderStroke(0.8.dp, BrandGoldSoft.copy(alpha = 0.35f)),
                            modifier = Modifier.testTag("saint_rank_chip"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    Icons.Filled.Star,
                                    contentDescription = null,
                                    tint = BrandGoldSoft,
                                    modifier = Modifier.size(13.dp),
                                )
                                Text(
                                    text = "${saint.daraja} \u00b7 ${resolved.label}",
                                    fontFamily = SansFont,
                                    fontSize = 11.5.sp,
                                    color = Color(0xFFFFF8EE),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }

                    todayResult.optionalMemorial?.let { memorial ->
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = AppStrings.optionalMemorial(lang, memorial.jina),
                            fontFamily = SerifFont,
                            fontStyle = FontStyle.Italic,
                            fontSize = 12.sp,
                            color = Color(0xFFE7D8C5).copy(alpha = 0.9f),
                        )
                    }

                    if (resolved.transferredFrom != null) {
                        Spacer(Modifier.height(8.dp))
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = BrandGoldSoft.copy(alpha = 0.22f),
                            border = BorderStroke(0.7.dp, BrandGoldSoft.copy(alpha = 0.5f)),
                        ) {
                            Text(
                                text = AppStrings.transferredSolemnityBadge(lang).uppercase(),
                                fontFamily = SansFont,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp,
                                color = BrandGoldSoft,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                    }

                    val antiphonItem = ReadingPresenter.present(todayResult.readings)
                        .firstOrNull { it.kindKey == "WIMBO_WA_MWANZO" }
                    if (antiphonItem != null) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "${AppStrings.entranceAntiphon(lang)}: ${antiphonItem.citation}",
                            fontFamily = SansFont,
                            fontSize = 11.5.sp,
                            color = BrandGoldSoft.copy(alpha = 0.92f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    if (gospelItem != null) {
                        Spacer(Modifier.height(14.dp))
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color.Black.copy(alpha = 0.28f),
                            border = BorderStroke(0.8.dp, BrandGoldSoft.copy(alpha = 0.38f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = ReadingPresenter.labelFor("INJILI", lang).uppercase(),
                                        fontFamily = SansFont,
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.9.sp,
                                        color = BrandGoldSoft,
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = gospelItem.citation,
                                        fontFamily = SerifFont,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 16.sp,
                                        color = Color(0xFFFFF8EE),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Spacer(Modifier.width(10.dp))
                                Surface(
                                    onClick = onScrollToReadings,
                                    shape = RoundedCornerShape(50),
                                    color = BrandGoldSoft,
                                    modifier = Modifier.testTag("hero_read_gospel"),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Text(
                                            text = AppStrings.planOpenChapter(lang),
                                            fontFamily = SansFont,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF2B1404),
                                        )
                                        Icon(
                                            Icons.AutoMirrored.Filled.ArrowForward,
                                            contentDescription = null,
                                            tint = Color(0xFF2B1404),
                                            modifier = Modifier.size(14.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Quick-Access Navigation Grid (4 real tabs wired directly!)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            QuickTile(
                icon = Icons.Filled.CalendarMonth,
                label = AppStrings.tabCalendar(lang),
                onClick = { onOpenTab("kalenda") },
                modifier = Modifier.weight(1f).testTag("quick_tile_calendar"),
            )
            QuickTile(
                icon = Icons.Filled.AutoStories,
                label = AppStrings.tabBible(lang),
                onClick = { onOpenTab("biblia") },
                modifier = Modifier.weight(1f).testTag("quick_tile_bible"),
            )
            QuickTile(
                icon = Icons.Filled.Star,
                label = AppStrings.tabSaints(lang),
                onClick = { onOpenTab("watakatifu") },
                modifier = Modifier.weight(1f).testTag("quick_tile_saints"),
            )
            QuickTile(
                icon = Icons.Filled.MenuBook,
                label = AppStrings.tabGuide(lang),
                onClick = { onOpenTab("mwongozo") },
                modifier = Modifier.weight(1f).testTag("quick_tile_guide"),
            )
        }
    }
}

@Composable
private fun QuickTile(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
            }
            Text(
                text = label,
                fontFamily = SansFont,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
