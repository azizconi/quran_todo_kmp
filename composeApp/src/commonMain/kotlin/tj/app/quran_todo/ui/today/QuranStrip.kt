package tj.app.quran_todo.ui.today

import androidx.compose.runtime.Immutable
import tj.app.quran_todo.ui.home.ContinueUi
import tj.app.quran_todo.ui.home.LessonCardState
import tj.app.quran_todo.ui.home.LessonCardUi

/** A row of the strip on top of the Quran tab (plan 3, 2.2). */
sealed interface QuranStripRow {
    /** "Continue · Al-Baqarah 2:255": opens the reader where the person stopped. */
    @Immutable
    data class Continue(val item: ContinueUi) : QuranStripRow

    /** "Today's lesson · 6 min": opens the lesson; [done] ("all done") opens "Memorize" instead. */
    @Immutable
    data class Lesson(val minutes: Int, val done: Boolean) : QuranStripRow
}

/** What the Quran tab shows above its list while the Today tab is hidden (it replaces the old lesson strip). */
object QuranStrip {
    /**
     * The 0..2 rows: "Continue" when there is a place to open, and, for the goal Memorize, the lesson of the day (not for a missing,
     * paused or finished plan: there is no lesson to start). With [todayVisible] there is no strip: Today shows both.
     */
    fun of(continueItem: ContinueUi?, lessonCard: LessonCardUi?, goals: Set<Goal>, todayVisible: Boolean): List<QuranStripRow> {
        if (todayVisible) return emptyList()
        return buildList {
            if (continueItem != null && continueItem.canOpen) add(QuranStripRow.Continue(continueItem))
            if (Goal.MEMORIZE in goals && lessonCard != null) {
                when (lessonCard.state) {
                    LessonCardState.Start, LessonCardState.Continue, LessonCardState.Returning ->
                        add(QuranStripRow.Lesson(minutes = lessonCard.minutes, done = false))
                    LessonCardState.Done -> add(QuranStripRow.Lesson(minutes = 0, done = true))
                    LessonCardState.NoPlan, LessonCardState.Paused, LessonCardState.PlanFinished -> Unit
                }
            }
        }
    }
}
