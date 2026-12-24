package com.willykez.liturgx.ui.saved

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Highlight
import androidx.compose.material.icons.filled.NoteAlt
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.willykez.liturgx.core.AppLanguage
import com.willykez.liturgx.core.AppStrings
import com.willykez.liturgx.core.LiturgicalColor
import com.willykez.liturgx.core.LocalAppLanguage
import com.willykez.liturgx.core.SwahiliDate
import com.willykez.liturgx.data.DailyJournalStore
import com.willykez.liturgx.data.UserDataBackupManager
import com.willykez.liturgx.data.bible.BibleBookInfo
import com.willykez.liturgx.data.bible.BibleBrowseRepository
import com.willykez.liturgx.data.bible.BibleUserDataStore
import com.willykez.liturgx.ui.components.MissalCard
import com.willykez.liturgx.ui.components.MissalDivider
import com.willykez.liturgx.ui.components.MissalEmptyState
import com.willykez.liturgx.ui.theme.SerifFont
import com.willykez.liturgx.ui.theme.seasonAccent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

private enum class SavedTab {
    BOOKMARKS, HIGHLIGHTS, NOTES, JOURNAL;

    fun labelFor(lang: AppLanguage): String = when (this) {
        BOOKMARKS -> AppStrings.bibleSavedBookmarks(lang)
        HIGHLIGHTS -> AppStrings.bibleSavedHighlights(lang)
        NOTES -> AppStrings.bibleSavedNotes(lang)
        JOURNAL -> AppStrings.bibleSavedJournal(lang)
    }
}

private val BOOKMARK_COLOR = Color(0xFF3B73C4)
private val HIGHLIGHT_COLOR = Color(0xFFC48B1A)
private val NOTE_COLOR = Color(0xFF0E7C71)

private data class SavedEntry(
    val key: String,
    val bookId: Int,
    val chapterNum: Int,
    val verseNum: Int,
    val bookName: String,
    val text: String,
    val note: String? = null,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SavedScreen(
    books: List<BibleBookInfo>,
    color: LiturgicalColor,
    isBibleAvailable: Boolean,
    onSelectVerse: (bookId: Int, chapterNum: Int, verseNum: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val lang = LocalAppLanguage.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val repository = remember { BibleBrowseRepository(context.applicationContext) }
    val userData = remember { BibleUserDataStore(context) }
    val journalStore = remember { DailyJournalStore(context) }
    val accent = seasonAccent(color)

    var tab by remember { mutableStateOf(if (isBibleAvailable) SavedTab.BOOKMARKS else SavedTab.JOURNAL) }
    var version by remember { mutableIntStateOf(0) }
    val bookNameById = remember(books, lang) { books.associate { it.id to it.nameFor(lang) } }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val ok = withContext(Dispatchers.IO) { UserDataBackupManager.exportToUri(context, uri) }
            Toast.makeText(
                context,
                if (ok) AppStrings.backupExportSuccess(lang) else AppStrings.backupExportFailed(lang),
                Toast.LENGTH_SHORT,
            ).show()
        }
    }

    val restoreLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val count = withContext(Dispatchers.IO) { UserDataBackupManager.restoreFromUri(context, uri) }
            if (count >= 0) {
                version++
                Toast.makeText(context, AppStrings.backupRestoreSuccess(lang, count), Toast.LENGTH_LONG).show()
            } else {
                Toast.makeText(context, AppStrings.backupRestoreFailed(lang), Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun resolve(key: String, note: String? = null): SavedEntry? {
        val parts = key.split(":")
        if (parts.size != 3) return null
        val bookId = parts[0].toIntOrNull() ?: return null
        val chapterNum = parts[1].toIntOrNull() ?: return null
        val verseNum = parts[2].toIntOrNull() ?: return null
        val bookName = bookNameById[bookId] ?: return null
        val text = repository.verseAt(bookId, chapterNum, verseNum, lang) ?: return null
        return SavedEntry(key, bookId, chapterNum, verseNum, bookName, text, note)
    }

    val verseEntries = remember(tab, version, books, lang, isBibleAvailable) {
        if (!isBibleAvailable) return@remember emptyList()
        when (tab) {
            SavedTab.BOOKMARKS -> userData.allBookmarkKeys().mapNotNull { resolve(it) }
            SavedTab.HIGHLIGHTS -> userData.allHighlightKeys().mapNotNull { resolve(it) }
            SavedTab.NOTES -> userData.allNotes().mapNotNull { (key, note) -> resolve(key, note) }
            SavedTab.JOURNAL -> emptyList()
        }.sortedWith(compareBy({ it.bookId }, { it.chapterNum }, { it.verseNum }))
    }

    val journalEntries = remember(tab, version) {
        if (tab == SavedTab.JOURNAL) journalStore.allEntries() else emptyList()
    }

    Column(modifier = modifier.fillMaxSize()) {
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 6.dp),
        ) {
            SavedTab.entries.forEachIndexed { index, option ->
                SegmentedButton(
                    selected = tab == option,
                    onClick = { tab = option },
                    shape = SegmentedButtonDefaults.itemShape(index = index, count = SavedTab.entries.size),
                    colors = SegmentedButtonDefaults.colors(
                        activeContainerColor = accent.copy(alpha = 0.14f),
                        activeContentColor = accent,
                        activeBorderColor = accent.copy(alpha = 0.35f),
                        inactiveBorderColor = MaterialTheme.colorScheme.outlineVariant,
                    ),
                    label = { Text(option.labelFor(lang), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    modifier = Modifier.testTag("saved_tab_${option.name.lowercase()}"),
                )
            }
        }

        // Compact zero-permission JSON backup & restore controls
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedButton(
                onClick = { exportLauncher.launch("liturgx_backup_${LocalDate.now()}.json") },
                modifier = Modifier.weight(1f).testTag("saved_export_backup"),
            ) {
                Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(AppStrings.save(lang), maxLines = 1)
            }
            OutlinedButton(
                onClick = { restoreLauncher.launch(arrayOf("application/json", "*/*")) },
                modifier = Modifier.weight(1f).testTag("saved_restore_backup"),
            ) {
                Icon(Icons.Filled.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(com.willykez.liturgx.core.pickCompact(lang, "Rejesha", "Restore"), maxLines = 1)
            }
        }

        Spacer(Modifier.height(6.dp))

        if (tab == SavedTab.JOURNAL) {
            if (journalEntries.isEmpty()) {
                MissalEmptyState(
                    icon = Icons.Filled.EditNote,
                    title = AppStrings.bibleSavedJournal(lang),
                    message = AppStrings.bibleEmptyJournal(lang),
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 28.dp),
                ) {
                    item {
                        MissalCard {
                            journalEntries.forEachIndexed { index, (date, text) ->
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 16.dp, end = 4.dp, top = 8.dp, bottom = 14.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(
                                            text = SwahiliDate.displayDate(date, lang),
                                            style = MaterialTheme.typography.titleSmall.copy(fontFamily = SerifFont),
                                            color = accent,
                                            modifier = Modifier.weight(1f),
                                        )
                                        IconButton(
                                            onClick = {
                                                journalStore.deleteEntry(date)
                                                version++
                                            },
                                        ) {
                                            Icon(
                                                Icons.Filled.Close,
                                                contentDescription = AppStrings.remove(lang),
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }
                                    Text(
                                        text = text,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(end = 12.dp),
                                    )
                                }
                                if (index != journalEntries.lastIndex) MissalDivider(startIndent = 16.dp)
                            }
                        }
                    }
                }
            }
        } else if (!isBibleAvailable) {
            MissalEmptyState(
                icon = Icons.Outlined.BookmarkBorder,
                title = tab.labelFor(lang),
                message = AppStrings.bibleSavedNeedDb(lang),
            )
        } else if (verseEntries.isEmpty()) {
            MissalEmptyState(
                icon = when (tab) {
                    SavedTab.BOOKMARKS -> Icons.Outlined.BookmarkBorder
                    SavedTab.HIGHLIGHTS -> Icons.Filled.Highlight
                    SavedTab.NOTES -> Icons.Filled.NoteAlt
                    SavedTab.JOURNAL -> Icons.Filled.EditNote
                },
                title = tab.labelFor(lang),
                message = when (tab) {
                    SavedTab.BOOKMARKS -> AppStrings.bibleEmptyBookmarks(lang)
                    SavedTab.HIGHLIGHTS -> AppStrings.bibleEmptyHighlights(lang)
                    SavedTab.NOTES -> AppStrings.bibleEmptyNotes(lang)
                    SavedTab.JOURNAL -> AppStrings.bibleEmptyJournal(lang)
                },
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 28.dp),
            ) {
                item {
                    MissalCard {
                        verseEntries.forEachIndexed { index, entry ->
                            SavedEntryRow(
                                tab = tab,
                                entry = entry,
                                removeLabel = AppStrings.remove(lang),
                                onClick = { onSelectVerse(entry.bookId, entry.chapterNum, entry.verseNum) },
                                onRemove = {
                                    when (tab) {
                                        SavedTab.BOOKMARKS -> userData.setBookmarked(entry.key, false)
                                        SavedTab.HIGHLIGHTS -> userData.setHighlighted(entry.key, false)
                                        SavedTab.NOTES -> userData.removeNote(entry.key)
                                        SavedTab.JOURNAL -> Unit
                                    }
                                    version++
                                },
                            )
                            if (index != verseEntries.lastIndex) MissalDivider(startIndent = 16.dp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SavedEntryRow(
    tab: SavedTab,
    entry: SavedEntry,
    removeLabel: String,
    onClick: () -> Unit,
    onRemove: () -> Unit,
) {
    val typeColor = when (tab) {
        SavedTab.BOOKMARKS -> BOOKMARK_COLOR
        SavedTab.HIGHLIGHTS -> HIGHLIGHT_COLOR
        else -> NOTE_COLOR
    }
    val icon = when (tab) {
        SavedTab.BOOKMARKS -> Icons.Filled.Bookmark
        SavedTab.HIGHLIGHTS -> Icons.Filled.Highlight
        else -> Icons.Filled.NoteAlt
    }
    val onBg = MaterialTheme.colorScheme.onSurface
    val onBgDim = MaterialTheme.colorScheme.onSurfaceVariant

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(start = 16.dp, end = 4.dp, top = 8.dp, bottom = 14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Icon(icon, contentDescription = null, tint = typeColor, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "${entry.bookName} ${entry.chapterNum}:${entry.verseNum}",
                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = SerifFont),
                    color = onBg,
                )
            }
            IconButton(onClick = onRemove) {
                Icon(Icons.Filled.Close, contentDescription = removeLabel, tint = onBgDim, modifier = Modifier.size(18.dp))
            }
        }
        Text(
            text = entry.text,
            style = MaterialTheme.typography.bodyMedium,
            color = onBgDim,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(end = 12.dp),
        )
        if (!entry.note.isNullOrBlank()) {
            Text(
                text = entry.note,
                style = MaterialTheme.typography.bodySmall,
                fontStyle = FontStyle.Italic,
                color = typeColor,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 6.dp, end = 12.dp),
            )
        }
    }
}
