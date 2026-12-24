package com.willykez.liturgx.data

import android.content.Context
import android.net.Uri
import com.willykez.liturgx.data.bible.BibleUserDataStore
import com.willykez.liturgx.data.bible.ReadingPlanStore
import org.json.JSONArray
import org.json.JSONObject

/**
 * Exports and non-destructively restores user-authored study data (bookmarks, highlights,
 * verse notes, daily reflections, and reading-plan progress) as a clean versioned JSON file
 * via Android's zero-permission Storage Access Framework.
 */
object UserDataBackupManager {

    private const val FORMAT_VERSION = 1

    fun buildBackupJson(context: Context): String {
        val bibleData = BibleUserDataStore(context)
        val journal = DailyJournalStore(context)
        val plans = ReadingPlanStore(context)

        val root = JSONObject().apply {
            put("app", "LiturgX")
            put("version", FORMAT_VERSION)
            put("exportedAt", System.currentTimeMillis())

            put("bookmarks", JSONArray(bibleData.allBookmarkKeys().sorted()))
            put("highlights", JSONArray(bibleData.allHighlightKeys().sorted()))

            val notesObj = JSONObject()
            bibleData.allNotes().forEach { (k, v) -> if (v.isNotBlank()) notesObj.put(k, v) }
            put("notes", notesObj)

            val journalObj = JSONObject()
            journal.allEntriesRaw().forEach { (k, v) -> if (v.isNotBlank()) journalObj.put(k, v) }
            put("journal", journalObj)

            val plansObj = JSONObject()
            plans.allProgress().forEach { (planId, days) ->
                plansObj.put(planId, JSONArray(days.sorted()))
            }
            put("plans", plansObj)
        }
        return root.toString(2)
    }

    fun exportToUri(context: Context, uri: Uri): Boolean = runCatching {
        val json = buildBackupJson(context)
        context.contentResolver.openOutputStream(uri)?.use { out ->
            out.write(json.toByteArray(Charsets.UTF_8))
        } ?: return false
        true
    }.getOrDefault(false)

    /** Merges backup entries into local stores and returns the number of items restored, or -1 if invalid. */
    fun restoreFromUri(context: Context, uri: Uri): Int = runCatching {
        val raw = context.contentResolver.openInputStream(uri)?.use { input ->
            input.readBytes().toString(Charsets.UTF_8)
        } ?: return -1

        val root = JSONObject(raw)
        if (!root.has("bookmarks") && !root.has("notes") && !root.has("journal") && !root.has("plans")) {
            return -1
        }

        val bibleData = BibleUserDataStore(context)
        val journal = DailyJournalStore(context)
        val plans = ReadingPlanStore(context)
        var restored = 0

        root.optJSONArray("bookmarks")?.let { arr ->
            for (i in 0 until arr.length()) {
                val key = arr.optString(i)
                if (key.isNotBlank()) {
                    bibleData.setBookmarked(key, true)
                    restored++
                }
            }
        }

        root.optJSONArray("highlights")?.let { arr ->
            for (i in 0 until arr.length()) {
                val key = arr.optString(i)
                if (key.isNotBlank()) {
                    bibleData.setHighlighted(key, true)
                    restored++
                }
            }
        }

        root.optJSONObject("notes")?.let { obj ->
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val text = obj.optString(k)
                if (k.isNotBlank() && text.isNotBlank()) {
                    bibleData.setNote(k, text)
                    restored++
                }
            }
        }

        root.optJSONObject("journal")?.let { obj ->
            val map = mutableMapOf<String, String>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val text = obj.optString(k)
                if (k.isNotBlank() && text.isNotBlank()) {
                    map[k] = text
                    restored++
                }
            }
            journal.mergeEntries(map)
        }

        root.optJSONObject("plans")?.let { obj ->
            val map = mutableMapOf<String, Set<Int>>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val planId = keys.next()
                val arr = obj.optJSONArray(planId) ?: continue
                val days = mutableSetOf<Int>()
                for (i in 0 until arr.length()) {
                    days += arr.optInt(i)
                }
                if (days.isNotEmpty()) {
                    map[planId] = days
                    restored += days.size
                }
            }
            plans.mergeProgress(map)
        }

        restored
    }.getOrDefault(-1)
}
