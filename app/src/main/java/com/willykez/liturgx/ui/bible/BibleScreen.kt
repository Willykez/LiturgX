package com.willykez.liturgx.ui.bible

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.willykez.liturgx.core.AppLanguage
import com.willykez.liturgx.core.AppStrings
import com.willykez.liturgx.core.LiturgicalColor
import com.willykez.liturgx.core.LocalAppLanguage
import com.willykez.liturgx.core.ReadingItem
import com.willykez.liturgx.core.ReadingPresenter
import com.willykez.liturgx.data.bible.BibleBookInfo
import com.willykez.liturgx.data.bible.BibleBooks
import com.willykez.liturgx.data.bible.BibleBrowseRepository
import com.willykez.liturgx.data.bible.BibleDatabaseHelper
import com.willykez.liturgx.data.bible.ReadingPrefsStore
import com.willykez.liturgx.data.bible.Testament
import com.willykez.liturgx.data.lectionary.CitationParser
import com.willykez.liturgx.ui.BibleJumpTarget
import com.willykez.liturgx.ui.components.MissalCard
import com.willykez.liturgx.ui.components.MissalDivider
import com.willykez.liturgx.ui.components.MissalEmptyState
import com.willykez.liturgx.ui.components.MissalRow
import com.willykez.liturgx.ui.components.MissalSectionHeader
import com.willykez.liturgx.ui.saved.SavedScreen
import com.willykez.liturgx.ui.theme.seasonAccent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private sealed class BibleRoute {
    data object Hub : BibleRoute()
    data class Chapters(val book: BibleBookInfo) : BibleRoute()
    data class Reader(val book: BibleBookInfo, val chapterNum: Int, val scrollToVerse: Int? = null) : BibleRoute()
    data object Search : BibleRoute()
}

private enum class BibleHubTab { BOOKS, PLANS, SAVED }

private enum class CanonFilter {
    ALL, OLD, DEUTEROCANON, NEW;

    fun labelFor(lang: AppLanguage): String = when (this) {
        ALL -> AppStrings.bibleFilterAll(lang)
        OLD -> AppStrings.bibleOldTestament(lang)
        DEUTEROCANON -> AppStrings.bibleDeuterocanon(lang)
        NEW -> AppStrings.bibleNewTestament(lang)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BibleScreen(
    currentColor: LiturgicalColor,
    isBibleAvailable: Boolean,
    todayReadings: List<ReadingItem> = emptyList(),
    pendingJump: BibleJumpTarget? = null,
    onJumpHandled: () -> Unit = {},
    onBibleDatabaseChanged: () -> Unit = {},
    onImmersiveChange: (Boolean) -> Unit = {},
    onSearchTriggerReady: (() -> Unit) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val lang = LocalAppLanguage.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val repository = remember { BibleBrowseRepository(context.applicationContext) }
    val readingPrefs = remember { ReadingPrefsStore(context) }

    val books = remember(isBibleAvailable, lang) { repository.allBooks(lang) }
    var hubTab by remember { mutableStateOf(BibleHubTab.BOOKS) }
    var isImporting by remember { mutableStateOf(false) }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        isImporting = true
        scope.launch {
            val ok = withContext(Dispatchers.IO) {
                BibleDatabaseHelper.importFromUri(context, uri)
            }
            isImporting = false
            if (ok) {
                Toast.makeText(context, AppStrings.bibleImportSuccess(lang), Toast.LENGTH_LONG).show()
                onBibleDatabaseChanged()
            } else {
                Toast.makeText(context, AppStrings.bibleImportFailed(lang), Toast.LENGTH_LONG).show()
            }
        }
    }

    fun launchImport() {
        importLauncher.launch(arrayOf("application/octet-stream", "application/x-sqlite3", "application/vnd.sqlite3", "*/*"))
    }

    var route by remember { mutableStateOf<BibleRoute>(BibleRoute.Hub) }
    var isReaderFullscreen by remember { mutableStateOf(false) }

    LaunchedEffect(route, isReaderFullscreen) {
        if (route !is BibleRoute.Reader && isReaderFullscreen) {
            isReaderFullscreen = false
        }
        onImmersiveChange(route is BibleRoute.Reader && isReaderFullscreen)
    }

    LaunchedEffect(Unit) {
        onSearchTriggerReady { route = BibleRoute.Search }
    }

    LaunchedEffect(route) {
        when (val r = route) {
            is BibleRoute.Reader -> if (isBibleAvailable && r.book.isInSqlite) {
                readingPrefs.saveLastLocation(r.book.id, r.chapterNum)
            }
            else -> Unit
        }
    }

    LaunchedEffect(pendingJump, books) {
        val jump = pendingJump ?: return@LaunchedEffect
        val book = books.firstOrNull { it.id == jump.bookId }
        if (book != null) {
            route = if (isBibleAvailable && book.isInSqlite) {
                BibleRoute.Reader(book, jump.chapterNum, jump.verseNum)
            } else {
                BibleRoute.Chapters(book)
            }
        }
        onJumpHandled()
    }

    BackHandler(enabled = route !is BibleRoute.Hub) {
        if (route is BibleRoute.Reader && isReaderFullscreen) {
            isReaderFullscreen = false
            return@BackHandler
        }
        route = when (val r = route) {
            is BibleRoute.Reader -> BibleRoute.Chapters(r.book)
            is BibleRoute.Chapters -> BibleRoute.Hub
            is BibleRoute.Search -> BibleRoute.Hub
            is BibleRoute.Hub -> BibleRoute.Hub
        }
    }

    Box(modifier.fillMaxSize()) {
        when (val r = route) {
            is BibleRoute.Hub -> {
                val accent = seasonAccent(currentColor)
                Column(modifier = Modifier.fillMaxSize()) {
                    SingleChoiceSegmentedButtonRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 6.dp),
                    ) {
                        BibleHubTab.entries.forEachIndexed { index, option ->
                            val label = when (option) {
                                BibleHubTab.BOOKS -> AppStrings.bibleBooksTab(lang)
                                BibleHubTab.PLANS -> AppStrings.biblePlansTab(lang)
                                BibleHubTab.SAVED -> AppStrings.bibleSavedTab(lang)
                            }
                            SegmentedButton(
                                selected = hubTab == option,
                                onClick = { hubTab = option },
                                shape = SegmentedButtonDefaults.itemShape(index = index, count = BibleHubTab.entries.size),
                                colors = SegmentedButtonDefaults.colors(
                                    activeContainerColor = accent.copy(alpha = 0.14f),
                                    activeContentColor = accent,
                                    activeBorderColor = accent.copy(alpha = 0.35f),
                                    inactiveBorderColor = MaterialTheme.colorScheme.outlineVariant,
                                ),
                                label = { Text(label, maxLines = 1) },
                                modifier = Modifier.testTag("bible_hub_tab_${option.name.lowercase()}"),
                            )
                        }
                    }

                    when (hubTab) {
                        BibleHubTab.BOOKS -> BibleBooksHub(
                            books = books,
                            color = currentColor,
                            isBibleAvailable = isBibleAvailable,
                            isImporting = isImporting,
                            lastLocation = if (isBibleAvailable) readingPrefs.loadLastLocation() else null,
                            todayReadings = todayReadings,
                            onImportClick = ::launchImport,
                            onSelectBook = { book -> route = BibleRoute.Chapters(book) },
                            onResume = { book, chapterNum ->
                                route = BibleRoute.Reader(book, chapterNum)
                            },
                            onOpenTodayReading = { item ->
                                val parsed = CitationParser.parseWithFallback(item.citation, null)
                                val bookId = parsed?.let { BibleBooks.resolveCatalogId(it.book) }
                                val book = bookId?.let { id -> books.firstOrNull { it.id == id } }
                                val ch = parsed?.ranges?.firstOrNull()?.chapter ?: 1
                                val v = parsed?.ranges?.firstOrNull()?.verses()?.firstOrNull()
                                if (book != null) {
                                    route = if (isBibleAvailable && book.isInSqlite) {
                                        BibleRoute.Reader(book, ch.coerceIn(1, book.chapterCount), v)
                                    } else {
                                        BibleRoute.Chapters(book)
                                    }
                                }
                            },
                        )
                        BibleHubTab.PLANS -> ReadingPlansScreen(
                            books = books,
                            color = currentColor,
                            onOpenPlanDay = { book, chapterNum ->
                                route = BibleRoute.Reader(book, chapterNum)
                            },
                        )
                        BibleHubTab.SAVED -> SavedScreen(
                            books = books,
                            color = currentColor,
                            isBibleAvailable = isBibleAvailable,
                            onSelectVerse = { bookId, ch, v ->
                                val book = books.firstOrNull { it.id == bookId } ?: return@SavedScreen
                                route = BibleRoute.Reader(book, ch, v)
                            },
                        )
                    }
                }
            }

            is BibleRoute.Chapters -> ChapterGridScreen(
                book = r.book,
                color = currentColor,
                isBibleAvailable = isBibleAvailable,
                onBack = { route = BibleRoute.Hub },
                onSelectChapter = { chNum -> route = BibleRoute.Reader(r.book, chNum) },
            )

            is BibleRoute.Reader -> AnimatedContent(
                targetState = r,
                modifier = Modifier.fillMaxSize(),
                transitionSpec = {
                    if (targetState.book.id != initialState.book.id) {
                        fadeIn(tween(200)).togetherWith(fadeOut(tween(160)))
                    } else if (targetState.chapterNum >= initialState.chapterNum) {
                        (slideInHorizontally(tween(260)) { width -> width } + fadeIn(tween(200)))
                            .togetherWith(slideOutHorizontally(tween(260)) { width -> -width } + fadeOut(tween(160)))
                    } else {
                        (slideInHorizontally(tween(260)) { width -> -width } + fadeIn(tween(200)))
                            .togetherWith(slideOutHorizontally(tween(260)) { width -> width } + fadeOut(tween(160)))
                    }
                },
                label = "chapterReader",
            ) { target ->
                ChapterReaderScreen(
                    book = target.book,
                    chapterNum = target.chapterNum,
                    scrollToVerse = target.scrollToVerse,
                    color = currentColor,
                    repository = repository,
                    allBooks = books,
                    isBibleAvailable = isBibleAvailable,
                    isFullscreen = isReaderFullscreen,
                    onToggleFullscreen = { isReaderFullscreen = !isReaderFullscreen },
                    onImmersiveChange = onImmersiveChange,
                    onQuickJump = { jumpBook, jumpCh ->
                        route = BibleRoute.Reader(jumpBook, jumpCh)
                    },
                    onRequestImportDb = ::launchImport,
                    onBack = {
                        isReaderFullscreen = false
                        route = BibleRoute.Chapters(target.book)
                    },
                    onPrevChapter = {
                        if (target.chapterNum > 1) route = BibleRoute.Reader(target.book, target.chapterNum - 1)
                    },
                    onNextChapter = {
                        if (target.chapterNum < target.book.chapterCount) {
                            route = BibleRoute.Reader(target.book, target.chapterNum + 1)
                        }
                    },
                )
            }

            is BibleRoute.Search -> BibleSearchScreen(
                color = currentColor,
                repository = repository,
                books = books,
                isBibleAvailable = isBibleAvailable,
                onBack = { route = BibleRoute.Hub },
                onSelectResult = { result ->
                    val book = books.firstOrNull { it.id == result.bookId } ?: return@BibleSearchScreen
                    route = BibleRoute.Reader(book, result.chapterNum, result.verseNum)
                },
            )
        }
    }
}

@Composable
private fun BibleBooksHub(
    books: List<BibleBookInfo>,
    color: LiturgicalColor,
    isBibleAvailable: Boolean,
    isImporting: Boolean,
    lastLocation: Pair<Int, Int>?,
    todayReadings: List<ReadingItem>,
    onImportClick: () -> Unit,
    onSelectBook: (BibleBookInfo) -> Unit,
    onResume: (BibleBookInfo, Int) -> Unit,
    onOpenTodayReading: (ReadingItem) -> Unit,
) {
    val lang = LocalAppLanguage.current
    val accent = seasonAccent(color)
    val onBgDim = MaterialTheme.colorScheme.onSurfaceVariant

    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(CanonFilter.ALL) }

    val filteredBooks = remember(books, query, filter) {
        books.filter { book ->
            val matchesFilter = when (filter) {
                CanonFilter.ALL -> true
                CanonFilter.OLD -> book.testament == Testament.AGANO_LA_KALE
                CanonFilter.DEUTEROCANON -> book.testament == Testament.DEUTEROKANONI
                CanonFilter.NEW -> book.testament == Testament.AGANO_JIPYA
            }
            val matchesQuery = query.isBlank() ||
                book.swahiliName.contains(query, ignoreCase = true) ||
                book.englishName.contains(query, ignoreCase = true)
            matchesFilter && matchesQuery
        }
    }

    val sections = remember(filteredBooks, lang) {
        listOfNotNull(
            filteredBooks.filter { it.testament == Testament.AGANO_LA_KALE }
                .takeIf { it.isNotEmpty() }?.let { AppStrings.bibleOldTestament(lang) to it },
            filteredBooks.filter { it.testament == Testament.DEUTEROKANONI }
                .takeIf { it.isNotEmpty() }?.let { AppStrings.bibleDeuterocanon(lang) to it },
            filteredBooks.filter { it.testament == Testament.AGANO_JIPYA }
                .takeIf { it.isNotEmpty() }?.let { AppStrings.bibleNewTestament(lang) to it },
        )
    }

    val resumeBook = lastLocation?.let { (bookId, ch) ->
        books.firstOrNull { it.id == bookId }?.let { it to ch }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Optional SQLite import card when full verse DB isn't installed yet
        if (!isBibleAvailable) {
            item {
                MissalCard {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.AutoStories, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = AppStrings.bibleImportTitle(lang),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = AppStrings.bibleImportSubtitle(lang),
                            style = MaterialTheme.typography.bodySmall,
                            color = onBgDim,
                        )
                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = onImportClick,
                            enabled = !isImporting,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = accent),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("bible_import_button"),
                        ) {
                            if (isImporting) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                )
                            } else {
                                Icon(Icons.Filled.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (isImporting) AppStrings.preparing(lang) else AppStrings.bibleImportButton(lang),
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }

        // Continue reading card
        if (resumeBook != null) {
            item {
                val (book, ch) = resumeBook
                Column {
                    MissalSectionHeader(AppStrings.bibleContinueReading(lang))
                    MissalCard {
                        MissalRow(
                            title = "${book.nameFor(lang)} $ch",
                            subtitle = if (lang == AppLanguage.EN) book.swahiliName else book.englishName,
                            leading = {
                                Icon(Icons.Filled.MenuBook, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                            },
                            showChevron = true,
                            onClick = { onResume(book, ch) },
                        )
                    }
                }
            }
        }

        // Quick jump to today's Mass readings
        val jumpableReadings = todayReadings.filter { item ->
            CitationParser.parseWithFallback(item.citation, null)?.let {
                BibleBooks.resolveCatalogId(it.book) != null
            } == true
        }
        if (jumpableReadings.isNotEmpty()) {
            item {
                Column {
                    MissalSectionHeader(AppStrings.bibleTodayReadings(lang))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(jumpableReadings) { item ->
                            Surface(
                                onClick = { onOpenTodayReading(item) },
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.testTag("bible_today_reading_${item.kindKey.lowercase()}"),
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                                    Text(
                                        text = ReadingPresenter.localizeLabel(item.label, item.kindKey, lang).uppercase(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (item.kindKey == "INJILI") accent else onBgDim,
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = item.citation,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Book filter field + canon chips
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text(AppStrings.bibleSearchBooksPlaceholder(lang)) },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(20.dp)) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Filled.Close, contentDescription = AppStrings.clear(lang), modifier = Modifier.size(18.dp))
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = accent,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                        cursorColor = accent,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bible_filter_input"),
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(CanonFilter.entries) { option ->
                        FilterChip(
                            selected = filter == option,
                            onClick = { filter = option },
                            label = { Text(option.labelFor(lang)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = accent.copy(alpha = 0.14f),
                                selectedLabelColor = accent,
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = filter == option,
                                borderColor = MaterialTheme.colorScheme.outlineVariant,
                                selectedBorderColor = accent.copy(alpha = 0.35f),
                            ),
                            modifier = Modifier.testTag("bible_canon_${option.name.lowercase()}"),
                        )
                    }
                }
            }
        }

        if (sections.isEmpty()) {
            item {
                MissalEmptyState(
                    icon = Icons.Filled.MenuBook,
                    title = AppStrings.noResults(lang),
                    message = AppStrings.bibleNoSearchHits(lang, query.trim()),
                )
            }
        } else {
            sections.forEach { (sectionTitle, sectionBooks) ->
                item {
                    Column {
                        MissalSectionHeader("$sectionTitle \u00b7 ${sectionBooks.size}")
                        MissalCard {
                            sectionBooks.forEachIndexed { index, book ->
                                val otherLangName = if (lang == AppLanguage.EN) book.swahiliName else book.englishName
                                MissalRow(
                                    title = book.nameFor(lang),
                                    subtitle = otherLangName,
                                    trailing = {
                                        Text(
                                            text = AppStrings.bibleChaptersLabel(lang, book.chapterCount),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = onBgDim,
                                        )
                                    },
                                    showChevron = true,
                                    onClick = { onSelectBook(book) },
                                )
                                if (index != sectionBooks.lastIndex) MissalDivider()
                            }
                        }
                    }
                }
            }
        }
    }
}
