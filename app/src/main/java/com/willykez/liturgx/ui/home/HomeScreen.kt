package com.willykez.liturgx.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.willykez.liturgx.core.AppStrings
import com.willykez.liturgx.core.LiturgicalPreface
import com.willykez.liturgx.core.LocalAppLanguage
import com.willykez.liturgx.core.UpcomingEvent
import com.willykez.liturgx.data.DayResult
import com.willykez.liturgx.ui.components.DailyReadingsView
import com.willykez.liturgx.ui.components.LiturgicalDot
import com.willykez.liturgx.ui.components.MissalCard
import com.willykez.liturgx.ui.components.MissalDivider
import com.willykez.liturgx.ui.components.MissalRow
import com.willykez.liturgx.ui.components.MissalSectionHeader
import com.willykez.liturgx.ui.theme.seasonAccent
import kotlinx.coroutines.launch
import java.time.LocalDate

@Composable
fun HomeScreen(
    todayResult: DayResult,
    todayPreface: LiturgicalPreface?,
    upcomingHolidays: List<UpcomingEvent>,
    upcomingSaints: List<UpcomingEvent>,
    isCompleted: Boolean,
    isBibleAvailable: Boolean,
    onToggleCompleted: () -> Unit,
    onOpenDate: (LocalDate) -> Unit,
    onOpenInBible: (bookId: Int, chapterNum: Int, verseNum: Int) -> Unit,
    onOpenSaint: (saintId: Int) -> Unit,
    onOpenTab: (route: String) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val lang = LocalAppLanguage.current
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    DailyReadingsView(
        dayResult = todayResult,
        isBibleAvailable = isBibleAvailable,
        preface = todayPreface,
        showHeader = false,
        isCompleted = isCompleted,
        onToggleCompleted = onToggleCompleted,
        listState = listState,
        extraHeaderContent = {
            HomeHeroDashboard(
                todayResult = todayResult,
                onOpenTab = onOpenTab,
                onOpenSaint = onOpenSaint,
                onScrollToReadings = {
                    scope.launch { listState.animateScrollToItem(1) }
                },
            )
        },
        extraFooterContent = {
            Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
                if (upcomingHolidays.isNotEmpty()) {
                    Column {
                        MissalSectionHeader(title = AppStrings.upcomingFeasts(lang))
                        MissalCard {
                            upcomingHolidays.forEachIndexed { index, event ->
                                MissalRow(
                                    title = event.title,
                                    subtitle = event.subtitle,
                                    leading = { LiturgicalDot(color = seasonAccent(event.color), size = 9.dp) },
                                    showChevron = true,
                                    onClick = { onOpenDate(event.date) },
                                )
                                if (index != upcomingHolidays.lastIndex) MissalDivider(startIndent = 39.dp)
                            }
                        }
                    }
                }
                if (upcomingSaints.isNotEmpty()) {
                    Column {
                        MissalSectionHeader(title = AppStrings.upcomingSaints(lang))
                        MissalCard {
                            upcomingSaints.forEachIndexed { index, event ->
                                MissalRow(
                                    title = event.title,
                                    subtitle = event.subtitle,
                                    leading = { LiturgicalDot(color = seasonAccent(event.color), size = 9.dp) },
                                    showChevron = true,
                                    onClick = {
                                        if (event.saintId != null) onOpenSaint(event.saintId)
                                        else onOpenDate(event.date)
                                    },
                                )
                                if (index != upcomingSaints.lastIndex) MissalDivider(startIndent = 39.dp)
                            }
                        }
                    }
                }
            }
        },
        onOpenInBible = onOpenInBible,
        onOpenSaint = onOpenSaint,
        modifier = modifier,
    )
}
