package tj.app.quran_todo.ui.di

import org.koin.android.ext.koin.androidContext
import org.koin.compose.viewmodel.dsl.viewModel
import org.koin.dsl.bind
import org.koin.dsl.module
import tj.app.quran_todo.common.audio.TranslationVoice
import tj.app.quran_todo.ui.ayah.AyahSheetViewModel
import tj.app.quran_todo.ui.bookmarks.BookmarkStore
import tj.app.quran_todo.ui.bookmarks.BookmarksViewModel
import tj.app.quran_todo.common.analytics.usageAnalyticsModule
import tj.app.quran_todo.ui.player.PlayerViewModel
import tj.app.quran_todo.ui.player.installTranslationInterlude
import tj.app.quran_todo.ui.playback.TtsTranslationVoice
import tj.app.quran_todo.ui.downloads.DownloadsService
import tj.app.quran_todo.common.audio.AudioCacheStorage
import tj.app.quran_todo.common.audio.timing.WordTimingsStore
import tj.app.quran_todo.ui.downloads.AndroidStorageSpace
import tj.app.quran_todo.ui.downloads.DownloadsManager
import tj.app.quran_todo.ui.mushaf.data.MushafPageStore
import tj.app.quran_todo.ui.platform.SharedPreferencesStore
import tj.app.quran_todo.ui.reminder.ReminderController
import tj.app.quran_todo.ui.tafsir.TafsirStore
import tj.app.quran_todo.ui.downloads.DownloadsViewModel
import tj.app.quran_todo.ui.feed.feedViewModel
import tj.app.quran_todo.ui.translation.TranslationSearchViewModel
import tj.app.quran_todo.ui.drill.DrillViewModel
import tj.app.quran_todo.ui.hifz.HifzViewModel
import tj.app.quran_todo.ui.home.HomeUiViewModel
import tj.app.quran_todo.ui.lesson.LessonViewModel
import tj.app.quran_todo.ui.khatm.khatmUiModule
import tj.app.quran_todo.ui.season.seasonUiModule
import tj.app.quran_todo.ui.banners.bannerUiModule
import tj.app.quran_todo.ui.listen.ListenOldViewModel
import tj.app.quran_todo.ui.mushaf.MushafViewModel
import tj.app.quran_todo.ui.navigation.Dest
import tj.app.quran_todo.ui.onboarding.OnboardingViewModel
import tj.app.quran_todo.ui.plan.PlanViewModel
import tj.app.quran_todo.ui.playback.createPlaybackController
import tj.app.quran_todo.ui.notes.NotesViewModel
import tj.app.quran_todo.ui.progress.ProgressViewModel
import tj.app.quran_todo.ui.progress.analytics.AnalyticsViewModel
import tj.app.quran_todo.ui.quiz.QuizViewModel
import tj.app.quran_todo.ui.reader.ReaderViewModel
import tj.app.quran_todo.ui.settings.SettingsViewModel
import tj.app.quran_todo.ui.similar.SimilarStore
import tj.app.quran_todo.ui.settings.TransferIo
import tj.app.quran_todo.ui.state.UiPrefs
import tj.app.quran_todo.ui.tafsir.TafsirViewModel
import tj.app.quran_todo.ui.today.DailyActivity
import tj.app.quran_todo.ui.today.MySurahsViewModel
import tj.app.quran_todo.ui.today.TodayPrefs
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
import tj.app.quran_todo.season.DebugDay

/**
 * One Koin module per feature (docs/redesign/ANDROID_REDESIGN.md, 4.2). Phase 1/2 tasks register the
 * Android ViewModels of their feature in the module they own; the modules are wired in
 * `QuranTodoApplication.startKoin` through [uiModules].
 */
val homeUiModule = module {
    // The hifz repository and the day ticker are Koin singles of the common module: injected, never via koinViewModel.
    viewModel {
        HomeUiViewModel(
            home = get(),
            uiPrefs = get(),
            playback = get(),
            hifz = get(),
            ticker = get(),
        )
    }
    // One TafsirViewModel per Dest.Tafsir back stack entry (the commentary of an ayah, task F4b); the shared view models and the
    // reference repository come in through the constructor.
    viewModel { params ->
        TafsirViewModel(
            route = params.get<Dest.Tafsir>(),
            homeViewModel = get(),
            surahViewModel = get(),
            quranText = get(),
            reference = get(),
            uiPrefs = get(),
            store = TafsirStore.shared,
            activity = get(),
        )
    }
}

val planUiModule = module {
    // "My plan": a draft of the plan over the shared HifzRepository; HomeViewModel only supplies the surah names.
    viewModel { PlanViewModel(hifz = get(), ticker = get(), home = get()) }
}

val readerUiModule = module {
    // One ReaderViewModel per Dest.Reader back stack entry; the shared view models come in through Koin.
    viewModel { params ->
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
            wordTimings = WordTimingsStore.shared,
            activity = get(),
        )
    }
}

val mushafUiModule = module {
    // One MushafViewModel per Dest.Mushaf back stack entry (the pages as a mushaf, task F3a); the shared Home and Surah view models, the
    // HifzRepository and the ticker are singletons that come in through the constructor, never through koinViewModel.
    viewModel { params ->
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
            store = MushafPageStore.shared,
            activity = get(),
        )
    }
}

val hifzUiModule = module {
    // One HifzViewModel ("Check yourself") per Dest.Reader back stack entry, next to its ReaderViewModel; the
    // HifzRepository and the day ticker are Koin singletons that come in through the constructor.
    viewModel { params ->
        HifzViewModel(
            route = params.get<Dest.Reader>(),
            hifz = get(),
            ticker = get(),
            uiPrefs = get(),
            playback = get(),
        )
    }
}

val lessonUiModule = module {
    // The lesson of the day. The shared Home/Surah view models, the HifzRepository and the ticker are singletons that
    // come in through the constructor (never koinViewModel for them).
    viewModel {
        LessonViewModel(
            hifz = get(),
            ticker = get(),
            home = get(),
            surahViewModel = get(),
            uiPrefs = get(),
            playback = get(),
            ledger = get(),
        )
    }
}

val listenUiModule = module {
    // "Listen to the old": the queue lives in the shared PlaybackController; this view model only reads the lesson and writes the
    // "listened" records through the HifzRepository (singletons come in through the constructor, never koinViewModel).
    viewModel {
        ListenOldViewModel(
            hifz = get(),
            ticker = get(),
            home = get(),
            surahViewModel = get(),
            uiPrefs = get(),
            playback = get(),
        )
    }
}

val quizUiModule = module {
    // The quiz "Check": the covered ayahs come from the HifzRepository, the text and the names from the shared view models (singletons,
    // injected through the constructor, never koinViewModel). It writes only the difficult marks (markHard), never the review log.
    viewModel { QuizViewModel(hifz = get(), home = get(), surahViewModel = get(), similar = get()) }
}

val similarUiModule = module {
    // The similar ayahs (task F6): the index of files/quran/similar.tsv, what is memorized and the state of the sheet "Similar verses" are
    // one single, shared by the reader, the pages, the lesson and the quiz. The shared view models come in through the constructor.
    single { SimilarStore(hifz = get(), home = get(), surahViewModel = get()) }
    // M4: the screen "Similar places in a juz / surah" (same declaration as sharedUiModule).
    single { tj.app.quran_todo.ui.similar.SimilarStudyStore(similar = get(), playback = get()) }
    // M5: the colours of the similar ayahs of a page.
    single { tj.app.quran_todo.ui.similar.SimilarColorStore(similar = get(), prefs = get()) }
}

val progressUiModule = module {
    // The progress is read from the HifzRepository (a Koin single of the common module), the day comes from the EpochDayTicker; the
    // shared HomeViewModel only supplies the names of the surahs. None of them is ever put into a ViewModelStore.
    viewModel { ProgressViewModel(home = get(), hifz = get(), ticker = get()) }
}

val analyticsUiModule = module {
    // The detailed analytics and "My notes" (task F5a): the HifzRepository, the day ticker, the notes DAO and the shared HomeViewModel
    // (names only) come in through Koin singletons, never through koinViewModel.
    viewModel { AnalyticsViewModel(home = get(), hifz = get(), ticker = get()) }
    viewModel { NotesViewModel(home = get(), dao = get()) }
}

val settingsUiModule = module {
    // The HifzRepository comes in through Koin; the files of "Transfer and backup" through TransferIo.
    viewModel { SettingsViewModel(
            uiPrefs = get(),
            hifz = get(),
            io = TransferIo(androidContext()),
            reminder = ReminderController(androidContext(), get<UiPrefs>()),
            bookmarks = get(),
        ) }
}

val feedUiModule = module {
    // The translation feed (task L): the text comes from the shared HomeViewModel and the translation repository, the plan from the HifzRepository.
    viewModel { feedViewModel() }
}

val readingUiModule = module {
    // Stage 3: the bookmarks live on the device (the file of UiPrefs); the one sheet of an ayah, the one player and the list of bookmarks.
    single { BookmarkStore(SharedPreferencesStore(androidContext(), UiPrefs.PREFS_NAME)) }
    single<TranslationVoice> { TtsTranslationVoice(androidContext()) }
    // Bulk «Знаю наизусть»: Android does not load `sharedUiModule`, so the controller of its bar «Отменить» is bound here.
    single { tj.app.quran_todo.ui.known.KnownController(hifz = get(), ticker = get(), clock = System::currentTimeMillis) }
    viewModel { params ->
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
    viewModel { PlayerViewModel(playback = get(), home = get(), quranText = get(), uiPrefs = get(), voice = get(), ledger = get()) }
    viewModel { BookmarksViewModel(store = get(), home = get(), uiPrefs = get(), reference = get()) }
}

val downloadsUiModule = module {
    // The queue, the files and the work scheduler of "Downloads and storage" are one single, shared with the worker (which finds it
    // through Koin when WorkManager starts it). The shared Home view model (names of surahs), the HifzRepository (the plan), the
    // text of the Quran and its metrics come in through the constructor, never through koinViewModel.
    single { DownloadsManager.create(androidContext()) } bind DownloadsService::class
    viewModel {
        DownloadsViewModel(
            manager = get(),
            hifz = get(),
            home = get(),
            uiPrefs = get(),
            quran = get(),
            hifzDao = get(),
            references = get(),
            cache = AudioCacheStorage.shared,
            space = AndroidStorageSpace,
        )
    }
    // The search "In translation" of the home screen (F4a): over the stored edition; its download is a request of the same queue.
    viewModel { TranslationSearchViewModel(repository = get(), downloads = get()) }
}

val drillUiModule = module {
    // The drill of the difficult ayahs: the shared Home/Surah view models, the HifzRepository and the ticker come in through the constructor.
    viewModel {
        DrillViewModel(
            hifz = get(),
            ticker = get(),
            home = get(),
            surahViewModel = get(),
            uiPrefs = get(),
            playback = get(),
        )
    }
}

val onboardingUiModule = module {
    // The onboarding v2 keeps its step and its choices in the SavedStateHandle (a killed process continues from the same step). The
    // handle is the parameter (see OnboardingViewModelFactory); the shared HomeViewModel, HifzRepository and the day ticker are
    // singletons that come in through the constructor.
    viewModel { params ->
        OnboardingViewModel(
            handle = params.get(),
            home = get(),
            hifz = get(),
            ticker = get(),
            uiPrefs = get(),
            todayPrefs = get(),
        )
    }
}

val updateWelcomeUiModule = module {
    // Phase 5 (package K): the source of what the migration did to the translation.
    single<TranslationUpgradeSource> {
        StoredTranslationUpgrade(
            choices = TranslationChoice.store,
            readPrevious = UserSettingsStorage::getTranslationPreviousV2Json,
            writePrevious = UserSettingsStorage::saveTranslationPreviousV2Json,
            language = { LanguageStorage.getSavedLanguage() ?: LanguageStorage.getDeviceLanguage() },
        )
    }
    // The welcome for people who updated (decision 18): the goals come from the older version's plan and reading plan.
    viewModel {
        val hifz = get<HifzRepository>()
        UpdateWelcomeViewModel(
            uiPrefs = get(),
            todayPrefs = get(),
            hasPlan = hifz.plan().map { it != null }.catch { emit(false) },
            hasKhatm = hifz.khatm().map { it != null }.catch { emit(false) },
            translation = get(),
            lessonMinutes = hifz.lesson(get<EpochDayTicker>().day).map<LessonPlan, Int?> { it.totalMinutes.takeIf { m -> m > 0 } }.catch { emit(null) },
            // The goals are derived from the plan: wait for the one-time import of the old progress, or a plan that is still being
            // imported reads as "no plan" and Memorize would be dropped.
            ready = tj.app.quran_todo.HifzStartup.importDone,
        )
    }
}

val todayUiModule = module {
    // The Today tab (phase 2): the settings and what was done today are singles (the readers write the activity), the view model
    // reads them. The shared view models, the hifz repository and the ticker come in through Koin, never koinViewModel.
    single { TodayPrefs(SharedPreferencesStore(androidContext(), UiPrefs.PREFS_NAME)) }
    single {
        val ticker = get<EpochDayTicker>()
        DailyActivity(prefs = get(), today = { ticker.day.value }, ledger = get())
    }
    viewModel {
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
    // Phase 4: the lists "Learning" / "Learned" behind the card "My surahs".
    viewModel { MySurahsViewModel(hifz = get(), home = get()) }
}

/** App-wide singletons shared by all screens. */
val appUiModule = module {
    single { UiPrefs(SharedPreferencesStore(androidContext(), UiPrefs.PREFS_NAME)) }
    single { createPlaybackController(androidContext(), get<UiPrefs>()).also { installTranslationInterlude(it) } }
}

val uiModules = listOf(
    appUiModule,
    usageAnalyticsModule { SharedPreferencesStore(androidContext(), UiPrefs.PREFS_NAME) },
    todayUiModule,
    homeUiModule,
    planUiModule,
    readerUiModule,
    mushafUiModule,
    hifzUiModule,
    lessonUiModule,
    listenUiModule,
    khatmUiModule,
    seasonUiModule,
    bannerUiModule,
    quizUiModule,
    similarUiModule,
    progressUiModule,
    analyticsUiModule,
    settingsUiModule,
    downloadsUiModule,
    feedUiModule,
    readingUiModule,
    drillUiModule,
    onboardingUiModule,
    updateWelcomeUiModule,
)
