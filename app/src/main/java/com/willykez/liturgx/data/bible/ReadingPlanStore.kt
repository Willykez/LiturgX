package com.willykez.liturgx.data.bible

import android.content.Context
import com.willykez.liturgx.core.AppLanguage
import com.willykez.liturgx.core.pickText

data class PlanDay(
    val dayNumber: Int,
    val bookId: Int,
    val chapterNum: Int,
    val swNote: String,
    val enNote: String,
) {
    fun noteFor(lang: AppLanguage): String = pickText(lang, swNote, enNote)
}

data class ReadingPlan(
    val id: String,
    val swTitle: String,
    val enTitle: String,
    val swDesc: String,
    val enDesc: String,
    val days: List<PlanDay>,
) {
    fun titleFor(lang: AppLanguage): String = pickText(lang, swTitle, enTitle)
    fun descFor(lang: AppLanguage): String = pickText(lang, swDesc, enDesc)
}

/**
 * Curated Catholic Scripture reading plans backed by SharedPreferences.
 * Uses real SQLite book IDs from [BibleBooks] (8040 Psalms, 8061 Matthew, 8062 Mark, 8063 Luke, 8064 John).
 */
class ReadingPlanStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("liturgx_reading_plans", Context.MODE_PRIVATE)

    fun completedDays(planId: String): Set<Int> =
        prefs.getStringSet(keyFor(planId), emptySet())
            ?.mapNotNull { it.toIntOrNull() }
            ?.toSet()
            ?: emptySet()

    fun setDayCompleted(planId: String, dayNumber: Int, completed: Boolean) {
        val current = completedDays(planId)
        val updated = if (completed) current + dayNumber else current - dayNumber
        prefs.edit().putStringSet(keyFor(planId), updated.map { it.toString() }.toSet()).apply()
    }

    fun resetPlan(planId: String) {
        prefs.edit().remove(keyFor(planId)).apply()
    }

    fun allProgress(): Map<String, Set<Int>> =
        CURATED_PLANS.associate { it.id to completedDays(it.id) }.filterValues { it.isNotEmpty() }

    fun mergeProgress(incoming: Map<String, Set<Int>>) {
        val editor = prefs.edit()
        incoming.forEach { (planId, days) ->
            val merged = completedDays(planId) + days
            editor.putStringSet(keyFor(planId), merged.map { it.toString() }.toSet())
        }
        editor.apply()
    }

    private fun keyFor(planId: String) = "plan_done_$planId"

    companion object {
        private val SELECTED_PSALMS = listOf(
            1 to ("Njia za mwenye haki" to "Way of the righteous"),
            8 to ("Utukufu wa Muumba" to "Glory of the Creator"),
            19 to ("Neno la Bwana" to "The Word of the Lord"),
            23 to ("Bwana ni mchungaji wangu" to "The Lord is my shepherd"),
            27 to ("Bwana ni nuru yangu" to "The Lord is my light"),
            42 to ("Kiu ya Mungu" to "Thirsting for God"),
            46 to ("Mungu ni kimbilio letu" to "God is our refuge"),
            51 to ("Zaburi ya toba" to "Psalm of repentance"),
            63 to ("Roho yangu yakutamani" to "My soul longs for you"),
            91 to ("Chini ya uvuli wake" to "Under His shelter"),
            103 to ("Msifu Bwana ee nafsi yangu" to "Bless the Lord, O my soul"),
            121 to ("Msaada wangu watoka kwa Bwana" to "My help comes from the Lord"),
            130 to ("Kutoka vilindini" to "Out of the depths"),
            139 to ("Bwana unanijua" to "Lord, you know me"),
        )

        private val LENT_MATTHEW_CHAPTERS = listOf(
            4 to ("Majaribu jangwani" to "Temptation in the desert"),
            5 to ("Heri za Mlimani" to "The Beatitudes"),
            6 to ("Sala na kufunga" to "Prayer, fasting & alms"),
            7 to ("Kujenga juu ya mwamba" to "Built on solid rock"),
            17 to ("Kugeuka sura" to "The Transfiguration"),
            18 to ("Msamaha wa kweli" to "Forgiveness in community"),
            20 to ("Kutumikia wengine" to "Called to serve"),
            21 to ("Kuingia Yerusalemu" to "Entry into Jerusalem"),
            22 to ("Amri kuu mbili" to "The greatest commandment"),
            25 to ("Hukumu ya upendo" to "Works of mercy"),
            26 to ("Karamu ya Mwisho" to "The Last Supper & Gethsemane"),
            27 to ("Mateso ya Bwana" to "The Passion"),
            28 to ("Ufufuko wa Yesu" to "The Resurrection"),
        )

        val CURATED_PLANS: List<ReadingPlan> = listOf(
            ReadingPlan(
                id = "gospel_john",
                swTitle = "Injili ya Yohana",
                enTitle = "Gospel of John",
                swDesc = "Siku 21 za kumjua Kristo kama Neno na Nuru ya ulimwengu.",
                enDesc = "21 days encountering Christ as the Word and Light of the world.",
                days = (1..21).map { ch ->
                    PlanDay(ch, 8064, ch, "Yohana $ch", "John $ch")
                },
            ),
            ReadingPlan(
                id = "psalms_prayer",
                swTitle = "Zaburi za Sala",
                enTitle = "Psalms of Prayer",
                swDesc = "Zaburi 14 za sifa, toba, tumaini na amani ya moyo.",
                enDesc = "14 classic psalms of praise, mercy, trust, and quiet prayer.",
                days = SELECTED_PSALMS.mapIndexed { idx, (ch, notePair) ->
                    PlanDay(idx + 1, 8040, ch, "Zaburi $ch \u2014 ${notePair.first}", "Psalm $ch \u2014 ${notePair.second}")
                },
            ),
            ReadingPlan(
                id = "advent_luke",
                swTitle = "Safari ya Majilio: Luka",
                enTitle = "Advent Journey: Luke",
                swDesc = "Sura moja ya Luka kila siku (1\u201324) kuelekea Noeli.",
                enDesc = "One chapter of Luke each day (1\u201324) leading to Christmas.",
                days = (1..24).map { ch ->
                    PlanDay(ch, 8063, ch, "Luka $ch", "Luke $ch")
                },
            ),
            ReadingPlan(
                id = "lent_matthew",
                swTitle = "Tafakari ya Kwaresima: Mathayo",
                enTitle = "Lent Reflection: Matthew",
                swDesc = "Sura 13 kuu za toba, heri, mateso na ufufuko.",
                enDesc = "13 key chapters on renewal, the Beatitudes, Passion, and Easter.",
                days = LENT_MATTHEW_CHAPTERS.mapIndexed { idx, (ch, notePair) ->
                    PlanDay(idx + 1, 8061, ch, "Mathayo $ch \u2014 ${notePair.first}", "Matthew $ch \u2014 ${notePair.second}")
                },
            ),
            ReadingPlan(
                id = "gospel_mark",
                swTitle = "Injili ya Marko",
                enTitle = "Gospel of Mark",
                swDesc = "Siku 16 za kusoma Injili fupi zaidi kwa kina.",
                enDesc = "16 focused days through the earliest Gospel account.",
                days = (1..16).map { ch ->
                    PlanDay(ch, 8062, ch, "Marko $ch", "Mark $ch")
                },
            ),
        )
    }
}
