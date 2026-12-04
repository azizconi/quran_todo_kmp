package tj.app.quran_todo.ui.mushaf

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import tj.app.quran_todo.common.analytics.AnalyticsValues
import tj.app.quran_todo.common.analytics.AppTelemetry
import tj.app.quran_todo.common.analytics.ReadingSessionTracker
import tj.app.quran_todo.common.analytics.ReadingTelemetry
import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.common.i18n.LanguageStorage
import tj.app.quran_todo.common.mushaf.AyahKey
import tj.app.quran_todo.common.mushaf.MushafPage
import tj.app.quran_todo.common.mushaf.MushafPages
import tj.app.quran_todo.ui.reader.displayWords
import tj.app.quran_todo.common.settings.ReaderPracticeSettings
import tj.app.quran_todo.common.settings.SurahReaderPreferences
import tj.app.quran_todo.data.database.dao.AyahNoteDao
import tj.app.quran_todo.data.bundled.QuranFacts
import tj.app.quran_todo.data.database.entity.quran.SurahEntity
import tj.app.quran_todo.data.database.entity.quran.SurahWithAyahs
import tj.app.quran_todo.data.quran.QuranText
import tj.app.quran_todo.hifz.EpochDayTicker
import tj.app.quran_todo.hifz.HifzRepository
import tj.app.quran_todo.hifz.model.AyahRange
import tj.app.quran_todo.hifz.model.PassageStage
import tj.app.quran_todo.hifz.model.ReviewGrade
import tj.app.quran_todo.ui.state.HomeViewModel
import tj.app.quran_todo.ui.state.SurahViewModel
import tj.app.quran_todo.ui.common.SurahNames
import tj.app.quran_todo.ui.hifz.AyahMark
import tj.app.quran_todo.ui.hifz.CheckAction
import tj.app.quran_todo.ui.hifz.CheckRouting
import tj.app.quran_todo.ui.hifz.CheckSaved
import tj.app.quran_todo.ui.hifz.RecallGrading
import tj.app.quran_todo.ui.mushaf.data.LoadedPage
import tj.app.quran_todo.ui.mushaf.data.MushafPageProvider
import tj.app.quran_todo.ui.navigation.Dest
import tj.app.quran_todo.ui.playback.PlaybackController
import tj.app.quran_todo.ui.reader.AyahSchedule
import tj.app.quran_todo.ui.reader.GoToTarget
import tj.app.quran_todo.ui.reader.splitBismillah
import tj.app.quran_todo.ui.reading.ReadingSurface
import tj.app.quran_todo.ui.state.ReaderLayout
import tj.app.quran_todo.ui.state.UiPrefs
import tj.app.quran_todo.ui.today.DailyActivity
import tj.app.quran_todo.ui.state.analyticsName

/** What a page of the pager shows: the quiet skeleton while it loads, the page, or the placeholder when it cannot be had. */
sealed interface PageLoad {
    data object Loading : PageLoad

    class Ready(val loaded: LoadedPage) : PageLoad

    /** Neither on the phone nor reachable: "Page not loaded. The internet is needed once". */
    data object Missing : PageLoad
}

/** One-off things the screen reacts to with a toast or a haptic. */
sealed interface MushafEvent {
    data object StatusFailed : MushafEvent
}

/**
 * State of the mushaf pages (one `Dest.Mushaf` back stack entry): which pages are loaded, what sounds, the sheet of an ayah and "Check
 * yourself" on the page. The text of the Quran, the names and the notes come from the shared view models (Koin singletons, through the
 * constructor, never `koinViewModel`), progress only from the [HifzRepository]; the pages themselves from the [MushafPageStore].
 *
 * Audio belongs to the shared [PlaybackController] like in the reader: a session is one surah, so listening from a page goes to the end
 * of that surah, and the page follows it ([MushafScreen]).
 */
@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
class MushafViewModel(
    val route: Dest.Mushaf,
    private val homeViewModel: HomeViewModel,
    private val surahViewModel: SurahViewModel,
    private val quranText: QuranText,
    private val ayahNoteDao: AyahNoteDao,
    private val uiPrefs: UiPrefs,
    private val playback: PlaybackController,
    private val hifz: HifzRepository,
    private val ticker: EpochDayTicker,
    private val store: MushafPageProvider,
    /** What the person did today (the goal rings of the Today tab): the page rested on counts as read. */
    private val activity: DailyActivity? = null,
) : ViewModel() {
    /** The page the screen opens on (1..604). */
    val initialPage: Int = (AyahKey.parse(route.ayahKey)?.let { MushafPages.pageOf(it.surah, it.ayah) } ?: route.page)
        .coerceIn(1, MushafPages.COUNT)

    /** The ayah to mark for a moment on opening (a search result, "continue", the mini player), or null. */
    val initialFlash: AyahKey? = AyahKey.parse(route.ayahKey)

    /** The ayah the place of reading is pinned to while its page is on screen: the one pointed at on opening, then the one of the last sheet. */
    private var markedAyah: AyahKey? = initialFlash

    // -- Pages ----------------------------------------------------------------------------------------------

    private val _loads = MutableStateFlow<Map<Int, PageLoad>>(emptyMap())

    /** The state of the pages the pager asked for. */
    val loads: StateFlow<Map<Int, PageLoad>> = _loads

    /** The pager shows [page] (or is about to): load it unless it is loaded or loading. A page that was missing is tried again. */
    fun ensure(page: Int) {
        if (page !in 1..MushafPages.COUNT) return
        val current = _loads.value[page]
        ensureText(page)
        if (current is PageLoad.Ready || current == PageLoad.Loading) return
        load(page, force = false)
    }

    /** Reads the words of the text of [page] and its neighbours (for a screen that loads its pages by itself, like the iOS one). */
    fun ensureText(page: Int) {
        loadText(page)
        loadText(page + 1)
        loadText(page - 1)
    }

    /** "Retry" of the placeholder: past the memory of a failed request. */
    fun retry(page: Int) = load(page, force = true)

    private fun load(page: Int, force: Boolean) {
        _loads.update { it + (page to PageLoad.Loading) }
        viewModelScope.launch {
            val loaded = store.load(page, force)
            _loads.update { it + (page to (if (loaded != null) PageLoad.Ready(loaded) else PageLoad.Missing)) }
        }
    }

    /**
     * The font of the mushaf was changed (the «Aa» sheet): the pages in the state are fetched again in the new one. A page keeps what it
     * shows until its new font is there, so the switch has no blank moment; a page that cannot be had in it becomes the placeholder.
     */
    private fun reloadPages() {
        for (page in _loads.value.keys) {
            viewModelScope.launch {
                val loaded = store.load(page, force = false)
                _loads.update { it + (page to (if (loaded != null) PageLoad.Ready(loaded) else PageLoad.Missing)) }
            }
        }
    }

    // -- The words of the text under the pages (read page by page, never the whole Quran) -----------------------------------

    private val _texts = MutableStateFlow<Map<Int, Map<AyahKey, String>>>(emptyMap())
    private val _textPages = MutableStateFlow<Set<Int>>(emptySet())
    private val textJobs = HashSet<Int>()

    /** The pages whose text is read: the screen asks [wordTexts] again when this changes (until then a page keeps the glyphs of its font). */
    val textPages: StateFlow<Set<Int>> = _textPages

    /**
     * Reads the ayahs printed on [page] (one short query). An ayah that goes over from the page before is on the page where it starts,
     * so that page is read with it: [_texts] of a page holds both.
     */
    private fun loadText(page: Int) {
        if (page !in 1..MushafPages.COUNT || page in _textPages.value || !textJobs.add(page)) return
        viewModelScope.launch {
            try {
                val own = textsOf(page)
                val before = if (page > 1) textsOf(page - 1) else emptyMap()
                // The 1421 print moves a few ayahs to the page before theirs in the text (MushafPages.usePrint): the next page too.
                val after = if (page < MushafPages.COUNT) textsOf(page + 1) else emptyMap()
                _texts.update { it + (page to (before + own + after)) }
                _textPages.update { it + page }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Without the text the page keeps the glyphs of its font; the next ask reads again.
            } finally {
                textJobs.remove(page)
            }
        }
    }

    private suspend fun textsOf(page: Int): Map<AyahKey, String> =
        quranText.page(page).associate { AyahKey(it.surahNumber, it.numberInSurah) to it.text }

    private val settled = MutableStateFlow(initialPage)
    private var prefetchJob: Job? = null

    /**
     * What this visit was, for the one `reader_closed` event ([ReadingTelemetry]). The view model lives as long as the back stack entry,
     * so a rotation, a sheet or a page turn never ends it; it is sent from [onCleared], when the person left (back, or the text reader
     * replaced this screen). A process that is killed while the pages are open sends nothing. The ayahs are those of the pages that
     * came to rest on screen.
     */
    private val visit = ReadingSessionTracker(readingMode = ReaderLayout.MUSHAF.analyticsName)
        .also { tj.app.quran_todo.ui.store.ReadingReview.onVisitStarted() }

    /** The screen is in the foreground (resumed): its time counts. Wired to the lifecycle of the back stack entry. */
    fun onScreenResumed() = visit.onForeground()

    /** The screen left the foreground (another screen on top, the app in the background, a rotation): its time stops. */
    fun onScreenPaused() = visit.onBackground()

    private fun markPageShown(page: Int) {
        val ayahs = MushafPages.ayahNumbersOf(page)
        visit.markAyahs(ayahs.first, ayahs.last)
    }

    init {
        // The place the screen opened on is already the reading position (Home's "Continue" must not wait for a page turn).
        commitPage(initialPage)
        markPageShown(initialPage)
        loadText(initialPage)
        viewModelScope.launch { settled.debounce(READING_POSITION_DELAY_MS).collect { commitPage(it) } }
        viewModelScope.launch { uiPrefs.mushafEdition.drop(1).collect { reloadPages() } }
        viewModelScope.launch {
            // Audio sounded during the visit (the page follows it): `played_audio`.
            playback.state
                .map { it.isPlaying }
                .distinctUntilChanged()
                .collect { playing -> if (playing && playback.nowPlaying.value != null) visit.onAudioPlayed() }
        }
    }

    /** The pager came to rest on [page]: the pages near it are fetched quietly, the far ones leave the state, the position is kept. */
    fun onPageSettled(page: Int) {
        settled.value = page
        markPageShown(page)
        _loads.update { map -> map.filterKeys { kotlin.math.abs(it - page) <= KEEP_PAGES } }
        _texts.update { map -> map.filterKeys { kotlin.math.abs(it - page) <= KEEP_PAGES } }
        _textPages.update { set -> set.filter { kotlin.math.abs(it - page) <= KEEP_PAGES }.toSet() }
        prefetchJob?.cancel()
        prefetchJob = viewModelScope.launch { store.prefetch(listOf(page + 1, page - 1, page + 2, page - 2)) }
    }

    /** Writes the pending reading position right away (the screen is being left). */
    fun flushReadingPosition() = commitPage(settled.value)

    private var lastSaved: AyahKey? = null

    /** "Continue": the first ayah of the visible page, the same place the reader keeps (a page starts with an ayah, none goes over). */
    private fun commitPage(page: Int) {
        // The ayah that is marked (the one a link or the sheet points at) when it is on this page, else the first ayah of the page.
        val pinned = markedAyah?.takeIf { MushafPages.pageOf(it.surah, it.ayah) == page }
        val first = pinned ?: MushafPages.firstAyahOf(page)
        if (first == lastSaved) return
        lastSaved = first
        uiPrefs.saveReadingPlace(first.surah, first.ayah, ReadingSurface.PAGES)
        uiPrefs.recordRecentSurah(first.surah)
        activity?.recordPage(page)
    }

    // -- Names ------------------------------------------------------------------------------------------------

    private val language = MutableStateFlow(LanguageStorage.getSavedLanguage() ?: LanguageStorage.getDeviceLanguage())

    /** Called with the language of the app; loads the names of the surahs for it. */
    fun onLanguage(next: AppLanguage) {
        language.value = next
        surahViewModel.loadChapterNames(next)
    }

    private val chapterNames = surahViewModel.chapterNames

    /** The 114 surah rows (names), read once without the ayahs. */
    private val surahRows = MutableStateFlow<Map<Int, SurahEntity>>(emptyMap())

    init {
        viewModelScope.launch {
            try {
                surahRows.value = quranText.surahs().associateBy { it.number }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // The names fall back to "№ n" and the pages to their own headers.
            }
        }
    }

    private val russianNames: Flow<Map<Int, String>> = homeViewModel.uiState
        .map { it.surahList }
        .distinctUntilChanged()
        .map { list -> list.associate { it.surahNumber to it.name } }

    /** The names of the 114 surahs in the language of the app (the rule of [SurahNames], the same as the home screen). */
    val names: StateFlow<Map<Int, String>> = combine(language, chapterNames, russianNames, surahRows) { language, chapters, russian, rows ->
        (1..114).associateWith { number ->
            SurahNames.displayName(
                language = language,
                russianName = russian[number],
                transliteration = chapters[number]?.transliteration,
                fallback = rows[number]?.englishName?.takeIf { it.isNotBlank() } ?: "№ $number",
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    /** The names written in the headers of the pages: the Arabic names of the bundled text ("سُورَةُ البَقَرَةِ"). */
    val arabicNames: StateFlow<Map<Int, String>> = surahRows
        .map { rows -> rows.mapValues { (_, row) -> row.name } }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    /** A surah with all its ayahs: from memory at once, else after one short read (for the actions of the sheet). */
    private fun withSurah(number: Int, block: (SurahWithAyahs) -> Unit) {
        quranText.surahNow(number)?.let(block) ?: viewModelScope.launch {
            val loaded = try {
                quranText.surah(number)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            }
            loaded?.let(block)
        }
    }

    /**
     * The words of the bundled text of every ayah on [page], in reading order ([displayWords]: the Bismillah of a first ayah cut off,
     * the rub el hizb sign hidden), for a page drawn in the reading font of the settings. The layout and the text agree on the words of
     * 6235 ayahs (checked on all 604 pages, 2026-11-30); in 37:130 the text writes "إِلْ يَاسِينَ" as two words and the layout as one, so
     * the two are placed together ([LayoutJoins]). An ayah that still does not match is left out: its words keep the glyphs of the page
     * font. Empty while the text of the page is not read yet ([textPages] tells when it is).
     */
    fun wordTexts(page: MushafPage): Map<AyahKey, List<String>> {
        val texts = _texts.value[page.number] ?: return emptyMap()
        val counts = page.wordLines.flatMap { it.words }.filterNot { it.isAyahEnd }.groupingBy { it.key }.eachCount()
        return buildMap {
            for ((key, count) in counts) {
                val text = texts[key] ?: continue
                val words = displayWords(key.surah, key.ayah, text)
                val texts = wordsWithMarks(words.text, words.ranges).let { if (it.size == count + 1) joinedForLayout(key, it) else it }
                if (texts.size != count) continue
                put(key, texts)
            }
        }
    }

    /**
     * The words of the text joined where the layout of the mushaf counts one word: [LayoutJoins] (ayah to the index of the first of
     * the two words). The text is not changed: the two words stay as they are, with their space, and are placed as one word of the line.
     */
    private fun joinedForLayout(key: AyahKey, words: List<String>): List<String> {
        val at = LayoutJoins[key] ?: return words
        if (at + 1 >= words.size) return words
        return words.take(at) + (words[at] + " " + words[at + 1]) + words.drop(at + 2)
    }

    /**
     * The words of [text] at [ranges], each with the pause marks (ۖ ۗ ۚ ۛ …) that follow it as separate tokens: the marks have no
     * letter, so [wordRanges] skips them, but the page shows them after their word. The count stays the count of [ranges].
     */
    private fun wordsWithMarks(text: String, ranges: List<IntRange>): List<String> = ranges.mapIndexed { i, range ->
        val end = if (i + 1 < ranges.size) ranges[i + 1].first else text.length
        text.substring(range.first, end).trimEnd()
    }

    private fun nameOf(number: Int): String = names.value[number].orEmpty()

    // -- What sounds ----------------------------------------------------------------------------------------------

    private data class Core(val index: Int, val isPlaying: Boolean, val canResume: Boolean, val isPreparing: Boolean, val hasError: Boolean)

    private val core: Flow<Core> = playback.state
        .map { Core(it.index, it.isPlaying, it.canResume, it.isPreparing, it.hasError) }
        .distinctUntilChanged()

    /** The ayah that sounds (or is paused halfway): the underlay of the page marks it; null when nothing is on. */
    val playing: StateFlow<AyahKey?> = combine(playback.nowPlaying, core) { now, core ->
        if (now == null || !(core.isPlaying || core.canResume || core.isPreparing)) {
            null
        } else {
            now.ayahs.getOrNull(core.index)?.let { AyahKey(now.surahNumber, it.numberInSurah) }
        }
    }.distinctUntilChanged().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Audio plays right now (keeps the screen awake). */
    val anythingPlaying: StateFlow<Boolean> = playback.state
        .map { it.isPlaying }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), playback.state.value.isPlaying)

    /**
     * The play button of the top bar: pauses or resumes what is on; when nothing is, starts at [from] (the picked ayah), otherwise at the
     * first ayah of [page].
     */
    fun playPage(page: MushafPage?, from: AyahKey?) {
        val state = playback.state.value
        if (playback.nowPlaying.value != null && (state.isPlaying || state.canResume || state.isPreparing)) {
            playback.toggle()
            return
        }
        val start = from ?: page?.firstAyah ?: return
        startAt(start)
    }

    /** "Listen from here" in the sheet of an ayah. */
    fun listenFrom(key: AyahKey) {
        logAyahAction(AnalyticsValues.AYAH_LISTEN_FROM_HERE)
        startAt(key)
    }

    /** "Repeat this ayah": a passage of that one ayah, repeated with the repeat count the person chose (3 when it was 1), the way the reader does. */
    fun repeatAyah(key: AyahKey) {
        withSurah(key.surah) { surah -> repeatAyah(surah, key) }
    }

    private fun repeatAyah(surah: SurahWithAyahs, key: AyahKey) {
        logAyahAction(AnalyticsValues.AYAH_REPEAT)
        val count = surah.ayahs.size
        val chosen = ReaderPracticeSettings.load(key.surah, count).rangeRepeatCount.takeIf { it != 1 } ?: 3
        val practice = ReaderPracticeSettings.load(key.surah, count)
            .copy(rangeEnabled = true, startAyah = key.ayah, endAyah = key.ayah, rangeRepeatCount = chosen)
            .normalized(count)
        // A passage repeat replaces the per-ayah repeat of the preferences.
        val prefs = SurahReaderPreferences.load().copy(repeatCount = 1)
        prefs.save()
        practice.save(key.surah)
        start(surah, prefs, practice, key)
    }

    /** Plays one ayah once with the current reciter (an ayah with a mistake in «По памяти»); nothing is saved. */
    fun listenOnce(key: AyahKey) {
        withSurah(key.surah) { surah ->
            val practice = ReaderPracticeSettings.load(key.surah, surah.ayahs.size)
                .copy(rangeEnabled = true, startAyah = key.ayah, endAyah = key.ayah, rangeRepeatCount = 1)
                .normalized(surah.ayahs.size)
            start(surah, SurahReaderPreferences.load().copy(repeatCount = 1), practice, key)
        }
    }

    private fun startAt(key: AyahKey) {
        withSurah(key.surah) { surah ->
            start(surah, SurahReaderPreferences.load(), ReaderPracticeSettings.load(key.surah, surah.ayahs.size), key)
        }
    }

    private fun start(
        surah: SurahWithAyahs,
        prefs: SurahReaderPreferences,
        practice: ReaderPracticeSettings,
        key: AyahKey,
    ) {
        val sorted = surah.ayahs.sortedBy { it.numberInSurah }
        val index = sorted.indexOfFirst { it.numberInSurah == key.ayah }.coerceAtLeast(0)
        // The person started a listening (the play button of the top bar, "Listen from here", "Repeat"); a sound that already plays
        // in this surah only moves on, which is not a new listening.
        if (!playback.isSoundOn(surah.surah.number)) ReadingTelemetry.logAudioPlayStarted(AnalyticsValues.PLACE_MUSHAF)
        playback.start(surah.copy(ayahs = sorted), prefs, practice, index, autoplay = true)
    }

    // -- The sheet of an ayah ---------------------------------------------------------------------------------------

    private val sheetKey = MutableStateFlow<AyahKey?>(null)

    /** The ayah whose sheet is open, or null. */
    val sheetAyah: StateFlow<AyahKey?> = sheetKey

    fun openSheet(key: AyahKey) {
        markedAyah = key
        sheetKey.value = key
    }

    fun closeSheet() {
        sheetKey.value = null
    }

    private val eventChannel = Channel<MushafEvent>(Channel.BUFFERED)
    val events: Flow<MushafEvent> = eventChannel.receiveAsFlow()

    /** "I know this ayah": the ayah becomes an OLD passage of its own (or joins the neighbours). */
    fun markAyahKnown(key: AyahKey) {
        logAyahAction(AnalyticsValues.AYAH_MARK_KNOWN)
        viewModelScope.launch {
            try {
                hifz.markKnown(key.surah, key.ayah, key.ayah, ticker.day.value)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                eventChannel.trySend(MushafEvent.StatusFailed)
            }
        }
    }

    /** "Remove from learned": the ayah leaves its passage. */
    fun forgetAyah(key: AyahKey) {
        logAyahAction(AnalyticsValues.AYAH_FORGET)
        viewModelScope.launch {
            try {
                hifz.forget(key.surah, key.ayah, key.ayah)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                eventChannel.trySend(MushafEvent.StatusFailed)
            }
        }
    }

    fun saveNote(key: AyahKey, note: String) {
        // Removing a note (a blank text) is not "note saved"; the text itself never goes to the telemetry.
        if (note.isNotBlank()) logAyahAction(AnalyticsValues.AYAH_NOTE_SAVED)
        // The number of the ayah in the whole Quran, no text needed.
        surahViewModel.upsertNote(QuranFacts.firstAyahNumber(key.surah) + key.ayah - 1, key.surah, note)
    }

    // -- Telemetry of the ayah sheet and the sheet "Go to" -------------------------------------------------------

    /** An action of the ayah sheet ([AnalyticsValues.AYAH_COPY] ...): the ones that happen in the screen call this; the others are logged here. */
    fun logAyahAction(action: String) = ReadingTelemetry.logAyahAction(action, AnalyticsValues.PLACE_MUSHAF)

    /** The sheet "Go to" took the person to [target] from the pages ([currentPage] is the page on screen). */
    fun logGoTo(target: GoToTarget, currentPage: Int) =
        ReadingTelemetry.logGoto(ReadingTelemetry.gotoKind(MushafPages.firstAyahOf(currentPage).surah, target.surah, target.ayah))

    // -- "Check yourself" on the page --------------------------------------------------------------------------------

    private val _check = MutableStateFlow<PageCheck?>(null)

    /** The running check of a page; null when the mode is off. */
    val check: StateFlow<PageCheck?> = _check

    private val _exitPrompt = MutableStateFlow(false)

    /** The "leave Check yourself?" question is open. */
    val exitPrompt: StateFlow<Boolean> = _exitPrompt

    private val _saving = MutableStateFlow(false)

    /** The result is being written. */
    val saving: StateFlow<Boolean> = _saving

    private val savedChannel = Channel<CheckSaved>(Channel.BUFFERED)

    /** One value per result written. */
    val saved: Flow<CheckSaved> = savedChannel.receiveAsFlow()

    /** The eye button and "Check yourself from here": the ayahs of [page] from [from] (or the first) to its end, all hidden. */
    fun startCheck(page: MushafPage, from: AyahKey?) {
        PageCheck.of(page, from)?.let { _check.value = it }
    }

    fun reveal() {
        _check.value = _check.value?.reveal()
    }

    fun mark(mark: AyahMark) {
        _check.value = _check.value?.mark(mark)
    }

    /** The close button and the back gesture: asks first when ayahs were answered but some remain. */
    fun requestExit() {
        val check = _check.value ?: return
        if (!check.finished && check.markedCount > 0) _exitPrompt.value = true else exitCheck()
    }

    fun dismissExitPrompt() {
        _exitPrompt.value = false
    }

    fun exitCheck() {
        _exitPrompt.value = false
        _check.value = null
    }

    /**
     * Writes the result of the finished check: [grade] for what was checked, [hard] as the difficult ayahs. Every surah part of the page
     * is its own record: it counts as the lesson's repetition when the range is exactly a passage that is due today (`CheckRouting`, B2),
     * otherwise it is only logged (stages and due days do not change).
     */
    fun finishCheck(grade: ReviewGrade, hard: Set<AyahKey>) {
        val check = _check.value ?: return
        if (!check.finished || _saving.value) return
        _saving.value = true
        viewModelScope.launch {
            try {
                val asReview = writeParts(check.parts(hard)) { grade }
                savedChannel.trySend(if (asReview) CheckSaved.Review else CheckSaved.Check)
                AppTelemetry.logEvent("check_completed", mapOf("grade" to grade.name.lowercase()))
                exitCheck()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Leave the sheet open: the person can try again.
                AppTelemetry.logError(e, context = "mushaf_check_save_failed")
            } finally {
                _saving.value = false
            }
        }
    }

    /**
     * Writes the result of a «По памяти» session (MEMORY_MODE_PLAN stage 3), once, when it ends: every part of [MemoryPass.parts] with
     * the grade of the recall rule ([RecallGrading.suggest]: clean - GOOD, some hard - HARD, half or more - FORGOT), its hard ayahs (a
     * mistake or a hint) into the difficult places. Through the same [CheckRouting] as "Check yourself": a part that is exactly a passage
     * of today's lesson counts as its repetition, anything else is a CHECK record. [onDone] gets what was written (null when nothing was
     * judged or the write failed: the session still ends, the result is only not kept).
     */
    fun saveMemory(pass: MemoryPass, onDone: (CheckSaved?) -> Unit = {}) {
        val parts = pass.parts()
        if (parts.isEmpty()) {
            onDone(null)
            return
        }
        viewModelScope.launch {
            val saved = try {
                val asReview = writeParts(parts) { RecallGrading.suggest(it.last - it.first + 1, it.hard.size) }
                AppTelemetry.logEvent(
                    "memory_saved",
                    mapOf(
                        "ayahs" to parts.sumOf { it.last - it.first + 1 }.toString(),
                        "hard" to parts.sumOf { it.hard.size }.toString(),
                        "as_review" to asReview.toString(),
                    ),
                )
                if (asReview) CheckSaved.Review else CheckSaved.Check
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                AppTelemetry.logError(e, context = "mushaf_memory_save_failed")
                null
            }
            onDone(saved)
        }
    }

    /** Writes [parts] (one surah each): a lesson repetition when the range is exactly a passage due today, else a check. True when one counted for the lesson. */
    private suspend fun writeParts(parts: List<PageCheckPart>, gradeOf: (PageCheckPart) -> ReviewGrade): Boolean {
        val today = ticker.day.value
        val lesson = runCatching { hifz.lesson(today).first() }.getOrNull()
        var asReview = false
        for (part in parts) {
            val range = AyahRange(part.surah, part.first, part.last)
            val grade = gradeOf(part)
            when (val action = CheckRouting.choose(lesson, range)) {
                is CheckAction.Review -> {
                    hifz.review(action.passageId, grade, part.hard, today)
                    asReview = true
                }
                CheckAction.LogCheck -> hifz.logCheck(range.surah, range.startAyah, range.endAyah, grade, part.hard, today)
            }
        }
        return asReview
    }

    override fun onCleared() {
        flushReadingPosition()
        // The person left the pages: the one `reader_closed` of this visit (nothing when it was under 3 seconds).
        visit.finishAndLog()
        // Leaving the pages after reading brings the store's rate card (unless another reading screen replaced this one).
        tj.app.quran_todo.ui.store.ReadingReview.onVisitFinished(visit.shownSeconds())
        super.onCleared()
    }

    private companion object {
        /** The position is written this long after the pager stops changing. */
        const val READING_POSITION_DELAY_MS = 400L

        /** Pages farther than this from the one on screen leave the state of the screen (the store still has them). */
        const val KEEP_PAGES = 6

        /** Ayahs whose two words of the text are one word of the mushaf layout: the ayah to the index of the first of them. */
        internal val LayoutJoins: Map<AyahKey, Int> = mapOf(AyahKey(37, 130) to 2)
    }
}
