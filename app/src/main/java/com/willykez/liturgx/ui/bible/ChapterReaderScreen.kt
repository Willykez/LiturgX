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
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Highlight
import androidx.compose.material.icons.filled.IosShare
import androidx.compose.material.icons.filled.NoteAlt
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.NoteAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.willykez.liturgx.core.AppLanguage
import com.willykez.liturgx.core.AppStrings
import com.willykez.liturgx.core.LiturgicalColor
import com.willykez.liturgx.core.LocalAppLanguage
import com.willykez.liturgx.data.bible.BibleBookInfo
import com.willykez.liturgx.data.bible.BibleBrowseRepository
import com.willykez.liturgx.data.bible.BibleUserDataStore
import com.willykez.liturgx.data.bible.ChapterLine
import com.willykez.liturgx.data.bible.ReadingPrefsStore
import com.willykez.liturgx.data.bible.ScriptureFontStyle
import com.willykez.liturgx.data.bible.verseKey
import com.willykez.liturgx.data.sharing.DailyReadingPdfGenerator
import com.willykez.liturgx.data.sharing.DayCardReading
import com.willykez.liturgx.ui.components.MissalDivider
import com.willykez.liturgx.ui.components.MissalEmptyState
import com.willykez.liturgx.ui.components.PdfPreviewDialog
import com.willykez.liturgx.ui.components.ShareCardDialog
import com.willykez.liturgx.ui.theme.SansFont
import com.willykez.liturgx.ui.theme.SerifFont
import com.willykez.liturgx.ui.theme.seasonAccent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun ChapterReaderScreen(
    book: BibleBookInfo,
    chapterNum: Int,
    scrollToVerse: Int?,
    color: LiturgicalColor,
    repository: BibleBrowseRepository,
    isBibleAvailable: Boolean,
    onRequestImportDb: () -> Unit,
    onBack: () -> Unit,
    onPrevChapter: () -> Unit,
    onNextChapter: () -> Unit,
) {
    val appLang = LocalAppLanguage.current
    var scriptureLang by remember(appLang) { mutableStateOf(appLang) }

    val onBg = MaterialTheme.colorScheme.onBackground
    val onBgDim = MaterialTheme.colorScheme.onSurfaceVariant
    val accent = seasonAccent(color)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    val lines = remember(book.id, chapterNum, scriptureLang, isBibleAvailable) {
        if (isBibleAvailable && book.isInSqlite) repository.chapter(book.id, chapterNum, scriptureLang) else emptyList()
    }

    val readingPrefs = remember { ReadingPrefsStore(context) }
    val userData = remember { BibleUserDataStore(context) }
    val haptics = LocalHapticFeedback.current
    val fontStyle = readingPrefs.loadFontStyle()
    val verseNumbersVisible = readingPrefs.loadVerseNumbersVisible()
    val paragraphMode = readingPrefs.loadParagraphMode()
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
    var horizontalDragAccum by remember(book.id, chapterNum) { mutableStateOf(0f) }
    val density = LocalDensity.current
    val swipeThresholdPx = remember(density) { with(density) { 72.dp.toPx() } }
    var userDataVersion by remember { mutableIntStateOf(0) }

    LaunchedEffect(book.id, chapterNum, scrollToVerse) {
        selectedVerses = emptySet()
        lastTappedVerse = null
        if (scrollToVerse != null) {
            val index = lines.indexOfFirst { !it.isHeading && it.position == scrollToVerse }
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

    val localizedBookName = book.nameFor(scriptureLang)
    val selectionGroups = remember(selectedVerses, lines) {
        groupIntoRanges(selectedVerses).map { range -> lines.filter { !it.isHeading && it.position in range } }
    }
    val selectionIsPoetic = selectionGroups.flatten().any { it.text.contains('\n') }
    val selectionText = selectionGroups.joinToString("\n\n") { group ->
        group.joinToString(if (selectionIsPoetic) "\n" else " ") { it.text }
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

    Column(Modifier.fillMaxSize().padding(top = 4.dp)) {
        // Reader top bar with 48dp touch targets and quick SW/EN Scripture toggle
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("reader_back"),
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = AppStrings.bibleBackToChapters(appLang),
                    tint = onBg,
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "$localizedBookName $chapterNum",
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = SerifFont),
                    color = onBg,
                    maxLines = 1,
                )
            }
            if (isBibleAvailable && book.isInSqlite) {
                Surface(
                    onClick = {
                        scriptureLang = if (scriptureLang == AppLanguage.SW) AppLanguage.EN else AppLanguage.SW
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
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
            }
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
        MissalDivider(startIndent = 0.dp)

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
                    message = if (!book.isInSqlite) {
                        AppStrings.bibleDeuterocanonNote(appLang)
                    } else {
                        AppStrings.bibleImportSubtitle(appLang)
                    },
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

        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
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
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(if (paragraphMode) 2.dp else 4.dp),
        ) {
            items(lines) { line ->
                if (line.isHeading) {
                    Text(
                        text = line.text,
                        style = MaterialTheme.typography.titleSmall,
                        color = accent,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(top = 16.dp, bottom = 6.dp),
                    )
                } else {
                    val key = keyFor(line.position)
                    Column {
                        VerseLine(
                            line = line,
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
            item { Spacer(Modifier.height(28.dp)) }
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
        PdfPreviewDialog(
            file = currentPdfFile,
            color = color,
            onDismiss = { showPdfPreview = false },
        )
    }

    val noteVerse = lastTappedVerse
    if (showNoteDialog && noteVerse != null) {
        NoteDialog(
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
        if (current == prev + 1) {
            prev = current
        } else {
            ranges += start..prev
            start = current
            prev = current
        }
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

@Composable
private fun VerseLine(
    line: ChapterLine,
    emphasized: Boolean,
    isHighlighted: Boolean,
    isBookmarked: Boolean,
    hasNote: Boolean,
    showVerseNumber: Boolean,
    paragraphMode: Boolean,
    scriptureFont: FontFamily,
    accent: Color,
    onBg: Color,
    onTap: () -> Unit,
    onLongPress: () -> Unit,
) {
    val background = when {
        emphasized -> accent.copy(alpha = 0.14f)
        isHighlighted -> accent.copy(alpha = 0.20f)
        else -> Color.Transparent
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(background)
            .combinedClickable(onClick = onTap, onLongClick = onLongPress)
            .padding(
                vertical = if (paragraphMode) 2.dp else 4.dp,
                horizontal = if (emphasized || isHighlighted) 6.dp else 0.dp,
            ),
    ) {
        if (showVerseNumber && !paragraphMode) {
            Text(
                text = line.position.toString(),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                color = accent,
                modifier = Modifier
                    .padding(top = 4.dp, end = 6.dp)
                    .width(22.dp),
            )
        }
        Text(
            text = line.text,
            style = MaterialTheme.typography.bodyLarge.copy(fontFamily = scriptureFont),
            color = onBg,
            modifier = Modifier.weight(1f),
        )
        if (isBookmarked || hasNote) {
            Row(modifier = Modifier.padding(start = 4.dp, top = 4.dp)) {
                if (isBookmarked) {
                    Icon(Icons.Filled.Bookmark, contentDescription = null, tint = accent, modifier = Modifier.size(14.dp))
                }
                if (hasNote) {
                    Icon(Icons.Filled.NoteAlt, contentDescription = null, tint = accent, modifier = Modifier.size(14.dp).padding(start = 2.dp))
                }
            }
        }
    }
}

@Composable
private fun SelectionActionRow(
    lang: AppLanguage,
    citation: String,
    verseCount: Int,
    isPreparingPdf: Boolean,
    isBookmarked: Boolean,
    isHighlighted: Boolean,
    accent: Color,
    onBgDim: Color,
    onClear: () -> Unit,
    onCopy: () -> Unit,
    onShareText: () -> Unit,
    onShareImage: () -> Unit,
    onSharePdf: () -> Unit,
    onToggleBookmark: () -> Unit,
    onToggleHighlight: () -> Unit,
    onAddNote: () -> Unit,
) {
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier = Modifier
            .padding(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 10.dp)
            .clip(shape)
            .background(accent.copy(alpha = 0.08f))
            .border(1.dp, accent.copy(alpha = 0.22f), shape)
            .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(citation, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = accent)
                if (verseCount > 1) {
                    Text(AppStrings.bibleVersesSelected(lang, verseCount), style = MaterialTheme.typography.labelSmall, color = onBgDim)
                }
            }
            IconButton(onClick = onClear) {
                Icon(Icons.Filled.Close, contentDescription = AppStrings.clear(lang), tint = onBgDim, modifier = Modifier.size(18.dp))
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            IconButton(onClick = onToggleBookmark) {
                Icon(
                    if (isBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                    contentDescription = AppStrings.bibleBookmark(lang, isBookmarked),
                    tint = if (isBookmarked) accent else onBgDim,
                    modifier = Modifier.size(20.dp),
                )
            }
            IconButton(onClick = onToggleHighlight) {
                Icon(
                    Icons.Filled.Highlight,
                    contentDescription = AppStrings.bibleHighlight(lang, isHighlighted),
                    tint = if (isHighlighted) accent else onBgDim,
                    modifier = Modifier.size(20.dp),
                )
            }
            IconButton(onClick = onAddNote) {
                Icon(Icons.Outlined.NoteAlt, contentDescription = AppStrings.bibleAddNote(lang), tint = onBgDim, modifier = Modifier.size(20.dp))
            }
            IconButton(onClick = onCopy) {
                Icon(Icons.Filled.ContentCopy, contentDescription = AppStrings.copy(lang), tint = onBgDim, modifier = Modifier.size(20.dp))
            }
            IconButton(onClick = onShareText) {
                Icon(Icons.Filled.IosShare, contentDescription = AppStrings.shareAsText(lang), tint = onBgDim, modifier = Modifier.size(20.dp))
            }
            IconButton(onClick = onShareImage) {
                Icon(Icons.Outlined.Image, contentDescription = AppStrings.shareAsImage(lang), tint = onBgDim, modifier = Modifier.size(20.dp))
            }
            IconButton(onClick = onSharePdf, enabled = !isPreparingPdf) {
                if (isPreparingPdf) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = accent)
                } else {
                    Icon(Icons.Filled.PictureAsPdf, contentDescription = AppStrings.saveAsPdf(lang), tint = onBgDim, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}

@Composable
private fun NoteDialog(
    lang: AppLanguage,
    initialText: String,
    accent: Color,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    var text by remember { mutableStateOf(initialText) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(AppStrings.bibleNoteTitle(lang)) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                placeholder = { Text(AppStrings.bibleNoteHint(lang)) },
                keyboardOptions = KeyboardOptions.Default,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            TextButton(onClick = { onSave(text) }) {
                Text(AppStrings.save(lang), color = accent)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(AppStrings.cancel(lang))
            }
        },
    )
}
