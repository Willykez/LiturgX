package com.willykez.liturgx.ui.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.willykez.liturgx.core.LiturgicalColor
import com.willykez.liturgx.core.LocalAppLanguage
import com.willykez.liturgx.core.RegionSettings
import com.willykez.liturgx.core.SwahiliDate
import com.willykez.liturgx.data.LectionaryRepository
import com.willykez.liturgx.ui.theme.seasonAccent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.ceil

private val WEEKDAYS = listOf(
    DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY,
    DayOfWeek.FRIDAY, DayOfWeek.SATURDAY, DayOfWeek.SUNDAY,
)

@Composable
fun WeekdayHeaderRow(
    today: LocalDate,
    todayIsVisible: Boolean,
    todayAccent: Color,
    onBgDim: Color,
    modifier: Modifier = Modifier,
) {
    val lang = LocalAppLanguage.current
    val sundayTint = MaterialTheme.colorScheme.error.copy(alpha = 0.78f)
    Row(modifier.fillMaxWidth()) {
        WEEKDAYS.forEach { dow ->
            val isTodayColumn = todayIsVisible && dow == today.dayOfWeek
            val color = when {
                isTodayColumn -> todayAccent
                dow == DayOfWeek.SUNDAY -> sundayTint
                else -> onBgDim
            }
            Text(
                text = SwahiliDate.shortWeekday(dow, lang),
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = if (isTodayColumn) FontWeight.Bold else FontWeight.Medium,
                ),
                color = color,
            )
        }
    }
}

/**
 * Full month grid showing only the actual week rows needed for [month] (5 or 6), avoiding
 * trailing blank space when the month finishes on row 5.
 */
@Composable
fun MonthGrid(
    month: YearMonth,
    repository: LectionaryRepository,
    region: RegionSettings,
    selectedDate: LocalDate,
    today: LocalDate,
    accent: Color,
    onDayClick: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    val onBg = MaterialTheme.colorScheme.onBackground
    val dayColors by produceState(initialValue = emptyMap<Int, LiturgicalColor>(), month, region) {
        value = withContext(Dispatchers.IO) {
            (1..month.lengthOfMonth()).associateWith { day ->
                repository.getForDate(month.atDay(day), region).resolved.color
            }
        }
    }

    val firstDayColumn = month.atDay(1).dayOfWeek.value - 1
    val daysInMonth = month.lengthOfMonth()
    val weekRows = ceil((firstDayColumn + daysInMonth) / 7f).toInt().coerceIn(4, 6)

    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        for (week in 0 until weekRows) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                for (column in 0 until 7) {
                    val dayOfMonth = week * 7 + column - firstDayColumn + 1
                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        if (dayOfMonth in 1..daysInMonth) {
                            val date = month.atDay(dayOfMonth)
                            DayCell(
                                day = dayOfMonth,
                                isSelected = date == selectedDate,
                                isToday = date == today,
                                isSunday = date.dayOfWeek == DayOfWeek.SUNDAY,
                                isMuted = false,
                                dotColor = dayColors[dayOfMonth]?.let { seasonAccent(it) },
                                selectionAccent = accent,
                                onBg = onBg,
                                onClick = { onDayClick(date) },
                            )
                        } else {
                            val adjacentDate = month.atDay(1).plusDays((dayOfMonth - 1).toLong())
                            DayCell(
                                day = adjacentDate.dayOfMonth,
                                isSelected = false,
                                isToday = adjacentDate == today,
                                isSunday = adjacentDate.dayOfWeek == DayOfWeek.SUNDAY,
                                isMuted = true,
                                dotColor = null,
                                selectionAccent = accent,
                                onBg = onBg,
                                onClick = { onDayClick(adjacentDate) },
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Single 7-day Monday..Sunday strip used in the collapsed Samsung Calendar-style view.
 */
@Composable
fun WeekGridRow(
    weekStart: LocalDate,
    activeMonth: YearMonth,
    repository: LectionaryRepository,
    region: RegionSettings,
    selectedDate: LocalDate,
    today: LocalDate,
    accent: Color,
    onDayClick: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    val onBg = MaterialTheme.colorScheme.onBackground
    val dayColors by produceState(initialValue = emptyMap<LocalDate, LiturgicalColor>(), weekStart, region) {
        value = withContext(Dispatchers.IO) {
            (0..6).associate { offset ->
                val date = weekStart.plusDays(offset.toLong())
                date to repository.getForDate(date, region).resolved.color
            }
        }
    }

    Row(
        modifier = modifier.fillMaxWidth().padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        for (offset in 0..6) {
            val date = weekStart.plusDays(offset.toLong())
            val isOutsideMonth = YearMonth.from(date) != activeMonth
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                DayCell(
                    day = date.dayOfMonth,
                    isSelected = date == selectedDate,
                    isToday = date == today,
                    isSunday = date.dayOfWeek == DayOfWeek.SUNDAY,
                    isMuted = isOutsideMonth && date != selectedDate,
                    dotColor = dayColors[date]?.let { seasonAccent(it) },
                    selectionAccent = accent,
                    onBg = onBg,
                    onClick = { onDayClick(date) },
                )
            }
        }
    }
}

@Composable
private fun DayCell(
    day: Int,
    isSelected: Boolean,
    isToday: Boolean,
    isSunday: Boolean,
    isMuted: Boolean,
    dotColor: Color?,
    selectionAccent: Color,
    onBg: Color,
    onClick: () -> Unit,
) {
    val onPrimary = MaterialTheme.colorScheme.onPrimary
    val sundayTint = MaterialTheme.colorScheme.error.copy(alpha = if (isMuted) 0.34f else 0.80f)
    val ringColor = dotColor ?: selectionAccent

    Column(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(46.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .then(
                    when {
                        isSelected -> Modifier.background(selectionAccent)
                        isToday -> Modifier.border(1.5.dp, ringColor, CircleShape)
                        else -> Modifier
                    }
                ),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = day.toString(),
                color = when {
                    isSelected -> onPrimary
                    isToday -> ringColor
                    isSunday -> sundayTint
                    isMuted -> onBg.copy(alpha = 0.32f)
                    else -> onBg
                },
                fontWeight = if (isSelected || isToday) FontWeight.SemiBold else FontWeight.Normal,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        Spacer(Modifier.height(2.dp))
        Box(
            modifier = Modifier
                .size(4.5.dp)
                .clip(CircleShape)
                .background(
                    when {
                        isSelected -> selectionAccent.copy(alpha = 0.65f)
                        isMuted -> Color.Transparent
                        else -> dotColor ?: Color.Transparent
                    }
                ),
        )
    }
}
