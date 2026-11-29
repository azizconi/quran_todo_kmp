package tj.app.quran_todo.hifz

import tj.app.quran_todo.hifz.model.Passage
import tj.app.quran_todo.hifz.model.PassageStage
import tj.app.quran_todo.hifz.model.ReviewGrade
import tj.app.quran_todo.hifz.model.ReviewKind
import tj.app.quran_todo.hifz.schedule.HardFirst
import tj.app.quran_todo.hifz.schedule.LessonBuilder
import tj.app.quran_todo.hifz.schedule.LessonInput
import tj.app.quran_todo.hifz.schedule.LessonPlan
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class HardFirstTest {
    private val today = 1_000
    private val m = Fx.flat

    private fun lesson(passages: List<Passage>, hard: List<Long> = emptyList(), log: List<tj.app.quran_todo.hifz.model.ReviewLogEntry> = emptyList()): LessonPlan =
        LessonBuilder.build(LessonInput(today, null, passages, log, m, hardFirst = hard))

    /** A ladder passage of 5 ayahs due [due]: the slot [id] is ayahs 5*(id-1)+1 .. 5*id of surah 2. */
    private fun recent(id: Long, due: Int, stage: PassageStage = PassageStage.R3) =
        Fx.passage(id, 2, 5 * (id.toInt() - 1) + 1, 5 * id.toInt(), stage, due = due, last = due - 3, learned = today - 10)

    // ---- the stored text ----

    @Test
    fun theMarksAreStoredAsACommaSeparatedList() {
        assertEquals("3,7", HardFirst.encode(listOf(3, 7)))
        assertEquals(listOf(3L, 7L), HardFirst.decode("3,7"))
        assertEquals(emptyList(), HardFirst.decode(null))
        assertEquals(emptyList(), HardFirst.decode(""))
        assertEquals(listOf(3L, 5L), HardFirst.decode("3, x,5,3,-1,0"), "garbage, duplicates and non-ids are dropped")
    }

    @Test
    fun markingTwiceKeepsOneMarkAndTheListIsBounded() {
        assertEquals(listOf(4L), HardFirst.add(HardFirst.add(emptyList(), 4), 4))
        assertEquals(emptyList(), HardFirst.add(emptyList(), 0))
        val many = (1L..300L).fold(emptyList<Long>()) { ids, id -> HardFirst.add(ids, id) }
        assertEquals(HardFirst.MAX, many.size)
        assertEquals(300L, many.last())
    }

    @Test
    fun aRememberedGradeTakesTheMarkOffAndTheOthersKeepIt() {
        val ids = listOf(1L, 2L)
        assertEquals(listOf(2L), HardFirst.afterReview(ids, 1, ReviewGrade.GOOD))
        assertEquals(listOf(2L), HardFirst.afterReview(ids, 1, ReviewGrade.EASY))
        assertEquals(ids, HardFirst.afterReview(ids, 1, ReviewGrade.HARD))
        assertEquals(ids, HardFirst.afterReview(ids, 1, ReviewGrade.FORGOT))
        assertEquals(ids, HardFirst.afterReview(ids, 9, ReviewGrade.GOOD))
    }

    @Test
    fun markedItemsComeFirstAndEachGroupKeepsItsOrder() {
        assertEquals(listOf(3, 5, 1, 2, 4), HardFirst.markedFirst(listOf(1, 2, 3, 4, 5), setOf(3L, 5L)) { it.toLong() })
    }

    // ---- the lesson ----

    @Test
    fun aMarkedPassagePutsItselfFirstInRecentBeforeTheMostOverdue() {
        val passages = listOf(recent(1, due = today - 5), recent(2, due = today - 1), recent(3, due = today))
        assertEquals(listOf(1L, 2L, 3L), lesson(passages).recent.map { it.passageId })
        val marked = lesson(passages, hard = listOf(3L))
        assertEquals(listOf(3L, 1L, 2L), marked.recent.map { it.passageId })
        assertEquals(listOf(true, false, false), marked.recent.map { it.hardFirst })
    }

    @Test
    fun severalMarkedPassagesKeepTheOrderOfTheMostOverdueAmongThemselves() {
        val passages = listOf(recent(1, due = today - 5), recent(2, due = today - 1), recent(3, due = today), recent(4, due = today - 3))
        val marked = lesson(passages, hard = listOf(3L, 2L))
        assertEquals(listOf(2L, 3L, 1L, 4L), marked.recent.map { it.passageId })
    }

    @Test
    fun aMarkedPassageIsTheFirstOneOfTheOldBlockToDo() {
        // One passage on each page, a one-day circle: all three are in the portion, in the order of the mushaf.
        val old = listOf(Fx.passage(1, 2, 1, 5), Fx.passage(2, 2, 11, 15), Fx.passage(3, 2, 21, 25))
        val plan = Fx.plan(listOf(114), manzilDays = 1)
        val normal = LessonBuilder.build(LessonInput(today, plan, old, emptyList(), m))
        assertEquals(listOf(1L, 2L, 3L), normal.old.map { it.passageId })
        val marked = LessonBuilder.build(LessonInput(today, plan, old, emptyList(), m, hardFirst = listOf(3L)))
        assertEquals(listOf(3L, 1L, 2L), marked.old.map { it.passageId })
        assertTrue(marked.old.first().hardFirst)
    }

    @Test
    fun aMarkedOldPassageIsPickedForTheDayBeforeTheOthersWhenThePortionIsSmall() {
        // Three pages, a three-day circle: one page a day. The marked passage is picked although it is the last of the mushaf.
        val old = listOf(Fx.passage(1, 2, 1, 5, last = 1), Fx.passage(2, 2, 11, 15, last = 1), Fx.passage(3, 2, 21, 25, last = 1))
        val plan = Fx.plan(listOf(114), manzilDays = 3)
        assertEquals(listOf(1L), LessonBuilder.build(LessonInput(today, plan, old, emptyList(), m)).old.map { it.passageId })
        assertEquals(
            listOf(3L),
            LessonBuilder.build(LessonInput(today, plan, old, emptyList(), m, hardFirst = listOf(3L))).old.map { it.passageId },
        )
    }

    @Test
    fun anOldPassageThatIsDoneIsNotMovedToTheFront() {
        val old = listOf(Fx.passage(1, 2, 1, 5), Fx.passage(2, 2, 11, 15), Fx.passage(3, 2, 21, 25))
        val plan = Fx.plan(listOf(114), manzilDays = 1)
        val log = listOf(Fx.log(3, 2, 21, 25, ReviewKind.OLD, ReviewGrade.HARD, today))
        val lesson = LessonBuilder.build(LessonInput(today, plan, old, log, m, hardFirst = listOf(3L, 2L)))
        // 2 is to do and marked: first; 3 is done: it stays at its place in the mushaf order.
        assertEquals(listOf(2L, 1L, 3L), lesson.old.map { it.passageId })
        assertTrue(lesson.old.first { it.passageId == 3L }.done)
        assertFalse(lesson.old.first { it.passageId == 3L }.hardFirst.not(), "it stays marked until a remembered repetition")
    }

    @Test
    fun theLessonLearnedYesterdayIsFlaggedYesterday() {
        val yesterday = recent(1, due = today, stage = PassageStage.R1).copy(learnedEpochDay = today - 1)
        val older = recent(2, due = today, stage = PassageStage.R3).copy(learnedEpochDay = today - 3)
        val lesson = lesson(listOf(yesterday, older))
        assertEquals(listOf(true, false), lesson.recent.sortedBy { it.passageId }.map { it.yesterday })
    }

    @Test
    fun theOldBlockCarriesItsPagesAndTheLengthOfTheCircle() {
        val old = listOf(Fx.passage(1, 2, 1, 5), Fx.passage(2, 2, 11, 15), Fx.passage(3, 2, 21, 25))
        val plan = Fx.plan(listOf(114), manzilDays = 3)
        val lesson = LessonBuilder.build(LessonInput(today, plan, old, emptyList(), m))
        assertEquals(1, lesson.old.size)
        assertEquals(listOf(m.page(2, 1)), lesson.oldPages)
        assertEquals(3, lesson.oldCycleDays)
        assertEquals(m.page(2, 1), lesson.old.single().firstPage)
    }
}
