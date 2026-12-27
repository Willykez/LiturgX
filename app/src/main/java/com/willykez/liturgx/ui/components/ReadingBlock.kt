package com.willykez.liturgx.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.ImportContacts
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import com.willykez.liturgx.core.AppLanguage
import com.willykez.liturgx.core.AppStrings
import com.willykez.liturgx.core.LiturgicalColor
import com.willykez.liturgx.core.LocalAppLanguage
import com.willykez.liturgx.core.ReadingPresenter
import com.willykez.liturgx.data.bible.BibleBooks
import com.willykez.liturgx.data.bible.BiblePassage
import com.willykez.liturgx.data.bible.BibleRepository
import com.willykez.liturgx.data.bible.BilingualPassage
import com.willykez.liturgx.ui.theme.SerifFont
import com.willykez.liturgx.ui.theme.seasonAccent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class ReadingKind(val label: String, val icon: ImageVector) {
    WIMBO_WA_MWANZO("Wimbo wa Mwanzo", Icons.Filled.MusicNote),
    SOMO_LA_KWANZA("Somo la Kwanza", Icons.Filled.MenuBook),
    WIMBO("Wimbo wa Katikati", Icons.Filled.MusicNote),
    SOMO_LA_PILI("Somo la Pili", Icons.Filled.ImportContacts),
    SHANGILIO("Shangilio", Icons.Filled.AutoAwesome),
    INJILI("Injili", Icons.Filled.AutoStories),
}

private enum class ResolveState { IDLE, LOADING, RESOLVED, UNAVAILABLE }

/**
 * Clean, minimal missal reading row designed to live inside a unified [MissalCard].
 * When the optional Swahili Bible database is available, tapping expands the full verse text
 * inline with TTS read-aloud and open-in-Bible actions. When unavailable, tapping copies the
 * citation cleanly and the trailing icon opens a shareable missal card.
 */
@Composable
fun ReadingBlock(
    kind: ReadingKind,
    citation: String,
    color: LiturgicalColor,
    dateText: String,
    seasonLabel: String,
    tts: TtsController,
    isBibleAvailable: Boolean,
    label: String? = null,
    onOpenInBible: ((bookId: Int, chapterNum: Int, verseNum: Int) -> Unit)? = null,
) {
    val lang = LocalAppLanguage.current
    val accent = seasonAccent(color)
    val onBg = MaterialTheme.colorScheme.onSurface
    val onBgDim = MaterialTheme.colorScheme.onSurfaceVariant
    val context = LocalContext.current
    val repository = remember { BibleRepository(context.applicationContext) }
    val scope = rememberCoroutineScope()

    var expanded by remember(citation, lang) { mutableStateOf(false) }
    var copied by remember(citation) { mutableStateOf(false) }
    var resolveState by remember(citation, lang, isBibleAvailable) {
        mutableStateOf(if (isBibleAvailable) ResolveState.IDLE else ResolveState.UNAVAILABLE)
    }
    var passage by remember(citation, lang) { mutableStateOf<BiblePassage?>(null) }
    var bilingualPassage by remember(citation, lang) { mutableStateOf<BilingualPassage?>(null) }
    var inlineLang by remember(citation, lang) { mutableStateOf(lang) }
    var showShareCard by remember(citation) { mutableStateOf(false) }
    var pendingOpenInBible by remember(citation) { mutableStateOf(false) }

    LaunchedEffect(copied) {
        if (copied) {
            delay(1600)
            copied = false
        }
    }

    fun resolveIfNeeded() {
        if (!isBibleAvailable || resolveState != ResolveState.IDLE) return
        resolveState = ResolveState.LOADING
        scope.launch {
            val result = withContext(Dispatchers.IO) { repository.getPassage(citation, language = lang) }
            val bilingual = if (lang == AppLanguage.BOTH) {
                withContext(Dispatchers.IO) { repository.getBilingualPassage(citation) }
            } else null
            passage = result
            bilingualPassage = bilingual
            resolveState = if (result != null) ResolveState.RESOLVED else ResolveState.UNAVAILABLE
        }
    }

    LaunchedEffect(pendingOpenInBible, passage) {
        if (!pendingOpenInBible) return@LaunchedEffect
        val resolvedPassage = passage ?: return@LaunchedEffect
        val bookId = BibleBooks.resolveId(resolvedPassage.book)
        val firstVerse = resolvedPassage.verses.firstOrNull()
        if (bookId != null && firstVerse != null) {
            onOpenInBible?.invoke(bookId, firstVerse.chapter, firstVerse.verse)
        }
        pendingOpenInBible = false
    }

    val isGospel = kind == ReadingKind.INJILI
    val isEntranceAntiphon = kind == ReadingKind.WIMBO_WA_MWANZO
    val canExpand = isBibleAvailable && resolveState != ResolveState.UNAVAILABLE
    val chevronRotation by animateFloatAsState(if (expanded) 180f else 0f, label = "readingChevron")
    val responseLine = ReadingPresenter.massResponseFor(kind.name, lang)?.lineSequence()?.firstOrNull()
    val displayLabel = label ?: ReadingPresenter.labelFor(kind.name, lang)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                if (canExpand) {
                    resolveIfNeeded()
                    expanded = !expanded
                } else {
                    copyToClipboard(context, citation)
                    copied = true
                    Toast.makeText(context, AppStrings.copied(lang, citation), Toast.LENGTH_SHORT).show()
                }
            }
            .padding(start = 16.dp, end = 6.dp, top = 14.dp, bottom = 14.dp)
            .testTag("reading_row_${kind.name.lowercase()}"),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    if (isEntranceAntiphon) {
                        Icon(
                            imageVector = kind.icon,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(13.dp),
                        )
                    }
                    Text(
                        text = displayLabel.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isGospel || isEntranceAntiphon) accent else onBgDim,
                    )
                }
                Spacer(Modifier.height(3.dp))
                Text(
                    text = citation,
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = SerifFont),
                    color = onBg,
                )
                if (responseLine != null && !expanded) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = responseLine,
                        style = MaterialTheme.typography.bodySmall,
                        color = onBgDim,
                        fontStyle = FontStyle.Italic,
                    )
                }
            }

            if (resolveState == ResolveState.LOADING) {
                CircularProgressIndicator(
                    modifier = Modifier
                        .padding(horizontal = 12.dp)
                        .size(18.dp),
                    strokeWidth = 2.dp,
                    color = accent,
                )
            }

            IconButton(
                onClick = {
                    val resolvedPassage = passage
                    val bp = bilingualPassage
                    val toCopy = if (expanded && bp != null) {
                        val formatted = when (inlineLang) {
                            AppLanguage.SW -> bp.swahiliText()
                            AppLanguage.EN -> bp.englishText()
                            AppLanguage.BOTH -> bp.formatPlainText()
                        }
                        "${bp.citation}\n\n$formatted"
                    } else if (expanded && resolvedPassage != null) {
                        "${resolvedPassage.citation}\n\n${resolvedPassage.renderedText()}"
                    } else {
                        citation
                    }
                    copyToClipboard(context, toCopy)
                    copied = true
                },
                modifier = Modifier.testTag("copy_reading_${kind.name.lowercase()}"),
            ) {
                Icon(
                    imageVector = if (copied) Icons.Filled.Check else Icons.Filled.ContentCopy,
                    contentDescription = AppStrings.copy(lang),
                    tint = if (copied) accent else onBgDim,
                    modifier = Modifier.size(18.dp),
                )
            }

            if (canExpand) {
                IconButton(
                    onClick = {
                        resolveIfNeeded()
                        expanded = !expanded
                    },
                ) {
                    Icon(
                        imageVector = Icons.Filled.ExpandMore,
                        contentDescription = AppStrings.readScripture(lang, expanded),
                        tint = onBgDim,
                        modifier = Modifier
                            .size(20.dp)
                            .rotate(chevronRotation),
                    )
                }
            } else {
                IconButton(
                    onClick = { showShareCard = true },
                    modifier = Modifier.testTag("share_card_${kind.name.lowercase()}"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Image,
                        contentDescription = AppStrings.shareAsImage(lang),
                        tint = onBgDim,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = expanded && resolveState == ResolveState.RESOLVED,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
        ) {
            val bp = bilingualPassage
            val text = when {
                bp != null && inlineLang == AppLanguage.SW -> bp.swahiliText()
                bp != null && inlineLang == AppLanguage.EN -> bp.englishText()
                bp != null -> bp.swahiliText() // Keep spoken TTS natural rather than mixing languages mid-sentence
                else -> passage?.renderedText().orEmpty()
            }
            val isReading = tts.currentlyReadingId == citation
            Column(modifier = Modifier.padding(end = 10.dp, top = 12.dp)) {
                MissalDivider(startIndent = 0.dp)
                Spacer(Modifier.height(12.dp))
                if (lang == AppLanguage.BOTH && bp != null) {
                    BilingualPassageView(
                        passage = bp,
                        activeLang = inlineLang,
                        accent = accent,
                        onSelectLang = { inlineLang = it },
                    )
                } else {
                    Text(
                        text = passage?.renderedText().orEmpty(),
                        style = MaterialTheme.typography.bodyLarge,
                        color = onBg,
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(
                        onClick = {
                            if (isReading) {
                                tts.stop()
                            } else {
                                val started = tts.speak(citation, text)
                                if (!started) {
                                    Toast.makeText(
                                        context,
                                        AppStrings.ttsUnavailable(lang),
                                        Toast.LENGTH_SHORT,
                                    ).show()
                                }
                            }
                        },
                    ) {
                        Icon(
                            if (isReading) Icons.Filled.Stop else Icons.Filled.VolumeUp,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(if (isReading) AppStrings.stop(lang) else AppStrings.listen(lang), color = accent)
                    }
                    TextButton(onClick = { showShareCard = true }) {
                        Icon(
                            Icons.Outlined.Image,
                            contentDescription = null,
                            tint = onBgDim,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(AppStrings.card(lang), color = onBgDim)
                    }
                    if (onOpenInBible != null) {
                        TextButton(
                            onClick = {
                                pendingOpenInBible = true
                                resolveIfNeeded()
                            },
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.OpenInNew,
                                contentDescription = null,
                                tint = onBgDim,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(AppStrings.tabBible(lang), color = onBgDim)
                        }
                    }
                }
            }
        }
    }

    if (showShareCard) {
        val response = ReadingPresenter.massResponseFor(kind.name, inlineLang)
        val bp = bilingualPassage
        val cardBody = when {
            bp != null && inlineLang == AppLanguage.SW -> bp.swahiliText()
            bp != null && inlineLang == AppLanguage.EN -> bp.englishText()
            bp != null -> bp.formatPlainText()
            else -> passage?.renderedText() ?: citation
        }
        ShareCardDialog(
            dateText = dateText,
            seasonText = seasonLabel,
            kindLabel = displayLabel,
            citation = citation,
            passage = cardBody,
            responseText = response,
            liturgicalColor = color,
            onDismiss = { showShareCard = false },
        )
    }
}

private fun copyToClipboard(context: Context, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText("Andiko", text))
}
