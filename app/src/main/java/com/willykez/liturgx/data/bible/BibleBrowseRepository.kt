package com.willykez.liturgx.data.bible

import android.content.Context
import com.willykez.liturgx.core.AppLanguage

enum class Testament { AGANO_LA_KALE, DEUTEROKANONI, AGANO_JIPYA }

data class BibleBookInfo(
    val id: Int,
    val name: String,
    val swahiliName: String = name,
    val englishName: String = name,
    val chapterCount: Int,
    val testament: Testament,
    val isInSqlite: Boolean = true,
) {
    fun nameFor(lang: AppLanguage): String = when (lang) {
        AppLanguage.SW -> swahiliName
        AppLanguage.EN -> englishName
        AppLanguage.BOTH -> if (swahiliName == englishName) swahiliName else "$swahiliName / $englishName"
    }
}

data class ChapterLine(
    val position: Int,
    val isHeading: Boolean,
    val text: String,
)

/** Holds both Swahili and English text for one verse/heading in parallel SW+EN reader mode. */
data class ParallelChapterLine(
    val position: Int,
    val isHeading: Boolean,
    val swText: String,
    val enText: String?,
)

data class SearchResult(
    val bookId: Int,
    val bookName: String,
    val chapterNum: Int,
    val verseNum: Int,
    val text: String,
)

sealed class SearchScope {
    data object WholeBible : SearchScope()
    data object OldTestament : SearchScope()
    data object NewTestament : SearchScope()
    data class Book(val bookId: Int, val bookName: String) : SearchScope()
}

enum class SearchMode { PHRASE, ANY_WORD }

/**
 * Bilingual browsing and search over the full Catholic Bible catalog + optional SQLite DB.
 */
class BibleBrowseRepository(private val context: Context) {

    /** Returns the full 73-book Catholic catalog (using DB names/counts when available for the 66
     *  SQLite books, and keeping Deuterocanonical books visible for lectionary reference). */
    fun allBooks(lang: AppLanguage = AppLanguage.SW): List<BibleBookInfo> {
        val db = BibleDatabaseHelper.getDatabase(context)
        if (db == null) return BibleBooks.catalogAsBookInfo(lang)

        val dbMeta = mutableMapOf<Int, Pair<String, Int>>()
        db.rawQuery("SELECT _id, title, num FROM chapters ORDER BY _id", null).use { cursor ->
            while (cursor.moveToNext()) {
                dbMeta[cursor.getInt(0)] = cursor.getString(1) to cursor.getInt(2)
            }
        }
        return BibleBooks.CATHOLIC_CATALOG.map { cat ->
            val fromDb = dbMeta[cat.id]
            val swName = fromDb?.first ?: cat.swahiliName
            val chapters = fromDb?.second ?: cat.chapterCount
            BibleBookInfo(
                id = cat.id,
                name = when (lang) {
                    AppLanguage.SW -> swName
                    AppLanguage.EN -> cat.englishName
                    AppLanguage.BOTH -> if (swName == cat.englishName) swName else "$swName / ${cat.englishName}"
                },
                swahiliName = swName,
                englishName = cat.englishName,
                chapterCount = chapters,
                testament = cat.testament,
                isInSqlite = fromDb != null,
            )
        }
    }

    fun chapter(
        bookId: Int,
        chapterNum: Int,
        lang: AppLanguage = AppLanguage.SW,
    ): List<ChapterLine> {
        val db = BibleDatabaseHelper.getDatabase(context) ?: return emptyList()
        db.rawQuery(
            "SELECT position, head, text FROM texts WHERE chapter_id = ? AND chapter_num = ? ORDER BY rank",
            arrayOf(bookId.toString(), chapterNum.toString()),
        ).use { cursor ->
            val lines = mutableListOf<ChapterLine>()
            while (cursor.moveToNext()) {
                val raw = cursor.getString(2) ?: continue
                val isHeading = cursor.getInt(1) == 1
                val lineLang = if (isHeading) AppLanguage.SW else lang
                lines += ChapterLine(
                    position = cursor.getInt(0),
                    isHeading = isHeading,
                    text = BibleRepository.cleanVerseText(raw, lineLang),
                )
            }
            return lines
        }
    }

    /** Returns paired Swahili and English text for each row in a chapter for parallel reading. */
    fun chapterParallel(
        bookId: Int,
        chapterNum: Int,
    ): List<ParallelChapterLine> {
        val db = BibleDatabaseHelper.getDatabase(context) ?: return emptyList()
        db.rawQuery(
            "SELECT position, head, text FROM texts WHERE chapter_id = ? AND chapter_num = ? ORDER BY rank",
            arrayOf(bookId.toString(), chapterNum.toString()),
        ).use { cursor ->
            val lines = mutableListOf<ParallelChapterLine>()
            while (cursor.moveToNext()) {
                val raw = cursor.getString(2) ?: continue
                val isHeading = cursor.getInt(1) == 1
                val sw = BibleRepository.cleanVerseText(raw, AppLanguage.SW)
                val en = if (!isHeading && raw.contains("<br/>")) {
                    BibleRepository.cleanVerseText(raw, AppLanguage.EN).takeIf { it.isNotBlank() && it != sw }
                } else null
                lines += ParallelChapterLine(
                    position = cursor.getInt(0),
                    isHeading = isHeading,
                    swText = sw,
                    enText = en,
                )
            }
            return lines
        }
    }

    fun search(
        query: String,
        mode: SearchMode = SearchMode.PHRASE,
        scope: SearchScope = SearchScope.WholeBible,
        lang: AppLanguage = AppLanguage.SW,
        limit: Int = 100,
    ): List<SearchResult> {
        val term = query.trim()
        if (term.length < 2) return emptyList()

        val words = term.split(Regex("\\s+")).filter { it.isNotBlank() }
        val db = BibleDatabaseHelper.getDatabase(context) ?: return emptyList()

        val whereClauses = mutableListOf("t.head = 0")
        val args = mutableListOf<String>()

        when (mode) {
            SearchMode.PHRASE -> {
                whereClauses += "t.text LIKE ? ESCAPE '\\'"
                args += likePattern(term)
            }
            SearchMode.ANY_WORD -> {
                whereClauses += words.joinToString(" OR ", prefix = "(", postfix = ")") { "t.text LIKE ? ESCAPE '\\'" }
                words.forEach { args += likePattern(it) }
            }
        }

        when (scope) {
            is SearchScope.WholeBible -> {}
            is SearchScope.OldTestament -> whereClauses += "c.mode = 1"
            is SearchScope.NewTestament -> whereClauses += "c.mode = 2"
            is SearchScope.Book -> {
                whereClauses += "t.chapter_id = ?"
                args += scope.bookId.toString()
            }
        }

        args += (limit * 3).toString()

        db.rawQuery(
            """
            SELECT c.title, t.chapter_id, t.chapter_num, t.position, t.text
            FROM texts t
            JOIN chapters c ON c._id = t.chapter_id
            WHERE ${whereClauses.joinToString(" AND ")}
            ORDER BY t.chapter_id, t.chapter_num, t.position
            LIMIT ?
            """.trimIndent(),
            args.toTypedArray(),
        ).use { cursor ->
            val results = mutableListOf<SearchResult>()
            while (cursor.moveToNext() && results.size < limit) {
                val raw = cursor.getString(4) ?: continue
                val clean = BibleRepository.cleanVerseText(raw, lang)
                val matches = when (mode) {
                    SearchMode.PHRASE -> clean.contains(term, ignoreCase = true)
                    SearchMode.ANY_WORD -> words.any { clean.contains(it, ignoreCase = true) }
                }
                if (!matches) continue
                val bookId = cursor.getInt(1)
                results += SearchResult(
                    bookName = BibleBooks.displayNameForId(bookId, lang, cursor.getString(0)),
                    bookId = bookId,
                    chapterNum = cursor.getInt(2),
                    verseNum = cursor.getInt(3),
                    text = clean,
                )
            }
            return results
        }
    }

    fun verseAt(
        bookId: Int,
        chapterNum: Int,
        position: Int,
        lang: AppLanguage = AppLanguage.SW,
    ): String? {
        val db = BibleDatabaseHelper.getDatabase(context) ?: return null
        db.rawQuery(
            "SELECT text FROM texts WHERE chapter_id = ? AND chapter_num = ? AND position = ? AND head = 0 LIMIT 1",
            arrayOf(bookId.toString(), chapterNum.toString(), position.toString()),
        ).use { cursor ->
            return if (cursor.moveToFirst()) {
                BibleRepository.cleanVerseText(cursor.getString(0) ?: return null, lang)
            } else null
        }
    }

    fun resolveReference(query: String, lang: AppLanguage = AppLanguage.SW): SearchResult? {
        val trimmed = query.trim()
        val match = REFERENCE_PATTERN.matchEntire(trimmed) ?: return null
        val bookPart = match.groupValues[1].trim()
        val chapterNum = match.groupValues[2].toIntOrNull() ?: return null
        val verseNum = match.groupValues[3].toIntOrNull() ?: 1
        if (bookPart.isBlank()) return null

        val bookId = BibleBooks.resolveId(bookPart) ?: return null
        val book = allBooks(lang).firstOrNull { it.id == bookId } ?: return null
        if (chapterNum < 1 || chapterNum > book.chapterCount) return null

        val text = verseAt(book.id, chapterNum, verseNum, lang) ?: return null
        return SearchResult(
            bookId = book.id,
            bookName = book.nameFor(lang),
            chapterNum = chapterNum,
            verseNum = verseNum,
            text = text,
        )
    }

    private fun likePattern(term: String): String {
        val escaped = term.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_")
        return "%$escaped%"
    }

    companion object {
        private val REFERENCE_PATTERN = Regex("^(\\d?\\s?[\\p{L} .]+?)\\s+(\\d{1,3})(?::(\\d{1,3})(?:[-\u2013]\\d{1,3})?)?$")
    }
}
