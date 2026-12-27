package com.willykez.liturgx.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class LiturgicalCalendarTest {

    private val defaultRegion = RegionSettings(
        epiphanyMode = EpiphanyMode.TRANSFERRED,
        keepThursdaySolemnities = false,
    )

    private val thursdayRegion = RegionSettings(
        epiphanyMode = EpiphanyMode.FIXED_JAN6,
        keepThursdaySolemnities = true,
    )

    @Test
    fun postPentecostFeastsResolveProperlyInOrdinaryTime() {
        // 2026: Easter is Apr 5, Pentecost is May 24
        val a = Computus.anchorsFor(2026)
        assertEquals(LocalDate.of(2026, 4, 5), a.easterSunday)
        assertEquals(LocalDate.of(2026, 5, 24), a.pentecost)
        assertEquals(LocalDate.of(2026, 5, 25), a.maryMotherOfChurch)
        assertEquals(LocalDate.of(2026, 5, 31), a.trinitySunday)
        assertEquals(LocalDate.of(2026, 6, 7), a.corpusChristi(defaultRegion))
        assertEquals(LocalDate.of(2026, 6, 4), a.corpusChristi(thursdayRegion))
        assertEquals(LocalDate.of(2026, 6, 12), a.sacredHeart)
        assertEquals(LocalDate.of(2026, 6, 13), a.immaculateHeart)

        // All five must resolve with sourceSeason = PASAKA so the DB lookup hits the proper row
        val mary = LiturgicalDayResolver.resolveSeasonal(a.maryMotherOfChurch, defaultRegion)
        assertEquals(Season.MUDA_WA_KAWAIDA, mary.season)
        assertEquals(Season.PASAKA, mary.sourceSeason)
        assertEquals("mama_wa_kanisa", mary.periodKey)

        val trinity = LiturgicalDayResolver.resolveSeasonal(a.trinitySunday, defaultRegion)
        assertEquals(Season.MUDA_WA_KAWAIDA, trinity.season)
        assertEquals(Season.PASAKA, trinity.sourceSeason)
        assertEquals("utatu_mtakatifu", trinity.periodKey)
        assertEquals(LiturgicalColor.NYEUPE, trinity.color)

        val corpusSun = LiturgicalDayResolver.resolveSeasonal(a.corpusChristi(defaultRegion), defaultRegion)
        assertEquals(Season.PASAKA, corpusSun.sourceSeason)
        assertEquals("fungu_takatifu_la_mwili_na_damu_ya_kristo", corpusSun.periodKey)

        val corpusThu = LiturgicalDayResolver.resolveSeasonal(a.corpusChristi(thursdayRegion), thursdayRegion)
        assertEquals(Season.PASAKA, corpusThu.sourceSeason)
        assertEquals("fungu_takatifu_la_mwili_na_damu_ya_kristo", corpusThu.periodKey)

        val sacredHeart = LiturgicalDayResolver.resolveSeasonal(a.sacredHeart, defaultRegion)
        assertEquals(Season.PASAKA, sacredHeart.sourceSeason)
        assertEquals("moyo_mtakatifu_wa_yesu", sacredHeart.periodKey)
        assertEquals(LiturgicalColor.NYEKUNDU, sacredHeart.color)

        val immaculateHeart = LiturgicalDayResolver.resolveSeasonal(a.immaculateHeart, defaultRegion)
        assertEquals(Season.PASAKA, immaculateHeart.sourceSeason)
        assertEquals("moyo_safi_wa_bikira_maria", immaculateHeart.periodKey)
    }

    @Test
    fun transferredSolemnitiesFollowGnlyc60() {
        // 2024: Palm Sunday Mar 24, Easter Mar 31 -> Annunciation (Mar 25) moves to Apr 8 (Easter + 8)
        val a2024 = Computus.anchorsFor(2024)
        val ann2024 = a2024.transferredFeasts.firstOrNull { it.periodKey == "tangazo_la_bwana" }
        assertNotNull(ann2024)
        assertEquals(LocalDate.of(2024, 3, 25), ann2024!!.nominalDate)
        assertEquals(LocalDate.of(2024, 4, 8), ann2024.actualDate)

        // 2024: Dec 8 is the 2nd Sunday of Advent -> Immaculate Conception moves to Dec 9
        val imm2024 = a2024.transferredFeasts.firstOrNull { it.periodKey == "mimba_takatifu_ya_bikira_maria" }
        assertNotNull(imm2024)
        assertEquals(LocalDate.of(2024, 12, 8), imm2024!!.nominalDate)
        assertEquals(LocalDate.of(2024, 12, 9), imm2024.actualDate)

        // 2029: Mar 25 is Palm Sunday -> Annunciation moves to Easter + 8 (Apr 9)
        val a2029 = Computus.anchorsFor(2029)
        val ann2029 = a2029.transferredFeasts.firstOrNull { it.periodKey == "tangazo_la_bwana" }
        assertNotNull(ann2029)
        assertEquals(a2029.easterSunday.plusDays(8), ann2029!!.actualDate)

        // 2026: Mar 19 (Thu) and Mar 25 (Wed) are normal Lent weekdays -> no transfers
        val a2026 = Computus.anchorsFor(2026)
        assertTrue(a2026.transferredFeasts.isEmpty())
    }

    @Test
    fun allowsFixedSolemnityRespectsHolyWeekAndSundays() {
        val a2026 = Computus.anchorsFor(2026)
        // Normal Lent weekday Mar 19, 2026 (Thu) allows St. Joseph solemnity
        assertTrue(LiturgicalDayResolver.allowsFixedSolemnity(LocalDate.of(2026, 3, 19)))
        // Holy Week & Easter Octave do NOT allow fixed solemnities
        assertFalse(LiturgicalDayResolver.allowsFixedSolemnity(a2026.holyThursday))
        assertFalse(LiturgicalDayResolver.allowsFixedSolemnity(a2026.easterSunday))
        assertFalse(LiturgicalDayResolver.allowsFixedSolemnity(a2026.easterSunday.plusDays(3)))
    }

    @Test
    fun readingPresenterEmitsAndLocalizesEntranceAntiphon() {
        val reading = Reading(
            id = 1,
            season = "majilio",
            periodKey = "wiki_01",
            entryKey = "dominika_mwaka_A",
            day = null,
            somoLaKwanza = "Isaya 2:1-5",
            wimboLaKatikati = "Zaburi 122:1-9",
            somoLaPili = "Warumi 13:11-14",
            shangilio = "Zaburi 85:8",
            injili = "Mathayo 24:37-44",
            mwakaLiturujia = null,
            wimboWaMwanzo = "Zaburi 25:1-3",
        )
        val presented = ReadingPresenter.present(listOf(reading))
        assertEquals("WIMBO_WA_MWANZO", presented.first().kindKey)
        assertEquals("Zaburi 25:1-3", presented.first().citation)
        assertEquals("Entrance Antiphon", ReadingPresenter.localizeLabel("Wimbo wa Mwanzo", "WIMBO_WA_MWANZO", AppLanguage.EN))
        assertEquals("Wimbo wa Mwanzo", ReadingPresenter.labelFor("WIMBO_WA_MWANZO", AppLanguage.SW))
        assertEquals(6, presented.size)
    }
}
