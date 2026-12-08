package tj.app.quran_todo.ui.reader

import tj.app.quran_todo.common.analytics.AnalyticsValues
import tj.app.quran_todo.common.analytics.ReadingSessionTracker
import tj.app.quran_todo.common.analytics.ReadingTelemetry
import tj.app.quran_todo.common.analytics.SettingTelemetry
import tj.app.quran_todo.common.audio.freshRepeats
import tj.app.quran_todo.common.audio.RepeatModes
import tj.app.quran_todo.common.audio.RepeatState
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import tj.app.quran_todo.common.mushaf.MushafPages
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.concurrent.Volatile
import tj.app.quran_todo.ui.words.WordTimingsLoader
import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.common.settings.ReaderPracticeSettings
import tj.app.quran_todo.common.settings.SettingsChangeNotifier
import tj.app.quran_todo.common.settings.SurahReaderPreferences
import tj.app.quran_todo.data.database.dao.AyahNoteDao
import tj.app.quran_todo.data.database.entity.quran.AyahEntity
import tj.app.quran_todo.data.database.entity.quran.SurahEntity
import tj.app.quran_todo.data.quran.QuranText
import tj.app.quran_todo.data.translation.TranslationChoice
import tj.app.quran_todo.data.database.entity.quran.SurahWithAyahs
import tj.app.quran_todo.data.database.entity.todo.AyahNoteEntity
import tj.app.quran_todo.data.database.entity.todo.AyahTodoStatus
import tj.app.quran_todo.data.database.entity.todo.SurahTodoStatus
import tj.app.quran_todo.data.bundled.QuranFacts
import tj.app.quran_todo.hifz.EpochDayTicker
import tj.app.quran_todo.hifz.HifzRepository
import tj.app.quran_todo.hifz.model.HifzScope
import tj.app.quran_todo.hifz.model.PassageStage
import tj.app.quran_todo.hifz.model.SurahCoverage
import tj.app.quran_todo.hifz.model.SurahHifzStatus
import tj.app.quran_todo.domain.model.ChapterNameModel
import tj.app.quran_todo.ui.state.HomeViewModel
import tj.app.quran_todo.ui.state.QuranLoadState
import tj.app.quran_todo.ui.state.SurahViewModel
import tj.app.quran_todo.ui.common.SurahNames
import tj.app.quran_todo.ui.home.StatusStep
import tj.app.quran_todo.ui.home.SurahStatusChange
import tj.app.quran_todo.ui.home.SurahTarget
import tj.app.quran_todo.ui.navigation.Dest
import tj.app.quran_todo.ui.navigation.Origin
import tj.app.quran_todo.ui.playback.ListenQueue
import tj.app.quran_todo.ui.playback.NowPlaying
import tj.app.quran_todo.ui.playback.PlaybackController
import tj.app.quran_todo.ui.playback.SleepTimer
import tj.app.quran_todo.ui.reading.ReadingSurface
import tj.app.quran_todo.ui.state.ReaderLayout
import tj.app.quran_todo.ui.state.UiPrefs
import tj.app.quran_todo.ui.today.DailyActivity
import tj.app.quran_todo.ui.state.analyticsName

/**
 * What the player dock and the list know about audio. It deliberately carries no position or duration:
 * those change every 200 ms and live in their own flows ([ReaderViewModel.audioProgress], ...), read by
 * the leaves that draw them, so the list never recomposes because of the audio clock.
 */
@Immutable
data class PlayerUi(
    /** The shared audio session belongs to this surah. */
    val active: Boolean,
    /** Ayah index the dock shows: the session's when [active], else the reader's own "ready" position. */
    val index: Int,
    val isPlaying: Boolean,
    val canResume: Boolean,
    val isPreparing: Boolean,
    val hasError: Boolean,
    /** The person picked an ayah (tap, previous/next) as opposed to the index just following reading. */
    val selected: Boolean,
    /** Another surah is playing: its number and the number (in the surah) of its current ayah. */
    val elsewhereSurah: Int? = null,
    val elsewhereAyah: Int? = null,
) {
    /** Audio of this surah is playing or paused in the middle of an ayah. */
    val running: Boolean get() = active && (isPlaying || canResume || isPreparing)

    /** Index of the ayah the list marks as current, or null. */
    fun highlightIndex(highlightPlaying: Boolean): Int? = when {
        running -> if (highlightPlaying) index else null
        selected -> index
        else -> null
    }

    /**
     * Index of the ayah whose words are followed (the highlight of the word that sounds, and the tap on a word): the one that sounds
     * or is paused halfway, else the one the person picked; null when there is none.
     */
    val followIndex: Int? get() = if (running || selected) index else null
}

/** The reading [done] of [total] of a repeated ayah or passage ("Repeat 3 of 10"). */
@Immutable
data class RepeatProgress(val done: Int, val total: Int)

@Immutable
data class NextSurahDisplay(val title: String, val meaning: String, val arabicName: String)

@Immutable
data class AudioTime(val positionSeconds: Int, val durationSeconds: Int)

/** One-off things the screen reacts to with a toast, a haptic or a celebration. */
sealed interface ReaderEvent {
    data object SurahLearned : ReaderEvent
    data object StatusFailed : ReaderEvent
}

/** When an ayah that is learned comes back (the line under the title of the ayah sheet). */
sealed interface AyahSchedule {
    /** The passage is OLD: it is in the manzil circle. */
    data object Circle : AyahSchedule

    /** The passage is on the ladder and is due in [days] days. */
    data class InDays(val days: Int) : AyahSchedule

    /** The passage is on the ladder and is due today or overdue. */
    data object Due : AyahSchedule
}

/**
 * State of one reader (one `Dest.Reader` back stack entry). The shared HomeViewModel and SurahViewModel
 * (Koin singletons) come in through the constructor; the notes of this surah are read from the DAO here so no
 * collector piles up in a singleton. What is learned, difficult or due comes from the [HifzRepository] (the only
 * writer of progress), never from the old tables.
 *
 * Audio belongs to [PlaybackController]: while the shared session plays another surah this reader keeps its
 * own "ready" position and only takes the session over when the person presses play or picks an ayah to
 * hear.
 */
@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
class ReaderViewModel(
    val route: Dest.Reader,
    private val homeViewModel: HomeViewModel,
    private val surahViewModel: SurahViewModel,
    private val quranText: QuranText,
    ayahNoteDao: AyahNoteDao,
    private val uiPrefs: UiPrefs,
    private val playback: PlaybackController,
    private val hifz: HifzRepository,
    private val ticker: EpochDayTicker,
    private val wordTimings: WordTimingsLoader,
    /** What the person did today (the goal rings of the Today tab): the mushaf page of the visible ayah counts as read. */
    private val activity: DailyActivity? = null,
) : ViewModel() {
    val surahNumber: Int = route.surah

    // -- Data ---------------------------------------------------------------------------------------

    private val _surah = MutableStateFlow<SurahWithAyahs?>(null)

    /** The surah with its ayahs sorted by number in the surah; null while the Quran is loading. */
    val surah: StateFlow<SurahWithAyahs?> = _surah

    /**
     * Index of the ayah the list opens on. Valid once [surah] is not null, and then never changes: the list
     * state is created from it before the first composition.
     */
    var initialAyahIndex: Int = 0
        private set

    /** The ayah to flash for a moment on opening (the one a search result pointed at), or null. */
    var initialFlashIndex: Int? = null
        private set

    /**
     * Where a juz, a quarter of a hizb or a page starts at each ayah, and the sajda signs (D1): one entry per ayah of [surah], in
     * its order. Worked out once, when the surah arrives, so the rows only read it. Valid once [surah] is not null.
     */
    var marks: List<AyahMarks> = emptyList()
        private set

    /** The juz, hizb and page of each ayah of [surah] (the "Juz 2 · Hizb 3 · p. 22" line of the top bar); valid with [marks]. */
    var places: List<MushafPlace> = emptyList()
        private set

    private val lastReadAtOpen = uiPrefs.lastReadPosition.value

    /**
     * What this visit was, for the one `reader_closed` event ([ReadingTelemetry]). The view model lives as long as the back stack entry,
     * so a rotation or a sheet never ends it; it is sent from [onCleared], when the person left (back, or another screen replaced this
     * one). A process that is killed while the reader is open sends nothing.
     */
    private val visit = ReadingSessionTracker(readingMode = ReaderLayout.LIST.analyticsName)
        .also { tj.app.quran_todo.ui.store.ReadingReview.onVisitStarted() }

    /** The screen is in the foreground (resumed): its time counts. Wired to the lifecycle of the back stack entry. */
    fun onScreenResumed() = visit.onForeground()

    /** The screen left the foreground (another screen on top, the app in the background, a rotation): its time stops. */
    fun onScreenPaused() = visit.onBackground()

    val chapterNames: StateFlow<Map<Int, ChapterNameModel>> = surahViewModel.chapterNames

    /** Covered, difficult and due ayahs and the passages of this surah; null until the first read. */
    val coverage: StateFlow<SurahCoverage?> = hifz.surahCoverage(surahNumber)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /**
     * Covered ayahs by GLOBAL ayah number (`AyahEntity.number`), for the number ring rings: LEARNED when the passage is past the 7-day
     * repetition, LEARNING while it is still on the first steps of the ladder. An ayah that is not in the map is not covered.
     */
    val ayahStatuses: StateFlow<Map<Int, AyahTodoStatus>> = coverage
        .map { c ->
            c?.coveredAyahs.orEmpty().associate { ayah ->
                globalNumber(ayah) to if (ayah in c!!.learnedAyahs) AyahTodoStatus.LEARNED else AyahTodoStatus.LEARNING
            }
        }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    /** Notes by global ayah number. */
    val notes: StateFlow<Map<Int, AyahNoteEntity>> = ayahNoteDao.getBySurahNumber(surahNumber)
        .map { list -> list.associateBy { it.ayahNumber } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    /** Global numbers of the difficult ayahs of this surah (the ones marked while checking oneself). */
    val weakAyahs: StateFlow<Set<Int>> = coverage
        .map { c -> c?.hardAyahs.orEmpty().mapTo(HashSet()) { globalNumber(it) } }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    private fun globalNumber(ayahInSurah: Int): Int = QuranFacts.firstAyahNumber(surahNumber) + ayahInSurah - 1

    /** Loading the Quran failed (and so there is no surah to show). */
    val loadFailed: StateFlow<Boolean> = homeViewModel.uiState
        .map { it.quranLoadState is QuranLoadState.Error }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    fun retryLoading() {
        homeViewModel.refreshQuran()
        loadSurah()
    }

    private var surahLoad: Job? = null

    /** The 114 surah rows, once read (declared before `init`, which fills it). */
    @Volatile
    private var surahRows: Map<Int, SurahEntity> = emptyMap()

    /** Reads this surah (and the last ayah before it, for the marks) with short queries, never the whole Quran. */
    private fun loadSurah() {
        if (_surah.value != null || surahLoad?.isActive == true) return
        surahLoad = viewModelScope.launch {
            try {
                val loaded = quranText.surah(surahNumber) ?: return@launch
                val previous = if (surahNumber > 1) quranText.lastAyahOf(surahNumber - 1) else null
                onSurahAvailable(loaded, previous)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // The collector of the whole Quran below is the fallback; "Retry" reads again.
            }
        }
    }

    private val _translations = MutableStateFlow<Map<Int, String>>(emptyMap())

    /** Translations by global ayah number; kept across a language change until the new ones arrive. */
    val translations: StateFlow<Map<Int, String>> = _translations

    /** QuranEnc footnotes of the translation above by global ayah number (task F4b); ayahs of other surahs just never match. */
    val footnotes: StateFlow<Map<Int, String>> get() = surahViewModel.ayahFootnotes

    private var language: AppLanguage? = null

    // -- Surah status -----------------------------------------------------------------------------------

    /** The status of the surah, derived from its passages (and from the plan: the surah being learned now). */
    val surahStatus: StateFlow<SurahTodoStatus?> = coverage
        .map { c ->
            when (c?.status) {
                SurahHifzStatus.LEARNED -> SurahTodoStatus.LEARNED
                SurahHifzStatus.LEARNING -> SurahTodoStatus.LEARNING
                null -> null
            }
        }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val eventChannel = Channel<ReaderEvent>(Channel.BUFFERED)
    val events: Flow<ReaderEvent> = eventChannel.receiveAsFlow()

    // -- Settings -----------------------------------------------------------------------------------------

    private val _prefs = MutableStateFlow(loadPrefs())
    val prefs: StateFlow<SurahReaderPreferences> = _prefs

    /**
     * This visit came for the translation ([Dest.Reader.withTranslation]: the ayah notification and the like): it is shown whatever
     * the saved view is ([view]). Nothing is saved, so the next reader opens in the saved view; it ends when the person picks a view
     * in «Aa» or answers the translation switch, which are saved as always.
     */
    private val visitTranslation = MutableStateFlow(route.withTranslation)

    /**
     * True while this visit shows the translation because its entrance asked for it: the readers opened from inside it (the next surah
     * at the end, "Go to" another surah) pass it on as `Dest.Reader.withTranslation`, so the reading goes on the same way and does not
     * fall back to the pages or to the Arabic alone in the middle.
     */
    val carriesTranslation: Boolean get() = visitTranslation.value

    private val _practice = MutableStateFlow(ReaderPracticeSettings())

    /** Repeat/pause settings of this surah. */
    val practice: StateFlow<ReaderPracticeSettings> = _practice

    /**
     * The translation is switched on but could not be loaded (offline, server error): the first ayah then shows
     * "Translation not loaded · Retry" in place of the translation.
     */
    val translationMissing: StateFlow<Boolean> =
        combine(surahViewModel.translationFailedSurah, _prefs, _translations, visitTranslation) { failedSurah, prefs, translations, visit ->
            failedSurah == surahNumber && (prefs.showTranslation || visit) && translations.isEmpty()
        }
            .distinctUntilChanged()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    /** "Retry" of the placeholder: loads the translation again, past the memory of failed requests. */
    fun retryTranslation() {
        val language = language ?: return
        val surah = _surah.value ?: return
        surahViewModel.loadTranslations(surahNumber, language, surah.ayahs.size, force = true)
    }

    // -- Player -------------------------------------------------------------------------------------------

    private val readyIndex = MutableStateFlow(0)
    private val selected = MutableStateFlow(false)

    private data class SessionCore(
        val index: Int,
        val isPlaying: Boolean,
        val canResume: Boolean,
        val isPreparing: Boolean,
        val hasError: Boolean,
    )

    private val sessionCore: Flow<SessionCore> = playback.state
        .map { SessionCore(it.index, it.isPlaying, it.canResume, it.isPreparing, it.hasError) }
        .distinctUntilChanged()

    val player: StateFlow<PlayerUi> = combine(playback.nowPlaying, sessionCore, readyIndex, selected) { now, core, ready, picked ->
        playerUi(now, core, ready, picked)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        playerUi(playback.nowPlaying.value, playback.state.value.toCore(), readyIndex.value, selected.value),
    )

    /** Progress (0..1) of the ayah being played; 0 unless the session belongs to this surah. */
    val audioProgress: StateFlow<Float> = combine(playback.nowPlaying, playback.state) { now, s ->
        if (now?.surahNumber == surahNumber && s.durationMs > 0) {
            (s.positionMs.toFloat() / s.durationMs).coerceIn(0f, 1f)
        } else {
            0f
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0f)

    val audioTime: StateFlow<AudioTime> = combine(playback.nowPlaying, playback.state) { now, s ->
        if (now?.surahNumber == surahNumber) {
            AudioTime((s.positionMs / 1000).toInt(), (s.durationMs / 1000).toInt())
        } else {
            AudioTime(0, 0)
        }
    }.distinctUntilChanged().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AudioTime(0, 0))

    /** Seconds left of the pause between ayahs (the countdown ring around play); 0 when there is none. */
    val pauseRemainingSeconds: StateFlow<Int> = combine(playback.nowPlaying, playback.state) { now, s ->
        if (now?.surahNumber == surahNumber) s.pauseRemainingSeconds else 0
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    /** The whole silence the countdown above runs in (the pause, or the echo silence): the ring around play is full at this. */
    val pauseTotalSeconds: StateFlow<Int> = combine(playback.nowPlaying, playback.state) { now, s ->
        if (now?.surahNumber == surahNumber) s.pauseTotalSeconds else 0
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    /**
     * "Repeat 3 of 10" (UX26-F): where the repeat of the ayah or passage being played has got to, or null when nothing repeats here
     * (no repeat set, an endless one, a script or a queue, or the audio belongs to another surah).
     */
    val repeatProgress: StateFlow<RepeatProgress?> =
        combine(playback.nowPlaying, playback.state, _prefs, _practice, playback.listenQueue) { now, s, prefs, practice, queue ->
            val total = freshRepeats(prefs, practice)
            if (now?.surahNumber != surahNumber || queue != null || s.scriptLength > 0 || total <= 1 || s.repeatsRemaining < 1 ||
                s.repeatsRemaining > total || !(s.isPlaying || s.canResume || s.isPreparing)
            ) {
                null
            } else {
                RepeatProgress(done = total - s.repeatsRemaining + 1, total = total)
            }
        }.distinctUntilChanged().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** The listening queue ("Listen to the old") while there is one; the dock says which passage it is at. */
    val listenQueue: StateFlow<ListenQueue?> = playback.listenQueue

    val sleepTimer: StateFlow<SleepTimer> = playback.sleepTimer
    val sleepRemainingSeconds: StateFlow<Int> = playback.sleepRemainingSeconds

    /** Audio plays right now, in this or in another surah (keeps the screen awake). */
    val anythingPlaying: StateFlow<Boolean> = playback.state
        .map { it.isPlaying }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), playback.state.value.isPlaying)

    private fun playerUi(now: NowPlaying?, core: SessionCore, ready: Int, picked: Boolean): PlayerUi {
        val active = now?.surahNumber == surahNumber
        return if (active) {
            PlayerUi(
                active = true,
                index = core.index,
                isPlaying = core.isPlaying,
                canResume = core.canResume,
                isPreparing = core.isPreparing,
                hasError = core.hasError,
                selected = picked,
            )
        } else {
            val playingElsewhere = now != null && core.isPlaying
            PlayerUi(
                active = false,
                index = ready,
                isPlaying = false,
                canResume = false,
                isPreparing = false,
                hasError = false,
                selected = picked,
                elsewhereSurah = if (playingElsewhere) now?.surahNumber else null,
                elsewhereAyah = if (playingElsewhere) now?.ayahs?.getOrNull(core.index)?.numberInSurah else null,
            )
        }
    }

    private fun tj.app.quran_todo.common.audio.ReaderAudioState.toCore() =
        SessionCore(index, isPlaying, canResume, isPreparing, hasError)

    // -- The way to read (stage 3) -----------------------------------------------------------------------------

    /**
     * How the person reads: the four views of «Aa» (PAGES is the mushaf; the screen leaves for it through `ReaderRouting.pagesFor`).
     * The saved view, but for a visit that came for the translation ([visitTranslation]): there a view without it reads as
     * ARABIC_TRANSLATION ([ReaderView.forVisit]).
     */
    val view: StateFlow<ReaderView> = combine(uiPrefs.readerView, visitTranslation) { saved, visit -> ReaderView.forVisit(saved, visit) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, ReaderView.forVisit(uiPrefs.readerView.value, route.withTranslation))

    /**
     * Picks a view in «Aa». PAGES only writes the choice: the screen takes the person to the mushaf on the same ayah. The text views
     * change the translation switch of the reader with them, so the preferences and the translation are read again.
     */
    fun setView(value: ReaderView) {
        visitTranslation.value = false
        uiPrefs.setReaderView(value, AnalyticsValues.SOURCE_READER)
        reloadPrefs()
        if (value != ReaderView.PAGES) {
            SettingsChangeNotifier.notifyChanged()
            ensureTranslations()
        }
    }

    private val _revealedArabic = MutableStateFlow<Set<Int>>(emptySet())

    /** In the view TRANSLATION: the indices (in ayah order) whose Arabic a tap has shown. Cleared by a change of the view. */
    val revealedArabic: StateFlow<Set<Int>> = _revealedArabic

    /** A tap on an ayah of the view TRANSLATION shows its Arabic, the next tap hides it. */
    fun toggleArabic(index: Int) {
        _revealedArabic.value = _revealedArabic.value.let { if (index in it) it - index else it + index }
    }

    private val _currentAyah = MutableStateFlow(1)

    /** The number (in the surah) of the ayah on the reading line: «Слушать с аята N» and «По одному аяту» start from it. */
    val currentAyah: StateFlow<Int> = _currentAyah

    /** «Слушать с аята N»: the audio starts from the ayah on the reading line, also when this surah already sounds. */
    fun listenFromCurrent() {
        val index = _currentAyah.value - 1
        countListeningStart()
        selected.value = true
        if (isActive()) {
            playback.select(index)
            playback.toggle()
        } else {
            startHere(index, autoplay = true)
        }
    }

    // -- Reading position ---------------------------------------------------------------------------------

    /** [NotMeasured] until the list was laid out, [HeaderOnTop] while the header covers the top, else an ayah index. */
    private val visibleAyah = MutableStateFlow(NotMeasured)
    private var lastSavedAyah = -1
    private var initialPositionSaved = false

    init {
        uiPrefs.recordRecentSurah(surahNumber)

        val cached = quranText.surahNow(surahNumber)
        val cachedPrevious = if (surahNumber > 1) quranText.surahNow(surahNumber - 1)?.ayahs?.lastOrNull() else null
        if (cached != null && (surahNumber <= 1 || cachedPrevious != null)) {
            // Already in memory: the text is there in the first frame.
            onSurahAvailable(cached, cachedPrevious)
        } else {
            loadSurah()
        }
        viewModelScope.launch {
            // Fallback: the whole Quran, should it arrive before the short read is done.
            homeViewModel.uiState
                .map { it.completeQuran }
                .distinctUntilChanged { old, new -> old === new }
                .collect { quran ->
                    if (_surah.value == null) {
                        quran.findSurah()?.let { onSurahAvailable(it, quran.findSurah(surahNumber - 1)?.ayahs?.maxByOrNull { a -> a.numberInSurah }) }
                    }
                }
        }
        viewModelScope.launch {
            // The 114 surah rows for "next surah" and the "playing" chip names, without the ayahs.
            surahRows = quranText.surahs().associateBy { it.number }
        }
        viewModelScope.launch {
            surahViewModel.ayahTranslations.collect { map ->
                val ayahs = _surah.value?.ayahs ?: return@collect
                if (map.isEmpty()) return@collect
                val own = ayahs.mapNotNull { ayah -> map[ayah.number]?.let { ayah.number to it } }.toMap()
                if (own.isNotEmpty()) _translations.value = own
            }
        }
        viewModelScope.launch {
            // Another edition of the translation was chosen ("Aa" -> "Translation", F4a): the translation is loaded again.
            TranslationChoice.store.revision.drop(1).collect { ensureTranslations() }
        }
        viewModelScope.launch {
            // The translation of this surah could not be loaded: the one of the previous language (kept while the
            // new one is on its way) must not stay on screen, the retry hint takes its place.
            surahViewModel.translationFailedSurah.collect { failedSurah ->
                if (failedSurah == surahNumber) _translations.value = emptyMap()
            }
        }
        viewModelScope.launch {
            // Another view of reading shows the Arabic of every ayah again as the view says.
            view.drop(1).collect { _revealedArabic.value = emptySet() }
        }
        viewModelScope.launch {
            // Reading position: written 400 ms after the first visible ayah stops changing.
            visibleAyah.debounce(400).collect { index -> commitVisibleAyah(index) }
        }
        viewModelScope.launch {
            // Audio of this surah sounded during the visit (started here, from the mini player or on opening): `played_audio`.
            playback.state
                .map { it.isPlaying }
                .distinctUntilChanged()
                .collect { playing -> if (playing && isActive()) visit.onAudioPlayed() }
        }
        viewModelScope.launch {
            // The word timings of this surah for the reciter are read (or fetched, once) now, so that the highlight is there from the
            // first word when the audio starts. A failure is silent: without timings there is simply no word highlight.
            combine(uiPrefs.highlightWords, uiPrefs.reciter) { on, reciter -> if (on) reciter.recitationId else null }
                .distinctUntilChanged()
                .collectLatest { recitationId ->
                    if (recitationId != null) wordTimings.load(recitationId, surahNumber)
                }
        }
    }

    private fun List<SurahWithAyahs>.findSurah(number: Int = surahNumber): SurahWithAyahs? = firstOrNull { it.surah.number == number }

    private fun onSurahAvailable(raw: SurahWithAyahs, previousAyah: AyahEntity?) {
        if (_surah.value != null) return
        val sorted = raw.copy(ayahs = raw.ayahs.sortedBy { it.numberInSurah })
        val ayahs = sorted.ayahs
        initialAyahIndex = resolveInitialAyahIndex(
            surahNumber = surahNumber,
            requestedAyah = route.ayah,
            rangeStart = route.rangeStart,
            lastRead = lastReadAtOpen,
            ayahs = ayahs,
        )
        initialFlashIndex = if (route.ayah != null) initialAyahIndex else null
        readyIndex.value = initialAyahIndex
        _currentAyah.value = initialAyahIndex + 1
        marks = MushafMarks.marksOfSurah(surahNumber, ayahs, previousAyah)
        places = ayahs.map(MushafMarks::placeOf)
        _practice.value = ReaderPracticeSettings.load(surahNumber, ayahs.size)
        _surah.value = sorted
        // The language may have been reported before the Quran was there.
        ensureTranslations()
    }

    private var openHandled = false

    /**
     * Called once by the screen when it is shown for the first time. Starts the audio when the person asked
     * for "autoplay on open" and nothing is playing; a session that already belongs to this surah (opened
     * from the mini player) or plays another surah is left alone.
     */
    fun onOpened() {
        if (openHandled || _surah.value == null) return
        openHandled = true
        if (_prefs.value.autoplayOnOpen && !route.hifz && !isActive() && !playback.state.value.isPlaying) {
            startHere(initialAyahIndex, autoplay = true)
        }
    }

    /** Called with the language of the app; loads chapter names and, when shown, the translation. */
    fun onLanguage(language: AppLanguage) {
        this.language = language
        surahViewModel.loadChapterNames(language)
        ensureTranslations()
    }

    /** Loads the translation again if another reader replaced it in the shared SurahViewModel. */
    fun ensureTranslations() {
        val language = language ?: return
        val surah = _surah.value ?: return
        if (_prefs.value.showTranslation || visitTranslation.value) {
            surahViewModel.loadTranslations(surahNumber, language, surah.ayahs.size)
        }
    }

    /** The saved preferences; with the goal «Понимать» on and no choice made yet, the translation is on (Arabic + translation). */
    private fun loadPrefs(): SurahReaderPreferences {
        uiPrefs.applyGoalDefaultView()
        val loaded = SurahReaderPreferences.load()
        return if (uiPrefs.meaningDefaultTranslation()) loaded.copy(showTranslation = true) else loaded
    }

    /** Re-reads the player preferences that another screen (settings) may have changed. */
    fun reloadPrefs() {
        val loaded = loadPrefs()
        if (loaded != _prefs.value) {
            _prefs.value = loaded
            ensureTranslations()
        }
    }

    // -- Reading position ---------------------------------------------------------------------------------

    /** Index of the first ayah on screen, [HeaderOnTop] while the header covers the top of the list. */
    fun onVisibleAyah(index: Int) {
        visibleAyah.value = index
        when (index) {
            NotMeasured -> Unit
            HeaderOnTop -> _currentAyah.value = 1
            else -> _currentAyah.value = (index + 1).coerceIn(1, _surah.value?.ayahs?.size?.coerceAtLeast(1) ?: Int.MAX_VALUE)
        }
        // The ayah on the reading line counts as shown once; a fast fling skips some, so the count is a lower bound.
        if (index != NotMeasured) visit.markAyah(globalNumber(if (index == HeaderOnTop) 1 else index + 1))
        if (!initialPositionSaved && index != NotMeasured) {
            // The list has just been positioned: the place the reader opened on is already the reading
            // position (Home's "Continue" must not wait for a scroll).
            initialPositionSaved = true
            commitVisibleAyah(index)
        }
    }

    /** Writes the pending reading position right away (the screen is being left). */
    fun flushReadingPosition() {
        commitVisibleAyah(visibleAyah.value)
    }

    private fun commitVisibleAyah(index: Int) {
        val ayahs = _surah.value?.ayahs ?: return
        if (index == NotMeasured) return
        // While the header covers the top the person is at the start of the surah: ayah 1.
        val ayahIndex = if (index == HeaderOnTop) 0 else index
        val ayah = ayahs.getOrNull(ayahIndex) ?: return
        if (!selected.value && !isActive()) readyIndex.value = ayahIndex
        if (ayah.numberInSurah != lastSavedAyah) {
            lastSavedAyah = ayah.numberInSurah
            uiPrefs.saveReadingPlace(surahNumber, ayah.numberInSurah, ReadingSurface.TEXT)
            activity?.recordPage(MushafPages.pageOf(surahNumber, ayah.numberInSurah))
        }
    }

    // -- Surah and ayah state -----------------------------------------------------------------------------

    /**
     * "Not started" / "Learning" / "I know it by heart" of the surah sheet, with the meaning of the Home sheet: the repository
     * calls are the steps of [SurahStatusChange] (one copy of the rules). The sheet has asked for the confirmation already
     * when learned ayahs leave the repetitions.
     */
    fun chooseSurah(target: SurahTarget) {
        viewModelScope.launch {
            try {
                val today = ticker.day.value
                val current = hifz.surahCoverage(surahNumber).first().status
                val plan = hifz.plan().first()
                val steps = SurahStatusChange.steps(current, target, inPlan = plan != null && surahNumber in plan.surahOrder)
                for (step in steps) {
                    when (step) {
                        StatusStep.Forget -> hifz.forget(surahNumber)
                        StatusStep.LearnNext -> hifz.learnNext(surahNumber, today)
                        StatusStep.MarkKnown -> hifz.markKnown(surahNumber, today = today)
                        StatusStep.LeaveThePlan -> if (plan != null) {
                            val rest = plan.surahOrder - surahNumber
                            if (rest.isEmpty()) {
                                hifz.clearPlan()
                            } else {
                                hifz.setPlan(
                                    scope = HifzScope.CUSTOM,
                                    surahOrder = rest,
                                    dailyNewAyahs = plan.dailyNewAyahs,
                                    targetEpochDay = plan.targetEpochDay,
                                    manzilDays = plan.manzilDays,
                                    today = today,
                                )
                            }
                        }
                    }
                }
                if (SurahStatusChange.resulting(target) == SurahHifzStatus.LEARNED) {
                    eventChannel.trySend(ReaderEvent.SurahLearned)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                eventChannel.trySend(ReaderEvent.StatusFailed)
            }
        }
    }

    /** "I know this ayah": the ayah becomes an OLD passage of its own (or joins the neighbours). */
    fun markAyahKnown(ayah: AyahEntity) {
        logAyahAction(AnalyticsValues.AYAH_MARK_KNOWN)
        viewModelScope.launch {
            try {
                hifz.markKnown(surahNumber, ayah.numberInSurah, ayah.numberInSurah, ticker.day.value)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                eventChannel.trySend(ReaderEvent.StatusFailed)
            }
        }
    }

    /** "Remove from learned": the ayah leaves its passage (a passage can be cut in two). */
    fun forgetAyah(ayah: AyahEntity) {
        logAyahAction(AnalyticsValues.AYAH_FORGET)
        viewModelScope.launch {
            try {
                hifz.forget(surahNumber, ayah.numberInSurah, ayah.numberInSurah)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                eventChannel.trySend(ReaderEvent.StatusFailed)
            }
        }
    }

    /** When the ayah comes back, from the passage that covers it; null when the ayah is not learned. */
    fun scheduleOf(ayahInSurah: Int): AyahSchedule? {
        val passage = coverage.value?.passages?.firstOrNull { ayahInSurah in it } ?: return null
        if (passage.stage == PassageStage.OLD) return AyahSchedule.Circle
        val days = (passage.nextDueEpochDay ?: return AyahSchedule.Circle) - ticker.day.value
        return if (days <= 0) AyahSchedule.Due else AyahSchedule.InDays(days)
    }

    fun saveNote(ayah: AyahEntity, note: String) {
        // Removing a note (a blank text) is not "note saved"; the text itself never goes to the telemetry.
        if (note.isNotBlank()) logAyahAction(AnalyticsValues.AYAH_NOTE_SAVED)
        surahViewModel.upsertNote(ayah.number, surahNumber, note)
    }

    // -- Telemetry of the ayah sheet and the sheet "Go to" -------------------------------------------------------

    /**
     * An action of the ayah sheet or of the row under a tapped ayah ([AnalyticsValues.AYAH_COPY] ...): the ones that happen in the screen
     * (copy, share, commentary, similar ayahs, "check from here") call this; the others are logged where the view model does them.
     */
    fun logAyahAction(action: String) = ReadingTelemetry.logAyahAction(action, AnalyticsValues.PLACE_READER)

    /** The sheet "Go to" took the person to [target] (in this surah or in another one). */
    fun logGoTo(target: GoToTarget) =
        ReadingTelemetry.logGoto(ReadingTelemetry.gotoKind(surahNumber, target.surah, target.ayah))

    // -- Playback -----------------------------------------------------------------------------------------

    private fun isActive(): Boolean = playback.isActiveFor(surahNumber)

    private fun startHere(index: Int, autoplay: Boolean) {
        val surah = _surah.value ?: return
        playback.start(surah, _prefs.value, _practice.value, index, autoplay)
        selected.value = true
        readyIndex.value = index
    }

    /**
     * A listening starts here by the person's own action: counted once, when no sound was on in this surah before (a press on play that
     * only goes on after a pause, a jump to another ayah of a sound that plays, and the audio's own advance are not new listenings). The
     * "autoplay on opening" preference starts audio by itself and is not counted.
     */
    private fun countListeningStart() {
        if (!playback.isSoundOn(surahNumber)) ReadingTelemetry.logAudioPlayStarted(AnalyticsValues.PLACE_READER)
    }

    fun nextAyah() {
        if (isActive()) {
            playback.next()
        } else {
            moveReadyIndex(+1)
        }
    }

    fun previousAyah() {
        if (isActive()) {
            playback.previous()
        } else {
            moveReadyIndex(-1)
        }
    }

    private fun moveReadyIndex(delta: Int) {
        val last = (_surah.value?.ayahs?.lastIndex ?: return)
        readyIndex.value = (readyIndex.value + delta).coerceIn(0, last)
        selected.value = true
    }

    /**
     * A tap on an ayah. In this surah's own session it moves there (and plays on when it was playing).
     * While another surah plays it takes the audio over from that ayah. Otherwise it only marks the ayah:
     * the dock then starts from it.
     */
    fun selectAyah(index: Int) {
        val state = playback.state.value
        selected.value = true
        when {
            isActive() -> {
                val wasPlaying = state.isPlaying || state.isPreparing
                playback.select(index)
                if (wasPlaying) playback.toggle()
            }
            playback.nowPlaying.value != null && state.isPlaying -> {
                countListeningStart()
                startHere(index, autoplay = true)
            }
            else -> readyIndex.value = index
        }
    }

    /**
     * A tap on a word of the ayah at [index] (F1a): its recitation goes on from the start of that word, [startMs] into the file. While
     * the ayah sounds (or is paused halfway) the player moves to the word; in every other case the ayah starts at the word.
     */
    fun onWordTap(index: Int, startMs: Int) {
        countListeningStart()
        val ms = startMs.toLong()
        selected.value = true
        val state = playback.state.value
        // The pause between two ayahs shows the ayah that has just ended: its player is done, so the tap starts that ayah again.
        val sounding = isActive() && state.index == index && state.pauseRemainingSeconds == 0
        when {
            !isActive() -> {
                startHere(index, autoplay = false)
                playback.playAyahFrom(index, ms)
            }
            sounding && (state.isPlaying || state.isPreparing) -> playback.seekInAyah(ms)
            sounding && state.canResume -> {
                playback.seekInAyah(ms)
                playback.toggle()
            }
            else -> playback.playAyahFrom(index, ms)
        }
    }

    /** "Listen from here" in the ayah sheet. */
    fun listenFrom(index: Int) {
        logAyahAction(AnalyticsValues.AYAH_LISTEN_FROM_HERE)
        countListeningStart()
        selected.value = true
        if (isActive()) {
            playback.select(index)
            playback.toggle()
        } else {
            startHere(index, autoplay = true)
        }
    }

    /** "Repeat this ayah": a passage of that one ayah, repeated with the repeat count already chosen. */
    fun repeatAyah(index: Int) {
        val number = _surah.value?.ayahs?.getOrNull(index)?.numberInSurah ?: return
        logAyahAction(AnalyticsValues.AYAH_REPEAT)
        val count = _practice.value.rangeRepeatCount.takeIf { it != 1 } ?: 3
        applyPassage(from = number, to = number, repeatCount = count)
    }

    /** Repeat the passage [from]..[to] (numbers in the surah) and start playing at its beginning. */
    fun applyPassage(from: Int, to: Int, repeatCount: Int) {
        val surah = _surah.value ?: return
        countListeningStart()
        // A passage repeat replaces the per-ayah repeat of the preferences.
        val next = RepeatModes.withPassage(RepeatState(_prefs.value.repeatCount, _practice.value), from, to, repeatCount)
        val practice = next.practice.normalized(surah.ayahs.size)
        commitSettings(_prefs.value.copy(repeatCount = next.ayahRepeat), practice)
        val startIndex = practice.startAyah - 1
        selected.value = true
        if (isActive()) {
            playback.select(startIndex)
            playback.toggle()
        } else {
            startHere(startIndex, autoplay = true)
        }
    }

    /** Every ayah plays [count] times (1, 3, 5 or -1 for endless); a passage repeat is switched off. */
    fun setAyahRepeat(count: Int) {
        if (count != _prefs.value.repeatCount) {
            ReadingTelemetry.logAudioOption(AnalyticsValues.OPTION_REPEAT_COUNT, ReadingTelemetry.repeatCountValue(count))
        }
        commitRepeat(RepeatModes.withAyahCount(repeatState(), count))
    }

    private fun repeatState() = RepeatState(_prefs.value.repeatCount, _practice.value)

    private fun commitRepeat(next: RepeatState) {
        val surah = _surah.value ?: return
        commitSettings(_prefs.value.copy(repeatCount = next.ayahRepeat), next.practice.normalized(surah.ayahs.size))
    }

    /**
     * The echo of the dock: [repeats] 0 is off, 1..3 is on with that many rounds per ayah (the reciter reads, then silence for
     * the person to repeat). It replaces the plain pause and goes on without a restart of the ayah that is playing.
     */
    fun setEcho(repeats: Int) {
        val surah = _surah.value ?: return
        val before = if (_practice.value.echo) _practice.value.echoRepeats else 0
        if (repeats.coerceAtLeast(0) != before) {
            ReadingTelemetry.logAudioOption(AnalyticsValues.OPTION_ECHO, ReadingTelemetry.echoValue(repeats))
        }
        val practice = if (repeats <= 0) _practice.value.copy(echo = false) else _practice.value.copy(echo = true, echoRepeats = repeats)
        commitSettings(_prefs.value, practice.normalized(surah.ayahs.size))
    }

    fun setPlaybackSpeed(speed: Float) {
        if (speed != _prefs.value.playbackSpeed) {
            ReadingTelemetry.logAudioOption(AnalyticsValues.OPTION_SPEED, ReadingTelemetry.speedValue(speed))
        }
        commitSettings(_prefs.value.copy(playbackSpeed = speed), _practice.value)
    }

    /** Turns the translation under the Arabic text on or off. */
    fun setShowTranslation(show: Boolean) {
        visitTranslation.value = false
        SettingTelemetry.logIfChanged(AnalyticsValues.SETTING_KEY_TRANSLATION, _prefs.value.showTranslation, show)
        commitSettings(_prefs.value.copy(showTranslation = show), _practice.value)
        uiPrefs.onTranslationSwitched(show)
        SettingsChangeNotifier.notifyChanged()
        ensureTranslations()
    }

    fun setSleepTimer(timer: SleepTimer) {
        if (timer != playback.sleepTimer.value) {
            ReadingTelemetry.logAudioOption(AnalyticsValues.OPTION_SLEEP_TIMER, timer.telemetryValue())
        }
        playback.setSleepTimer(timer)
    }

    /** "No connection · Retry". */
    fun retry() {
        if (isActive()) playback.toggle()
    }

    private fun commitSettings(prefs: SurahReaderPreferences, practice: ReaderPracticeSettings) {
        _prefs.value = prefs
        _practice.value = practice
        prefs.save()
        practice.save(surahNumber)
        if (isActive()) playback.updateSettings(prefs, practice)
    }

    /** Basic data of any surah (for the "next surah" card and the "playing" chip), or null while loading. */
    fun surahInfo(number: Int): SurahEntity? =
        surahRows[number] ?: homeViewModel.uiState.value.completeQuran.firstOrNull { it.surah.number == number }?.surah

    /** Bundled Russian surah names by number (`SurahModel.name`), the source of the RU surah title. */
    val russianNames: StateFlow<Map<Int, String>> = homeViewModel.uiState
        .map { it.surahList }
        .distinctUntilChanged()
        .map { list -> list.associate { it.surahNumber to it.name } }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            homeViewModel.uiState.value.surahList.associate { it.surahNumber to it.name },
        )

    /** Name of a surah by the one rule of the Android UI ([SurahNames]): the same as on the home screen. */
    fun surahDisplayName(
        number: Int,
        language: AppLanguage,
        names: Map<Int, ChapterNameModel>,
        russian: Map<Int, String>,
    ): String = SurahNames.displayName(
        language = language,
        russianName = russian[number],
        transliteration = names[number]?.transliteration,
        fallback = surahInfo(number)?.englishName?.takeIf { it.isNotBlank() } ?: "№ $number",
    )

    /** Names for the "next surah" card. */
    fun nextSurahDisplay(
        number: Int,
        language: AppLanguage,
        names: Map<Int, ChapterNameModel>,
        russian: Map<Int, String>,
    ): NextSurahDisplay {
        val chapter = names[number]
        val info = surahInfo(number)
        return NextSurahDisplay(
            title = surahDisplayName(number, language, names, russian),
            meaning = chapter?.translated ?: info?.englishNameTranslation.orEmpty(),
            arabicName = chapter?.arabic ?: info?.name.orEmpty(),
        )
    }

    /** Opens the player of the surah that currently plays (the chip above the dock). */
    fun routeToPlayingSurah(): Dest.Reader? {
        val now = playback.nowPlaying.value ?: return null
        if (now.surahNumber == surahNumber) return null
        val ayah = now.ayahs.getOrNull(playback.state.value.index)?.numberInSurah
        return Dest.Reader(surah = now.surahNumber, ayah = ayah, origin = Origin.PLAYER, withTranslation = carriesTranslation)
    }

    companion object {
        /** [onVisibleAyah] value before the first layout. */
        const val NotMeasured = -2

        /** [onVisibleAyah] value while the header is still the first thing on screen. */
        const val HeaderOnTop = -1
    }

    override fun onCleared() {
        flushReadingPosition()
        // The person left the reader: the one `reader_closed` of this visit (nothing when it was under 3 seconds).
        visit.finishAndLog()
        // Leaving the pages after reading brings the store's rate card (unless another reading screen replaced this one).
        tj.app.quran_todo.ui.store.ReadingReview.onVisitFinished(visit.shownSeconds())
        super.onCleared()
    }
}
