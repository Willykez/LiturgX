package com.willykez.liturgx.ui.bible

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.willykez.liturgx.core.AppLanguage
import com.willykez.liturgx.core.AppStrings
import com.willykez.liturgx.core.LiturgicalColor
import com.willykez.liturgx.core.LocalAppLanguage
import com.willykez.liturgx.data.bible.BibleBookInfo
import com.willykez.liturgx.data.bible.BibleBrowseRepository
import com.willykez.liturgx.data.bible.BibleUserDataStore
import com.willykez.liturgx.data.bible.ReadingPrefsStore
import com.willykez.liturgx.data.bible.ScriptureFontStyle
import com.willykez.liturgx.data.bible.verseKey
import com.willykez.liturgx.data.sharing.DailyReadingPdfGenerator
import com.willykez.liturgx.data.sharing.DayCardReading
import com.willykez.liturgx.ui.components.MissalDivider
import com.willykez.liturgx.ui.components.MissalEmptyState
import com.willykez.liturgx.ui.components.MissalRow
import com.willykez.liturgx.ui.components.PdfPreviewDialog
import com.willykez.liturgx.ui.components.ShareCardDialog
import com.willykez.liturgx.ui.theme.SansFont
import com.willykez.liturgx.ui.theme.SerifFont
import com.willykez.liturgx.ui.theme.seasonAccent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChapterReaderScreen(
    book: BibleBookInfo,
    chapterNum: Int,
    scrollToVerse: Int?,
    color: LiturgicalColor,
    repository: BibleBrowseRepository,
    allBooks: List<BibleBookInfo>,
    isBibleAvailable: Boolean,
    isFullscreen: Boolean = false,
    onToggleFullscreen: () -> Unit = {},
    onImmersiveChange: (Boolean) -> Unit = {},
    onQuickJump: (BibleBookInfo, Int) -> Unit = { _, _ -> },
    onRequestImportDb: () -> Unit,
    onBack: () -> Unit,
    onPrevChapter: () -> Unit,
    onNextChapter: () -> Unit,
) {
    val appLang = LocalAppLanguage.current
    val context = LocalContext.current
    val readingPrefs = remember { ReadingPrefsStore(context) }

    var scriptureLang by remember {
        mutableStateOf(readingPrefs.loadScriptureLang() ?: appLang)
    }

    DisposableEffect(Unit) {
        onDispose { onImmersiveChange(false) }
    }

    val onBg = MaterialTheme.colorScheme.onBackground
    val onBgDim = MaterialTheme.colorScheme.onSurfaceVariant
    val accent = seasonAccent(color)
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    val parallelLines = remember(book.id, chapterNum, isBibleAvailable) {
        if (isBibleAvailable && book.isInSqlite) repository.chapterParallel(book.id, chapterNum) else emptyList()
    }

    val userData = remember { BibleUserDataStore(context) }
    val haptics = LocalHapticFeedback.current
    var fontStyle by remember { mutableStateOf(readingPrefs.loadFontStyle()) }
    var verseNumbersVisible by remember { mutableStateOf(readingPrefs.loadVerseNumbersVisible()) }
    var paragraphMode by remember { mutableStateOf(readingPrefs.loadParagraphMode()) }
    val scriptureFont = when (fontStyle) {
        ScriptureFontStyle.SERIF -> SerifFont
        ScriptureFontStyle.SANS -> SansFont
        ScriptureFontStyle.MONO -> FontFamily.Monospace
    }

    var selectedVerses by remember(book.id, chapterNum) { mutableStateOf<Set<Int>>(emptySet()) }
    var lastTappedVerse by remember(book.id, chapterNum) { mutableStateOf<Int?>(null) }
    var isPreparingPdf by remember { mutableStateOf(false) }
    var showImageShare by remember { mutableStateOf(false) }
    var pdfFile by remember { mutableStateOf<File?>(null) }
    var showPdfPreview by remember { mutableStateOf(false) }
    var showNoteDialog by remember { mutableStateOf(false) }
    var showQuickPicker by remember { mutableStateOf(false) }
    var showDisplayPrefs by remember { mutableStateOf(false) }
    var horizontalDragAccum by remember(book.id, chapterNum) { mutableStateOf(0f) }
    val density = LocalDensity.current
    val swipeThresholdPx = remember(density) { with(density) { 72.dp.toPx() } }
    var userDataVersion by remember { mutableIntStateOf(0) }

    LaunchedEffect(book.id, chapterNum, scrollToVerse) {
        selectedVerses = emptySet()
        lastTappedVerse = null
        if (scrollToVerse != null) {
            val index = parallelLines.indexOfFirst { !it.isHeading && it.position == scrollToVerse }
            if (index >= 0) listState.animateScrollToItem(index)
        } else {
            listState.scrollToItem(0)
        }
    }

    fun toggleVerse(position: Int) {
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        selectedVerses = if (position in selectedVerses) selectedVerses - position else selectedVerses + position
        lastTappedVerse = if (selectedVerses.isEmpty()) null else position
    }

    fun keyFor(position: Int) = verseKey(book.id, chapterNum, position)

    fun textForLang(sw: String, en: String?): String = when (scriptureLang) {
        AppLanguage.SW -> sw
        AppLanguage.EN -> en ?: sw
        AppLanguage.BOTH -> if (en != null) "$sw\n$en" else sw
    }

    val localizedBookName = book.nameFor(scriptureLang)
    val selectionGroups = remember(selectedVerses, parallelLines, scriptureLang) {
        groupIntoRanges(selectedVerses).map { range ->
            parallelLines.filter { !it.isHeading && it.position in range }
        }
    }
    val selectionText = selectionGroups.joinToString("\n\n") { group ->
        group.joinToString(if (scriptureLang == AppLanguage.BOTH) "\n\n" else " ") { line ->
            textForLang(line.swText, line.enText)
        }
    }
    val selectionCitation = remember(selectedVerses, localizedBookName, chapterNum) {
        citationFor(localizedBookName, chapterNum, selectedVerses)
    }
    val allSelectedBookmarked = userDataVersion.let {
        selectedVerses.isNotEmpty() && selectedVerses.all { pos -> userData.isBookmarked(keyFor(pos)) }
    }
    val allSelectedHighlighted = userDataVersion.let {
        selectedVerses.isNotEmpty() && selectedVerses.all { pos -> userData.isHighlighted(keyFor(pos)) }
    }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().padding(top = if (isFullscreen) 12.dp else 4.dp)) {
            AnimatedVisibility(
                visible = !isFullscreen,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically(),
            ) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("reader_back")) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = AppStrings.bibleBackToChapters(appLang),
                                tint = onBg,
                            )
                        }
                        // Tapping the chapter title opens the Quick Book & Chapter picker
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { showQuickPicker = true }
                                .padding(horizontal = 4.dp, vertical = 10.dp)
                                .testTag("reader_quick_jump_trigger"),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "$localizedBookName $chapterNum",
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = SerifFont),
                                color = onBg,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            Icon(
                                Icons.Filled.ArrowDropDown,
                                contentDescription = AppStrings.quickJumpTitle(appLang),
                                tint = onBgDim,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        if (isBibleAvailable && book.isInSqlite) {
                            // Cycles SW -> EN -> SW/EN (parallel view)
                            Surface(
                                onClick = {
                                    val next = scriptureLang.next()
                                    scriptureLang = next
                                    readingPrefs.saveScriptureLang(next)
                                },
                                shape = RoundedCornerShape(8.dp),
                                color = accent.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, accent.copy(alpha = 0.3f)),
                                modifier = Modifier.testTag("reader_lang_toggle"),
                            ) {
                                Text(
                                    text = scriptureLang.shortLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = accent,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                )
                            }
                            IconButton(
                                onClick = { showDisplayPrefs = true },
                                modifier = Modifier.testTag("reader_display_prefs"),
                            ) {
                                Icon(
                                    Icons.Filled.TextFields,
                                    contentDescription = AppStrings.readerTextPrefs(appLang),
                                    tint = onBgDim,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            IconButton(
                                onClick = onToggleFullscreen,
                                modifier = Modifier.testTag("reader_fullscreen_toggle"),
                            ) {
                                Icon(
                                    Icons.Filled.Fullscreen,
                                    contentDescription = AppStrings.enterFullscreen(appLang),
                                    tint = onBgDim,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }
                    }
                    MissalDivider(startIndent = 0.dp)
                }
            }

            if (!isBibleAvailable || !book.isInSqlite) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 28.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    MissalEmptyState(
                        icon = Icons.Filled.AutoStories,
                        title = if (!book.isInSqlite) localizedBookName else AppStrings.bibleTextNotLoadedTitle(appLang),
                        message = if (!book.isInSqlite) AppStrings.bibleDeuterocanonNote(appLang) else AppStrings.bibleImportSubtitle(appLang),
                    )
                    if (!isBibleAvailable && book.isInSqlite) {
                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = onRequestImportDb,
                            colors = ButtonDefaults.buttonColors(containerColor = accent),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("reader_import_bible_btn"),
                        ) {
                            Icon(Icons.Filled.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(AppStrings.bibleImportButton(appLang))
                        }
                    }
                }
                return@Column
            }

            // Quiet chapter heading inside fullscreen mode so the reader always stays oriented
            if (isFullscreen) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "$localizedBookName $chapterNum",
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = SerifFont),
                        color = onBgDim,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (scriptureLang == AppLanguage.BOTH) {
                        Text(
                            text = "SW / EN",
                            style = MaterialTheme.typography.labelSmall,
                            color = accent,
                        )
                    }
                }
            }

            BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
                val sideBySide = maxWidth >= 500.dp && scriptureLang == AppLanguage.BOTH
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(book.id, chapterNum) {
                            detectHorizontalDragGestures(
                                onDragEnd = {
                                    if (horizontalDragAccum <= -swipeThresholdPx && chapterNum < book.chapterCount) {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onNextChapter()
                                    } else if (horizontalDragAccum >= swipeThresholdPx && chapterNum > 1) {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onPrevChapter()
                                    }
                                    horizontalDragAccum = 0f
                                },
                                onDragCancel = { horizontalDragAccum = 0f },
                            ) { change, dragAmount ->
                                horizontalDragAccum += dragAmount
                                change.consume()
                            }
                        },
                    contentPadding = PaddingValues(
                        start = 20.dp,
                        end = 20.dp,
                        top = 12.dp,
                        bottom = if (isFullscreen) 84.dp else 28.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(if (paragraphMode) 2.dp else 4.dp),
                ) {
                    if (scriptureLang == AppLanguage.BOTH) {
                        item(key = "parallel_hint") {
                            Text(
                                text = AppStrings.parallelViewHint(appLang),
                                style = MaterialTheme.typography.labelSmall,
                                color = accent,
                                modifier = Modifier.padding(bottom = 8.dp),
                            )
                        }
                    }

                    items(parallelLines) { line ->
                        if (line.isHeading) {
                            Text(
                                text = line.swText,
                                style = MaterialTheme.typography.titleSmall,
                                color = accent,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(top = 16.dp, bottom = 6.dp),
                            )
                        } else {
                            val key = keyFor(line.position)
                            Column {
                                if (scriptureLang == AppLanguage.BOTH) {
                                    ParallelVerseLine(
                                        line = line,
                                        sideBySide = sideBySide,
                                        emphasized = (scrollToVerse != null && line.position == scrollToVerse) ||
                                            line.position in selectedVerses,
                                        isHighlighted = userDataVersion.let { userData.isHighlighted(key) },
                                        isBookmarked = userDataVersion.let { userData.isBookmarked(key) },
                                        hasNote = userDataVersion.let { userData.getNote(key) != null },
                                        showVerseNumber = verseNumbersVisible,
                                        scriptureFont = scriptureFont,
                                        accent = accent,
                                        onBg = onBg,
                                        onBgDim = onBgDim,
                                        onTap = { toggleVerse(line.position) },
                                        onLongPress = { toggleVerse(line.position) },
                                    )
                                } else {
                                    SingleVerseLine(
                                        position = line.position,
                                        text = textForLang(line.swText, line.enText),
                                        emphasized = (scrollToVerse != null && line.position == scrollToVerse) ||
                                            line.position in selectedVerses,
                                        isHighlighted = userDataVersion.let { userData.isHighlighted(key) },
                                        isBookmarked = userDataVersion.let { userData.isBookmarked(key) },
                                        hasNote = userDataVersion.let { userData.getNote(key) != null },
                                        showVerseNumber = verseNumbersVisible,
                                        paragraphMode = paragraphMode,
                                        scriptureFont = scriptureFont,
                                        accent = accent,
                                        onBg = onBg,
                                        onTap = { toggleVerse(line.position) },
                                        onLongPress = { toggleVerse(line.position) },
                                    )
                                }

                                AnimatedVisibility(
                                    visible = lastTappedVerse == line.position && selectionCitation != null,
                                    enter = fadeIn() + expandVertically(),
                                    exit = fadeOut() + shrinkVertically(),
                                ) {
                                    if (selectionCitation != null) {
                                        SelectionActionRow(
                                            lang = appLang,
                                            citation = selectionCitation,
                                            verseCount = selectedVerses.size,
                                            isPreparingPdf = isPreparingPdf,
                                            isBookmarked = allSelectedBookmarked,
                                            isHighlighted = allSelectedHighlighted,
                                            accent = accent,
                                            onBgDim = onBgDim,
                                            onClear = { selectedVerses = emptySet(); lastTappedVerse = null },
                                            onCopy = {
                                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                                cm.setPrimaryClip(ClipData.newPlainText(AppStrings.bibleVerseLabel(appLang), "$selectionCitation\n\n$selectionText"))
                                                Toast.makeText(context, AppStrings.copied(appLang, selectionCitation), Toast.LENGTH_SHORT).show()
                                            },
                                            onShareText = {
                                                val intent = Intent(Intent.ACTION_SEND).apply {
                                                    type = "text/plain"
                                                    putExtra(Intent.EXTRA_TEXT, "$selectionCitation\n\n$selectionText\n\n${AppStrings.sentFrom(appLang)}")
                                                }
                                                context.startActivity(Intent.createChooser(intent, AppStrings.share(appLang)))
                                            },
                                            onShareImage = { showImageShare = true },
                                            onSharePdf = {
                                                if (!isPreparingPdf) {
                                                    isPreparingPdf = true
                                                    scope.launch {
                                                        val file = withContext(Dispatchers.IO) {
                                                            DailyReadingPdfGenerator.generate(
                                                                context = context,
                                                                dateText = localizedBookName,
                                                                seasonText = AppStrings.bibleScriptureLabel(scriptureLang),
                                                                color = color,
                                                                readings = listOf(
                                                                    DayCardReading(
                                                                        kindLabel = AppStrings.bibleVerseLabel(scriptureLang),
                                                                        citation = selectionCitation,
                                                                        passageText = selectionText,
                                                                        responseText = null,
                                                                    )
                                                                ),
                                                                language = scriptureLang,
                                                            )
                                                        }
                                                        isPreparingPdf = false
                                                        pdfFile = file
                                                        showPdfPreview = true
                                                    }
                                                }
                                            },
                                            onToggleBookmark = {
                                                val makeBookmarked = !allSelectedBookmarked
                                                selectedVerses.forEach { pos -> userData.setBookmarked(keyFor(pos), makeBookmarked) }
                                                userDataVersion++
                                            },
                                            onToggleHighlight = {
                                                val makeHighlighted = !allSelectedHighlighted
                                                selectedVerses.forEach { pos -> userData.setHighlighted(keyFor(pos), makeHighlighted) }
                                                userDataVersion++
                                            },
                                            onAddNote = { showNoteDialog = true },
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Bottom chapter navigation footer
                    item(key = "chapter_nav_footer") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 18.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            IconButton(
                                onClick = onPrevChapter,
                                enabled = chapterNum > 1,
                                modifier = Modifier.testTag("reader_prev_chapter"),
                            ) {
                                Icon(
                                    Icons.Filled.ChevronLeft,
                                    contentDescription = AppStrings.biblePrevChapter(appLang),
                                    tint = if (chapterNum > 1) accent else onBgDim.copy(alpha = 0.3f),
                                )
                            }
                            Text(
                                text = "$localizedBookName $chapterNum / ${book.chapterCount}",
                                style = MaterialTheme.typography.labelMedium,
                                color = onBgDim,
                                modifier = Modifier
                                    .clickable { showQuickPicker = true }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                            )
                            IconButton(
                                onClick = onNextChapter,
                                enabled = chapterNum < book.chapterCount,
                                modifier = Modifier.testTag("reader_next_chapter"),
                            ) {
                                Icon(
                                    Icons.Filled.ChevronRight,
                                    contentDescription = AppStrings.bibleNextChapter(appLang),
                                    tint = if (chapterNum < book.chapterCount) accent else onBgDim.copy(alpha = 0.3f),
                                )
                            }
                        }
                    }
                }
            }
        }

        // Quiet floating control pill in distraction-free fullscreen mode
        AnimatedVisibility(
            visible = isFullscreen && isBibleAvailable && book.isInSqlite,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 20.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shadowElevation = 6.dp,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                ) {
                    IconButton(onClick = onPrevChapter, enabled = chapterNum > 1) {
                        Icon(
                            Icons.Filled.ChevronLeft,
                            contentDescription = AppStrings.biblePrevChapter(appLang),
                            tint = if (chapterNum > 1) accent else onBgDim.copy(alpha = 0.35f),
                        )
                    }
                    Surface(
                        onClick = { showQuickPicker = true },
                        shape = RoundedCornerShape(10.dp),
                        color = accent.copy(alpha = 0.12f),
                    ) {
                        Text(
                            text = "${book.nameFor(if (scriptureLang == AppLanguage.EN) AppLanguage.EN else AppLanguage.SW).take(12)} $chapterNum",
                            style = MaterialTheme.typography.labelMedium,
                            color = accent,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        )
                    }
                    IconButton(onClick = onNextChapter, enabled = chapterNum < book.chapterCount) {
                        Icon(
                            Icons.Filled.ChevronRight,
                            contentDescription = AppStrings.bibleNextChapter(appLang),
                            tint = if (chapterNum < book.chapterCount) accent else onBgDim.copy(alpha = 0.35f),
                        )
                    }
                    IconButton(
                        onClick = onToggleFullscreen,
                        modifier = Modifier.testTag("reader_exit_fullscreen"),
                    ) {
                        Icon(
                            Icons.Filled.FullscreenExit,
                            contentDescription = AppStrings.exitFullscreen(appLang),
                            tint = onBg,
                        )
                    }
                }
            }
        }
    }

    if (showQuickPicker && allBooks.isNotEmpty()) {
        QuickBookChapterSheet(
            books = allBooks,
            currentBook = book,
            currentChapter = chapterNum,
            accent = accent,
            onDismiss = { showQuickPicker = false },
            onSelect = onQuickJump,
        )
    }

    if (showDisplayPrefs) {
        ModalBottomSheet(
            onDismissRequest = { showDisplayPrefs = false },
            containerColor = MaterialTheme.colorScheme.background,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = AppStrings.readerTextPrefs(appLang),
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = SerifFont),
                )
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    val styles = listOf(
                        ScriptureFontStyle.SERIF to AppStrings.fontSerif(appLang),
                        ScriptureFontStyle.SANS to AppStrings.fontSans(appLang),
                        ScriptureFontStyle.MONO to AppStrings.fontMono(appLang),
                    )
                    styles.forEachIndexed { idx, (style, label) ->
                        SegmentedButton(
                            selected = fontStyle == style,
                            onClick = {
                                fontStyle = style
                                readingPrefs.saveFontStyle(style)
                            },
                            shape = SegmentedButtonDefaults.itemShape(idx, styles.size),
                            colors = SegmentedButtonDefaults.colors(
                                activeContainerColor = accent.copy(alpha = 0.14f),
                                activeContentColor = accent,
                                activeBorderColor = accent.copy(alpha = 0.35f),
                                inactiveBorderColor = MaterialTheme.colorScheme.outlineVariant,
                            ),
                            label = { Text(label, maxLines = 1) },
                        )
                    }
                }
                MissalRow(
                    title = AppStrings.verseNumbers(appLang),
                    trailing = {
                        Switch(
                            checked = verseNumbersVisible,
                            onCheckedChange = {
                                verseNumbersVisible = it
                                readingPrefs.saveVerseNumbersVisible(it)
                            },
                            colors = SwitchDefaults.colors(checkedTrackColor = accent),
                        )
                    },
                )
                MissalRow(
                    title = AppStrings.paragraphMode(appLang),
                    subtitle = AppStrings.paragraphModeSub(appLang),
                    trailing = {
                        Switch(
                            checked = paragraphMode,
                            onCheckedChange = {
                                paragraphMode = it
                                readingPrefs.saveParagraphMode(it)
                            },
                            colors = SwitchDefaults.colors(checkedTrackColor = accent),
                        )
                    },
                )
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    if (showImageShare && selectionCitation != null) {
        ShareCardDialog(
            dateText = localizedBookName,
            seasonText = AppStrings.bibleScriptureLabel(scriptureLang),
            kindLabel = AppStrings.bibleVerseLabel(scriptureLang),
            citation = selectionCitation,
            passage = selectionText,
            responseText = null,
            liturgicalColor = color,
            onDismiss = { showImageShare = false },
        )
    }

    val currentPdfFile = pdfFile
    if (showPdfPreview && currentPdfFile != null) {
        PdfPreviewDialog(file = currentPdfFile, color = color, onDismiss = { showPdfPreview = false })
    }

    val noteVerse = lastTappedVerse
    if (showNoteDialog && noteVerse != null) {
        ReaderNoteDialog(
            lang = appLang,
            initialText = userData.getNote(keyFor(noteVerse)) ?: "",
            accent = accent,
            onDismiss = { showNoteDialog = false },
            onSave = { text ->
                userData.setNote(keyFor(noteVerse), text)
                userDataVersion++
                showNoteDialog = false
            },
        )
    }
}

private fun groupIntoRanges(positions: Set<Int>): List<IntRange> {
    if (positions.isEmpty()) return emptyList()
    val sorted = positions.sorted()
    val ranges = mutableListOf<IntRange>()
    var start = sorted[0]
    var prev = sorted[0]
    for (i in 1 until sorted.size) {
        val current = sorted[i]
        if (current == prev + 1) prev = current
        else { ranges += start..prev; start = current; prev = current }
    }
    ranges += start..prev
    return ranges
}

private fun citationFor(bookName: String, chapterNum: Int, positions: Set<Int>): String? {
    val ranges = groupIntoRanges(positions)
    if (ranges.isEmpty()) return null
    val parts = ranges.joinToString(", ") { r -> if (r.first == r.last) "${r.first}" else "${r.first}-${r.last}" }
    return "$bookName $chapterNum:$parts"
}
