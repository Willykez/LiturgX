package com.willykez.liturgx.core

import java.time.LocalDate

/** The nine liturgical seasons/blocks as used throughout the dataset. */
enum class Season(val key: String, val label: String, val englishLabel: String) {
    MAJILIO("majilio", "Majilio", "Advent"),
    NOELI("noeli", "Noeli", "Christmas"),
    KWARESIMA("kwaresima", "Kwaresima", "Lent"),
    PASAKA("pasaka", "Pasaka", "Easter"),
    MUDA_WA_KAWAIDA("muda_wa_kawaida", "Muda wa Kawaida", "Ordinary Time"),
    SIKUKUU_MAALUM("sikukuu_maalum", "Sikukuu Maalum", "Special Feast");

    fun labelFor(lang: AppLanguage): String = when (lang) {
        AppLanguage.SW -> label
        AppLanguage.EN -> englishLabel
        AppLanguage.BOTH -> if (label == englishLabel) label else "$label \u00b7 $englishLabel"
    }

    companion object {
        fun fromKey(key: String) = entries.first { it.key == key }
    }
}

/** Liturgical colour — drives the whole visual identity of a given day. */
enum class LiturgicalColor(val swahili: String, val english: String, val hex: Long) {
    ZAMBARAU("zambarau", "violet", 0xFF5B3A8E),   // purple — Advent & Lent
    NYEUPE("nyeupe", "white", 0xFFC9A227),       // white/gold — Christmas, Easter, feasts of the Lord/Mary
    NYEKUNDU("nyekundu", "red", 0xFF9E1B32),     // red — Passion, Pentecost, martyrs
    KIJANI("kijani", "green", 0xFF1F6F4A),       // green — Ordinary Time
    WARIDI("waridi", "rose", 0xFFD98CB3);        // rose — Gaudete/Laetare Sundays

    fun labelFor(lang: AppLanguage): String = when (lang) {
        AppLanguage.SW -> swahili.replaceFirstChar { it.uppercase() }
        AppLanguage.EN -> english.replaceFirstChar { it.uppercase() }
        AppLanguage.BOTH -> "${swahili.replaceFirstChar { it.uppercase() }} / ${english.replaceFirstChar { it.uppercase() }}"
    }

    companion object {
        fun fromSwahili(s: String?): LiturgicalColor =
            entries.firstOrNull { it.swahili.equals(s?.trim(), ignoreCase = true) } ?: KIJANI
    }
}

/** Fully resolved "address" of a liturgical day inside the dataset. */
data class ResolvedDay(
    val date: LocalDate,
    val season: Season,
    val periodKey: String,
    val label: String,               // human-readable Swahili description of the day
    val cycleYear: String?,          // "A"/"B"/"C" (Sunday) — null if not a Sunday-cycle day
    val weekdayCycle: String?,       // "I"/"II" — for weekday Ordinary Time / feria lookups
    val entryKeys: List<String>,     // one or more entry_key rows to pull from `readings`
    val dayFilter: String? = null,   // the `day` column filter (Mon..Sat, or a date string)
    val overridingSaint: Saint? = null,   // set when a fixed-calendar entry outranks the season
    val optionalMemorial: Saint? = null,  // set when today ALSO has an optional memorial (not swapped in)
    val color: LiturgicalColor = LiturgicalColor.KIJANI,
    val sourceSeason: Season = season,    // DB `season` table partition when different (e.g. Trinity/Corpus Christi)
    val transferredNote: String? = null,  // explanation when a solemnity is moved to/from this date
    val transferredFrom: LocalDate? = null,
    val isTransferredOut: Boolean = false,
)

data class Reading(
    val id: Int,
    val season: String,
    val periodKey: String,
    val entryKey: String?,
    val day: String?,
    val somoLaKwanza: String?,
    val wimboLaKatikati: String?,
    val somoLaPili: String?,
    val shangilio: String?,
    val injili: String?,
    val mwakaLiturujia: String?,
    val wimboWaMwanzo: String? = null,
)

data class Saint(
    val id: Int,
    val tarehe: String,
    val jina: String,
    val daraja: String,   // Sikukuu / Sikukuu Kuu / Kumbukumbu / Kumbukumbu ya Hiari
    val rangi: String?,
    val wasifu: String?,
    val commonKey: String? = null,
)

/** User-configurable regional variants flagged explicitly in APP_LOGIC.md §9. */
data class RegionSettings(
    val epiphanyMode: EpiphanyMode = EpiphanyMode.TRANSFERRED,
    val keepThursdaySolemnities: Boolean = false // Ascension/Corpus Christi on Thu instead of Sun
)

enum class EpiphanyMode { TRANSFERRED, FIXED_JAN6 }
