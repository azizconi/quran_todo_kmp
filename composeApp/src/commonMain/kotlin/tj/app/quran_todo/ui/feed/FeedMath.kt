package tj.app.quran_todo.ui.feed

import tj.app.quran_todo.common.mushaf.MushafPages
import tj.app.quran_todo.data.bundled.QuranFacts
import tj.app.quran_todo.khatm.KhatmMath
import tj.app.quran_todo.khatm.KhatmState

/** One ayah of the whole Quran as a position of the feed: [index] is 0-based over the 6236 ayahs. */
data class FeedPosition(val index: Int, val surah: Int, val ayah: Int)

/** The pure rules of the translation feed (task L): positions, the paging window, the khatm mapping. Shared by Android and iOS. */
object FeedMath {
    const val TOTAL = QuranFacts.AYAH_COUNT

    /** How many ayahs around the current one are kept ready (their surahs are loaded). */
    const val WINDOW_RADIUS = 3

    fun clamp(index: Int): Int = index.coerceIn(0, TOTAL - 1)

    /** The 0-based index of [surah]:[ayah]; a place that does not exist is clamped to the nearest one. */
    fun indexOf(surah: Int, ayah: Int): Int {
        val s = surah.coerceIn(1, QuranFacts.SURAH_COUNT)
        val a = ayah.coerceIn(1, QuranFacts.ayahCount(s))
        return QuranFacts.firstAyahNumber(s) + a - 2
    }

    fun positionOf(index: Int): FeedPosition {
        val i = clamp(index)
        val number = i + 1
        var surah = 1
        while (surah < QuranFacts.SURAH_COUNT && QuranFacts.firstAyahNumber(surah + 1) <= number) surah++
        return FeedPosition(i, surah, number - QuranFacts.firstAyahNumber(surah) + 1)
    }

    /** The surahs that hold the ayahs [index] - [radius] .. [index] + [radius], in order (one to three of them for a small radius). */
    fun windowSurahs(index: Int, radius: Int = WINDOW_RADIUS): List<Int> {
        val first = positionOf(clamp(index - radius)).surah
        val last = positionOf(clamp(index + radius)).surah
        return (first..last).toList()
    }

    fun pageOf(index: Int): Int = positionOf(index).let { MushafPages.pageOf(it.surah, it.ayah) }

    fun juzOf(index: Int): Int = MushafPages.juzOf(pageOf(index))

    /** Share of the whole Quran up to and including the ayah at [index], 0..1. */
    fun quranFraction(index: Int): Float = (clamp(index) + 1).toFloat() / TOTAL

    fun quranPercent(index: Int): Int = ((clamp(index) + 1) * 100L / TOTAL).toInt()

    /**
     * The last page that is fully read when the person stands on the ayah at [index]: the page of the ayah when it is the last one of
     * its page, else the page before (0 before the end of the first page).
     */
    fun completedPage(index: Int): Int {
        val page = pageOf(index)
        val last = MushafPages.ayahNumbersOf(page).last
        return if (clamp(index) + 1 >= last) page else page - 1
    }

    /** Where the current place is inside the plan, 0..1; null without a plan or outside its pages. */
    fun planFraction(state: KhatmState?, index: Int): Float? {
        state ?: return null
        val plan = state.plan
        val page = pageOf(index)
        if (page < plan.startPage || page > plan.endPage) return null
        return (page - plan.startPage + 1).toFloat() / plan.totalPages.coerceAtLeast(1)
    }

    fun planPercent(state: KhatmState?, index: Int): Int? = planFraction(state, index)?.let { (it * 100).toInt().coerceIn(0, 100) }

    /** How much of the mushaf the plan has marked as read (the last read page over 604), for the edge indicator; null without a plan. */
    fun planReadFraction(state: KhatmState?): Float? {
        state ?: return null
        if (KhatmMath.pagesRead(state) <= 0) return 0f
        return state.progress.lastPage.toFloat() / MushafPages.COUNT
    }

    /**
     * The page to offer "mark the khatm up to page N" for, or null: there is a plan that is not finished, and the pages up to
     * [completedPage] are inside it and beyond what is marked.
     */
    fun khatmOffer(state: KhatmState?, index: Int): Int? {
        state ?: return null
        if (KhatmMath.isComplete(state)) return null
        val page = completedPage(index).coerceAtMost(state.plan.endPage)
        return page.takeIf { it >= state.plan.startPage && it > state.progress.lastPage }
    }
}
