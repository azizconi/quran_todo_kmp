package tj.app.quran_todo.ui.onboarding

import androidx.compose.runtime.Immutable
import tj.app.quran_todo.ui.state.LastReadPosition
import tj.app.quran_todo.ui.today.Goal
import tj.app.quran_todo.ui.today.GoalRingUi
import tj.app.quran_todo.ui.today.GoalRings
import tj.app.quran_todo.ui.today.QuranStripRow
import tj.app.quran_todo.ui.today.RingState
import tj.app.quran_todo.ui.today.TabConfig
import tj.app.quran_todo.ui.today.TodayCardId
import tj.app.quran_todo.ui.today.TodayLayout

/**
 * The one button of the last step (phase 4, decision 8): the first thing the person does in the app. Priority: Memorize, then Read,
 * then Understand.
 */
enum class FirstAction(val exit: OnboardingExit) {
    /** "Start the first lesson". */
    LESSON(OnboardingExit.Lesson),

    /** "Start with Al-Fatihah": the reader at the beginning (no place was read yet). */
    READ_FROM_START(OnboardingExit.Reader),

    /** "Continue from 2:255": the reader at the last place. */
    CONTINUE_READING(OnboardingExit.Reader),

    /** "Scroll from Al-Fatihah": the scroll at 1:1. */
    SCROLL(OnboardingExit.Scroll),
}

/** What the "Your screen is ready" step draws: a small Today (the rings and the first cards) and the tab bar, or the Quran strip. */
@Immutable
data class ScreenPreviewUi(
    /** A ring per chosen goal, with nothing done yet, in the order of the Today strip (lesson, reading, meaning). */
    val rings: List<GoalRingUi> = emptyList(),
    /** The first three cards of the Today screen that these goals give (the cards before any editing). */
    val cards: List<TodayCardId> = emptyList(),
    /** The bar that results: Today first, or without Today when [OnboardingUi.todayVisible] is off. */
    val tabs: TabConfig = TabConfig.Default,
    /** The rows over the Quran list while Today is hidden (the lesson of the day for Memorize); empty while Today is shown. */
    val quranStrip: List<QuranStripRow> = emptyList(),
)

/** The pure builders of the last step. */
object OnboardingPreview {
    /** How many cards of the default Today the preview names. */
    const val CARD_COUNT = 3

    /**
     * The preview of the screen for [goals] with the chosen measures. [lastRead] is the place the first action may continue from; the
     * picture does not change with it (see [firstAction]).
     */
    @Suppress("UNUSED_PARAMETER")
    fun of(goals: Set<Goal>, pages: Int, ayahs: Int, minutes: Int, todayVisible: Boolean, lastRead: LastReadPosition? = null): ScreenPreviewUi {
        val rings = GoalRings.Order.filter { it in goals }.map { goal ->
            GoalRingUi(
                goal = goal,
                fraction = 0f,
                current = 0,
                target = when (goal) {
                    Goal.READ -> pages
                    Goal.MEANING -> ayahs
                    Goal.MEMORIZE -> minutes
                },
                state = RingState.ACTIVE,
                minutesLeft = if (goal == Goal.MEMORIZE) minutes else 0,
            )
        }
        return ScreenPreviewUi(
            rings = rings,
            cards = TodayLayout.default(goals).take(CARD_COUNT),
            tabs = TabConfig(todayVisible = todayVisible, todayFirst = true),
            quranStrip = if (!todayVisible && Goal.MEMORIZE in goals) listOf(QuranStripRow.Lesson(minutes = minutes, done = false)) else emptyList(),
        )
    }

    /**
     * The one button: the lesson with Memorize; else the reader (from the last place when there is one, else from Al-Fatihah) with Read;
     * else the scroll with Understand. Nothing chosen (not reachable: "Next" is off): the reader from the start.
     */
    fun firstAction(goals: Set<Goal>, lastRead: LastReadPosition?): FirstAction = when {
        Goal.MEMORIZE in goals -> FirstAction.LESSON
        Goal.READ in goals -> if (lastRead != null) FirstAction.CONTINUE_READING else FirstAction.READ_FROM_START
        Goal.MEANING in goals -> FirstAction.SCROLL
        else -> FirstAction.READ_FROM_START
    }
}
