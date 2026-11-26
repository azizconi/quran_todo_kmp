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
import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.khatm.KhatmState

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

/** Where the text of the feed comes from (the loaded Quran and the chosen translation edition); a fake in the tests. */
interface FeedSource {
    /** The surah [surah] in [language] (the language picks the translation edition and the surah names), or null when it cannot be read. */
    suspend fun load(surah: Int, language: AppLanguage): FeedSurah?
}

/** The recitation of one ayah (free). The player of the app plays it; a fake in the tests. */
interface FeedAudio {
    /** Plays [surah]:[ayah]; the same ayah again pauses or resumes it. */
    fun listen(surah: Int, ayah: Int)
}

/** What the feed keeps between launches. [UiPrefs] stands behind it; a fake in the tests. */
interface FeedPrefs {
    /** The 0-based index the person stopped at, or null for a first start. */
    fun savedIndex(): Int?

    /** Where the text reader stopped ("2:153" as the first guess for a first start), or null. */
    fun readerIndex(): Int?
    fun saveIndex(index: Int)
    val showArabic: StateFlow<Boolean>
    fun setShowArabic(value: Boolean)

    /** The size of the translation, in sp / points, from the setting of the reader. */
    val textSize: StateFlow<Int>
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
    val page: Int = 1,
    /** Where the current place is inside the active khatm plan, 0..1; null without a plan. */
    val planFraction: Float? = null,
    val planPercent: Int? = null,
    /** How much the plan has marked as read, as a share of the mushaf; null without a plan. */
    val planReadFraction: Float? = null,
    /** The page that "mark the khatm" would mark; null when there is nothing to offer. */
    val khatmOfferPage: Int? = null,
) {
    val current: FeedAyah? get() = ayahs[index]

    /** The ayah at [position] when it is in the window (a SwiftUI page asks for its own, without copying the map). */
    fun ayahAt(position: Int): FeedAyah? = ayahs[position]
}

/**
 * The translation feed (task L): one ayah per screen, in the order of the Quran, from where the person stopped. It keeps the ayahs of the
 * surahs around the current one ready ([FeedMath.windowSurahs]), saves the place (after [saveDelayMs] of rest), and maps the place to the
 * khatm: the plan that exists (`hifz.khatm()`) is shown on the edge indicator and "mark up to page N" is offered, never done without a tap.
 * Nothing here writes the review log or the lesson.
 */
class FeedViewModel(
    private val source: FeedSource,
    private val audio: FeedAudio,
    private val prefs: FeedPrefs,
    khatm: Flow<KhatmState?>,
    private val markKhatmUpTo: suspend (page: Int) -> Unit,
    private val saveDelayMs: Long = SAVE_DELAY_MS,
) : ViewModel() {
    private val index = MutableStateFlow(FeedMath.clamp(prefs.savedIndex() ?: prefs.readerIndex() ?: 0))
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

    val ui: StateFlow<FeedUi> = combine(index, loadedSurahs, failedSurahs, plan, combine(prefs.showArabic, prefs.textSize) { a, s -> a to s }) {
            at, surahs, failed, state, (showArabic, textSize),
        ->
        val position = FeedMath.positionOf(at)
        FeedUi(
            loaded = true,
            index = at,
            ayahs = surahs.values.flatMap { it.ayahs }.associateBy { it.index },
            translationMissing = position.surah in failed || surahs[position.surah]?.translationMissing == true,
            translationLanguage = surahs[position.surah]?.translationLanguage,
            showArabic = showArabic,
            textSize = textSize,
            quranFraction = FeedMath.quranFraction(at),
            quranPercent = FeedMath.quranPercent(at),
            juz = FeedMath.juzOf(at),
            page = FeedMath.pageOf(at),
            planFraction = FeedMath.planFraction(state, at),
            planPercent = FeedMath.planPercent(state, at),
            planReadFraction = FeedMath.planReadFraction(state),
            khatmOfferPage = FeedMath.khatmOffer(state, at),
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, FeedUi(index = index.value))

    /** The language of the interface: it picks the translation edition and the surah names. Another language loads the text again. */
    fun setLanguage(value: AppLanguage) {
        if (language == value) return
        language = value
        loadedSurahs.value = emptyMap()
        failedSurahs.value = emptySet()
        loading.clear()
        ensureWindow()
    }

    /** The pager moved to the ayah at [value]: the window is kept ready and the place is saved when the person rests. */
    fun onPage(value: Int) {
        val next = FeedMath.clamp(value)
        if (next == index.value) return
        index.value = next
        ensureWindow()
        saveJob?.cancel()
        saveJob = viewModelScope.launch {
            delay(saveDelayMs)
            prefs.saveIndex(next)
        }
    }

    /** Jumps to [surah]:[ayah] (a link into the feed, or "continue from the reader"); the screen scrolls to [FeedUi.index]. */
    fun jumpTo(surah: Int, ayah: Int) = onPage(FeedMath.indexOf(surah, ayah))

    fun toggleArabic() = prefs.setShowArabic(!prefs.showArabic.value)

    fun listen(ayah: FeedAyah) = audio.listen(ayah.surah, ayah.ayah)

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

    override fun onCleared() {
        // The last place is saved at once (the debounce may not have run yet).
        prefs.saveIndex(index.value)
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
