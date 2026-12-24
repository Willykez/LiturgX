package com.willykez.liturgx.ui.bible

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.outlined.Circle
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.willykez.liturgx.core.AppStrings
import com.willykez.liturgx.core.LiturgicalColor
import com.willykez.liturgx.core.LocalAppLanguage
import com.willykez.liturgx.data.bible.BibleBookInfo
import com.willykez.liturgx.data.bible.PlanDay
import com.willykez.liturgx.data.bible.ReadingPlan
import com.willykez.liturgx.data.bible.ReadingPlanStore
import com.willykez.liturgx.ui.components.MissalCard
import com.willykez.liturgx.ui.components.MissalDivider
import com.willykez.liturgx.ui.theme.SerifFont
import com.willykez.liturgx.ui.theme.seasonAccent

@Composable
fun ReadingPlansScreen(
    books: List<BibleBookInfo>,
    color: LiturgicalColor,
    onOpenPlanDay: (BibleBookInfo, Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val lang = LocalAppLanguage.current
    val context = LocalContext.current
    val planStore = remember { ReadingPlanStore(context) }
    val accent = seasonAccent(color)
    val onBg = MaterialTheme.colorScheme.onBackground
    val onBgDim = MaterialTheme.colorScheme.onSurfaceVariant

    var expandedPlanId by remember { mutableStateOf<String?>(ReadingPlanStore.CURATED_PLANS.first().id) }
    var version by remember { mutableIntStateOf(0) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Column(Modifier.padding(bottom = 4.dp)) {
                Text(
                    text = AppStrings.plansHeader(lang),
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = SerifFont),
                    color = onBg,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = AppStrings.plansSubtitle(lang),
                    style = MaterialTheme.typography.bodySmall,
                    color = onBgDim,
                )
            }
        }

        items(ReadingPlanStore.CURATED_PLANS, key = { it.id }) { plan ->
            val done = remember(plan.id, version) { planStore.completedDays(plan.id) }
            val progress = (done.size.toFloat() / plan.days.size.coerceAtLeast(1)).coerceIn(0f, 1f)
            val isExpanded = expandedPlanId == plan.id
            val isFinished = done.size >= plan.days.size

            MissalCard(
                modifier = Modifier.testTag("plan_card_${plan.id}"),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { expandedPlanId = if (isExpanded) null else plan.id }
                        .padding(16.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = plan.titleFor(lang),
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = SerifFont),
                                color = onBg,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = plan.descFor(lang),
                                style = MaterialTheme.typography.bodySmall,
                                color = onBgDim,
                            )
                        }
                        Icon(
                            imageVector = if (isExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                            contentDescription = null,
                            tint = onBgDim,
                            modifier = Modifier.size(20.dp),
                        )
                    }

                    Spacer(Modifier.height(12.dp))
                    LinearProgressIndicator(
                        progress = { progress },
                        color = accent,
                        trackColor = accent.copy(alpha = 0.14f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(50)),
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (isFinished) {
                                AppStrings.planCompleted(lang)
                            } else {
                                AppStrings.planProgress(lang, done.size, plan.days.size)
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isFinished) accent else onBgDim,
                            fontWeight = if (isFinished) FontWeight.SemiBold else FontWeight.Normal,
                        )
                        if (done.isNotEmpty()) {
                            TextButton(
                                onClick = {
                                    planStore.resetPlan(plan.id)
                                    version++
                                },
                            ) {
                                Text(AppStrings.planReset(lang), color = onBgDim)
                            }
                        }
                    }
                }

                AnimatedVisibility(visible = isExpanded) {
                    Column {
                        MissalDivider(startIndent = 0.dp)
                        plan.days.forEachIndexed { idx, day ->
                            val isDone = day.dayNumber in done
                            PlanDayRow(
                                day = day,
                                isDone = isDone,
                                accent = accent,
                                onToggleDone = {
                                    planStore.setDayCompleted(plan.id, day.dayNumber, !isDone)
                                    version++
                                },
                                onOpen = {
                                    val book = books.firstOrNull { it.id == day.bookId }
                                    if (book != null) onOpenPlanDay(book, day.chapterNum)
                                },
                            )
                            if (idx != plan.days.lastIndex) MissalDivider(startIndent = 52.dp)
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(20.dp)) }
    }
}

@Composable
private fun PlanDayRow(
    day: PlanDay,
    isDone: Boolean,
    accent: Color,
    onToggleDone: () -> Unit,
    onOpen: () -> Unit,
) {
    val lang = LocalAppLanguage.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen)
            .padding(start = 6.dp, end = 12.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(
            onClick = onToggleDone,
            modifier = Modifier.testTag("plan_day_toggle_${day.bookId}_${day.chapterNum}"),
        ) {
            Icon(
                imageVector = if (isDone) Icons.Filled.CheckCircle else Icons.Outlined.Circle,
                contentDescription = AppStrings.planDayLabel(lang, day.dayNumber),
                tint = if (isDone) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        }
        Column(Modifier.weight(1f)) {
            Text(
                text = AppStrings.planDayLabel(lang, day.dayNumber),
                style = MaterialTheme.typography.labelSmall,
                color = if (isDone) accent else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = day.noteFor(lang),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
        }
        Spacer(Modifier.width(8.dp))
        Surface(
            onClick = onOpen,
            shape = RoundedCornerShape(8.dp),
            color = accent.copy(alpha = 0.10f),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(Icons.Filled.MenuBook, contentDescription = null, tint = accent, modifier = Modifier.size(14.dp))
                Text(AppStrings.planOpenChapter(lang), style = MaterialTheme.typography.labelSmall, color = accent)
            }
        }
    }
}
