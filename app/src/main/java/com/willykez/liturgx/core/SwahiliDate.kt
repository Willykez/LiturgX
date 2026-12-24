package com.willykez.liturgx.core

import java.time.DayOfWeek
import java.time.LocalDate

/**
 * The dataset uses three different date-string conventions depending on where a
 * date lives — this object reproduces each one exactly so lookups match rows.
 */
object SwahiliDate {

    private val fullMonths = mapOf(
        1 to "Januari", 2 to "Februari", 3 to "Machi", 4 to "Aprili",
        5 to "Mei", 6 to "Juni", 7 to "Julai", 8 to "Agosti",
        9 to "Septemba", 10 to "Oktoba", 11 to "Novemba", 12 to "Desemba"
    )

    private val fullWeekdays = mapOf(
        DayOfWeek.MONDAY to "Jumatatu", DayOfWeek.TUESDAY to "Jumanne", DayOfWeek.WEDNESDAY to "Jumatano",
        DayOfWeek.THURSDAY to "Alhamisi", DayOfWeek.FRIDAY to "Ijumaa", DayOfWeek.SATURDAY to "Jumamosi",
        DayOfWeek.SUNDAY to "Jumapili"
    )

    private val fullEnglishMonths = mapOf(
        1 to "January", 2 to "February", 3 to "March", 4 to "April",
        5 to "May", 6 to "June", 7 to "July", 8 to "August",
        9 to "September", 10 to "October", 11 to "November", 12 to "December"
    )

    private val fullEnglishWeekdays = mapOf(
        DayOfWeek.MONDAY to "Monday", DayOfWeek.TUESDAY to "Tuesday", DayOfWeek.WEDNESDAY to "Wednesday",
        DayOfWeek.THURSDAY to "Thursday", DayOfWeek.FRIDAY to "Friday", DayOfWeek.SATURDAY to "Saturday",
        DayOfWeek.SUNDAY to "Sunday"
    )

    private val shortSwahiliWeekdays = mapOf(
        DayOfWeek.MONDAY to "Jtt", DayOfWeek.TUESDAY to "Jnn", DayOfWeek.WEDNESDAY to "Jtn",
        DayOfWeek.THURSDAY to "Alh", DayOfWeek.FRIDAY to "Ijm", DayOfWeek.SATURDAY to "Jms",
        DayOfWeek.SUNDAY to "Jpl"
    )

    private val shortEnglishWeekdays = mapOf(
        DayOfWeek.MONDAY to "Mon", DayOfWeek.TUESDAY to "Tue", DayOfWeek.WEDNESDAY to "Wed",
        DayOfWeek.THURSDAY to "Thu", DayOfWeek.FRIDAY to "Fri", DayOfWeek.SATURDAY to "Sat",
        DayOfWeek.SUNDAY to "Sun"
    )

    /** The full Swahili month name, e.g. "Agosti" for 8. Shared single source for both the
     *  dataset date-string formats below and any UI display formatting. */
    fun monthName(monthValue: Int, lang: AppLanguage = AppLanguage.SW): String =
        (if (lang == AppLanguage.EN) fullEnglishMonths else fullMonths).getValue(monthValue)

    /** The full weekday name in Swahili or English. */
    fun weekdayName(dayOfWeek: DayOfWeek, lang: AppLanguage = AppLanguage.SW): String =
        (if (lang == AppLanguage.EN) fullEnglishWeekdays else fullWeekdays).getValue(dayOfWeek)

    /** Short 3-letter weekday header for calendar grids. */
    fun shortWeekday(dayOfWeek: DayOfWeek, lang: AppLanguage = AppLanguage.SW): String =
        (if (lang == AppLanguage.EN) shortEnglishWeekdays else shortSwahiliWeekdays).getValue(dayOfWeek)

    /** Full localized display date, e.g. "Jumamosi, 24 Desemba 2026" or "Saturday, 24 December 2026". */
    fun displayDate(date: LocalDate, lang: AppLanguage = AppLanguage.SW): String = when (lang) {
        AppLanguage.BOTH -> {
            val sw = "${weekdayName(date.dayOfWeek, AppLanguage.SW)}, ${date.dayOfMonth} ${monthName(date.monthValue, AppLanguage.SW)} ${date.year}"
            val en = "${shortWeekday(date.dayOfWeek, AppLanguage.EN)}, ${monthName(date.monthValue, AppLanguage.EN).take(3)} ${date.dayOfMonth}"
            "$sw ($en)"
        }
        else -> "${weekdayName(date.dayOfWeek, lang)}, ${date.dayOfMonth} ${monthName(date.monthValue, lang)} ${date.year}"
    }

    /** Compact localized date for upcoming rows, e.g. "Jumamosi, 24 Des" or "Sat, 24 Dec". */
    fun shortDisplayDate(date: LocalDate, lang: AppLanguage = AppLanguage.SW): String =
        if (lang == AppLanguage.EN) {
            "${shortWeekday(date.dayOfWeek, lang)}, ${date.dayOfMonth} ${monthName(date.monthValue, lang).take(3)}"
        } else {
            "${weekdayName(date.dayOfWeek, AppLanguage.SW)}, ${date.dayOfMonth} ${monthName(date.monthValue, AppLanguage.SW).take(3)}"
        }

    /** Used by `kalenda_ya_watakatifu.tarehe` and `sikukuu_maalum` day fields, e.g. "Februari 5". */
    fun full(date: LocalDate): String = "${monthName(date.monthValue)} ${date.dayOfMonth}"

    /** Used by `noeli.oktava` and `majilio.desemba_17_hadi_24`, e.g. "Des 26", "Jan 2". */
    fun abbrev(date: LocalDate): String = when (date.monthValue) {
        12 -> "Des ${date.dayOfMonth}"
        1 -> "Jan ${date.dayOfMonth}"
        else -> "${date.dayOfMonth}"
    }

    /** Mon..Sat short code used by every `siku_za_wiki` / weekday `day` column. Sundays never index here. */
    fun weekdayCode(date: LocalDate): String? = when (date.dayOfWeek) {
        DayOfWeek.MONDAY -> "Mon"
        DayOfWeek.TUESDAY -> "Tue"
        DayOfWeek.WEDNESDAY -> "Wed"
        DayOfWeek.THURSDAY -> "Thu"
        DayOfWeek.FRIDAY -> "Fri"
        DayOfWeek.SATURDAY -> "Sat"
        DayOfWeek.SUNDAY -> null
    }
}
