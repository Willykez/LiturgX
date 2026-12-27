package com.willykez.liturgx.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import coil.compose.AsyncImage
import com.willykez.liturgx.R
import com.willykez.liturgx.core.AppLanguage
import com.willykez.liturgx.core.AppStrings
import com.willykez.liturgx.core.LocalAppLanguage
import com.willykez.liturgx.core.ReadingPresenter
import com.willykez.liturgx.ui.bible.BibleScreen
import com.willykez.liturgx.ui.calendar.CalendarScreen
import com.willykez.liturgx.ui.components.SeasonBackdrop
import com.willykez.liturgx.ui.guide.GuideScreen
import com.willykez.liturgx.ui.home.HomeScreen
import com.willykez.liturgx.ui.saints.SaintsScreen
import com.willykez.liturgx.ui.settings.SettingsSheetContent
import com.willykez.liturgx.ui.theme.BrandBurgundy
import com.willykez.liturgx.ui.theme.BrandBurgundyDarkBar
import com.willykez.liturgx.ui.theme.BrandGoldOnDark
import com.willykez.liturgx.ui.theme.BrandGoldSoft
import com.willykez.liturgx.ui.theme.LiturgXTheme
import com.willykez.liturgx.ui.theme.SerifFont
import com.willykez.liturgx.ui.theme.isDarkThemeActive
import com.willykez.liturgx.ui.theme.seasonAccent
import kotlinx.coroutines.launch

private sealed class AppDest(
    val route: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    fun labelFor(lang: AppLanguage): String = when (this) {
        Leo -> AppStrings.tabToday(lang)
        Kalenda -> AppStrings.tabCalendar(lang)
        Biblia -> AppStrings.tabBible(lang)
        Watakatifu -> AppStrings.tabSaints(lang)
        Mwongozo -> AppStrings.tabGuide(lang)
    }

    fun titleFor(lang: AppLanguage): String = when (this) {
        Leo -> "LiturgX"
        else -> labelFor(lang)
    }

    data object Leo : AppDest("leo", Icons.Filled.WbSunny, Icons.Outlined.WbSunny)
    data object Kalenda : AppDest("kalenda", Icons.Filled.CalendarMonth, Icons.Outlined.CalendarMonth)
    data object Biblia : AppDest("biblia", Icons.Filled.AutoStories, Icons.Outlined.AutoStories)
    data object Watakatifu : AppDest("watakatifu", Icons.Filled.Star, Icons.Outlined.StarOutline)
    data object Mwongozo : AppDest("mwongozo", Icons.Filled.MenuBook, Icons.Outlined.MenuBook)
}

private val ALL_DESTINATIONS = listOf(
    AppDest.Leo,
    AppDest.Kalenda,
    AppDest.Biblia,
    AppDest.Watakatifu,
    AppDest.Mwongozo,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LiturgXApp() {
    val vm: LectionaryViewModel = viewModel()
    val state by vm.uiState.collectAsStateWithLifecycle()
    val lang = state.language
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: AppDest.Leo.route

    val currentDest = ALL_DESTINATIONS.firstOrNull { it.route == currentRoute } ?: AppDest.Leo
    val accentColor = if (currentRoute == AppDest.Leo.route) {
        state.todayResult.resolved.color
    } else {
        state.selectedResult.resolved.color
    }

    val todayItems = remember(state.todayResult) { ReadingPresenter.present(state.todayResult.readings) }

    fun navigateTo(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    BackHandler(enabled = currentRoute != AppDest.Leo.route) {
        navigateTo(AppDest.Leo.route)
    }

    val darkTheme = isDarkThemeActive(state.themeMode)
    val view = LocalView.current
    var showSettingsSheet by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val sheetScope = rememberCoroutineScope()
    var bibleSearchTrigger by remember { mutableStateOf<() -> Unit>({}) }
    var isBibleImmersive by remember { mutableStateOf(false) }
    val hideChrome = currentRoute == AppDest.Biblia.route && isBibleImmersive

    SideEffect {
        val window = (view.context as? android.app.Activity)?.window ?: return@SideEffect
        val controller = WindowCompat.getInsetsController(window, view)
        // Burgundy top bar stays dark in both polarities, so keep status bar icons light unless fullscreen reader is open in light mode.
        controller.isAppearanceLightStatusBars = if (hideChrome) !darkTheme else false
        controller.isAppearanceLightNavigationBars = !darkTheme
    }

    CompositionLocalProvider(LocalAppLanguage provides lang) {
        LiturgXTheme(
            accent = accentColor,
            darkTheme = darkTheme,
            textScale = state.textScale,
        ) {
            val accent = seasonAccent(accentColor)
            val navSelected = if (darkTheme) BrandGoldOnDark else BrandBurgundy
            val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant
            val topBarBg = if (darkTheme) BrandBurgundyDarkBar else BrandBurgundy
            val topBarInk = Color(0xFFFAF3E8)
            val bottomBarBg = if (darkTheme) Color(0xFF1A1313) else Color(0xFFF6EFE5)

            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useRail = maxWidth >= 600.dp && !hideChrome

                if (state.useLiturgicalBackground) {
                    SeasonBackdrop(accentColor, modifier = Modifier.fillMaxSize())
                } else {
                    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background))
                }

                Row(modifier = Modifier.fillMaxSize()) {
                    if (useRail) {
                        NavigationRail(
                            containerColor = bottomBarBg,
                            modifier = Modifier.fillMaxHeight(),
                        ) {
                            Spacer(Modifier.size(16.dp))
                            ALL_DESTINATIONS.forEach { dest ->
                                val selected = currentRoute == dest.route
                                val label = dest.labelFor(lang)
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateTo(dest.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = label,
                                        )
                                    },
                                    label = { Text(label, maxLines = 1) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = navSelected,
                                        selectedTextColor = navSelected,
                                        unselectedIconColor = onSurfaceVariant,
                                        unselectedTextColor = onSurfaceVariant,
                                        indicatorColor = navSelected.copy(alpha = if (darkTheme) 0.18f else 0.12f),
                                    ),
                                    modifier = Modifier.testTag("nav_${dest.route}"),
                                )
                            }
                        }
                        VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 1.dp)
                    }

                    Scaffold(
                        containerColor = Color.Transparent,
                        modifier = Modifier.weight(1f),
                        topBar = {
                            if (!hideChrome) TopAppBar(
                                title = {
                                    Crossfade(targetState = currentDest to lang, animationSpec = tween(160), label = "topTitle") { (dest, l) ->
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            if (dest == AppDest.Leo) {
                                                val previewPainter = if (LocalInspectionMode.current) {
                                                    painterResource(R.drawable.img_missal_crest)
                                                } else null
                                                AsyncImage(
                                                    model = R.drawable.img_missal_crest,
                                                    contentDescription = "LiturgX crest",
                                                    placeholder = previewPainter,
                                                    error = previewPainter,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier
                                                        .padding(end = 10.dp)
                                                        .size(30.dp)
                                                        .clip(RoundedCornerShape(8.dp)),
                                                )
                                            }
                                            Text(
                                                text = dest.titleFor(l),
                                                style = if (dest == AppDest.Leo) {
                                                    MaterialTheme.typography.headlineSmall.copy(
                                                        fontFamily = SerifFont,
                                                        fontWeight = FontWeight.SemiBold,
                                                    )
                                                } else {
                                                    MaterialTheme.typography.titleLarge.copy(
                                                        fontFamily = SerifFont,
                                                        fontWeight = FontWeight.Medium,
                                                    )
                                                },
                                                color = topBarInk,
                                                maxLines = 1,
                                            )
                                        }
                                    }
                                },
                                actions = {
                                    if (currentRoute == AppDest.Biblia.route) {
                                        IconButton(
                                            onClick = bibleSearchTrigger,
                                            modifier = Modifier.testTag("top_bible_search"),
                                        ) {
                                            Icon(
                                                Icons.Filled.Search,
                                                contentDescription = AppStrings.searchScripture(lang),
                                                tint = BrandGoldSoft,
                                            )
                                        }
                                    }
                                    if (state.streak > 0) {
                                        Surface(
                                            shape = CircleShape,
                                            color = BrandGoldSoft.copy(alpha = 0.22f),
                                            modifier = Modifier.padding(end = 6.dp),
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Icon(
                                                    Icons.Filled.LocalFireDepartment,
                                                    contentDescription = AppStrings.streakDescription(lang, state.streak),
                                                    tint = BrandGoldSoft,
                                                    modifier = Modifier.size(14.dp),
                                                )
                                                Text(
                                                    text = " ${state.streak}",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = topBarInk,
                                                )
                                            }
                                        }
                                    }
                                    // Instant 1-tap SW -> EN -> SW/EN language switcher
                                    Surface(
                                        onClick = { vm.updateLanguage(lang.next()) },
                                        shape = RoundedCornerShape(8.dp),
                                        color = Color.White.copy(alpha = 0.12f),
                                        border = BorderStroke(1.dp, BrandGoldSoft.copy(alpha = 0.45f)),
                                        modifier = Modifier
                                            .padding(end = 2.dp)
                                            .testTag("top_language_toggle"),
                                    ) {
                                        Text(
                                            text = lang.shortLabel,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = topBarInk,
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                        )
                                    }
                                    IconButton(
                                        onClick = { showSettingsSheet = true },
                                        modifier = Modifier.testTag("open_settings_button"),
                                    ) {
                                        Icon(
                                            Icons.Filled.Settings,
                                            contentDescription = AppStrings.settings(lang),
                                            tint = topBarInk.copy(alpha = 0.90f),
                                            modifier = Modifier.size(22.dp),
                                        )
                                    }
                                },
                                colors = TopAppBarDefaults.topAppBarColors(
                                    containerColor = topBarBg,
                                    scrolledContainerColor = topBarBg,
                                ),
                                windowInsets = TopAppBarDefaults.windowInsets,
                            )
                        },
                        bottomBar = {
                            if (!useRail && !hideChrome) {
                                Column {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 1.dp)
                                    NavigationBar(
                                        containerColor = bottomBarBg,
                                        tonalElevation = 0.dp,
                                        windowInsets = WindowInsets.navigationBars,
                                    ) {
                                        ALL_DESTINATIONS.forEach { dest ->
                                            val selected = currentRoute == dest.route
                                            val label = dest.labelFor(lang)
                                            NavigationBarItem(
                                                selected = selected,
                                                onClick = { navigateTo(dest.route) },
                                                icon = {
                                                    Icon(
                                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                        contentDescription = label,
                                                    )
                                                },
                                                label = { Text(label, maxLines = 1) },
                                                alwaysShowLabel = true,
                                                colors = NavigationBarItemDefaults.colors(
                                                    selectedIconColor = navSelected,
                                                    selectedTextColor = navSelected,
                                                    unselectedIconColor = onSurfaceVariant,
                                                    unselectedTextColor = onSurfaceVariant,
                                                    indicatorColor = navSelected.copy(alpha = if (darkTheme) 0.18f else 0.12f),
                                                ),
                                                modifier = Modifier.testTag("nav_${dest.route}"),
                                            )
                                        }
                                    }
                                }
                            }
                        },
                    ) { padding ->
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(padding),
                            contentAlignment = Alignment.TopCenter,
                        ) {
                            NavHost(
                                navController = navController,
                                startDestination = AppDest.Leo.route,
                                modifier = Modifier
                                    .widthIn(max = 680.dp)
                                    .fillMaxSize(),
                            ) {
                                composable(AppDest.Leo.route) {
                                    HomeScreen(
                                        todayResult = state.todayResult,
                                        todayPreface = state.todayPreface,
                                        upcomingHolidays = state.upcomingHolidays,
                                        upcomingSaints = state.upcomingSaints,
                                        isCompleted = state.isTodayCompleted,
                                        isBibleAvailable = state.isBibleAvailable,
                                        onToggleCompleted = { vm.toggleTodayCompleted() },
                                        onOpenDate = { date ->
                                            vm.goToDate(date)
                                            navigateTo(AppDest.Kalenda.route)
                                        },
                                        onOpenInBible = { bookId, chapterNum, verseNum ->
                                            vm.requestBibleJump(bookId, chapterNum, verseNum)
                                            navigateTo(AppDest.Biblia.route)
                                        },
                                        onOpenSaint = { saintId ->
                                            vm.requestSaintJump(saintId)
                                            navigateTo(AppDest.Watakatifu.route)
                                        },
                                        onOpenTab = { route -> navigateTo(route) },
                                    )
                                }
                                composable(AppDest.Kalenda.route) {
                                    CalendarScreen(
                                        selectedResult = state.selectedResult,
                                        selectedPreface = state.selectedPreface,
                                        today = state.today,
                                        region = state.region,
                                        repository = vm.repository,
                                        isBibleAvailable = state.isBibleAvailable,
                                        onSelectDate = { vm.goToDate(it) },
                                        onJumpToToday = { vm.jumpToToday() },
                                        onOpenInBible = { bookId, chapterNum, verseNum ->
                                            vm.requestBibleJump(bookId, chapterNum, verseNum)
                                            navigateTo(AppDest.Biblia.route)
                                        },
                                        onOpenSaint = { saintId ->
                                            vm.requestSaintJump(saintId)
                                            navigateTo(AppDest.Watakatifu.route)
                                        },
                                    )
                                }
                                composable(AppDest.Biblia.route) {
                                    BibleScreen(
                                        currentColor = state.selectedResult.resolved.color,
                                        isBibleAvailable = state.isBibleAvailable,
                                        todayReadings = todayItems,
                                        pendingJump = state.pendingBibleJump,
                                        onJumpHandled = { vm.consumeBibleJump() },
                                        onBibleDatabaseChanged = { vm.refreshBibleAvailability() },
                                        onImmersiveChange = { isBibleImmersive = it },
                                        onSearchTriggerReady = { trigger -> bibleSearchTrigger = trigger },
                                    )
                                }
                                composable(AppDest.Watakatifu.route) {
                                    SaintsScreen(
                                        saints = state.saints,
                                        commons = state.commons,
                                        color = state.selectedResult.resolved.color,
                                        pendingSaintId = state.pendingSaintId,
                                        onSaintHandled = { vm.consumeSaintJump() },
                                    )
                                }
                                composable(AppDest.Mwongozo.route) {
                                    GuideScreen(
                                        accentColor = accentColor,
                                        colorMeanings = state.colorMeanings,
                                        prefaces = state.prefaces,
                                        precedenceRules = state.precedenceRules,
                                        yearCycles = state.yearCycles,
                                        commons = state.commons,
                                        datasetMetadata = state.datasetMetadata,
                                    )
                                }
                            }
                        }
                    }
                }

                if (showSettingsSheet) {
                    ModalBottomSheet(
                        onDismissRequest = { showSettingsSheet = false },
                        sheetState = sheetState,
                        containerColor = MaterialTheme.colorScheme.background,
                    ) {
                        SettingsSheetContent(
                            region = state.region,
                            language = state.language,
                            themeMode = state.themeMode,
                            currentColor = accentColor,
                            reminderEnabled = state.reminderEnabled,
                            reminderHour = state.reminderHour,
                            reminderMinute = state.reminderMinute,
                            verseReminderEnabled = state.verseReminderEnabled,
                            verseReminderHour = state.verseReminderHour,
                            verseReminderMinute = state.verseReminderMinute,
                            textScale = state.textScale,
                            useLiturgicalBackground = state.useLiturgicalBackground,
                            isBibleAvailable = state.isBibleAvailable,
                            isBibleImported = state.isBibleImported,
                            onLanguageChange = { vm.updateLanguage(it) },
                            onBibleDatabaseChanged = { vm.refreshBibleAvailability() },
                            onRegionChange = { vm.updateRegion(it) },
                            onThemeModeChange = { vm.updateThemeMode(it) },
                            onReminderEnabledChange = { vm.updateReminderEnabled(it) },
                            onReminderTimeChange = { h, m -> vm.updateReminderTime(h, m) },
                            onVerseReminderEnabledChange = { vm.updateVerseReminderEnabled(it) },
                            onVerseReminderTimeChange = { h, m -> vm.updateVerseReminderTime(h, m) },
                            onTextScaleChange = { vm.updateTextScale(it) },
                            onUseLiturgicalBackgroundChange = { vm.updateUseLiturgicalBackground(it) },
                            onClose = {
                                sheetScope.launch { sheetState.hide() }
                                    .invokeOnCompletion { showSettingsSheet = false }
                            },
                        )
                    }
                }
            }
        }
    }
}
