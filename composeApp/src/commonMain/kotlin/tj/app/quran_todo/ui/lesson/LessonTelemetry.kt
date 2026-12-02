package tj.app.quran_todo.ui.lesson

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import tj.app.quran_todo.common.analytics.AnalyticsBuckets
import tj.app.quran_todo.common.analytics.AnalyticsParams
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
     * ([AnalyticsValues.STEP_NEW], `recent` or `old`) and the `phase` is the phase of the card: `listen`, `read`, `recall`, `intro` (the
     * "listen first" card of a repetition) or `whole`. Null for everything that is not an unfinished lesson: the summary (the lesson is
     * done), no plan, nothing today, loading.
     */
    fun abandoned(ui: LessonUi): Exit? = when (ui) {
        is LessonUi.Working -> Exit(
            step = when (ui.card.block) {
                LessonBlock.New -> AnalyticsValues.STEP_NEW
                LessonBlock.Recent -> AnalyticsValues.STEP_RECENT
                LessonBlock.Old -> AnalyticsValues.STEP_OLD
            },
            phase = phaseName(ui.progress.phase),
        )
        is LessonUi.Summary, is LessonUi.NothingToday, LessonUi.NoPlan, LessonUi.Loading -> null
    }

    /** The name of a phase in the telemetry (a closed list of [AnalyticsValues]). */
    fun phaseName(phase: CardPhase): String = when (phase) {
        CardPhase.Listen -> AnalyticsValues.PHASE_LISTEN
        CardPhase.Read -> AnalyticsValues.PHASE_READ
        CardPhase.Recall -> AnalyticsValues.PHASE_RECALL
        CardPhase.Intro -> AnalyticsValues.PHASE_INTRO
        CardPhase.Whole -> AnalyticsValues.PHASE_WHOLE
    }

    /**
     * The parameters of `lesson_part_step`: the number of the part (1-based, bucketed) and the phase reached. Only the steps of a new
     * passage count; a repetition has no parts. Null for a step that is not logged ("Read" of the second and later repeat, and the
     * intro).
     */
    fun partStep(step: NewStep): Map<String, String>? {
        if (step.phase == CardPhase.Intro || (step.phase == CardPhase.Read && step.repeat > 1)) return null
        return mapOf(
            AnalyticsParams.PART to AnalyticsBuckets.lessonPart(step.chunk + 1),
            AnalyticsParams.STEP to phaseName(step.phase),
        )
    }

    /** A step of the lesson counts as "memorising" in the on-device counters: Listen, Recall and Whole of a new passage; not Read and not a repetition. */
    fun countsAsMemorising(card: LessonCard, step: NewStep): Boolean =
        card is LessonCard.New && (step.phase == CardPhase.Listen || step.phase == CardPhase.Recall || step.phase == CardPhase.Whole)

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
