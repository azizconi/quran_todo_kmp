package tj.app.quran_todo.ui.feed

import tj.app.quran_todo.common.mushaf.MushafPages
import tj.app.quran_todo.khatm.KhatmMath
import tj.app.quran_todo.khatm.KhatmPlan
import tj.app.quran_todo.khatm.KhatmProgress
import tj.app.quran_todo.khatm.KhatmState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The positions, the paging window, the edge indicator and the khatm mapping of the translation feed (task L). */
class FeedMathTest {
    private val today = 20_000

    private fun state(lastPage: Int, startPage: Int = 1, endPage: Int = 604): KhatmState {
        val plan = KhatmPlan(today, today + 29, startPage, endPage)
        return KhatmState(plan, KhatmProgress(lastPage = lastPage))
    }

    @Test
    fun positionsRoundTripOverTheWholeQuran() {
        assertEquals(FeedPosition(0, 1, 1), FeedMath.positionOf(0))
        assertEquals(FeedPosition(7, 2, 1), FeedMath.positionOf(7)) // Al-Fatiha has 7 ayahs, so index 7 is 2:1
        assertEquals(FeedPosition(FeedMath.TOTAL - 1, 114, 6), FeedMath.positionOf(FeedMath.TOTAL - 1))
        for (index in 0 until FeedMath.TOTAL step 37) {
            val p = FeedMath.positionOf(index)
            assertEquals(index, FeedMath.indexOf(p.surah, p.ayah))
        }
        assertEquals(FeedMath.indexOf(2, 153), FeedMath.positionOf(FeedMath.indexOf(2, 153)).index)
    }

    @Test
    fun placesThatDoNotExistAreClamped() {
        assertEquals(0, FeedMath.indexOf(0, 0))
        assertEquals(FeedMath.TOTAL - 1, FeedMath.indexOf(200, 200))
        assertEquals(FeedMath.indexOf(1, 7), FeedMath.indexOf(1, 99))
        assertEquals(0, FeedMath.clamp(-5))
        assertEquals(FeedMath.TOTAL - 1, FeedMath.clamp(1_000_000))
    }

    @Test
    fun theWindowHoldsTheSurahsAroundThePlace() {
        // The middle of a long surah needs just that surah.
        assertEquals(listOf(2), FeedMath.windowSurahs(FeedMath.indexOf(2, 100)))
        // Near the start of Al-Baqarah the window reaches back into Al-Fatiha.
        assertEquals(listOf(1, 2), FeedMath.windowSurahs(FeedMath.indexOf(2, 2)))
        // The end of Al-Fatiha sees Al-Baqarah.
        assertEquals(listOf(1, 2), FeedMath.windowSurahs(FeedMath.indexOf(1, 7)))
        // The first and the last ayah of the Quran never leave the range.
        assertEquals(listOf(1), FeedMath.windowSurahs(0, radius = 3).take(1))
        assertEquals(114, FeedMath.windowSurahs(FeedMath.TOTAL - 1).last())
        // A radius of 0 is the surah of the ayah only.
        assertEquals(listOf(112), FeedMath.windowSurahs(FeedMath.indexOf(112, 2), radius = 0))
    }

    @Test
    fun theQuranIndicatorGoesFromZeroToTheEnd() {
        assertTrue(FeedMath.quranFraction(0) > 0f)
        assertEquals(1f, FeedMath.quranFraction(FeedMath.TOTAL - 1))
        assertEquals(100, FeedMath.quranPercent(FeedMath.TOTAL - 1))
        assertEquals(0, FeedMath.quranPercent(0))
        assertTrue(FeedMath.quranPercent(FeedMath.TOTAL / 2) in 49..51)
    }

    @Test
    fun theJuzAndThePageFollowThePlace() {
        assertEquals(1, FeedMath.pageOf(0))
        assertEquals(1, FeedMath.juzOf(0))
        assertEquals(30, FeedMath.juzOf(FeedMath.TOTAL - 1))
        assertEquals(604, FeedMath.pageOf(FeedMath.TOTAL - 1))
        assertEquals(MushafPages.pageOf(2, 153), FeedMath.pageOf(FeedMath.indexOf(2, 153)))
    }

    @Test
    fun aPageIsCompletedOnlyAtItsLastAyah() {
        val page = MushafPages.pageOf(2, 100)
        val numbers = MushafPages.ayahNumbersOf(page)
        // The first ayah of a page: the page before is the one that is read.
        assertEquals(page - 1, FeedMath.completedPage(numbers.first - 1))
        // The last one: the page itself.
        assertEquals(page, FeedMath.completedPage(numbers.last - 1))
        // Page 1 is not read at the first ayah.
        assertEquals(0, FeedMath.completedPage(0))
    }

    @Test
    fun noPlanMeansNoPlanLines() {
        assertNull(FeedMath.planFraction(null, 100))
        assertNull(FeedMath.planPercent(null, 100))
        assertNull(FeedMath.planReadFraction(null))
        assertNull(FeedMath.khatmOffer(null, 100))
    }

    @Test
    fun thePlanFractionIsThePlaceInsideTheplansPages() {
        val s = state(lastPage = 0, startPage = 101, endPage = 200)
        // Before the plan: nothing to say.
        assertNull(FeedMath.planFraction(s, FeedMath.indexOf(1, 1)))
        // On the first page of the plan: one page of a hundred.
        val first = MushafPages.ayahNumbersOf(101).first - 1
        assertEquals(0.01f, FeedMath.planFraction(s, first))
        assertEquals(1, FeedMath.planPercent(s, first))
        // On the last page of the plan: all of it.
        val last = MushafPages.ayahNumbersOf(200).last - 1
        assertEquals(1f, FeedMath.planFraction(s, last))
        // Past the plan: nothing.
        assertNull(FeedMath.planFraction(s, MushafPages.ayahNumbersOf(250).first - 1))
    }

    @Test
    fun theReadPartOfThePlanIsTheLastPageOverTheMushaf() {
        assertEquals(0f, FeedMath.planReadFraction(state(lastPage = 0)))
        assertEquals(0.5f, FeedMath.planReadFraction(state(lastPage = 302)))
        assertEquals(1f, FeedMath.planReadFraction(state(lastPage = 604)))
    }

    @Test
    fun theKhatmOfferIsTheCompletedPageBeyondWhatIsMarked() {
        val s = state(lastPage = 10)
        // Standing on the last ayah of page 12: pages 11 and 12 can be marked, the offer is page 12.
        val endOfTwelve = MushafPages.ayahNumbersOf(12).last - 1
        assertEquals(12, FeedMath.khatmOffer(s, endOfTwelve))
        // In the middle of page 12 only page 11 is read.
        val middleOfTwelve = MushafPages.ayahNumbersOf(12).first - 1
        assertEquals(11, FeedMath.khatmOffer(s, middleOfTwelve))
        // Nothing beyond what is marked: no offer.
        assertNull(FeedMath.khatmOffer(state(lastPage = 12), endOfTwelve))
        assertNull(FeedMath.khatmOffer(state(lastPage = 40), endOfTwelve))
    }

    @Test
    fun theOfferStaysInsideThePlanAndStopsWhenItIsFinished() {
        val partial = state(lastPage = 100, startPage = 101, endPage = 110)
        // Before the plan starts: no offer.
        assertNull(FeedMath.khatmOffer(partial, MushafPages.ayahNumbersOf(50).last - 1))
        // Far past the end: the offer stops at the end page.
        assertEquals(110, FeedMath.khatmOffer(partial, MushafPages.ayahNumbersOf(300).last - 1))
        // A finished plan offers nothing.
        val done = state(lastPage = 110, startPage = 101, endPage = 110)
        assertTrue(KhatmMath.isComplete(done))
        assertNull(FeedMath.khatmOffer(done, MushafPages.ayahNumbersOf(300).last - 1))
        assertNotNull(FeedMath.khatmOffer(partial, MushafPages.ayahNumbersOf(105).last - 1))
    }
}
