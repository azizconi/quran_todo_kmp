package tj.app.quran_todo.ui.today

import androidx.compose.runtime.Immutable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import tj.app.quran_todo.common.mushaf.MushafPages
import tj.app.quran_todo.data.bundled.QuranFacts
import tj.app.quran_todo.ui.feed.FeedMath

/**
 * What the person did on [day]: the distinct mushaf pages they rested on ([pages], 1..604) and the distinct ayahs they met with their
 * meaning ([ayahs], the 0-based index over the 6236 ayahs of the feed).
 */
@Immutable
data class DayActivityState(
    val day: Int = 0,
    val pages: Set<Int> = emptySet(),
    val ayahs: Set<Int> = emptySet(),
) {
    /** This state on [today]: itself, or an empty day when it belongs to another day (the lazy rollover). */
    fun on(today: Int): DayActivityState = if (day == today) this else DayActivityState(today)
}

/**
 * The per-day activity the goal rings count (docs/redesign/PHASE_2_PLAN.md, section 1). It resets lazily when the epoch day changes:
 * nothing runs at midnight, the first record of the new day (or a read through [DayActivityState.on]) starts it empty. Lists are capped
 * at 604 pages and 6236 ayahs. Stored in [TodayPrefs].
 *
 * Fed by: `MushafViewModel.commitPage`, `ReaderViewModel.commitVisibleAyah` (through `MushafPages.pageOf`), the feed when its pager
 * rests, and `TafsirViewModel` when a commentary is opened.
 */
class DailyActivity(
    private val prefs: TodayPrefs,
    /** The current epoch day (the day ticker of the app). */
    private val today: () -> Int,
) {
    private val _state = MutableStateFlow(prefs.readActivity().on(today()))

    /** The activity as last recorded; read it through [DayActivityState.on] with the current day. */
    val state: StateFlow<DayActivityState> = _state.asStateFlow()

    /** The person rested on mushaf [page] (1..604). */
    fun recordPage(page: Int) {
        if (page !in 1..MushafPages.COUNT) return
        record { current -> if (page in current.pages || current.pages.size >= MAX_PAGES) current else current.copy(pages = current.pages + page) }
    }

    /** The person met the ayah at feed index [index] (0..6235) with its meaning. */
    fun recordMeaningIndex(index: Int) {
        if (index !in 0 until FeedMath.TOTAL) return
        record { current -> if (index in current.ayahs || current.ayahs.size >= MAX_AYAHS) current else current.copy(ayahs = current.ayahs + index) }
    }

    /** The same by the place [surah]:[ayah] (a commentary that was opened); a place that does not exist is ignored. */
    fun recordMeaning(surah: Int, ayah: Int) {
        if (surah !in 1..QuranFacts.SURAH_COUNT || ayah !in 1..QuranFacts.ayahCount(surah)) return
        recordMeaningIndex(FeedMath.indexOf(surah, ayah))
    }

    private fun record(change: (DayActivityState) -> DayActivityState) {
        val day = today()
        var before: DayActivityState? = null
        _state.update { stored ->
            before = stored
            change(stored.on(day))
        }
        val after = _state.value
        if (after != before) prefs.writeActivity(after)
    }

    companion object {
        const val MAX_PAGES = MushafPages.COUNT
        const val MAX_AYAHS = FeedMath.TOTAL
    }
}
