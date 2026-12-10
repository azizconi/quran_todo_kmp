package tj.app.quran_todo.ui.di

import tj.app.quran_todo.common.voice.VoiceAllowance
import androidx.lifecycle.SavedStateHandle
import kotlinx.coroutines.flow.MutableStateFlow
import org.koin.dsl.module
import tj.app.quran_todo.ui.ayah.AyahSheetViewModel
import tj.app.quran_todo.ui.known.KnownController
import tj.app.quran_todo.ui.bookmarks.BookmarksViewModel
import tj.app.quran_todo.ui.downloads.DownloadsViewModel
import tj.app.quran_todo.ui.player.PlayerViewModel
import tj.app.quran_todo.ui.feed.feedViewModel
import tj.app.quran_todo.ui.drill.DrillViewModel
import tj.app.quran_todo.ui.hifz.HifzViewModel
import tj.app.quran_todo.ui.home.HomeUiViewModel
import tj.app.quran_todo.season.DebugDay
import tj.app.quran_todo.season.IslamicCalendar
import tj.app.quran_todo.ui.khatm.KhatmViewModel
import tj.app.quran_todo.ui.lesson.LessonViewModel
import tj.app.quran_todo.ui.listen.ListenOldViewModel
import tj.app.quran_todo.ui.mushaf.MushafViewModel
import tj.app.quran_todo.ui.navigation.Dest
import tj.app.quran_todo.ui.notes.NotesViewModel
import tj.app.quran_todo.ui.onboarding.OnboardingViewModel
import tj.app.quran_todo.ui.plan.PlanViewModel
import tj.app.quran_todo.ui.progress.ProgressViewModel
import tj.app.quran_todo.ui.progress.analytics.AnalyticsViewModel
import tj.app.quran_todo.ui.quiz.QuizViewModel
import tj.app.quran_todo.ui.reader.ReaderViewModel
import tj.app.quran_todo.ui.reminder.ReminderController
import tj.app.quran_todo.ui.settings.SettingsViewModel
import tj.app.quran_todo.ui.similar.SimilarStore
import tj.app.quran_todo.ui.tafsir.TafsirViewModel
import tj.app.quran_todo.ui.translation.TranslationSearchViewModel
import tj.app.quran_todo.ui.today.DailyActivity
import tj.app.quran_todo.ui.today.MySurahsViewModel
import tj.app.quran_todo.ui.today.TodayViewModel
import tj.app.quran_todo.ui.update.UpdateWelcomeViewModel
import tj.app.quran_todo.common.i18n.LanguageStorage
import tj.app.quran_todo.common.settings.UserSettingsStorage
import tj.app.quran_todo.data.translation.StoredTranslationUpgrade
import tj.app.quran_todo.data.translation.TranslationChoice
import tj.app.quran_todo.data.translation.TranslationUpgradeSource
import tj.app.quran_todo.hifz.HifzRepository
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import tj.app.quran_todo.hifz.EpochDayTicker
import tj.app.quran_todo.hifz.schedule.LessonPlan

/**
 * Every view model of the UI layer as a Koin `factory`, with the same constructor arguments as `UiModules.kt` of the Android app. A
 * SwiftUI screen asks for its view model through `IosUi` and owns it until the screen goes away (no `koinViewModel`, no ViewModelStore
 * of an Android owner). The Android app keeps its own `viewModel { }` declarations in `UiModules.kt`.
 *
 * What a platform must bind before this module is used (the iOS ones are in `IosUiPlatformModule`):
 * `UiPrefs`, `BookmarkStore`, `TranslationVoice`, `PlaybackController`, `DownloadsService`, `TafsirChapters`, `MushafPageProvider`, `WordTimingsLoader`, `TransferFiles`,
 * `ReminderPlanner`, `StorageSpace`, `ListeningCache`, `HijriConverter`, `TodayPrefs`. The shared ones (`HomeViewModel`,
 * `SurahViewModel`, `HifzRepository`, `EpochDayTicker`, the DAOs) come from the common and iOS modules.
 */
val sharedUiModule = module {
    // The similar ayahs: one single, shared by the reader, the pages, the lesson and the quiz.
    single { SimilarStore(hifz = get(), home = get(), surahViewModel = get()) }
    // M4: the screen "Similar places in a juz / surah".
    single { tj.app.quran_todo.ui.similar.SimilarStudyStore(similar = get(), playback = get()) }
    // M5: the colours of the similar ayahs of a page.
    single { tj.app.quran_todo.ui.similar.SimilarColorStore(similar = get(), prefs = get()) }
    single { ReminderController(planner = get(), prefs = get()) }
    // The free daily voice check (UX26); iOS only: the voice engine is not on Android yet.
    single { VoiceAllowance(prefs = get()) }
    // Phase 2: what was done today (the goal rings) and the Today tab. `TodayPrefs` is bound by the platform next to `UiPrefs`.
    single {
        val ticker = get<EpochDayTicker>()
        DailyActivity(prefs = get(), today = { ticker.day.value }, ledger = get())
    }
    factory {
        TodayViewModel(
            hifz = get(),
            uiPrefs = get(),
            todayPrefs = get(),
            activity = get(),
            ticker = get(),
            home = get(),
            calendar = get(),
            reference = get(),
            debugDay = DebugDay.override,
        )
    }
    // Bulk "I know it" (docs/redesign/BULK_MARK_PLAN.md): one controller and one bar of "Undo" for every sheet that marks known ayahs.
    single { KnownController(hifz = get(), ticker = get()) }
    // Phase 4: the lists "Learning" / "Learned" behind the card "My surahs".
    factory { MySurahsViewModel(hifz = get(), home = get()) }

    factory { HomeUiViewModel(home = get(), uiPrefs = get(), playback = get(), hifz = get(), ticker = get()) }
    factory { feedViewModel() }
    // Stage 3: the one sheet of an ayah, the one player, and the list of bookmarks (`BookmarkStore` and `TranslationVoice` are bound by the platform).
    factory { params ->
        AyahSheetViewModel(
            surah = params.get<Int>(0),
            ayah = params.get<Int>(1),
            home = get(),
            surahViewModel = get(),
            quranText = get(),
            hifz = get(),
            ticker = get(),
            notes = get(),
            bookmarks = get(),
            similar = get(),
            uiPrefs = get(),
            known = get(),
        )
    }
    factory { PlayerViewModel(playback = get(), home = get(), quranText = get(), uiPrefs = get(), voice = get(), ledger = get()) }
    factory { BookmarksViewModel(store = get(), home = get(), uiPrefs = get(), reference = get()) }
    factory { TranslationSearchViewModel(repository = get(), downloads = get()) }
    factory { params ->
        TafsirViewModel(
            route = params.get<Dest.Tafsir>(),
            homeViewModel = get(),
            surahViewModel = get(),
            quranText = get(),
            reference = get(),
            uiPrefs = get(),
            store = get(),
            activity = get(),
        )
    }
    factory { PlanViewModel(hifz = get(), ticker = get(), home = get()) }
    factory { params ->
        ReaderViewModel(
            route = params.get<Dest.Reader>(),
            homeViewModel = get(),
            surahViewModel = get(),
            quranText = get(),
            ayahNoteDao = get(),
            uiPrefs = get(),
            playback = get(),
            hifz = get(),
            ticker = get(),
            wordTimings = get(),
            activity = get(),
        )
    }
    factory { params ->
        MushafViewModel(
            route = params.get<Dest.Mushaf>(),
            homeViewModel = get(),
            surahViewModel = get(),
            quranText = get(),
            ayahNoteDao = get(),
            uiPrefs = get(),
            playback = get(),
            hifz = get(),
            ticker = get(),
            store = get(),
            activity = get(),
        )
    }
    factory { params ->
        HifzViewModel(route = params.get<Dest.Reader>(), hifz = get(), ticker = get(), uiPrefs = get(), playback = get())
    }
    factory {
        LessonViewModel(hifz = get(), ticker = get(), home = get(), surahViewModel = get(), uiPrefs = get(), playback = get(), ledger = get())
    }
    factory {
        ListenOldViewModel(hifz = get(), ticker = get(), home = get(), surahViewModel = get(), uiPrefs = get(), playback = get())
    }
    factory { QuizViewModel(hifz = get(), home = get(), surahViewModel = get(), similar = get()) }
    factory {
        KhatmViewModel(
            debugDay = DebugDay.override,
            hijri = get<IslamicCalendar>().asConverter(),
            hifz = get(),
            ticker = get(),
            uiPrefs = get(),
            playback = get(),
            home = get(),
        )
    }
    factory { ProgressViewModel(home = get(), hifz = get(), ticker = get()) }
    factory { AnalyticsViewModel(home = get(), hifz = get(), ticker = get()) }
    factory { NotesViewModel(home = get(), dao = get()) }
    factory {
        SettingsViewModel(uiPrefs = get(), hifz = get(), io = get(), reminder = get(), bookmarks = get())
    }
    factory {
        DownloadsViewModel(
            manager = get(),
            hifz = get(),
            home = get(),
            uiPrefs = get(),
            quran = get(),
            hifzDao = get(),
            references = get(),
            cache = get(),
            space = get(),
        )
    }
    factory {
        DrillViewModel(hifz = get(), ticker = get(), home = get(), surahViewModel = get(), uiPrefs = get(), playback = get())
    }
    // The step and the choices of the onboarding live in a SavedStateHandle; SwiftUI keeps them in @SceneStorage if it wants to
    // survive a killed process, so a fresh handle is the default.
    factory { params ->
        OnboardingViewModel(
            handle = params.getOrNull<SavedStateHandle>() ?: SavedStateHandle(),
            home = get(),
            hifz = get(),
            ticker = get(),
            uiPrefs = get(),
            todayPrefs = get(),
        )
    }
    // Phase 5 (package K): the translation offer of the welcome. the source of what the migration did to the translation.
    single<TranslationUpgradeSource> {
        StoredTranslationUpgrade(
            choices = TranslationChoice.store,
            readPrevious = UserSettingsStorage::getTranslationPreviousV2Json,
            writePrevious = UserSettingsStorage::saveTranslationPreviousV2Json,
            language = { LanguageStorage.getSavedLanguage() ?: LanguageStorage.getDeviceLanguage() },
        )
    }
    // Phase 5: the welcome for people who updated.
    factory {
        val hifz = get<HifzRepository>()
        UpdateWelcomeViewModel(
            uiPrefs = get(),
            todayPrefs = get(),
            hasPlan = hifz.plan().map { it != null }.catch { emit(false) },
            hasKhatm = hifz.khatm().map { it != null }.catch { emit(false) },
            translation = get(),
            lessonMinutes = hifz.lesson(get<EpochDayTicker>().day).map<LessonPlan, Int?> { it.totalMinutes.takeIf { m -> m > 0 } }.catch { emit(null) },
        )
    }
}
