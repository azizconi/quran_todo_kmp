package tj.app.quran_todo.ui.progress

import androidx.compose.runtime.Immutable
import kotlin.math.roundToInt
import tj.app.quran_todo.hifz.model.HifzScope

/** What the screen shows: a skeleton while the data arrives, an invitation when nothing was started, the content. */
enum class ProgressPhase { Loading, Empty, Content }

/** State of one surah on the Quran map. */
enum class MapState { NotStarted, Learning, Learned }

/**
 * The big ring and the lines under it. The ring is measured against the person's PLAN ([planScope] set: its surahs are the
 * whole), and against the whole Quran when there is no plan ([planScope] null). [percent] is whole percent: 0 only when nothing
 * of the ring's whole is covered, 100 only when all of it is.
 */
@Immutable
data class HeroUi(
    /** Ayahs gone through ("covered") in the whole Quran. */
    val coveredAyahs: Int,
    /** Ayahs of the whole Quran that are learned: their passage is past the 7-day repetition. */
    val learnedAyahs: Int,
    val totalAyahs: Int,
    /** Surahs whose every ayah is learned ("I know by heart"). */
    val learnedSurahs: Int,
    /** Surahs being learned: some ayahs covered but not all learned, or the current surah of the plan. */
    val learningSurahs: Int,
    val percent: Int,
    /** Covered ayahs / the ring's whole, 0..1: the same number the small ring on the home screen shows. */
    val fraction: Float,
    /** The preset of the active plan the ring is measured against; null = the ring is the whole Quran. */
    val planScope: HifzScope? = null,
    /** Covered and learned ayahs inside the ring's whole, and the whole itself (plan ayahs, or 6236 without a plan). */
    val ringCovered: Int = coveredAyahs,
    val ringLearned: Int = learnedAyahs,
    val ringTotal: Int = totalAyahs,
)

/** One of the 114 cells of the Quran map. */
@Immutable
data class MapCellUi(
    val number: Int,
    val name: String,
    val ayahCount: Int,
    /** Learned ayahs; every ayah for a memorized surah. */
    val learnedAyahs: Int,
    val state: MapState,
    /** The surah has difficult ayahs (voice mistakes, "Hard" answers): a small mark on the cell (MEMORY_MODE_PLAN stage 3). */
    val hasHard: Boolean = false,
) {
    /** Share of learned ayahs, 0..1: how far the cell is filled from the bottom. */
    val fraction: Float
        get() = if (ayahCount > 0) (learnedAyahs.toFloat() / ayahCount).coerceIn(0f, 1f) else 0f
}

/** Today's lesson as its tile says it. */
sealed interface TodayUi {
    /** No lesson at all today (no plan and nothing to review). */
    data object None : TodayUi

    /** Everything in the lesson is done. */
    data object Done : TodayUi

    /** [left] of [total] cards of the lesson are still to do. */
    data class Left(val left: Int, val total: Int) : TodayUi
}

/** The four tiles. */
@Immutable
data class TilesUi(
    val streakDays: Int,
    val today: TodayUi,
    /**
     * Share of the repetitions of the last 30 days that were not "Forgot", in whole percent; null when there was no repetition
     * yet. Never 100 while a repetition was forgotten.
     */
    val retentionPercent: Int?,
    /** How many repetitions the percentage is made of. */
    val retentionRepetitions: Int,
    /** Difficult ayahs right now (the marks inside the passages). */
    val hardAyahs: Int,
)

/**
 * One bar of the activity chart: [epochDay] is the local calendar day, [learned] the new ayahs of the day and [reviewed] the
 * ayahs repeated that day (every ayah once per kind).
 */
@Immutable
data class ActivityDayUi(
    val epochDay: Int,
    val learned: Int,
    val reviewed: Int,
    /**
     * Passages listened to that day ("Listen to the old", task F1b). It is NOT part of [reviewed] or [total]: listening is a help,
     * not a repetition, and the bar of the day does not grow with it. Shown as a line of its own.
     */
    val listened: Int = 0,
) {
    val total: Int get() = learned + reviewed
}

/** The last days, oldest first; the last one is today. */
@Immutable
data class ActivityUi(val days: List<ActivityDayUi>) {
    val totalLearned: Int get() = days.sumOf { it.learned }
    val totalReviewed: Int get() = days.sumOf { it.reviewed }

    /** Passages listened to over all the days, and on the last day (today). */
    val totalListened: Int get() = days.sumOf { it.listened }
    val listenedToday: Int get() = days.lastOrNull()?.listened ?: 0
    val peak: Int get() = days.maxOfOrNull { it.total } ?: 0
    val isEmpty: Boolean get() = days.all { it.total == 0 }
}

/** One of the 30 juz: how much of it is learned. */
@Immutable
data class JuzUi(
    val juz: Int,
    val arabicName: String,
    val ayahCount: Int,
    val learnedAyahs: Int,
    /** Where the juz starts: the reader opens here. */
    val startSurah: Int,
    val startAyah: Int,
) {
    val fraction: Float
        get() = if (ayahCount > 0) (learnedAyahs.toFloat() / ayahCount).coerceIn(0f, 1f) else 0f

    /** Whole percent: 0 only when nothing is learned, 100 only when everything is. */
    val percent: Int
        get() = when {
            learnedAyahs <= 0 -> 0
            learnedAyahs >= ayahCount -> 100
            else -> (fraction * 100f).roundToInt().coerceIn(1, 99)
        }
}

/** What the plan line says about the plan. */
enum class PlanStatus {
    /** There is no plan: the line invites to make one. */
    NoPlan,

    /** Every surah of the plan is covered. */
    Finished,

    /** There is a finish date by the pace and no target date to compare it with. */
    Finish,

    /** Behind the line to the target date by [PlanLineUi.ayahs] ayahs. */
    Behind,

    /** Not behind yet, but the pace is too low for the target date: [PlanLineUi.ayahs] ayahs a day are needed. */
    NeedPace,

    /** The pace finishes before the target date. */
    Ahead,

    /** The pace finishes on the target date. */
    OnTrack,
}

/** The line about the plan. [finishEpochDay] is where the pace leads; [ayahs] depends on [status]. */
@Immutable
data class PlanLineUi(
    val status: PlanStatus,
    val scope: HifzScope? = null,
    val finishEpochDay: Int? = null,
    val ayahs: Int = 0,
)

/** A surah with difficult ayahs; [ayahs] are numbers inside the surah, ascending. */
@Immutable
data class HardSpotUi(val surah: Int, val name: String, val ayahs: List<Int>)

/** The surah with the lowest share of kept repetitions in the last 30 days ("Weakest: Al-Mulk, 60%"). */
@Immutable
data class WeakestUi(val surah: Int, val name: String, val percent: Int)

@Immutable
data class ProgressUi(
    val phase: ProgressPhase = ProgressPhase.Loading,
    /** The epoch day the screen is for: dates in the plan line get their year relative to it. */
    val today: Int = 0,
    val hero: HeroUi = HeroUi(0, 0, 0, 0, 0, 0, 0f),
    val cells: List<MapCellUi> = emptyList(),
    val tiles: TilesUi = TilesUi(0, TodayUi.None, null, 0, 0),
    val activity: ActivityUi = ActivityUi(emptyList()),
    val juz: List<JuzUi> = emptyList(),
    val plan: PlanLineUi = PlanLineUi(PlanStatus.NoPlan),
    val hard: List<HardSpotUi> = emptyList(),
    /** The weakest surah by retention; null without enough repetitions (or when nothing was forgotten). */
    val weakest: WeakestUi? = null,
)

/** The four blocks of the page, top to bottom (UX task U25). The report for the teacher is the action of the top bar, not a block. */
enum class ProgressBlock { PlanAndStreak, Week, HardPlaces, QuranMap }
