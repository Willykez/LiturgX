package com.willykez.liturgx.ui.calendar

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.EditCalendar
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.willykez.liturgx.core.AppStrings
import com.willykez.liturgx.core.LiturgicalPreface
import com.willykez.liturgx.core.LocalAppLanguage
import com.willykez.liturgx.core.RegionSettings
import com.willykez.liturgx.core.SwahiliDate
import com.willykez.liturgx.data.DayResult
import com.willykez.liturgx.data.LectionaryRepository
import com.willykez.liturgx.ui.components.DailyReadingsView
import com.willykez.liturgx.ui.components.LiturgicalPill
import com.willykez.liturgx.ui.theme.seasonAccent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneOffset
import java.time.temporal.ChronoUnit

private val PAGER_START_MONTH: YearMonth = YearMonth.of(1970, 1)
private val PAGER_END_MONTH: YearMonth = YearMonth.of(2100, 12)
private val PAGE_COUNT: Int = ChronoUnit.MONTHS.between(PAGER_START_MONTH, PAGER_END_MONTH).toInt() + 1

private fun monthForPage(page: Int): YearMonth = PAGER_START_MONTH.plusMonths(page.toLong())
private fun pageForMonth(month: YearMonth): Int =
    ChronoUnit.MONTHS.between(PAGER_START_MONTH, month).toInt().coerceIn(0, PAGE_COUNT - 1)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarScreen(
    selectedResult: DayResult,
    selectedPreface: LiturgicalPreface?,
    today: LocalDate,
    region: RegionSettings,
    repository: LectionaryRepository,
    isBibleAvailable: Boolean,
    onSelectDate: (LocalDate) -> Unit,
    onJumpToToday: () -> Unit,
    onOpenInBible: (bookId: Int, chapterNum: Int, verseNum: Int) -> Unit,
    onOpenSaint: (saintId: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val lang = LocalAppLanguage.current
    val scope = rememberCoroutineScope()
    var showPicker by remember { mutableStateOf(false) }

    val selectedDate = selectedResult.resolved.date
    val accent = seasonAccent(selectedResult.resolved.color)
    val onBg = MaterialTheme.colorScheme.onBackground
    val onBgDim = MaterialTheme.colorScheme.onSurfaceVariant

    val pagerState = rememberPagerState(
        initialPage = pageForMonth(YearMonth.from(selectedDate)),
        pageCount = { PAGE_COUNT },
    )

    val todayLiturgicalColor by produceState(initialValue = selectedResult.resolved.color, today, region) {
        value = withContext(Dispatchers.IO) {
            repository.getForDate(today, region).resolved.color
        }
    }
    val resolvedTodayAccent = seasonAccent(todayLiturgicalColor)

    LaunchedEffect(selectedDate) {
        val targetPage = pageForMonth(YearMonth.from(selectedDate))
        if (pagerState.currentPage != targetPage) {
            pagerState.animateScrollToPage(targetPage)
        }
    }

    val visibleMonth = monthForPage(pagerState.currentPage)

    fun stepMonth(delta: Long) {
        scope.launch {
            pagerState.animateScrollToPage((pagerState.currentPage + delta).toInt().coerceIn(0, PAGE_COUNT - 1))
        }
    }

    Box(modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            // Compact month header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 8.dp, top = 4.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${SwahiliDate.monthName(visibleMonth.monthValue, lang)} ${visibleMonth.year}",
                    style = MaterialTheme.typography.headlineSmall,
                    color = onBg,
                    modifier = Modifier.weight(1f),
                )
                IconButton(
                    onClick = { showPicker = true },
                    modifier = Modifier.testTag("calendar_pick_date"),
                ) {
                    Icon(Icons.Filled.EditCalendar, contentDescription = AppStrings.pickDate(lang), tint = onBgDim, modifier = Modifier.size(20.dp))
                }
                IconButton(
                    onClick = { stepMonth(-1) },
                    modifier = Modifier.testTag("calendar_prev_month"),
                ) {
                    Icon(Icons.Filled.ChevronLeft, contentDescription = AppStrings.prevMonth(lang), tint = onBg)
                }
                IconButton(
                    onClick = { stepMonth(1) },
                    modifier = Modifier.testTag("calendar_next_month"),
                ) {
                    Icon(Icons.Filled.ChevronRight, contentDescription = AppStrings.nextMonth(lang), tint = onBg)
                }
            }

            WeekdayHeaderRow(
                visibleMonth = visibleMonth,
                today = today,
                todayAccent = resolvedTodayAccent,
                onBgDim = onBgDim,
                modifier = Modifier.padding(horizontal = 12.dp),
            )
            Spacer(Modifier.height(4.dp))

            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxWidth(),
            ) { page ->
                MonthGrid(
                    month = monthForPage(page),
                    repository = repository,
                    region = region,
                    selectedDate = selectedDate,
                    today = today,
                    accent = accent,
                    onDayClick = onSelectDate,
                    modifier = Modifier.padding(horizontal = 12.dp),
                )
            }

            Spacer(Modifier.height(8.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 1.dp)

            DaySummaryHeader(selectedResult = selectedResult, accent = accent)

            DailyReadingsView(
                dayResult = selectedResult,
                isBibleAvailable = isBibleAvailable,
                preface = selectedPreface,
                showHeader = false,
                onOpenInBible = onOpenInBible,
                onOpenSaint = onOpenSaint,
                modifier = Modifier.weight(1f),
            )
        }

        AnimatedVisibility(
            visible = selectedDate != today,
            enter = fadeIn() + scaleIn(initialScale = 0.9f),
            exit = fadeOut() + scaleOut(targetScale = 0.9f),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp),
        ) {
            ExtendedFloatingActionButton(
                onClick = {
                    onJumpToToday()
                    scope.launch { pagerState.animateScrollToPage(pageForMonth(YearMonth.from(today))) }
                },
                icon = { Icon(Icons.Filled.Today, contentDescription = null, modifier = Modifier.size(18.dp)) },
                text = { Text(AppStrings.tabToday(lang)) },
                containerColor = accent,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.testTag("calendar_jump_today"),
            )
        }
    }

    if (showPicker) {
        val state = rememberDatePickerState(
            initialSelectedDateMillis = selectedDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        )
        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { millis ->
                        onSelectDate(Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate())
                    }
                    showPicker = false
                }) { Text(AppStrings.go(lang)) }
            },
            dismissButton = {
                TextButton(onClick = { showPicker = false }) { Text(AppStrings.cancel(lang)) }
            },
        ) {
            DatePicker(state = state)
        }
    }
}

@Composable
private fun DaySummaryHeader(
    selectedResult: DayResult,
    accent: androidx.compose.ui.graphics.Color,
) {
    val lang = LocalAppLanguage.current
    val resolved = selectedResult.resolved
    val d = resolved.date
    val dateHead = SwahiliDate.displayDate(d, lang)
    val title = resolved.overridingSaint?.jina ?: resolved.label
    val colorName = resolved.color.labelFor(lang)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = dateHead,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
            )
        }
        Spacer(Modifier.width(12.dp))
        LiturgicalPill(label = colorName, dotColor = accent)
    }
}
