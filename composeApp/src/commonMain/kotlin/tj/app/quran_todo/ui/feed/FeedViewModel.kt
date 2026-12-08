package tj.app.quran_todo.ui.feed

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import tj.app.quran_todo.common.analytics.AnalyticsEvents
import tj.app.quran_todo.common.analytics.AnalyticsParams
import tj.app.quran_todo.common.analytics.AnalyticsValues
import tj.app.quran_todo.common.analytics.AppTelemetry
import tj.app.quran_todo.common.analytics.ReadingTelemetry
import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.data.bundled.QuranFacts
import tj.app.quran_todo.khatm.KhatmState
import tj.app.quran_todo.ui.bookmarks.BookmarkStore
import tj.app.quran_todo.ui.i18n.feedCopy
import tj.app.quran_todo.ui.navigation.Dest
import tj.app.quran_todo.ui.navigation.Origin
import tj.app.quran_todo.ui.reader.SurahScrubber
import tj.app.quran_todo.ui.reading.ReadingPlace
import tj.app.quran_todo.ui.reading.ReadingSurface
import tj.app.quran_todo.ui.today.DailyActivity

/** One ayah of the feed: the Arabic text (no bismillah line), the translation of the chosen edition (null when there is none) and the surah name. */
@Immutable
data class FeedAyah(
    val index: Int,
    val surah: Int,
    val ayah: Int,
    val surahName: String,
    val arabic: String,
    val translation: String?,
) {
    /** "2:153". */
    val reference: String get() = "$surah:$ayah"
}

/** The ayahs of one surah as the feed needs them; [translationMissing] when no translation could be read for it. */
class FeedSurah(
    val number: Int,
    val ayahs: List<FeedAyah>,
    val translationMissing: Boolean,
    /** The language of the translation edition (it can differ from the language of the interface); the voice of "Listen to the translation" speaks it. */
    val translationLanguage: AppLanguage? = null,
)

/** One surah of the picker and of the title: the name the app shows, other names people type, and the Arabic name. */
@Immutable
data class FeedSurahName(
    val number: Int,
    val name: String,
    val alternatives: List<String> = emptyList(),
    val arabic: String = "",
)

/** Where the person is, for the title of the screen: "Al-Baqarah", "2:255", juz 3, 12 %. */
@Immutable
data class FeedPlace(
    val surah: Int,
    val ayah: Int,
    val surahName: String,
    val juz: Int,
    val percent: Int,
) {
    /** "2:255". */
    val reference: String get() = "$surah:$ayah"
}

/** Where the text of the feed comes from (the loaded Quran and the chosen translation edition); a fake in the tests. */
interface FeedSource {
    /** The surah [surah] in [language] (the language picks the translation edition and the surah names), or null when it cannot be read. */
    suspend fun load(surah: Int, language: AppLanguage): FeedSurah?

    /** The 114 surahs with their names in [language], for the picker and the title; empty when the names cannot be read. */
    suspend fun surahNames(language: AppLanguage): List<FeedSurahName> = emptyList()
}

private val NothingPlays: StateFlow<Pair<Int, Int>?> = MutableStateFlow(null)
private val NoReadTranslation: StateFlow<Boolean> = MutableStateFlow(false)

/** The recitation of the feed. The player of the app plays it; a fake in the tests. */
interface FeedAudio {
    /** Plays [surah]:[ayah]; the same ayah again pauses or resumes it. */
    fun listen(surah: Int, ayah: Int)

    /** Plays from [surah]:[ayah] to the end of the surah, one ayah after the other (the screen follows the sound). */
    fun listenFrom(surah: Int, ayah: Int) = listen(surah, ayah)

    /** Stops the sound. */
    fun stop() = Unit

    /** (surah, ayah) that sounds, is being prepared or stands paused halfway; null when nothing is on (stopped, or ended by itself). */
    val playing: StateFlow<Pair<Int, Int>?> get() = NothingPlays
}

/** What the feed keeps between launches. [UiPrefs] stands behind it; a fake in the tests. */
interface FeedPrefs {
    /** The 0-based index the person stopped at, or null for a first start. */
    fun savedIndex(): Int?

    fun saveIndex(index: Int)

    /** The one place of reading (the text, the pages and the feed share it); null on a first use. */
    fun place(): ReadingPlace? =
        savedIndex()?.let { FeedMath.positionOf(it) }?.let { ReadingPlace(it.surah, it.ayah, ReadingSurface.SCROLL) }

    /** Saves the place of the ayah at [index] as the place of reading (surface SCROLL). */
    fun savePlace(index: Int) = saveIndex(index)

    val showArabic: StateFlow<Boolean>
    fun setShowArabic(value: Boolean)

    /** The size of the translation, in sp / points, from the setting of the reader. */
    val textSize: StateFlow<Int>

    /** «After an ayah read the translation» (shared with the player of the reading). */
    val readTranslation: StateFlow<Boolean> get() = NoReadTranslation
    fun setReadTranslation(value: Boolean) = Unit

    /** The one-time hint «Листайте вверх» was shown already. */
    fun hintDone(): Boolean = true
    fun markHintDone() = Unit
}

/** What the feed screen draws. */
@Immutable
data class FeedUi(
    val loaded: Boolean = false,
    val index: Int = 0,
    val total: Int = FeedMath.TOTAL,
    /** The ayahs of the window by [FeedAyah.index]; an ayah that is not here yet is drawn as an empty page. */
    val ayahs: Map<Int, FeedAyah> = emptyMap(),
    /** The surah of the current ayah could not be read at all (no text, or no translation on this phone). */
    val translationMissing: Boolean = false,
    /** The language of the translation of the current surah, for the voice. */
    val translationLanguage: AppLanguage? = null,
    val showArabic: Boolean = true,
    val textSize: Int = 16,
    // The edge indicator
    val quranFraction: Float = 0f,
    val quranPercent: Int = 0,
    val juz: Int = 1,
    /** The page of the mushaf the current ayah is on (this was `page` before stage 3; `page` is now the page of the pager). */
    val mushafPage: Int = 1,
    /** Where the current place is inside the active khatm plan, 0..1; null without a plan. */
    val planFraction: Float? = null,
    val planPercent: Int? = null,
    /** How much the plan has marked as read, as a share of the mushaf; null without a plan. */
    val planReadFraction: Float? = null,
    /** The page that "mark the khatm" would mark; null when there is nothing to offer. */
    val khatmOfferPage: Int? = null,
    /** The surahs of the picker and the names of the title (empty until they are read). */
    val surahNames: List<FeedSurahName> = emptyList(),
    /** The place the feed would continue from (the one place of reading); null on a first use. */
    val resumeIndex: Int? = null,
    /** The picker of the surah and the ayah is open (the card's "Choose a surah", or the title button). */
    val picking: Boolean = false,
    // Stage 3 («Листать»)
    /** The page of the vertical pager, 0-based over [ScrollPages.COUNT]: the ayahs and an end page after every surah. */
    val page: Int = 0,
    val item: ScrollItem = ScrollItem.Ayah(0),
    /** «Аят 255 из 286 · джуз 3». */
    val surahProgress: SurahProgress = SurahProgress(1, QuranFacts.ayahCount(1), 1),
    /** The place of the thumb of the scale along the surah, 0..1. */
    val surahFraction: Float = 0f,
    /** The ayah of the page carries the ribbon. */
    val bookmarked: Boolean = false,
    /** The index of the ayah that sounds now; the pager follows it while [listening]. */
    val playingIndex: Int? = null,
    /** The person pressed «Слушать» here and the sound goes on from ayah to ayah. */
    val listening: Boolean = false,
    /** «After an ayah read the translation» is on. */
    val readTranslation: Boolean = false,
    /** The first-time hint «Листайте вверх» is to be shown (once). */
    val hintVisible: Boolean = false,
    /** The name of the next surah for the end page; null after Al-Nas. */
    val nextSurahName: String? = null,
) {
    val current: FeedAyah? get() = ayahs[index]

    /** The place of the title: the surah name, the reference, the juz and the share of the Quran. */
    val place: FeedPlace
        get() {
            val position = FeedMath.positionOf(index)
            return FeedPlace(
                surah = position.surah,
                ayah = position.ayah,
                surahName = nameOf(position.surah) ?: current?.surahName ?: "№ ${position.surah}",
                juz = juz,
                percent = quranPercent,
            )
        }

    private fun nameOf(surah: Int): String? = surahNames.firstOrNull { it.number == surah }?.name

    /** «Continue · Al-Baqarah, 2:255», or «From the start · Al-Fatihah» on a first use. */
    fun startLabel(language: AppLanguage): String {
        val copy = feedCopy(language)
        val saved = resumeIndex ?: return copy.fromStart(nameOf(1) ?: "№ 1")
        return continueLabel(language, saved)
    }

    /** The primary button of the card: «Continue · Al-Baqarah, 2:255», or «Start · Al-Fatihah» on a first use. */
    fun primaryLabel(language: AppLanguage): String {
        val saved = resumeIndex ?: return feedCopy(language).begin(nameOf(1) ?: "№ 1")
        return continueLabel(language, saved)
    }

    private fun continueLabel(language: AppLanguage, saved: Int): String {
        val position = FeedMath.positionOf(saved)
        return feedCopy(language).continueFrom(nameOf(position.surah) ?: "№ ${position.surah}", "${position.surah}:${position.ayah}")
    }

    /** The ayah at [position] when it is in the window (a SwiftUI page asks for its own, without copying the map). */
    fun ayahAt(position: Int): FeedAyah? = ayahs[position]
}

/**
 * «Листать» (stage 3; the former «Meanings: ayah by ayah», task L): one ayah per screen, translation first, in the order of the Quran, from
 * where the person stopped, with an end page after every surah. It keeps the ayahs of the surahs around the current one ready
 * ([FeedMath.windowSurahs]), saves the place (after [saveDelayMs] of rest) as the one place of reading, and maps the place to the
 * khatm: the plan that exists (`hifz.khatm()`) is shown on the edge indicator and "mark up to page N" is offered, never done without a tap.
 * The sound goes from ayah to ayah and the screen follows it. Nothing here writes the review log or the lesson.
 */
class FeedViewModel(
    private val source: FeedSource,
    private val audio: FeedAudio,
    private val prefs: FeedPrefs,
    khatm: Flow<KhatmState?>,
    private val markKhatmUpTo: suspend (page: Int) -> Unit,
    private val saveDelayMs: Long = SAVE_DELAY_MS,
    /** What the person did today (the goal rings of the Today tab): an ayah the pager rested on counts as met with its meaning. */
    private val activity: DailyActivity? = null,
    /** The bookmarks; without them [toggleBookmark] does nothing. */
    private val bookmarks: BookmarkStore? = null,
) : ViewModel() {
    // Where it starts: the one place of reading (any of the three ways to read wrote it), or the first ayah on a first use.
    private val placeAtStart: Int? = prefs.place()?.feedIndex
    private val index = MutableStateFlow(FeedMath.clamp(placeAtStart ?: 0))
    private val pagerPage = MutableStateFlow(ScrollPages.pageOfIndex(index.value))
    private val resume = MutableStateFlow(placeAtStart)
    private val names = MutableStateFlow<List<FeedSurahName>>(emptyList())
    private val picking = MutableStateFlow(false)
    private val hintShown = MutableStateFlow(!prefs.hintDone())
    private val listening = MutableStateFlow(false)
    private val playingIndex = MutableStateFlow<Int?>(null)
    private var lastPlayed: Pair<Int, Int>? = null
    private var namesLanguage: AppLanguage? = null
    private var started = false
    private var moved = false
    private val loadedSurahs = MutableStateFlow<Map<Int, FeedSurah>>(emptyMap())
    private val failedSurahs = MutableStateFlow<Set<Int>>(emptySet())
    private val loading = HashSet<Int>()
    private var language: AppLanguage? = null
    private var saveJob: Job? = null

    private val plan: StateFlow<KhatmState?> = khatm
        .catch { error ->
            AppTelemetry.logError(throwable = error, context = "feed_khatm_read_failed")
            emit(null)
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val extras = combine(names, resume, picking) { list, saved, pick -> Triple(list, saved, pick) }

    private val bookmarked: Flow<Boolean> = if (bookmarks == null) {
        MutableStateFlow(false)
    } else {
        combine(bookmarks.bookmarks, index) { list, at ->
            val position = FeedMath.positionOf(at)
            list.any { it.surah == position.surah && it.ayah == position.ayah }
        }
    }

    /** What the sound and the first-time hint say, folded into one value so the big combine stays readable. */
    private data class Extras(
        val listening: Boolean,
        val playingIndex: Int?,
        val readTranslation: Boolean,
        val hint: Boolean,
        val bookmarked: Boolean,
        val page: Int,
    )

    private val stage3: Flow<Extras> = combine(
        combine(listening, playingIndex, prefs.readTranslation) { l, p, r -> Triple(l, p, r) },
        combine(hintShown, bookmarked, pagerPage) { h, b, p -> Triple(h, b, p) },
    ) { (l, p, r), (h, b, page) -> Extras(l, p, r, h, b, page) }

    val ui: StateFlow<FeedUi> = combine(
        index,
        loadedSurahs,
        failedSurahs,
        plan,
        combine(prefs.showArabic, prefs.textSize, extras) { a, s, e -> Triple(a, s, e) },
    ) { at, surahs, failed, state, (showArabic, textSize, extra) ->
        Core(at, surahs, failed, state, showArabic, textSize, extra.first, extra.second, extra.third)
    }.combine(stage3) { core, extra -> build(core, extra) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, FeedUi(index = index.value, resumeIndex = resume.value, page = pagerPage.value, item = ScrollPages.itemAt(pagerPage.value)))

    private class Core(
        val at: Int,
        val surahs: Map<Int, FeedSurah>,
        val failed: Set<Int>,
        val state: KhatmState?,
        val showArabic: Boolean,
        val textSize: Int,
        val names: List<FeedSurahName>,
        val resume: Int?,
        val picking: Boolean,
    )

    private fun build(core: Core, extra: Extras): FeedUi {
        val at = core.at
        val position = FeedMath.positionOf(at)
        val total = QuranFacts.ayahCount(position.surah)
        val item = ScrollPages.itemAt(extra.page)
        val next = (item as? ScrollItem.SurahEnd)?.next
        return FeedUi(
            loaded = true,
            index = at,
            ayahs = core.surahs.values.flatMap { it.ayahs }.associateBy { it.index },
            translationMissing = position.surah in core.failed || core.surahs[position.surah]?.translationMissing == true,
            translationLanguage = core.surahs[position.surah]?.translationLanguage,
            showArabic = core.showArabic,
            textSize = core.textSize,
            quranFraction = FeedMath.quranFraction(at),
            quranPercent = FeedMath.quranPercent(at),
            juz = FeedMath.juzOf(at),
            mushafPage = FeedMath.pageOf(at),
            planFraction = FeedMath.planFraction(core.state, at),
            planPercent = FeedMath.planPercent(core.state, at),
            planReadFraction = FeedMath.planReadFraction(core.state),
            khatmOfferPage = FeedMath.khatmOffer(core.state, at),
            surahNames = core.names,
            resumeIndex = core.resume,
            picking = core.picking,
            page = extra.page,
            item = item,
            surahProgress = SurahProgress(ayah = position.ayah, total = total, juz = FeedMath.juzOf(at)),
            surahFraction = SurahScrubber.fractionOf(position.ayah, total),
            bookmarked = extra.bookmarked,
            playingIndex = extra.playingIndex,
            listening = extra.listening,
            readTranslation = extra.readTranslation,
            hintVisible = extra.hint,
            nextSurahName = next?.let { number -> core.names.firstOrNull { it.number == number }?.name },
        )
    }

    init {
        viewModelScope.launch {
            audio.playing.collect { sounding -> onSound(sounding) }
        }
    }

    /** The language of the interface: it picks the translation edition and the surah names. Another language loads the text again. */
    fun setLanguage(value: AppLanguage) {
        loadNames(value)
        if (language == value) return
        language = value
        loadedSurahs.value = emptyMap()
        failedSurahs.value = emptySet()
        loading.clear()
        ensureWindow()
    }

    /** Reads only the surah names of [value] (the card of the Quran tab needs the place, not the text). */
    fun loadNames(value: AppLanguage) {
        if (namesLanguage == value && names.value.isNotEmpty()) return
        namesLanguage = value
        viewModelScope.launch {
            val list = try {
                source.surahNames(value)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                AppTelemetry.logError(throwable = error, context = "feed_names_failed")
                emptyList()
            }
            if (namesLanguage == value) names.value = list
        }
    }

    /**
     * Where the screen opens. [surah] and [ayah] (both given) open on that ayah; null means "continue": from the one place of reading
     * (what «Читать», «Страницы» or «Листать» saved last), or from 1:1 on a first use. [pick] opens the picker of the surah and the ayah
     * first. Only the first call counts, so a rotation does not send the person back to the place of the link.
     */
    fun start(surah: Int?, ayah: Int?, pick: Boolean = false) {
        if (started) return
        started = true
        if (surah != null && surah > 0) {
            val target = FeedMath.indexOf(surah, ayah?.takeIf { it > 0 } ?: 1)
            index.value = target
            pagerPage.value = ScrollPages.pageOfIndex(target)
            persist(target)
        }
        if (pick) picking.value = true
        ensureWindow()
    }

    /** The name of the title button was tapped (or "Choose a surah"): the picker opens. */
    fun openPicker() {
        picking.value = true
    }

    fun closePicker() {
        picking.value = false
    }

    /** The picker chose [surah]:[ayah]: the feed goes there and the picker closes. */
    fun onPicked(surah: Int, ayah: Int) {
        jumpTo(surah, ayah)
        picking.value = false
    }

    /** The card of the Quran tab asks again where the feed would continue (another way to read may have moved the place). */
    fun refreshStart() {
        resume.value = prefs.place()?.feedIndex
    }

    /** The line of the card for [language]: «Continue · Al-Baqarah, 2:255» or «From the start · Al-Fatihah». */
    fun startLabel(language: AppLanguage): String = ui.value.startLabel(language)

    /** The place that is shown in the title. */
    val currentPlace: FeedPlace get() = ui.value.place

    private fun persist(value: Int) {
        moved = true
        prefs.savePlace(value)
        resume.value = value
        activity?.recordFeedAyah(value)
    }

    /**
     * The pager came to rest on [page] (0-based over [ScrollPages.COUNT]): the window is kept ready and the place is saved when the
     * person rests. An end page stands for the last ayah of its surah.
     */
    fun onPagerPage(page: Int) {
        val next = page.coerceIn(0, ScrollPages.COUNT - 1)
        if (next == pagerPage.value) return
        pagerPage.value = next
        val at = ScrollPages.indexOfPage(next)
        if (at == index.value) return
        index.value = at
        moved = true
        ensureWindow()
        saveJob?.cancel()
        saveJob = viewModelScope.launch {
            delay(saveDelayMs)
            persist(at)
        }
    }

    /** The pager moved to the ayah at [value] (the way stage 2 did; kept for the screens that still ask by ayah index). */
    fun onPage(value: Int) = onPagerPage(ScrollPages.pageOfIndex(FeedMath.clamp(value)))

    /** Jumps to [surah]:[ayah] (a link into the feed, or "continue from the reader"); the screen scrolls to [FeedUi.page]. */
    fun jumpTo(surah: Int, ayah: Int) = onPage(FeedMath.indexOf(surah, ayah))

    fun toggleArabic() = prefs.setShowArabic(!prefs.showArabic.value)

    fun listen(ayah: FeedAyah) = audio.listen(ayah.surah, ayah.ayah)

    // -- Bookmark, sound, hint ----------------------------------------------------------------------------------

    /**
     * The ribbon on the ayah of the page: set when there is none, taken off when there is one. Returns the new state; the screen plays
     * the «Успех» feedback only on `true`.
     */
    fun toggleBookmark(): Boolean {
        val store = bookmarks ?: return false
        val position = FeedMath.positionOf(index.value)
        val now = store.toggle(position.surah, position.ayah)
        AppTelemetry.logEvent(
            AnalyticsEvents.BOOKMARK_SET,
            mapOf(AnalyticsParams.SETTING_VALUE to if (now) AnalyticsValues.ON else AnalyticsValues.OFF, AnalyticsParams.SOURCE to AnalyticsValues.PLACE_SCROLL),
        )
        return now
    }

    /**
     * «Слушать»: the sound goes from the ayah of the page to the end of its surah and the pager follows it. On the end page it goes on
     * with the next surah (its page opens on its first ayah); after Al-Nas there is nothing to go on with.
     */
    fun listenFromCurrent() {
        val item = ScrollPages.itemAt(pagerPage.value)
        val target = when (item) {
            is ScrollItem.Ayah -> FeedMath.positionOf(item.index).let { it.surah to it.ayah }
            is ScrollItem.SurahEnd -> (item.next ?: return) to 1
        }
        ReadingTelemetry.logAudioPlayStarted(AnalyticsValues.PLACE_SCROLL)
        listening.value = true
        if (item is ScrollItem.SurahEnd) jumpTo(target.first, target.second)
        audio.listenFrom(target.first, target.second)
    }

    fun stopListening() {
        listening.value = false
        audio.stop()
    }

    /** «After an ayah read the translation» (shared with the player of the reading). */
    fun setReadTranslation(on: Boolean) = prefs.setReadTranslation(on)

    /** The hint «Листайте вверх» was shown: it is not shown again. */
    fun hintDone() {
        if (!hintShown.value) return
        hintShown.value = false
        prefs.markHintDone()
    }

    /**
     * «Открыть в чтении»: the reader on the current ayah; the stack opens it and the place follows. The page here shows the ayah with
     * its translation, so the reader opens with the translation for this visit whatever the saved view is
     * (`Dest.Reader.withTranslation`; owner, 2026-12-08).
     */
    fun openInReader(): Dest.Reader {
        val position = FeedMath.positionOf(index.value)
        return Dest.Reader(surah = position.surah, ayah = position.ayah, origin = Origin.SCROLL, withTranslation = true)
    }

    /** The sound moved: the pager follows it while the person listens here; the end of a surah stops it on the end page. */
    private fun onSound(sounding: Pair<Int, Int>?) {
        if (sounding != null) {
            lastPlayed = sounding
            val at = FeedMath.indexOf(sounding.first, sounding.second)
            playingIndex.value = at
            if (listening.value) onPagerPage(ScrollPages.pageOfIndex(at))
            return
        }
        playingIndex.value = null
        val last = lastPlayed
        lastPlayed = null
        if (!listening.value) return
        listening.value = false
        if (last != null && last.second == QuranFacts.ayahCount(last.first)) {
            // The surah ended by itself: the screen rests on its end page, «Слушать» there goes on with the next one.
            onPagerPage(ScrollPages.endPageOf(last.first))
        }
    }

    /** The tap on "mark the khatm up to page N": the only thing that writes the plan. [onDone] tells whether it was written. */
    fun markKhatm(onDone: (Boolean) -> Unit = {}) {
        val page = ui.value.khatmOfferPage ?: return onDone(false)
        viewModelScope.launch {
            try {
                markKhatmUpTo(page)
                AppTelemetry.logEvent(AnalyticsEvents.KHATM_PROGRESS_MARKED, mapOf(AnalyticsParams.VIA to AnalyticsValues.VIA_UP_TO))
                onDone(true)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                AppTelemetry.logError(throwable = error, context = "feed_khatm_write_failed")
                onDone(false)
            }
        }
    }

    /** "Try again" for a surah whose text did not load. */
    fun retry() {
        failedSurahs.value = emptySet()
        ensureWindow()
    }

    /**
     * Saves the last place at once (the debounce may not have run yet), but only when the person moved: a card that only shows the
     * place must not turn a first use into "continue from 1:1".
     */
    internal fun flushPlace() {
        if (moved) prefs.savePlace(index.value)
    }

    override fun onCleared() {
        flushPlace()
        super.onCleared()
    }

    private fun ensureWindow() {
        val lang = language ?: return
        val wanted = FeedMath.windowSurahs(index.value)
        // Surahs far from the window are dropped: the feed never holds more than the window.
        loadedSurahs.value = loadedSurahs.value.filterKeys { it in wanted }
        for (surah in wanted) {
            if (surah in loadedSurahs.value || surah in failedSurahs.value || !loading.add(surah)) continue
            viewModelScope.launch {
                val result = try {
                    source.load(surah, lang)
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (error: Exception) {
                    AppTelemetry.logError(throwable = error, context = "feed_load_failed")
                    null
                }
                loading.remove(surah)
                if (language != lang) return@launch
                if (result == null) {
                    failedSurahs.value = failedSurahs.value + surah
                } else if (surah in FeedMath.windowSurahs(index.value)) {
                    loadedSurahs.value = loadedSurahs.value + (surah to result)
                }
            }
        }
    }

    companion object {
        const val SAVE_DELAY_MS = 400L
    }
}
