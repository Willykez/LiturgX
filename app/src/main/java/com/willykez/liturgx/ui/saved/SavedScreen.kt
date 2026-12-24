package com.willykez.liturgx.ui.saved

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
import androidx.compose.material.icons.filled.Highlight
import androidx.compose.material.icons.filled.NoteAlt
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import com.willykez.liturgx.data.bible.BibleBookInfo
import com.willykez.liturgx.data.bible.BibleBrowseRepository
import com.willykez.liturgx.data.bible.BibleUserDataStore
import com.willykez.liturgx.ui.components.MissalCard
import com.willykez.liturgx.ui.components.MissalDivider
import com.willykez.liturgx.ui.components.MissalEmptyState
import com.willykez.liturgx.ui.theme.SerifFont
import com.willykez.liturgx.ui.theme.seasonAccent

private enum class SavedTab {
    BOOKMARKS, HIGHLIGHTS, NOTES;

    fun labelFor(lang: AppLanguage): String = when (this) {
        BOOKMARKS -> AppStrings.bibleSavedBookmarks(lang)
        HIGHLIGHTS -> AppStrings.bibleSavedHighlights(lang)
        NOTES -> AppStrings.bibleSavedNotes(lang)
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
    val repository = remember { BibleBrowseRepository(context.applicationContext) }
    val userData = remember { BibleUserDataStore(context) }
    val accent = seasonAccent(color)

    if (!isBibleAvailable) {
        MissalEmptyState(
            icon = Icons.Outlined.BookmarkBorder,
            title = AppStrings.bibleSavedTab(lang),
            message = AppStrings.bibleSavedNeedDb(lang),
            modifier = modifier,
        )
        return
    }

    var tab by remember { mutableStateOf(SavedTab.BOOKMARKS) }
    var version by remember { mutableIntStateOf(0) }
    val bookNameById = remember(books, lang) { books.associate { it.id to it.nameFor(lang) } }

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

    val entries = remember(tab, version, books, lang) {
        when (tab) {
            SavedTab.BOOKMARKS -> userData.allBookmarkKeys().mapNotNull { resolve(it) }
            SavedTab.HIGHLIGHTS -> userData.allHighlightKeys().mapNotNull { resolve(it) }
            SavedTab.NOTES -> userData.allNotes().mapNotNull { (key, note) -> resolve(key, note) }
        }.sortedWith(compareBy({ it.bookId }, { it.chapterNum }, { it.verseNum }))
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
                    label = { Text(option.labelFor(lang), maxLines = 1) },
                    modifier = Modifier.testTag("saved_tab_${option.name.lowercase()}"),
                )
            }
        }

        Spacer(Modifier.height(6.dp))

        if (entries.isEmpty()) {
            MissalEmptyState(
                icon = when (tab) {
                    SavedTab.BOOKMARKS -> Icons.Outlined.BookmarkBorder
                    SavedTab.HIGHLIGHTS -> Icons.Filled.Highlight
                    SavedTab.NOTES -> Icons.Filled.NoteAlt
                },
                title = tab.labelFor(lang),
                message = when (tab) {
                    SavedTab.BOOKMARKS -> AppStrings.bibleEmptyBookmarks(lang)
                    SavedTab.HIGHLIGHTS -> AppStrings.bibleEmptyHighlights(lang)
                    SavedTab.NOTES -> AppStrings.bibleEmptyNotes(lang)
                },
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 28.dp),
            ) {
                item {
                    MissalCard {
                        entries.forEachIndexed { index, entry ->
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
                                    }
                                    version++
                                },
                            )
                            if (index != entries.lastIndex) MissalDivider(startIndent = 16.dp)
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
        SavedTab.NOTES -> NOTE_COLOR
    }
    val icon = when (tab) {
        SavedTab.BOOKMARKS -> Icons.Filled.Bookmark
        SavedTab.HIGHLIGHTS -> Icons.Filled.Highlight
        SavedTab.NOTES -> Icons.Filled.NoteAlt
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
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f),
            ) {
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
