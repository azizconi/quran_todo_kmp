package tj.app.quran_todo.ui.lesson

import kotlinx.coroutines.test.runTest
import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.data.translation.TranslationMigrationStartup
import tj.app.quran_todo.hifz.model.AyahRange
import tj.app.quran_todo.hifz.model.PassageStage
import tj.app.quran_todo.hifz.model.ReviewGrade
import tj.app.quran_todo.hifz.schedule.LessonItem
import tj.app.quran_todo.hifz.schedule.LessonNew
import tj.app.quran_todo.hifz.schedule.LessonNewState
import tj.app.quran_todo.hifz.schedule.LessonPlan
import tj.app.quran_todo.hifz.schedule.LessonTomorrow
import tj.app.quran_todo.ui.hifz.AyahMark
import tj.app.quran_todo.ui.hifz.HifzItem
import tj.app.quran_todo.ui.hifz.HifzSession
import tj.app.quran_todo.ui.hifz.RecallGrading
import tj.app.quran_todo.ui.i18n.summaryExtrasCopy
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The pre-release fixes of the lesson: the key of a card, the fit of a saved position, the summary, the grading of short passages, the parts. */
class LessonFixesTest {
    private val day = 20_000

    private fun newItem(surah: Int = 78, start: Int = 1, end: Int = 5) = LessonNew(surah, start, end, LessonNewState.PENDING, null, null, 120)

    private fun reviewItem(id: Long = 5, start: Int = 1, end: Int = 3) = LessonItem(
        passageId = id, surah = 114, startAyah = start, endAyah = end, stage = PassageStage.R1, hardAyahs = emptySet(),
        done = false, grade = null, estimateSeconds = 60, overdueDays = 0,
    )

    private fun session(first: Int, last: Int, surah: Int = 78, marks: Map<Int, AyahMark> = emptyMap(), finished: Boolean = false): HifzSession {
        val items = (first..last).map { HifzItem(number = 100 + it, inSurah = it, mark = marks[it] ?: if (finished) AyahMark.REMEMBERED else null) }
        return HifzSession(surah, items, index = if (finished) items.size else 0)
    }

    // -- The key of a card --------------------------------------------------------------------------------------------------

    @Test
    fun theKeyOfACardHoldsTheRangeAndTheDay() {
        assertEquals("new:78:1-5:$day", LessonCard.New(newItem(), day).key)
        assertEquals("p5:1-3:$day", LessonCard.Review(reviewItem(), LessonBlock.Recent, 1, 2, day).key)
        // Another range or another day is another card.
        assertTrue(LessonCard.New(newItem(end = 4), day).key != LessonCard.New(newItem(), day).key)
        assertTrue(LessonCard.New(newItem(), day + 1).key != LessonCard.New(newItem(), day).key)
        assertTrue(LessonCard.Review(reviewItem(end = 6), LessonBlock.Old, 1, 1, day).key != LessonCard.Review(reviewItem(), LessonBlock.Old, 1, 1, day).key)
    }

    @Test
    fun theCardsOfAPlanCarryThePlanDay() {
        val plan = LessonPlan(
            today = day, hasPlan = true, planFinished = false, newBlock = newItem().copy(), recent = listOf(reviewItem()), old = emptyList(),
            totalMinutes = 5, remainingMinutes = 5, catchingUp = false, deferredCount = 0, isComplete = false, isEmpty = false,
            tomorrow = LessonTomorrow(null, 0),
        )
        assertEquals(day, LessonCards.cardOf(plan, LessonBlock.New)?.day)
        assertEquals(day, LessonCards.cardOf(plan, LessonBlock.Recent)?.day)
    }

    // -- The codec ------------------------------------------------------------------------------------------------------------

    @Test
    fun theCurrentCodecRoundTripsTheMistakesAndTheRedoRound() {
        val progress = CardProgress("new:78:1-5:$day", CardPhase.Read, null, chunk = 1, repeat = 2, partHard = setOf(2, 3), redo = 1)
        assertEquals(progress, CardProgress.decode(progress.encode()))
        val withSession = CardProgress("new:78:1-5:$day", CardPhase.Recall, session(4, 5), chunk = 1, partHard = setOf(2))
        assertEquals(withSession, CardProgress.decode(withSession.encode()))
    }

    @Test
    fun theOlderCodecsAreStillRead() {
        val c2 = CardProgress.decode("c2~new~1~1~2~")
        assertEquals(CardProgress("new", CardPhase.Read, null, chunk = 1, repeat = 2), c2)
        val c1 = CardProgress.decode("c1~p7~3~")
        assertEquals(CardProgress("p7", CardPhase.Intro), c1)
        assertNull(CardProgress.decode("c9~x"))
        assertNull(CardProgress.decode(""))
    }

    @Test
    fun theRepeatsOfReadCanReachTen() {
        val progress = CardProgress("new:78:1-5:$day", CardPhase.Read, null, chunk = 0, repeat = 10)
        assertEquals(progress, CardProgress.decode(progress.encode()))
    }

    // -- The fit of a saved position ----------------------------------------------------------------------------------------

    private val chunks = listOf(NewChunk(1, 3), NewChunk(4, 5))
    private val whole = AyahRange(78, 1, 5)

    @Test
    fun aSessionOfAnotherRangeIsDroppedFromAPartAndFromTheWhole() {
        val foreignPart = CardProgress("k", CardPhase.Recall, session(7, 9), chunk = 0)
        val fitPart = CardProgressFit.of(foreignPart, isNew = true, chunks = chunks, cardRange = whole)
        assertEquals(CardPhase.Listen, fitPart.phase)
        assertNull(fitPart.recall)

        val foreignWhole = CardProgress("k", CardPhase.Whole, session(1, 4), chunk = 0)
        val fitWhole = CardProgressFit.of(foreignWhole, isNew = true, chunks = chunks, cardRange = whole)
        assertEquals(CardPhase.Listen, fitWhole.phase)
        assertNull(fitWhole.recall)

        // A session of another surah with the same numbers is somebody else's too.
        val otherSurah = CardProgress("k", CardPhase.Whole, session(1, 5, surah = 79), chunk = 0)
        assertEquals(CardPhase.Listen, CardProgressFit.of(otherSurah, isNew = true, chunks = chunks, cardRange = whole).phase)
    }

    @Test
    fun aSessionOfThePartOrTheWholeIsKept() {
        val part = CardProgress("k", CardPhase.Recall, session(4, 5), chunk = 1)
        assertEquals(CardPhase.Recall, CardProgressFit.of(part, true, chunks, whole).phase)
        val all = CardProgress("k", CardPhase.Whole, session(1, 5), chunk = 0)
        val fit = CardProgressFit.of(all, true, chunks, whole)
        assertEquals(CardPhase.Whole, fit.phase)
        assertNotNull(fit.recall)
    }

    @Test
    fun aRepetitionDropsASessionOfAnotherRange() {
        val range = AyahRange(114, 1, 3)
        val own = CardProgress("k", CardPhase.Recall, session(1, 3, surah = 114))
        assertEquals(CardPhase.Recall, CardProgressFit.of(own, isNew = false, chunks = emptyList(), cardRange = range).phase)
        val foreign = CardProgress("k", CardPhase.Recall, session(1, 6, surah = 114))
        val fit = CardProgressFit.of(foreign, isNew = false, chunks = emptyList(), cardRange = range)
        assertEquals(CardPhase.Intro, fit.phase)
        assertNull(fit.recall)
    }

    @Test
    fun withoutACardRangeTheOldRulesHold() {
        val progress = CardProgress("k", CardPhase.Recall, session(7, 9), chunk = 0)
        // Old callers: the part does not match the session, so the whole passage is the step (the first version of the state).
        assertEquals(CardPhase.Whole, CardProgressFit.of(progress, isNew = true, chunks = chunks).phase)
    }

    // -- The summary -----------------------------------------------------------------------------------------------------------

    private val copy = summaryExtrasCopy(AppLanguage.EN)

    private fun summaryPlan(newGrade: ReviewGrade?, items: List<LessonItem> = emptyList()) = LessonPlan(
        today = day, hasPlan = true, planFinished = false,
        newBlock = newGrade?.let { LessonNew(114, 1, 6, LessonNewState.DONE, it, 9, 300) },
        recent = items, old = emptyList(), totalMinutes = 9, remainingMinutes = 0, catchingUp = false, deferredCount = 0,
        isComplete = true, isEmpty = false, tomorrow = LessonTomorrow(null, 0),
    )

    private fun build(plan: LessonPlan) = LessonSummaryBuilder.build(plan, streakDays = 3, lessonSeconds = 300, copy = copy, nameOf = { "An-Nas" })

    @Test
    fun theDaysOfTheNextRepetitionsAddUp() {
        assertEquals(listOf(1, 4), build(summaryPlan(ReviewGrade.GOOD)).nextReviewDays)
        assertEquals(listOf(1, 4), LessonSummaryBuilder.nextDays(newLearned = true, repeated = emptyList()))
        assertEquals("We'll repeat it tomorrow and in 4 days", build(summaryPlan(ReviewGrade.GOOD)).nextReviewLine)
        // Repetitions of today come in as they are, counted from today; only two days are shown.
        assertEquals(listOf(1, 4), LessonSummaryBuilder.nextDays(true, listOf(PassageStage.R7, PassageStage.R14)))
        assertEquals(listOf(3), LessonSummaryBuilder.nextDays(false, listOf(PassageStage.R3)))
    }

    @Test
    fun aNewPassageIsNewForTodayNotLearned() {
        val ui = build(summaryPlan(ReviewGrade.GOOD))
        assertEquals("An-Nas 1–6 — new for today", ui.learnedTitle)
        assertFalse(ui.learnedTitle!!.contains("learned"))
    }

    @Test
    fun thePrayerLineIsOnlyForAGoodRecall() {
        assertEquals("If you are sure, recite them in your prayer today", build(summaryPlan(ReviewGrade.GOOD)).salahLine)
        assertNull(build(summaryPlan(ReviewGrade.HARD)).salahLine)
        assertNull(build(summaryPlan(ReviewGrade.FORGOT)).salahLine)
        assertNull(build(summaryPlan(null)).salahLine)
    }

    @Test
    fun theCountsLineSaysWhatWasLearnedAndRepeated() {
        val repeated = LessonItem(
            passageId = 5, surah = 113, startAyah = 1, endAyah = 6, stage = PassageStage.R3, hardAyahs = emptySet(), done = true,
            grade = ReviewGrade.HARD, estimateSeconds = 60, overdueDays = 0,
        )
        val ui = build(summaryPlan(ReviewGrade.GOOD, listOf(repeated)))
        assertEquals("Learned: 6 · Repeated: 6", ui.countsLine)
        assertEquals(6, ui.learnedCount)
        assertEquals(6, ui.repeatedCount)
        assertTrue(ui.doneIsPrimary)
        assertEquals("Repeated: 6", build(summaryPlan(null, listOf(repeated))).countsLine)
        assertNull(build(summaryPlan(null)).countsLine)
        // In Russian, as the owner worded it.
        assertEquals("Выучили: 3 · Повторили: 6", summaryExtrasCopy(AppLanguage.RU).counts(3, 6))
    }

    @Test
    fun learnedIsSaidOnlyAfterACleanFirstRepetition() {
        val clean = LessonItem(
            passageId = 5, surah = 113, startAyah = 1, endAyah = 5, stage = PassageStage.R3, hardAyahs = emptySet(), done = true,
            grade = ReviewGrade.GOOD, estimateSeconds = 60, overdueDays = 0, yesterday = true,
        )
        assertEquals("An-Nas 1–5 learned", build(summaryPlan(null, listOf(clean))).confirmedTitle)
        assertNull(build(summaryPlan(null, listOf(clean.copy(grade = ReviewGrade.HARD)))).confirmedTitle)
        assertNull(build(summaryPlan(null, listOf(clean.copy(yesterday = false)))).confirmedTitle)
    }

    // -- The grading of short passages ---------------------------------------------------------------------------------------------

    @Test
    fun aShortPassageIsNeverForgottenByItsAnswers() {
        assertEquals(ReviewGrade.GOOD, RecallGrading.suggest(1, 0))
        assertEquals(ReviewGrade.HARD, RecallGrading.suggest(1, 1))
        assertEquals(ReviewGrade.HARD, RecallGrading.suggest(2, 1))
        assertEquals(ReviewGrade.HARD, RecallGrading.suggest(2, 2))
    }

    @Test
    fun threeAyahsOrMoreKeepTheHalfRule() {
        assertEquals(ReviewGrade.HARD, RecallGrading.suggest(3, 1))
        assertEquals(ReviewGrade.FORGOT, RecallGrading.suggest(3, 2))
        assertEquals(ReviewGrade.FORGOT, RecallGrading.suggest(4, 2))
        assertEquals(ReviewGrade.HARD, RecallGrading.suggest(5, 2))
    }

    @Test
    fun theSuggestionOfASessionFollowsTheSameRule() {
        val oneOfTwo = session(1, 2, marks = mapOf(1 to AyahMark.HARD, 2 to AyahMark.REMEMBERED), finished = true)
        assertEquals(ReviewGrade.HARD, oneOfTwo.suggestedGrade)
        assertFalse(PassageResults.hardByDefault(oneOfTwo))
        val twoOfThree = session(1, 3, marks = mapOf(1 to AyahMark.HARD, 2 to AyahMark.HARD, 3 to AyahMark.REMEMBERED), finished = true)
        assertTrue(PassageResults.hardByDefault(twoOfThree))
    }

    // -- The parts -----------------------------------------------------------------------------------------------------------------

    private fun parts(from: Int, chars: List<Int>) = NewChunks.of((from until from + chars.size).toList()) { chars[it - from] }
        .map { it.startAyah to it.endAyah }

    @Test
    fun alFatihaIsThreeParts() {
        // The seven ayahs by their length (the last one is long): 3 + 2 + 2, not 3 + 3 + 1.
        assertEquals(listOf(1 to 3, 4 to 5, 6 to 7), parts(1, listOf(38, 44, 25, 31, 40, 44, 112)))
    }

    @Test
    fun theLongAyahAmongShortOnesIsAPartOfItsOwn() {
        // 2:280-285 with the long 2:282.
        val shape = NewChunks.of((280..285).toList()) { if (it == 282) 600 else 100 }.map { it.startAyah to it.endAyah }
        assertEquals(listOf(280 to 281, 282 to 282, 283 to 284, 285 to 285), shape)
    }

    @Test
    fun aSurahTailIsNotLeftWithOneLongAyah() {
        // Three short ayahs and a long last one: the long one stays alone, nothing is moved onto it.
        assertEquals(listOf(1 to 3, 4 to 4), parts(1, listOf(50, 50, 50, 300)))
        // A short last ayah takes one from a part of three.
        assertEquals(listOf(1 to 3, 4 to 5, 6 to 7), parts(1, List(7) { 50 }))
    }

    @Test
    fun aPassageOfOneAyahIsOnePartWithoutAWhole() {
        val one = NewChunks.of(listOf(1)) { 500 }
        assertEquals(listOf(NewChunk(1, 1)), one)
        assertFalse(NewChunks.hasWhole(one))
    }

    @Test
    fun theStepsFollowTheRepeatsPerPart() {
        val steps3 = NewSteps.all(chunkCount = 1)
        assertEquals(1 + 3 + 1, steps3.size)
        val steps5 = NewSteps.all(chunkCount = 2, readRepeats = 5)
        // Per part: Listen + 5 reads + Recall; then Whole.
        assertEquals(2 * (1 + 5 + 1) + 1, steps5.size)
        assertEquals(10, NewSteps.all(1, 10).count { it.phase == CardPhase.Read })
        assertEquals(3, NewSteps.normalizeRepeats(4))
        assertEquals(10, NewSteps.normalizeRepeats(10))
    }

    // -- The telemetry names -------------------------------------------------------------------------------------------------------------

    @Test
    fun theStepsOfAPartAreLoggedOncePerPhase() {
        assertEquals(mapOf("part" to "1", "step" to "listen"), LessonTelemetry.partStep(NewStep(CardPhase.Listen, 0)))
        assertEquals(mapOf("part" to "2", "step" to "read"), LessonTelemetry.partStep(NewStep(CardPhase.Read, 1, 1)))
        assertNull(LessonTelemetry.partStep(NewStep(CardPhase.Read, 1, 2)))
        assertEquals(mapOf("part" to "6+", "step" to "recall"), LessonTelemetry.partStep(NewStep(CardPhase.Recall, 7)))
        assertEquals(mapOf("part" to "1", "step" to "whole"), LessonTelemetry.partStep(NewStep(CardPhase.Whole, 0)))
        assertNull(LessonTelemetry.partStep(NewStep(CardPhase.Intro)))
    }

    @Test
    fun onlyTheNewPassageCountsAsMemorisingExceptRead() {
        val new = LessonCard.New(newItem(), day)
        val review = LessonCard.Review(reviewItem(), LessonBlock.Recent, 1, 1, day)
        assertTrue(LessonTelemetry.countsAsMemorising(new, NewStep(CardPhase.Listen)))
        assertTrue(LessonTelemetry.countsAsMemorising(new, NewStep(CardPhase.Recall)))
        assertFalse(LessonTelemetry.countsAsMemorising(new, NewStep(CardPhase.Read, 0, 2)))
        assertFalse(LessonTelemetry.countsAsMemorising(review, NewStep(CardPhase.Recall)))
        assertFalse(LessonTelemetry.countsAsMemorising(review, NewStep(CardPhase.Intro)))
    }

    @Test
    fun theLeavingPhasesCoverEveryPhase() {
        assertEquals("listen", LessonTelemetry.phaseName(CardPhase.Listen))
        assertEquals("read", LessonTelemetry.phaseName(CardPhase.Read))
        assertEquals("recall", LessonTelemetry.phaseName(CardPhase.Recall))
        assertEquals("intro", LessonTelemetry.phaseName(CardPhase.Intro))
        assertEquals("whole", LessonTelemetry.phaseName(CardPhase.Whole))
    }

    // -- The migration order ---------------------------------------------------------------------------------------------------------------

    @Test
    fun theSecondMigrationStepRunsOnlyAfterTheFirstSucceeded() = runTest {
        var ran = 0
        var firstDone = false
        // The first step fails: its flag stays unset and the second step does not run (it would pin the old edition for good).
        assertFalse(TranslationMigrationStartup.runInOrder(step1 = {}, step1Done = { firstDone }, step2 = { ran++ }))
        assertEquals(0, ran)
        // The first step succeeds: the second one runs.
        assertTrue(TranslationMigrationStartup.runInOrder(step1 = { firstDone = true }, step1Done = { firstDone }, step2 = { ran++ }))
        assertEquals(1, ran)
    }
}
