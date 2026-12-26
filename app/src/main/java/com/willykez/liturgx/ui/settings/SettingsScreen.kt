package com.willykez.liturgx.ui.settings

import android.Manifest
import android.app.TimePickerDialog
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.willykez.liturgx.R
import com.willykez.liturgx.core.AppLanguage
import com.willykez.liturgx.core.AppStrings
import com.willykez.liturgx.core.EpiphanyMode
import com.willykez.liturgx.core.LiturgicalColor
import com.willykez.liturgx.core.RegionSettings
import com.willykez.liturgx.data.UserDataBackupManager
import com.willykez.liturgx.data.bible.BibleDatabaseHelper
import com.willykez.liturgx.data.bible.BibleUserDataStore
import com.willykez.liturgx.data.bible.ReadingPrefsStore
import com.willykez.liturgx.data.bible.ScriptureFontStyle
import com.willykez.liturgx.data.sharing.YearlyLectionaryPdfGenerator
import com.willykez.liturgx.ui.components.MissalCard
import com.willykez.liturgx.ui.components.MissalDivider
import com.willykez.liturgx.ui.components.MissalRow
import com.willykez.liturgx.ui.components.MissalSectionHeader
import com.willykez.liturgx.ui.components.PdfPreviewDialog
import com.willykez.liturgx.ui.theme.BrandBurgundy
import com.willykez.liturgx.ui.theme.BrandBurgundyDeep
import com.willykez.liturgx.ui.theme.BrandGoldSoft
import com.willykez.liturgx.ui.theme.SansFont
import com.willykez.liturgx.ui.theme.SerifFont
import com.willykez.liturgx.ui.theme.TextScale
import com.willykez.liturgx.ui.theme.ThemeMode
import com.willykez.liturgx.ui.theme.seasonAccent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheetContent(
    region: RegionSettings,
    language: AppLanguage,
    themeMode: ThemeMode,
    currentColor: LiturgicalColor,
    reminderEnabled: Boolean,
    reminderHour: Int,
    reminderMinute: Int,
    verseReminderEnabled: Boolean,
    verseReminderHour: Int,
    verseReminderMinute: Int,
    textScale: Float,
    useLiturgicalBackground: Boolean,
    isBibleAvailable: Boolean,
    isBibleImported: Boolean,
    onLanguageChange: (AppLanguage) -> Unit,
    onBibleDatabaseChanged: () -> Unit,
    onRegionChange: (RegionSettings) -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onReminderEnabledChange: (Boolean) -> Unit,
    onReminderTimeChange: (Int, Int) -> Unit,
    onVerseReminderEnabledChange: (Boolean) -> Unit,
    onVerseReminderTimeChange: (Int, Int) -> Unit,
    onTextScaleChange: (Float) -> Unit,
    onUseLiturgicalBackgroundChange: (Boolean) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = seasonAccent(currentColor)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    fun showTimePicker(hour: Int, minute: Int, onPicked: (Int, Int) -> Unit) {
        TimePickerDialog(context, { _, h, m -> onPicked(h, m) }, hour, minute, true).show()
    }

    val readingPrefs = remember { ReadingPrefsStore(context) }
    val bibleUserData = remember { BibleUserDataStore(context) }
    var fontStyle by remember { mutableStateOf(readingPrefs.loadFontStyle()) }
    var verseNumbersVisible by remember { mutableStateOf(readingPrefs.loadVerseNumbersVisible()) }
    var paragraphMode by remember { mutableStateOf(readingPrefs.loadParagraphMode()) }
    var dataVersion by remember { mutableIntStateOf(0) }
    var clearConfirm by remember { mutableStateOf<String?>(null) }
    var isImporting by remember { mutableStateOf(false) }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        isImporting = true
        scope.launch {
            val ok = withContext(Dispatchers.IO) { BibleDatabaseHelper.importFromUri(context, uri) }
            isImporting = false
            if (ok) {
                Toast.makeText(context, AppStrings.bibleImportSuccess(language), Toast.LENGTH_LONG).show()
                onBibleDatabaseChanged()
            } else {
                Toast.makeText(context, AppStrings.bibleImportFailed(language), Toast.LENGTH_LONG).show()
            }
        }
    }

    val backupExportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val ok = withContext(Dispatchers.IO) { UserDataBackupManager.exportToUri(context, uri) }
            Toast.makeText(
                context,
                if (ok) AppStrings.backupExportSuccess(language) else AppStrings.backupExportFailed(language),
                Toast.LENGTH_SHORT,
            ).show()
        }
    }

    val backupRestoreLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val count = withContext(Dispatchers.IO) { UserDataBackupManager.restoreFromUri(context, uri) }
            if (count >= 0) {
                dataVersion++
                Toast.makeText(context, AppStrings.backupRestoreSuccess(language, count), Toast.LENGTH_LONG).show()
            } else {
                Toast.makeText(context, AppStrings.backupRestoreFailed(language), Toast.LENGTH_SHORT).show()
            }
        }
    }

    Column(modifier.fillMaxWidth().fillMaxHeight(0.92f)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 8.dp, top = 4.dp, bottom = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    AppStrings.settings(language),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    AppStrings.settingsSubtitle(language),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = onClose, modifier = Modifier.testTag("settings_close_button")) {
                Icon(Icons.Filled.Close, contentDescription = AppStrings.close(language))
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 1.dp)

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            // --- BRAND HEADER CARD ---
            androidx.compose.material3.Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = BrandBurgundyDeep,
                border = BorderStroke(1.dp, BrandGoldSoft.copy(alpha = 0.28f)),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    val crestPreview = if (LocalInspectionMode.current) {
                        painterResource(R.drawable.img_missal_crest)
                    } else null
                    AsyncImage(
                        model = R.drawable.img_missal_crest,
                        contentDescription = "LiturgX emblem",
                        placeholder = crestPreview,
                        error = crestPreview,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(50.dp)
                            .clip(RoundedCornerShape(12.dp)),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "LiturgX",
                            fontFamily = SerifFont,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 20.sp,
                            color = Color(0xFFFFF8EE),
                        )
                        Text(
                            text = AppStrings.dailyReadingsFooter(language),
                            fontFamily = SansFont,
                            fontSize = 12.sp,
                            color = Color(0xFFE7D8C5),
                        )
                    }
                }
            }

            // --- LANGUAGE & APPEARANCE ---
            Column {
                MissalSectionHeader(AppStrings.sectionAppearance(language))
                MissalCard {
                    Column(Modifier.padding(16.dp)) {
                        Text(AppStrings.languageLabel(language), style = MaterialTheme.typography.titleSmall)
                        Spacer(Modifier.height(10.dp))
                        MinimalSegmentedRow(
                            options = AppLanguage.entries.map { it to it.label },
                            selected = language,
                            accent = accent,
                            onSelect = onLanguageChange,
                            tagPrefix = "settings_lang_",
                        )
                    }
                    MissalDivider(startIndent = 16.dp)
                    Column(Modifier.padding(16.dp)) {
                        Text(AppStrings.themeLabel(language), style = MaterialTheme.typography.titleSmall)
                        Spacer(Modifier.height(10.dp))
                        MinimalSegmentedRow(
                            options = ThemeMode.entries.map { it to it.labelFor(language) },
                            selected = themeMode,
                            accent = accent,
                            onSelect = onThemeModeChange,
                            tagPrefix = "settings_theme_",
                        )
                    }
                    MissalDivider(startIndent = 16.dp)
                    Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                        var sliderPos by remember(textScale) { mutableStateOf(textScale) }
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(AppStrings.textSizeLabel(language), style = MaterialTheme.typography.titleSmall)
                            Text(
                                "${(sliderPos * 100).toInt()}%",
                                style = MaterialTheme.typography.labelMedium,
                                color = accent,
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Slider(
                            value = sliderPos,
                            valueRange = TextScale.MIN..TextScale.MAX,
                            onValueChange = { sliderPos = it },
                            onValueChangeFinished = { onTextScaleChange(sliderPos) },
                            colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent),
                        )
                    }
                    MissalDivider(startIndent = 16.dp)
                    MissalRow(
                        title = AppStrings.liturgicalBgTitle(language),
                        subtitle = AppStrings.liturgicalBgSubtitle(language),
                        trailing = {
                            Switch(
                                checked = useLiturgicalBackground,
                                onCheckedChange = onUseLiturgicalBackgroundChange,
                                colors = SwitchDefaults.colors(checkedTrackColor = accent),
                            )
                        },
                    )
                }
            }

            // --- REMINDERS ---
            Column {
                MissalSectionHeader(AppStrings.sectionReminders(language))
                MissalCard {
                    MissalRow(
                        title = AppStrings.dailyReadingReminder(language),
                        subtitle = AppStrings.dailyReadingReminderSub(language),
                        trailing = {
                            ReminderSwitch(checked = reminderEnabled, onCheckedChange = onReminderEnabledChange, accent = accent)
                        },
                    )
                    AnimatedVisibility(visible = reminderEnabled) {
                        Column {
                            MissalDivider()
                            MissalRow(
                                title = AppStrings.readingTime(language),
                                subtitle = "%02d:%02d".format(reminderHour, reminderMinute),
                                leading = {
                                    Icon(Icons.Filled.Schedule, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                                },
                                showChevron = true,
                                onClick = { showTimePicker(reminderHour, reminderMinute, onReminderTimeChange) },
                            )
                        }
                    }
                    MissalDivider()
                    MissalRow(
                        title = AppStrings.verseReminder(language),
                        subtitle = AppStrings.verseReminderSub(language),
                        trailing = {
                            ReminderSwitch(
                                checked = verseReminderEnabled,
                                onCheckedChange = onVerseReminderEnabledChange,
                                accent = accent,
                            )
                        },
                    )
                    AnimatedVisibility(visible = verseReminderEnabled) {
                        Column {
                            MissalDivider()
                            MissalRow(
                                title = AppStrings.verseTime(language),
                                subtitle = "%02d:%02d".format(verseReminderHour, verseReminderMinute),
                                leading = {
                                    Icon(Icons.Filled.Schedule, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                                },
                                showChevron = true,
                                onClick = { showTimePicker(verseReminderHour, verseReminderMinute, onVerseReminderTimeChange) },
                            )
                        }
                    }
                }
            }

            // --- REGIONAL CUSTOMS ---
            Column {
                MissalSectionHeader(AppStrings.sectionRegion(language))
                MissalCard {
                    MissalRow(
                        title = AppStrings.epiphanyTitle(language),
                        subtitle = AppStrings.epiphanySubtitle(language),
                        trailing = {
                            Switch(
                                checked = region.epiphanyMode == EpiphanyMode.TRANSFERRED,
                                onCheckedChange = { checked ->
                                    onRegionChange(
                                        region.copy(
                                            epiphanyMode = if (checked) EpiphanyMode.TRANSFERRED else EpiphanyMode.FIXED_JAN6
                                        )
                                    )
                                },
                                colors = SwitchDefaults.colors(checkedTrackColor = accent),
                            )
                        },
                    )
                    MissalDivider()
                    MissalRow(
                        title = AppStrings.thursdayTitle(language),
                        subtitle = AppStrings.thursdaySubtitle(language),
                        trailing = {
                            Switch(
                                checked = region.keepThursdaySolemnities,
                                onCheckedChange = { onRegionChange(region.copy(keepThursdaySolemnities = it)) },
                                colors = SwitchDefaults.colors(checkedTrackColor = accent),
                            )
                        },
                    )
                }
            }

            // --- BIBLE ---
            Column {
                MissalSectionHeader(AppStrings.sectionBible(language))
                MissalCard {
                    MissalRow(
                        title = AppStrings.bibleDbRowTitle(language, isBibleAvailable),
                        subtitle = AppStrings.bibleDbRowSub(language, isBibleAvailable),
                        leading = {
                            if (isImporting) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = accent)
                            } else {
                                Icon(Icons.Filled.UploadFile, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
                            }
                        },
                        showChevron = !isImporting,
                        onClick = if (!isImporting) {
                            { importLauncher.launch(arrayOf("application/octet-stream", "application/x-sqlite3", "application/vnd.sqlite3", "*/*")) }
                        } else null,
                    )
                    if (isBibleImported) {
                        MissalDivider()
                        MissalRow(
                            title = AppStrings.bibleRemoveImported(language),
                            leading = {
                                Icon(Icons.Filled.DeleteOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
                            },
                            onClick = {
                                BibleDatabaseHelper.removeImported(context)
                                onBibleDatabaseChanged()
                            },
                        )
                    }
                    if (isBibleAvailable) {
                        MissalDivider()
                        MissalRow(
                            title = AppStrings.verseNumbers(language),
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
                        MissalDivider()
                        Column(Modifier.padding(16.dp)) {
                            Text(AppStrings.fontStyle(language), style = MaterialTheme.typography.titleSmall)
                            Spacer(Modifier.height(10.dp))
                            MinimalSegmentedRow(
                                options = listOf(
                                    ScriptureFontStyle.SERIF to AppStrings.fontSerif(language),
                                    ScriptureFontStyle.SANS to AppStrings.fontSans(language),
                                    ScriptureFontStyle.MONO to AppStrings.fontMono(language),
                                ),
                                selected = fontStyle,
                                accent = accent,
                                onSelect = { style ->
                                    fontStyle = style
                                    readingPrefs.saveFontStyle(style)
                                },
                            )
                        }
                        MissalDivider()
                        MissalRow(
                            title = AppStrings.paragraphMode(language),
                            subtitle = AppStrings.paragraphModeSub(language),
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
                        MissalDivider()
                        dataVersion.let {
                            val clearItems = listOf(
                                Triple("bookmarks", AppStrings.clearBookmarks(language), AppStrings.savedCount(language, bibleUserData.bookmarkCount())),
                                Triple("highlights", AppStrings.clearHighlights(language), AppStrings.savedCount(language, bibleUserData.highlightCount())),
                                Triple("notes", AppStrings.clearNotes(language), AppStrings.savedCount(language, bibleUserData.noteCount())),
                            )
                            clearItems.forEachIndexed { idx, (key, title, sub) ->
                                Column {
                                    MissalRow(
                                        title = title,
                                        subtitle = sub,
                                        onClick = { clearConfirm = if (clearConfirm == key) null else key },
                                    )
                                    AnimatedVisibility(visible = clearConfirm == key) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 16.dp, vertical = 6.dp),
                                            horizontalArrangement = Arrangement.End,
                                        ) {
                                            OutlinedButton(onClick = {
                                                when (key) {
                                                    "bookmarks" -> bibleUserData.clearBookmarks()
                                                    "highlights" -> bibleUserData.clearHighlights()
                                                    "notes" -> bibleUserData.clearNotes()
                                                }
                                                clearConfirm = null
                                                dataVersion++
                                            }) {
                                                Text(AppStrings.confirm(language))
                                            }
                                        }
                                    }
                                }
                                if (idx != clearItems.lastIndex) MissalDivider()
                            }
                        }
                    }
                }
            }

            // --- YEARLY PDF ---
            Column {
                MissalSectionHeader(AppStrings.sectionYearlyPdf(language))
                MissalCard {
                    Column(Modifier.padding(16.dp)) {
                        YearlyPdfExportSection(
                            region = region,
                            language = language,
                            currentColor = currentColor,
                            accent = accent,
                            isBibleAvailable = isBibleAvailable,
                        )
                    }
                }
            }

            // --- BACKUP & RESTORE ---
            Column {
                MissalSectionHeader(AppStrings.sectionBackup(language))
                MissalCard {
                    MissalRow(
                        title = AppStrings.backupExportTitle(language),
                        subtitle = AppStrings.backupExportSub(language),
                        leading = { Icon(Icons.Filled.Download, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp)) },
                        showChevron = true,
                        onClick = { backupExportLauncher.launch("liturgx_backup_${LocalDate.now()}.json") },
                    )
                    MissalDivider()
                    MissalRow(
                        title = AppStrings.backupRestoreTitle(language),
                        subtitle = AppStrings.backupRestoreSub(language),
                        leading = { Icon(Icons.Filled.UploadFile, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp)) },
                        showChevron = true,
                        onClick = { backupRestoreLauncher.launch(arrayOf("application/json", "*/*")) },
                    )
                }
            }

            // --- ABOUT ---
            Column {
                MissalSectionHeader(AppStrings.sectionAbout(language))
                MissalCard {
                    MissalRow(
                        title = "LiturgX",
                        subtitle = AppStrings.aboutSubtitle(language),
                        subtitleMaxLines = 3,
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun <T> MinimalSegmentedRow(
    options: List<Pair<T, String>>,
    selected: T,
    accent: Color,
    onSelect: (T) -> Unit,
    tagPrefix: String? = null,
) {
    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        options.forEachIndexed { index, (value, label) ->
            SegmentedButton(
                selected = value == selected,
                onClick = { onSelect(value) },
                shape = SegmentedButtonDefaults.itemShape(index = index, count = options.size),
                colors = SegmentedButtonDefaults.colors(
                    activeContainerColor = accent.copy(alpha = 0.14f),
                    activeContentColor = accent,
                    activeBorderColor = accent.copy(alpha = 0.35f),
                    inactiveBorderColor = MaterialTheme.colorScheme.outlineVariant,
                ),
                label = { Text(label, maxLines = 1) },
                modifier = if (tagPrefix != null) {
                    Modifier.testTag("$tagPrefix${value.toString().lowercase()}")
                } else Modifier,
            )
        }
    }
}

@Composable
private fun ReminderSwitch(checked: Boolean, onCheckedChange: (Boolean) -> Unit, accent: Color) {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        onCheckedChange(granted)
    }

    Switch(
        checked = checked,
        onCheckedChange = { wantsOn ->
            if (wantsOn && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val granted = ContextCompat.checkSelfPermission(
                    context, Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
                if (granted) onCheckedChange(true) else launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                onCheckedChange(wantsOn)
            }
        },
        colors = SwitchDefaults.colors(checkedTrackColor = accent),
    )
}

@Composable
private fun YearlyPdfExportSection(
    region: RegionSettings,
    language: AppLanguage,
    currentColor: LiturgicalColor,
    accent: Color,
    isBibleAvailable: Boolean,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isGenerating by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var previewFile by remember { mutableStateOf<File?>(null) }
    var mode by remember { mutableStateOf(YearlyLectionaryPdfGenerator.PdfContentMode.REFERENCES_ONLY) }
    val year = remember { LocalDate.now().year }

    if (isBibleAvailable) {
        MinimalSegmentedRow(
            options = listOf(
                YearlyLectionaryPdfGenerator.PdfContentMode.REFERENCES_ONLY to AppStrings.pdfRefsOnly(language),
                YearlyLectionaryPdfGenerator.PdfContentMode.FULL_TEXT to AppStrings.pdfFullText(language),
            ),
            selected = mode,
            accent = accent,
            onSelect = { mode = it },
        )
        Spacer(Modifier.height(10.dp))
    }

    Text(
        text = AppStrings.yearlyPdfDesc(language, year),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(Modifier.height(12.dp))

    Button(
        onClick = {
            if (isGenerating) return@Button
            isGenerating = true
            errorMessage = null
            scope.launch {
                try {
                    val file = withContext(Dispatchers.IO) {
                        YearlyLectionaryPdfGenerator.buildAndGenerate(context, year, region, mode)
                    }
                    isGenerating = false
                    previewFile = file
                } catch (_: Exception) {
                    isGenerating = false
                    errorMessage = AppStrings.yearlyPdfError(language)
                }
            }
        },
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(containerColor = accent),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("export_yearly_pdf_button"),
    ) {
        if (isGenerating) {
            CircularProgressIndicator(
                modifier = Modifier.size(16.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.onPrimary,
            )
            Spacer(Modifier.width(8.dp))
            Text(AppStrings.yearlyPdfGenerating(language))
        } else {
            Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(AppStrings.yearlyPdfButton(language, year))
        }
    }

    errorMessage?.let {
        Spacer(Modifier.height(8.dp))
        Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
    }

    previewFile?.let { file ->
        PdfPreviewDialog(
            file = file,
            color = currentColor,
            onDismiss = { previewFile = null },
        )
    }
}
