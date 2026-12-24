package com.willykez.liturgx.ui.bible

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SubdirectoryArrowRight
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.willykez.liturgx.core.AppStrings
import com.willykez.liturgx.core.LiturgicalColor
import com.willykez.liturgx.core.LocalAppLanguage
import com.willykez.liturgx.data.RecentSearchesStore
import com.willykez.liturgx.data.bible.BibleBookInfo
import com.willykez.liturgx.data.bible.BibleBrowseRepository
import com.willykez.liturgx.data.bible.SearchMode
import com.willykez.liturgx.data.bible.SearchResult
import com.willykez.liturgx.data.bible.SearchScope
import com.willykez.liturgx.ui.components.MissalCard
import com.willykez.liturgx.ui.components.MissalDivider
import com.willykez.liturgx.ui.components.MissalEmptyState
import com.willykez.liturgx.ui.components.MissalRow
import com.willykez.liturgx.ui.components.OneUiHistoryChips
import com.willykez.liturgx.ui.theme.SerifFont
import com.willykez.liturgx.ui.theme.seasonAccent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

private const val SEARCH_DEBOUNCE_MS = 280L
private const val MIN_QUERY_LENGTH = 2

@Composable
fun BibleSearchScreen(
    color: LiturgicalColor,
    repository: BibleBrowseRepository,
    books: List<BibleBookInfo>,
    isBibleAvailable: Boolean,
    onBack: () -> Unit,
    onSelectResult: (SearchResult) -> Unit,
) {
    val lang = LocalAppLanguage.current
    val onBg = MaterialTheme.colorScheme.onBackground
    val onBgDim = MaterialTheme.colorScheme.onSurfaceVariant
    val accent = seasonAccent(color)
    val context = LocalContext.current
    val recentStore = remember { RecentSearchesStore(context) }

    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<SearchResult>>(emptyList()) }
    var isSearching by remember { mutableStateOf(false) }
    var mode by remember { mutableStateOf(SearchMode.PHRASE) }
    var scope by remember { mutableStateOf<SearchScope>(SearchScope.WholeBible) }
    var showBookPicker by remember { mutableStateOf(false) }
    var recentSearches by remember { mutableStateOf(recentStore.recentSearches()) }
    var referenceHit by remember { mutableStateOf<SearchResult?>(null) }
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(query, lang, isBibleAvailable) {
        referenceHit = if (isBibleAvailable) {
            withContext(Dispatchers.IO) { repository.resolveReference(query, lang) }
        } else null
    }

    LaunchedEffect(query, mode, scope, lang, isBibleAvailable) {
        val term = query.trim()
        if (!isBibleAvailable || term.length < MIN_QUERY_LENGTH) {
            results = emptyList()
            isSearching = false
            return@LaunchedEffect
        }
        isSearching = true
        delay(SEARCH_DEBOUNCE_MS)
        val found = withContext(Dispatchers.IO) { repository.search(term, mode, scope, lang) }
        results = found
        isSearching = false
        if (found.isNotEmpty()) {
            recentStore.record(term)
            recentSearches = recentStore.recentSearches()
        }
    }

    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    Column(Modifier.fillMaxSize().padding(top = 6.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("bible_search_back"),
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = AppStrings.back(lang), tint = onBg)
            }
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp)
                    .focusRequester(focusRequester)
                    .testTag("bible_search_input"),
                placeholder = { Text(AppStrings.bibleSearchPlaceholder(lang)) },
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
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = accent,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    cursorColor = accent,
                ),
            )
        }

        if (!isBibleAvailable) {
            MissalEmptyState(
                icon = Icons.Filled.Search,
                title = AppStrings.searchScripture(lang),
                message = AppStrings.bibleSearchNeedDb(lang),
            )
            return@Column
        }

        Spacer(Modifier.height(10.dp))

        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item { ScopeChip(AppStrings.bibleWholeBible(lang), scope is SearchScope.WholeBible, accent) { scope = SearchScope.WholeBible } }
            item { ScopeChip(AppStrings.bibleOldTestament(lang), scope is SearchScope.OldTestament, accent) { scope = SearchScope.OldTestament } }
            item { ScopeChip(AppStrings.bibleNewTestament(lang), scope is SearchScope.NewTestament, accent) { scope = SearchScope.NewTestament } }
            item {
                val bookScope = scope as? SearchScope.Book
                ScopeChip(bookScope?.bookName ?: AppStrings.bibleBookScope(lang), bookScope != null, accent) { showBookPicker = true }
            }
        }

        Spacer(Modifier.height(4.dp))

        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item { ScopeChip(AppStrings.biblePhraseMode(lang), mode == SearchMode.PHRASE, accent) { mode = SearchMode.PHRASE } }
            item { ScopeChip(AppStrings.bibleAnyWordMode(lang), mode == SearchMode.ANY_WORD, accent) { mode = SearchMode.ANY_WORD } }
        }

        Spacer(Modifier.height(12.dp))

        referenceHit?.let { hit ->
            MissalCard(modifier = Modifier.padding(horizontal = 20.dp)) {
                MissalRow(
                    title = AppStrings.bibleGoTo(lang, "${hit.bookName} ${hit.chapterNum}:${hit.verseNum}"),
                    subtitle = hit.text,
                    leading = {
                        Icon(
                            Icons.Filled.SubdirectoryArrowRight,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(18.dp),
                        )
                    },
                    showChevron = true,
                    onClick = {
                        recentStore.record(query.trim())
                        onSelectResult(hit)
                    },
                )
            }
            Spacer(Modifier.height(12.dp))
        }

        when {
            query.isBlank() && recentSearches.isNotEmpty() -> {
                Column(Modifier.padding(horizontal = 20.dp)) {
                    Text(
                        text = AppStrings.bibleRecentSearches(lang),
                        style = MaterialTheme.typography.labelMedium,
                        color = onBgDim,
                        modifier = Modifier.padding(bottom = 8.dp),
                    )
                    OneUiHistoryChips(
                        terms = recentSearches,
                        accent = accent,
                        onSelect = { term -> query = term },
                        onRemove = { term ->
                            recentStore.remove(term)
                            recentSearches = recentStore.recentSearches()
                        },
                    )
                }
            }
            isSearching -> {
                Box(Modifier.fillMaxWidth().padding(top = 40.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = accent)
                }
            }
            query.trim().length >= MIN_QUERY_LENGTH && results.isEmpty() -> {
                MissalEmptyState(
                    icon = Icons.Filled.Search,
                    title = AppStrings.noResults(lang),
                    message = AppStrings.bibleNoSearchHits(lang, query.trim()),
                )
            }
            results.isNotEmpty() -> {
                LazyColumn(
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 28.dp),
                ) {
                    item {
                        MissalCard {
                            results.forEachIndexed { index, result ->
                                SearchResultRow(
                                    result = result,
                                    highlightTerms = if (mode == SearchMode.ANY_WORD) {
                                        query.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
                                    } else {
                                        listOf(query.trim())
                                    },
                                    accent = accent,
                                    onClick = { onSelectResult(result) },
                                )
                                if (index != results.lastIndex) MissalDivider()
                            }
                        }
                    }
                }
            }
        }
    }

    if (showBookPicker) {
        val searchableBooks = remember(books) { books.filter { it.isInSqlite } }
        BookPickerDialog(
            title = AppStrings.bibleChooseBook(lang),
            books = searchableBooks,
            onSelect = { book ->
                scope = SearchScope.Book(book.id, book.nameFor(lang))
                showBookPicker = false
            },
            onDismiss = { showBookPicker = false },
        )
    }
}

@Composable
private fun ScopeChip(label: String, selected: Boolean, accent: Color, onClick: () -> Unit) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label) },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = accent.copy(alpha = 0.14f),
            selectedLabelColor = accent,
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = MaterialTheme.colorScheme.outlineVariant,
            selectedBorderColor = accent.copy(alpha = 0.35f),
        ),
    )
}

@Composable
private fun BookPickerDialog(
    title: String,
    books: List<BibleBookInfo>,
    onSelect: (BibleBookInfo) -> Unit,
    onDismiss: () -> Unit,
) {
    val lang = LocalAppLanguage.current
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 480.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(MaterialTheme.colorScheme.background)
                .padding(vertical = 14.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
            )
            LazyColumn(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp)) {
                item {
                    MissalCard {
                        books.forEachIndexed { index, book ->
                            MissalRow(
                                title = book.nameFor(lang),
                                subtitle = AppStrings.bibleChaptersLabel(lang, book.chapterCount),
                                onClick = { onSelect(book) },
                            )
                            if (index != books.lastIndex) MissalDivider()
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchResultRow(
    result: SearchResult,
    highlightTerms: List<String>,
    accent: Color,
    onClick: () -> Unit,
) {
    val onBg = MaterialTheme.colorScheme.onSurface
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Text(
            text = "${result.bookName} ${result.chapterNum}:${result.verseNum}",
            style = MaterialTheme.typography.titleSmall.copy(fontFamily = SerifFont),
            color = accent,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = highlightMatches(result.text, highlightTerms, accent),
            style = MaterialTheme.typography.bodyMedium,
            color = onBg,
        )
    }
}

private fun highlightMatches(text: String, terms: List<String>, accent: Color) = buildAnnotatedString {
    val validTerms = terms.filter { it.isNotBlank() }
    if (validTerms.isEmpty()) {
        append(text)
        return@buildAnnotatedString
    }

    var cursor = 0
    while (cursor < text.length) {
        var bestIndex = -1
        var bestLength = 0
        for (term in validTerms) {
            val idx = text.indexOf(term, cursor, ignoreCase = true)
            if (idx in 0 until (if (bestIndex == -1) Int.MAX_VALUE else bestIndex)) {
                bestIndex = idx
                bestLength = term.length
            } else if (idx == bestIndex && term.length > bestLength) {
                bestLength = term.length
            }
        }
        if (bestIndex == -1) {
            append(text.substring(cursor))
            break
        }
        append(text.substring(cursor, bestIndex))
        withStyle(SpanStyle(color = accent, fontWeight = FontWeight.Bold)) {
            append(text.substring(bestIndex, bestIndex + bestLength))
        }
        cursor = bestIndex + bestLength
    }
}
