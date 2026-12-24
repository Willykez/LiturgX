package com.willykez.liturgx.core

import java.time.LocalDate

/** Row from `prefasi_za_liturujia` in lectionary_swahili.db. */
data class LiturgicalPreface(
    val id: Int,
    val kipindi: String,
    val kipande: String,
    val prefasi: String,
    val tukio: String,
)

/** Row from `daraja_precedence` in lectionary_swahili.db. */
data class PrecedenceRule(
    val ngazi: Int,
    val daraja: String,
    val maelezo: String,
)

/** Row from `rangi_za_liturujia` in lectionary_swahili.db. */
data class ColorMeaning(
    val rangi: String,
    val maelezo: String,
)

/** Row from `mizunguko_ya_miaka` in lectionary_swahili.db. */
data class YearCycleEntry(
    val mwaka: Int,
    val mzungukoWaDominika: String,
    val mzungukoWaWiki: String,
)

data class UpcomingEvent(
    val date: LocalDate,
    val title: String,
    val subtitle: String,
    val color: LiturgicalColor,
    val saintId: Int? = null,
    val isHoliday: Boolean = false,
)
