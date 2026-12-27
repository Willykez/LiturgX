package com.willykez.liturgx.core

import androidx.compose.runtime.staticCompositionLocalOf

/** Supported UI & Scripture languages across LiturgX. */
enum class AppLanguage(val code: String, val label: String, val shortLabel: String) {
    SW("sw", "Kiswahili", "SW"),
    EN("en", "English", "EN"),
    BOTH("both", "SW + EN", "SW/EN");

    val isEnglish: Boolean get() = this == EN
    val isBilingual: Boolean get() = this == BOTH

    fun next(): AppLanguage = when (this) {
        SW -> EN
        EN -> BOTH
        BOTH -> SW
    }

    companion object {
        fun fromCode(code: String?): AppLanguage = when (code?.lowercase()) {
            "en" -> EN
            "both", "sw_en", "bilingual" -> BOTH
            else -> SW
        }
    }
}

/** Active language propagated via CompositionLocal so switching updates every screen instantly. */
val LocalAppLanguage = staticCompositionLocalOf { AppLanguage.SW }

/** Helper selecting Swahili, English, or dual bilingual copy cleanly. */
fun pickText(lang: AppLanguage, sw: String, en: String): String = when (lang) {
    AppLanguage.SW -> sw
    AppLanguage.EN -> en
    AppLanguage.BOTH -> if (sw == en) sw else "$sw \u00b7 $en"
}

/** Compact helper for tight single-line controls (bottom nav, narrow chips, short buttons). */
fun pickCompact(lang: AppLanguage, sw: String, en: String): String = when (lang) {
    AppLanguage.EN -> en
    else -> sw
}

/** Centralized UI copy dictionary for Swahili and English. */
object AppStrings {
    // Navigation (keep concise for bottom bar)
    fun tabToday(l: AppLanguage) = pickCompact(l, "Leo", "Today")
    fun tabCalendar(l: AppLanguage) = pickCompact(l, "Kalenda", "Calendar")
    fun tabBible(l: AppLanguage) = pickCompact(l, "Biblia", "Bible")
    fun tabSaints(l: AppLanguage) = pickCompact(l, "Watakatifu", "Saints")
    fun tabGuide(l: AppLanguage) = pickCompact(l, "Mwongozo", "Guide")

    // Common actions
    fun close(l: AppLanguage) = pickText(l, "Funga", "Close")
    fun back(l: AppLanguage) = pickText(l, "Rudi", "Back")
    fun save(l: AppLanguage) = pickText(l, "Hifadhi", "Save")
    fun saved(l: AppLanguage) = pickText(l, "Imehifadhiwa", "Saved")
    fun saving(l: AppLanguage) = pickText(l, "Inahifadhi...", "Saving...")
    fun share(l: AppLanguage) = pickText(l, "Shiriki", "Share")
    fun preparing(l: AppLanguage) = pickText(l, "Inaandaa...", "Preparing...")
    fun copy(l: AppLanguage) = pickText(l, "Nakili", "Copy")
    fun copied(l: AppLanguage, citation: String) = pickText(l, "Imenakiliwa: $citation", "Copied: $citation")
    fun clear(l: AppLanguage) = pickText(l, "Futa", "Clear")
    fun cancel(l: AppLanguage) = pickText(l, "Ghairi", "Cancel")
    fun confirm(l: AppLanguage) = pickText(l, "Thibitisha", "Confirm")
    fun go(l: AppLanguage) = pickText(l, "Nenda", "Go")
    fun remove(l: AppLanguage) = pickText(l, "Ondoa", "Remove")
    fun settings(l: AppLanguage) = pickText(l, "Mipangilio", "Settings")
    fun search(l: AppLanguage) = pickText(l, "Tafuta", "Search")
    fun all(l: AppLanguage) = pickText(l, "Wote", "All")
    fun noResults(l: AppLanguage) = pickText(l, "Hakuna matokeo", "No results")

    // Top bar
    fun streakDescription(l: AppLanguage, count: Int) =
        pickText(l, "Siku $count mfululizo", "$count-day streak")
    fun searchScripture(l: AppLanguage) = pickText(l, "Tafuta andiko", "Search Scripture")

    // Daily Readings & Home
    fun massReadings(l: AppLanguage) = when (l) {
        AppLanguage.BOTH -> "Masomo"
        else -> pickText(l, "Masomo ya Misa", "Mass Readings")
    }
    fun readDone(l: AppLanguage) = pickCompact(l, "Umesoma", "Read")
    fun markRead(l: AppLanguage) = pickCompact(l, "Nimemaliza", "Mark read")
    fun markReadDesc(l: AppLanguage, done: Boolean) =
        if (done) pickText(l, "Umesoma leo", "Completed today")
        else pickText(l, "Weka alama umesoma", "Mark as read")
    fun shareDayReadings(l: AppLanguage) = pickText(l, "Shiriki masomo ya siku", "Share day's readings")
    fun shareAsText(l: AppLanguage) = pickText(l, "Shiriki kama Maandishi", "Share as Text")
    fun shareAsImage(l: AppLanguage) = pickText(l, "Shiriki kama Picha", "Share as Image")
    fun saveAsPdf(l: AppLanguage) = pickText(l, "Hifadhi kama PDF", "Save as PDF")
    fun noReadingsTitle(l: AppLanguage) = pickText(l, "Hakuna masomo", "No readings")
    fun noReadingsBody(l: AppLanguage) = pickText(
        l,
        "Hamna masomo yaliyopatikana kwa siku hii kwenye hifadhidata.",
        "No readings were found for this date in the database.",
    )
    fun massPreface(l: AppLanguage) = pickText(l, "PREFASI YA MISA", "MASS PREFACE")
    fun optionalMemorial(l: AppLanguage, name: String) =
        pickText(l, "Ukumbusho wa hiari: $name", "Optional memorial: $name")
    fun upcomingFeasts(l: AppLanguage) = pickText(l, "Sikukuu Zinazokuja", "Upcoming Feasts")
    fun upcomingSaints(l: AppLanguage) = pickText(l, "Watakatifu Wanaokuja", "Upcoming Saints")
    fun yearCycleLabel(l: AppLanguage, year: String) = when (l) {
        AppLanguage.BOTH -> "Yr $year"
        else -> pickText(l, "Mwaka $year", "Year $year")
    }
    fun weekdayCycleLabel(l: AppLanguage, cycle: String) = when (l) {
        AppLanguage.BOTH -> "Cycle $cycle"
        else -> pickText(l, "Mzunguko $cycle", "Cycle $cycle")
    }
    fun readScripture(l: AppLanguage, expanded: Boolean) =
        if (expanded) pickText(l, "Funga andiko", "Hide passage")
        else pickText(l, "Soma andiko", "Read passage")
    fun listen(l: AppLanguage) = pickText(l, "Sikiliza", "Listen")
    fun stop(l: AppLanguage) = pickText(l, "Simamisha", "Stop")
    fun card(l: AppLanguage) = pickText(l, "Kadi", "Card")
    fun ttsUnavailable(l: AppLanguage) = pickText(
        l,
        "Kusoma kwa sauti hakupatikani kwenye kifaa hiki",
        "Text-to-speech is unavailable on this device",
    )
    fun shareCardTitle(l: AppLanguage) = pickText(l, "Kadi ya Somo", "Reading Card")
    fun dailyCardTitle(l: AppLanguage) = pickText(l, "Kadi ya Siku", "Daily Card")
    fun cardPaper(l: AppLanguage) = pickCompact(l, "Karatasi", "Paper")
    fun cardNight(l: AppLanguage) = pickCompact(l, "Usiku", "Night")
    fun cardFormatPrint(l: AppLanguage) = pickCompact(l, "Karatasi", "Print")
    fun cardFormatSquare(l: AppLanguage) = pickCompact(l, "Mraba", "Square")
    fun cardFormatStory(l: AppLanguage) = pickCompact(l, "Stori", "Story")
    fun dailyReadingsHeading(l: AppLanguage) = pickText(l, "MASOMO YA LEO", "TODAY'S READINGS")
    fun dailyReadingsFooter(l: AppLanguage) = pickText(l, "Masomo ya Kila Siku", "Daily Mass Readings")
    fun motto(l: AppLanguage) = pickCompact(l, "NENO \u00b7 IMANI \u00b7 MAISHA", "WORD \u00b7 FAITH \u00b7 LIFE")
    fun sentFrom(l: AppLanguage) = pickText(l, "Imetumwa kutoka LiturgX", "Shared from LiturgX")
    fun savedToPictures(l: AppLanguage) =
        pickText(l, "Imehifadhiwa kwenye Pictures/LiturgX", "Saved to Pictures/LiturgX")
    fun saveImageFailed(l: AppLanguage) =
        pickText(l, "Imeshindikana kuhifadhi picha", "Could not save image")
    fun prepareImageFailed(l: AppLanguage) =
        pickText(l, "Imeshindikana kuandaa picha", "Could not prepare image")
    fun savedToDownloads(l: AppLanguage) =
        pickText(l, "Imehifadhiwa kwenye Downloads/LiturgX", "Saved to Downloads/LiturgX")
    fun savePdfFailed(l: AppLanguage) =
        pickText(l, "Imeshindikana kuhifadhi PDF", "Could not save PDF")
    fun sharePdfFailed(l: AppLanguage) =
        pickText(l, "Imeshindikana kushiriki PDF", "Could not share PDF")
    fun pdfPreviewTitle(l: AppLanguage) = pickText(l, "Onyesho la PDF", "PDF Preview")
    fun pdfOpenFailed(l: AppLanguage) =
        pickText(l, "Imeshindikana kufungua PDF", "Could not open PDF")
    fun pdfPageFailed(l: AppLanguage) =
        pickText(l, "Imeshindikana kuonesha ukurasa huu", "Could not render this page")
    fun pageCounter(l: AppLanguage, current: Int, total: Int) =
        pickText(l, "Ukurasa $current / $total", "Page $current / $total")
    fun prevPage(l: AppLanguage) = pickText(l, "Ukurasa uliotangulia", "Previous page")
    fun nextPage(l: AppLanguage) = pickText(l, "Ukurasa unaofuata", "Next page")
    fun liturgicalColorLabel(l: AppLanguage) = pickText(l, "Rangi ya Liturujia", "Liturgical Color")

    // Calendar
    fun pickDate(l: AppLanguage) = pickText(l, "Chagua tarehe", "Pick date")
    fun prevMonth(l: AppLanguage) = pickText(l, "Mwezi uliopita", "Previous month")
    fun nextMonth(l: AppLanguage) = pickText(l, "Mwezi ujao", "Next month")

    // Saints
    fun searchSaintPlaceholder(l: AppLanguage) =
        pickText(l, "Tafuta mtakatifu au tarehe...", "Search saint or date...")
    fun noSaintsBody(l: AppLanguage) = pickText(
        l,
        "Jaribu jina lingine la mtakatifu au tarehe nyingine.",
        "Try a different saint name or date.",
    )
    fun filterSolemnity(l: AppLanguage) = pickText(l, "Sikukuu Kuu", "Solemnity")
    fun filterFeast(l: AppLanguage) = pickText(l, "Sikukuu", "Feast")
    fun filterMemorial(l: AppLanguage) = pickText(l, "Kumbukumbu", "Memorial")
    fun filterOptional(l: AppLanguage) = pickText(l, "Hiari", "Optional")
    fun saintBioToggle(l: AppLanguage, expanded: Boolean) =
        if (expanded) pickText(l, "Funga wasifu", "Hide biography")
        else pickText(l, "Soma wasifu", "Read biography")

    // Guide
    fun guideColors(l: AppLanguage) = pickText(l, "Rangi", "Colors")
    fun guidePrefaces(l: AppLanguage) = pickText(l, "Prefasi", "Prefaces")
    fun guideRanks(l: AppLanguage) = pickText(l, "Ngazi", "Ranks")
    fun guideCycles(l: AppLanguage) = pickText(l, "Miaka", "Cycles")
    fun guideColorsHeader(l: AppLanguage) =
        pickText(l, "Maana ya Rangi za Liturujia", "Liturgical Color Meanings")
    fun guideRanksHeader(l: AppLanguage) =
        pickText(l, "Mpangilio wa Vipaumbele", "Table of Precedence")
    fun guideCyclesHeader(l: AppLanguage) =
        pickText(l, "Mizunguko ya Miaka", "Lectionary Cycles")
    fun guideNow(l: AppLanguage) = pickText(l, "Sasa", "Now")
    fun guideCyclesNote(l: AppLanguage) = pickText(
        l,
        "Dominika hufuata mzunguko wa miaka mitatu (A, B, C) na siku za wiki hufuata mzunguko wa miaka miwili (I, II).",
        "Sundays follow a 3-year cycle (A, B, C) and weekdays follow a 2-year cycle (I, II).",
    )
    fun guideDatabaseNote(l: AppLanguage) = pickText(
        l,
        "Maelezo ya kina ya kiliturujia yametolewa moja kwa moja kutoka hifadhidata ya Misale ya Kiswahili.",
        "Detailed liturgical notes are sourced directly from the bundled Swahili Roman Missal database.",
    )

    // Bible Hub & Reader
    fun bibleBooksTab(l: AppLanguage) = pickCompact(l, "Vitabu", "Books")
    fun biblePlansTab(l: AppLanguage) = pickCompact(l, "Mipango", "Plans")
    fun bibleSavedTab(l: AppLanguage) = pickCompact(l, "Hifadhi", "Saved")
    fun bibleFilterAll(l: AppLanguage) = pickCompact(l, "Zote (73)", "All (73)")
    fun bibleOldTestament(l: AppLanguage) = pickText(l, "Agano la Kale", "Old Testament")
    fun bibleDeuterocanon(l: AppLanguage) = pickText(l, "Deuterokanoni", "Deuterocanon")
    fun bibleNewTestament(l: AppLanguage) = pickText(l, "Agano Jipya", "New Testament")
    fun bibleSearchBooksPlaceholder(l: AppLanguage) =
        pickText(l, "Tafuta kitabu cha Biblia...", "Filter Bible books...")
    fun bibleContinueReading(l: AppLanguage) = pickText(l, "Endelea Kusoma", "Continue Reading")
    fun bibleTodayReadings(l: AppLanguage) = pickText(l, "Masomo ya Leo", "Today's Readings")
    fun bibleChaptersLabel(l: AppLanguage, count: Int) =
        pickText(l, "Sura $count", "$count ch")
    fun bibleChooseChapter(l: AppLanguage) = pickText(l, "Chagua Sura", "Choose Chapter")
    fun bibleBackToBooks(l: AppLanguage) = pickText(l, "Rudi kwenye vitabu", "Back to books")
    fun bibleBackToChapters(l: AppLanguage) = pickText(l, "Rudi kwenye sura", "Back to chapters")
    fun biblePrevChapter(l: AppLanguage) = pickText(l, "Sura iliyopita", "Previous chapter")
    fun bibleNextChapter(l: AppLanguage) = pickText(l, "Sura ijayo", "Next chapter")
    fun bibleImportTitle(l: AppLanguage) = pickText(l, "Ingiza Maandishi ya Biblia", "Import Bible Text")
    fun bibleImportSubtitle(l: AppLanguage) = pickText(
        l,
        "Vinjari vitabu vyote 73 vya Biblia Katoliki sasa. Kuonyesha mistari kamili, utafutaji na alama, ingiza faili la bible_swahili.sqlite kutoka kifaa chako.",
        "Browse all 73 Catholic Bible books now. To unlock full verse text, search, and bookmarks, import a bible_swahili.sqlite file from your device.",
    )
    fun bibleImportButton(l: AppLanguage) = pickText(l, "Chagua Faili (.sqlite)", "Select File (.sqlite)")
    fun bibleImportSuccess(l: AppLanguage) = pickText(
        l,
        "Hifadhidata ya Biblia imeingizwa kikamilifu!",
        "Bible database imported successfully!",
    )
    fun bibleImportFailed(l: AppLanguage) = pickText(
        l,
        "Faili hili si hifadhidata sahihi ya Biblia (linahitaji majedwali ya chapters na texts).",
        "This file is not a valid Bible database (requires chapters and texts tables).",
    )
    fun bibleRemoveImported(l: AppLanguage) = pickText(l, "Ondoa Faili Lililoingizwa", "Remove Imported File")
    fun bibleTextNotLoadedTitle(l: AppLanguage) = pickText(
        l,
        "Maandishi hayajaingizwa bado",
        "Verse text not loaded yet",
    )
    fun bibleDeuterocanonNote(l: AppLanguage) = pickText(
        l,
        "Kitabu hiki ni cha Deuterokanoni (hakipo kwenye toleo la vitabu 66 la faili ya SQLite), lakini kimejumuishwa hapa kwa marejeo ya liturujia.",
        "This is a Deuterocanonical book (not included in the 66-book SQLite edition), shown here for Catholic lectionary reference.",
    )
    fun bibleSearchPlaceholder(l: AppLanguage) =
        pickText(l, "Tafuta neno au rejea (mf. Yohana 3:16)...", "Search word or ref (e.g. John 3:16)...")
    fun bibleWholeBible(l: AppLanguage) = pickText(l, "Biblia Yote", "Whole Bible")
    fun bibleBookScope(l: AppLanguage) = pickText(l, "Kitabu...", "Book...")
    fun biblePhraseMode(l: AppLanguage) = pickText(l, "Kifungu", "Exact phrase")
    fun bibleAnyWordMode(l: AppLanguage) = pickText(l, "Neno Lolote", "Any word")
    fun bibleRecentSearches(l: AppLanguage) = pickText(l, "Utafutaji wa Karibuni", "Recent Searches")
    fun bibleChooseBook(l: AppLanguage) = pickText(l, "Chagua Kitabu", "Choose Book")
    fun bibleGoTo(l: AppLanguage, ref: String) = pickText(l, "Nenda kwa $ref", "Go to $ref")
    fun bibleNoSearchHits(l: AppLanguage, query: String) =
        pickText(l, "Hakuna matokeo kwa \"$query\"", "No results for \"$query\"")
    fun bibleVersesSelected(l: AppLanguage, count: Int) =
        pickText(l, "Mistari $count imechaguliwa", "$count verses selected")
    fun bibleBookmark(l: AppLanguage, active: Boolean) =
        if (active) pickText(l, "Ondoa alama", "Remove bookmark") else pickText(l, "Weka alama", "Bookmark")
    fun bibleHighlight(l: AppLanguage, active: Boolean) =
        if (active) pickText(l, "Ondoa mwangaza", "Remove highlight") else pickText(l, "Angazia", "Highlight")
    fun bibleAddNote(l: AppLanguage) = pickText(l, "Ongeza dokezo", "Add note")
    fun bibleNoteTitle(l: AppLanguage) = pickText(l, "Dokezo", "Note")
    fun bibleNoteHint(l: AppLanguage) =
        pickText(l, "Andika dokezo lako kuhusu mstari huu...", "Write your note for this verse...")
    fun bibleSavedBookmarks(l: AppLanguage) = pickText(l, "Alama", "Bookmarks")
    fun bibleSavedHighlights(l: AppLanguage) = pickText(l, "Iliyoangaziwa", "Highlights")
    fun bibleSavedNotes(l: AppLanguage) = pickText(l, "Dokezo", "Notes")
    fun bibleEmptyBookmarks(l: AppLanguage) =
        pickText(l, "Bado hujaweka alama kwenye mstari wowote.", "You haven't bookmarked any verses yet.")
    fun bibleEmptyHighlights(l: AppLanguage) =
        pickText(l, "Bado hujaangazia mstari wowote.", "You haven't highlighted any verses yet.")
    fun bibleEmptyNotes(l: AppLanguage) =
        pickText(l, "Bado hujaandika dokezo lolote.", "You haven't written any notes yet.")
    fun bibleSavedNeedDb(l: AppLanguage) = pickText(
        l,
        "Ingiza faili la Biblia (.sqlite) kuona na kuhifadhi alama, mwangaza na dokezo.",
        "Import a Bible (.sqlite) file to view and save bookmarks, highlights, and notes.",
    )
    fun bibleScriptureLabel(l: AppLanguage) = pickText(l, "BIBLIA", "BIBLE")
    fun bibleVerseLabel(l: AppLanguage) = pickText(l, "Andiko", "Scripture")
    fun bibleChapterLabel(l: AppLanguage, ch: Int) = pickText(l, "Sura $ch", "Chapter $ch")
    fun bibleSearchNeedDb(l: AppLanguage) = pickText(
        l,
        "Ingiza hifadhidata ya Biblia (.sqlite) kutafuta maneno na mistari.",
        "Import a Bible (.sqlite) database to search verses and keywords.",
    )

    // Settings
    fun settingsSubtitle(l: AppLanguage) = pickText(
        l,
        "Lugha, mwonekano, ukumbusho na mila za jimbo",
        "Language, appearance, reminders & diocese customs",
    )
    fun sectionAppearance(l: AppLanguage) = pickText(l, "Mwonekano", "Appearance")
    fun languageLabel(l: AppLanguage) = pickText(l, "Lugha / Language", "Language / Lugha")
    fun themeLabel(l: AppLanguage) = pickText(l, "Mandhari", "Theme")
    fun textSizeLabel(l: AppLanguage) = pickText(l, "Ukubwa wa maandishi", "Text size")
    fun liturgicalBgTitle(l: AppLanguage) =
        pickText(l, "Rangi ya kiliturujia nyuma", "Liturgical background tint")
    fun liturgicalBgSubtitle(l: AppLanguage) =
        pickText(l, "Onyesha mwangaza mpole wa rangi ya siku", "Show a soft wash of the day's liturgical color")
    fun sectionReminders(l: AppLanguage) = pickText(l, "Ukumbusho", "Reminders")
    fun dailyReadingReminder(l: AppLanguage) = pickText(l, "Masomo ya kila siku", "Daily readings")
    fun dailyReadingReminderSub(l: AppLanguage) =
        pickText(l, "Arifa fupi ya masomo ya siku", "A gentle alert for today's Mass readings")
    fun readingTime(l: AppLanguage) = pickText(l, "Wakati wa masomo", "Readings time")
    fun verseReminder(l: AppLanguage) = pickText(l, "Neno la kila siku", "Daily verse")
    fun verseReminderSub(l: AppLanguage) =
        pickText(l, "Zaburi fupi ya kutafakari", "A short psalm verse to reflect on")
    fun verseTime(l: AppLanguage) = pickText(l, "Wakati wa neno", "Verse time")
    fun sectionRegion(l: AppLanguage) = pickText(l, "Jimbo Lako", "Regional Customs")
    fun epiphanyTitle(l: AppLanguage) =
        pickText(l, "Epifania ihamishiwe Dominika", "Transfer Epiphany to Sunday")
    fun epiphanySubtitle(l: AppLanguage) =
        pickText(l, "Dominika ya Jan 2\u20138 badala ya Jan 6", "Sunday between Jan 2\u20138 instead of Jan 6")
    fun thursdayTitle(l: AppLanguage) = pickText(l, "Shika Alhamisi", "Keep Thursday solemnities")
    fun thursdaySubtitle(l: AppLanguage) = pickText(
        l,
        "Kupaa na Fungu Takatifu vishikwe Alhamisi",
        "Keep Ascension & Corpus Christi on Thursday",
    )
    fun sectionBible(l: AppLanguage) = pickText(l, "Usomaji wa Biblia", "Bible Reading")
    fun verseNumbers(l: AppLanguage) = pickText(l, "Namba za mistari", "Verse numbers")
    fun fontStyle(l: AppLanguage) = pickText(l, "Aina ya maandishi", "Scripture typeface")
    fun fontSerif(l: AppLanguage) = pickText(l, "Klasiki", "Serif")
    fun fontSans(l: AppLanguage) = pickText(l, "Rahisi", "Sans")
    fun fontMono(l: AppLanguage) = pickText(l, "Namba", "Mono")
    fun paragraphMode(l: AppLanguage) = pickText(l, "Hali ya aya", "Paragraph mode")
    fun paragraphModeSub(l: AppLanguage) = pickText(
        l,
        "Onyesha kama kitabu badala ya mstari kwa mstari",
        "Flow verses together like a printed book",
    )
    fun clearBookmarks(l: AppLanguage) = pickText(l, "Futa alama", "Clear bookmarks")
    fun clearHighlights(l: AppLanguage) = pickText(l, "Futa iliyoangaziwa", "Clear highlights")
    fun clearNotes(l: AppLanguage) = pickText(l, "Futa dokezo", "Clear notes")
    fun savedCount(l: AppLanguage, n: Int) = pickText(l, "$n zimehifadhiwa", "$n saved")
    fun bibleDbRowTitle(l: AppLanguage, loaded: Boolean) =
        if (loaded) pickText(l, "Hifadhidata ya Biblia iko tayari", "Bible database ready")
        else pickText(l, "Ingiza hifadhidata ya Biblia", "Import Bible database")
    fun bibleDbRowSub(l: AppLanguage, loaded: Boolean) =
        if (loaded) pickText(l, "Gusa kubadilisha faili (.sqlite)", "Tap to replace file (.sqlite)")
        else pickText(l, "Chagua faili la bible_swahili.sqlite", "Pick a bible_swahili.sqlite file")
    fun sectionYearlyPdf(l: AppLanguage) =
        pickText(l, "Kalenda ya Mwaka (PDF)", "Yearly Lectionary (PDF)")
    fun pdfRefsOnly(l: AppLanguage) = pickText(l, "Marejeo", "References")
    fun pdfFullText(l: AppLanguage) = pickText(l, "Kamili", "Full text")
    fun yearlyPdfDesc(l: AppLanguage, year: Int) = pickText(
        l,
        "Dominika zote na Sikukuu Maalum za mwaka $year, tayari kuchapishwa au kushirikiwa.",
        "All Sundays and Solemnities of $year, ready to preview, print, or share.",
    )
    fun yearlyPdfButton(l: AppLanguage, year: Int) =
        pickText(l, "Fungua PDF ya $year", "Generate $year PDF")
    fun yearlyPdfGenerating(l: AppLanguage) = pickText(l, "Inatengeneza...", "Generating...")
    fun yearlyPdfError(l: AppLanguage) = pickText(
        l,
        "Imeshindikana kutengeneza PDF. Jaribu tena.",
        "Could not generate PDF. Please try again.",
    )
    fun sectionAbout(l: AppLanguage) = pickText(l, "Kuhusu", "About")
    fun aboutSubtitle(l: AppLanguage) = pickText(
        l,
        "Masomo ya Kila Siku kwa Kiswahili na Kiingereza \u2014 kalenda ya kiliturujia, Biblia, watakatifu na mwongozo wa liturujia.",
        "Daily Catholic Mass readings in Swahili & English \u2014 liturgical calendar, Bible hub, saints, and liturgical guide.",
    )

    // Parallel Reader, Focus Mode & Quick Picker
    fun enterFullscreen(l: AppLanguage) = pickText(l, "Soma bila usumbufu", "Distraction-free reader")
    fun exitFullscreen(l: AppLanguage) = pickText(l, "Onyesha menyu", "Show reader controls")
    fun quickJumpTitle(l: AppLanguage) = pickText(l, "Chagua Kitabu na Sura", "Quick Book & Chapter")
    fun parallelViewHint(l: AppLanguage) = pickText(l, "Kiswahili na Kiingereza sambamba", "Swahili & English parallel")
    fun readerTextPrefs(l: AppLanguage) = pickText(l, "Mipangilio ya maandishi", "Reading display")

    // Daily Reflection Journal
    fun reflectionEyebrow(l: AppLanguage) = pickText(l, "TAFAKARI YA SIKU", "DAILY REFLECTION")
    fun reflectionEmpty(l: AppLanguage) = pickText(
        l,
        "Andika tafakari, sala, au neno lililokugusa leo.",
        "Write a reflection, prayer, or verse that stayed with you today.",
    )
    fun reflectionHint(l: AppLanguage) = pickText(
        l,
        "Andika tafakari yako kwa tarehe hii...",
        "Write your reflection for this date...",
    )
    fun reflectionEdit(l: AppLanguage) = pickCompact(l, "Hariri", "Edit")
    fun reflectionWrite(l: AppLanguage) = pickCompact(l, "Andika", "Write")
    fun reflectionDelete(l: AppLanguage) = pickCompact(l, "Futa", "Delete")
    fun bibleSavedJournal(l: AppLanguage) = pickCompact(l, "Tafakari", "Journal")
    fun bibleEmptyJournal(l: AppLanguage) = pickText(
        l,
        "Bado hujaandika tafakari yoyote ya siku.",
        "You haven't written any daily reflections yet.",
    )

    // Reading Plans
    fun plansHeader(l: AppLanguage) = pickText(l, "Mipango ya Kusoma Biblia", "Bible Reading Plans")
    fun plansSubtitle(l: AppLanguage) = pickText(
        l,
        "Fuata ratiba fupi za Injili, Zaburi, na misimu ya liturujia.",
        "Follow guided tracks through the Gospels, Psalms, and liturgical seasons.",
    )
    fun planDayLabel(l: AppLanguage, day: Int) = pickCompact(l, "Siku $day", "Day $day")
    fun planProgress(l: AppLanguage, done: Int, total: Int) =
        pickCompact(l, "$done / $total zimeisha", "$done / $total done")
    fun planReset(l: AppLanguage) = pickCompact(l, "Anza upya", "Reset")
    fun planOpenChapter(l: AppLanguage) = pickCompact(l, "Soma", "Read")
    fun planCompleted(l: AppLanguage) = pickText(l, "Umekamilisha mpango huu!", "Plan completed!")

    // Backup & Restore
    fun sectionBackup(l: AppLanguage) = pickText(l, "Nakala ya Hifadhi", "Backup & Restore")
    fun backupExportTitle(l: AppLanguage) = pickText(l, "Hifadhi Nakala (.json)", "Export Backup (.json)")
    fun backupExportSub(l: AppLanguage) = pickText(
        l,
        "Alama, mwangaza, dokezo, tafakari na mipango",
        "Bookmarks, highlights, notes, reflections & plans",
    )
    fun backupRestoreTitle(l: AppLanguage) = pickText(l, "Rejesha Nakala (.json)", "Restore Backup (.json)")
    fun backupRestoreSub(l: AppLanguage) = pickText(
        l,
        "Unganisha data kutoka faili la nakala",
        "Merge saved data from a backup file",
    )
    fun backupExportSuccess(l: AppLanguage) =
        pickText(l, "Nakala imehifadhiwa kikamilifu!", "Backup exported successfully!")
    fun backupExportFailed(l: AppLanguage) =
        pickText(l, "Imeshindikana kuhifadhi nakala.", "Could not export backup.")
    fun backupRestoreSuccess(l: AppLanguage, count: Int) = pickText(
        l,
        "Vipengele $count vimerejeshwa!",
        "Restored $count items!",
    )
    fun backupRestoreFailed(l: AppLanguage) =
        pickText(l, "Faili hili si nakala sahihi ya LiturgX.", "Invalid LiturgX backup file.")

    // v1.2 — Entrance Antiphon, Commons of Saints, Transferred Solemnities & Metadata
    fun entranceAntiphon(l: AppLanguage) = pickText(l, "Wimbo wa Mwanzo", "Entrance Antiphon")
    fun transferredSolemnityBadge(l: AppLanguage) = pickText(l, "Sikukuu Iliyohamishwa", "Transferred Solemnity")
    fun transferredOutBadge(l: AppLanguage) = pickText(l, "Taarifa ya Uhamisho", "Transfer Notice")
    fun transferredFromLabel(l: AppLanguage, nominalDate: String) =
        pickText(l, "Kutoka $nominalDate", "From $nominalDate")
    fun commonOfSaintsEyebrow(l: AppLanguage) = pickText(l, "MISA YA KAWAIDA YA MTAKATIFU", "COMMON OF SAINTS")
    fun commonReadingsToggle(l: AppLanguage, expanded: Boolean) =
        if (expanded) pickText(l, "Funga masomo ya kawaida", "Hide common readings")
        else pickText(l, "Masomo ya kawaida", "Common readings")
    fun guideCommons(l: AppLanguage) = pickText(l, "Misa Kawaida", "Commons")
    fun guideCommonsHeader(l: AppLanguage) =
        pickText(l, "Misa za Kawaida za Watakatifu", "Commons of Saints")
    fun guideCommonsSubtitle(l: AppLanguage) = pickText(
        l,
        "Masomo ya kawaida yanayotumika kwa kumbukumbu au sikukuu za watakatifu wasio na masomo maalum.",
        "Standard readings used for memorials and feasts of saints without proper readings.",
    )
    fun guideAltOptionsLabel(l: AppLanguage) =
        pickText(l, "Machaguo mengine", "Alternative readings")
    fun saintsCountLabel(l: AppLanguage, count: Int) =
        pickText(l, "Watakatifu $count katika kalenda", "$count saints in calendar")
    fun lectionaryDataVersion(l: AppLanguage, version: String) =
        pickText(l, "Leksionari v$version", "Lectionary v$version")
    fun appVersionLabel(l: AppLanguage, version: String) =
        pickText(l, "Toleo la Programu v$version", "App Version v$version")
}

