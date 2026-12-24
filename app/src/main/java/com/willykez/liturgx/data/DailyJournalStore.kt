package com.willykez.liturgx.data

import android.content.Context
import java.time.LocalDate

/**
 * Persists a personal daily reflection / journal entry linked to each liturgical date
 * (ISO-8601 key "yyyy-MM-dd") using SharedPreferences.
 */
class DailyJournalStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("liturgx_daily_journal", Context.MODE_PRIVATE)

    fun getEntry(date: LocalDate): String? = getEntry(date.toString())

    fun getEntry(isoDate: String): String? = prefs.getString(contentKey(isoDate), null)

    fun saveEntry(date: LocalDate, text: String) = saveEntry(date.toString(), text)

    fun saveEntry(isoDate: String, text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) {
            deleteEntry(isoDate)
            return
        }
        val keys = entryKeys()
        prefs.edit()
            .putString(contentKey(isoDate), trimmed)
            .putStringSet(KEY_DATES, keys + isoDate)
            .apply()
    }

    fun deleteEntry(date: LocalDate) = deleteEntry(date.toString())

    fun deleteEntry(isoDate: String) {
        val keys = entryKeys()
        prefs.edit()
            .remove(contentKey(isoDate))
            .putStringSet(KEY_DATES, keys - isoDate)
            .apply()
    }

    fun allEntries(): List<Pair<LocalDate, String>> =
        entryKeys().mapNotNull { key ->
            val date = runCatching { LocalDate.parse(key) }.getOrNull() ?: return@mapNotNull null
            val text = getEntry(key)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            date to text
        }.sortedByDescending { it.first }

    fun allEntriesRaw(): Map<String, String> =
        entryKeys().mapNotNull { key -> getEntry(key)?.let { key to it } }.toMap()

    fun count(): Int = entryKeys().size

    fun mergeEntries(entries: Map<String, String>) {
        if (entries.isEmpty()) return
        val editor = prefs.edit()
        val updatedKeys = entryKeys().toMutableSet()
        entries.forEach { (iso, text) ->
            val trimmed = text.trim()
            if (trimmed.isNotEmpty()) {
                editor.putString(contentKey(iso), trimmed)
                updatedKeys += iso
            }
        }
        editor.putStringSet(KEY_DATES, updatedKeys).apply()
    }

    private fun entryKeys(): Set<String> = prefs.getStringSet(KEY_DATES, emptySet()) ?: emptySet()

    private fun contentKey(isoDate: String) = "journal_$isoDate"

    companion object {
        private const val KEY_DATES = "journal_dates"
    }
}
