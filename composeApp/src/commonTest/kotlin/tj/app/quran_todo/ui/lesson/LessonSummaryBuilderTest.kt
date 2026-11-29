package tj.app.quran_todo.ui.lesson

import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.hifz.model.AyahRange
import tj.app.quran_todo.hifz.model.PassageStage
import tj.app.quran_todo.hifz.model.ReviewGrade
import tj.app.quran_todo.hifz.schedule.LessonItem
import tj.app.quran_todo.hifz.schedule.LessonNew
import tj.app.quran_todo.hifz.schedule.LessonNewState
import tj.app.quran_todo.hifz.schedule.LessonPlan
import tj.app.quran_todo.hifz.schedule.LessonTomorrow
import tj.app.quran_todo.ui.i18n.summaryExtrasCopy
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LessonSummaryBuilderTest {
    private val copy = summaryExtrasCopy(AppLanguage.EN)
    private val names = mapOf(114 to "An-Nas", 67 to "Al-Mulk")
    private fun nameOf(surah: Int) = names[surah] ?: "S$surah"

    private fun new(done: Boolean = true) = LessonNew(
        surah = 114, startAyah = 1, endAyah = 6,
        state = if (done) LessonNewState.DONE else LessonNewState.PENDING,
        grade = if (done) ReviewGrade.GOOD else null, passageId = 9, estimateSeconds = 300,
    )

    private fun item(id: Long, start: Int, end: Int, stage: PassageStage, done: Boolean = true) = LessonItem(
        passageId = id, surah = 67, startAyah = start, endAyah = end, stage = stage, hardAyahs = emptySet(),
        done = done, grade = if (done) ReviewGrade.GOOD else null, estimateSeconds = 60, overdueDays = 0,
    )

    private fun plan(new: LessonNew? = null, recent: List<LessonItem> = emptyList(), old: List<LessonItem> = emptyList(), minutes: Int = 9) =
        LessonPlan(
            today = 20_000, hasPlan = true, planFinished = false, newBlock = new, recent = recent, old = old,
            totalMinutes = minutes, remainingMinutes = 0, catchingUp = false, deferredCount = 0, isComplete = true, isEmpty = false,
            tomorrow = LessonTomorrow(newPassage = null, dueCount = 0),
        )

    private fun build(plan: LessonPlan, streak: Int = 4, seconds: Int? = 420) =
        LessonSummaryBuilder.build(plan, streak, seconds, copy, ::nameOf)

    @Test
    fun aLessonWithANewPassageNamesItAndOffersTheMeaning() {
        val ui = build(plan(new = new()))
        assertEquals("An-Nas 1–6 — new for today", ui.learnedTitle)
        assertEquals(AyahRange(114, 1, 6), ui.learned)
        assertEquals(MeaningTarget(114, 1), ui.meaningTarget)
        assertEquals("If you are sure, recite them in your prayer today", ui.salahLine)
        assertEquals(6, ui.ayahsToday)
        assertEquals(7, ui.minutesToday)
        assertEquals(4, ui.streakDays)
    }

    @Test
    fun aNewPassageComesBackTomorrowAndInFourDays() {
        val ui = build(plan(new = new()))
        assertEquals(listOf(1, 4), ui.nextReviewDays)
        assertEquals("We'll repeat it tomorrow and in 4 days", ui.nextReviewLine)
    }

    @Test
    fun withoutANewPassageThereIsNoTitleNoMeaningAndNoPrayerLine() {
        val ui = build(plan(recent = listOf(item(1, 1, 10, PassageStage.R7)), old = listOf(item(2, 11, 20, PassageStage.OLD))))
        assertNull(ui.learnedTitle)
        assertNull(ui.learned)
        assertNull(ui.meaningTarget)
        assertNull(ui.salahLine)
        assertEquals(20, ui.ayahsToday)
        assertEquals(listOf(7), ui.nextReviewDays, "the passage repeated today waits as its new stage says; the circle has no fixed day")
        assertEquals("We'll repeat it in 7 days", ui.nextReviewLine)
    }

    @Test
    fun aNewPassageThatWasNotDoneIsNotLearned() {
        val ui = build(plan(new = new(done = false), recent = listOf(item(1, 1, 3, PassageStage.R3))))
        assertNull(ui.learnedTitle)
        assertEquals(3, ui.ayahsToday)
        assertEquals(listOf(3), ui.nextReviewDays)
    }

    @Test
    fun onlyTheTwoNearestDaysAreShownAndWhatIsNotDoneIsNotCounted() {
        val recent = listOf(
            item(1, 1, 5, PassageStage.R7),
            item(2, 6, 10, PassageStage.R14),
            item(3, 11, 15, PassageStage.R3, done = false),
        )
        val ui = build(plan(new = new(), recent = recent))
        assertEquals(listOf(1, 4), ui.nextReviewDays)
        assertEquals(6 + 10, ui.ayahsToday)
        assertEquals(listOf(7, 14), LessonSummaryBuilder.nextDays(newLearned = false, repeated = listOf(PassageStage.R14, PassageStage.R7, PassageStage.OLD)))
        assertEquals(emptyList(), LessonSummaryBuilder.nextDays(newLearned = false, repeated = listOf(PassageStage.OLD)))
    }

    @Test
    fun noDaysMeansNoSentence() {
        val ui = build(plan(old = listOf(item(1, 1, 5, PassageStage.OLD))))
        assertEquals(emptyList(), ui.nextReviewDays)
        assertNull(ui.nextReviewLine)
    }

    @Test
    fun theRealTimeOfTheLessonWinsAndTheEstimateIsTheFallback() {
        assertEquals(1, build(plan(new = new()), seconds = 20).minutesToday, "never 0 minutes")
        assertEquals(9, build(plan(new = new(), minutes = 9), seconds = null).minutesToday)
        assertEquals(9, build(plan(new = new(), minutes = 9), seconds = 0).minutesToday)
        assertEquals(25, build(plan(new = new()), seconds = 1_500).minutesToday)
    }

    @Test
    fun aSingleAyahIsNamedWithoutARange() {
        assertEquals("An-Nas 4", LessonSummaryBuilder.rangeText("An-Nas", 4, 4))
        assertEquals("An-Nas 1–6", LessonSummaryBuilder.rangeText("An-Nas", 1, 6))
    }

    @Test
    fun theTextsAreInEveryLanguage() {
        for (language in AppLanguage.entries) {
            val c = summaryExtrasCopy(language)
            val ui = LessonSummaryBuilder.build(plan(new = new()), 3, 600, c, ::nameOf)
            assertTrue(assertNotNull(ui.learnedTitle).contains("An-Nas"), "$language")
            assertTrue(assertNotNull(ui.salahLine).isNotBlank(), "$language")
            assertTrue(assertNotNull(ui.nextReviewLine).contains("4"), "$language")
            assertTrue(c.lessonDone.isNotBlank() && c.readMeaning.isNotBlank() && c.doneButton.isNotBlank(), "$language")
            assertTrue(c.ayahsTodayLabel(6).isNotBlank() && c.minutesLabel(7).isNotBlank() && c.streakLabel(4).isNotBlank(), "$language")
        }
        assertEquals("Повторим завтра и через 3 дня", summaryExtrasCopy(AppLanguage.RU).nextReview(listOf(1, 3)))
        assertEquals("Повторим через 7 дней", summaryExtrasCopy(AppLanguage.RU).nextReview(listOf(7)))
        assertEquals("An-Nas 1–6 выучено", summaryExtrasCopy(AppLanguage.RU).learned("An-Nas 1–6"))
    }
}
