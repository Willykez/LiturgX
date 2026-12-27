package com.willykez.liturgx.core

import java.time.DayOfWeek
import java.time.LocalDate

/**
 * All movable-feast anchor dates for a given civil year, per APP_LOGIC.md §3.
 * Only Easter itself is computed (Anonymous Gregorian / Meeus algorithm); everything
 * else is a fixed offset from it, or the Sunday nearest a fixed civil date.
 */
data class Anchors(
    val ashWednesday: LocalDate,
    val palmSunday: LocalDate,
    val holyThursday: LocalDate,
    val goodFriday: LocalDate,
    val easterVigil: LocalDate,
    val easterSunday: LocalDate,
    val ascensionThursday: LocalDate,
    val ascensionSunday: LocalDate,
    val pentecost: LocalDate,
    val maryMotherOfChurch: LocalDate,
    val trinitySunday: LocalDate,
    val corpusChristiThursday: LocalDate,
    val corpusChristiSunday: LocalDate,
    val sacredHeart: LocalDate,
    val immaculateHeart: LocalDate,
    val firstSundayAdvent: LocalDate,
    val christTheKing: LocalDate,
    val transferredFeasts: List<TransferredSolemnity> = emptyList(),
) {
    fun ascension(region: RegionSettings) = if (region.keepThursdaySolemnities) ascensionThursday else ascensionSunday
    fun corpusChristi(region: RegionSettings) = if (region.keepThursdaySolemnities) corpusChristiThursday else corpusChristiSunday
}

object Computus {

    /** Anonymous Gregorian algorithm (Meeus/Jones/Butcher). */
    fun easterSunday(year: Int): LocalDate {
        val a = year % 19
        val b = year / 100
        val c = year % 100
        val d = b / 4
        val e = b % 4
        val f = (b + 8) / 25
        val g = (b - f + 1) / 3
        val h = (19 * a + b - d - g + 15) % 30
        val i = c / 4
        val k = c % 4
        val l = (32 + 2 * e + 2 * i - h - k) % 7
        val m = (a + 11 * h + 22 * l) / 451
        val month = (h + l - 7 * m + 114) / 31
        val day = ((h + l - 7 * m + 114) % 31) + 1
        return LocalDate.of(year, month, day)
    }

    /** Sunday closest to Nov 30 — always falls between Nov 27 and Dec 3. */
    fun firstSundayOfAdvent(year: Int): LocalDate {
        var d = LocalDate.of(year, 11, 27)
        while (d.dayOfWeek != DayOfWeek.SUNDAY) d = d.plusDays(1)
        return d
    }

    /**
     * Transferred solemnities per GNLYC §60 / CDWDS rules, synced with
     * Liturgical-Lectionary-Calendar-Database v2.2.0.
     */
    private fun computeTransferredSolemnities(
        year: Int,
        easter: LocalDate,
        palmSunday: LocalDate,
        advent1: LocalDate,
    ): List<TransferredSolemnity> {
        val transferred = mutableListOf<TransferredSolemnity>()
        val easterOctaveEnd = easter.plusDays(7)

        // 1. St. Joseph, Husband of Mary (nominal Mar 19)
        val mar19 = LocalDate.of(year, 3, 19)
        if (!mar19.isBefore(palmSunday)) {
            transferred += TransferredSolemnity(
                periodKey = "yosefu_bwana_arusi_wa_bikira_maria",
                titleSw = "Mt. Yosefu, Mume wa Bikira Maria",
                titleEn = "St. Joseph, Husband of the Blessed Virgin Mary",
                nominalDate = mar19,
                actualDate = palmSunday.minusDays(1),
                reasonSw = "Imehamishwa kutoka Machi 19 kwa kuwa iliangukia Juma Kuu Takatifu",
                reasonEn = "Transferred from March 19 because it fell in Holy Week",
                color = LiturgicalColor.NYEUPE,
            )
        } else if (mar19.dayOfWeek == DayOfWeek.SUNDAY) {
            transferred += TransferredSolemnity(
                periodKey = "yosefu_bwana_arusi_wa_bikira_maria",
                titleSw = "Mt. Yosefu, Mume wa Bikira Maria",
                titleEn = "St. Joseph, Husband of the Blessed Virgin Mary",
                nominalDate = mar19,
                actualDate = LocalDate.of(year, 3, 20),
                reasonSw = "Imehamishwa kutoka Machi 19 kwa kuwa iliangukia Jumapili ya Kwaresima",
                reasonEn = "Transferred from March 19 because it fell on a Sunday of Lent",
                color = LiturgicalColor.NYEUPE,
            )
        }

        // 2. Annunciation of the Lord (nominal Mar 25)
        val mar25 = LocalDate.of(year, 3, 25)
        if (!mar25.isBefore(palmSunday) && !mar25.isAfter(easterOctaveEnd)) {
            val inHolyWeek = mar25.isBefore(easter)
            transferred += TransferredSolemnity(
                periodKey = "tangazo_la_bwana",
                titleSw = "Kupashwa Habari Bwana (Tangazo la Bwana)",
                titleEn = "The Annunciation of the Lord",
                nominalDate = mar25,
                actualDate = easter.plusDays(8),
                reasonSw = if (inHolyWeek) {
                    "Imehamishwa kutoka Machi 25 kwa kuwa iliangukia Juma Kuu Takatifu"
                } else {
                    "Imehamishwa kutoka Machi 25 kwa kuwa iliangukia Oktava ya Pasaka"
                },
                reasonEn = if (inHolyWeek) {
                    "Transferred from March 25 because it fell in Holy Week"
                } else {
                    "Transferred from March 25 because it fell during the Octave of Easter"
                },
                color = LiturgicalColor.NYEUPE,
            )
        } else if (mar25.dayOfWeek == DayOfWeek.SUNDAY) {
            transferred += TransferredSolemnity(
                periodKey = "tangazo_la_bwana",
                titleSw = "Kupashwa Habari Bwana (Tangazo la Bwana)",
                titleEn = "The Annunciation of the Lord",
                nominalDate = mar25,
                actualDate = LocalDate.of(year, 3, 26),
                reasonSw = "Imehamishwa kutoka Machi 25 kwa kuwa iliangukia Jumapili ya Kwaresima",
                reasonEn = "Transferred from March 25 because it fell on a Sunday of Lent",
                color = LiturgicalColor.NYEUPE,
            )
        }

        // 3. Immaculate Conception of the Blessed Virgin Mary (nominal Dec 8)
        val dec8 = LocalDate.of(year, 12, 8)
        if (dec8.dayOfWeek == DayOfWeek.SUNDAY && !dec8.isBefore(advent1)) {
            transferred += TransferredSolemnity(
                periodKey = "mimba_takatifu_ya_bikira_maria",
                titleSw = "Mkingiwa Dhambi ya Asili (Bikira Maria)",
                titleEn = "The Immaculate Conception of the Blessed Virgin Mary",
                nominalDate = dec8,
                actualDate = LocalDate.of(year, 12, 9),
                reasonSw = "Imehamishiwa Desemba 9 kwa kuwa Desemba 8 iliangukia Jumapili ya Majilio",
                reasonEn = "Transferred to December 9 because December 8 fell on a Sunday of Advent",
                color = LiturgicalColor.NYEUPE,
            )
        }

        return transferred
    }

    private val cache = HashMap<Int, Anchors>()

    fun anchorsFor(year: Int): Anchors = cache.getOrPut(year) {
        val easter = easterSunday(year)
        val advent1 = firstSundayOfAdvent(year)
        val palmSunday = easter.minusDays(7)
        val pentecost = easter.plusDays(49)
        val sacredHeart = easter.plusDays(68)
        Anchors(
            ashWednesday = easter.minusDays(46),
            palmSunday = palmSunday,
            holyThursday = easter.minusDays(3),
            goodFriday = easter.minusDays(2),
            easterVigil = easter.minusDays(1),
            easterSunday = easter,
            ascensionThursday = easter.plusDays(39),
            ascensionSunday = easter.plusDays(42),
            pentecost = pentecost,
            maryMotherOfChurch = pentecost.plusDays(1),
            trinitySunday = easter.plusDays(56),
            corpusChristiThursday = easter.plusDays(60),
            corpusChristiSunday = easter.plusDays(63),
            sacredHeart = sacredHeart,
            immaculateHeart = sacredHeart.plusDays(1),
            firstSundayAdvent = advent1,
            christTheKing = advent1.minusDays(7),
            transferredFeasts = computeTransferredSolemnities(year, easter, palmSunday, advent1),
        )
    }

    /** Sunday-nearest-Jan-6 rule used by the "transferred" Epiphany mode (Jan 2–8). */
    fun epiphanySunday(year: Int): LocalDate {
        var d = LocalDate.of(year, 1, 2)
        while (d.dayOfWeek != DayOfWeek.SUNDAY) d = d.plusDays(1)
        return d
    }

    fun epiphanyDate(year: Int, region: RegionSettings): LocalDate =
        if (region.epiphanyMode == EpiphanyMode.FIXED_JAN6) LocalDate.of(year, 1, 6)
        else epiphanySunday(year)

    /** Baptism of the Lord: Sunday after Epiphany, UNLESS Epiphany lands Jan 7/8 — then the following Monday. */
    fun baptismOfTheLord(year: Int, region: RegionSettings): LocalDate {
        val epiphany = epiphanyDate(year, region)
        if (region.epiphanyMode == EpiphanyMode.FIXED_JAN6) {
            var d = epiphany.plusDays(1)
            while (d.dayOfWeek != DayOfWeek.SUNDAY) d = d.plusDays(1)
            return d
        }
        return if (epiphany.dayOfMonth >= 7) epiphany.plusDays(1) // following Monday
        else {
            var d = epiphany.plusDays(1)
            while (d.dayOfWeek != DayOfWeek.SUNDAY) d = d.plusDays(1)
            d
        }
    }

    /** The Sunday that carries "Familia Takatifu" (Holy Family) — normally within the Christmas octave. */
    fun holyFamily(year: Int): LocalDate {
        val christmas = LocalDate.of(year, 12, 25)
        if (christmas.dayOfWeek == DayOfWeek.SUNDAY) return LocalDate.of(year, 12, 30) // rule in §7
        var d = christmas.plusDays(1)
        while (d.dayOfWeek != DayOfWeek.SUNDAY) d = d.plusDays(1)
        return d // guaranteed to land by Dec 31
    }
}
