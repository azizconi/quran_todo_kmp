package tj.app.quran_todo.hifz

import tj.app.quran_todo.hifz.model.Passage
import tj.app.quran_todo.hifz.model.ReviewGrade
import tj.app.quran_todo.hifz.model.ReviewKind
import tj.app.quran_todo.hifz.schedule.Manzil
import tj.app.quran_todo.hifz.schedule.ManzilPortion
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The Old block by whole mushaf pages (phase 6). In `Fx` ten ayahs of a surah make a page: ayahs 1-10 are page 200 of surah 2. */
class ManzilPagesTest {
    private val m = Fx.flat
    private val today = 100

    /** [count] passages of 5 ayahs, each on a page of its own (ayahs 1-5, 11-15, 21-25 ...), never reviewed. */
    private fun onePerPage(count: Int, last: (Int) -> Int? = { null }): List<Passage> =
        (1..count).map { i -> Fx.passage(i.toLong(), 2, 10 * (i - 1) + 1, 10 * (i - 1) + 5, last = last(i)) }

    private fun ids(portion: ManzilPortion) = portion.items.map { it.passage.id }

    @Test
    fun theDayCoversAWholeNumberOfPagesRoundedUp() {
        // 10 pages over 4 days: ceil(10 / 4) = 3 pages a day, the oldest first (never reviewed, then the mushaf order).
        val portion = Manzil.portionByPages(onePerPage(10), emptyList(), 4, m, today)
        assertEquals(3, portion.pageQuota)
        assertEquals(listOf(1L, 2L, 3L), ids(portion))
        assertEquals(listOf(200, 201, 202), portion.pages)
        assertTrue(portion.byPages)
        assertEquals(4, portion.cycleDays)
    }

    @Test
    fun aSmallCircleStillTakesAtLeastOnePage() {
        val portion = Manzil.portionByPages(onePerPage(2), emptyList(), 30, m, today)
        assertEquals(1, portion.pageQuota)
        assertEquals(listOf(1L), ids(portion))
    }

    @Test
    fun passagesOnTheSamePageComeTogetherSoAPageIsNotLeftHalfDone() {
        // Passages 1 and 2 share page 200 (ayahs 1-5 and 6-10), passage 3 is on page 201: one page a day takes both on page 200.
        val old = listOf(Fx.passage(1, 2, 1, 5), Fx.passage(2, 2, 6, 10), Fx.passage(3, 2, 11, 15), Fx.passage(4, 2, 21, 25))
        val portion = Manzil.portionByPages(old, emptyList(), 3, m, today)
        assertEquals(1, portion.pageQuota)
        assertEquals(listOf(1L, 2L), ids(portion))
        assertEquals(listOf(200), portion.pages)
    }

    @Test
    fun aPassageOnTwoPagesCountsBothAndIsTakenWhole() {
        // Ayahs 8-13 of surah 2 start on pages 200 and 201; the quota of 1 page is crossed by it: taken whole.
        val old = listOf(Fx.passage(1, 2, 8, 13), Fx.passage(2, 2, 21, 25), Fx.passage(3, 2, 31, 35))
        val portion = Manzil.portionByPages(old, emptyList(), 4, m, today)
        assertEquals(1, portion.pageQuota)
        assertEquals(listOf(1L), ids(portion))
        assertEquals(listOf(200, 201), portion.pages)
        assertEquals(200, portion.items.single().firstPage)
        assertEquals(201, portion.items.single().lastPage)
    }

    @Test
    fun anAyahThatCrossesAPageBelongsToThePageItStartsOn() {
        // Ayahs 1-3 start on page 10, ayahs 4-6 on page 11 (ayah 3 may run on to page 11, it is still page 10).
        val metrics = Fx.metrics(page = { _, ayah -> if (ayah <= 3) 10 else 11 })
        val first = Fx.passage(1, 2, 1, 3)
        val second = Fx.passage(2, 2, 3, 4)
        assertEquals(10..10, Manzil.pagesOf(first, metrics))
        assertEquals(10..11, Manzil.pagesOf(second, metrics))
    }

    @Test
    fun whatWasRepeatedTodayCountsIntoTheQuotaAndStaysInThePortion() {
        val old = onePerPage(10)
        val planned = ids(Manzil.portionByPages(old, emptyList(), 4, m, today))
        assertEquals(listOf(1L, 2L, 3L), planned)

        val log = listOf(Fx.log(2, 2, 11, 15, ReviewKind.OLD, ReviewGrade.GOOD, today))
        val reviewed = old.map { if (it.id == 2L) it.copy(lastReviewedEpochDay = today) else it }
        val portion = Manzil.portionByPages(reviewed, log, 4, m, today)
        assertEquals(planned, ids(portion), "the portion does not jump during the day")
        assertEquals(listOf(false, true, false), portion.items.map { it.done })
        assertEquals(ReviewGrade.GOOD, portion.items[1].grade)
    }

    @Test
    fun aPassageIsNotRepeatedBeforeItsDaysHavePassed() {
        // Passage 1 was repeated 2 days ago and the circle is 4 days: it waits; the portion takes the next ones.
        val portion = Manzil.portionByPages(onePerPage(10) { if (it == 1) today - 2 else null }, emptyList(), 4, m, today)
        assertFalse(1L in ids(portion))
        assertEquals(listOf(2L, 3L, 4L), ids(portion))
    }

    @Test
    fun theItemsAreInTheOrderOfTheMushafWithAPageRangeEach() {
        val old = listOf(
            Fx.passage(1, 114, 1, 3, last = 5),
            Fx.passage(2, 2, 1, 5, last = 1),
            Fx.passage(3, 78, 1, 5, last = 3),
        )
        val portion = Manzil.portionByPages(old, emptyList(), 1, m, today)
        assertEquals(listOf(2L, 3L, 1L), ids(portion))
        assertEquals(listOf(200, 7800, 11400), portion.items.map { it.firstPage })
    }

    @Test
    fun anUnknownPageFallsBackToCharacters() {
        val noPages = Fx.metrics(page = { _, _ -> 0 })
        assertNull(noPages.pageOrNull(2, 1))
        val old = onePerPage(5)
        val byPages = Manzil.portionByPages(old, emptyList(), 2, noPages, today)
        val byChars = Manzil.portion(old, emptyList(), 2, noPages, today)
        assertFalse(byPages.byPages)
        assertTrue(byPages.pages.isEmpty())
        assertEquals(ids(byChars), ids(byPages))
        assertEquals(byChars.quota, byPages.quota)
        assertEquals(listOf(null, null, null), byPages.items.map { it.firstPage })
    }

    @Test
    fun oneUnknownPageInTheCircleMakesTheWholeDayCountCharacters() {
        val partly = Fx.metrics(page = { surah, ayah -> if (surah == 2 && ayah in 21..25) 0 else surah * 100 + (ayah - 1) / 10 })
        val old = onePerPage(3)
        val portion = Manzil.portionByPages(old, emptyList(), 3, partly, today)
        assertFalse(portion.byPages)
        assertEquals(ids(Manzil.portion(old, emptyList(), 3, partly, today)), ids(portion))
    }

    @Test
    fun anEmptyCircleHasNoPortionAndNoPages() {
        val portion = Manzil.portionByPages(emptyList(), emptyList(), 7, m, today)
        assertTrue(portion.items.isEmpty())
        assertEquals(0, portion.pageQuota)
        assertFalse(portion.byPages)
    }

    @Test
    fun theCircleComesRoundInAboutManzilDaysWhenEverythingIsRepeatedEveryDay() {
        // 12 pages, a 4-day circle: 3 pages a day, every passage once in 4 days.
        var state = onePerPage(12)
        val seen = mutableMapOf<Long, MutableList<Int>>()
        for (day in 0 until 12) {
            val log = emptyList<tj.app.quran_todo.hifz.model.ReviewLogEntry>()
            val portion = Manzil.portionByPages(state, log, 4, m, day)
            for (item in portion.items) {
                seen.getOrPut(item.passage.id) { mutableListOf() } += day
                state = state.map { if (it.id == item.passage.id) it.copy(lastReviewedEpochDay = day) else it }
            }
        }
        assertEquals(12, seen.size, "everything gets its turn")
        for ((id, days) in seen) {
            assertTrue(days.zipWithNext { a, b -> b - a }.all { it >= 4 }, "passage $id: $days")
            assertTrue(days.first() < 4, "passage $id first on day ${days.first()}")
        }
    }
}
