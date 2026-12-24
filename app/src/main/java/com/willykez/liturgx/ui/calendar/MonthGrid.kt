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
import com.willykez.liturgx.core.RegionSettings
import com.willykez.liturgx.data.LectionaryRepository
import com.willykez.liturgx.ui.theme.seasonAccent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

private const val WEEK_ROWS = 6

private val WEEKDAYS = listOf(
    DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY,
    DayOfWeek.FRIDAY, DayOfWeek.SATURDAY, DayOfWeek.SUNDAY,
)

@Composable
fun WeekdayHeaderRow(
    visibleMonth: YearMonth,
    today: LocalDate,
    todayAccent: Color,
    onBgDim: Color,
    modifier: Modifier = Modifier,
) {
    val lang = com.willykez.liturgx.core.LocalAppLanguage.current
    val todayIsInThisMonth = YearMonth.from(today) == visibleMonth
    Row(modifier.fillMaxWidth()) {
        WEEKDAYS.forEach { dow ->
            val isTodayColumn = todayIsInThisMonth && dow == today.dayOfWeek
            Text(
                text = com.willykez.liturgx.core.SwahiliDate.shortWeekday(dow, lang),
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.labelSmall,
                color = if (isTodayColumn) todayAccent else onBgDim,
            )
        }
    }
}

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

    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        for (week in 0 until WEEK_ROWS) {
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
                                dotColor = dayColors[dayOfMonth]?.let { seasonAccent(it) },
                                selectionAccent = accent,
                                onBg = onBg,
                                onClick = { onDayClick(date) },
                            )
                        } else {
                            Spacer(Modifier.size(48.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DayCell(
    day: Int,
    isSelected: Boolean,
    isToday: Boolean,
    dotColor: Color?,
    selectionAccent: Color,
    onBg: Color,
    onClick: () -> Unit,
) {
    val onPrimary = MaterialTheme.colorScheme.onPrimary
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
                    else -> onBg
                },
                fontWeight = if (isSelected || isToday) FontWeight.SemiBold else FontWeight.Normal,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        Spacer(Modifier.height(2.dp))
        Box(
            modifier = Modifier
                .size(4.dp)
                .clip(CircleShape)
                .background(if (isSelected) Color.Transparent else (dotColor ?: Color.Transparent)),
        )
    }
}
