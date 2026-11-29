package tj.app.quran_todo.ui.lesson

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import tj.app.quran_todo.common.analytics.AnalyticsBuckets
import tj.app.quran_todo.common.analytics.AnalyticsUserProps
import tj.app.quran_todo.common.analytics.AnalyticsValues
import tj.app.quran_todo.common.analytics.AppTelemetry
import tj.app.quran_todo.hifz.HifzRepository
import tj.app.quran_todo.hifz.model.ReviewKind
import tj.app.quran_todo.hifz.model.ReviewLogEntry

/** The names that the lesson events carry. Pure, so they are unit tested. */
object LessonTelemetry {
    /** The two parameters of `lesson_abandoned`. */
    data class Exit(val step: String, val phase: String)

    /**
     * What `lesson_abandoned` says about a lesson that is left now: the `step` is the block of the card the person was working on
     * ([AnalyticsValues.STEP_NEW], `recent` or `old`) and the `phase` is `recall` once the card's Recall has started, `before_recall`
     * in Listen, Read and Intro. Null for everything that is not an unfinished lesson: the summary (the lesson is done), no plan,
     * nothing today, loading.
     */
    fun abandoned(ui: LessonUi): Exit? = when (ui) {
        is LessonUi.Working -> Exit(
            step = when (ui.card.block) {
                LessonBlock.New -> AnalyticsValues.STEP_NEW
                LessonBlock.Recent -> AnalyticsValues.STEP_RECENT
                LessonBlock.Old -> AnalyticsValues.STEP_OLD
            },
            phase = if (ui.progress.phase == CardPhase.Recall || ui.progress.phase == CardPhase.Whole) AnalyticsValues.PHASE_RECALL else AnalyticsValues.PHASE_BEFORE_RECALL,
        )
        is LessonUi.Summary, is LessonUi.NothingToday, LessonUi.NoPlan, LessonUi.Loading -> null
    }

    /**
     * How many different days have a lesson record (a new passage or a repetition; a check or listening is not a lesson) in the
     * review log. There is no counter of finished lessons, and this is what the log holds: a day with at least one graded card.
     */
    fun lessonDays(log: List<ReviewLogEntry>): Int =
        log.asSequence().filter { it.kind.isLesson }.map { it.epochDay }.toSet().size

    /**
     * Sets the `lessons_done` user property from the review log: one read of the log, in the background (the repository switches
     * to its own dispatcher), so it is safe at the start of the app and right after a lesson was completed.
     */
    suspend fun publishLessonsDone(hifz: HifzRepository, today: Int) {
        val days = try {
            lessonDays(hifz.reviewLog(0, today).first())
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            return
        }
        AppTelemetry.setUserProperty(AnalyticsUserProps.LESSONS_DONE, AnalyticsBuckets.lessonsDone(days))
    }
}

private val ReviewKind.isLesson: Boolean
    get() = this == ReviewKind.NEW || this == ReviewKind.RECENT || this == ReviewKind.OLD
