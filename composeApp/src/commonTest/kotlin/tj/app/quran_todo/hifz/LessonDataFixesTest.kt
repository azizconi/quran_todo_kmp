package tj.app.quran_todo.hifz

import tj.app.quran_todo.hifz.model.PassageStage
import tj.app.quran_todo.hifz.model.ReviewGrade
import tj.app.quran_todo.hifz.model.ReviewKind
import tj.app.quran_todo.hifz.schedule.HardFirst
import tj.app.quran_todo.hifz.schedule.LessonBuilder
import tj.app.quran_todo.hifz.schedule.LessonInput
import tj.app.quran_todo.hifz.schedule.LessonNewState
import tj.app.quran_todo.hifz.schedule.NewAmount
import tj.app.quran_todo.hifz.schedule.PassageOps
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** The pre-release fixes of the data side of the lesson: merging into OLD, the "Hard" mark, a smaller amount of new text, the first lesson. */
class LessonDataFixesTest {
    private val today = 20_000

    // -- Merge into OLD ------------------------------------------------------------------------------------------

    private val mergeStart = listOf(
        // R30: a remembered repetition turns it OLD; its neighbour is OLD and was never repeated (lastReviewed null).
        Fx.passage(1, 67, 1, 3, PassageStage.R30, due = today, last = today - 30, learned = today - 90),
        Fx.passage(2, 67, 4, 6, PassageStage.OLD, learned = today - 90, last = null),
    )

    @Test
    fun aMergeTriggeredByARepetitionTodayCountsAsRepeatedToday() {
        val outcome = assertNotNull(PassageOps.review(mergeStart, 1, ReviewGrade.GOOD, emptySet(), today, Fx.flat))
        val merged = outcome.passages.single()
        assertEquals(1, merged.id)
        assertEquals(1, merged.startAyah)
        assertEquals(6, merged.endAyah)
        assertEquals(PassageStage.OLD, merged.stage)
        assertEquals(today, merged.lastReviewedEpochDay)
        assertEquals(listOf(2L), outcome.absorbed)
    }

    @Test
    fun theLessonAfterTheMergeIsCompleteOnceAndDoesNotAskForTheMergedPassageAgain() {
        val outcome = assertNotNull(PassageOps.review(mergeStart, 1, ReviewGrade.GOOD, emptySet(), today, Fx.flat))
        val log = listOf(Fx.log(1, 67, 1, 3, ReviewKind.RECENT, ReviewGrade.GOOD, today))
        val plan = LessonBuilder.build(
            LessonInput(today, Fx.plan(listOf(114), started = today - 100, manzilDays = 7), outcome.passages, log, Fx.flat),
        )
        assertTrue(plan.old.none { !it.done }, "the merged passage must not come back as a card of Old")
        assertTrue(plan.recent.all { it.done })
    }

    @Test
    fun aMergeWithoutARepetitionKeepsTheOldRule() {
        // The helper alone (no repetition behind it) keeps "the smaller day, a never reviewed part makes it null".
        val list = listOf(
            Fx.passage(1, 67, 1, 3, PassageStage.OLD, last = today - 3),
            Fx.passage(2, 67, 4, 6, PassageStage.OLD, last = null),
        )
        assertEquals(null, PassageOps.mergeOld(list, 1, Fx.flat).single().lastReviewedEpochDay)
    }

    // -- The "Hard" mark -------------------------------------------------------------------------------------------

    @Test
    fun theHardMarkOfAMergedPassageMovesToTheMergedOne() {
        val after = HardFirst.settle(listOf(2L, 5L), id = 1, grade = ReviewGrade.GOOD, absorbed = listOf(2L), alive = setOf(1L, 5L))
        assertEquals(listOf(5L, 1L), after)
    }

    @Test
    fun aRememberedRepetitionStillTakesItsOwnMarkAway() {
        assertEquals(emptyList(), HardFirst.settle(listOf(1L), 1, ReviewGrade.GOOD, emptyList(), setOf(1L)))
        assertEquals(listOf(1L), HardFirst.settle(listOf(1L), 1, ReviewGrade.HARD, emptyList(), setOf(1L)))
        // The mark of a passage that is gone and was not merged is dropped.
        assertEquals(listOf(5L), HardFirst.settle(listOf(9L, 5L), 1, ReviewGrade.HARD, emptyList(), setOf(1L, 5L)))
    }

    // -- Less new after a bad R1 -----------------------------------------------------------------------------------------

    private fun newLength(
        yesterday: List<tj.app.quran_todo.hifz.model.ReviewLogEntry>,
        passages: List<tj.app.quran_todo.hifz.model.Passage>,
        daily: Int = 6,
        lighterUntil: Int? = null,
    ): Int {
        val plan = LessonBuilder.build(
            LessonInput(
                today, Fx.plan(listOf(78), daily = daily, started = today - 10), passages, emptyList(), Fx.flat,
                lighterUntil = lighterUntil, yesterdayLog = yesterday,
            ),
        )
        val new = assertNotNull(plan.newBlock)
        assertEquals(LessonNewState.PENDING, new.state)
        return new.endAyah - new.startAyah + 1
    }

    // The passage was learned two days ago; its R1 was yesterday.
    private val r1Passage = Fx.passage(7, 114, 1, 6, PassageStage.R3, due = today + 2, last = today - 1, learned = today - 2)

    @Test
    fun aBadR1YesterdayHalvesTodaysNewAmount() {
        val bad = listOf(Fx.log(7, 114, 1, 6, ReviewKind.RECENT, ReviewGrade.FORGOT, today - 1))
        assertEquals(3, newLength(bad, listOf(r1Passage)))
        // Without it the whole amount.
        assertEquals(6, newLength(emptyList(), listOf(r1Passage)))
        val fine = listOf(Fx.log(7, 114, 1, 6, ReviewKind.RECENT, ReviewGrade.HARD, today - 1))
        assertEquals(6, newLength(fine, listOf(r1Passage)))
    }

    @Test
    fun onlyTheFirstRepetitionOfAPassageCounts() {
        // Learned long ago: a bad repetition of a later step does not halve the new amount.
        val later = r1Passage.copy(learnedEpochDay = today - 20)
        val bad = listOf(Fx.log(7, 114, 1, 6, ReviewKind.RECENT, ReviewGrade.FORGOT, today - 1))
        assertFalse(NewAmount.afterBadRepetition(bad, listOf(later), today))
        assertTrue(NewAmount.afterBadRepetition(bad, listOf(r1Passage), today))
    }

    @Test
    fun aLighterWeekAndABadR1DoNotHalveTwice() {
        val bad = listOf(Fx.log(7, 114, 1, 6, ReviewKind.RECENT, ReviewGrade.FORGOT, today - 1))
        assertEquals(3, newLength(bad, listOf(r1Passage), daily = 6, lighterUntil = today + 3))
    }

    // -- The first lesson ------------------------------------------------------------------------------------------------

    private fun firstLessonNew(first: Boolean, surah: Int = 78, daily: Int = 5): Int {
        val plan = LessonBuilder.build(
            LessonInput(today, Fx.plan(listOf(surah), daily = daily, started = today), emptyList(), emptyList(), Fx.flat, firstEver = first),
        )
        val new = assertNotNull(plan.newBlock)
        assertEquals(1, new.startAyah)
        return new.endAyah
    }

    @Test
    fun theFirstLessonEverIsOnePartOfThePassage() {
        // 100-character ayahs: parts of two ayahs.
        assertEquals(5, firstLessonNew(first = false))
        assertEquals(2, firstLessonNew(first = true))
    }

    @Test
    fun aWholeShortSurahIsAlsoCutToItsFirstPartOnTheFirstLesson() {
        assertEquals(6, firstLessonNew(first = false, surah = 114))
        assertEquals(2, firstLessonNew(first = true, surah = 114))
    }
}
