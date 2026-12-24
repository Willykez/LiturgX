package com.willykez.liturgx.ui.bible

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.willykez.liturgx.core.AppStrings
import com.willykez.liturgx.core.LocalAppLanguage
import com.willykez.liturgx.data.bible.BibleBookInfo
import com.willykez.liturgx.ui.theme.SerifFont

/**
 * Dual-column quick book & chapter picker modal for jumping anywhere in the 73-book
 * Catholic Bible directly from inside the reader in two taps.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickBookChapterSheet(
    books: List<BibleBookInfo>,
    currentBook: BibleBookInfo,
    currentChapter: Int,
    accent: Color,
    onDismiss: () -> Unit,
    onSelect: (BibleBookInfo, Int) -> Unit,
) {
    val lang = LocalAppLanguage.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedBook by remember(currentBook.id) { mutableStateOf(currentBook) }
    var filter by remember { mutableStateOf("") }
    val bookListState = rememberLazyListState()

    val filteredBooks = remember(books, filter) {
        if (filter.isBlank()) books
        else books.filter {
            it.swahiliName.contains(filter, ignoreCase = true) ||
                it.englishName.contains(filter, ignoreCase = true)
        }
    }

    LaunchedEffect(Unit) {
        val idx = filteredBooks.indexOfFirst { it.id == currentBook.id }
        if (idx >= 0) bookListState.scrollToItem((idx - 2).coerceAtLeast(0))
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.76f),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = AppStrings.quickJumpTitle(lang),
                    style = MaterialTheme.typography.titleLarge.copy(fontFamily = SerifFont),
                    color = MaterialTheme.colorScheme.onBackground,
                )
                IconButton(onClick = onDismiss, modifier = Modifier.testTag("quick_jump_close")) {
                    Icon(Icons.Filled.Close, contentDescription = AppStrings.close(lang))
                }
            }

            OutlinedTextField(
                value = filter,
                onValueChange = { filter = it },
                placeholder = { Text(AppStrings.bibleSearchBooksPlaceholder(lang)) },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                trailingIcon = if (filter.isNotEmpty()) {
                    {
                        IconButton(onClick = { filter = "" }) {
                            Icon(Icons.Filled.Close, contentDescription = AppStrings.clear(lang), modifier = Modifier.size(18.dp))
                        }
                    }
                } else null,
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = accent,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 4.dp)
                    .testTag("quick_jump_filter"),
            )

            Spacer(Modifier.height(8.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Side-by-side picker: Book wheel/list on the left, chapter grid on the right
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                LazyColumn(
                    state = bookListState,
                    modifier = Modifier
                        .weight(1.25f)
                        .fillMaxHeight(),
                    contentPadding = PaddingValues(vertical = 8.dp),
                ) {
                    items(filteredBooks, key = { it.id }) { book ->
                        val isSelected = book.id == selectedBook.id
                        Surface(
                            color = if (isSelected) accent.copy(alpha = 0.12f) else Color.Transparent,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedBook = book }
                                .testTag("quick_jump_book_${book.id}"),
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            ) {
                                Text(
                                    text = book.nameFor(lang),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (isSelected) accent else MaterialTheme.colorScheme.onBackground,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = AppStrings.bibleChaptersLabel(lang, book.chapterCount),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }

                VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .padding(12.dp),
                ) {
                    Text(
                        text = selectedBook.nameFor(lang),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = accent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(bottom = 10.dp),
                    )
                    val chapters = remember(selectedBook.id) { (1..selectedBook.chapterCount).toList() }
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 48.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 16.dp),
                    ) {
                        items(chapters) { ch ->
                            val isCurrent = selectedBook.id == currentBook.id && ch == currentChapter
                            Surface(
                                onClick = {
                                    onSelect(selectedBook, ch)
                                    onDismiss()
                                },
                                shape = RoundedCornerShape(10.dp),
                                color = if (isCurrent) accent.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                border = BorderStroke(
                                    1.dp,
                                    if (isCurrent) accent else MaterialTheme.colorScheme.outlineVariant,
                                ),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("quick_jump_ch_$ch"),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = ch.toString(),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isCurrent) accent else MaterialTheme.colorScheme.onBackground,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
