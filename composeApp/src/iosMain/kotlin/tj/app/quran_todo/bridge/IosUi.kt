package tj.app.quran_todo.bridge

import tj.app.quran_todo.common.voice.VoiceAllowance
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.koin.core.parameter.parametersOf
import org.koin.mp.KoinPlatform
import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.common.i18n.LanguageStorage
import tj.app.quran_todo.hifz.HifzRepository
import tj.app.quran_todo.hifz.EpochDayTicker
import tj.app.quran_todo.ui.state.HomeViewModel
import tj.app.quran_todo.ui.state.SurahViewModel
import tj.app.quran_todo.ui.ayah.AyahSheetViewModel
import tj.app.quran_todo.ui.bookmarks.BookmarkStore
import tj.app.quran_todo.ui.bookmarks.BookmarksViewModel
import tj.app.quran_todo.ui.downloads.DownloadsViewModel
import tj.app.quran_todo.ui.player.PlayerViewModel
import tj.app.quran_todo.ui.drill.DrillViewModel
import tj.app.quran_todo.ui.feed.FeedViewModel
import tj.app.quran_todo.ui.hifz.HifzViewModel
import tj.app.quran_todo.ui.home.HomeUiViewModel
import tj.app.quran_todo.season.IslamicCalendar
import tj.app.quran_todo.season.RamadanViewModel
import tj.app.quran_todo.season.SeasonCardViewModel
import tj.app.quran_todo.season.SeasonNotifyController
import tj.app.quran_todo.season.SeasonPrefs
import tj.app.quran_todo.season.SeasonSurahNames
import tj.app.quran_todo.ui.khatm.KhatmViewModel
import tj.app.quran_todo.ui.lesson.LessonViewModel
import tj.app.quran_todo.ui.listen.ListenOldViewModel
import tj.app.quran_todo.ui.mushaf.MushafViewModel
import tj.app.quran_todo.ui.navigation.Dest
import tj.app.quran_todo.ui.notes.NotesViewModel
import tj.app.quran_todo.ui.onboarding.OnboardingViewModel
import tj.app.quran_todo.ui.plan.PlanViewModel
import tj.app.quran_todo.ui.playback.PlaybackController
import tj.app.quran_todo.ui.playback.ReciterPreview
import tj.app.quran_todo.ui.progress.ProgressViewModel
import tj.app.quran_todo.ui.progress.analytics.AnalyticsViewModel
import tj.app.quran_todo.ui.quiz.QuizViewModel
import tj.app.quran_todo.ui.reader.ReaderViewModel
import tj.app.quran_todo.ui.settings.SettingsViewModel
import tj.app.quran_todo.ui.similar.SimilarStore
import tj.app.quran_todo.ui.state.UiPrefs
import tj.app.quran_todo.ui.tafsir.TafsirViewModel
import tj.app.quran_todo.ui.today.MySurahsViewModel
import tj.app.quran_todo.ui.today.TodayPrefs
import tj.app.quran_todo.ui.today.TodayViewModel
import tj.app.quran_todo.ui.translation.TranslationSearchViewModel
import tj.app.quran_todo.ui.update.UpdateWelcomeViewModel
import kotlin.reflect.KClass

/**
 * The door of the SwiftUI app into the shared UI layer: one function per view model, resolved from Koin, and the shared singletons
 * the screens read. Koin must be started first (`InitKoinIos()`).
 *
 * A view model lives as long as its screen: a SwiftUI view makes it in `onAppear` / a `@State` initializer and calls [clear] when it
 * goes away, which runs `onCleared()` and cancels `viewModelScope`, exactly as the back stack entry does on Android. Call everything
 * on the main thread. The shared singletons ([homeViewModel], [surahViewModel], [playback], [uiPrefs], [hifz], [ticker], [similar])
 * are never cleared.
 */
object IosUi {
    private val koin get() = KoinPlatform.getKoin()

    // -- view models --------------------------------------------------------------------------------------------------

    private val stores = HashMap<ViewModel, ViewModelStore>()

    private fun <T : ViewModel> create(type: KClass<T>, make: () -> T): T {
        val store = ViewModelStore()
        val factory = viewModelFactory { addInitializer(type) { make() } }
        val created = ViewModelProvider.create(store, factory)[type]
        stores[created] = store
        return created
    }

    /** Ends the life of [viewModel]: `onCleared()` runs and its coroutines are cancelled. Safe to call twice. */
    fun clear(viewModel: ViewModel) {
        stores.remove(viewModel)?.clear()
    }

    fun home(): HomeUiViewModel = create(HomeUiViewModel::class) { koin.get() }
    fun reader(route: Dest.Reader): ReaderViewModel = create(ReaderViewModel::class) { koin.get { parametersOf(route) } }
    fun mushaf(route: Dest.Mushaf): MushafViewModel = create(MushafViewModel::class) { koin.get { parametersOf(route) } }
    fun hifz(route: Dest.Reader): HifzViewModel = create(HifzViewModel::class) { koin.get { parametersOf(route) } }
    fun tafsir(route: Dest.Tafsir): TafsirViewModel = create(TafsirViewModel::class) { koin.get { parametersOf(route) } }
    fun lesson(): LessonViewModel = create(LessonViewModel::class) { koin.get() }
    fun listenOld(): ListenOldViewModel = create(ListenOldViewModel::class) { koin.get() }
    fun drill(): DrillViewModel = create(DrillViewModel::class) { koin.get() }
    fun quiz(): QuizViewModel = create(QuizViewModel::class) { koin.get() }
    fun plan(): PlanViewModel = create(PlanViewModel::class) { koin.get() }
    fun feed(): FeedViewModel = create(FeedViewModel::class) { koin.get() }
    /** Stage 3: the one sheet of the ayah [surah]:[ayah], for every screen. */
    fun ayahSheet(surah: Int, ayah: Int): AyahSheetViewModel =
        create(AyahSheetViewModel::class) { koin.get { parametersOf(surah, ayah) } }
    /** The page "Compare translations" of the ayah sheet. */
    fun compareTranslations(surah: Int, ayah: Int): tj.app.quran_todo.ui.ayah.CompareTranslationsViewModel =
        create(tj.app.quran_todo.ui.ayah.CompareTranslationsViewModel::class) {
            tj.app.quran_todo.ui.ayah.CompareTranslationsViewModel(surah, ayah)
        }
    /** Stage 3: the one mini player and the sheet of the player. */
    fun player(): PlayerViewModel = create(PlayerViewModel::class) { koin.get() }
    /** Stage 3: «Закладки». */
    fun bookmarks(): BookmarksViewModel = create(BookmarksViewModel::class) { koin.get() }
    fun khatm(): KhatmViewModel = create(KhatmViewModel::class) { koin.get() }
    fun seasonCard(): SeasonCardViewModel = create(SeasonCardViewModel::class) { koin.get() }
    fun banner(): tj.app.quran_todo.banners.BannerViewModel = create(tj.app.quran_todo.banners.BannerViewModel::class) { koin.get() }
    fun ramadan(): RamadanViewModel = create(RamadanViewModel::class) { koin.get() }
    fun progress(): ProgressViewModel = create(ProgressViewModel::class) { koin.get() }
    fun analytics(): AnalyticsViewModel = create(AnalyticsViewModel::class) { koin.get() }
    fun notes(): NotesViewModel = create(NotesViewModel::class) { koin.get() }
    fun settings(): SettingsViewModel = create(SettingsViewModel::class) { koin.get() }
    fun downloads(): DownloadsViewModel = create(DownloadsViewModel::class) { koin.get() }
    fun translationSearch(): TranslationSearchViewModel = create(TranslationSearchViewModel::class) { koin.get() }
    fun onboarding(): OnboardingViewModel = create(OnboardingViewModel::class) { koin.get() }
    /** Phase 5: the welcome for people who updated (goals, measures, tabs, translation line, consent line). */
    fun updateWelcome(): UpdateWelcomeViewModel = create(UpdateWelcomeViewModel::class) { koin.get() }
    /** The Today tab (phase 2): goals, rings, cards, edit mode. */
    fun today(): TodayViewModel = create(TodayViewModel::class) { koin.get() }
    /** Phase 4: the lists "Learning" / "Learned" behind the card "My surahs". */
    fun mySurahs(): MySurahsViewModel = create(MySurahsViewModel::class) { koin.get() }

    // -- shared singletons ---------------------------------------------------------------------------------------------

    val homeViewModel: HomeViewModel get() = koin.get()
    val seasonNotify: SeasonNotifyController get() = koin.get()
    val seasonNames: SeasonSurahNames get() = koin.get()
    val seasonCalendar: IslamicCalendar get() = koin.get()
    val seasonPrefs: SeasonPrefs get() = koin.get()
    val surahViewModel: SurahViewModel get() = koin.get()
    val playback: PlaybackController get() = koin.get()
    val uiPrefs: UiPrefs get() = koin.get()
    /** The device-local settings of the Today tab: goals, cards, tabs (`settings` is a StateFlow of [TodaySettings]). */
    val todayPrefs: TodayPrefs get() = koin.get()
    /** The free daily voice check (`canUse(today)`, `use(today)` with the epoch day). */
    val voiceAllowance: VoiceAllowance get() = koin.get()
    val hifz: HifzRepository get() = koin.get()
    /** The one controller of the bulk "I know it" (bar of Undo, marks, juz sheet model). */
    val known: tj.app.quran_todo.ui.known.KnownController get() = koin.get()
    val ticker: EpochDayTicker get() = koin.get()
    /** The on-device usage counters; Swift reports `firstValue.feedAyahs(n)` from the feed. */
    val usageLedger: tj.app.quran_todo.common.analytics.UsageLedger get() = koin.get()
    /** The store's rate card: `onMoment(moment)` at a happy moment, `noteError()` after an error was shown. */
    val reviewPrompt: tj.app.quran_todo.ui.store.ReviewPrompt get() = koin.get()
    val similar: SimilarStore get() = koin.get()
    /** M4, "Similar places in a juz / surah": `study` (StateFlow of SimilarStudyUi?), `openJuz` / `openSurah`, `studyCountJuz` ... see `SimilarStudyStore`. */
    val similarStudy: tj.app.quran_todo.ui.similar.SimilarStudyStore get() = koin.get()

    /** M5: the colours of the similar ayahs of a mushaf page (`coloring(page)`; the palette is `SimilarPalette`, the pure logic `SimilarColoring`). */
    val similarColor: tj.app.quran_todo.ui.similar.SimilarColorStore get() = koin.get()
    /** Stage 3: the bookmarks of the device (`bookmarks` is a StateFlow, `isBookmarked`, `toggle`). */
    val bookmarkStore: BookmarkStore get() = koin.get()

    /** Swift gives the shared layer the voice that reads the translation after an ayah (`AVSpeechSynthesizer`); call it once at the start. */
    fun setTranslationVoice(backend: IosSpeechBackend?) {
        IosTranslationVoice.backend = backend
    }
    /** The reciter sample of the Settings sheet (`state` is Idle / Loading / Playing(reciterId)). */
    val reciterPreview: ReciterPreview get() = koin.get()

    // -- language -------------------------------------------------------------------------------------------------------

    private val _language = MutableStateFlow(LanguageStorage.getSavedLanguage() ?: LanguageStorage.getDeviceLanguage())

    /** The language of the interface; read the copy (`IosCopy`) again when it changes. */
    val language: StateFlow<AppLanguage> = _language.asStateFlow()

    /** The person picked [language] in the app: it is saved and every screen that observes [language] redraws. */
    fun setLanguage(language: AppLanguage) {
        LanguageStorage.saveLanguage(language)
        _language.value = language
    }
}
