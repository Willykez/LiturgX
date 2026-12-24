package com.willykez.liturgx.data.bible

import com.willykez.liturgx.core.AppLanguage

/** Static metadata for all 73 Catholic Bible books so the Bible tab works meaningfully
 *  even before a SQLite verse database is imported, and powers bilingual Swahili/English names. */
data class BibleCatalogBook(
    val id: Int,
    val swahiliName: String,
    val englishName: String,
    val chapterCount: Int,
    val testament: Testament,
    val isInSqlite66: Boolean = true,
) {
    fun nameFor(lang: AppLanguage): String = when (lang) {
        AppLanguage.SW -> swahiliName
        AppLanguage.EN -> englishName
        AppLanguage.BOTH -> if (swahiliName == englishName) swahiliName else "$swahiliName / $englishName"
    }
}

object BibleBooks {

    /** Complete 73-book Catholic Bible catalog. IDs 8022..8087 match bible_swahili.sqlite exactly.
     *  Deuterocanonical books use synthetic IDs 9001..9007 so they never collide with SQLite rows. */
    val CATHOLIC_CATALOG: List<BibleCatalogBook> = listOf(
        // Old Testament (39 protocanonical books)
        BibleCatalogBook(8022, "Mwanzo", "Genesis", 50, Testament.AGANO_LA_KALE),
        BibleCatalogBook(8023, "Kutoka", "Exodus", 40, Testament.AGANO_LA_KALE),
        BibleCatalogBook(8024, "Mambo ya Walawi", "Leviticus", 27, Testament.AGANO_LA_KALE),
        BibleCatalogBook(8025, "Hesabu", "Numbers", 36, Testament.AGANO_LA_KALE),
        BibleCatalogBook(8026, "Kumbukumbu la Torati", "Deuteronomy", 34, Testament.AGANO_LA_KALE),
        BibleCatalogBook(8027, "Yoshua", "Joshua", 24, Testament.AGANO_LA_KALE),
        BibleCatalogBook(8028, "Waamuzi", "Judges", 21, Testament.AGANO_LA_KALE),
        BibleCatalogBook(8029, "Ruthu", "Ruth", 4, Testament.AGANO_LA_KALE),
        BibleCatalogBook(8030, "1 Samweli", "1 Samuel", 31, Testament.AGANO_LA_KALE),
        BibleCatalogBook(8031, "2 Samweli", "2 Samuel", 24, Testament.AGANO_LA_KALE),
        BibleCatalogBook(8032, "1 Wafalme", "1 Kings", 22, Testament.AGANO_LA_KALE),
        BibleCatalogBook(8033, "2 Wafalme", "2 Kings", 25, Testament.AGANO_LA_KALE),
        BibleCatalogBook(8034, "1 Mambo ya Nyakati", "1 Chronicles", 29, Testament.AGANO_LA_KALE),
        BibleCatalogBook(8035, "2 Mambo ya Nyakati", "2 Chronicles", 36, Testament.AGANO_LA_KALE),
        BibleCatalogBook(8036, "Ezra", "Ezra", 10, Testament.AGANO_LA_KALE),
        BibleCatalogBook(8037, "Nehemia", "Nehemiah", 13, Testament.AGANO_LA_KALE),
        BibleCatalogBook(8038, "Esta", "Esther", 10, Testament.AGANO_LA_KALE),
        BibleCatalogBook(8039, "Ayubu", "Job", 42, Testament.AGANO_LA_KALE),
        BibleCatalogBook(8040, "Zaburi", "Psalms", 150, Testament.AGANO_LA_KALE),
        BibleCatalogBook(8041, "Mithali", "Proverbs", 31, Testament.AGANO_LA_KALE),
        BibleCatalogBook(8042, "Mhubiri", "Ecclesiastes", 12, Testament.AGANO_LA_KALE),
        BibleCatalogBook(8043, "Wimbo ulio Bora", "Song of Songs", 8, Testament.AGANO_LA_KALE),
        BibleCatalogBook(8044, "Isaya", "Isaiah", 66, Testament.AGANO_LA_KALE),
        BibleCatalogBook(8045, "Yeremia", "Jeremiah", 52, Testament.AGANO_LA_KALE),
        BibleCatalogBook(8046, "Maombolezo", "Lamentations", 5, Testament.AGANO_LA_KALE),
        BibleCatalogBook(8047, "Ezekieli", "Ezekiel", 48, Testament.AGANO_LA_KALE),
        BibleCatalogBook(8048, "Danieli", "Daniel", 12, Testament.AGANO_LA_KALE),
        BibleCatalogBook(8049, "Hosea", "Hosea", 14, Testament.AGANO_LA_KALE),
        BibleCatalogBook(8050, "Yoeli", "Joel", 3, Testament.AGANO_LA_KALE),
        BibleCatalogBook(8051, "Amosi", "Amos", 9, Testament.AGANO_LA_KALE),
        BibleCatalogBook(8052, "Obadia", "Obadiah", 1, Testament.AGANO_LA_KALE),
        BibleCatalogBook(8053, "Yona", "Jonah", 4, Testament.AGANO_LA_KALE),
        BibleCatalogBook(8054, "Mika", "Micah", 7, Testament.AGANO_LA_KALE),
        BibleCatalogBook(8055, "Nahumu", "Nahum", 3, Testament.AGANO_LA_KALE),
        BibleCatalogBook(8056, "Habakuki", "Habakkuk", 3, Testament.AGANO_LA_KALE),
        BibleCatalogBook(8057, "Sefania", "Zephaniah", 3, Testament.AGANO_LA_KALE),
        BibleCatalogBook(8058, "Hagai", "Haggai", 2, Testament.AGANO_LA_KALE),
        BibleCatalogBook(8059, "Zekaria", "Zechariah", 14, Testament.AGANO_LA_KALE),
        BibleCatalogBook(8060, "Malaki", "Malachi", 4, Testament.AGANO_LA_KALE),

        // Deuterocanonical books (7 Catholic canon books)
        BibleCatalogBook(9001, "Tobiti", "Tobit", 14, Testament.DEUTEROKANONI, isInSqlite66 = false),
        BibleCatalogBook(9002, "Yudithi", "Judith", 16, Testament.DEUTEROKANONI, isInSqlite66 = false),
        BibleCatalogBook(9003, "1 Wamakabayo", "1 Maccabees", 16, Testament.DEUTEROKANONI, isInSqlite66 = false),
        BibleCatalogBook(9004, "2 Wamakabayo", "2 Maccabees", 15, Testament.DEUTEROKANONI, isInSqlite66 = false),
        BibleCatalogBook(9005, "Hekima", "Wisdom", 19, Testament.DEUTEROKANONI, isInSqlite66 = false),
        BibleCatalogBook(9006, "Yoshua bin Sira", "Sirach", 51, Testament.DEUTEROKANONI, isInSqlite66 = false),
        BibleCatalogBook(9007, "Baruku", "Baruch", 6, Testament.DEUTEROKANONI, isInSqlite66 = false),

        // New Testament (27 books)
        BibleCatalogBook(8061, "Mathayo", "Matthew", 28, Testament.AGANO_JIPYA),
        BibleCatalogBook(8062, "Marko", "Mark", 16, Testament.AGANO_JIPYA),
        BibleCatalogBook(8063, "Luka", "Luke", 24, Testament.AGANO_JIPYA),
        BibleCatalogBook(8064, "Yohana", "John", 21, Testament.AGANO_JIPYA),
        BibleCatalogBook(8065, "Matendo ya Mitume", "Acts", 28, Testament.AGANO_JIPYA),
        BibleCatalogBook(8066, "Warumi", "Romans", 16, Testament.AGANO_JIPYA),
        BibleCatalogBook(8067, "1 Wakorintho", "1 Corinthians", 16, Testament.AGANO_JIPYA),
        BibleCatalogBook(8068, "2 Wakorintho", "2 Corinthians", 13, Testament.AGANO_JIPYA),
        BibleCatalogBook(8069, "Wagalatia", "Galatians", 6, Testament.AGANO_JIPYA),
        BibleCatalogBook(8070, "Waefeso", "Ephesians", 6, Testament.AGANO_JIPYA),
        BibleCatalogBook(8071, "Wafilipi", "Philippians", 4, Testament.AGANO_JIPYA),
        BibleCatalogBook(8072, "Wakolosai", "Colossians", 4, Testament.AGANO_JIPYA),
        BibleCatalogBook(8073, "1 Wathesalonike", "1 Thessalonians", 5, Testament.AGANO_JIPYA),
        BibleCatalogBook(8074, "2 Wathesalonike", "2 Thessalonians", 3, Testament.AGANO_JIPYA),
        BibleCatalogBook(8075, "1 Timotheo", "1 Timothy", 6, Testament.AGANO_JIPYA),
        BibleCatalogBook(8076, "2 Timotheo", "2 Timothy", 4, Testament.AGANO_JIPYA),
        BibleCatalogBook(8077, "Tito", "Titus", 3, Testament.AGANO_JIPYA),
        BibleCatalogBook(8078, "Filemoni", "Philemon", 1, Testament.AGANO_JIPYA),
        BibleCatalogBook(8079, "Waebrania", "Hebrews", 13, Testament.AGANO_JIPYA),
        BibleCatalogBook(8080, "Yakobo", "James", 5, Testament.AGANO_JIPYA),
        BibleCatalogBook(8081, "1 Petro", "1 Peter", 5, Testament.AGANO_JIPYA),
        BibleCatalogBook(8082, "2 Petro", "2 Peter", 3, Testament.AGANO_JIPYA),
        BibleCatalogBook(8083, "1 Yohana", "1 John", 5, Testament.AGANO_JIPYA),
        BibleCatalogBook(8084, "2 Yohana", "2 John", 1, Testament.AGANO_JIPYA),
        BibleCatalogBook(8085, "3 Yohana", "3 John", 1, Testament.AGANO_JIPYA),
        BibleCatalogBook(8086, "Yuda", "Jude", 1, Testament.AGANO_JIPYA),
        BibleCatalogBook(8087, "Ufunuo wa Yohana", "Revelation", 22, Testament.AGANO_JIPYA),
    )

    private val CATALOG_BY_ID: Map<Int, BibleCatalogBook> = CATHOLIC_CATALOG.associateBy { it.id }

    private val ID_BY_CANONICAL: Map<String, Int> =
        CATHOLIC_CATALOG.filter { it.isInSqlite66 }.associate { it.englishName.lowercase() to it.id }

    private val CATALOG_ID_BY_CANONICAL: Map<String, Int> =
        CATHOLIC_CATALOG.associate { it.englishName.lowercase() to it.id }

    private val ALIASES: Map<String, String> = buildMap {
        fun alias(vararg forms: String, canonical: String) {
            forms.forEach { put(it.lowercase(), canonical) }
        }
        alias("gn", "gen", "genesis", canonical = "genesis")
        alias("ex", "exo", "exodus", canonical = "exodus")
        alias("lv", "lev", "leviticus", canonical = "leviticus")
        alias("nm", "num", "numbers", canonical = "numbers")
        alias("dt", "deut", "deuteronomy", canonical = "deuteronomy")
        alias("jos", "josh", "joshua", canonical = "joshua")
        alias("jgs", "judg", "judges", canonical = "judges")
        alias("ru", "ruth", canonical = "ruth")
        alias("1 sm", "1sam", "1 samuel", "i samuel", canonical = "1 samuel")
        alias("2 sm", "2sam", "2 samuel", "ii samuel", canonical = "2 samuel")
        alias("1 kgs", "1kings", "1 kings", "i kings", canonical = "1 kings")
        alias("2 kgs", "2kings", "2 kings", "ii kings", canonical = "2 kings")
        alias("1 chr", "1chronicles", "1 chronicles", canonical = "1 chronicles")
        alias("2 chr", "2chronicles", "2 chronicles", canonical = "2 chronicles")
        alias("ezr", "ezra", canonical = "ezra")
        alias("neh", "nehemiah", canonical = "nehemiah")
        alias("est", "esther", canonical = "esther")
        alias("jb", "job", canonical = "job")
        alias("ps", "psa", "psalm", "psalms", canonical = "psalms")
        alias("prv", "prov", "proverbs", canonical = "proverbs")
        alias("eccl", "eccles", "ecclesiastes", "qoheleth", canonical = "ecclesiastes")
        alias("sg", "song", "song of songs", "song of solomon", "canticle of canticles", canonical = "song of songs")
        alias("is", "isa", "isaiah", canonical = "isaiah")
        alias("jer", "jeremiah", canonical = "jeremiah")
        alias("lam", "lamentations", canonical = "lamentations")
        alias("ez", "ezek", "ezekiel", canonical = "ezekiel")
        alias("dn", "dan", "daniel", canonical = "daniel")
        alias("hos", "hosea", canonical = "hosea")
        alias("jl", "joel", canonical = "joel")
        alias("am", "amos", canonical = "amos")
        alias("ob", "obad", "obadiah", canonical = "obadiah")
        alias("jon", "jonah", canonical = "jonah")
        alias("mi", "mic", "micah", canonical = "micah")
        alias("na", "nah", "nahum", canonical = "nahum")
        alias("hb", "hab", "habakkuk", canonical = "habakkuk")
        alias("zep", "zeph", "zephaniah", canonical = "zephaniah")
        alias("hg", "hag", "haggai", canonical = "haggai")
        alias("zec", "zech", "zechariah", canonical = "zechariah")
        alias("mal", "malachi", canonical = "malachi")
        alias("mt", "matt", "matthew", canonical = "matthew")
        alias("mk", "mark", canonical = "mark")
        alias("lk", "luke", canonical = "luke")
        alias("jn", "john", canonical = "john")
        alias("acts", "ac", "acts of the apostles", canonical = "acts")
        alias("rom", "romans", canonical = "romans")
        alias("1 cor", "1corinthians", "1 corinthians", canonical = "1 corinthians")
        alias("2 cor", "2corinthians", "2 corinthians", canonical = "2 corinthians")
        alias("gal", "galatians", canonical = "galatians")
        alias("eph", "ephesians", canonical = "ephesians")
        alias("phil", "philippians", canonical = "philippians")
        alias("col", "colossians", canonical = "colossians")
        alias("1 thess", "1thessalonians", "1 thessalonians", canonical = "1 thessalonians")
        alias("2 thess", "2thessalonians", "2 thessalonians", canonical = "2 thessalonians")
        alias("1 tim", "1timothy", "1 timothy", canonical = "1 timothy")
        alias("2 tim", "2timothy", "2 timothy", canonical = "2 timothy")
        alias("ti", "tit", "titus", canonical = "titus")
        alias("phlm", "philem", "philemon", canonical = "philemon")
        alias("heb", "hebrews", canonical = "hebrews")
        alias("jas", "james", canonical = "james")
        alias("1 pt", "1peter", "1 peter", canonical = "1 peter")
        alias("2 pt", "2peter", "2 peter", canonical = "2 peter")
        alias("1 jn", "1john", "1 john", canonical = "1 john")
        alias("2 jn", "2john", "2 john", canonical = "2 john")
        alias("3 jn", "3john", "3 john", canonical = "3 john")
        alias("jude", canonical = "jude")
        alias("rv", "rev", "revelation", "apocalypse", canonical = "revelation")

        // Deuterocanon aliases
        alias("tb", "tob", "tobit", "tobiti", canonical = "tobit")
        alias("jdt", "judith", "yudithi", canonical = "judith")
        alias("1 mc", "1 macc", "1 maccabees", "1 wamakabayo", canonical = "1 maccabees")
        alias("2 mc", "2 macc", "2 maccabees", "2 wamakabayo", canonical = "2 maccabees")
        alias("ws", "wis", "wisdom", "hekima", "hekima ya sulemani", canonical = "wisdom")
        alias("sir", "sirach", "ecclesiasticus", "yoshua bin sira", "sira", canonical = "sirach")
        alias("bar", "baruch", "baruku", canonical = "baruch")

        // Swahili Union Version aliases
        alias("mwanzo", canonical = "genesis")
        alias("kutoka", canonical = "exodus")
        alias("mambo ya walawi", "walawi", canonical = "leviticus")
        alias("hesabu", canonical = "numbers")
        alias("kumbukumbu la torati", "kumbukumbu", canonical = "deuteronomy")
        alias("yoshua", canonical = "joshua")
        alias("waamuzi", canonical = "judges")
        alias("ruthu", canonical = "ruth")
        alias("1 samweli", canonical = "1 samuel")
        alias("2 samweli", canonical = "2 samuel")
        alias("1 wafalme", canonical = "1 kings")
        alias("2 wafalme", canonical = "2 kings")
        alias("1 mambo ya nyakati", canonical = "1 chronicles")
        alias("2 mambo ya nyakati", canonical = "2 chronicles")
        alias("nehemia", canonical = "nehemiah")
        alias("esta", canonical = "esther")
        alias("ayubu", canonical = "job")
        alias("zaburi", canonical = "psalms")
        alias("mithali", canonical = "proverbs")
        alias("mhubiri", canonical = "ecclesiastes")
        alias("wimbo ulio bora", "wimbo wa sulemani", canonical = "song of songs")
        alias("isaya", canonical = "isaiah")
        alias("yeremia", canonical = "jeremiah")
        alias("maombolezo", canonical = "lamentations")
        alias("ezekieli", canonical = "ezekiel")
        alias("danieli", canonical = "daniel")
        alias("hosea", canonical = "hosea")
        alias("yoeli", canonical = "joel")
        alias("amosi", canonical = "amos")
        alias("obadia", canonical = "obadiah")
        alias("yona", canonical = "jonah")
        alias("mika", canonical = "micah")
        alias("nahumu", canonical = "nahum")
        alias("habakuki", canonical = "habakkuk")
        alias("sefania", canonical = "zephaniah")
        alias("hagai", canonical = "haggai")
        alias("zekaria", canonical = "zechariah")
        alias("malaki", canonical = "malachi")
        alias("mathayo", canonical = "matthew")
        alias("marko", canonical = "mark")
        alias("luka", canonical = "luke")
        alias("yohana", canonical = "john")
        alias("matendo ya mitume", "matendo", canonical = "acts")
        alias("warumi", canonical = "romans")
        alias("1 wakorintho", canonical = "1 corinthians")
        alias("2 wakorintho", canonical = "2 corinthians")
        alias("wagalatia", canonical = "galatians")
        alias("waefeso", canonical = "ephesians")
        alias("wafilipi", canonical = "philippians")
        alias("wakolosai", canonical = "colossians")
        alias("1 wathesalonike", canonical = "1 thessalonians")
        alias("2 wathesalonike", canonical = "2 thessalonians")
        alias("1 timotheo", canonical = "1 timothy")
        alias("2 timotheo", canonical = "2 timothy")
        alias("tito", canonical = "titus")
        alias("filemoni", canonical = "philemon")
        alias("waebrania", canonical = "hebrews")
        alias("yakobo", canonical = "james")
        alias("1 petro", canonical = "1 peter")
        alias("2 petro", canonical = "2 peter")
        alias("1 yohana", canonical = "1 john")
        alias("2 yohana", canonical = "2 john")
        alias("3 yohana", canonical = "3 john")
        alias("yuda", canonical = "jude")
        alias("ufunuo", "ufunuo wa yohana", canonical = "revelation")

        CATALOG_ID_BY_CANONICAL.keys.forEach { put(it, it) }
    }

    private fun normalize(raw: String): String =
        raw.trim().lowercase().trimEnd('.').replace(Regex("\\s+"), " ")

    /** Resolves a book name/abbreviation to its SQLite 66-book database id, or null (e.g. Deuterocanon). */
    fun resolveId(bookName: String): Int? {
        val canonical = ALIASES[normalize(bookName)] ?: return null
        return ID_BY_CANONICAL[canonical]
    }

    /** Resolves any Catholic Bible book (all 73 books including Deuterocanon) to its catalog ID. */
    fun resolveCatalogId(bookName: String): Int? {
        val canonical = ALIASES[normalize(bookName)] ?: return null
        return CATALOG_ID_BY_CANONICAL[canonical]
    }

    fun catalogBook(id: Int): BibleCatalogBook? = CATALOG_BY_ID[id]

    fun displayNameForId(id: Int, lang: AppLanguage, fallback: String): String =
        CATALOG_BY_ID[id]?.nameFor(lang) ?: fallback

    fun isSupported(bookName: String): Boolean = resolveId(bookName) != null

    /** Converts the static catalog into [BibleBookInfo] list in the selected language. */
    fun catalogAsBookInfo(lang: AppLanguage): List<BibleBookInfo> =
        CATHOLIC_CATALOG.map { book ->
            BibleBookInfo(
                id = book.id,
                name = book.nameFor(lang),
                swahiliName = book.swahiliName,
                englishName = book.englishName,
                chapterCount = book.chapterCount,
                testament = book.testament,
                isInSqlite = book.isInSqlite66,
            )
        }
}
