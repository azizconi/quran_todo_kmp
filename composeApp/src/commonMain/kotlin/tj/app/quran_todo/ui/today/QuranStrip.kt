package tj.app.quran_todo.ui.today

import androidx.compose.runtime.Immutable
import tj.app.quran_todo.ui.home.ContinueUi
import tj.app.quran_todo.ui.home.LessonCardState
import tj.app.quran_todo.ui.home.LessonCardUi

/** A row of the strip on top of the Quran tab (plan 3, 2.2). */
sealed interface QuranStripRow {
    /** "Today's lesson · 6 min": opens the lesson; [done] ("all done") opens "Memorize" instead. */
    @Immutable
    data class Lesson(val minutes: Int, val done: Boolean) : QuranStripRow
}

/**
 * What the Quran tab shows above its list while the Today tab is hidden (it replaces the old lesson strip). Stage 3: the «Продолжить» row
 * is gone for good: the place is the line under the two big buttons «Читать» / «Листать», so only the lesson row is left here.
 */
object QuranStrip {
    /**
     * The 0..1 rows: for the goal Memorize, the lesson of the day (not for a missing,
     * paused or finished plan: there is no lesson to start). With [todayVisible] there is no strip: Today shows both.
     */
    fun of(continueItem: ContinueUi?, lessonCard: LessonCardUi?, goals: Set<Goal>, todayVisible: Boolean): List<QuranStripRow> {
        if (todayVisible) return emptyList()
        return buildList {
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
