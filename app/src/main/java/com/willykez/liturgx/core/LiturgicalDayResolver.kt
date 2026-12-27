package com.willykez.liturgx.core

import java.time.LocalDate

object LiturgicalDayResolver {

    /** Pure seasonal resolution — no saint/solemnity override applied yet (APP_LOGIC.md §2 steps 1-4). */
    fun resolveSeasonal(date: LocalDate, region: RegionSettings): ResolvedDay {
        val season = SeasonResolver.detect(date, region)
        val liturgicalYear = CycleResolver.liturgicalYearFor(date)
        val sundayCycle = CycleResolver.sundayCycle(liturgicalYear)
        val weekdayCycle = CycleResolver.weekdayCycle(date.year)
        val spot = PeriodResolver.resolve(date, season, region, sundayCycle, weekdayCycle)

        return ResolvedDay(
            date = date,
            season = season,
            periodKey = spot.periodKey,
            label = spot.label,
            cycleYear = sundayCycle,
            weekdayCycle = weekdayCycle,
            entryKeys = spot.entryKeys,
            dayFilter = spot.dayFilter,
            color = spot.color,
            sourceSeason = spot.sourceSeason ?: season,
        )
    }

    /** True if regular saint memorials/feasts (kalenda_ya_watakatifu) must be skipped outright:
     *  Advent Dec 17-24, all Lent, and Holy Week/Easter Octave suppress ordinary memorials. */
    fun skipsFixedCalendar(date: LocalDate, season: Season): Boolean =
        season == Season.KWARESIMA || (season == Season.MAJILIO && date.monthValue == 12 && date.dayOfMonth in 17..24)

    /** True if a fixed-date Solemnity in `sikukuu_maalum` (e.g. St. Joseph Mar 19, Annunciation Mar 25,
     *  Immaculate Conception Dec 8) is eligible to celebrate on this day (non-Sunday outside Triduum/Holy Week/Easter Octave). */
    fun allowsFixedSolemnity(date: LocalDate): Boolean {
        val a = Computus.anchorsFor(date.year)
        if (date.dayOfWeek == java.time.DayOfWeek.SUNDAY) return false
        if (!date.isBefore(a.palmSunday) && !date.isAfter(a.easterSunday.plusDays(7))) return false
        return true
    }
}
