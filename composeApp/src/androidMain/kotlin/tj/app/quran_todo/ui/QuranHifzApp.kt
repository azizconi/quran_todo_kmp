package tj.app.quran_todo.ui

import tj.app.quran_todo.common.analytics.AnalyticsValues
import tj.app.quran_todo.common.analytics.SettingTelemetry
import tj.app.quran_todo.common.analytics.SurahOpenLog
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ApplicationInfo
import android.graphics.drawable.ColorDrawable
import androidx.activity.ComponentActivity
import androidx.compose.animation.AnimatedContentScope
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.core.animateDp
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import tj.app.quran_todo.ayahnotif.AyahNotifAndroid
import tj.app.quran_todo.hifz.EpochDays
import androidx.navigation.NavController
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavOptionsBuilder
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.callbackFlow
import androidx.lifecycle.LifecycleEventObserver
import kotlinx.coroutines.withContext
import org.koin.compose.koinInject
import tj.app.quran_todo.common.analytics.AnalyticsScreens
import tj.app.quran_todo.common.analytics.LocalTrackScreen
import tj.app.quran_todo.common.analytics.AppTelemetry
import tj.app.quran_todo.common.analytics.destScreenNames
import tj.app.quran_todo.common.analytics.TelemetryUserProperties
import tj.app.quran_todo.common.analytics.UiTelemetry
import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.common.i18n.LanguageStorage
import tj.app.quran_todo.common.i18n.LocalAppLanguage
import tj.app.quran_todo.common.i18n.LocalAppLanguageSetter
import tj.app.quran_todo.common.reminder.ReminderChannel
import tj.app.quran_todo.common.reminder.ReminderAbsenceStore
import tj.app.quran_todo.common.reminder.ReminderSync
import tj.app.quran_todo.common.settings.ReadingSizes
import tj.app.quran_todo.common.settings.AppSettings
import tj.app.quran_todo.common.settings.LocalAppSettings
import tj.app.quran_todo.common.settings.LocalAppSettingsSetter
import tj.app.quran_todo.common.settings.SettingsChangeNotifier
import tj.app.quran_todo.common.settings.UserSettingsStorage
import tj.app.quran_todo.common.theme.AyahCardStyle
import tj.app.quran_todo.common.theme.LocalAyahCardStyle
import tj.app.quran_todo.common.theme.LocalAyahCardStyleSetter
import tj.app.quran_todo.common.theme.LocalReadingFontStyle
import tj.app.quran_todo.common.theme.LocalReadingFontStyleSetter
import tj.app.quran_todo.common.theme.LocalThemeMode
import tj.app.quran_todo.common.theme.LocalThemeModeSetter
import tj.app.quran_todo.common.theme.LocalThemePalette
import tj.app.quran_todo.common.theme.LocalThemePaletteSetter
import tj.app.quran_todo.common.theme.ReadingFontStyle
import tj.app.quran_todo.common.theme.ThemeMode
import tj.app.quran_todo.common.theme.ThemePalette
import tj.app.quran_todo.common.theme.ThemeStorage
import tj.app.quran_todo.common.utils.currentLocalDate
import tj.app.quran_todo.hifz.EpochDayTicker
import tj.app.quran_todo.ui.about.PrivacyScreen
import tj.app.quran_todo.ui.about.SourcesScreen
import tj.app.quran_todo.ui.tafsir.TafsirScreen
import tj.app.quran_todo.ui.widget.LessonWidgetUpdater
import tj.app.quran_todo.ui.navigation.LocalTafsirOpener
import tj.app.quran_todo.ui.navigation.LocalWallpaperOpener
import tj.app.quran_todo.ui.catalog.CatalogScreen
import tj.app.quran_todo.ui.components.LocalToaster
import tj.app.quran_todo.ui.components.ToastHost
import tj.app.quran_todo.ui.store.UpdateReadyBanner
import tj.app.quran_todo.ui.components.rememberToaster
import tj.app.quran_todo.ui.components.hints.LocalHints
import tj.app.quran_todo.ui.components.hints.rememberHintFlags
import tj.app.quran_todo.ui.downloads.DownloadsScreen
import tj.app.quran_todo.ui.drill.DrillScreen
import tj.app.quran_todo.ui.bookmarks.BookmarksScreen
import tj.app.quran_todo.ui.feed.FeedScreen
import tj.app.quran_todo.ui.khatm.KhatmScreen
import tj.app.quran_todo.ui.season.KhatmByPrayersScreen
import tj.app.quran_todo.ui.season.RamadanHubScreen
import tj.app.quran_todo.ui.tarawih.TarawihScreen
import tj.app.quran_todo.ui.wallpaper.WallpaperScreen
import tj.app.quran_todo.ui.season.RamadanNightsScreen
import tj.app.quran_todo.ui.season.RamadanSummaryScreen
import tj.app.quran_todo.ui.lesson.LessonScreen
import tj.app.quran_todo.common.mushaf.MushafPages
import tj.app.quran_todo.ui.motion.LocalNavAnimatedVisibilityScope
import tj.app.quran_todo.ui.motion.LocalReducedMotion
import tj.app.quran_todo.ui.motion.LocalSharedTransitionScope
import tj.app.quran_todo.ui.motion.ThemeReveal
import tj.app.quran_todo.ui.motion.ThemeRevealHost
import tj.app.quran_todo.ui.motion.rememberSystemReducedMotion
import tj.app.quran_todo.ui.motion.rememberThemeReveal
import tj.app.quran_todo.ui.mushaf.MushafScreen
import tj.app.quran_todo.ui.navigation.BottomChrome
import tj.app.quran_todo.ui.navigation.Dest
import tj.app.quran_todo.ui.navigation.LocalBottomChrome
import tj.app.quran_todo.ui.navigation.DeepLinkRequests
import tj.app.quran_todo.ui.navigation.DeepLinkRoutes
import tj.app.quran_todo.ui.navigation.DeepLinkTarget
import tj.app.quran_todo.ui.today.MyGoalsScreen
import tj.app.quran_todo.ui.navigation.Origin
import tj.app.quran_todo.ui.today.TabId
import tj.app.quran_todo.ui.today.TodayActions
import tj.app.quran_todo.ui.listen.ListenOldSheet
import tj.app.quran_todo.ui.memorize.MySurahsScreen
import tj.app.quran_todo.ui.today.TodayPrefs
import tj.app.quran_todo.ui.memorize.MemorizeScreen
import tj.app.quran_todo.ui.progress.ProgressScreen
import tj.app.quran_todo.season.SeasonActionKind
import tj.app.quran_todo.ui.navigation.MainTabActions
import tj.app.quran_todo.ui.navigation.MainTabs
import tj.app.quran_todo.ui.navigation.NavTransitions
import tj.app.quran_todo.ui.navigation.ReaderRouting
import tj.app.quran_todo.ui.onboarding.OnboardingExit
import tj.app.quran_todo.ui.onboarding.OnboardingGate
import tj.app.quran_todo.ui.onboarding.OnboardingStartup
import tj.app.quran_todo.ui.onboarding.OnboardingScreen
import tj.app.quran_todo.ui.plan.PlanScreen
import tj.app.quran_todo.ui.notes.NotesScreen
import tj.app.quran_todo.ui.quiz.QuizMode
import tj.app.quran_todo.ui.quiz.QuizScreen
import tj.app.quran_todo.ui.similar.SimilarSheetHost
import tj.app.quran_todo.common.mushaf.AyahKey
import tj.app.quran_todo.ui.reminder.ReminderOpenRequests
import tj.app.quran_todo.ui.reminder.rememberReminderPermissionRequest
import tj.app.quran_todo.ui.reminder.ReminderTarget
import tj.app.quran_todo.ui.reader.ReaderScreen
import tj.app.quran_todo.ui.settings.SettingsAboutPage
import tj.app.quran_todo.ui.settings.SettingsDataPage
import tj.app.quran_todo.ui.settings.SettingsLookPage
import tj.app.quran_todo.ui.settings.SettingsReadingPage
import tj.app.quran_todo.ui.settings.SettingsRemindersPage
import tj.app.quran_todo.ui.settings.TextSizeScreen
import tj.app.quran_todo.ui.features.FeaturesScreen
import tj.app.quran_todo.ui.navigation.SettingsPageId
import tj.app.quran_todo.ui.state.UiPrefs
import tj.app.quran_todo.ui.theme.QhTheme
import tj.app.quran_todo.ui.update.UpdateWelcomeHost
import tj.app.quran_todo.ui.update.updateWelcomePendingAtLaunch

private const val MinReadingFontSize = ReadingSizes.MIN
private const val MaxReadingFontSize = ReadingSizes.MAX

/**
 * True until the onboarding v2 is passed (also in the session that passes it: the flag is read again, not only the snapshot of the launch). People who used an older version (the language and the reading font saved by it) are
 * existing users: they never see it, and the first call marks them as having passed it (see [OnboardingGate]). Shared by the app
 * root, `MainActivity` and the splash screen, which does not wait for data when onboarding is next; reads the stored state
 * directly, so it works before Compose and Koin are up.
 */
internal fun needsOnboarding(): Boolean = OnboardingStartup.stillNeeded()

/**
 * Root of the Android UI: owns language, theme, font and settings state, provides the `Local*` values
 * that shared code reads, configures the system bars and hosts the single NavHost.
 */
@Composable
fun QuranHifzApp() {
    val uiPrefs = koinInject<UiPrefs>()

    // Language
    val initialLanguage = remember { LanguageStorage.getSavedLanguage() ?: LanguageStorage.getDeviceLanguage() }
    var language by remember { mutableStateOf<AppLanguage>(initialLanguage) }

    // Theme. The stored mode is what the person picked; it is ignored while "follow system" is on.
    val systemDark = isSystemInDarkTheme()
    val followsSystem by uiPrefs.themeFollowsSystem.collectAsState()
    var storedThemeMode by remember {
        mutableStateOf(ThemeStorage.getSavedThemeMode() ?: if (systemDark) ThemeMode.DARK else ThemeMode.LIGHT)
    }
    val themeMode = if (followsSystem) {
        if (systemDark) ThemeMode.DARK else ThemeMode.LIGHT
    } else {
        storedThemeMode
    }
    var themePalette by remember { mutableStateOf(ThemeStorage.getSavedThemePalette() ?: ThemePalette.FOREST) }

    // Reading
    var readingFontStyle by remember {
        mutableStateOf(ThemeStorage.getSavedReadingFontStyle() ?: ReadingFontStyle.MADINAH_MUSHAF)
    }
    var ayahCardStyle by remember {
        mutableStateOf(ThemeStorage.getSavedAyahCardStyle() ?: AyahCardStyle.CLASSIC)
    }
    var appSettings by remember { mutableStateOf(loadAppSettings()) }

    // Screens that persist settings on their own (the settings screen) announce it through the notifier.
    val settingsRevision by SettingsChangeNotifier.revision.collectAsState()
    var lastSyncedSavedTheme by remember { mutableStateOf(ThemeStorage.getSavedThemeMode()) }
    LaunchedEffect(settingsRevision) {
        if (settingsRevision == 0L) return@LaunchedEffect
        language = LanguageStorage.getSavedLanguage() ?: LanguageStorage.getDeviceLanguage()
        val savedTheme = ThemeStorage.getSavedThemeMode()
        if (savedTheme != null && savedTheme != lastSyncedSavedTheme) {
            // A screen that does not know about UiPrefs saved an explicit theme: stop following the system.
            uiPrefs.setThemeFollowsSystem(false)
        }
        lastSyncedSavedTheme = savedTheme
        storedThemeMode = savedTheme ?: storedThemeMode
        themePalette = ThemeStorage.getSavedThemePalette() ?: themePalette
        readingFontStyle = ThemeStorage.getSavedReadingFontStyle() ?: readingFontStyle
        ayahCardStyle = ThemeStorage.getSavedAyahCardStyle() ?: ayahCardStyle
        appSettings = loadAppSettings()
    }

    // The daily lesson reminder (B4): every start plans the alarm again from the stored settings (the alarm does not survive
    // an update or a restart on its own), so a reminder the person turned on keeps coming.
    val appContext = LocalContext.current.applicationContext
    LaunchedEffect(Unit) {
        withContext(Dispatchers.Default) { ReminderSync.sync(appContext) }
    }
    // The name of the reminder channel in the system settings follows the language of the app.
    LaunchedEffect(language) {
        withContext(Dispatchers.Default) { ReminderChannel.renameIfExists(appContext, language) }
        // The widget "Lesson of the day" speaks the language of the app (task F5b).
        withContext(Dispatchers.Default) { LessonWidgetUpdater.refresh(appContext) }
    }
    // The state of the person as user properties (app language, theme, reading mode, reminder, onboarding): at the start and on every change.
    TelemetryUserProperties(uiPrefs, language, themeMode, followsSystem)

    // Back from the background the day may have changed (midnight passed while the process slept, or the
    // date / time zone was changed): the lesson card follows the day without a restart.
    val dayTicker = koinInject<EpochDayTicker>()
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        dayTicker.refresh()
        ReminderAbsenceStore.recordForeground(appContext) // U18: opening the app ends the absence
        AyahNotifAndroid.prefs(appContext).recordOpenDay(EpochDays.now()) // the ayah-notification offer needs 3 open days
    }

    val systemReducedMotion = rememberSystemReducedMotion()
    // Motion follows the system only (animator scale 0): the app has no toggle of its own for it any more.
    val hapticsEnabled by uiPrefs.hapticsEnabled.collectAsState()
    val uiTextStep by uiPrefs.uiTextStep.collectAsState()
    val toaster = rememberToaster()
    val hints = rememberHintFlags()

    CompositionLocalProvider(
        LocalHints provides hints,
        LocalAppLanguage provides language,
        LocalAppLanguageSetter provides { next ->
            if (language != next) {
                AppTelemetry.logEvent(
                    name = "language_changed",
                    params = mapOf("from" to language.name.lowercase(), "to" to next.name.lowercase()),
                )
            }
            language = next
            LanguageStorage.saveLanguage(next)
        },
        LocalThemeMode provides themeMode,
        LocalThemeModeSetter provides { next ->
            if (themeMode != next) {
                AppTelemetry.logEvent(
                    name = "theme_mode_changed",
                    params = mapOf("mode" to next.name.lowercase()),
                )
            }
            // An explicit choice ends "follow system".
            uiPrefs.setThemeFollowsSystem(false)
            storedThemeMode = next
            ThemeStorage.saveThemeMode(next)
            lastSyncedSavedTheme = next
        },
        LocalThemePalette provides themePalette,
        LocalThemePaletteSetter provides { next ->
            if (themePalette != next) {
                AppTelemetry.logEvent(
                    name = "theme_palette_changed",
                    params = mapOf("palette" to next.name.lowercase()),
                )
            }
            themePalette = next
            ThemeStorage.saveThemePalette(next)
        },
        LocalReadingFontStyle provides readingFontStyle,
        LocalReadingFontStyleSetter provides { next ->
            if (readingFontStyle != next) {
                AppTelemetry.logEvent(
                    name = "reading_font_changed",
                    params = mapOf("font" to next.name.lowercase()),
                )
            }
            readingFontStyle = next
            ThemeStorage.saveReadingFontStyle(next)
        },
        LocalAyahCardStyle provides ayahCardStyle,
        LocalAyahCardStyleSetter provides { next ->
            if (ayahCardStyle != next) {
                AppTelemetry.logEvent(
                    name = "ayah_card_style_changed",
                    params = mapOf("style" to next.name.lowercase()),
                )
            }
            ayahCardStyle = next
            ThemeStorage.saveAyahCardStyle(next)
        },
        LocalAppSettings provides appSettings,
        LocalAppSettingsSetter provides { next ->
            val changedFields = buildList {
                if (appSettings.dailyGoal != next.dailyGoal) add("daily_goal")
                if (appSettings.focusMinutes != next.focusMinutes) add("focus_minutes")
                if (appSettings.targetAyahs != next.targetAyahs) add("target_ayahs")
                if (appSettings.targetEpochDay != next.targetEpochDay) add("target_day")
                if (appSettings.examModeEnabled != next.examModeEnabled) add("exam_mode")
            }
            SettingTelemetry.logIfChanged(AnalyticsValues.SETTING_KEY_READING_FONT_SIZE, appSettings.readingFontSize, next.readingFontSize) { it.toString() }
            if (changedFields.isNotEmpty()) {
                AppTelemetry.logEvent(
                    name = "app_settings_changed",
                    params = mapOf("fields" to changedFields.joinToString(",")),
                )
            }
            appSettings = next
            UserSettingsStorage.saveDailyGoal(next.dailyGoal)
            UserSettingsStorage.saveFocusMinutes(next.focusMinutes)
            UserSettingsStorage.saveTargetAyahs(next.targetAyahs)
            UserSettingsStorage.saveTargetEpochDay(next.targetEpochDay)
            UserSettingsStorage.saveExamModeEnabled(next.examModeEnabled)
            UserSettingsStorage.saveReadingFontSize(next.readingFontSize)
        },
        LocalReducedMotion provides systemReducedMotion,
        LocalToaster provides toaster,
    ) {
        QhTheme(
            mode = themeMode,
            palette = themePalette,
            reducedMotion = systemReducedMotion,
            hapticsEnabled = hapticsEnabled,
            textStep = uiTextStep,
        ) {
            val background = QhTheme.colors.bg
            val reveal = rememberThemeReveal()
            val isDark = themeMode == ThemeMode.DARK
            SideEffect { reveal.currentDark = isDark }
            SystemBarsEffect(reveal = reveal, isDark = isDark, background = background)

            // How much of the bottom the tab bar takes: the update banner stands above it.
            val bottomChrome = remember { BottomChrome() }
            CompositionLocalProvider(LocalBottomChrome provides bottomChrome) {
                tj.app.quran_todo.ui.adaptive.ProvideWindowLayout {
                    ThemeRevealHost(
                        reveal = reveal,
                        modifier = Modifier.fillMaxSize(),
                        background = background,
                    ) {
                        AppNavigation()
                        ToastHost(Modifier.align(Alignment.TopCenter))
                        UpdateReadyBanner(Modifier.align(Alignment.BottomCenter))
                        tj.app.quran_todo.ui.splash.SplashOverlay(hapticsEnabled)
                    }
                }
            }
        }
    }
}

/**
 * Edge-to-edge with transparent system bars; icons are light on a dark theme and dark on a light one.
 * Screens draw their own backgrounds under the bars. The window itself is painted with the theme
 * background so no frame (rotation, first frame, overscroll) shows a foreign colour.
 */
@Composable
private fun SystemBarsEffect(reveal: ThemeReveal, isDark: Boolean, background: Color) {
    val activity = LocalContext.current.findComponentActivity() ?: return
    // While the circular theme reveal runs each bar switches icon style when the circle reaches it, so the
    // icons always sit on the colour they were drawn for (outside a reveal both follow the theme at once).
    val latestDark by rememberUpdatedState(isDark)
    val statusDark by remember(reveal) { derivedStateOf { reveal.barIsDark(latestDark, top = true) } }
    val navigationDark by remember(reveal) { derivedStateOf { reveal.barIsDark(latestDark, top = false) } }
    DisposableEffect(activity, statusDark, navigationDark) {
        SystemBars.setIcons(activity.window, statusDark = statusDark, navigationDark = navigationDark)
        onDispose { }
    }
    SideEffect {
        activity.window.setBackgroundDrawable(ColorDrawable(background.toArgb()))
    }
}

private tailrec fun Context.findComponentActivity(): ComponentActivity? = when (this) {
    is ComponentActivity -> this
    is ContextWrapper -> baseContext.findComponentActivity()
    else -> null
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun AppNavigation() {
    val context = LocalContext.current
    val isDebuggable = remember {
        (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
    }
    val reducedMotion = LocalReducedMotion.current
    val startDestination = remember { if (needsOnboarding()) Dest.Onboarding else Dest.Home }
    val navController = rememberNavController()
    // Every entrance of the app asks for a Dest.Reader and gets the reader of the mode the person chose: the text or the pages (F3a).
    val uiPrefs = koinInject<UiPrefs>()
    val openReader: (Dest.Reader) -> Unit = remember(navController, uiPrefs) { { dest -> navController.openReader(dest, uiPrefs) } }
    // The reminders are on by default (owner 2026-12-02): Android 13+ asks the notification permission once, when the onboarding ends.
    val askNotifications = rememberReminderPermissionRequest { ReminderSync.sync(context.applicationContext) }

    // The tab of Home (U14, phase 2). Saved by its key, never by position (a rotation, a process death); empty until the person or a
    // deep entry chose one, so the app opens on the first tab of the bar (Today by default). A saved Today while it is hidden is the Quran.
    val todayPrefs = koinInject<TodayPrefs>()
    // The welcome for people who updated (phase 5, A): decided once, now that needsOnboarding() has marked them. Before the tabs are read:
    // for an updater it writes "the Quran is first", so the bar behind the welcome never flips. A link from the reminder in this launch
    // puts the welcome off to the next one.
    val updateWelcomePending = remember { updateWelcomePendingAtLaunch(todayPrefs) }
    val todaySettings by todayPrefs.settings.collectAsState()
    val tabConfig = todaySettings.tabs
    var savedTab by rememberSaveable { mutableStateOf(NoTabChosen) }
    val selectedTab = tabConfig.restore(savedTab.takeIf { it != NoTabChosen })
    val selectTab: (TabId) -> Unit = { tab -> savedTab = tab.key }
    // The tab a link or a "to home" leads to: "home" is the first tab of the bar (Today, or the Quran when Today is hidden).
    val homeTab: () -> TabId = { tabConfig.launchTab() }

    val currentEntry by navController.currentBackStackEntryAsState()
    val atHomeDestination = currentEntry?.destination?.hasRoute<Dest.Home>() == true
    val screenName = if (atHomeDestination) selectedTab.screenName else currentEntry?.destination?.screenName()
    // The one place that reports screens. The onboarding reports its own steps (onboarding_language ...) from its view model, so the
    // container screen is skipped here: it would only overwrite the step as "the current screen". Repeats are dropped by the gate.
    LaunchedEffect(screenName) {
        if (screenName != null && screenName != AnalyticsScreens.ONBOARDING) AppTelemetry.logScreen(screenName)
    }

    // The back gesture / button: the stack got shorter and the screen on top was there before (a real pop, not a navigate that
    // dropped entries). The screen that was left gets `ui_gesture back`.
    val backStack by navController.currentBackStack.collectAsState()
    val previousStack = remember { mutableStateOf<List<String>>(emptyList()) }
    val previousScreen = remember { mutableStateOf<String?>(null) }
    LaunchedEffect(backStack) {
        val ids = backStack.map { it.id }
        val before = previousStack.value
        val top = ids.lastOrNull()
        val left = previousScreen.value
        if (left != null && top != null && ids.size < before.size && top in before && before.lastOrNull() != top) {
            UiTelemetry.gesture(left, UiTelemetry.Gestures.BACK, "nav")
        }
        previousStack.value = ids
        previousScreen.value = backStack.lastOrNull()?.destination?.screenName() ?: previousScreen.value
    }

    // A tap on the daily reminder: the lesson or the reader opens over Home, and back goes to Home.
    val openRequest by ReminderOpenRequests.pending.collectAsState()
    LaunchedEffect(openRequest) {
        val request = openRequest ?: return@LaunchedEffect
        // The graph is set up and the screen is still: not in the middle of a transition (the first frames of a cold start).
        // No time limit: a link that arrives while the app is busy (a transition, the onboarding) waits for its turn and is dropped
        // only after it has been opened.
        navController.awaitIdle(requireHome = false)
        ReminderOpenRequests.consume(request)
        // Back from the lesson lands on the home tab.
        if (request.target == ReminderTarget.Lesson && navController.currentBackStack.value.any { it.destination.hasRoute<Dest.Home>() }) {
            selectTab(homeTab())
        }
        // The card of the season is on the home tab.
        if (request.target == ReminderTarget.Season) selectTab(homeTab())
        navController.openFromReminder(request.target, uiPrefs)
    }

    // A `quranhifz://` link (UX26): the stack is cleared to the tab root, the tab is switched, then the screens are pushed.
    val openDeepLink: (DeepLinkTarget) -> Unit = { target ->
        val route = DeepLinkRoutes.of(target, uiPrefs.readerLayout.value, uiPrefs.lastReadPosition.value)
        if (navController.currentBackStack.value.any { it.destination.hasRoute<Dest.Home>() }) {
            navController.popBackStack<Dest.Home>(inclusive = false)
            selectTab(if (route.tab == TabId.TODAY) homeTab() else tabConfig.resolve(route.tab))
            route.stack.forEach { navController.navigate(it) }
        }
    }
    val linkRequest by DeepLinkRequests.pending.collectAsState()
    LaunchedEffect(linkRequest) {
        val request = linkRequest ?: return@LaunchedEffect
        // The link waits (no time limit) until the navigation is idle and the tab root is on the stack, and is consumed once it is opened.
        navController.awaitIdle(requireHome = true)
        openDeepLink(request.target)
        DeepLinkRequests.consume(request)
    }

    var welcomeSuppressed by remember { mutableStateOf(openRequest != null || linkRequest != null) }
    LaunchedEffect(openRequest, linkRequest) { if (openRequest != null || linkRequest != null) welcomeSuppressed = true }

    // The "Listen to the old" sheet of the review card: the shell owns it, the card only asks.
    var listenOldOpen by rememberSaveable { mutableStateOf(false) }

    val todayActions = remember(navController, openReader) {
        TodayActions(
            // "Continue": the same path as the hero of the Quran tab; the origin TODAY is the shared-element origin of the Today card.
            openReader = { item ->
                openReader(Dest.Reader(surah = item.surah, ayah = if (item.isFresh) null else item.ayah, origin = Origin.TODAY))
            },
            openLesson = { navController.navigateOnce(Dest.Lesson) },
            openMemorize = { navController.navigateOnce(Dest.Memorize) },
            openPlan = { navController.navigateOnce(Dest.Plan) },
            openProgress = { navController.navigateOnce(Dest.Progress) },
            openFeed = { surah, ayah -> navController.navigateOnce(Dest.Feed(surah = surah, ayah = ayah)) },
            openDayAyah = { surah, ayah -> openReader(Dest.Reader(surah = surah, ayah = ayah, origin = "day_ayah")) },
            openKhatm = { navController.navigateOnce(Dest.Khatm()) },
            openKhatmPicker = { navController.navigateOnce(Dest.Khatm(pickTarget = true)) },
            openMushaf = { page -> navController.navigateOnce(Dest.Mushaf(page = page)) },
            openNotes = { navController.navigateOnce(Dest.Notes) },
            openSeason = { card ->
                when (card.action) {
                    SeasonActionKind.OPEN_RAMADAN -> navController.navigateOnce(Dest.Ramadan)
                    SeasonActionKind.OPEN_NIGHTS -> navController.navigateOnce(Dest.RamadanNights)
                    SeasonActionKind.OPEN_SUMMARY -> navController.navigateOnce(Dest.RamadanSummary)
                    SeasonActionKind.OPEN_LESSON -> navController.navigateOnce(Dest.Lesson)
                    SeasonActionKind.OPEN_READER -> openReader(Dest.Reader(surah = card.surah, ayah = card.ayah, origin = "season"))
                    SeasonActionKind.CREATE_KHATM -> navController.navigateOnce(Dest.Khatm(pickTarget = true))
                    SeasonActionKind.NONE -> Unit
                }
            },
            openMyGoals = { navController.navigateOnce(Dest.MyGoals) },
            openMySurahs = { navController.navigateOnce(Dest.MySurahs) },
            openListenOld = { listenOldOpen = true },
            openHardDrill = { navController.navigateOnce(Dest.HardDrill) },
            // The Today tab was switched off: the shell leaves it for the Quran.
            todayTabVisibleChanged = { visible -> if (!visible) selectTab(TabId.QURAN) },
        )
    }

    val homeActions = remember(navController, openReader, isDebuggable, todayActions) {
        MainTabActions(
            openReader = openReader,
            // The settings are the fourth tab now: only their children are pushed.
            openPrivacy = { navController.navigateOnce(Dest.Privacy) },
            openSources = { navController.navigateOnce(Dest.Sources) },
            openDownloads = { navController.navigateOnce(Dest.Downloads) },
            openNotes = { navController.navigateOnce(Dest.Notes) },
            openTextSize = { navController.navigateOnce(Dest.TextSize) },
            openSettingsPage = { page -> navController.navigateOnce(Dest.SettingsPage(page)) },
            openLesson = { navController.navigateOnce(Dest.Lesson) },
            openMemorize = { navController.navigateOnce(Dest.Memorize) },
            openMyGoals = { navController.navigateOnce(Dest.MyGoals) },
            today = todayActions,
            openPlan = { navController.navigateOnce(Dest.Plan) },
            openQuiz = { navController.navigateOnce(Dest.Quiz) },
            openFeed = { navController.navigateOnce(it) },
            openBookmarks = { navController.navigateOnce(Dest.Bookmarks) },
            openKhatm = { navController.navigateOnce(Dest.Khatm()) },
            openKhatmPicker = { navController.navigateOnce(Dest.Khatm(pickTarget = true)) },
            openRamadan = { navController.navigateOnce(Dest.Ramadan) },
            openNights = { navController.navigateOnce(Dest.RamadanNights) },
            openRamadanSummary = { navController.navigateOnce(Dest.RamadanSummary) },
            // A khatm is read in pages: the pages open whatever mode the reader is in.
            openMushaf = { page -> navController.navigateOnce(Dest.Mushaf(page = page)) },
            openDrill = { navController.navigateOnce(Dest.HardDrill) },
            openCatalog = if (isDebuggable) {
                { navController.navigateOnce(Dest.Catalog) }
            } else {
                null
            },
        )
    }

    SharedTransitionLayout(modifier = Modifier.fillMaxSize()) {
        CompositionLocalProvider(
            LocalSharedTransitionScope provides this,
            LocalTrackScreen provides (screenName ?: AnalyticsScreens.TAB_TODAY),
            LocalTafsirOpener provides { surah, ayah -> navController.navigateOnce(Dest.Tafsir(surah, ayah)) },
            LocalWallpaperOpener provides { surah, ayah -> navController.navigateOnce(Dest.Wallpaper(surah, ayah)) },
        ) {
            NavHost(
                navController = navController,
                startDestination = startDestination,
                modifier = Modifier.fillMaxSize(),
                enterTransition = NavTransitions.enter(reducedMotion),
                exitTransition = NavTransitions.exit(reducedMotion),
                popEnterTransition = NavTransitions.popEnter(reducedMotion),
                popExitTransition = NavTransitions.popExit(reducedMotion),
            ) {
                composable<Dest.Onboarding> {
                    ProvideNavScope {
                        OnboardingScreen(
                            onFinished = { exit ->
                                askNotifications()
                                navController.navigateOnce(Dest.Home) {
                                    popUpTo<Dest.Onboarding> { inclusive = true }
                                }
                                // The first lesson or Al-Fatihah opens over Home, so back lands on Home.
                                when (exit) {
                                    OnboardingExit.Lesson -> navController.navigate(Dest.Lesson)
                                    OnboardingExit.Reader -> navController.navigate(
                                        SurahOpenLog.route(Dest.Reader(surah = 1, origin = OnboardingOrigin), uiPrefs.readerLayout.value, uiPrefs.lastReadPosition.value),
                                    )
                                    // Phase 4 stub (package K): the scroll from Al-Fatihah 1:1; the real screens come with package AO.
                                    OnboardingExit.Scroll -> navController.navigate(Dest.Feed(1, 1))
                                }
                            },
                        )
                    }
                }
                composable<Dest.Home> {
                    ProvideNavScope {
                        MainTabs(
                            selected = selectedTab,
                            config = tabConfig,
                            onSelect = selectTab,
                            actions = homeActions,
                        )
                    }
                }
                composable<Dest.Memorize> {
                    ProvideNavScope {
                        MemorizeScreen(
                            onBack = { navController.popOnce() },
                            onOpenLesson = { navController.navigateOnce(Dest.Lesson) },
                            onOpenPlan = { navController.navigateOnce(Dest.Plan) },
                            onOpenQuiz = { navController.navigateOnce(Dest.Quiz) },
                            onOpenProgress = { navController.navigateOnce(Dest.Progress) },
                            onOpenMySurahs = { navController.navigateOnce(Dest.MySurahs) },
                            onOpenDrill = { navController.navigateOnce(Dest.HardDrill) },
                        )
                    }
                }
                composable<Dest.Progress> {
                    ProvideNavScope {
                        ProgressScreen(
                            onBack = { navController.popOnce() },
                            onOpenReader = openReader,
                            onOpenPlan = { navController.navigateOnce(Dest.Plan) },
                            onOpenDrill = { navController.navigateOnce(Dest.HardDrill) },
                            onOpenLesson = { navController.navigateOnce(Dest.Lesson) },
                            onOpenRamadanSummary = { navController.navigateOnce(Dest.RamadanSummary) },
                        )
                    }
                }
                composable<Dest.MyGoals> {
                    ProvideNavScope {
                        MyGoalsScreen(
                            actions = todayActions,
                            onBack = { navController.popOnce() },
                        )
                    }
                }
                composable<Dest.MySurahs> {
                    ProvideNavScope {
                        MySurahsScreen(
                            onBack = { navController.popOnce() },
                            onOpenSurah = { surah -> openReader(Dest.Reader(surah = surah, origin = "my_surahs")) },
                            onOpenPlan = { navController.navigateOnce(Dest.Plan) },
                        )
                    }
                }
                composable<Dest.Reader> { entry ->
                    val route = entry.toRoute<Dest.Reader>()
                    var opened by rememberSaveable { mutableStateOf(false) }
                    LaunchedEffect(Unit) { if (!opened) { opened = true; SurahOpenLog.reader(route) } }
                    ProvideNavScope {
                        ReaderScreen(
                            route = route,
                            onBack = { navController.popOnce() },
                            // The next surah and the chip "playing elsewhere" are the text reader's own moves: they stay in the text.
                            onOpenReader = { navController.navigateOnce(it) },
                            // "Go to" another surah: the new reader replaces this one, so back does not pile up the surahs.
                            onReplaceReader = { dest ->
                                navController.navigateOnce(dest) { popUpTo<Dest.Reader> { inclusive = true } }
                            },
                            onOpenTextSize = { navController.navigateOnce(Dest.TextSize) },
                            onOpenFeed = { surah, ayah -> navController.navigateOnce(Dest.Feed(surah = surah, ayah = ayah)) },
                            onOpenPages = { surah, ayah ->
                                // The switch "Text to Pages": the page of the first ayah on screen replaces the reader.
                                navController.navigateOnce(ReaderRouting.pagesFor(surah, ayah)) {
                                    popUpTo<Dest.Reader> { inclusive = true }
                                }
                            },
                        )
                    }
                }
                composable<Dest.Mushaf> { entry ->
                    val route = entry.toRoute<Dest.Mushaf>()
                    var opened by rememberSaveable { mutableStateOf(false) }
                    LaunchedEffect(Unit) { if (!opened) { opened = true; SurahOpenLog.mushaf(route) } }
                    ProvideNavScope {
                        MushafScreen(
                            route = route,
                            onBack = { navController.popOnce() },
                            onOpenFeed = { surah, ayah -> navController.navigateOnce(Dest.Feed(surah = surah, ayah = ayah)) },
                            onOpenTextSize = { navController.navigateOnce(Dest.TextSize) },
                            onOpenText = { reader ->
                                // The switch "Pages to Text" (and "Open as text"): the text reader replaces the pages.
                                navController.navigateOnce(reader) { popUpTo<Dest.Mushaf> { inclusive = true } }
                            },
                        )
                    }
                }
                composable<Dest.Lesson> {
                    ProvideNavScope {
                        LessonScreen(
                            onBack = { navController.popOnce() },
                            onOpenPlan = { navController.navigateOnce(Dest.Plan) },
                            onOpenQuiz = { navController.navigateOnce(Dest.Quiz) },
                            onHome = {
                                // "To home" lands on the home tab.
                                selectTab(homeTab())
                                navController.goHome()
                            },
                            onOpenDrill = { navController.navigateOnce(Dest.HardDrill) },
                            onOpenMemory = { range ->
                                // «По памяти» on a passage: the pages open on its first ayah and start the voice session on exactly its range.
                                navController.navigateOnce(
                                    Dest.Mushaf(
                                        page = MushafPages.pageOf(range.surah, range.startAyah),
                                        ayahKey = "${range.surah}:${range.startAyah}",
                                        memory = "${range.surah}:${range.startAyah}-${range.surah}:${range.endAyah}",
                                    ),
                                )
                            },
                            onReadMeaning = { target ->
                                // "Read the meaning": the translation feed on the first new ayah; the finished lesson is left behind.
                                navController.navigateOnce(Dest.Feed(surah = target.surah, ayah = target.ayah)) {
                                    popUpTo<Dest.Lesson> { inclusive = true }
                                }
                            },
                        )
                    }
                }
                composable<Dest.Plan> {
                    ProvideNavScope {
                        PlanScreen(onBack = { navController.popOnce() })
                    }
                }
                composable<Dest.Quiz> {
                    ProvideNavScope {
                        QuizScreen(
                            onBack = { navController.popOnce() },
                            onOpenReader = openReader,
                            onTellApart = { navController.navigateOnce(Dest.TellApart()) },
                        )
                    }
                }
                composable<Dest.TellApart> { entry ->
                    val route = entry.toRoute<Dest.TellApart>()
                    ProvideNavScope {
                        QuizScreen(
                            onBack = { navController.popOnce() },
                            onOpenReader = openReader,
                            mode = QuizMode.TellApart(focus = AyahKey(route.surah, route.ayah).takeIf { route.surah > 0 }),
                        )
                    }
                }
                composable<Dest.Notes> {
                    ProvideNavScope {
                        NotesScreen(
                            onBack = { navController.popOnce() },
                            onOpenReader = openReader,
                        )
                    }
                }
                composable<Dest.Bookmarks> {
                    ProvideNavScope {
                        BookmarksScreen(
                            onBack = { navController.popOnce() },
                            onOpenReader = openReader,
                        )
                    }
                }
                composable<Dest.Feed> { entry ->
                    val route = entry.toRoute<Dest.Feed>()
                    ProvideNavScope {
                        FeedScreen(
                            route = route,
                            onBack = { navController.popOnce() },
                            onOpenReader = openReader,
                        )
                    }
                }
                composable<Dest.Khatm> { entry ->
                    val route = entry.toRoute<Dest.Khatm>()
                    ProvideNavScope {
                        KhatmScreen(
                            openTargetPicker = route.pickTarget,
                            onBack = { navController.popOnce() },
                            onOpenMushaf = { page -> navController.navigateOnce(Dest.Mushaf(page = page)) },
                            onOpenTarawih = { navController.navigateOnce(Dest.Tarawih) },
                        )
                    }
                }
                composable<Dest.Ramadan> {
                    ProvideNavScope {
                        RamadanHubScreen(
                            onBack = { navController.popOnce() },
                            onOpenNights = { navController.navigateOnce(Dest.RamadanNights) },
                            onOpenPrayers = { navController.navigateOnce(Dest.KhatmByPrayers) },
                            onOpenSummary = { navController.navigateOnce(Dest.RamadanSummary) },
                            onOpenKhatm = { navController.navigateOnce(Dest.Khatm()) },
                            onOpenMushaf = { page -> navController.navigateOnce(Dest.Mushaf(page = page)) },
                            onOpenTarawih = { navController.navigateOnce(Dest.Tarawih) },
                        )
                    }
                }
                composable<Dest.Wallpaper> { entry ->
                    val route = entry.toRoute<Dest.Wallpaper>()
                    ProvideNavScope { WallpaperScreen(surah = route.surah, ayah = route.ayah, onBack = { navController.popOnce() }) }
                }
                composable<Dest.Tarawih> {
                    ProvideNavScope { TarawihScreen(onBack = { navController.popOnce() }) }
                }
                composable<Dest.RamadanNights> {
                    ProvideNavScope {
                        RamadanNightsScreen(
                            onBack = { navController.popOnce() },
                            onOpenReader = openReader,
                        )
                    }
                }
                composable<Dest.RamadanSummary> {
                    ProvideNavScope { RamadanSummaryScreen(onBack = { navController.popOnce() }) }
                }
                composable<Dest.KhatmByPrayers> {
                    ProvideNavScope {
                        KhatmByPrayersScreen(
                            onBack = { navController.popOnce() },
                            onOpenMushaf = { page -> navController.navigateOnce(Dest.Mushaf(page = page)) },
                        )
                    }
                }
                composable<Dest.HardDrill> {
                    ProvideNavScope {
                        DrillScreen(onBack = { navController.popOnce() })
                    }
                }
                composable<Dest.SettingsPage> { entry ->
                    val page = entry.toRoute<Dest.SettingsPage>().page
                    val back = { navController.popOnce() }
                    ProvideNavScope {
                        when (page) {
                            SettingsPageId.Reading -> SettingsReadingPage(onBack = back)
                            SettingsPageId.Look -> SettingsLookPage(onBack = back, onOpenTextSize = { navController.navigateOnce(Dest.TextSize) })
                            SettingsPageId.Reminders -> SettingsRemindersPage(onBack = back)
                            SettingsPageId.Data -> SettingsDataPage(
                                onBack = back,
                                onOpenDownloads = { navController.navigateOnce(Dest.Downloads) },
                                onOpenNotes = { navController.navigateOnce(Dest.Notes) },
                            )
                            SettingsPageId.About -> SettingsAboutPage(
                                onBack = back,
                                onOpenFeatures = { navController.navigateOnce(Dest.SettingsPage(SettingsPageId.Features)) },
                                onOpenPrivacy = { navController.navigateOnce(Dest.Privacy) },
                                onOpenSources = { navController.navigateOnce(Dest.Sources) },
                            )
                            SettingsPageId.Features -> FeaturesScreen(onBack = back)
                        }
                    }
                }
                composable<Dest.TextSize> {
                    ProvideNavScope { TextSizeScreen(onBack = { navController.popOnce() }) }
                }
                composable<Dest.Downloads> {
                    ProvideNavScope {
                        DownloadsScreen(onBack = { navController.popOnce() })
                    }
                }
                composable<Dest.Privacy> {
                    ProvideNavScope {
                        PrivacyScreen(onBack = { navController.popOnce() })
                    }
                }
                composable<Dest.Tafsir> { entry ->
                    val route = entry.toRoute<Dest.Tafsir>()
                    ProvideNavScope {
                        TafsirScreen(route = route, onBack = { navController.popOnce() })
                    }
                }
                composable<Dest.Sources> {
                    ProvideNavScope {
                        SourcesScreen(onBack = { navController.popOnce() })
                    }
                }
                if (isDebuggable) {
                    composable<Dest.Catalog> {
                        ProvideNavScope {
                            CatalogScreen(onBack = { navController.popOnce() })
                        }
                    }
                }
            }
        }
    }

    // The sheet "Similar verses" (F6): one host over every screen; the ayah sheet, the mark of an ayah and the lesson only ask it to open.
    SimilarSheetHost(
        onOpenReader = openReader,
        onTellApart = { key -> navController.navigateOnce(Dest.TellApart(key.surah, key.ayah)) },
    )

    if (listenOldOpen) ListenOldSheet(onDismiss = { listenOldOpen = false })

    // Phase 5 (A): the welcome for people who updated, a full-screen dialog over everything, once, never on a new install.
    UpdateWelcomeHost(pending = updateWelcomePending, atHome = atHomeDestination, suppressed = welcomeSuppressed)
}

/** Gives the screen of a NavHost entry its [LocalNavAnimatedVisibilityScope] for shared elements. */
@Composable
private fun AnimatedContentScope.ProvideNavScope(content: @Composable () -> Unit) {
    val reduced = LocalReducedMotion.current
    // The screen that is leaving (a forward push, a pop, the back gesture) rounds its corners as the transition runs.
    // The value follows the transition, so under the predictive back gesture it follows the finger.
    val corner by transition.animateDp(label = "leaving-corner", transitionSpec = { tween(380) }) { state ->
        if (state == EnterExitState.PostExit && !reduced) NavTransitions.LeavingCornerDp.dp else 0.dp
    }
    CompositionLocalProvider(LocalNavAnimatedVisibilityScope provides this) {
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    if (corner > 0.dp) {
                        shape = RoundedCornerShape(corner)
                        clip = true
                    }
                },
        ) { content() }
    }
}

/**
 * Navigation is accepted only while the current screen is fully shown: its back stack entry is RESUMED
 * once the transition into it has finished. This swallows double taps and taps during a transition.
 */
private fun NavController.isIdle(): Boolean =
    currentBackStackEntry?.lifecycle?.currentState == Lifecycle.State.RESUMED

private fun Lifecycle.stateFlow() = callbackFlow {
    val observer = LifecycleEventObserver { _, _ -> trySend(currentState) }
    addObserver(observer)
    trySend(currentState)
    awaitClose { removeObserver(observer) }
}

/** Suspends (no time limit, no polling) until the current screen is RESUMED and, if asked, the tab root is on the stack. */
@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
private suspend fun NavController.awaitIdle(requireHome: Boolean) {
    kotlinx.coroutines.flow.combine(
        currentBackStack,
        currentBackStackEntryFlow.flatMapLatest { it.lifecycle.stateFlow() },
    ) { stack, state ->
        state == Lifecycle.State.RESUMED && (!requireHome || stack.any { it.destination.hasRoute<Dest.Home>() })
    }.first { it }
}

private fun NavController.navigateOnce(route: Dest, builder: NavOptionsBuilder.() -> Unit = {}) {
    if (isIdle()) navigate(route, builder)
}

private fun NavController.popOnce() {
    if (isIdle()) popBackStack()
}

/**
 * The one place that opens the reader (F3a): [dest] goes through [ReaderRouting.route], so it opens the text or the page of the ayah by
 * the mode the person chose ([UiPrefs.readerLayout]). Like every navigation it is taken only while the screen is still.
 */
private fun NavController.openReader(dest: Dest.Reader, uiPrefs: UiPrefs) {
    val routed = SurahOpenLog.route(dest, uiPrefs.readerLayout.value, uiPrefs.lastReadPosition.value)
    navigateOnce(routed)
}

/** Back to Home from deep inside (the lesson summary); when Home is not on the stack it becomes the root. */
private fun NavController.goHome() {
    if (!isIdle()) return
    if (!popBackStack<Dest.Home>(inclusive = false)) {
        navigate(Dest.Home) { popUpTo(0) }
    }
}

/** [savedTab] (a [TabId] key) before any tab was chosen. */
private const val NoTabChosen = ""


/** Origin of the reader opened by the last onboarding button: it matches no shared element, so the reader simply slides in. */
private const val OnboardingOrigin = "onboarding"

/** Origin of a reader opened from the reminder: it matches no shared element, so the reader simply slides in. */
private const val ReminderOrigin = "reminder"

/**
 * Opens what the daily reminder points at over Home: everything above Home is dropped first, so back always lands on Home. During
 * onboarding (no Home on the stack) nothing happens, and a lesson that is already open stays as it is.
 */
private fun NavController.openFromReminder(target: ReminderTarget, uiPrefs: UiPrefs) {
    if (currentBackStack.value.none { it.destination.hasRoute<Dest.Home>() }) return
    when (target) {
        ReminderTarget.Lesson -> {
            if (currentDestination?.hasRoute<Dest.Lesson>() == true) return
            navigate(Dest.Lesson) { popUpTo<Dest.Home> { inclusive = false } }
        }
        ReminderTarget.Ramadan -> navigate(Dest.Ramadan) { popUpTo<Dest.Home> { inclusive = false } }
        ReminderTarget.RamadanNights -> navigate(Dest.RamadanNights) { popUpTo<Dest.Home> { inclusive = false } }
        ReminderTarget.Season -> popBackStack<Dest.Home>(inclusive = false)
        is ReminderTarget.Reader -> navigate(
            SurahOpenLog.route(
                Dest.Reader(surah = target.surah, ayah = target.ayah, origin = ReminderOrigin),
                uiPrefs.readerLayout.value,
                uiPrefs.lastReadPosition.value,
            ),
        ) {
            popUpTo<Dest.Home> { inclusive = false }
        }
    }
}

private fun NavDestination.screenName(): String? = destScreenNames.entries.firstOrNull { hasRoute(it.key) }?.value

private fun loadAppSettings(): AppSettings {
    val todayEpochDay = currentLocalDate().toEpochDays()
    return AppSettings(
        dailyGoal = UserSettingsStorage.getDailyGoal()?.coerceIn(1, 50) ?: 5,
        focusMinutes = UserSettingsStorage.getFocusMinutes()?.coerceIn(5, 60) ?: 10,
        // The reminder of the Android app lives in UiPrefs (task B4); this old field is not read and nothing shows it.
        remindersEnabled = false,
        targetAyahs = UserSettingsStorage.getTargetAyahs()?.coerceIn(50, 6236) ?: 300,
        targetEpochDay = UserSettingsStorage.getTargetEpochDay() ?: (todayEpochDay + 60),
        examModeEnabled = UserSettingsStorage.isExamModeEnabled() ?: false,
        readingFontSize = UserSettingsStorage.getReadingFontSize()
            ?.coerceIn(MinReadingFontSize, MaxReadingFontSize) ?: ReadingSizes.DEFAULT,
    )
}
