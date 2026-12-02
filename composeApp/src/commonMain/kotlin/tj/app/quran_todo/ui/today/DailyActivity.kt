package tj.app.quran_todo.ui.today

import androidx.compose.runtime.Immutable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import tj.app.quran_todo.common.analytics.UsageKind
import tj.app.quran_todo.common.analytics.UsageLedger
import tj.app.quran_todo.common.mushaf.MushafPages
import tj.app.quran_todo.data.bundled.QuranFacts
import tj.app.quran_todo.ui.feed.FeedMath
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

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
 * The ayahs ever met with their meaning, as a bit set over the 6236 ayahs of the feed (index 0..6235). Immutable: [with] returns a new
 * set. Stored as base64 of [BYTES] bytes; a stored text that is broken or of another length reads as an empty set.
 */
@Immutable
class MeaningSeen private constructor(private val bits: ByteArray, val count: Int) {
    operator fun contains(index: Int): Boolean =
        index in 0 until FeedMath.TOTAL && (bits[index shr 3].toInt() and (1 shl (index and 7))) != 0

    /** This set with [index] added; the same set when it is there already or out of range. */
    fun with(index: Int): MeaningSeen {
        if (index !in 0 until FeedMath.TOTAL || index in this) return this
        val copy = bits.copyOf()
        copy[index shr 3] = (copy[index shr 3].toInt() or (1 shl (index and 7))).toByte()
        return MeaningSeen(copy, count + 1)
    }

    @OptIn(ExperimentalEncodingApi::class)
    fun encode(): String = Base64.encode(bits)

    override fun equals(other: Any?): Boolean = other is MeaningSeen && other.count == count && other.bits.contentEquals(bits)

    override fun hashCode(): Int = bits.contentHashCode()

    companion object {
        const val BYTES = (FeedMath.TOTAL + 7) / 8

        val Empty = MeaningSeen(ByteArray(BYTES), 0)

        @OptIn(ExperimentalEncodingApi::class)
        fun decode(text: String?): MeaningSeen {
            if (text.isNullOrBlank()) return Empty
            val bytes = try {
                Base64.decode(text)
            } catch (e: IllegalArgumentException) {
                return Empty
            }
            if (bytes.size != BYTES) return Empty
            // Bits past the last ayah are not ayahs: they are dropped.
            val last = FeedMath.TOTAL - 1
            var count = 0
            for (i in 0..last) if ((bytes[i shr 3].toInt() and (1 shl (i and 7))) != 0) count++
            val clean = ByteArray(BYTES)
            for (i in 0..last) if ((bytes[i shr 3].toInt() and (1 shl (i and 7))) != 0) clean[i shr 3] = (clean[i shr 3].toInt() or (1 shl (i and 7))).toByte()
            return MeaningSeen(clean, count)
        }
    }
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
    /** The on-device counters of what the app is used for (reading, meaning); null in tests. */
    private val ledger: UsageLedger? = null,
    /** The current epoch day (the day ticker of the app). */
    private val today: () -> Int,
) {
    private val _state = MutableStateFlow(prefs.readActivity().on(today()))

    /** The activity as last recorded; read it through [DayActivityState.on] with the current day. */
    val state: StateFlow<DayActivityState> = _state.asStateFlow()

    private val _meaningSeen = MutableStateFlow(prefs.readMeaningSeen())

    /** The ayahs ever met with their meaning (phase 4: the "whole Quran" percent of the goal "Understand"). */
    val meaningSeen: StateFlow<MeaningSeen> = _meaningSeen.asStateFlow()

    /** How many different ayahs were ever met with their meaning (0..6236). */
    val meaningSeenTotal: Int get() = _meaningSeen.value.count

    /** The person rested on mushaf [page] (1..604). */
    fun recordPage(page: Int) {
        if (page !in 1..MushafPages.COUNT) return
        if (page !in _state.value.on(today()).pages) ledger?.add(UsageKind.READING, UsageLedger.AYAHS_PER_PAGE)
        record { current -> if (page in current.pages || current.pages.size >= MAX_PAGES) current else current.copy(pages = current.pages + page) }
    }

    /** The person met the ayah at feed index [index] (0..6235) with its meaning. */
    fun recordMeaningIndex(index: Int) {
        if (index !in 0 until FeedMath.TOTAL) return
        if (index !in _state.value.on(today()).ayahs) ledger?.add(UsageKind.MEANING, 1)
        markSeen(index)
        record { current -> if (index in current.ayahs || current.ayahs.size >= MAX_AYAHS) current else current.copy(ayahs = current.ayahs + index) }
    }

    /** An ayah the pager of «Scroll» rested on: counts as [recordMeaningIndex] and feeds the first-value rule with the day's total. */
    fun recordFeedAyah(index: Int) {
        recordMeaningIndex(index)
        ledger?.firstValue?.feedAyahs(_state.value.on(today()).ayahs.size)
    }

    /** The same by the place [surah]:[ayah] (a commentary that was opened); a place that does not exist is ignored. */
    fun recordMeaning(surah: Int, ayah: Int) {
        if (surah !in 1..QuranFacts.SURAH_COUNT || ayah !in 1..QuranFacts.ayahCount(surah)) return
        recordMeaningIndex(FeedMath.indexOf(surah, ayah))
    }

    private fun markSeen(index: Int) {
        val before = _meaningSeen.value
        val after = before.with(index)
        if (after === before) return
        _meaningSeen.value = after
        prefs.writeMeaningSeen(after)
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
