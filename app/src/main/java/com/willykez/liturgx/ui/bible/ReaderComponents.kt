package com.willykez.liturgx.ui.bible

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Highlight
import androidx.compose.material.icons.filled.IosShare
import androidx.compose.material.icons.filled.NoteAlt
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.NoteAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.willykez.liturgx.core.AppLanguage
import com.willykez.liturgx.core.AppStrings
import com.willykez.liturgx.data.bible.ParallelChapterLine

@Composable
internal fun SingleVerseLine(
    position: Int,
    text: String,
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
                vertical = if (paragraphMode) 2.dp else 5.dp,
                horizontal = if (emphasized || isHighlighted) 8.dp else 0.dp,
            ),
    ) {
        if (showVerseNumber && !paragraphMode) {
            Text(
                text = position.toString(),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                color = accent,
                modifier = Modifier
                    .padding(top = 4.dp, end = 6.dp)
                    .width(24.dp),
            )
        }
        Text(
            text = text,
            style = MaterialTheme.typography.bodyLarge.copy(fontFamily = scriptureFont),
            color = onBg,
            modifier = Modifier.weight(1f),
        )
        VerseStatusBadges(isBookmarked = isBookmarked, hasNote = hasNote, accent = accent)
    }
}

/**
 * Renders one verse in bilingual SW+EN mode:
 * - On wide panes (sideBySide = true), Swahili & English sit side by side in balanced columns.
 * - On narrow phones (sideBySide = false), English sits cleanly below Swahili in soft italic.
 */
@Composable
internal fun ParallelVerseLine(
    line: ParallelChapterLine,
    sideBySide: Boolean,
    emphasized: Boolean,
    isHighlighted: Boolean,
    isBookmarked: Boolean,
    hasNote: Boolean,
    showVerseNumber: Boolean,
    scriptureFont: FontFamily,
    accent: Color,
    onBg: Color,
    onBgDim: Color,
    onTap: () -> Unit,
    onLongPress: () -> Unit,
) {
    val background = when {
        emphasized -> accent.copy(alpha = 0.14f)
        isHighlighted -> accent.copy(alpha = 0.18f)
        else -> Color.Transparent
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(background)
            .combinedClickable(onClick = onTap, onLongClick = onLongPress)
            .padding(
                vertical = 7.dp,
                horizontal = if (emphasized || isHighlighted) 8.dp else 0.dp,
            ),
    ) {
        if (showVerseNumber) {
            Text(
                text = line.position.toString(),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                color = accent,
                modifier = Modifier
                    .padding(top = 3.dp, end = 6.dp)
                    .width(24.dp),
            )
        }
        if (sideBySide && line.enText != null) {
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(
                    text = line.swText,
                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = scriptureFont, lineHeight = 23.sp),
                    color = onBg,
                    modifier = Modifier.weight(1f),
                )
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .padding(vertical = 2.dp),
                ) {
                    VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
                Text(
                    text = line.enText,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = scriptureFont,
                        fontStyle = FontStyle.Italic,
                        lineHeight = 23.sp,
                    ),
                    color = onBgDim,
                    modifier = Modifier.weight(1f),
                )
            }
        } else {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = line.swText,
                    style = MaterialTheme.typography.bodyLarge.copy(fontFamily = scriptureFont),
                    color = onBg,
                )
                if (line.enText != null) {
                    Text(
                        text = line.enText,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = scriptureFont,
                            fontStyle = FontStyle.Italic,
                            lineHeight = 21.sp,
                        ),
                        color = onBgDim,
                    )
                }
            }
        }
        VerseStatusBadges(isBookmarked = isBookmarked, hasNote = hasNote, accent = accent)
    }
}

@Composable
private fun VerseStatusBadges(isBookmarked: Boolean, hasNote: Boolean, accent: Color) {
    if (!isBookmarked && !hasNote) return
    Row(modifier = Modifier.padding(start = 4.dp, top = 4.dp)) {
        if (isBookmarked) {
            Icon(Icons.Filled.Bookmark, contentDescription = null, tint = accent, modifier = Modifier.size(14.dp))
        }
        if (hasNote) {
            Icon(Icons.Filled.NoteAlt, contentDescription = null, tint = accent, modifier = Modifier.size(14.dp).padding(start = 2.dp))
        }
    }
}

@Composable
internal fun SelectionActionRow(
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
internal fun ReaderNoteDialog(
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
                minLines = 3,
                maxLines = 8,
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
