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

/** Row from `misa_za_kawaida_za_watakatifu` (Commons of Saints). */
data class CommonOfSaints(
    val key: String,
    val jina: String,
    val maelezo: String?,
    val somoLaKwanza: String?,
    val wimboLaKatikati: String?,
    val shangilio: String?,
    val injili: String?,
    val machaguoMengineJson: String? = null,
)

/** Metadata from `metadata_toleo` in lectionary_swahili.db. */
data class LectionaryMetadata(
    val version: String,
    val updatedDate: String,
    val highlights: List<String> = emptyList(),
)

/** A fixed-date solemnity moved to another date per GNLYC §60 (St. Joseph, Annunciation, Immaculate Conception). */
data class TransferredSolemnity(
    val periodKey: String,
    val titleSw: String,
    val titleEn: String,
    val nominalDate: LocalDate,
    val actualDate: LocalDate,
    val reasonSw: String,
    val reasonEn: String,
    val color: LiturgicalColor = LiturgicalColor.NYEUPE,
) {
    fun titleFor(lang: AppLanguage): String = pickText(lang, titleSw, titleEn)
    fun reasonFor(lang: AppLanguage): String = pickText(lang, reasonSw, reasonEn)
}

