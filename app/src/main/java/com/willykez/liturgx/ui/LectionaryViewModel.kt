package com.willykez.liturgx.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.willykez.liturgx.core.AppLanguage
import com.willykez.liturgx.core.AppStrings
import com.willykez.liturgx.core.ColorMeaning
import com.willykez.liturgx.core.LiturgicalPreface
import com.willykez.liturgx.core.PrecedenceRule
import com.willykez.liturgx.core.RegionSettings
import com.willykez.liturgx.core.Saint
import com.willykez.liturgx.core.SwahiliDate
import com.willykez.liturgx.core.UpcomingEvent
import com.willykez.liturgx.core.YearCycleEntry
import com.willykez.liturgx.data.DayResult
import com.willykez.liturgx.data.LectionaryRepository
import com.willykez.liturgx.data.ProgressStore
import com.willykez.liturgx.data.SettingsStore
import com.willykez.liturgx.data.bible.BibleDatabaseHelper
import com.willykez.liturgx.notifications.ReadingReminderReceiver
import com.willykez.liturgx.notifications.ReminderRequestCodes
import com.willykez.liturgx.notifications.ReminderScheduler
import com.willykez.liturgx.notifications.VerseReminderReceiver
import com.willykez.liturgx.ui.theme.TextScale
import com.willykez.liturgx.ui.theme.ThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

/** A single verse address to open directly in the Bible screen. */
data class BibleJumpTarget(val bookId: Int, val chapterNum: Int, val verseNum: Int)

data class LiturgXUiState(
    val today: LocalDate,
    val selectedDate: LocalDate,
    val todayResult: DayResult,
    val selectedResult: DayResult,
    val todayPreface: LiturgicalPreface? = null,
    val selectedPreface: LiturgicalPreface? = null,
    val upcomingHolidays: List<UpcomingEvent> = emptyList(),
    val upcomingSaints: List<UpcomingEvent> = emptyList(),
    val saints: List<Saint> = emptyList(),
    val commons: List<com.willykez.liturgx.core.CommonOfSaints> = emptyList(),
    val prefaces: List<LiturgicalPreface> = emptyList(),
    val precedenceRules: List<PrecedenceRule> = emptyList(),
    val colorMeanings: List<ColorMeaning> = emptyList(),
    val yearCycles: List<YearCycleEntry> = emptyList(),
    val datasetMetadata: com.willykez.liturgx.core.LectionaryMetadata? = null,
    val region: RegionSettings = RegionSettings(),
    val language: AppLanguage = AppLanguage.SW,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val textScale: Float = TextScale.DEFAULT,
    val useLiturgicalBackground: Boolean = true,
    val reminderEnabled: Boolean = false,
    val reminderHour: Int = 5,
    val reminderMinute: Int = 0,
    val verseReminderEnabled: Boolean = false,
    val verseReminderHour: Int = 12,
    val verseReminderMinute: Int = 0,
    val streak: Int = 0,
    val isTodayCompleted: Boolean = false,
    val isBibleAvailable: Boolean = false,
    val isBibleImported: Boolean = false,
    val pendingBibleJump: BibleJumpTarget? = null,
    val pendingSaintId: Int? = null,
)

class LectionaryViewModel(app: Application) : AndroidViewModel(app) {

    val repository = LectionaryRepository(app)
    private val settingsStore = SettingsStore(app)
    private val progressStore = ProgressStore(app)

    private val _uiState: MutableStateFlow<LiturgXUiState>
    val uiState: StateFlow<LiturgXUiState>

    init {
        val today = LocalDate.now()
        val region = settingsStore.load()
        val language = settingsStore.loadLanguage()
        val todayResult = repository.getForDate(today, region)
        val reminderTime = settingsStore.loadReminderTime()
        val verseReminderTime = settingsStore.loadVerseReminderTime()
        val opened = progressStore.openedDates()

        _uiState = MutableStateFlow(
            LiturgXUiState(
                today = today,
                selectedDate = today,
                todayResult = todayResult,
                selectedResult = todayResult,
                region = region,
                language = language,
                themeMode = settingsStore.loadThemeMode(),
                textScale = settingsStore.loadTextScale(),
                useLiturgicalBackground = settingsStore.loadUseLiturgicalBackground(),
                reminderEnabled = settingsStore.loadReminderEnabled(),
                reminderHour = reminderTime.first,
                reminderMinute = reminderTime.second,
                verseReminderEnabled = settingsStore.loadVerseReminderEnabled(),
                verseReminderHour = verseReminderTime.first,
                verseReminderMinute = verseReminderTime.second,
                streak = ProgressStore.currentStreak(opened, today),
                isTodayCompleted = today in opened,
                isBibleAvailable = BibleDatabaseHelper.isAvailable(app),
                isBibleImported = BibleDatabaseHelper.isImported(app),
            )
        )
        uiState = _uiState.asStateFlow()

        loadReferenceData()
        loadUpcoming(today, region, language)
        loadPrefacesForActiveDays(todayResult, todayResult)
    }

    private fun loadReferenceData() {
        viewModelScope.launch {
            val bundle = withContext(Dispatchers.IO) {
                ReferenceBundle(
                    saints = repository.allSaints(),
                    commons = repository.allCommons(),
                    prefaces = repository.allPrefaces(),
                    rules = repository.allPrecedenceRules(),
                    colors = repository.allColorMeanings(),
                    cycles = repository.allYearCycles(),
                    metadata = repository.datasetMetadata(),
                )
            }
            _uiState.update {
                it.copy(
                    saints = bundle.saints,
                    commons = bundle.commons,
                    prefaces = bundle.prefaces,
                    precedenceRules = bundle.rules,
                    colorMeanings = bundle.colors,
                    yearCycles = bundle.cycles,
                    datasetMetadata = bundle.metadata,
                )
            }
        }
    }

    private fun loadPrefacesForActiveDays(todayRes: DayResult, selectedRes: DayResult) {
        viewModelScope.launch {
            val (tp, sp) = withContext(Dispatchers.IO) {
                repository.prefaceFor(todayRes.resolved) to repository.prefaceFor(selectedRes.resolved)
            }
            _uiState.update { it.copy(todayPreface = tp, selectedPreface = sp) }
        }
    }

    private fun loadUpcoming(from: LocalDate, region: RegionSettings, language: AppLanguage) {
        viewModelScope.launch {
            val (holidays, saints) = withContext(Dispatchers.IO) {
                findUpcoming(repository, from, region, language)
            }
            _uiState.update { it.copy(upcomingHolidays = holidays, upcomingSaints = saints) }
        }
    }

    fun goToDate(date: LocalDate) {
        val region = _uiState.value.region
        val result = repository.getForDate(date, region)
        _uiState.update { it.copy(selectedDate = date, selectedResult = result) }
        viewModelScope.launch {
            val preface = withContext(Dispatchers.IO) { repository.prefaceFor(result.resolved) }
            _uiState.update { it.copy(selectedPreface = preface) }
        }
    }

    fun jumpToToday() = goToDate(_uiState.value.today)

    fun toggleTodayCompleted() {
        val today = _uiState.value.today
        val currentlyCompleted = _uiState.value.isTodayCompleted
        if (currentlyCompleted) {
            progressStore.removeOpen(today)
        } else {
            progressStore.recordOpen(today)
        }
        val opened = progressStore.openedDates()
        _uiState.update {
            it.copy(
                isTodayCompleted = today in opened,
                streak = ProgressStore.currentStreak(opened, today),
            )
        }
    }

    fun updateRegion(newRegion: RegionSettings) {
        settingsStore.save(newRegion)
        val today = _uiState.value.today
        val selected = _uiState.value.selectedDate
        val todayRes = repository.getForDate(today, newRegion)
        val selectedRes = repository.getForDate(selected, newRegion)
        _uiState.update {
            it.copy(
                region = newRegion,
                todayResult = todayRes,
                selectedResult = selectedRes,
            )
        }
        loadUpcoming(today, newRegion, _uiState.value.language)
        loadPrefacesForActiveDays(todayRes, selectedRes)
    }

    fun updateLanguage(language: AppLanguage) {
        settingsStore.saveLanguage(language)
        _uiState.update { it.copy(language = language) }
        loadUpcoming(_uiState.value.today, _uiState.value.region, language)
    }

    fun refreshBibleAvailability() {
        val app = getApplication<Application>()
        _uiState.update {
            it.copy(
                isBibleAvailable = BibleDatabaseHelper.isAvailable(app),
                isBibleImported = BibleDatabaseHelper.isImported(app),
            )
        }
    }

    fun updateThemeMode(mode: ThemeMode) {
        settingsStore.saveThemeMode(mode)
        _uiState.update { it.copy(themeMode = mode) }
    }

    fun updateTextScale(scale: Float) {
        val coerced = TextScale.coerce(scale)
        settingsStore.saveTextScale(coerced)
        _uiState.update { it.copy(textScale = coerced) }
    }

    fun updateUseLiturgicalBackground(enabled: Boolean) {
        settingsStore.saveUseLiturgicalBackground(enabled)
        _uiState.update { it.copy(useLiturgicalBackground = enabled) }
    }

    fun updateReminderEnabled(enabled: Boolean) {
        val s = _uiState.value
        settingsStore.saveReminderEnabled(enabled)
        _uiState.update { it.copy(reminderEnabled = enabled) }
        if (enabled) {
            ReminderScheduler.schedule(
                getApplication(), s.reminderHour, s.reminderMinute,
                ReminderRequestCodes.DAILY_READING, ReadingReminderReceiver::class.java,
            )
        } else {
            ReminderScheduler.cancel(
                getApplication(),
                ReminderRequestCodes.DAILY_READING, ReadingReminderReceiver::class.java,
            )
        }
    }

    fun updateReminderTime(hour: Int, minute: Int) {
        settingsStore.saveReminderTime(hour, minute)
        _uiState.update { it.copy(reminderHour = hour, reminderMinute = minute) }
        if (_uiState.value.reminderEnabled) {
            ReminderScheduler.schedule(
                getApplication(), hour, minute,
                ReminderRequestCodes.DAILY_READING, ReadingReminderReceiver::class.java,
            )
        }
    }

    fun updateVerseReminderEnabled(enabled: Boolean) {
        val s = _uiState.value
        settingsStore.saveVerseReminderEnabled(enabled)
        _uiState.update { it.copy(verseReminderEnabled = enabled) }
        if (enabled) {
            ReminderScheduler.schedule(
                getApplication(), s.verseReminderHour, s.verseReminderMinute,
                ReminderRequestCodes.VERSE_OF_DAY, VerseReminderReceiver::class.java,
            )
        } else {
            ReminderScheduler.cancel(
                getApplication(),
                ReminderRequestCodes.VERSE_OF_DAY, VerseReminderReceiver::class.java,
            )
        }
    }

    fun updateVerseReminderTime(hour: Int, minute: Int) {
        settingsStore.saveVerseReminderTime(hour, minute)
        _uiState.update { it.copy(verseReminderHour = hour, verseReminderMinute = minute) }
        if (_uiState.value.verseReminderEnabled) {
            ReminderScheduler.schedule(
                getApplication(), hour, minute,
                ReminderRequestCodes.VERSE_OF_DAY, VerseReminderReceiver::class.java,
            )
        }
    }

    fun requestBibleJump(bookId: Int, chapterNum: Int, verseNum: Int) {
        _uiState.update { it.copy(pendingBibleJump = BibleJumpTarget(bookId, chapterNum, verseNum)) }
    }

    fun consumeBibleJump() {
        _uiState.update { it.copy(pendingBibleJump = null) }
    }

    fun requestSaintJump(saintId: Int) {
        _uiState.update { it.copy(pendingSaintId = saintId) }
    }

    fun consumeSaintJump() {
        _uiState.update { it.copy(pendingSaintId = null) }
    }

    private data class ReferenceBundle(
        val saints: List<Saint>,
        val commons: List<com.willykez.liturgx.core.CommonOfSaints>,
        val prefaces: List<LiturgicalPreface>,
        val rules: List<PrecedenceRule>,
        val colors: List<ColorMeaning>,
        val cycles: List<YearCycleEntry>,
        val metadata: com.willykez.liturgx.core.LectionaryMetadata?,
    )

    companion object {
        private const val UPCOMING_HORIZON_DAYS = 60
        private const val UPCOMING_MAX_ITEMS = 5

        private val HOLIDAY_PERIOD_KEYS = setOf(
            "mchana", "epifania", "maria_mama_wa_mungu", "jumatano_ya_majivu",
            "alhamisi_kuu", "ijumaa_kuu", "vigilia_ya_pasaka", "kupaa_kwa_bwana",
            "fungu_takatifu_la_mwili_na_damu_ya_kristo", "familia_takatifu",
            "ubatizo_wa_bwana", "moyo_mtakatifu_wa_yesu", "utatu_mtakatifu",
            "mama_wa_kanisa", "moyo_safi_wa_bikira_maria",
        )
        private val MAJOR_SAINT_RANKS = setOf("Sikukuu", "Sikukuu Kuu")

        private fun findUpcoming(
            repository: LectionaryRepository,
            from: LocalDate,
            region: RegionSettings,
            language: AppLanguage,
        ): Pair<List<UpcomingEvent>, List<UpcomingEvent>> {
            val holidays = mutableListOf<UpcomingEvent>()
            val saints = mutableListOf<UpcomingEvent>()
            var date = from.plusDays(1)
            val end = from.plusDays(UPCOMING_HORIZON_DAYS.toLong())

            while (!date.isAfter(end) && (holidays.size < UPCOMING_MAX_ITEMS || saints.size < UPCOMING_MAX_ITEMS)) {
                runCatching {
                    val resolved = repository.getForDate(date, region).resolved
                    val saintRank = resolved.overridingSaint?.daraja
                    val isMajor = saintRank != null && saintRank in MAJOR_SAINT_RANKS
                    val isHoliday = resolved.periodKey in HOLIDAY_PERIOD_KEYS ||
                        resolved.season.key == "sikukuu_maalum" || isMajor || resolved.transferredFrom != null
                    val shortDate = SwahiliDate.shortDisplayDate(date, language)

                    when {
                        isHoliday && holidays.size < UPCOMING_MAX_ITEMS -> holidays += UpcomingEvent(
                            date = date,
                            title = resolved.overridingSaint?.jina ?: resolved.label,
                            subtitle = if (resolved.transferredFrom != null) {
                                "${AppStrings.transferredSolemnityBadge(language)} \u00b7 $shortDate"
                            } else shortDate,
                            color = resolved.color,
                            saintId = resolved.overridingSaint?.id,
                            isHoliday = true,
                        )
                        !isHoliday && resolved.overridingSaint != null && saints.size < UPCOMING_MAX_ITEMS -> saints += UpcomingEvent(
                            date = date,
                            title = resolved.overridingSaint.jina,
                            subtitle = "$saintRank \u00b7 $shortDate",
                            color = resolved.color,
                            saintId = resolved.overridingSaint.id,
                            isHoliday = false,
                        )
                    }
                }
                date = date.plusDays(1)
            }
            return holidays to saints
        }
    }
}
