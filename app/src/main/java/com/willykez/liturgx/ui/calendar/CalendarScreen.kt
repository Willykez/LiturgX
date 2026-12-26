package com.willykez.liturgx.ui.calendar

import android.content.Context
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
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
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneOffset
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters

private val PAGER_START_MONTH: YearMonth = YearMonth.of(1970, 1)
private val PAGER_END_MONTH: YearMonth = YearMonth.of(2100, 12)
private val MONTH_PAGE_COUNT: Int =
    ChronoUnit.MONTHS.between(PAGER_START_MONTH, PAGER_END_MONTH).toInt() + 1

private val PAGER_START_WEEK: LocalDate = LocalDate.of(1970, 1, 5) // Monday
private val PAGER_END_WEEK: LocalDate = LocalDate.of(2100, 12, 27)
private val WEEK_PAGE_COUNT: Int =
    ChronoUnit.WEEKS.between(PAGER_START_WEEK, PAGER_END_WEEK).toInt() + 1

private fun monthForPage(page: Int): YearMonth = PAGER_START_MONTH.plusMonths(page.toLong())
private fun pageForMonth(month: YearMonth): Int =
    ChronoUnit.MONTHS.between(PAGER_START_MONTH, month).toInt().coerceIn(0, MONTH_PAGE_COUNT - 1)

private fun startOfWeek(date: LocalDate): LocalDate =
    date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

private fun weekStartForPage(page: Int): LocalDate = PAGER_START_WEEK.plusWeeks(page.toLong())
private fun pageForWeek(date: LocalDate): Int =
    ChronoUnit.WEEKS.between(PAGER_START_WEEK, startOfWeek(date)).toInt().coerceIn(0, WEEK_PAGE_COUNT - 1)

private const val PREF_CALENDAR = "calendar_ui_prefs"
private const val KEY_EXPANDED = "calendar_expanded"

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
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences(PREF_CALENDAR, Context.MODE_PRIVATE) }
    val scope = rememberCoroutineScope()

    var showPicker by remember { mutableStateOf(false) }
    var isExpanded by remember { mutableStateOf(prefs.getBoolean(KEY_EXPANDED, false)) }
    var accumulatedDrag by remember { mutableFloatStateOf(0f) }

    fun setExpanded(expanded: Boolean) {
        if (isExpanded == expanded) return
        isExpanded = expanded
        prefs.edit().putBoolean(KEY_EXPANDED, expanded).apply()
    }

    val selectedDate = selectedResult.resolved.date
    val accent = seasonAccent(selectedResult.resolved.color)
    val onBg = MaterialTheme.colorScheme.onBackground
    val onBgDim = MaterialTheme.colorScheme.onSurfaceVariant

    val monthPagerState = rememberPagerState(
        initialPage = pageForMonth(YearMonth.from(selectedDate)),
        pageCount = { MONTH_PAGE_COUNT },
    )
    val weekPagerState = rememberPagerState(
        initialPage = pageForWeek(selectedDate),
        pageCount = { WEEK_PAGE_COUNT },
    )

    val todayLiturgicalColor by produceState(initialValue = selectedResult.resolved.color, today, region) {
        value = withContext(Dispatchers.IO) {
            repository.getForDate(today, region).resolved.color
        }
    }
    val resolvedTodayAccent = seasonAccent(todayLiturgicalColor)

    LaunchedEffect(selectedDate) {
        val targetMonth = pageForMonth(YearMonth.from(selectedDate))
        if (monthPagerState.currentPage != targetMonth) {
            monthPagerState.animateScrollToPage(targetMonth)
        }
        val targetWeek = pageForWeek(selectedDate)
        if (weekPagerState.currentPage != targetWeek) {
            weekPagerState.animateScrollToPage(targetWeek)
        }
    }

    LaunchedEffect(isExpanded) {
        if (isExpanded) {
            val targetMonth = pageForMonth(YearMonth.from(selectedDate))
            if (monthPagerState.currentPage != targetMonth) monthPagerState.scrollToPage(targetMonth)
        } else {
            val targetWeek = pageForWeek(selectedDate)
            if (weekPagerState.currentPage != targetWeek) weekPagerState.scrollToPage(targetWeek)
        }
    }

    val visibleWeekStart = weekStartForPage(weekPagerState.currentPage)
    val visibleMonth = if (isExpanded) {
        monthForPage(monthPagerState.currentPage)
    } else {
        // Show the month containing the selected date if visible in this week, else the Thursday anchor
        if (selectedDate in visibleWeekStart..visibleWeekStart.plusDays(6)) {
            YearMonth.from(selectedDate)
        } else {
            YearMonth.from(visibleWeekStart.plusDays(3))
        }
    }
    val todayIsVisible = if (isExpanded) {
        YearMonth.from(today) == visibleMonth
    } else {
        today in visibleWeekStart..visibleWeekStart.plusDays(6)
    }

    fun stepPeriod(delta: Long) {
        scope.launch {
            if (isExpanded) {
                monthPagerState.animateScrollToPage((monthPagerState.currentPage + delta).toInt().coerceIn(0, MONTH_PAGE_COUNT - 1))
            } else {
                weekPagerState.animateScrollToPage((weekPagerState.currentPage + delta).toInt().coerceIn(0, WEEK_PAGE_COUNT - 1))
            }
        }
    }

    Column(modifier.fillMaxSize()) {
        // Samsung Calendar-style compact header with inline Today badge (no overlapping FAB!)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 6.dp, top = 2.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { setExpanded(!isExpanded) }
                    .padding(horizontal = 4.dp, vertical = 6.dp)
                    .testTag("calendar_toggle_header"),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${SwahiliDate.monthName(visibleMonth.monthValue, lang)} ${visibleMonth.year}",
                    style = MaterialTheme.typography.headlineSmall,
                    color = onBg,
                )
                Spacer(Modifier.width(4.dp))
                Icon(
                    imageVector = if (isExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = if (isExpanded) "Collapse calendar" else "Expand calendar",
                    tint = onBgDim,
                    modifier = Modifier.size(20.dp),
                )
            }

            // Numbered Today badge matching Samsung Calendar's crisp [25] top-bar icon
            if (selectedDate != today) {
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable {
                            onJumpToToday()
                            scope.launch {
                                monthPagerState.animateScrollToPage(pageForMonth(YearMonth.from(today)))
                                weekPagerState.animateScrollToPage(pageForWeek(today))
                            }
                        }
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                        .testTag("calendar_jump_today")
                        .semantics { contentDescription = AppStrings.tabToday(lang) },
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .border(1.5.dp, resolvedTodayAccent, RoundedCornerShape(6.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = today.dayOfMonth.toString(),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = resolvedTodayAccent,
                        )
                    }
                }
            }

            IconButton(
                onClick = { showPicker = true },
                modifier = Modifier.testTag("calendar_pick_date"),
            ) {
                Icon(
                    Icons.Filled.EditCalendar,
                    contentDescription = AppStrings.pickDate(lang),
                    tint = onBgDim,
                    modifier = Modifier.size(20.dp),
                )
            }
            IconButton(
                onClick = { stepPeriod(-1) },
                modifier = Modifier.testTag("calendar_prev_month"),
            ) {
                Icon(Icons.Filled.ChevronLeft, contentDescription = AppStrings.prevMonth(lang), tint = onBg)
            }
            IconButton(
                onClick = { stepPeriod(1) },
                modifier = Modifier.testTag("calendar_next_month"),
            ) {
                Icon(Icons.Filled.ChevronRight, contentDescription = AppStrings.nextMonth(lang), tint = onBg)
            }
        }

        // Collapsible Month / Week container with spring resize & drag gesture
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .animateContentSize(
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMediumLow,
                    ),
                ),
        ) {
            WeekdayHeaderRow(
                today = today,
                todayIsVisible = todayIsVisible,
                todayAccent = resolvedTodayAccent,
                onBgDim = onBgDim,
                modifier = Modifier.padding(horizontal = 12.dp),
            )
            Spacer(Modifier.height(4.dp))

            AnimatedContent(
                targetState = isExpanded,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "calendarCollapseTransition",
            ) { expanded ->
                if (expanded) {
                    HorizontalPager(
                        state = monthPagerState,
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
                } else {
                    HorizontalPager(
                        state = weekPagerState,
                        modifier = Modifier.fillMaxWidth(),
                    ) { page ->
                        val weekStart = weekStartForPage(page)
                        WeekGridRow(
                            weekStart = weekStart,
                            activeMonth = visibleMonth,
                            repository = repository,
                            region = region,
                            selectedDate = selectedDate,
                            today = today,
                            accent = accent,
                            onDayClick = onSelectDate,
                            modifier = Modifier.padding(horizontal = 12.dp),
                        )
                    }
                }
            }
        }

        // Tactile drag/tap handle bar to expand or collapse seamlessly
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .height(28.dp)
                .draggable(
                    orientation = Orientation.Vertical,
                    state = rememberDraggableState { delta ->
                        accumulatedDrag += delta
                    },
                    onDragStarted = { accumulatedDrag = 0f },
                    onDragStopped = {
                        if (accumulatedDrag > 24f) setExpanded(true)
                        else if (accumulatedDrag < -24f) setExpanded(false)
                        accumulatedDrag = 0f
                    },
                )
                .clickable { setExpanded(!isExpanded) }
                .testTag("calendar_collapse_handle")
                .semantics {
                    contentDescription = if (isExpanded) "Collapse calendar" else "Expand calendar"
                },
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .width(38.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(50))
                    .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
            )
        }

        // Compact liturgical color legend (matches mockup aesthetic cleanly)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            listOf(
                com.willykez.liturgx.core.LiturgicalColor.KIJANI,
                com.willykez.liturgx.core.LiturgicalColor.NYEUPE,
                com.willykez.liturgx.core.LiturgicalColor.ZAMBARAU,
                com.willykez.liturgx.core.LiturgicalColor.NYEKUNDU,
            ).forEach { lc ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(RoundedCornerShape(50))
                            .background(seasonAccent(lc)),
                    )
                    Text(
                        text = lc.labelFor(lang).substringBefore(" /"),
                        style = MaterialTheme.typography.labelSmall,
                        color = onBgDim,
                        maxLines = 1,
                    )
                }
            }
        }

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
    accent: Color,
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
            .padding(horizontal = 20.dp, vertical = 12.dp),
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
