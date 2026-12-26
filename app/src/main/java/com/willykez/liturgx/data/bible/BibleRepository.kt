package com.willykez.liturgx.data.bible

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import com.willykez.liturgx.data.lectionary.CitationParser
import com.willykez.liturgx.data.lectionary.VersePart
import kotlin.math.abs

/**
 * One resolved verse: its chapter/number and cleaned display text.
 *
 * [startsNewRange] is true for the first verse of a new comma/semicolon-separated citation group
 * (e.g. each of "2-3", "4-5", "6-7", "8-9" in a Psalm citation is its own group) — this is what
 * lets the UI tell a genuine new "paragraph" apart from just the next verse in a continuous
 * passage. Every such boundary becomes a paragraph break in [BiblePassage.renderedText], the
 * same way a Bible naturally paragraphs at a new thought rather than stitching split-apart
 * citation groups into one run-on block with a "skipped text" marker in the middle of it.
 * [isPoetic] mirrors whether this verse is laid out as poetry in the source text (the bundled
 * Bible marks Psalms and poetic oracles with internal line breaks) — also used for rendering.
 * [part] is which portion of the verse the citation asked for — see [VersePart].
 */
data class BibleVerse(
    val chapter: Int,
    val verse: Int,
    val text: String,
    val startsNewRange: Boolean,
    val isPoetic: Boolean = false,
    val part: VersePart = VersePart.ALL
)

/** One verse with cleanly separated Kiswahili and English text for bilingual missal layouts. */
data class BilingualVerse(
    val chapter: Int,
    val verse: Int,
    val swahili: String,
    val english: String,
    val startsNewRange: Boolean,
    val isPoetic: Boolean = false,
)

data class BilingualPassage(
    val book: String,
    val citation: String,
    val verses: List<BilingualVerse>,
) {
    fun formatPlainText(): String = verses.joinToString("\n\n") { v ->
        if (v.english.isNotBlank() && v.english != v.swahili) {
            "${v.verse}. ${v.swahili}\n   ${v.english}"
        } else {
            "${v.verse}. ${v.swahili}"
        }
    }

    fun swahiliText(): String =
        BiblePassage(
            book = book,
            citation = citation,
            verses = verses.map {
                BibleVerse(it.chapter, it.verse, it.swahili, it.startsNewRange, it.isPoetic)
            },
            hasGaps = false,
        ).renderedText()

    fun englishText(): String =
        BiblePassage(
            book = book,
            citation = citation,
            verses = verses.map {
                BibleVerse(it.chapter, it.verse, it.english.ifBlank { it.swahili }, it.startsNewRange, it.isPoetic)
            },
            hasGaps = false,
        ).renderedText()
}

data class BiblePassage(
    val book: String,
    val citation: String,
    val verses: List<BibleVerse>,
    val hasGaps: Boolean
) {
    /**
     * The passage stitched into one readable block, the way a Bible naturally paragraphs:
     *  - Poetic verses (Psalms, poetic oracles) render one line per verse.
     *  - Every citation-group boundary (each comma-separated part of the citation) starts a new
     *    paragraph, whether or not the verse numbers are actually contiguous — a skipped verse
     *    or two doesn't get called out with a marker; it's just where one paragraph ends and the
     *    next begins, the same way a printed Bible doesn't visibly flag its own paragraphing.
     *  - Within a prose paragraph, [ScriptureLineBreaker] breaks each sentence onto its own
     *    line — a lighter version of the "sense line" layout printed lectionaries use, built
     *    from real sentence punctuation rather than the true editorial sense-line data (which
     *    this database doesn't carry for prose books).
     */
    fun renderedText(senseLines: Boolean = false): String {
        if (verses.isEmpty()) return ""

        val paragraphs = mutableListOf<StringBuilder>()
        var paragraphIsPoetic = false
        verses.forEach { v ->
            if (v.startsNewRange || paragraphs.isEmpty()) {
                paragraphs += StringBuilder(v.text)
                paragraphIsPoetic = v.isPoetic
            } else {
                val current = paragraphs.last()
                current.append(if (v.isPoetic || paragraphIsPoetic) '\n' else ' ')
                current.append(v.text)
                if (v.isPoetic) paragraphIsPoetic = true
            }
        }

        return paragraphs.joinToString("\n\n") { paragraph ->
            val text = paragraph.toString()
            // Already poetic (contains its own internal line breaks) -- leave the source's own
            // line structure alone rather than flattening or re-breaking stanzas.
            when {
                text.contains('\n') -> text
                senseLines -> ScriptureLineBreaker.toSenseLines(text)
                else -> ScriptureLineBreaker.toFlowingProse(text)
            }
        }
    }
}

/**
 * Resolves a Lectionary citation (e.g. "Mathayo 5:13-16") into its actual verse text from the
 * bundled Swahili Bible. This is the piece the reading engine adds on top of
 * [com.willykez.liturgx.data.LectionaryRepository]: that repository already knows *which*
 * citation belongs to a given liturgical day; this turns that citation into words on the page.
 *
 * [getPassage] is deliberately tolerant — it returns null when a citation can't be parsed, or
 * names a book this Bible edition doesn't contain (the Deuterocanonical books — Wisdom, Sirach,
 * Tobit, Judith, Baruch, 1–2 Maccabees — are absent from this 66-book database, and several of
 * those appear as First Readings in the Catholic lectionary). Callers should fall back to
 * showing just the citation text in that case, same as the app already did before this engine
 * existed.
 */
class BibleRepository(private val context: Context) {

    fun getPassage(
        citation: String,
        fallbackBook: String? = null,
        language: com.willykez.liturgx.core.AppLanguage = com.willykez.liturgx.core.AppLanguage.SW,
    ): BiblePassage? {
        val parsed = CitationParser.parseWithFallback(citation, fallbackBook) ?: return null
        val bookId = BibleBooks.resolveId(parsed.book) ?: return null

        val db = BibleDatabaseHelper.getDatabase(context) ?: return null
        val verses = mutableListOf<BibleVerse>()

        // Detect verses requested as both AB and CD (e.g. "Zaburi 98:1, 2-3ab, 3cd-4, 5-6")
        // so we split them cleanly at the midpoint instead of duplicating the whole verse.
        val partsByVerse = mutableMapOf<Pair<Int, Int>, MutableSet<VersePart>>()
        parsed.ranges.forEach { range ->
            val verseNumbers = range.verses().toList()
            verseNumbers.forEachIndexed { i, verseNum ->
                val part = when {
                    verseNumbers.size == 1 ->
                        if (range.startPart != VersePart.ALL) range.startPart else range.endPart
                    i == 0 -> range.startPart
                    i == verseNumbers.lastIndex -> range.endPart
                    else -> VersePart.ALL
                }
                partsByVerse.getOrPut(range.chapter to verseNum) { mutableSetOf() }.add(part)
            }
        }

        val emittedWholeOrText = mutableSetOf<Pair<Pair<Int, Int>, String>>()

        parsed.ranges.forEach { range ->
            val verseNumbers = range.verses().toList()
            var emittedInRange = false
            verseNumbers.forEachIndexed { i, verseNum ->
                val part = when {
                    verseNumbers.size == 1 ->
                        if (range.startPart != VersePart.ALL) range.startPart else range.endPart
                    i == 0 -> range.startPart
                    i == verseNumbers.lastIndex -> range.endPart
                    else -> VersePart.ALL
                }
                val key = range.chapter to verseNum
                val rawText = queryVerseText(db, bookId, range.chapter, verseNum, language) ?: return@forEachIndexed
                val isPoetic = rawText.contains('\n')
                val shouldSplitAbCd = partsByVerse[key]?.let { VersePart.AB in it && VersePart.CD in it } == true
                val displayText = splitVersePart(rawText, part, splitAbCd = shouldSplitAbCd).trim()
                if (displayText.isEmpty()) return@forEachIndexed

                // Prevent repeating an identical verse or clause when consecutive ranges overlap
                // (e.g. "2-3ab, 3cd-4" on a verse too short to split cleanly into distinct halves).
                if (!emittedWholeOrText.add(key to displayText)) return@forEachIndexed

                verses.add(
                    BibleVerse(
                        chapter = range.chapter,
                        verse = verseNum,
                        text = displayText,
                        startsNewRange = !emittedInRange,
                        isPoetic = isPoetic,
                        part = part
                    )
                )
                emittedInRange = true
            }
        }

        if (verses.isEmpty()) return null
        return BiblePassage(
            book = BibleBooks.displayNameForId(bookId, language, parsed.book),
            citation = parsed.canonicalCitation(),
            verses = verses,
            hasGaps = parsed.hasSkips()
        )
    }

    /**
     * Resolves a citation into cleanly separated Swahili + English verse pairs, applying the same
     * AB/CD split and duplicate guard used by [getPassage] so bilingual cards never mash lines
     * together or duplicate psalm verses.
     */
    fun getBilingualPassage(
        citation: String,
        fallbackBook: String? = null,
    ): BilingualPassage? {
        val parsed = CitationParser.parseWithFallback(citation, fallbackBook) ?: return null
        val bookId = BibleBooks.resolveId(parsed.book) ?: return null
        val db = BibleDatabaseHelper.getDatabase(context) ?: return null

        val partsByVerse = mutableMapOf<Pair<Int, Int>, MutableSet<VersePart>>()
        parsed.ranges.forEach { range ->
            val verseNumbers = range.verses().toList()
            verseNumbers.forEachIndexed { i, verseNum ->
                val part = when {
                    verseNumbers.size == 1 ->
                        if (range.startPart != VersePart.ALL) range.startPart else range.endPart
                    i == 0 -> range.startPart
                    i == verseNumbers.lastIndex -> range.endPart
                    else -> VersePart.ALL
                }
                partsByVerse.getOrPut(range.chapter to verseNum) { mutableSetOf() }.add(part)
            }
        }

        val emitted = mutableSetOf<Pair<Pair<Int, Int>, String>>()
        val result = mutableListOf<BilingualVerse>()

        parsed.ranges.forEach { range ->
            val verseNumbers = range.verses().toList()
            var emittedInRange = false
            verseNumbers.forEachIndexed { i, verseNum ->
                val part = when {
                    verseNumbers.size == 1 ->
                        if (range.startPart != VersePart.ALL) range.startPart else range.endPart
                    i == 0 -> range.startPart
                    i == verseNumbers.lastIndex -> range.endPart
                    else -> VersePart.ALL
                }
                val key = range.chapter to verseNum
                val raw = queryRawVerse(db, bookId, range.chapter, verseNum) ?: return@forEachIndexed
                val rawSw = stripMarkup(raw.substringBefore("<br/>"))
                val rawEn = if (raw.contains("<br/>")) stripMarkup(raw.substringAfter("<br/>")) else ""
                val isPoetic = rawSw.contains('\n') || rawEn.contains('\n')
                val shouldSplitAbCd = partsByVerse[key]?.let { VersePart.AB in it && VersePart.CD in it } == true
                val sw = splitVersePart(rawSw, part, splitAbCd = shouldSplitAbCd).trim()
                val en = if (rawEn.isNotBlank()) splitVersePart(rawEn, part, splitAbCd = shouldSplitAbCd).trim() else ""
                if (sw.isEmpty() || !emitted.add(key to sw)) return@forEachIndexed

                result.add(
                    BilingualVerse(
                        chapter = range.chapter,
                        verse = verseNum,
                        swahili = sw,
                        english = en,
                        startsNewRange = !emittedInRange,
                        isPoetic = isPoetic,
                    )
                )
                emittedInRange = true
            }
        }

        if (result.isEmpty()) return null
        return BilingualPassage(
            book = BibleBooks.displayNameForId(bookId, com.willykez.liturgx.core.AppLanguage.BOTH, parsed.book),
            citation = parsed.canonicalCitation(),
            verses = result,
        )
    }

    private fun queryRawVerse(db: SQLiteDatabase, bookId: Int, chapter: Int, verse: Int): String? {
        db.rawQuery(
            "SELECT text FROM texts WHERE chapter_id = ? AND chapter_num = ? AND position = ? AND head = 0 LIMIT 1",
            arrayOf(bookId.toString(), chapter.toString(), verse.toString())
        ).use { cursor ->
            if (!cursor.moveToFirst()) return null
            return cursor.getString(0)
        }
    }

    private fun queryVerseText(
        db: SQLiteDatabase,
        bookId: Int,
        chapter: Int,
        verse: Int,
        language: com.willykez.liturgx.core.AppLanguage,
    ): String? {
        db.rawQuery(
            "SELECT text FROM texts WHERE chapter_id = ? AND chapter_num = ? AND position = ? AND head = 0 LIMIT 1",
            arrayOf(bookId.toString(), chapter.toString(), verse.toString())
        ).use { cursor ->
            if (!cursor.moveToFirst()) return null
            val raw = cursor.getString(0) ?: return null
            return cleanVerseText(raw, language)
        }
    }

    companion object {
        /**
         * Each row in `bible_swahili.sqlite` carries `"<Swahili text> <br/><i><English text></i>"`.
         * Bare `<br>` tags inside the Swahili portion represent poetic line breaks and are preserved.
         * When [language] is English and an English tail exists after `<br/>`, return it cleanly;
         * otherwise fall back gracefully to the Swahili portion.
         */
        fun cleanVerseText(
            raw: String,
            language: com.willykez.liturgx.core.AppLanguage = com.willykez.liturgx.core.AppLanguage.SW,
        ): String {
            if (language == com.willykez.liturgx.core.AppLanguage.BOTH && raw.contains("<br/>")) {
                val sw = stripMarkup(raw.substringBefore("<br/>"))
                val en = stripMarkup(raw.substringAfter("<br/>"))
                return if (en.isNotBlank() && en != sw) "$sw\n$en" else sw
            }
            val selectedPart = if (language == com.willykez.liturgx.core.AppLanguage.EN && raw.contains("<br/>")) {
                val tail = raw.substringAfter("<br/>")
                val cleanedTail = stripMarkup(tail)
                if (cleanedTail.isNotBlank()) return cleanedTail
                raw.substringBefore("<br/>")
            } else {
                raw.substringBefore("<br/>")
            }
            return stripMarkup(selectedPart)
        }

        private fun stripMarkup(part: String): String {
            val withLineBreaks = part.replace(Regex("""<br\s*/?>"""), "\n")
            val noTags = withLineBreaks.replace(Regex("<[^>]*>"), "")
            return noTags
                .replace("&amp;", "&")
                .replace("&quot;", "\"")
                .replace("&apos;", "'")
                .lineSequence()
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .joinToString("\n")
        }

        /**
         * Best-effort trim of a whole verse's text down to its "a" or "b" half. The database has
         * no sub-verse boundaries (see [VersePart]), so this is a heuristic, not exact data:
         *  - If the verse is poetic with exactly one internal line break, that break IS the
         *    a/b boundary almost always (a Psalm verse's two parallel lines).
         *  - Otherwise, split at sentence boundaries if there's more than one sentence, or at
         *    comma/semicolon clause boundaries as a last resort — choosing whichever split point
         *    lands closest to the middle of the verse, since the Lectionary's "a"/"b" split is
         *    always roughly a half, not an exact character count.
         * [VersePart.AB] (and [VersePart.ALL]) return the full text unchanged — "ab" means both
         * halves were selected, which is the whole verse anyway.
         */
        private fun splitVersePart(
            text: String,
            part: VersePart,
            splitAbCd: Boolean = false,
        ): String {
            val treatAsFirstHalf = part == VersePart.A || (splitAbCd && part == VersePart.AB)
            val treatAsSecondHalf = part == VersePart.B || part == VersePart.CD
            if (!treatAsFirstHalf && !treatAsSecondHalf) return text

            val lines = text.split("\n").map { it.trim() }.filter { it.isNotEmpty() }
            val clauses: List<String> = when {
                lines.size >= 2 -> lines
                else -> {
                    val bySentence = splitClauses(text, Regex("""(?<=[.!?])\s+"""))
                    if (bySentence.size >= 2) bySentence else splitClauses(text, Regex("""(?<=[,;])\s+"""))
                }
            }
            if (clauses.size < 2) return text

            val lengths = clauses.map { it.length }
            val total = lengths.sum()
            var cumulative = 0
            var splitIndex = 1
            var bestDiff = Int.MAX_VALUE
            for (i in 1 until clauses.size) {
                cumulative += lengths[i - 1]
                val diff = abs(cumulative - total / 2)
                if (diff < bestDiff) {
                    bestDiff = diff
                    splitIndex = i
                }
            }

            val selected = if (treatAsFirstHalf) clauses.subList(0, splitIndex) else clauses.subList(splitIndex, clauses.size)
            val joiner = if (lines.size >= 2) "\n" else " "
            return closeClause(selected.joinToString(joiner))
        }

        private fun splitClauses(text: String, delimiter: Regex): List<String> =
            text.split(delimiter).map { it.trim() }.filter { it.isNotEmpty() }

        /** A trimmed-down clause reads as a standalone excerpt, so it should end like a sentence. */
        private fun closeClause(text: String): String {
            val trimmed = text.trim()
            if (trimmed.isEmpty()) return trimmed
            return if (trimmed.last() in ".!?") trimmed else trimmed.trimEnd(',', ';', ':') + "."
        }
    }
}
