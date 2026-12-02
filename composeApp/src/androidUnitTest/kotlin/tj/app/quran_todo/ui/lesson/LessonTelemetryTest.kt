package tj.app.quran_todo.ui.lesson

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import tj.app.quran_todo.common.analytics.AnalyticsBuckets
import tj.app.quran_todo.hifz.model.PassageStage
import tj.app.quran_todo.hifz.model.ReviewGrade
import tj.app.quran_todo.hifz.model.ReviewKind
import tj.app.quran_todo.hifz.model.ReviewLogEntry
import tj.app.quran_todo.hifz.schedule.LessonItem
import tj.app.quran_todo.hifz.schedule.LessonNew
import tj.app.quran_todo.hifz.schedule.LessonNewState
import tj.app.quran_todo.hifz.schedule.LessonPlan
import tj.app.quran_todo.hifz.schedule.LessonTomorrow

class LessonTelemetryTest {
    private fun plan() = LessonPlan(
        today = 20_000, hasPlan = true, planFinished = false, newBlock = null, recent = emptyList(), old = emptyList(),
        totalMinutes = 10, remainingMinutes = 5, catchingUp = false, deferredCount = 0,
        isComplete = false, isEmpty = false,
        tomorrow = LessonTomorrow(newPassage = null, dueCount = 0),
    )

    private val newCard = LessonCard.New(
        LessonNew(
            surah = 78, startAyah = 1, endAyah = 5, state = LessonNewState.PENDING, grade = null, passageId = null, estimateSeconds = 120,
        ),
    )

    private fun review(block: LessonBlock) = LessonCard.Review(
        item = LessonItem(
            passageId = 1, surah = 79, startAyah = 1, endAyah = 5, stage = PassageStage.R3, hardAyahs = emptySet(),
            done = false, grade = null, estimateSeconds = 60, overdueDays = 0,
        ),
        block = block, position = 1, total = 2,
    )

    private fun working(card: LessonCard, phase: CardPhase) =
        LessonUi.Working(plan(), card, CardProgress(card.key, phase), surah = null, ayahs = emptyList())

    @Test
    fun theStepIsTheBlockOfTheCardInHand() {
        assertEquals("new", LessonTelemetry.abandoned(working(newCard, CardPhase.first(newCard)))?.step)
        assertEquals("recent", LessonTelemetry.abandoned(working(review(LessonBlock.Recent), CardPhase.Intro))?.step)
        assertEquals("old", LessonTelemetry.abandoned(working(review(LessonBlock.Old), CardPhase.Intro))?.step)
    }

    @Test
    fun thePhaseIsThePhaseOfTheCard() {
        assertEquals("listen", LessonTelemetry.abandoned(working(newCard, CardPhase.Listen))?.phase)
        assertEquals("read", LessonTelemetry.abandoned(working(newCard, CardPhase.Read))?.phase)
        assertEquals("recall", LessonTelemetry.abandoned(working(newCard, CardPhase.Recall))?.phase)
        assertEquals("whole", LessonTelemetry.abandoned(working(newCard, CardPhase.Whole))?.phase)
        assertEquals(
            LessonTelemetry.Exit("old", "intro"),
            LessonTelemetry.abandoned(working(review(LessonBlock.Old), CardPhase.Intro)),
        )
        assertEquals(
            LessonTelemetry.Exit("recent", "recall"),
            LessonTelemetry.abandoned(working(review(LessonBlock.Recent), CardPhase.Recall)),
        )
    }

    @Test
    fun aLessonThatIsNotRunningHasNoExit() {
        // The summary is a finished lesson: it is never "abandoned". The other faces have nothing to leave in the middle of.
        assertNull(LessonTelemetry.abandoned(LessonUi.Summary(plan(), closedNow = true)))
        assertNull(LessonTelemetry.abandoned(LessonUi.Summary(plan(), closedNow = false)))
        assertNull(LessonTelemetry.abandoned(LessonUi.NothingToday(plan())))
        assertNull(LessonTelemetry.abandoned(LessonUi.NoPlan))
        assertNull(LessonTelemetry.abandoned(LessonUi.Loading))
    }

    private fun entry(day: Int, kind: ReviewKind) = ReviewLogEntry(
        id = 0, passageId = null, surah = 1, startAyah = 1, endAyah = 2, kind = kind, grade = ReviewGrade.GOOD,
        epochDay = day, timestamp = 0,
    )

    @Test
    fun lessonDaysCountDifferentDaysWithALessonRecord() {
        val log = listOf(
            entry(10, ReviewKind.NEW), entry(10, ReviewKind.RECENT), entry(10, ReviewKind.OLD),
            entry(11, ReviewKind.RECENT),
            entry(12, ReviewKind.OLD),
            // A check is not a lesson, and neither is listening: a day with only those does not count.
            entry(13, ReviewKind.CHECK), entry(14, ReviewKind.LISTEN),
        )
        assertEquals(3, LessonTelemetry.lessonDays(log))
        assertEquals(0, LessonTelemetry.lessonDays(emptyList()))
    }

    @Test
    fun lessonDaysFallInTheBucketsOfTheProperty() {
        assertEquals("0", AnalyticsBuckets.lessonsDone(LessonTelemetry.lessonDays(emptyList())))
        assertEquals("1-3", AnalyticsBuckets.lessonsDone(3))
    }
}
