package tj.app.quran_todo.ui.settings

import android.content.ActivityNotFoundException
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Highlight
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Source
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.activity.compose.BackHandler
import tj.app.quran_todo.season.SeasonNotifyController
import tj.app.quran_todo.season.SeasonNotifyKind
import tj.app.quran_todo.ui.i18n.rememberSeasonUiCopy
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.annotation.KoinExperimentalAPI
import tj.app.quran_todo.ayahnotif.AyahNotifSection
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
import tj.app.quran_todo.common.theme.ThemePalette
import tj.app.quran_todo.data.translation.TranslationChoice
import tj.app.quran_todo.hifz.backup.BackupFormat
import tj.app.quran_todo.ui.about.AboutScaffold
import tj.app.quran_todo.ui.bookmarks.Bookmark
import tj.app.quran_todo.ui.components.LocalToaster
import tj.app.quran_todo.ui.components.QhNavRow
import tj.app.quran_todo.ui.components.QhRowDivider
import tj.app.quran_todo.ui.components.QhSwitchRow
import tj.app.quran_todo.ui.components.QhValueRow
import tj.app.quran_todo.ui.components.ToastKind
import tj.app.quran_todo.ui.features.FeatureDetailSheet
import tj.app.quran_todo.ui.features.FeatureId
import tj.app.quran_todo.ui.haptics.HapticKind
import tj.app.quran_todo.ui.haptics.rememberHaptics
import tj.app.quran_todo.ui.i18n.SettingsCopy
import tj.app.quran_todo.ui.i18n.analyticsCopy
import tj.app.quran_todo.ui.i18n.rememberConsentCopy
import tj.app.quran_todo.ui.i18n.rememberSeasonCopy
import tj.app.quran_todo.ui.i18n.rememberSettingsCopy
import tj.app.quran_todo.ui.i18n.rememberSettingsHubCopy
import tj.app.quran_todo.ui.i18n.rememberTrustCopy
import tj.app.quran_todo.ui.motion.LocalReducedMotion
import tj.app.quran_todo.ui.motion.rememberThemeSwitcher
import tj.app.quran_todo.ui.reminder.ReminderSection
import tj.app.quran_todo.ui.season.SeasonSection
import tj.app.quran_todo.ui.state.HIJRI_OFFSET_RANGE
import tj.app.quran_todo.ui.state.HifzHintMode
import tj.app.quran_todo.ui.state.ReaderLayout
import tj.app.quran_todo.ui.state.UiPrefs
import tj.app.quran_todo.ui.theme.QhTheme
import tj.app.quran_todo.ui.translation.TranslationSheet
import tj.app.quran_todo.ui.translation.rememberChosenEdition

// The pages of the Settings tab (one tap under its root, `Dest.SettingsPage`). Every row of the old long list lives on one of them;
// the rows are the same components, only grouped by what the person comes for.

/** «Чтение и перевод»: the translation, the reciter and the sound, what the reader does while it plays. */
@OptIn(KoinExperimentalAPI::class)
@Composable
internal fun SettingsReadingPage(onBack: () -> Unit) {
    val viewModel = koinViewModel<SettingsViewModel>()
    val language = LocalAppLanguage.current
    val copy = rememberSettingsCopy(language)
    val hub = rememberSettingsHubCopy()
    val colors = QhTheme.colors
    val form = copy.form
    val reader by viewModel.readerPreferences.collectAsState()
    val keepScreenOn by viewModel.keepScreenOn.collectAsState()
    val edition = rememberChosenEdition(language)
    var translationSheet by remember { mutableStateOf(false) }

    AboutScaffold(title = hub.rowReading, backLabel = copy.native.back, onBack = onBack) {
        SettingsSection(null) {
            QhValueRow(
                title = form.translationEdition,
                value = edition.name.of(language),
                onClick = { translationSheet = true },
                icon = Icons.Rounded.Translate,
                iconTint = colors.gold,
            )
            QhRowDivider()
            QhSwitchRow(
                title = copy.translation,
                checked = reader.showTranslation,
                onCheckedChange = { on -> viewModel.updateReaderPreferences { it.copy(showTranslation = on) } },
                icon = Icons.Rounded.Translate,
                iconTint = colors.primary,
            )
        }
        // Each label says what happens when the switch is on.
        SettingsSection(form.sectionReadingSound) {
            SoundVoiceRows(language = language, reciterTitle = copy.reciter)
            QhRowDivider()
            QhSwitchRow(
                title = copy.highlightAyah,
                checked = reader.highlightPlayingAyah,
                onCheckedChange = { on -> viewModel.updateReaderPreferences { it.copy(highlightPlayingAyah = on) } },
                icon = Icons.Rounded.Highlight,
                iconTint = colors.gold,
            )
            QhRowDivider()
            QhSwitchRow(
                title = copy.keepScreenOn,
                checked = keepScreenOn,
                onCheckedChange = viewModel::setKeepScreenOn,
                icon = Icons.Rounded.Visibility,
                iconTint = colors.learned,
            )
            QhRowDivider()
            QhSwitchRow(
                title = copy.autoplay,
                checked = reader.autoplayOnOpen,
                onCheckedChange = { on -> viewModel.updateReaderPreferences { it.copy(autoplayOnOpen = on) } },
                icon = Icons.Rounded.PlayCircle,
                iconTint = colors.primary,
            )
        }
    }
    if (translationSheet) TranslationSheet(onDismiss = { translationSheet = false })
}

/** «Текст и оформление»: the text size screen, the language, the theme and palette, vibration, less motion. */
@OptIn(KoinExperimentalAPI::class, ExperimentalMaterial3Api::class)
@Composable
internal fun SettingsLookPage(onBack: () -> Unit, onOpenTextSize: () -> Unit) {
    val viewModel = koinViewModel<SettingsViewModel>()
    val language = LocalAppLanguage.current
    val setLanguage = LocalAppLanguageSetter.current
    val copy = rememberSettingsCopy(language)
    val hub = rememberSettingsHubCopy()
    val colors = QhTheme.colors
    val form = copy.form
    val reduced = LocalReducedMotion.current
    val scope = rememberCoroutineScope()
    val settings = LocalAppSettings.current
    val themeMode = LocalThemeMode.current
    val palette = LocalThemePalette.current
    val themeSwitcher = rememberThemeSwitcher()
    val uiPrefs = koinInject<UiPrefs>()
    val textStep by uiPrefs.uiTextStep.collectAsState()
    val translationSize by viewModel.translationTextSize.collectAsState()
    val hapticsEnabled by viewModel.hapticsEnabled.collectAsState()
    val followsSystem by viewModel.themeFollowsSystem.collectAsState()
    val hapticsDemo = rememberHaptics(enabled = true)
    var languageSheet by remember { mutableStateOf(false) }
    val themeIndex = when {
        followsSystem -> 2
        themeMode == ThemeMode.DARK -> 1
        else -> 0
    }

    AboutScaffold(title = hub.rowLook, backLabel = copy.native.back, onBack = onBack) {
        SettingsSection(null) {
            QhNavRow(
                title = form.textAndFont,
                onClick = onOpenTextSize,
                icon = Icons.Rounded.TextFields,
                iconTint = colors.due,
            )
            QhRowDivider()
            QhValueRow(
                title = copy.language,
                value = language.nativeName(),
                onClick = { languageSheet = true },
                icon = Icons.Rounded.Language,
                iconTint = colors.primary,
            )
        }
        SettingsSection(null) {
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
                checked = hapticsEnabled,
                onCheckedChange = { on ->
                    viewModel.setHapticsEnabled(on)
                    // The theme's own haptics are still off at this moment: let the person feel the new state.
                    if (on) hapticsDemo.perform(HapticKind.Success)
                },
                icon = Icons.Rounded.Vibration,
                iconTint = colors.primary,
            )
        }
    }

    if (languageSheet) {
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
                }.invokeOnCompletion { languageSheet = false }
            },
            onDismiss = { languageSheet = false },
            sheetState = sheetState,
        )
    }
}

/** «Напоминания»: the daily lesson reminder, the ayah notifications, the seasons, the Hijri correction. */
@OptIn(KoinExperimentalAPI::class)
@Composable
internal fun SettingsRemindersPage(onBack: () -> Unit) {
    val viewModel = koinViewModel<SettingsViewModel>()
    val language = LocalAppLanguage.current
    val copy = rememberSettingsCopy(language)
    val hub = rememberSettingsHubCopy()
    val colors = QhTheme.colors
    val seasonCopy = rememberSeasonCopy(language)
    val hijriOffset by viewModel.hijriOffset.collectAsState()
    val seasonUi = rememberSeasonUiCopy(language)
    val seasonNotify = koinInject<SeasonNotifyController>()
    val seasonOn by seasonNotify.notify.collectAsState()
    // The five seasonal switches live one level down, on this same route (no new destination).
    var seasonal by rememberSaveable { mutableStateOf(false) }
    BackHandler(enabled = seasonal) { seasonal = false }

    if (seasonal) {
        AboutScaffold(title = seasonUi.settingsTitle, backLabel = copy.native.back, onBack = { seasonal = false }) {
            SeasonSection(language = language)
        }
        return
    }

    AboutScaffold(title = hub.rowReminders, backLabel = copy.native.back, onBack = onBack) {
        ReminderSection(language = language)
        AyahNotifSection(language = language)
        SettingsSection(null) {
            QhValueRow(
                title = seasonUi.settingsTitle,
                value = if (seasonOn.isEmpty()) hub.off else SeasonNotifyKind.entries.filter { it in seasonOn }.joinToString(", ") { seasonUi.notifyLabel(it) },
                onClick = { seasonal = true },
                icon = Icons.Rounded.CalendarMonth,
                iconTint = colors.primary,
            )
        }
        SettingsSection(null) {
            StepperRow(
                title = seasonCopy.hijriOffsetTitle,
                description = null,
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
    }
}

/**
 * «Данные и копия»: what is on the phone, the notes, the backup copy (a file the person keeps or sends, not a hidden copy) and the
 * switch of the anonymous statistics. The pickers, the import and its settings live here.
 */
@OptIn(KoinExperimentalAPI::class, ExperimentalMaterial3Api::class)
@Composable
internal fun SettingsDataPage(onBack: () -> Unit, onOpenDownloads: () -> Unit, onOpenNotes: () -> Unit) {
    val viewModel = koinViewModel<SettingsViewModel>()
    val language = LocalAppLanguage.current
    val setLanguage = LocalAppLanguageSetter.current
    val setFontStyle = LocalReadingFontStyleSetter.current
    val settings = LocalAppSettings.current
    val setSettings = LocalAppSettingsSetter.current
    val toaster = LocalToaster.current
    val context = LocalContext.current
    val copy = rememberSettingsCopy(language)
    val hub = rememberSettingsHubCopy()
    val consent = rememberConsentCopy(language)
    val transfer = copy.transfer
    val colors = QhTheme.colors
    val latestCopy by rememberUpdatedState(copy)
    val latestSettings by rememberUpdatedState(settings)
    var backupSheet by remember { mutableStateOf(false) }

    // The system pickers. The result goes to the ViewModel, which reads, checks and writes off the main thread.
    val saveLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument(BackupFormat.MIME_TYPE),
    ) { uri -> viewModel.exportToFile(uri?.toString()) }
    val openLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri -> viewModel.importFrom(uri?.toString()) }

    val importPrompt by viewModel.importPrompt.collectAsState()
    val analyticsEnabled by viewModel.analyticsEnabled.collectAsState()
    val lastExportAt by viewModel.lastExportAt.collectAsState()
    val transferBusy by viewModel.transferBusy.collectAsState()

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

    AboutScaffold(title = hub.rowData, backLabel = copy.native.back, onBack = onBack) {
        SettingsSection(title = null) {
            DownloadsRow(language = language, onClick = onOpenDownloads)
            QhRowDivider()
            val analytics = remember(language) { analyticsCopy(language) }
            QhNavRow(
                title = analytics.notesRowTitle,
                onClick = onOpenNotes,
                icon = Icons.Rounded.EditNote,
                iconTint = colors.gold,
            )
            QhRowDivider()
            QhNavRow(
                title = transfer.backupTitle,
                description = lastExportAt?.let { transfer.lastBackupLabel(it, System.currentTimeMillis()) },
                onClick = { backupSheet = true },
                icon = Icons.Rounded.SaveAlt,
                iconTint = colors.primary,
                enabled = !transferBusy,
            )
        }
        SettingsSection(null) {
            // Android keeps its analytics opt-out here, with the line about crash reports.
            QhSwitchRow(
                title = consent.toggle,
                description = consentDescription(consent, language),
                checked = analyticsEnabled,
                onCheckedChange = viewModel::setAnalyticsEnabled,
                icon = Icons.Rounded.BarChart,
                iconTint = colors.learned,
            )
        }
    }

    if (backupSheet) {
        BackupSheet(
            copy = copy,
            onSave = { saveLauncher.launch(BackupFormat.fileName(System.currentTimeMillis())) },
            onShare = viewModel::exportForShare,
            onRestore = { openLauncher.launch(arrayOf(BackupFormat.MIME_TYPE, "*/*")) },
            onDismiss = { backupSheet = false },
        )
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

/** «О приложении»: the features, how the lesson works, the sources and licenses, the privacy policy, the rating, the version. */
@Composable
internal fun SettingsAboutPage(
    onBack: () -> Unit,
    onOpenFeatures: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenSources: () -> Unit,
) {
    val language = LocalAppLanguage.current
    val copy = rememberSettingsCopy(language)
    val hub = rememberSettingsHubCopy()
    val trust = rememberTrustCopy(language)
    val colors = QhTheme.colors
    val context = LocalContext.current
    val toaster = LocalToaster.current
    val versionLabel = remember { appVersionLabel(context) }
    var lessonIntro by remember { mutableStateOf(false) }

    AboutScaffold(title = hub.rowAbout, backLabel = copy.native.back, onBack = onBack) {
        SettingsSection(null) {
            QhNavRow(
                title = hub.featuresPageTitle,
                description = hub.featuresRowDescription,
                onClick = onOpenFeatures,
                icon = Icons.Rounded.GridView,
                iconTint = colors.gold,
            )
            QhRowDivider()
            QhNavRow(
                title = copy.form.lessonHowRow,
                onClick = { lessonIntro = true },
                icon = Icons.Rounded.School,
                iconTint = colors.gold,
            )
            QhRowDivider()
            QhNavRow(
                title = copy.privacyPolicy,
                onClick = onOpenPrivacy,
                icon = Icons.Rounded.PrivacyTip,
                iconTint = colors.gold,
            )
            QhRowDivider()
            QhNavRow(
                title = trust.sourcesRowTitle,
                onClick = onOpenSources,
                icon = Icons.Rounded.Source,
                iconTint = colors.primary,
            )
            QhRowDivider()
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
                onClick = {
                    AppTelemetry.logEvent(AnalyticsEvents.RATE_APP_TAPPED)
                    if (!openStoreListing(context)) toaster.show(copy.storeUnavailable, ToastKind.Error)
                },
                icon = Icons.Rounded.ThumbUp,
                iconTint = colors.gold,
            )
        }
    }
    if (lessonIntro) FeatureDetailSheet(id = FeatureId.LESSON, onDismiss = { lessonIntro = false })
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
