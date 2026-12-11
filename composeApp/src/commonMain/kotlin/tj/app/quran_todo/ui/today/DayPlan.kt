package tj.app.quran_todo.ui.today

import androidx.compose.runtime.Immutable
import tj.app.quran_todo.common.mushaf.MushafPages
import tj.app.quran_todo.hifz.schedule.LessonNewState
import tj.app.quran_todo.hifz.schedule.LessonPlan
import tj.app.quran_todo.ui.reading.ReadingPlace
import tj.app.quran_todo.ui.state.LastReadPosition

/** A step of the day plan (docs/redesign/TODAY_V2_PLAN.md). */
enum class DayStepKind { NEW, REVIEW, READ, MEANING, MAKE_PLAN }

@Immutable
data class DayStepUi(
    val kind: DayStepKind,
    val done: Boolean,
    /** 0..1 (1 when done). */
    val fraction: Float,
    /** Pages / ayahs / passages done. */
    val current: Int = 0,
    /** Pages / ayahs / passages in all. */
    val target: Int = 0,
    /** Minutes left (NEW, REVIEW); 0 = unknown. */
    val minutes: Int = 0,
    /** NEW: block; REVIEW: first not-done item; READ: last-read place; MEANING: reading place. */
    val surah: Int? = null,
    val startAyah: Int? = null,
    val endAyah: Int? = null,
    /** READ: mushaf page of the place. */
    val page: Int? = null,
)

enum class HeroMode { STEP, ALL_DONE, CONTINUE }

@Immutable
data class DayHeroUi(
    val mode: HeroMode,
    /** STEP: the first not-done step. */
    val step: DayStepUi? = null,
    /** 1-based number of that step among the plan's steps. */
    val index: Int = 0,
    val count: Int = 0,
    /** One ayah of the step (STEP) or of the last-read place (CONTINUE / ALL_DONE), bismillah cut. */
    val arabic: String? = null,
    /** CONTINUE / ALL_DONE: the last-read place. */
    val surah: Int = 1,
    val ayah: Int = 1,
)

@Immutable
data class WeekDayUi(val epochDay: Int, val weekday: Int, val done: Boolean, val isToday: Boolean, val fraction: Float)

@Immutable
data class WeekUi(val days: List<WeekDayUi> = emptyList(), val streak: Int = 0)

@Immutable
data class DayPlanUi(
    val steps: List<DayStepUi> = emptyList(),
    val doneCount: Int = 0,
    val allDone: Boolean = false,
    val hero: DayHeroUi = DayHeroUi(HeroMode.CONTINUE),
    val week: WeekUi = WeekUi(),
)

/** The one ayah the hero shows in Arabic. */
@Immutable
data class HeroPlace(val surah: Int, val ayah: Int)

/** The plan of the day: what is next, what is done, the week. Pure. */
object DayPlan {
    const val KEEP_DONE_DAYS = 120
    private const val WEEK = 7

    /**
     * [strip] is the goal strip of [GoalRings]: READ and MEANING take their numbers from its rings, so the plan agrees with them.
     * [doneDays] are the days the plan was all done before (today's own value comes from the steps). [heroArabic] is the Arabic of
     * [heroPlace] that the caller loaded.
     */
    fun build(
        goals: GoalsState,
        strip: GoalStripUi,
        lesson: LessonPlan?,
        lastRead: LastReadPosition?,
        readingPlace: ReadingPlace?,
        today: Int,
        doneDays: Collection<Int> = emptyList(),
        heroArabic: String? = null,
    ): DayPlanUi {
        val steps = steps(goals, strip, lesson, lastRead, readingPlace)
        val doneCount = steps.count { it.done }
        val allDone = steps.isNotEmpty() && doneCount == steps.size
        val fraction = if (steps.isEmpty()) 0f else doneCount.toFloat() / steps.size
        return DayPlanUi(
            steps = steps,
            doneCount = doneCount,
            allDone = allDone,
            hero = hero(steps, allDone, lastRead, heroArabic),
            week = week(today, allDone, fraction, doneDays),
        )
    }

    fun steps(goals: GoalsState, strip: GoalStripUi, lesson: LessonPlan?, lastRead: LastReadPosition?, readingPlace: ReadingPlace?): List<DayStepUi> {
        val steps = ArrayList<DayStepUi>(4)
        if (Goal.MEMORIZE in goals.enabled) steps += memorize(lesson)
        if (Goal.READ in goals.enabled) {
            strip.rings.firstOrNull { it.goal == Goal.READ }?.let { ring ->
                val (surah, ayah) = placeOf(lastRead)
                steps += DayStepUi(
                    kind = DayStepKind.READ,
                    done = ring.state == RingState.DONE,
                    fraction = if (ring.state == RingState.DONE) 1f else ring.fraction,
                    current = ring.current,
                    target = ring.target,
                    surah = surah,
                    startAyah = ayah,
                    page = MushafPages.pageOf(surah, ayah),
                )
            }
        }
        if (Goal.MEANING in goals.enabled) {
            strip.rings.firstOrNull { it.goal == Goal.MEANING }?.let { ring ->
                val valid = readingPlace != null && readingPlace.surah in 1..114
                steps += DayStepUi(
                    kind = DayStepKind.MEANING,
                    done = ring.state == RingState.DONE,
                    fraction = if (ring.state == RingState.DONE) 1f else ring.fraction,
                    current = ring.current,
                    target = ring.target,
                    surah = if (valid) readingPlace!!.surah else 1,
                    startAyah = if (valid) readingPlace!!.ayah else 1,
                )
            }
        }
        return steps
    }

    private fun memorize(lesson: LessonPlan?): List<DayStepUi> {
        lesson ?: return emptyList()
        if (lesson.paused != null) return emptyList()
        if (!lesson.hasPlan) return listOf(DayStepUi(DayStepKind.MAKE_PLAN, done = false, fraction = 0f))
        if (lesson.isEmpty) return emptyList()
        val out = ArrayList<DayStepUi>(2)
        lesson.newBlock?.takeIf { it.state != LessonNewState.DEFERRED }?.let { block ->
            val done = block.state == LessonNewState.DONE
            out += DayStepUi(
                kind = DayStepKind.NEW,
                done = done,
                fraction = if (done) 1f else 0f,
                minutes = ceilMinutes(block.estimateSeconds),
                surah = block.surah,
                startAyah = block.startAyah,
                endAyah = block.endAyah,
            )
        }
        val items = lesson.recent + lesson.old
        if (items.isNotEmpty()) {
            val left = items.filter { !it.done }
            val first = left.firstOrNull()
            val doneItems = items.size - left.size
            out += DayStepUi(
                kind = DayStepKind.REVIEW,
                done = left.isEmpty(),
                fraction = if (left.isEmpty()) 1f else doneItems.toFloat() / items.size,
                current = doneItems,
                target = items.size,
                minutes = ceilMinutes(left.sumOf { it.estimateSeconds }),
                surah = first?.surah,
                startAyah = first?.startAyah,
                endAyah = first?.endAyah,
            )
        }
        return out
    }

    private fun ceilMinutes(seconds: Int): Int = if (seconds <= 0) 0 else (seconds + 59) / 60

    private fun placeOf(position: LastReadPosition?): Pair<Int, Int> {
        val surah = position?.surah?.takeIf { it in 1..114 } ?: return 1 to 1
        return surah to (position.ayahInSurah ?: 1).coerceAtLeast(1)
    }

    private fun hero(steps: List<DayStepUi>, allDone: Boolean, lastRead: LastReadPosition?, arabic: String?): DayHeroUi {
        val (surah, ayah) = placeOf(lastRead)
        if (steps.isEmpty()) return DayHeroUi(HeroMode.CONTINUE, arabic = arabic, surah = surah, ayah = ayah)
        if (allDone) return DayHeroUi(HeroMode.ALL_DONE, count = steps.size, arabic = arabic, surah = surah, ayah = ayah)
        val index = steps.indexOfFirst { !it.done }
        return DayHeroUi(HeroMode.STEP, step = steps[index], index = index + 1, count = steps.size, arabic = arabic, surah = surah, ayah = ayah)
    }

    /** The ayah whose Arabic the hero shows, or null (a plan to make has none). */
    fun heroPlace(hero: DayHeroUi): HeroPlace? {
        if (hero.mode != HeroMode.STEP) return HeroPlace(hero.surah, hero.ayah)
        val step = hero.step ?: return null
        val surah = step.surah ?: return null
        return HeroPlace(surah, step.startAyah ?: 1)
    }

    /** Monday = 0 .. Sunday = 6, the same as the date line. */
    fun weekdayOf(epochDay: Int): Int = (((epochDay + 3) % 7) + 7) % 7

    /**
     * The calendar week that holds [today], Monday first (all five languages of the app start the week on Monday), and the streak.
     * The days after today are empty circles. [todayFraction] is the share of today's steps done.
     */
    fun week(today: Int, todayDone: Boolean, todayFraction: Float, doneDays: Collection<Int>): WeekUi {
        val done = doneDays.toHashSet()
        val monday = today - weekdayOf(today)
        val days = (monday until monday + WEEK).map { day ->
            val isToday = day == today
            val isDone = if (isToday) todayDone else day in done
            WeekDayUi(
                epochDay = day,
                weekday = weekdayOf(day),
                done = isDone,
                isToday = isToday,
                fraction = when {
                    isDone -> 1f
                    isToday -> todayFraction.coerceIn(0f, 1f)
                    else -> 0f
                },
            )
        }
        var streak = 0
        var day = if (todayDone) today else today - 1
        if (todayDone) {
            streak = 1
            day = today - 1
        }
        while (day in done) {
            streak++
            day--
        }
        return WeekUi(days, streak)
    }

    /** The newest [KEEP_DONE_DAYS] of [days] with [day] added, sorted ascending. */
    fun withDay(days: Collection<Int>, day: Int): List<Int> = (days + day).distinct().sorted().takeLast(KEEP_DONE_DAYS)

    fun encodeDays(days: Collection<Int>): String = days.joinToString(",")

    fun decodeDays(text: String?): List<Int> =
        text.orEmpty().split(',').mapNotNull { it.trim().toIntOrNull() }.distinct().sorted().takeLast(KEEP_DONE_DAYS)
}
