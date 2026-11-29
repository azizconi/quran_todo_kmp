package tj.app.quran_todo.ui.lesson

import androidx.compose.runtime.Immutable
import tj.app.quran_todo.hifz.model.AyahRange
import tj.app.quran_todo.hifz.model.PassageStage
import tj.app.quran_todo.hifz.model.ReviewGrade
import tj.app.quran_todo.hifz.schedule.LessonNewState
import tj.app.quran_todo.hifz.schedule.LessonPlan
import tj.app.quran_todo.ui.i18n.SummaryExtrasCopy

/** The ayah the "Read the meaning" button opens the reader on (with the translation on). */
@Immutable
data class MeaningTarget(val surah: Int, val ayah: Int)

/**
 * The end of the lesson (phase 6): the title, the three numbers, when the next repetitions are, the button that reads the meaning and
 * the quiet line about the prayer. All text is already in the language of the app; the screens only draw it.
 *
 * @property learnedTitle "An-Nas 1-6 - new for today" (never "learned": that word is for a passage whose repetition was clean, see
 * [confirmedTitle]); null when nothing new was learned today (the screen shows [SummaryExtrasCopy.lessonDone]).
 * @property learned the range of that title.
 * @property ayahsToday ayahs of all passages done today (new and repeated).
 * @property minutesToday the real time of the lesson (at least 1), or the estimate when it is not known.
 * @property streakDays days in a row with a lesson record.
 * @property nextReviewDays when the next repetitions come: at most two numbers of days, e.g. [1, 3] (1 = tomorrow).
 * @property nextReviewLine the same as a sentence ("We'll repeat it tomorrow and in 3 days"); null when [nextReviewDays] is empty.
 * @property meaningTarget the first new ayah; null when nothing new was learned (no button).
 * @property salahLine "If you are sure - recite them in your prayer today"; null unless the new passage was recalled well (GOOD or better).
 * @property learnedCount ayahs of the new passage, [repeatedCount] ayahs of the repetitions done today.
 * @property countsLine "Learned: 3 - Repeated: 6"; null when both are 0.
 * @property confirmedTitle "An-Nas 1-6 learned": a passage learned yesterday whose first repetition (R1) was clean today; null otherwise.
 * @property doneIsPrimary the button "Done" is the main (filled) one and "Meaning of these ayahs" the secondary one.
 */
@Immutable
data class LessonSummaryUi(
    val learnedTitle: String?,
    val learned: AyahRange?,
    val ayahsToday: Int,
    val minutesToday: Int,
    val streakDays: Int,
    val nextReviewDays: List<Int>,
    val nextReviewLine: String?,
    val meaningTarget: MeaningTarget?,
    val salahLine: String?,
    val learnedCount: Int = 0,
    val repeatedCount: Int = 0,
    val countsLine: String? = null,
    val confirmedTitle: String? = null,
    val doneIsPrimary: Boolean = true,
)

/** Builds [LessonSummaryUi] from the finished lesson. Pure. */
object LessonSummaryBuilder {
    /** At most this many "next time" days are shown. */
    const val MAX_NEXT_DAYS = 2

    /**
     * [plan] is the lesson of today (the new passage is [LessonNewState.DONE], repetitions have `done`), [streakDays] the streak,
     * [lessonSeconds] the real time of the lesson when it is known, [nameOf] the name of a surah in the language of the app.
     */
    fun build(
        plan: LessonPlan,
        streakDays: Int,
        lessonSeconds: Int?,
        copy: SummaryExtrasCopy,
        nameOf: (Int) -> String,
    ): LessonSummaryUi {
        val new = plan.newBlock?.takeIf { it.state == LessonNewState.DONE }
        val learned = new?.let { AyahRange(it.surah, it.startAyah, it.endAyah) }
        val range = learned?.let { rangeText(nameOf(it.surah), it.startAyah, it.endAyah) }
        val doneItems = (plan.recent + plan.old).filter { it.done }
        val repeatedAyahs = doneItems.sumOf { it.endAyah - it.startAyah + 1 }
        val ayahs = (learned?.ayahCount ?: 0) + repeatedAyahs
        // The word "learned" is for a passage of yesterday whose first repetition was recalled clean today.
        val confirmed = doneItems.firstOrNull { it.yesterday && (it.grade == ReviewGrade.GOOD || it.grade == ReviewGrade.EASY) }
        val confirmedRange = confirmed?.let { rangeText(nameOf(it.surah), it.startAyah, it.endAyah) }
        val minutes = lessonSeconds?.takeIf { it > 0 }?.let { LessonDurations.minutesOf(it * 1000L) } ?: plan.totalMinutes.coerceAtLeast(1)
        val days = nextDays(newLearned = new != null, repeated = doneItems.map { it.stage })
        return LessonSummaryUi(
            learnedTitle = range?.let(copy::newToday),
            learned = learned,
            ayahsToday = ayahs,
            minutesToday = minutes,
            streakDays = streakDays,
            nextReviewDays = days,
            nextReviewLine = days.takeIf { it.isNotEmpty() }?.let(copy::nextReview),
            meaningTarget = learned?.let { MeaningTarget(it.surah, it.startAyah) },
            salahLine = new?.takeIf { it.grade == ReviewGrade.GOOD || it.grade == ReviewGrade.EASY }?.let { copy.salahLine },
            learnedCount = learned?.ayahCount ?: 0,
            repeatedCount = repeatedAyahs,
            countsLine = copy.counts(learned?.ayahCount ?: 0, repeatedAyahs),
            confirmedTitle = confirmedRange?.let(copy::learned),
        )
    }

    /**
     * The nearest [MAX_NEXT_DAYS] different days of the ladder that come after today's work, counted from today: a new passage comes
     * back tomorrow (R1, day 1) and 3 days after that (R3, day 4: the steps add up, they are not "1 and 3"); a passage repeated today
     * waits as many days as its new stage says ([PassageStage.intervalDays]); the Old circle has no fixed day and is not counted.
     */
    fun nextDays(newLearned: Boolean, repeated: List<PassageStage>): List<Int> {
        val days = mutableSetOf<Int>()
        if (newLearned) {
            val first = PassageStage.R1.intervalDays!!
            days += first
            days += first + PassageStage.R3.intervalDays!!
        }
        repeated.mapNotNullTo(days) { it.intervalDays }
        return days.sorted().take(MAX_NEXT_DAYS)
    }

    /** "An-Nas 1-6", or "An-Nas 4" for one ayah (an en dash between the numbers). */
    fun rangeText(name: String, start: Int, end: Int): String = if (start == end) "$name $start" else "$name $start–$end"
}
