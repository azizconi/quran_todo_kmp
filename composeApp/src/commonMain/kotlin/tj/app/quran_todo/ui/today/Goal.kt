package tj.app.quran_todo.ui.today

import androidx.compose.runtime.Immutable
import tj.app.quran_todo.common.analytics.AnalyticsValues
import tj.app.quran_todo.ui.state.OnboardingGoal

/** What the person came for (plan 3, section 1). Each goal has a measure for the day and its own cards on the Today screen. */
enum class Goal(
    /** The stored name (`goals_enabled` is a comma list of them); never renamed. */
    val key: String,
) {
    READ("read"),
    MEANING("meaning"),
    MEMORIZE("memorize"),
    ;

    companion object {
        /**
         * The one order the goals are listed in on every screen of both platforms (the goal cards of the first run, the measures, the
         * goals sheet, "My goals", the rings, the toggles): Read, Understand, Memorize (as in the mockups). The enum order of [Goal] is only the stored order.
         */
        val displayOrder: List<Goal> = listOf(READ, MEANING, MEMORIZE)

        fun fromKey(key: String?): Goal? = entries.firstOrNull { it.key == key?.trim() }

        /** The goals of a stored comma list; unknown names are dropped, the order of the enum is kept. */
        fun decode(text: String?): Set<Goal> {
            val keys = text.orEmpty().split(',').map { it.trim() }.filter { it.isNotEmpty() }.toSet()
            return entries.filter { it.key in keys }.toSet()
        }

        fun encode(goals: Set<Goal>): String = entries.filter { it in goals }.joinToString(",") { it.key }

        /** The word of [AnalyticsValues] for a set of goals (`goals` parameter): one of the eight closed values. */
        fun analyticsValue(goals: Set<Goal>): String = when {
            READ in goals && MEANING in goals && MEMORIZE in goals -> AnalyticsValues.GOALS_ALL
            READ in goals && MEANING in goals -> AnalyticsValues.GOALS_READ_MEANING
            READ in goals && MEMORIZE in goals -> AnalyticsValues.GOALS_READ_MEMORIZE
            MEANING in goals && MEMORIZE in goals -> AnalyticsValues.GOALS_MEANING_MEMORIZE
            READ in goals -> AnalyticsValues.GOAL_READ
            MEANING in goals -> AnalyticsValues.GOAL_MEANING
            MEMORIZE in goals -> AnalyticsValues.GOAL_MEMORIZE
            else -> AnalyticsValues.GOALS_NONE
        }

        /** The main goal of a set (the first action follows it): memorize, then read, then meaning; null for an empty set. */
        fun primary(goals: Set<Goal>): Goal? = when {
            MEMORIZE in goals -> MEMORIZE
            READ in goals -> READ
            MEANING in goals -> MEANING
            else -> null
        }
    }
}

/** The measure of each goal for one day: ranges, defaults and clamps. Minutes are shown, not counted, for the lesson (see [GoalRings]). */
object GoalMeasure {
    const val PAGES_MIN = 1
    const val PAGES_MAX = 20
    const val PAGES_DEFAULT = 2

    const val AYAHS_MIN = 1
    const val AYAHS_MAX = 50
    const val AYAHS_DEFAULT = 5

    const val MINUTES_MIN = 3
    const val MINUTES_MAX = 30
    const val MINUTES_DEFAULT = 6

    fun pages(value: Int): Int = value.coerceIn(PAGES_MIN, PAGES_MAX)
    fun ayahs(value: Int): Int = value.coerceIn(AYAHS_MIN, AYAHS_MAX)
    fun minutes(value: Int): Int = value.coerceIn(MINUTES_MIN, MINUTES_MAX)

    /** The values the steppers of the measure offer (phase 4, decision 5): pages 1..10, 12, 15, 20; ayahs 1..10, 15, 20, 25, 30, 40, 50; minutes 3..10, 12, 15, 20, 25, 30. */
    val PAGE_STEPS: List<Int> = (1..10).toList() + listOf(12, 15, 20)
    val AYAH_STEPS: List<Int> = (1..10).toList() + listOf(15, 20, 25, 30, 40, 50)
    val MINUTE_STEPS: List<Int> = (3..10).toList() + listOf(12, 15, 20, 25, 30)

    /** The steps of [goal]'s measure, ascending. */
    fun steps(goal: Goal): List<Int> = when (goal) {
        Goal.READ -> PAGE_STEPS
        Goal.MEANING -> AYAH_STEPS
        Goal.MEMORIZE -> MINUTE_STEPS
    }

    /** The default of [goal]'s measure. */
    fun default(goal: Goal): Int = when (goal) {
        Goal.READ -> PAGES_DEFAULT
        Goal.MEANING -> AYAHS_DEFAULT
        Goal.MEMORIZE -> MINUTES_DEFAULT
    }

    /** [value] clamped into the range of [goal]'s measure. */
    fun clamp(goal: Goal, value: Int): Int = when (goal) {
        Goal.READ -> pages(value)
        Goal.MEANING -> ayahs(value)
        Goal.MEMORIZE -> minutes(value)
    }

    /** The next step above [value] (a value that is not a step moves to the first step above it); [value] itself at the top. */
    fun stepUp(goal: Goal, value: Int): Int {
        val steps = steps(goal)
        return steps.firstOrNull { it > value } ?: steps.last().coerceAtLeast(clamp(goal, value))
    }

    /** The next step below [value]; [value] itself (clamped) at the bottom. */
    fun stepDown(goal: Goal, value: Int): Int {
        val steps = steps(goal)
        return steps.lastOrNull { it < value } ?: steps.first().coerceAtMost(clamp(goal, value))
    }

    /** True when [value] can not go further in the direction (the stepper button is off, and nothing is felt). */
    fun atTop(goal: Goal, value: Int): Boolean = value >= steps(goal).last()
    fun atBottom(goal: Goal, value: Int): Boolean = value <= steps(goal).first()
}

/**
 * The goals as the Today screen sees them: the [enabled] ones and the measure of each. [explicit] is false while the set is derived
 * ([GoalsResolver]) and true once the person saved it.
 */
@Immutable
data class GoalsState(
    val enabled: Set<Goal> = setOf(Goal.READ, Goal.MEANING),
    val pages: Int = GoalMeasure.PAGES_DEFAULT,
    val ayahs: Int = GoalMeasure.AYAHS_DEFAULT,
    val minutes: Int = GoalMeasure.MINUTES_DEFAULT,
    val explicit: Boolean = false,
) {
    fun has(goal: Goal): Boolean = goal in enabled

    /** The enabled goals in the order of the enum (read, meaning, memorize). */
    val ordered: List<Goal> get() = Goal.entries.filter { it in enabled }
}

/** Where the goals come from before the person saved them once. Pure: the first run needs no async migration. */
object GoalsResolver {
    /** What an empty install gets: reading, and the meaning of what is read. */
    val Fallback: Set<Goal> = setOf(Goal.READ, Goal.MEANING)

    /**
     * [stored] (null: nothing saved yet) wins. Otherwise the onboarding goals (memorize gives [Goal.MEMORIZE], read or listen gives
     * [Goal.READ]), a plan that exists ([hasPlan], memorize) and a reading plan that exists ([hasKhatm], read) are added together;
     * when there is none of them the result is [Fallback].
     */
    fun resolve(stored: Set<Goal>?, onboardingGoals: Set<String>, hasPlan: Boolean, hasKhatm: Boolean): Set<Goal> {
        if (stored != null) return stored
        val derived = buildSet {
            if (OnboardingGoal.MEMORIZE in onboardingGoals) add(Goal.MEMORIZE)
            if (OnboardingGoal.READ in onboardingGoals || OnboardingGoal.LISTEN in onboardingGoals) add(Goal.READ)
            if (hasPlan) add(Goal.MEMORIZE)
            if (hasKhatm) add(Goal.READ)
        }
        return derived.ifEmpty { Fallback }
    }

    fun state(settings: TodaySettings, onboardingGoals: Set<String>, hasPlan: Boolean, hasKhatm: Boolean): GoalsState =
        GoalsState(
            enabled = resolve(settings.storedGoals, onboardingGoals, hasPlan, hasKhatm),
            pages = GoalMeasure.pages(settings.pages),
            ayahs = GoalMeasure.ayahs(settings.ayahs),
            minutes = GoalMeasure.minutes(settings.minutes),
            explicit = settings.storedGoals != null,
        )
}
