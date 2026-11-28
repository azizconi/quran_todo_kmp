package tj.app.quran_todo.ui.feed

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import tj.app.quran_todo.ui.today.DailyActivity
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
import tj.app.quran_todo.ui.i18n.feedCopy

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

/** The recitation of one ayah (free). The player of the app plays it; a fake in the tests. */
interface FeedAudio {
    /** Plays [surah]:[ayah]; the same ayah again pauses or resumes it. */
    fun listen(surah: Int, ayah: Int)
}

/** What the feed keeps between launches. [UiPrefs] stands behind it; a fake in the tests. */
interface FeedPrefs {
    /** The 0-based index the person stopped at, or null for a first start. */
    fun savedIndex(): Int?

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
    /** The surahs of the picker and the names of the title (empty until they are read). */
    val surahNames: List<FeedSurahName> = emptyList(),
    /** The place the feed would continue from (the saved `feed_index`); null on a first use. */
    val resumeIndex: Int? = null,
    /** The picker of the surah and the ayah is open (the card's "Choose a surah", or the title button). */
    val picking: Boolean = false,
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
 * «Meanings: ayah by ayah» (the translation feed, task L): one ayah per screen, in the order of the Quran, from where the person stopped. It keeps the ayahs of the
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
    /** What the person did today (the goal rings of the Today tab): an ayah the pager rested on counts as met with its meaning. */
    private val activity: DailyActivity? = null,
) : ViewModel() {
    // Where it starts: the saved place, or the first ayah on a first use. The place of the reader is never used silently.
    private val index = MutableStateFlow(FeedMath.clamp(prefs.savedIndex() ?: 0))
    private val resume = MutableStateFlow(prefs.savedIndex())
    private val names = MutableStateFlow<List<FeedSurahName>>(emptyList())
    private val picking = MutableStateFlow(false)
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

    val ui: StateFlow<FeedUi> = combine(
        index,
        loadedSurahs,
        failedSurahs,
        plan,
        combine(prefs.showArabic, prefs.textSize, extras) { a, s, e -> Triple(a, s, e) },
    ) { at, surahs, failed, state, (showArabic, textSize, extra) ->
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
            surahNames = extra.first,
            resumeIndex = extra.second,
            picking = extra.third,
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, FeedUi(index = index.value, resumeIndex = resume.value))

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
     * Where the screen opens. [surah] and [ayah] (both given) open on that ayah; null means "continue": from the saved place, or from
     * 1:1 on a first use, never from the place of the reader. [pick] opens the picker of the surah and the ayah first. Only the first call
     * counts, so a rotation does not send the person back to the place of the link.
     */
    fun start(surah: Int?, ayah: Int?, pick: Boolean = false) {
        if (started) return
        started = true
        if (surah != null && surah > 0) {
            index.value = FeedMath.indexOf(surah, ayah?.takeIf { it > 0 } ?: 1)
            persist(index.value)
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

    /** The card of the Quran tab asks again where the feed would continue (the feed may have moved the place). */
    fun refreshStart() {
        resume.value = prefs.savedIndex()
    }

    /** The line of the card for [language]: «Continue · Al-Baqarah, 2:255» or «From the start · Al-Fatihah». */
    fun startLabel(language: AppLanguage): String = ui.value.startLabel(language)

    /** The place that is shown in the title. */
    val currentPlace: FeedPlace get() = ui.value.place

    private fun persist(value: Int) {
        moved = true
        prefs.saveIndex(value)
        resume.value = value
        activity?.recordMeaningIndex(value)
    }

    /** The pager moved to the ayah at [value]: the window is kept ready and the place is saved when the person rests. */
    fun onPage(value: Int) {
        val next = FeedMath.clamp(value)
        if (next == index.value) return
        index.value = next
        moved = true
        ensureWindow()
        saveJob?.cancel()
        saveJob = viewModelScope.launch {
            delay(saveDelayMs)
            persist(next)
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

    /**
     * Saves the last place at once (the debounce may not have run yet), but only when the person moved: a card that only shows the
     * place must not turn a first use into "continue from 1:1".
     */
    internal fun flushPlace() {
        if (moved) prefs.saveIndex(index.value)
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
