package com.willykez.liturgx.data

import android.content.Context
import com.willykez.liturgx.core.CommonOfSaints
import com.willykez.liturgx.core.Computus
import com.willykez.liturgx.core.LectionaryMetadata
import com.willykez.liturgx.core.LiturgicalColor
import com.willykez.liturgx.core.LiturgicalDayResolver
import com.willykez.liturgx.core.LiturgicalPreface
import com.willykez.liturgx.core.Reading
import com.willykez.liturgx.core.RegionSettings
import com.willykez.liturgx.core.ResolvedDay
import com.willykez.liturgx.core.Saint
import com.willykez.liturgx.core.Season
import com.willykez.liturgx.core.SwahiliDate
import java.time.LocalDate

/** Everything the UI needs to render a single day. */
data class DayResult(
    val resolved: ResolvedDay,
    val readings: List<Reading>,
    val optionalMemorial: Saint?,
    val commonOfSaints: CommonOfSaints? = null,
)

class LectionaryRepository(context: Context) {

    private val dao = LectionaryDao(DatabaseProvider.get(context.applicationContext))

    // Lightweight in-memory caches for read-only bundled reference tables so date tapping
    // and calendar scrolling don't re-query SQLite repeatedly.
    private val prefacesCache: List<LiturgicalPreface> by lazy {
        runCatching { dao.allPrefaces() }.getOrDefault(emptyList())
    }
    private val commonsCache: List<CommonOfSaints> by lazy {
        runCatching { dao.allCommons() }.getOrDefault(emptyList())
    }
    private val commonsByKey: Map<String, CommonOfSaints> by lazy {
        commonsCache.associateBy { it.key }
    }

    fun getForDate(date: LocalDate, region: RegionSettings): DayResult {
        val seasonal = LiturgicalDayResolver.resolveSeasonal(date, region)
        val skipFixed = LiturgicalDayResolver.skipsFixedCalendar(date, seasonal.season)
        val fullDate = SwahiliDate.full(date)
        val anchors = Computus.anchorsFor(date.year)

        // Check if a transferred solemnity (St. Joseph, Annunciation, Immaculate Conception)
        // lands on this date per GNLYC §60.
        val transferredIn = anchors.transferredFeasts.firstOrNull { it.actualDate == date }
        if (transferredIn != null) {
            val hits = filterByCycle(dao.sikukuuByPeriodKey(transferredIn.periodKey), seasonal.cycleYear)
            if (hits.isNotEmpty()) {
                val overridden = seasonal.copy(
                    season = Season.SIKUKUU_MAALUM,
                    sourceSeason = Season.SIKUKUU_MAALUM,
                    periodKey = transferredIn.periodKey,
                    label = transferredIn.titleSw,
                    entryKeys = hits.mapNotNull { it.entryKey ?: "" },
                    color = transferredIn.color,
                    transferredNote = transferredIn.reasonSw,
                    transferredFrom = transferredIn.nominalDate,
                )
                return DayResult(overridden, hits, findOptionalMemorial(dao, fullDate, skipFixed))
            }
        }

        // Check if a solemnity nominally on this date was transferred AWAY (so we keep the
        // higher-ranking Sunday / Holy Week / Easter Octave readings and explain why).
        val transferredOut = anchors.transferredFeasts.firstOrNull { it.nominalDate == date }

        // Rule 2/3/4: fixed-date solemnities & feasts in `sikukuu_maalum`.
        // Note: St. Joseph (Mar 19), Annunciation (Mar 25), and Immaculate Conception (Dec 8)
        // are allowed on Lent/Advent weekdays outside Holy Week & Easter Octave!
        val allowSikukuu = transferredOut == null && (
            (!skipFixed && seasonal.season == Season.MUDA_WA_KAWAIDA) ||
                ((seasonal.season == Season.KWARESIMA || seasonal.season == Season.MAJILIO) &&
                    LiturgicalDayResolver.allowsFixedSolemnity(date))
            )
        if (allowSikukuu) {
            val allHits = dao.sikukuuMaalumFor(fullDate)
            val isSolemnityAllowed = if (seasonal.season == Season.MUDA_WA_KAWAIDA) {
                true
            } else {
                // In Advent/Lent weekdays, only the three fixed Solemnities override the weekday.
                allHits.any { it.periodKey in FIXED_SOLEMNITY_KEYS_IN_PENITENTIAL_SEASONS }
            }
            if (allHits.isNotEmpty() && isSolemnityAllowed) {
                val sikukuu = filterByCycle(allHits, seasonal.cycleYear)
                val firstKey = sikukuu.first().periodKey
                val overridden = seasonal.copy(
                    season = Season.SIKUKUU_MAALUM,
                    sourceSeason = Season.SIKUKUU_MAALUM,
                    periodKey = firstKey,
                    label = FIXED_FEAST_LABELS[firstKey] ?: prettyLabel(firstKey),
                    entryKeys = sikukuu.mapNotNull { it.entryKey ?: "" },
                    color = FIXED_FEAST_COLORS[firstKey] ?: LiturgicalColor.NYEUPE,
                )
                return DayResult(overridden, sikukuu, findOptionalMemorial(dao, fullDate, skipFixed))
            }
        }

        // Rule 6/7: an obligatory memorial/feast changes the day's identity (name + colour) and
        // attaches the matching Common of Saints readings while retaining the seasonal readings.
        var resolvedDay = if (transferredOut != null) {
            seasonal.copy(
                transferredNote = "${transferredOut.titleSw} — ${transferredOut.reasonSw}",
                isTransferredOut = true,
            )
        } else {
            seasonal
        }

        var matchedCommon: CommonOfSaints? = null
        if (!skipFixed) {
            val saintHits = dao.saintFor(fullDate)
            val obligatory = saintHits.firstOrNull { it.daraja != "Kumbukumbu ya Hiari" }
            if (obligatory != null) {
                resolvedDay = resolvedDay.copy(
                    overridingSaint = obligatory,
                    color = LiturgicalColor.fromSwahili(obligatory.rangi),
                )
                matchedCommon = obligatory.commonKey?.let { commonsByKey[it] }
            }
        }

        // Query using sourceSeason so post-Pentecost movable celebrations (Trinity, Corpus Christi,
        // Sacred Heart, Mary Mother of the Church, Immaculate Heart) pull from `season='pasaka'`.
        val readings = dao.readings(
            resolvedDay.sourceSeason.key,
            resolvedDay.periodKey,
            resolvedDay.entryKeys,
            resolvedDay.dayFilter,
        )
        val optionalMemorial = findOptionalMemorial(dao, fullDate, skipFixed)
        if (matchedCommon == null && optionalMemorial != null) {
            matchedCommon = optionalMemorial.commonKey?.let { commonsByKey[it] }
        }
        return DayResult(resolvedDay, readings, optionalMemorial, matchedCommon)
    }

    private fun filterByCycle(allHits: List<Reading>, cycleYear: String?): List<Reading> {
        return if (allHits.any { it.mwakaLiturujia != null }) {
            val filtered = allHits.filter { it.mwakaLiturujia == null || it.mwakaLiturujia == cycleYear }
            filtered.ifEmpty { allHits }
        } else {
            allHits
        }
    }

    private fun findOptionalMemorial(dao: LectionaryDao, fullDate: String, skipFixed: Boolean): Saint? {
        if (skipFixed) return null
        return dao.saintFor(fullDate).firstOrNull { it.daraja == "Kumbukumbu ya Hiari" }
    }

    fun allSaints(): List<Saint> = dao.allSaints()

    fun allCommons(): List<CommonOfSaints> = commonsCache

    fun commonByKey(key: String?): CommonOfSaints? = key?.let { commonsByKey[it] }

    fun allPrefaces(): List<LiturgicalPreface> = prefacesCache

    fun allPrecedenceRules() = runCatching { dao.allPrecedenceRules() }.getOrDefault(emptyList())

    fun allColorMeanings() = runCatching { dao.allColorMeanings() }.getOrDefault(emptyList())

    fun allYearCycles() = runCatching { dao.allYearCycles() }.getOrDefault(emptyList())

    fun datasetMetadata(): LectionaryMetadata? = runCatching { dao.datasetMetadata() }.getOrNull()

    fun prefaceFor(resolved: ResolvedDay): LiturgicalPreface? {
        val prefaces = allPrefaces()
        if (prefaces.isEmpty()) return null
        val seasonKey = resolved.sourceSeason.key.lowercase()
        val periodKey = resolved.periodKey.lowercase()
        val bySeason = prefaces.filter { it.kipindi.equals(seasonKey, ignoreCase = true) }
            .ifEmpty { prefaces.filter { it.kipindi.equals(resolved.season.key, ignoreCase = true) } }
        if (bySeason.isEmpty()) return null
        return bySeason.firstOrNull { periodKey.contains(it.kipande.lowercase()) }
            ?: bySeason.firstOrNull { it.kipande.equals("yote", ignoreCase = true) }
            ?: bySeason.firstOrNull { p ->
                val week = Regex("wiki_0?(\\d+)").find(periodKey)?.groupValues?.getOrNull(1)?.toIntOrNull()
                if (week != null) {
                    val range = Regex("wiki_0?(\\d+)(?:-0?(\\d+))?").find(p.kipande)
                    if (range != null) {
                        val start = range.groupValues[1].toIntOrNull() ?: return@firstOrNull false
                        val end = range.groupValues[2].toIntOrNull() ?: start
                        week in start..end
                    } else false
                } else false
            }
            ?: bySeason.firstOrNull()
    }

    /** Pentecost Vigil's default first reading + the three alternates, offered as a picker. */
    fun pentecostVigilAlternates(): List<Reading> =
        dao.readings("pasaka", "pentekoste", listOf("vigilia", "vigilia_chaguo_1", "vigilia_chaguo_2", "vigilia_chaguo_3"))

    /** Pentecost Day Mass optional Second-Reading/Gospel substitutions for Years B & C. */
    fun pentecostDayOptional(cycle: String): List<Reading> =
        if (cycle == "B" || cycle == "C") dao.readings("pasaka", "pentekoste", listOf("siku_hiari_mwaka_$cycle")) else emptyList()

    private fun prettyLabel(periodKey: String): String = periodKey
        .replace('_', ' ')
        .replaceFirstChar { it.uppercase() }

    companion object {
        private val FIXED_SOLEMNITY_KEYS_IN_PENITENTIAL_SEASONS = setOf(
            "yosefu_bwana_arusi_wa_bikira_maria",
            "tangazo_la_bwana",
            "mimba_takatifu_ya_bikira_maria",
        )

        private val FIXED_FEAST_LABELS = mapOf(
            "kutolewa_hekaluni_bwana" to "Kutolewa Hekaluni kwa Bwana",
            "yosefu_bwana_arusi_wa_bikira_maria" to "Mt. Yosefu, Mume wa Bikira Maria",
            "tangazo_la_bwana" to "Kupashwa Habari Bwana (Tangazo la Bwana)",
            "kuzaliwa_yohana_mbatizaji" to "Kuzaliwa kwa Mt. Yohane Mbatizaji",
            "petro_na_paulo_mitume" to "Watakatifu Petro na Paulo, Mitume",
            "kubadilika_sura_kwa_bwana" to "Kugeuka Sura kwa Bwana",
            "kupalizwa_bikira_maria_mbinguni" to "Kupalizwa Mbinguni Bikira Maria",
            "kuinuliwa_msalaba_mtakatifu" to "Kuinuliwa Msalaba Mtakatifu",
            "watakatifu_wote" to "Sikukuu ya Watakatifu Wote",
            "wafu_wote" to "Kumbukumbu ya Waamini Wote Marehemu",
            "kuwekwa_wakfu_kanisa_kuu_la_laterano" to "Kuwekwa Wakfu Kanisa Kuu la Laterano",
            "mimba_takatifu_ya_bikira_maria" to "Mkingiwa Dhambi ya Asili (Bikira Maria)",
        )

        private val FIXED_FEAST_COLORS = mapOf(
            "petro_na_paulo_mitume" to LiturgicalColor.NYEKUNDU,
            "kuinuliwa_msalaba_mtakatifu" to LiturgicalColor.NYEKUNDU,
            "wafu_wote" to LiturgicalColor.ZAMBARAU,
        )
    }
}
