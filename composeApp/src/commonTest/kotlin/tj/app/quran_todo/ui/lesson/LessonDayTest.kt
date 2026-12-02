package tj.app.quran_todo.ui.lesson

import tj.app.quran_todo.hifz.Fx
import tj.app.quran_todo.hifz.model.Passage
import tj.app.quran_todo.hifz.model.PassageStage
import tj.app.quran_todo.hifz.model.ReviewGrade
import tj.app.quran_todo.hifz.model.ReviewKind
import tj.app.quran_todo.hifz.schedule.HifzConstants
import tj.app.quran_todo.hifz.schedule.LessonBuilder
import tj.app.quran_todo.hifz.schedule.LessonInput
import tj.app.quran_todo.hifz.schedule.LessonNewState
import tj.app.quran_todo.hifz.schedule.LessonPlan
import tj.app.quran_todo.hifz.schedule.ReturnInfo
import tj.app.quran_todo.hifz.schedule.Streak
import tj.app.quran_todo.ui.home.LessonCardBuilder
import tj.app.quran_todo.ui.home.LessonCardState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** UX26-D: the day as a short list of blocks, "Short lesson", review first after a break, the linking ayahs. */
class LessonDayTest {
    private val today = 1_000
    private val metrics = Fx.flat
    private val planMulk = Fx.plan(listOf(67), daily = 5)

    private fun build(passages: List<Passage>, log: List<tj.app.quran_todo.hifz.model.ReviewLogEntry> = emptyList(), day: Int = today): LessonPlan =
        LessonBuilder.build(LessonInput(day, planMulk, passages, log, metrics))

    /** A ladder passage of 5 ayahs in surah 78 that is due today. */
    private fun recent(id: Long, due: Int = today) =
        Fx.passage(id, 78, 5 * (id.toInt() - 1) + 1, 5 * id.toInt(), PassageStage.R3, due = due, last = due - 3)

    private fun old(id: Long, surah: Int) = Fx.passage(id, surah, 1, 5, PassageStage.OLD, last = today - 20)

    private val names: (Int) -> String = { "S$it" }

    // ---- the day as a list of blocks ----

    @Test
    fun theDayListsEveryBlockWithItsRangeAndMinutes() {
        val plan = build(listOf(recent(1), old(2, 114)))
        val day = LessonDays.of(plan, reviewFirst = false, nameOf = names)
        assertEquals(listOf(LessonBlock.New, LessonBlock.Recent, LessonBlock.Old), day.blocks.map { it.block })
        val new = day.blocks[0]
        assertEquals(Triple(67, 1, 5), Triple(new.surah, new.startAyah, new.endAyah))
        assertEquals("S67", new.surahName)
        assertEquals(HifzConstants.minutes(plan.newBlock!!.estimateSeconds), new.minutes)
        val recentBlock = day.blocks[1]
        assertEquals(Triple(78, 1, 5), Triple(recentBlock.surah, recentBlock.startAyah, recentBlock.endAyah))
        assertEquals(day.blocks.sumOf { it.minutes }, day.totalMinutes)
        assertEquals(LessonBlock.New, day.next)
        assertFalse(day.started)
    }

    @Test
    fun aFinishedBlockStaysInTheListAndTheNextOneIsNamed() {
        val passage = recent(1)
        val log = listOf(Fx.logOf(passage, ReviewKind.RECENT, ReviewGrade.GOOD, today))
        val plan = build(listOf(passage), log)
        val day = LessonDays.of(plan, reviewFirst = false, nameOf = names)
        val recentBlock = day.blocks.first { it.block == LessonBlock.Recent }
        assertTrue(recentBlock.done)
        assertEquals(LessonBlock.New, day.next)
        assertTrue(day.started)
    }

    @Test
    fun reviewFirstPutsTheNewBlockLast() {
        val plan = build(listOf(recent(1), old(2, 114)))
        val day = LessonDays.of(plan, reviewFirst = true, nameOf = names)
        assertEquals(LessonBlock.New, day.blocks.last().block)
        assertEquals(LessonBlock.Recent, day.next)
    }

    // ---- short lesson ----

    @Test
    fun shortLessonDropsTheRecentBlockThatIsLeftAndKeepsTheRest() {
        val plan = build(listOf(recent(1), recent(2), old(3, 114)))
        assertTrue(ShortLesson.isAvailable(plan))
        val short = ShortLesson.apply(plan)
        assertTrue(short.recent.isEmpty())
        assertEquals(plan.old, short.old)
        assertEquals(plan.newBlock, short.newBlock)
        assertTrue(short.totalMinutes < plan.totalMinutes)
        assertEquals(short.totalMinutes, short.remainingMinutes)
        assertFalse(short.isComplete)
        val day = LessonDays.of(short, reviewFirst = false, shortActive = true, nameOf = names)
        assertEquals(listOf(LessonBlock.New, LessonBlock.Old), day.blocks.map { it.block })
        assertEquals(listOf(LessonBlock.New, LessonBlock.Old), LessonDays.of(plan, false, shortAvailable = true, nameOf = names).shortBlocks)
    }

    @Test
    fun shortLessonKeepsWhatWasDoneTodayAndIsDoneWhenTheRestIs() {
        val first = recent(1)
        val second = recent(2)
        val log = listOf(Fx.logOf(first, ReviewKind.RECENT, ReviewGrade.GOOD, today))
        val plan = build(listOf(first, second), log)
        val short = ShortLesson.apply(plan)
        assertEquals(listOf(first.id), short.recent.map { it.passageId })
        assertTrue(short.recent.single().done)
    }

    @Test
    fun theSkippedReviewIsStillDueTomorrow() {
        val skipped = recent(1)
        val today1 = ShortLesson.apply(build(listOf(skipped)))
        assertTrue(today1.recent.isEmpty())
        // Nothing was written for it today, so tomorrow's lesson has it again, and it is not "behind" yet.
        val tomorrow = build(listOf(skipped), day = today + 1)
        assertEquals(listOf(1L), tomorrow.recent.map { it.passageId })
    }

    @Test
    fun shortLessonIsNotOfferedWithoutRecentOrWhenReviewIsBehind() {
        assertFalse(ShortLesson.isAvailable(build(emptyList())))
        // 30 passages due today do not fit the budget: review is behind, the Recent block is the point of the day.
        val backlog = (1L..30L).map { id -> Fx.passage(id, 2, 5 * id.toInt() - 4, 5 * id.toInt(), PassageStage.R3, due = today - 3, last = today - 6) }
        val behind = build(backlog)
        assertTrue(behind.catchingUp)
        assertFalse(ShortLesson.isAvailable(behind))
    }

    @Test
    fun shortLessonIsOnlyForTheDayItWasChosenOn() {
        val plan = build(listOf(recent(1), old(2, 114)))
        assertTrue(ShortLesson.applyFor(plan, today).recent.isEmpty())
        assertEquals(plan, ShortLesson.applyFor(plan, today - 1))
        assertEquals(plan, ShortLesson.applyFor(plan, null))
        assertTrue(ShortLesson.isOn(plan, today))
        assertFalse(ShortLesson.isOn(plan, today - 1))
    }

    @Test
    fun theCardOfTheTabCarriesTheDayAndFollowsTheShortLesson() {
        val plan = build(listOf(recent(1), old(2, 114)))
        val full = LessonCardBuilder.build(lesson = plan, nameOf = names)
        val day = assertNotNull(full.day)
        assertEquals(3, day.blocks.size)
        assertTrue(day.shortAvailable)
        assertFalse(day.shortActive)
        val short = LessonCardBuilder.build(lesson = plan, shortLessonDay = today, nameOf = names)
        val shortDay = assertNotNull(short.day)
        assertTrue(shortDay.shortActive)
        assertFalse(shortDay.shortAvailable)
        assertEquals(listOf(LessonBlock.New, LessonBlock.Old), shortDay.blocks.map { it.block })
        assertTrue(shortDay.totalMinutes < day.totalMinutes)
    }

    @Test
    fun aDayAfterABreakStartsWithReviewAndTheCardSaysItIsNotStarted() {
        val plan = build(listOf(recent(1), old(2, 114)))
        val card = LessonCardBuilder.build(lesson = plan, returnInfo = info(3), nameOf = names)
        assertEquals(LessonCardState.Returning, card.state)
        val day = assertNotNull(card.day)
        assertTrue(day.reviewFirst)
        assertEquals(LessonBlock.New, day.blocks.last().block)
        assertEquals(LessonBlock.Recent, day.next)
    }

    @Test
    fun noDayIsBuiltForACardWithoutALesson() {
        val noPlan = LessonBuilder.build(LessonInput(today, null, emptyList(), emptyList(), metrics))
        assertEquals(LessonCardState.NoPlan, LessonCardBuilder.build(lesson = noPlan, nameOf = names).state)
        assertNull(LessonCardBuilder.build(lesson = noPlan, nameOf = names).day)
    }

    // ---- days in a row: the smallest step counts ----

    @Test
    fun aDayWithOnlyOneFinishedBlockIsADayInARow() {
        // One RECENT record is a study record: a day with nothing but it joins the run. LISTEN is not one (HifzDao.getLogDays).
        assertTrue(ReviewKind.RECENT.countsAsStudy)
        assertTrue(ReviewKind.OLD.countsAsStudy)
        assertFalse(ReviewKind.LISTEN.countsAsStudy)
        assertEquals(3, Streak.compute(listOf(today, today - 1, today - 2), today))
        // Today without a record yet is "not yet": the run of yesterday is alive.
        assertEquals(2, Streak.compute(listOf(today - 1, today - 2), today))
    }

    // ---- review first after a break, and the daily cap ----

    private fun info(missed: Int) = ReturnInfo(missedDays = missed, lastStudyDay = today - missed - 1, startedToday = false, bestStreak = 5)

    @Test
    fun reviewComesFirstAfterTwoMissedDaysOrWhileReviewIsBehind() {
        val plan = build(listOf(recent(1), old(2, 114)))
        assertFalse(LessonOrder.reviewFirst(plan, null))
        assertFalse(LessonOrder.reviewFirst(plan, info(0)))
        assertFalse(LessonOrder.reviewFirst(plan, info(1)))
        assertTrue(LessonOrder.reviewFirst(plan, info(2)))
        assertTrue(LessonOrder.reviewFirst(plan, info(9)))
        val behind = build((1L..30L).map { id -> Fx.passage(id, 2, 5 * id.toInt() - 4, 5 * id.toInt(), PassageStage.R3, due = today - 3, last = today - 6) })
        assertTrue(LessonOrder.reviewFirst(behind, null))
    }

    @Test
    fun reviewFirstGoesRecentThenOldThenNewAndTheNewIsNotLocked() {
        val plan = build(listOf(recent(1), old(2, 114)))
        assertEquals(LessonBlock.New, LessonCards.current(plan)?.block)
        assertEquals(LessonBlock.Recent, LessonCards.current(plan, reviewFirst = true)?.block)
        assertEquals(listOf(LessonBlock.Recent, LessonBlock.Old, LessonBlock.New), LessonCards.steps(plan, reviewFirst = true).map { it.block })
        // Not locked: the new passage is a card that can be jumped to.
        assertEquals(LessonBlock.New, LessonCards.current(plan, reviewFirst = true, focus = LessonBlock.New)?.block)
        assertNotNull(LessonCards.cardOf(plan, LessonBlock.New))
        // A focus on a block with nothing left falls back to the order.
        val noNew = ShortLesson.apply(plan).copy(newBlock = null)
        assertEquals(LessonBlock.Old, LessonCards.current(noNew, reviewFirst = true, focus = LessonBlock.New)?.block)
    }

    @Test
    fun missedReviewIsSpreadOverSeveralDaysWithADailyCap() {
        // 40 passages are overdue after a long break: the Recent block of a day stops at the budget, the rest waits.
        var passages = (1L..40L).map { id ->
            Fx.passage(id, 2, 5 * id.toInt() - 4, 5 * id.toInt(), PassageStage.R3, due = today - 5, last = today - 8)
        }
        val capSeconds = HifzConstants.LESSON_BUDGET_SECONDS
        var left = passages.size
        var days = 0
        while (left > 0 && days < 20) {
            val day = today + days
            val plan = build(passages, day = day)
            val seconds = plan.recent.sumOf { it.estimateSeconds }
            assertTrue(seconds <= capSeconds, "day $days: $seconds s is over the cap")
            assertTrue(plan.recent.isNotEmpty(), "day $days has something to do")
            assertEquals(plan.recent.size < left, plan.catchingUp, "the day says it is catching up exactly while something is left")
            // Everything of the lesson is repeated and moves on the ladder.
            val doneIds = plan.recent.map { it.passageId }.toSet()
            passages = passages.map { p ->
                if (p.id in doneIds) p.copy(stage = PassageStage.R7, nextDueEpochDay = day + 7, lastReviewedEpochDay = day) else p
            }
            left -= doneIds.size
            days++
        }
        assertEquals(0, left, "all of it is caught up")
        assertTrue(days in 2..10, "spread over several days, not one: $days")
    }

    @Test
    fun withoutAnAnswerTheLessonIsTheSameCappedLesson() {
        // Nothing chosen on "Welcome back": the lesson is still built by the same budget (a lighter week only halves the new passage).
        val backlog = (1L..40L).map { id -> Fx.passage(id, 2, 5 * id.toInt() - 4, 5 * id.toInt(), PassageStage.R3, due = today - 5, last = today - 8) }
        val plan = build(backlog)
        assertTrue(plan.recent.sumOf { it.estimateSeconds } <= HifzConstants.LESSON_BUDGET_SECONDS)
        assertEquals(LessonNewState.DEFERRED, plan.newBlock?.state)
        assertTrue(plan.deferredCount > 0)
    }

    // ---- linking ayahs ----

    private fun learned(id: Long, surah: Int, start: Int, end: Int) =
        Fx.passage(id, surah, start, end, PassageStage.R1, due = today, last = today - 1, learned = today - 1)

    @Test
    fun theLastTwoAyahsOfThePreviousPassageLinkToTheNewOne() {
        val previous = learned(1, 67, 1, 5)
        assertEquals(tj.app.quran_todo.hifz.model.AyahRange(67, 4, 5), LinkAyahs.range(67, 6, listOf(previous)))
    }

    @Test
    fun aPreviousPassageOfOneAyahLinksOnlyThatAyah() {
        assertEquals(tj.app.quran_todo.hifz.model.AyahRange(67, 5, 5), LinkAyahs.range(67, 6, listOf(learned(1, 67, 5, 5))))
    }

    @Test
    fun nothingLinksWhenTheNewPassageStartsTheSurahOrFollowsNoPassage() {
        assertNull(LinkAyahs.range(67, 1, listOf(learned(1, 66, 1, 12))))
        // A gap: the passage ends at 3 but the new one starts at 6.
        assertNull(LinkAyahs.range(67, 6, listOf(learned(1, 67, 1, 3))))
        // Another surah ends right before the number: no link.
        assertNull(LinkAyahs.range(67, 6, listOf(learned(1, 68, 1, 5))))
        assertNull(LinkAyahs.range(67, 6, emptyList()))
    }
}
