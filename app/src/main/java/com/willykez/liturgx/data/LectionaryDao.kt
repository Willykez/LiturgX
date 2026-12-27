package com.willykez.liturgx.data

import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import com.willykez.liturgx.core.Reading
import com.willykez.liturgx.core.Saint

class LectionaryDao(private val db: SQLiteDatabase) {

    private fun Cursor.getStringOrNull(column: String): String? {
        val idx = getColumnIndex(column)
        return if (idx >= 0 && !isNull(idx)) getString(idx) else null
    }

    private fun Cursor.toReading(): Reading = Reading(
        id = getInt(getColumnIndexOrThrow("id")),
        season = getString(getColumnIndexOrThrow("season")),
        periodKey = getString(getColumnIndexOrThrow("period_key")),
        entryKey = getString(getColumnIndexOrThrow("entry_key")),
        day = getString(getColumnIndexOrThrow("day")),
        somoLaKwanza = getString(getColumnIndexOrThrow("somo_la_kwanza")),
        wimboLaKatikati = getString(getColumnIndexOrThrow("wimbo_la_katikati")),
        somoLaPili = getString(getColumnIndexOrThrow("somo_la_pili")),
        shangilio = getString(getColumnIndexOrThrow("shangilio")),
        injili = getString(getColumnIndexOrThrow("injili")),
        mwakaLiturujia = getString(getColumnIndexOrThrow("mwaka_liturujia")),
        wimboWaMwanzo = getStringOrNull("wimbo_wa_mwanzo"),
    )

    private fun Cursor.toSaint(): Saint = Saint(
        id = getInt(getColumnIndexOrThrow("id")),
        tarehe = getString(getColumnIndexOrThrow("tarehe")),
        jina = getString(getColumnIndexOrThrow("jina")),
        daraja = getString(getColumnIndexOrThrow("daraja")),
        rangi = getString(getColumnIndexOrThrow("rangi")),
        wasifu = getString(getColumnIndexOrThrow("wasifu")),
        commonKey = getStringOrNull("common_key"),
    )

    /** Fetch one or more entry_key rows for a period, optionally filtered by the `day` column.
     *  Guards against an empty [entryKeys] list -- `entry_key IN ()` is invalid SQL syntax in
     *  SQLite and would throw, so this returns an empty result instead of ever building that
     *  query (defensive; every caller today always passes at least one key, but a future
     *  resolver change accidentally producing an empty list should degrade to "no readings
     *  found" rather than crash). */
    fun readings(season: String, periodKey: String, entryKeys: List<String>, day: String? = null): List<Reading> {
        if (entryKeys.isEmpty()) return emptyList()
        val placeholders = entryKeys.joinToString(",") { "?" }
        val args = mutableListOf(season, periodKey).apply { addAll(entryKeys) }
        var sql = "SELECT * FROM readings WHERE season=? AND period_key=? AND entry_key IN ($placeholders)"
        if (day != null) {
            sql += " AND day=?"
            args.add(day)
        }
        val results = mutableListOf<Reading>()
        db.rawQuery(sql, args.toTypedArray()).use { c ->
            while (c.moveToNext()) results.add(c.toReading())
        }
        // Preserve the caller's requested entryKey order (matters for e.g. Easter Vigil OT readings).
        return results.sortedBy { entryKeys.indexOf(it.entryKey) }
    }

    /** Fixed-date solemnity/feast lookup, keyed by the Swahili "Mwezi N" day string. */
    fun sikukuuMaalumFor(dayString: String): List<Reading> {
        val results = mutableListOf<Reading>()
        db.rawQuery(
            "SELECT * FROM readings WHERE season='sikukuu_maalum' AND day=?",
            arrayOf(dayString)
        ).use { c -> while (c.moveToNext()) results.add(c.toReading()) }
        return results
    }

    /** Direct solemnity lookup by period_key (used when a solemnity is transferred to another date). */
    fun sikukuuByPeriodKey(periodKey: String): List<Reading> {
        val results = mutableListOf<Reading>()
        db.rawQuery(
            "SELECT * FROM readings WHERE season='sikukuu_maalum' AND period_key=?",
            arrayOf(periodKey)
        ).use { c -> while (c.moveToNext()) results.add(c.toReading()) }
        return results
    }

    fun saintFor(tarehe: String): List<Saint> {
        val results = mutableListOf<Saint>()
        db.rawQuery("SELECT * FROM watakatifu WHERE tarehe=?", arrayOf(tarehe)).use { c ->
            while (c.moveToNext()) results.add(c.toSaint())
        }
        return results
    }

    fun allSaints(): List<Saint> {
        val results = mutableListOf<Saint>()
        db.rawQuery("SELECT * FROM watakatifu ORDER BY id", null).use { c ->
            while (c.moveToNext()) results.add(c.toSaint())
        }
        return results
    }

    fun allCommons(): List<com.willykez.liturgx.core.CommonOfSaints> {
        val results = mutableListOf<com.willykez.liturgx.core.CommonOfSaints>()
        db.rawQuery(
            "SELECT key, jina, maelezo, somo_la_kwanza, wimbo_wa_katikati, shangilio, injili, machaguo_mengine_json FROM misa_za_kawaida_za_watakatifu ORDER BY jina",
            null
        ).use { c ->
            while (c.moveToNext()) {
                results.add(
                    com.willykez.liturgx.core.CommonOfSaints(
                        key = c.getString(0).orEmpty(),
                        jina = c.getString(1).orEmpty(),
                        maelezo = c.getString(2),
                        somoLaKwanza = c.getString(3),
                        wimboLaKatikati = c.getString(4),
                        shangilio = c.getString(5),
                        injili = c.getString(6),
                        machaguoMengineJson = c.getString(7),
                    )
                )
            }
        }
        return results
    }

    fun datasetMetadata(): com.willykez.liturgx.core.LectionaryMetadata? {
        val map = mutableMapOf<String, String>()
        db.rawQuery("SELECT k, v FROM metadata_toleo", null).use { c ->
            while (c.moveToNext()) {
                map[c.getString(0).orEmpty()] = c.getString(1).orEmpty()
            }
        }
        if (map.isEmpty()) return null
        val highlights = runCatching {
            val arr = org.json.JSONArray(map["maboresho_json"].orEmpty())
            List(arr.length()) { arr.optString(it) }.filter { it.isNotBlank() }
        }.getOrDefault(emptyList())
        return com.willykez.liturgx.core.LectionaryMetadata(
            version = map["toleo"].orEmpty(),
            updatedDate = map["tarehe_ya_sasisho"].orEmpty(),
            highlights = highlights,
        )
    }

    fun allPrefaces(): List<com.willykez.liturgx.core.LiturgicalPreface> {
        val results = mutableListOf<com.willykez.liturgx.core.LiturgicalPreface>()
        db.rawQuery("SELECT id, kipindi, kipande, prefasi, tukio FROM prefasi_za_liturujia ORDER BY id", null).use { c ->
            while (c.moveToNext()) {
                results.add(
                    com.willykez.liturgx.core.LiturgicalPreface(
                        id = c.getInt(0),
                        kipindi = c.getString(1).orEmpty(),
                        kipande = c.getString(2).orEmpty(),
                        prefasi = c.getString(3).orEmpty(),
                        tukio = c.getString(4).orEmpty(),
                    )
                )
            }
        }
        return results
    }

    fun allPrecedenceRules(): List<com.willykez.liturgx.core.PrecedenceRule> {
        val results = mutableListOf<com.willykez.liturgx.core.PrecedenceRule>()
        db.rawQuery("SELECT ngazi, daraja, maelezo FROM daraja_precedence ORDER BY ngazi", null).use { c ->
            while (c.moveToNext()) {
                results.add(
                    com.willykez.liturgx.core.PrecedenceRule(
                        ngazi = c.getInt(0),
                        daraja = c.getString(1).orEmpty(),
                        maelezo = c.getString(2).orEmpty(),
                    )
                )
            }
        }
        return results
    }

    fun allColorMeanings(): List<com.willykez.liturgx.core.ColorMeaning> {
        val results = mutableListOf<com.willykez.liturgx.core.ColorMeaning>()
        db.rawQuery("SELECT rangi, maelezo FROM rangi_za_liturujia", null).use { c ->
            while (c.moveToNext()) {
                results.add(
                    com.willykez.liturgx.core.ColorMeaning(
                        rangi = c.getString(0).orEmpty(),
                        maelezo = c.getString(1).orEmpty(),
                    )
                )
            }
        }
        return results
    }

    fun allYearCycles(): List<com.willykez.liturgx.core.YearCycleEntry> {
        val results = mutableListOf<com.willykez.liturgx.core.YearCycleEntry>()
        db.rawQuery("SELECT mwaka, mzunguko_wa_dominika, mzunguko_wa_wiki FROM mizunguko_ya_miaka ORDER BY mwaka", null).use { c ->
            while (c.moveToNext()) {
                results.add(
                    com.willykez.liturgx.core.YearCycleEntry(
                        mwaka = c.getInt(0),
                        mzungukoWaDominika = c.getString(1).orEmpty(),
                        mzungukoWaWiki = c.getString(2).orEmpty(),
                    )
                )
            }
        }
        return results
    }
}
