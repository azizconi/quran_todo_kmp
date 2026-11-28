package tj.app.quran_todo.ui.settings

import tj.app.quran_todo.ui.bookmarks.Bookmark
import android.content.ActivityNotFoundException
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.TrackChanges
import tj.app.quran_todo.ui.today.GoalRings
import tj.app.quran_todo.ui.today.TodayViewModel
import androidx.compose.material.icons.rounded.Highlight
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.School
import org.koin.compose.koinInject
import tj.app.quran_todo.ui.features.FeatureDetailSheet
import tj.app.quran_todo.ui.features.FeatureId
import tj.app.quran_todo.ui.state.UiPrefs
import tj.app.quran_todo.ui.translation.TranslationSheet
import tj.app.quran_todo.ui.translation.rememberChosenEdition
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Source
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import tj.app.quran_todo.ui.i18n.readerCopy
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.annotation.KoinExperimentalAPI
import tj.app.quran_todo.common.analytics.AnalyticsEvents
import tj.app.quran_todo.common.analytics.AnalyticsValues
import tj.app.quran_todo.common.analytics.AppTelemetry
import tj.app.quran_todo.common.audio.Reciter
import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.common.i18n.LocalAppLanguage
import tj.app.quran_todo.common.i18n.LocalAppLanguageSetter
import tj.app.quran_todo.common.settings.LocalAppSettings
import tj.app.quran_todo.common.settings.LocalAppSettingsSetter
import tj.app.quran_todo.common.settings.SurahReaderPreferences
import tj.app.quran_todo.common.theme.LocalReadingFontStyle
import tj.app.quran_todo.common.theme.LocalReadingFontStyleSetter
import tj.app.quran_todo.common.theme.LocalThemeMode
import tj.app.quran_todo.common.theme.LocalThemeModeSetter
import tj.app.quran_todo.common.theme.LocalThemePalette
import tj.app.quran_todo.common.theme.LocalThemePaletteSetter
import tj.app.quran_todo.common.theme.ReadingFontStyle
import tj.app.quran_todo.common.theme.ThemeMode
import tj.app.quran_todo.data.translation.TranslationChoice
import tj.app.quran_todo.common.theme.ThemePalette
import tj.app.quran_todo.hifz.backup.BackupFormat
import tj.app.quran_todo.ui.components.LocalToaster
import tj.app.quran_todo.ui.components.OrnamentDivider
import tj.app.quran_todo.ui.components.QhIconButton
import tj.app.quran_todo.ui.components.QhLargeTopBar
import tj.app.quran_todo.ui.components.QhNavRow
import tj.app.quran_todo.ui.components.QhRowDivider
import tj.app.quran_todo.ui.components.QhIconTile
import tj.app.quran_todo.ui.components.QhSwitchRow
import tj.app.quran_todo.ui.components.QhValueRow
import tj.app.quran_todo.ui.components.ToastKind
import tj.app.quran_todo.ui.components.rememberQhTopBarState
import tj.app.quran_todo.ui.haptics.HapticKind
import tj.app.quran_todo.ui.components.hints.LocalHints
import tj.app.quran_todo.ui.haptics.rememberHaptics
import tj.app.quran_todo.ui.i18n.SettingsCopy
import tj.app.quran_todo.ui.i18n.planCopy
import tj.app.quran_todo.ui.i18n.rememberSettingsCopy
import tj.app.quran_todo.ui.i18n.rememberTrustCopy
import tj.app.quran_todo.ui.i18n.rememberTodayCopy
import androidx.compose.material.icons.rounded.Tune
import tj.app.quran_todo.ui.motion.LocalReducedMotion
import tj.app.quran_todo.ui.motion.QhMotion
import tj.app.quran_todo.ui.motion.SharedKeys
import tj.app.quran_todo.ui.motion.StaggerState
import tj.app.quran_todo.ui.motion.rememberSharedSettled
import tj.app.quran_todo.ui.motion.rememberStaggerState
import tj.app.quran_todo.ui.motion.rememberThemeSwitcher
import tj.app.quran_todo.ui.motion.sharedElementKey
import tj.app.quran_todo.ui.motion.staggeredEnter
import tj.app.quran_todo.ui.reminder.ReminderSection
import tj.app.quran_todo.ui.i18n.rememberSeasonCopy
import tj.app.quran_todo.ui.state.HIJRI_OFFSET_RANGE
import androidx.compose.material.icons.rounded.CalendarMonth
import tj.app.quran_todo.ui.season.SeasonSection
import tj.app.quran_todo.ui.state.HifzHintMode
import tj.app.quran_todo.ui.i18n.analyticsCopy
import tj.app.quran_todo.ui.state.ReaderLayout
import tj.app.quran_todo.ui.theme.QhSpacing
import tj.app.quran_todo.ui.theme.QhTheme

private enum class SettingsSheet { Language, Translation, Backup, LessonIntro }



/**
 * The settings screen (docs/redesign/ANDROID_REDESIGN.md, 6.6): a large title over grouped cards of
 * rows with colored icon tiles. Language, theme, palette, font and `AppSettings` go through the
 * root's setters, reader and Android-only preferences through [SettingsViewModel], so the whole UI
 * follows each change at once. A language switch crossfades the content.
 */
@OptIn(KoinExperimentalAPI::class, ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    /** Null when the screen is the root of the Settings tab (UX26): no back arrow. */
    onBack: (() -> Unit)?,
    onOpenPrivacy: () -> Unit,
    onOpenSources: () -> Unit,
    onOpenPlan: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenNotes: () -> Unit = {},
    /** UX26-E: the catalog of the features and «Text and font» (pushed over the Settings tab). */
    onOpenFeatures: () -> Unit = {},
    onOpenTextSize: () -> Unit = {},
    /** Phase 2: «Мои цели и экран» (`Dest.MyGoals`), the first row. */
    onOpenMyGoals: () -> Unit = {},
    /** The bottom space of the list as a tab: the mini player is the only thing over it (the bar owns the navigation inset). Null: a pushed screen. */
    tabBottomSpace: Dp? = null,
) {
    val viewModel = koinViewModel<SettingsViewModel>()
    val language = LocalAppLanguage.current
    val setLanguage = LocalAppLanguageSetter.current
    val fontStyle = LocalReadingFontStyle.current
    val setFontStyle = LocalReadingFontStyleSetter.current
    val settings = LocalAppSettings.current
    val setSettings = LocalAppSettingsSetter.current
    val toaster = LocalToaster.current
    val context = LocalContext.current
    val reduced = LocalReducedMotion.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    val copy = rememberSettingsCopy(language)
    val latestCopy by rememberUpdatedState(copy)
    val latestSettings by rememberUpdatedState(settings)

    var sheet by remember { mutableStateOf<SettingsSheet?>(null) }

    // "Transfer and backup": the system pickers. The result goes to the ViewModel, which reads, checks and writes off the main thread.
    val saveLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument(BackupFormat.MIME_TYPE),
    ) { uri -> viewModel.exportToFile(uri?.toString()) }
    val openLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri -> viewModel.importFrom(uri?.toString()) }

    val translationTextSize by viewModel.translationTextSize.collectAsState()
    val importPrompt by viewModel.importPrompt.collectAsState()

    // Settings of an imported file come into the root state through its setters (the whole UI follows at once), then are consumed.
    val latestSetLanguage by rememberUpdatedState(setLanguage)
    val latestSetFontStyle by rememberUpdatedState(setFontStyle)
    val latestSetSettings by rememberUpdatedState(setSettings)
    val latestThemeModeSetter by rememberUpdatedState(LocalThemeModeSetter.current)
    val latestPaletteSetter by rememberUpdatedState(LocalThemePaletteSetter.current)
    val pendingSettings by viewModel.pendingSettings.collectAsState()
    LaunchedEffect(pendingSettings) {
        val imported = pendingSettings ?: return@LaunchedEffect
        imported.applyTo(
            object : TransferSettingsTarget {
                override fun setLanguage(language: AppLanguage) = latestSetLanguage(language)
                override fun setThemeMode(mode: ThemeMode) = latestThemeModeSetter(mode)
                override fun setThemeFollowsSystem(value: Boolean) = viewModel.setThemeFollowsSystem(value)
                override fun setPalette(palette: ThemePalette) = latestPaletteSetter(palette)
                override fun setReadingFont(style: ReadingFontStyle) = latestSetFontStyle(style)
                override fun setAppSettings(dailyGoal: Int?, readingFontSize: Int?) {
                    latestSetSettings(
                        latestSettings.copy(
                            dailyGoal = dailyGoal ?: latestSettings.dailyGoal,
                            readingFontSize = readingFontSize ?: latestSettings.readingFontSize,
                        ),
                    )
                }
                override fun updateReader(change: (SurahReaderPreferences) -> SurahReaderPreferences) =
                    viewModel.updateReaderPreferences(change)
                override fun setReaderLayout(layout: ReaderLayout) = viewModel.setReaderLayout(layout, AnalyticsValues.SOURCE_RESTORE)
                override fun setKeepScreenOn(value: Boolean) = viewModel.setKeepScreenOn(value)
                override fun setTranslationTextSize(value: Int) = viewModel.setTranslationTextSize(value)
                override fun setReciter(reciter: Reciter) = viewModel.setReciter(reciter)
                override fun setHifzHintMode(mode: HifzHintMode) = viewModel.setHifzHintMode(mode)
                override fun setLessonAyahRepeats(value: Int) = viewModel.setLessonAyahRepeats(value)
                override fun setLessonPassageRepeats(value: Int) = viewModel.setLessonPassageRepeats(value)
                override fun setHapticsEnabled(value: Boolean) = viewModel.setHapticsEnabled(value)
                override fun setReduceMotion(value: Boolean) = viewModel.setReduceMotion(value)
                override fun setTajweed(value: Boolean) = viewModel.setTajweed(value)

                override fun setWordMeanings(value: Boolean) = viewModel.setWordMeanings(value)
                override fun setSimilarMarks(value: Boolean) = viewModel.setSimilarMarks(value)

                override fun setTafsirSource(key: String) = viewModel.setTafsirSource(key)
                override fun setReminderMinuteOfDay(value: Int) = viewModel.setReminderMinuteOfDay(value)
                override fun setReminderEnabled(value: Boolean) = viewModel.setReminderEnabled(value)
                override fun setTranslationChoice(choice: Map<String, String>) = TranslationChoice.store.restore(choice)
                override fun mergeBookmarks(bookmarks: List<Bookmark>) = viewModel.mergeBookmarks(bookmarks)
            },
        )
        viewModel.consumePendingSettings()
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            val text = latestCopy
            when (event) {
                SettingsEvent.ExportSaved -> toaster.show(text.transfer.exportSaved, ToastKind.Success)
                SettingsEvent.ExportFailed -> toaster.show(text.transfer.exportFailed, ToastKind.Error)
                is SettingsEvent.ShareReady -> {
                    val chooser = TransferIo.shareIntent(android.net.Uri.parse(event.location), event.fileName, text.transfer.shareChooserTitle)
                    try {
                        context.startActivity(chooser)
                    } catch (_: ActivityNotFoundException) {
                        toaster.show(text.transfer.exportFailed, ToastKind.Error)
                    }
                }
                is SettingsEvent.ImportRejected -> toaster.show(
                    when (event.problem) {
                        ImportProblem.NotABackup -> text.transfer.importNotBackup
                        ImportProblem.NewerVersion -> text.transfer.importNewer
                        ImportProblem.Corrupted -> text.transfer.importCorrupt
                        ImportProblem.OutOfRange -> text.transfer.importOutOfRange
                        ImportProblem.Unreadable -> text.transfer.importUnreadable
                    },
                    ToastKind.Error,
                )
                SettingsEvent.ImportDone -> toaster.show(text.transfer.importDone, ToastKind.Success)
                SettingsEvent.ImportFailed -> toaster.show(text.transfer.importFailed, ToastKind.Error)
            }
        }
    }

    // The bar floats over the list: reserve its expanded height (the estimate is exact for one-line
    // titles, so the list does not jump when the first measurement arrives).
    val scrollState = rememberScrollState()
    val topBarState = rememberQhTopBarState(scrollState)
    val stagger = rememberStaggerState()
    val statusBarTop = WindowInsets.statusBars.getTop(density)
    val estimatedBarPx = statusBarTop + with(density) {
        (56.dp + QhTheme.type.display.lineHeight.toDp() + QhSpacing.x2).roundToPx()
    }
    var expandedBarPx by remember { mutableIntStateOf(estimatedBarPx) }
    val listTopPadding = with(density) { expandedBarPx.toDp() } + QhSpacing.x2

    // The bar title swaps halfway through the content crossfade.
    var barTitle by remember { mutableStateOf(copy.native.settingsTitle) }
    LaunchedEffect(copy.native.settingsTitle) {
        if (barTitle != copy.native.settingsTitle) {
            if (!reduced) delay(CrossfadeMillis / 2L)
            barTitle = copy.native.settingsTitle
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(QhTheme.colors.bg),
    ) {
        Crossfade(
            targetState = language,
            animationSpec = if (reduced) snap() else tween(CrossfadeMillis),
            label = "settings-language",
        ) { shownLanguage ->
            SettingsContent(
                language = shownLanguage,
                viewModel = viewModel,
                scrollState = scrollState,
                topPadding = listTopPadding,
                stagger = stagger,
                onOpenTextSize = onOpenTextSize,
                onOpenFeatures = onOpenFeatures,
                onOpenTranslation = { sheet = SettingsSheet.Translation },
                onOpenLessonIntro = { sheet = SettingsSheet.LessonIntro },
                onOpenLanguage = { sheet = SettingsSheet.Language },
                onOpenBackup = { sheet = SettingsSheet.Backup },
                onOpenPrivacy = onOpenPrivacy,
                onOpenSources = onOpenSources,
                onOpenPlan = onOpenPlan,
                onOpenDownloads = onOpenDownloads,
                onOpenNotes = onOpenNotes,
                onOpenMyGoals = onOpenMyGoals,
                bottomSpace = tabBottomSpace,
            )
        }
        QhLargeTopBar(
            title = barTitle,
            state = topBarState,
            modifier = Modifier.onSizeChanged { size ->
                // Only an unscrolled bar is fully expanded.
                if (scrollState.value == 0) expandedBarPx = size.height
            },
            navigation = onBack?.let { back ->
                {
                    QhIconButton(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = copy.native.back,
                        onClick = back,
                        filled = false,
                    )
                }
            },
            actions = { HeaderGear() },
        )
    }

    when (sheet) {
        SettingsSheet.Language -> {
            val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            LanguageSheet(
                copy = copy,
                selected = language,
                onSelect = { next ->
                    setLanguage(next)
                    // Let the check land before the sheet leaves.
                    scope.launch {
                        delay(if (reduced) 0L else 260L)
                        sheetState.hide()
                    }.invokeOnCompletion { sheet = null }
                },
                onDismiss = { sheet = null },
                sheetState = sheetState,
            )
        }

        SettingsSheet.Translation -> TranslationSheet(onDismiss = { sheet = null })

        SettingsSheet.LessonIntro -> FeatureDetailSheet(
            id = FeatureId.LESSON,
            onDismiss = { sheet = null },
            onOpen = null,
        )

        SettingsSheet.Backup -> BackupSheet(
            copy = copy,
            onSave = { saveLauncher.launch(BackupFormat.fileName(System.currentTimeMillis())) },
            onShare = viewModel::exportForShare,
            onRestore = { openLauncher.launch(arrayOf(BackupFormat.MIME_TYPE, "*/*")) },
            onDismiss = { sheet = null },
        )

        null -> Unit
    }

    importPrompt?.let { prompt ->
        ImportDialog(
            copy = copy,
            prompt = prompt,
            onConfirm = viewModel::confirmReplace,
            onDismiss = viewModel::dismissImportPrompt,
        )
    }
}

private const val CrossfadeMillis = 240

@Composable
private fun SettingsContent(
    language: AppLanguage,
    viewModel: SettingsViewModel,
    scrollState: ScrollState,
    topPadding: Dp,
    stagger: StaggerState,
    onOpenTextSize: () -> Unit,
    onOpenFeatures: () -> Unit,
    onOpenTranslation: () -> Unit,
    onOpenLessonIntro: () -> Unit,
    onOpenLanguage: () -> Unit,
    onOpenBackup: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenSources: () -> Unit,
    onOpenPlan: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenNotes: () -> Unit,
    onOpenMyGoals: () -> Unit,
    bottomSpace: Dp?,
) {
    val copy = rememberSettingsCopy(language)
    val transfer = copy.transfer
    val trust = rememberTrustCopy(language)
    val colors = QhTheme.colors
    val context = LocalContext.current
    val toaster = LocalToaster.current
    val hints = LocalHints.current

    val themeMode = LocalThemeMode.current
    val palette = LocalThemePalette.current
    // Theme and palette changes ripple out from the finger (circular reveal).
    val themeSwitcher = rememberThemeSwitcher()
    val fontStyle = LocalReadingFontStyle.current
    val settings = LocalAppSettings.current
    val setSettings = LocalAppSettingsSetter.current

    val reader by viewModel.readerPreferences.collectAsState()
    val keepScreenOn by viewModel.keepScreenOn.collectAsState()
    val hapticsEnabled by viewModel.hapticsEnabled.collectAsState()
    val reduceMotion by viewModel.reduceMotion.collectAsState()
    val followsSystem by viewModel.themeFollowsSystem.collectAsState()
    val analyticsEnabled by viewModel.analyticsEnabled.collectAsState()
    val lastExportAt by viewModel.lastExportAt.collectAsState()
    val transferBusy by viewModel.transferBusy.collectAsState()

    val hapticsDemo = rememberHaptics(enabled = true)
    val navigationBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val versionLabel = remember { appVersionLabel(context) }
    val themeIndex = when {
        followsSystem -> 2
        themeMode == ThemeMode.DARK -> 1
        else -> 0
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(top = topPadding, bottom = bottomSpace ?: (navigationBottom + QhSpacing.x8))
            .padding(horizontal = QhSpacing.screen),
        verticalArrangement = Arrangement.spacedBy(QhSpacing.section),
    ) {
        val form = copy.form
        val uiPrefs = koinInject<UiPrefs>()
        val textStep by uiPrefs.uiTextStep.collectAsState()
        val translationSize by viewModel.translationTextSize.collectAsState()
        val edition = rememberChosenEdition(language)

        // 1. What people come for: the text size and the language (the row says the current values in one line).
        SettingsSection("", Modifier.staggeredEnter(0, stagger)) {
            val todayCopy = rememberTodayCopy()
            val goalsUi by koinViewModel<TodayViewModel>().ui.collectAsState()
            val goalsSummary = todayCopy.goalsRowSummary(
                goals = GoalRings.Order.filter { it in goalsUi.goals.enabled }.joinToString(", ") { todayCopy.goalName(it) },
                todayFirst = goalsUi.tabs.todayFirst,
                todayVisible = goalsUi.tabs.todayVisible,
            )
            QhNavRow(
                title = todayCopy.myGoalsScreenTitle,
                description = goalsSummary.ifBlank { null },
                onClick = onOpenMyGoals,
                icon = Icons.Rounded.TrackChanges,
                iconTint = colors.primary,
            )
            QhRowDivider()
            QhNavRow(
                title = form.textAndFont,
                description = form.summary(settings.readingFontSize, translationSize, textStep),
                onClick = onOpenTextSize,
                icon = Icons.Rounded.TextFields,
                iconTint = colors.due,
            )
            QhRowDivider()
            QhValueRow(
                title = copy.language,
                value = language.nativeName(),
                onClick = onOpenLanguage,
                icon = Icons.Rounded.Language,
                iconTint = colors.primary,
            )
            QhRowDivider()
            QhValueRow(
                title = form.translationEdition,
                value = edition.name.of(language),
                onClick = onOpenTranslation,
                icon = Icons.Rounded.Translate,
                iconTint = colors.gold,
            )
        }

        // 2. Reading and sound. Each label says what happens when the switch is on.
        SettingsSection(form.sectionReadingSound, Modifier.staggeredEnter(1, stagger)) {
            SoundVoiceRows(language = language, reciterTitle = copy.reciter)
            QhRowDivider()
            QhSwitchRow(
                title = copy.translation,
                description = copy.translationDescription,
                checked = reader.showTranslation,
                onCheckedChange = { on -> viewModel.updateReaderPreferences { it.copy(showTranslation = on) } },
                icon = Icons.Rounded.Translate,
                iconTint = colors.primary,
            )
            QhRowDivider()
            QhSwitchRow(
                title = copy.highlightAyah,
                description = copy.highlightAyahDescription,
                checked = reader.highlightPlayingAyah,
                onCheckedChange = { on -> viewModel.updateReaderPreferences { it.copy(highlightPlayingAyah = on) } },
                icon = Icons.Rounded.Highlight,
                iconTint = colors.gold,
            )
            QhRowDivider()
            QhSwitchRow(
                title = copy.keepScreenOn,
                description = copy.keepScreenOnDescription,
                checked = keepScreenOn,
                onCheckedChange = viewModel::setKeepScreenOn,
                icon = Icons.Rounded.Visibility,
                iconTint = colors.learned,
            )
            QhRowDivider()
            QhSwitchRow(
                title = copy.autoplay,
                description = copy.autoplayDescription,
                checked = reader.autoplayOnOpen,
                onCheckedChange = { on -> viewModel.updateReaderPreferences { it.copy(autoplayOnOpen = on) } },
                icon = Icons.Rounded.PlayCircle,
                iconTint = colors.primary,
            )
            // Package J adds «Звук при выключенном экране» here (the step against battery saving); the room is left on purpose.
        }

        // 3. Reminders: the daily one, the seasonal ones, and the calendar (the Hijri correction), so it stays findable.
        ReminderSection(language = language, modifier = Modifier.staggeredEnter(2, stagger))
        SeasonSection(language = language, modifier = Modifier.staggeredEnter(2, stagger))
        SettingsSection(form.calendar, Modifier.staggeredEnter(2, stagger)) {
            val seasonCopy = rememberSeasonCopy(language)
            val hijriOffset by viewModel.hijriOffset.collectAsState()
            StepperRow(
                title = seasonCopy.hijriOffsetTitle,
                description = seasonCopy.hijriOffsetDescription,
                icon = Icons.Rounded.CalendarMonth,
                tint = colors.gold,
                value = hijriOffset,
                onDecrease = { viewModel.setHijriOffset(hijriOffset - 1) },
                onIncrease = { viewModel.setHijriOffset(hijriOffset + 1) },
                canDecrease = hijriOffset > HIJRI_OFFSET_RANGE.first,
                canIncrease = hijriOffset < HIJRI_OFFSET_RANGE.last,
                decreaseLabel = seasonCopy.hijriOffsetEarlier,
                increaseLabel = seasonCopy.hijriOffsetLater,
            )
        }

        // 4. The look: theme, palette, vibration, less motion.
        SettingsSection(form.sectionLook, Modifier.staggeredEnter(3, stagger)) {
            SettingsBlock(title = copy.theme, icon = Icons.Rounded.Contrast, tint = colors.gold) {
                ThemeSegments(
                    copy = copy,
                    selectedIndex = themeIndex,
                    onSelect = { index ->
                        when (index) {
                            0 -> themeSwitcher.switch(ThemeMode.LIGHT)
                            1 -> themeSwitcher.switch(ThemeMode.DARK)
                            else -> themeSwitcher.reveal { viewModel.setThemeFollowsSystem(true) }
                        }
                    },
                )
                // The palette is the second row of the same block.
                Text(text = copy.palette, style = QhTheme.type.callout, color = colors.inkSecondary)
                PaletteSwatches(
                    selected = palette,
                    onSelect = themeSwitcher::switchPalette,
                    labelOf = { copy.paletteLabel(it) },
                )
            }
            QhRowDivider()
            QhSwitchRow(
                title = copy.haptics,
                description = copy.hapticsDescription,
                checked = hapticsEnabled,
                onCheckedChange = { on ->
                    viewModel.setHapticsEnabled(on)
                    // The theme's own haptics are still off at this moment: let the person feel the new state.
                    if (on) hapticsDemo.perform(HapticKind.Success)
                },
                icon = Icons.Rounded.Vibration,
                iconTint = colors.primary,
            )
            QhRowDivider()
            QhSwitchRow(
                title = copy.reduceMotion,
                description = copy.reduceMotionDescription,
                checked = reduceMotion,
                onCheckedChange = viewModel::setReduceMotion,
                icon = Icons.Rounded.Animation,
                iconTint = colors.gold,
            )
        }

        // 5. Data: what is on the phone, the notes, the backup copy (a file the person keeps or sends, not a hidden copy).
        SettingsSection(
            title = copy.sectionData,
            modifier = Modifier.staggeredEnter(4, stagger),
            footnote = transfer.footnote,
        ) {
            DownloadsRow(language = language, onClick = onOpenDownloads)
            QhRowDivider()
            val analytics = remember(language) { analyticsCopy(language) }
            QhNavRow(
                title = analytics.notesRowTitle,
                description = analytics.notesRowBody,
                onClick = onOpenNotes,
                icon = Icons.Rounded.EditNote,
                iconTint = colors.gold,
            )
            QhRowDivider()
            QhNavRow(
                title = transfer.backupTitle,
                description = lastExportAt?.let { transfer.lastBackupLabel(it, System.currentTimeMillis()) }
                    ?: transfer.backupDescription,
                onClick = onOpenBackup,
                icon = Icons.Rounded.SaveAlt,
                iconTint = colors.primary,
                enabled = !transferBusy,
            )
        }

        // 6. Help: the catalog, the lesson in three steps, the tips again.
        SettingsSection(form.sectionHelp, Modifier.staggeredEnter(5, stagger)) {
            QhNavRow(
                title = form.featuresRow,
                description = form.featuresRowSubtitle,
                onClick = onOpenFeatures,
                icon = Icons.Rounded.GridView,
                iconTint = colors.primary,
            )
            QhRowDivider()
            QhNavRow(
                title = form.lessonHowRow,
                onClick = onOpenLessonIntro,
                icon = Icons.Rounded.School,
                iconTint = colors.gold,
            )
            QhRowDivider()
            QhNavRow(
                title = copy.showTipsAgain,
                description = copy.showTipsAgainDescription,
                onClick = {
                    hints.resetAll()
                    uiPrefs.resetFeatureIntros()
                    AppTelemetry.logEvent(AnalyticsEvents.TIPS_RESET)
                    toaster.show(copy.tipsWillShowAgain, ToastKind.Success)
                },
                icon = Icons.Rounded.Lightbulb,
                iconTint = colors.gold,
            )
        }

        // 7. Privacy and sources. Android keeps its analytics opt-out here.
        SettingsSection(form.sectionPrivacySources, Modifier.staggeredEnter(6, stagger)) {
            QhSwitchRow(
                title = trust.analyticsTitle,
                description = trust.analyticsDescription,
                checked = analyticsEnabled,
                onCheckedChange = viewModel::setAnalyticsEnabled,
                icon = Icons.Rounded.BarChart,
                iconTint = colors.learned,
            )
            QhRowDivider()
            QhNavRow(
                title = copy.privacyPolicy,
                description = trust.privacyRowDescription,
                onClick = onOpenPrivacy,
                icon = Icons.Rounded.PrivacyTip,
                iconTint = colors.gold,
            )
            QhRowDivider()
            QhNavRow(
                title = trust.sourcesRowTitle,
                description = trust.sourcesRowDescription,
                onClick = onOpenSources,
                icon = Icons.Rounded.Source,
                iconTint = colors.primary,
            )
        }

        // 8. About: the version once, and the rating.
        SettingsSection(copy.sectionAbout, Modifier.staggeredEnter(7, stagger)) {
            if (versionLabel.isNotEmpty()) {
                QhValueRow(
                    title = copy.version,
                    value = versionLabel,
                    icon = Icons.Rounded.Info,
                    iconTint = colors.primary,
                )
                QhRowDivider()
            }
            QhNavRow(
                title = copy.rateApp,
                description = copy.rateAppDescription,
                onClick = {
                    AppTelemetry.logEvent(AnalyticsEvents.RATE_APP_TAPPED)
                    if (!openStoreListing(context)) toaster.show(copy.storeUnavailable, ToastKind.Error)
                },
                icon = Icons.Rounded.ThumbUp,
                iconTint = colors.gold,
            )
        }
    }
}

/**
 * The settings icon in the header: the landing point of the home screen's shared gear. It is a pure
 * decoration, so it is drawn as a soft icon tile like the ones in the rows (not as a round button),
 * has no press behavior and is hidden from accessibility services.
 *
 * Only the gear flies (`SharedKeys.SettingsIcon`). The tile behind it is not shared: it fades in once the
 * gear has landed and fades out as soon as the way back starts, so no shape jumps in flight. The gear
 * leaves in ink and turns emerald together with the tile.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun HeaderGear() {
    val colors = QhTheme.colors
    val settled = rememberSharedSettled()
    val tile by animateFloatAsState(
        targetValue = if (settled) 1f else 0f,
        animationSpec = tween(QhMotion.Medium, delayMillis = if (settled) 40 else 0, easing = QhMotion.Emphasized),
        label = "settings-gear-tile",
    )
    Box(
        Modifier
            .size(QhSpacing.minTouch)
            .clearAndSetSemantics { },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(32.dp)
                .graphicsLayer { alpha = tile }
                .clip(QhTheme.shapes.sm)
                .background(colors.primary.copy(alpha = 0.14f)),
        )
        Icon(
            Icons.Rounded.Settings,
            contentDescription = null,
            tint = lerp(colors.ink, colors.primary, tile),
            modifier = Modifier
                .size(18.dp)
                .sharedElementKey(SharedKeys.SettingsIcon),
        )
    }
}

private fun SettingsCopy.paletteLabel(palette: ThemePalette): String = when (palette) {
    ThemePalette.FOREST -> paletteForest
    ThemePalette.SAND -> paletteSand
    ThemePalette.OCEAN -> paletteOcean
}

internal fun speedLabel(speed: Float): String {
    val whole = speed.toInt()
    return (if (speed == whole.toFloat()) whole.toString() else speed.toString()) + "×"
}

internal fun repeatLabel(count: Int): String =
    if (count == SurahReaderPreferences.RepeatForever) "∞" else "$count×"
