package com.willykez.liturgx.ui.bible

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.willykez.liturgx.core.AppStrings
import com.willykez.liturgx.core.LiturgicalColor
import com.willykez.liturgx.core.LocalAppLanguage
import com.willykez.liturgx.data.bible.BibleBookInfo
import com.willykez.liturgx.ui.components.MissalCard
import com.willykez.liturgx.ui.theme.SerifFont
import com.willykez.liturgx.ui.theme.seasonAccent

@Composable
fun ChapterGridScreen(
    book: BibleBookInfo,
    color: LiturgicalColor,
    isBibleAvailable: Boolean,
    onBack: () -> Unit,
    onSelectChapter: (Int) -> Unit,
) {
    val lang = LocalAppLanguage.current
    val onBg = MaterialTheme.colorScheme.onBackground
    val onBgDim = MaterialTheme.colorScheme.onSurfaceVariant
    val accent = seasonAccent(color)

    Column(Modifier.fillMaxSize().padding(top = 6.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("chapter_grid_back"),
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = AppStrings.bibleBackToBooks(lang),
                    tint = onBg,
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = book.nameFor(lang),
                    style = MaterialTheme.typography.headlineSmall.copy(fontFamily = SerifFont),
                    color = onBg,
                )
                Text(
                    text = "${AppStrings.bibleChooseChapter(lang)} \u00b7 ${AppStrings.bibleChaptersLabel(lang, book.chapterCount)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = onBgDim,
                )
            }
        }

        if (!book.isInSqlite && isBibleAvailable) {
            MissalCard(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                Text(
                    text = AppStrings.bibleDeuterocanonNote(lang),
                    style = MaterialTheme.typography.bodySmall,
                    color = onBgDim,
                    modifier = Modifier.padding(14.dp),
                )
            }
        }

        Spacer(Modifier.height(4.dp))

        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 56.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            items(book.chapterCount) { index ->
                val chapterNum = index + 1
                Surface(
                    onClick = { onSelectChapter(chapterNum) },
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .aspectRatio(1f)
                        .testTag("chapter_tile_$chapterNum"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = chapterNum.toString(),
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = SerifFont),
                            color = if (book.isInSqlite) accent else onBgDim,
                            fontWeight = FontWeight.Medium,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }
    }
}
