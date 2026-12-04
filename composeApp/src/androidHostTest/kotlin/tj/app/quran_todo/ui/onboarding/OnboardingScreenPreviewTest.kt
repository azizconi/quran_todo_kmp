package tj.app.quran_todo.ui.onboarding

import tj.app.quran_todo.ui.state.LastReadPosition
import tj.app.quran_todo.ui.today.Goal
import tj.app.quran_todo.ui.today.QuranStripRow
import tj.app.quran_todo.ui.today.RingState
import tj.app.quran_todo.ui.today.TodayCardId
import tj.app.quran_todo.ui.today.TodayLayout
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** "Your screen is ready": the preview and the one button for each of the seven combinations of goals. */
class OnboardingScreenPreviewTest {
    private val combinations: List<Set<Goal>> = listOf(
        setOf(Goal.READ),
        setOf(Goal.MEANING),
        setOf(Goal.MEMORIZE),
        setOf(Goal.READ, Goal.MEANING),
        setOf(Goal.READ, Goal.MEMORIZE),
        setOf(Goal.MEANING, Goal.MEMORIZE),
        setOf(Goal.READ, Goal.MEANING, Goal.MEMORIZE),
    )
    private val stoppedAt = LastReadPosition(surah = 2, ayahInSurah = 255, legacyGlobalAyah = null)

    @Test
    fun everyCombinationHasARingForEachChosenGoalWithNothingDone() {
        for (goals in combinations) {
            val preview = OnboardingPreview.of(goals, pages = 3, ayahs = 7, minutes = 9, todayVisible = true)
            assertEquals(goals, preview.rings.map { it.goal }.toSet(), "$goals")
            assertEquals(goals.size, preview.rings.size)
            assertTrue(preview.rings.all { it.fraction == 0f && it.current == 0 && it.state == RingState.ACTIVE })
            // The rings follow the order of the strip: reading, meaning, lesson.
            assertEquals(listOf(Goal.READ, Goal.MEANING, Goal.MEMORIZE).filter { it in goals }, preview.rings.map { it.goal })
            for (ring in preview.rings) {
                assertEquals(
                    when (ring.goal) {
                        Goal.READ -> 3
                        Goal.MEANING -> 7
                        Goal.MEMORIZE -> 9
                    },
                    ring.target,
                )
            }
        }
    }

    @Test
    fun theCardsAreTheFirstThreeOfTheDefaultScreenAndNeverTheNewCards() {
        for (goals in combinations) {
            val preview = OnboardingPreview.of(goals, 2, 5, 6, todayVisible = true)
            assertEquals(TodayLayout.default(goals).take(OnboardingPreview.CARD_COUNT), preview.cards)
            assertTrue(preview.cards.none { it == TodayCardId.MY_SURAHS || it == TodayCardId.LISTEN })
        }
        assertEquals(
            listOf(TodayCardId.LESSON, TodayCardId.CONTINUE, TodayCardId.DAY_AYAH),
            OnboardingPreview.of(setOf(Goal.MEMORIZE), 2, 5, 6, true).cards,
        )
    }

    @Test
    fun theTodayTabSwitchChangesTheBarAndTheQuranStrip() {
        for (goals in combinations) {
            val shown = OnboardingPreview.of(goals, 2, 5, 6, todayVisible = true)
            val hidden = OnboardingPreview.of(goals, 2, 5, 6, todayVisible = false)
            assertEquals(3, shown.tabs.order().size)
            assertEquals(2, hidden.tabs.order().size)
            assertTrue(shown.quranStrip.isEmpty(), "with Today there is no strip")
            // Without Today the Quran shows the lesson row, and only for the goal Memorize.
            assertEquals(if (Goal.MEMORIZE in goals) listOf(QuranStripRow.Lesson(minutes = 6, done = false)) else emptyList(), hidden.quranStrip)
        }
    }

    @Test
    fun theOneButtonFollowsTheGoalsInThePriorityMemorizeReadUnderstand() {
        for (goals in combinations) {
            val expected = when {
                Goal.MEMORIZE in goals -> FirstAction.LESSON
                Goal.READ in goals -> FirstAction.READ_FROM_START
                else -> FirstAction.SCROLL
            }
            assertEquals(expected, OnboardingPreview.firstAction(goals, lastRead = null), "$goals")
        }
    }

    @Test
    fun readingContinuesFromTheLastPlaceWhenThereIsOne() {
        assertEquals(FirstAction.CONTINUE_READING, OnboardingPreview.firstAction(setOf(Goal.READ), stoppedAt))
        assertEquals(FirstAction.CONTINUE_READING, OnboardingPreview.firstAction(setOf(Goal.READ, Goal.MEANING), stoppedAt))
        // A lesson and the scroll do not depend on the last place.
        assertEquals(FirstAction.LESSON, OnboardingPreview.firstAction(setOf(Goal.READ, Goal.MEMORIZE), stoppedAt))
        assertEquals(FirstAction.SCROLL, OnboardingPreview.firstAction(setOf(Goal.MEANING), stoppedAt))
    }

    @Test
    fun eachActionLeavesThroughItsExit() {
        assertEquals(OnboardingExit.Lesson, FirstAction.LESSON.exit)
        assertEquals(OnboardingExit.Reader, FirstAction.READ_FROM_START.exit)
        assertEquals(OnboardingExit.Reader, FirstAction.CONTINUE_READING.exit)
        assertEquals(OnboardingExit.Scroll, FirstAction.SCROLL.exit)
    }
}
