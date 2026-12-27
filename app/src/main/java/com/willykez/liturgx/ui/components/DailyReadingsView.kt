package com.willykez.liturgx.ui.components

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.IosShare
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.TextSnippet
import androidx.compose.material.icons.outlined.Circle
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import com.willykez.liturgx.core.AppLanguage
import com.willykez.liturgx.core.AppStrings
import com.willykez.liturgx.core.LiturgicalPreface
import com.willykez.liturgx.core.LocalAppLanguage
import com.willykez.liturgx.core.ReadingPresenter
import com.willykez.liturgx.core.SwahiliDate
import com.willykez.liturgx.data.DailyJournalStore
import com.willykez.liturgx.data.DayResult
import com.willykez.liturgx.data.bible.BibleRepository
import com.willykez.liturgx.data.sharing.DailyReadingPdfGenerator
import com.willykez.liturgx.data.sharing.DailyReadingShareFormatter
import com.willykez.liturgx.data.sharing.DayCardReading
import com.willykez.liturgx.ui.theme.seasonAccent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class SharePreparing { NONE, TEXT, PDF }

@Composable
fun DailyReadingsView(
    dayResult: DayResult,
    isBibleAvailable: Boolean,
    preface: LiturgicalPreface? = null,
    showHeader: Boolean = true,
    isCompleted: Boolean = false,
    onToggleCompleted: (() -> Unit)? = null,
    extraHeaderContent: (@Composable () -> Unit)? = null,
    extraFooterContent: (@Composable () -> Unit)? = null,
    listState: LazyListState = rememberLazyListState(),
    onOpenInBible: ((bookId: Int, chapterNum: Int, verseNum: Int) -> Unit)? = null,
    onOpenSaint: ((saintId: Int) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val lang = LocalAppLanguage.current
    val resolved = dayResult.resolved
    val accent = seasonAccent(resolved.color)
    val onBg = MaterialTheme.colorScheme.onBackground
    val onBgDim = MaterialTheme.colorScheme.onSurfaceVariant
    val d = resolved.date
    val dateLine = "${SwahiliDate.weekdayName(d.dayOfWeek, lang)}, ${d.dayOfMonth} ${SwahiliDate.monthName(d.monthValue, lang)} ${d.year}"
    val title = resolved.overridingSaint?.jina ?: resolved.label
    val colorName = resolved.color.labelFor(lang).replaceFirstChar { it.uppercase() }

    val context = LocalContext.current
    val repository = remember { BibleRepository(context.applicationContext) }
    val tts = rememberTtsController(lang)
    val scope = rememberCoroutineScope()

    var preparing by remember(dayResult) { mutableStateOf(SharePreparing.NONE) }
    var showShareMenu by remember(dayResult) { mutableStateOf(false) }
    var showImageCard by remember(dayResult) { mutableStateOf(false) }
    var dayCardReadings by remember(dayResult) { mutableStateOf<List<DayCardReading>?>(null) }
    var pdfFile by remember(dayResult) { mutableStateOf<java.io.File?>(null) }
    var showPdfPreview by remember(dayResult) { mutableStateOf(false) }
    var prefaceExpanded by remember(dayResult) { mutableStateOf(false) }
    val journalStore = remember { DailyJournalStore(context.applicationContext) }
    var journalVersion by remember(d) { mutableIntStateOf(0) }
    val reflectionText = remember(d, journalVersion) { journalStore.getEntry(d).orEmpty() }
    var showJournalDialog by remember(d) { mutableStateOf(false) }

    val items = remember(dayResult, lang) {
        ReadingPresenter.present(dayResult.readings).map {
            it.copy(label = ReadingPresenter.localizeLabel(it.label, it.kindKey, lang))
        }
    }

    suspend fun resolveDayCardReadings(): List<DayCardReading> =
        withContext(Dispatchers.IO) {
            items.map { item ->
                val text = if (isBibleAvailable) {
                    if (lang == AppLanguage.BOTH) {
                        repository.getBilingualPassage(item.citation)?.formatPlainText()
                            ?: repository.getPassage(item.citation, language = lang)?.renderedText()
                    } else {
                        repository.getPassage(item.citation, language = lang)?.renderedText()
                    }
                } else null
                DayCardReading(
                    kindLabel = item.label,
                    citation = item.citation,
                    passageText = text ?: item.citation,
                    responseText = ReadingPresenter.massResponseFor(item.kindKey, lang),
                )
            }
        }

    fun shareAsText() {
        if (preparing != SharePreparing.NONE) return
        preparing = SharePreparing.TEXT
        scope.launch {
            val (passages, bilingualPassages) = withContext(Dispatchers.IO) {
                if (isBibleAvailable) {
                    val p = items.associate { it.citation to repository.getPassage(it.citation, language = lang) }
                    val bp = if (lang == AppLanguage.BOTH) {
                        items.associate { it.citation to repository.getBilingualPassage(it.citation) }
                    } else {
                        emptyMap()
                    }
                    p to bp
                } else {
                    emptyMap<String, com.willykez.liturgx.data.bible.BiblePassage?>() to
                        emptyMap<String, com.willykez.liturgx.data.bible.BilingualPassage?>()
                }
            }
            val text = DailyReadingShareFormatter.format(
                dayResult = dayResult,
                dateLine = dateLine,
                items = items,
                passages = passages,
                language = lang,
                bilingualPassages = bilingualPassages,
            )
            preparing = SharePreparing.NONE
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, text)
            }
            context.startActivity(Intent.createChooser(sendIntent, AppStrings.massReadings(lang)))
        }
    }

    fun shareAsImage() {
        if (preparing != SharePreparing.NONE) return
        scope.launch {
            dayCardReadings = resolveDayCardReadings()
            showImageCard = true
        }
    }

    fun shareAsPdf() {
        if (preparing != SharePreparing.NONE) return
        preparing = SharePreparing.PDF
        scope.launch {
            val readings = resolveDayCardReadings()
            val file = withContext(Dispatchers.IO) {
                DailyReadingPdfGenerator.generate(context, dateLine, title, resolved.color, readings, language = lang)
            }
            preparing = SharePreparing.NONE
            pdfFile = file
            showPdfPreview = true
        }
    }

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = if (extraHeaderContent != null) 14.dp else if (showHeader) 8.dp else 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        if (extraHeaderContent != null) {
            item { extraHeaderContent() }
        } else if (showHeader) {
            item {
                Column(modifier = Modifier.fillMaxWidth()) {
                    val eyebrow = buildString {
                        append(resolved.season.labelFor(lang))
                        resolved.cycleYear?.let { append(" \u00b7 ${AppStrings.yearCycleLabel(lang, it)}") }
                        resolved.weekdayCycle?.let { append(" \u00b7 ${AppStrings.weekdayCycleLabel(lang, it)}") }
                    }
                    Text(
                        text = eyebrow.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = accent,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = title,
                        style = MaterialTheme.typography.displaySmall,
                        color = onBg,
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = dateLine,
                            style = MaterialTheme.typography.bodyMedium,
                            color = onBgDim,
                            modifier = Modifier.weight(1f),
                        )
                        LiturgicalPill(label = colorName, dotColor = accent)
                    }

                    resolved.overridingSaint?.let { saint ->
                        Spacer(Modifier.height(10.dp))
                        Surface(
                            onClick = { onOpenSaint?.invoke(saint.id) },
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.testTag("saint_rank_chip"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    Icons.Filled.Star,
                                    contentDescription = null,
                                    tint = accent,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = "${saint.daraja} \u00b7 ${resolved.label}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = onBg,
                                )
                            }
                        }
                    }

                    dayResult.optionalMemorial?.let { memorial ->
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = AppStrings.optionalMemorial(lang, memorial.jina),
                            style = MaterialTheme.typography.bodySmall,
                            color = onBgDim,
                            fontStyle = FontStyle.Italic,
                        )
                    }
                }
            }
        }

        // Transferred solemnity notice (GNLYC §60 — St. Joseph, Annunciation, Immaculate Conception)
        resolved.transferredNote?.let { note ->
            item {
                TransferredSolemnityBanner(
                    note = note,
                    isTransferredOut = resolved.isTransferredOut,
                    accent = accent,
                    lang = lang,
                )
            }
        }

        // Readings section inside one cohesive missal card
        item {
            Column {
                MissalSectionHeader(
                    title = AppStrings.massReadings(lang),
                    trailing = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (onToggleCompleted != null) {
                                Surface(
                                    onClick = onToggleCompleted,
                                    shape = RoundedCornerShape(50),
                                    color = if (isCompleted) accent.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier.testTag("mark_read_toggle"),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    ) {
                                        Icon(
                                            imageVector = if (isCompleted) Icons.Filled.CheckCircle else Icons.Outlined.Circle,
                                            contentDescription = AppStrings.markReadDesc(lang, isCompleted),
                                            tint = if (isCompleted) accent else onBgDim,
                                            modifier = Modifier.size(15.dp),
                                        )
                                        Text(
                                            text = if (isCompleted) AppStrings.readDone(lang) else AppStrings.markRead(lang),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (isCompleted) accent else onBgDim,
                                        )
                                    }
                                }
                            }

                            Box {
                                IconButton(
                                    onClick = { showShareMenu = true },
                                    enabled = preparing == SharePreparing.NONE,
                                    modifier = Modifier.testTag("share_day_button"),
                                ) {
                                    if (preparing != SharePreparing.NONE) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            strokeWidth = 2.dp,
                                            color = accent,
                                        )
                                    } else {
                                        Icon(
                                            Icons.Filled.IosShare,
                                            contentDescription = AppStrings.shareDayReadings(lang),
                                            tint = onBgDim,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                }
                                DropdownMenu(
                                    expanded = showShareMenu,
                                    onDismissRequest = { showShareMenu = false },
                                ) {
                                    DropdownMenuItem(
                                        text = { Text(AppStrings.shareAsText(lang)) },
                                        leadingIcon = { Icon(Icons.Filled.TextSnippet, contentDescription = null) },
                                        onClick = { showShareMenu = false; shareAsText() },
                                    )
                                    DropdownMenuItem(
                                        text = { Text(AppStrings.shareAsImage(lang)) },
                                        leadingIcon = { Icon(Icons.Outlined.Image, contentDescription = null) },
                                        onClick = { showShareMenu = false; shareAsImage() },
                                    )
                                    DropdownMenuItem(
                                        text = { Text(AppStrings.saveAsPdf(lang)) },
                                        leadingIcon = { Icon(Icons.Filled.PictureAsPdf, contentDescription = null) },
                                        onClick = { showShareMenu = false; shareAsPdf() },
                                    )
                                }
                            }
                        }
                    },
                )

                if (items.isNotEmpty()) {
                    MissalCard {
                        items.forEachIndexed { index, item ->
                            ReadingBlock(
                                kind = kindFor(item.kindKey),
                                citation = item.citation,
                                color = resolved.color,
                                dateText = dateLine,
                                seasonLabel = title,
                                tts = tts,
                                isBibleAvailable = isBibleAvailable,
                                label = item.label,
                                onOpenInBible = if (isBibleAvailable) onOpenInBible else null,
                            )
                            if (index != items.lastIndex) MissalDivider()
                        }
                    }
                } else {
                    MissalEmptyState(
                        icon = Icons.Filled.MenuBook,
                        title = AppStrings.noReadingsTitle(lang),
                        message = AppStrings.noReadingsBody(lang),
                    )
                }
            }
        }

        // Common of Saints readings (when a saint memorial/feast is celebrated today)
        dayResult.commonOfSaints?.let { common ->
            item {
                CommonOfSaintsCard(
                    common = common,
                    accent = accent,
                    lang = lang,
                )
            }
        }

        // Liturgical Preface card (real data from prefasi_za_liturujia)
        if (preface != null) {
            item {
                MissalCard(
                    onClick = { prefaceExpanded = !prefaceExpanded },
                    modifier = Modifier.testTag("preface_card"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = AppStrings.massPreface(lang),
                                style = MaterialTheme.typography.labelSmall,
                                color = onBgDim,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = preface.prefasi,
                                style = MaterialTheme.typography.titleSmall,
                                color = onBg,
                            )
                        }
                        Icon(
                            imageVector = if (prefaceExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                            contentDescription = AppStrings.readScripture(lang, prefaceExpanded),
                            tint = onBgDim,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    AnimatedVisibility(visible = prefaceExpanded) {
                        Text(
                            text = preface.tukio,
                            style = MaterialTheme.typography.bodyMedium,
                            color = onBgDim,
                            modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
                        )
                    }
                }
            }
        }

        // Daily Reflection Journal card linked to this liturgical date
        item {
            MissalCard(
                onClick = { showJournalDialog = true },
                modifier = Modifier.testTag("daily_reflection_card"),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = AppStrings.reflectionEyebrow(lang),
                            style = MaterialTheme.typography.labelSmall,
                            color = accent,
                        )
                        Text(
                            text = if (reflectionText.isNotBlank()) AppStrings.reflectionEdit(lang) else AppStrings.reflectionWrite(lang),
                            style = MaterialTheme.typography.labelMedium,
                            color = accent,
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = if (reflectionText.isNotBlank()) reflectionText else AppStrings.reflectionEmpty(lang),
                        style = MaterialTheme.typography.bodyMedium,
                        fontStyle = if (reflectionText.isNotBlank()) FontStyle.Normal else FontStyle.Italic,
                        color = if (reflectionText.isNotBlank()) onBg else onBgDim,
                    )
                }
            }
        }

        extraFooterContent?.let { content ->
            item { content() }
        }
    }

    if (showJournalDialog) {
        var draft by remember(d, reflectionText) { mutableStateOf(reflectionText) }
        AlertDialog(
            onDismissRequest = { showJournalDialog = false },
            title = {
                Column {
                    Text(AppStrings.reflectionEyebrow(lang), style = MaterialTheme.typography.titleMedium)
                    Text(dateLine, style = MaterialTheme.typography.bodySmall, color = onBgDim)
                }
            },
            text = {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    placeholder = { Text(AppStrings.reflectionHint(lang)) },
                    minLines = 4,
                    maxLines = 10,
                    modifier = Modifier.fillMaxWidth().testTag("daily_reflection_input"),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        journalStore.saveEntry(d, draft)
                        journalVersion++
                        showJournalDialog = false
                    },
                    modifier = Modifier.testTag("daily_reflection_save"),
                ) {
                    Text(AppStrings.save(lang), color = accent)
                }
            },
            dismissButton = {
                Row {
                    if (reflectionText.isNotBlank()) {
                        TextButton(
                            onClick = {
                                journalStore.deleteEntry(d)
                                journalVersion++
                                showJournalDialog = false
                            },
                        ) {
                            Text(AppStrings.reflectionDelete(lang), color = MaterialTheme.colorScheme.error)
                        }
                    }
                    TextButton(onClick = { showJournalDialog = false }) {
                        Text(AppStrings.cancel(lang))
                    }
                }
            },
        )
    }

    val cardReadings = dayCardReadings
    if (showImageCard && cardReadings != null) {
        DailyShareCardDialog(
            dateText = dateLine,
            seasonText = title,
            readings = cardReadings,
            liturgicalColor = resolved.color,
            onDismiss = { showImageCard = false },
        )
    }

    val currentPdfFile = pdfFile
    if (showPdfPreview && currentPdfFile != null) {
        PdfPreviewDialog(
            file = currentPdfFile,
            color = resolved.color,
            onDismiss = { showPdfPreview = false },
        )
    }
}

private fun kindFor(key: String) = ReadingKind.entries.first { it.name == key }
