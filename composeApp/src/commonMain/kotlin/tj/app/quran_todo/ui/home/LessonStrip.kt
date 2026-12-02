package tj.app.quran_todo.ui.home

import androidx.compose.runtime.Immutable
import tj.app.quran_todo.ui.i18n.HomeCopy
import tj.app.quran_todo.ui.i18n.LessonCardCopy

/**
 * The thin "Today's lesson" row at the top of the Quran tab: one line and one action. The line is "Today's lesson · 3 steps ·
 * ≈15 min", or "Today's lesson · Continue: Recent" once something is done, or "All done for today" ([done]). No scheduler counts,
 * ever. The row has a single action: [done] switches to the Lesson tab, otherwise the lesson cover opens.
 */
@Immutable
data class LessonStripUi(
    val text: String,
    val done: Boolean,
)

object LessonStrip {
    /**
     * The strip for [card], or null when the Lesson tab would show no lesson (no plan, a paused or a finished plan, nothing loaded yet):
     * then the Quran tab has nothing to add.
     */
    fun of(card: LessonCardUi?, copy: HomeCopy, cardCopy: LessonCardCopy? = null): LessonStripUi? {
        card ?: return null
        return when (card.state) {
            LessonCardState.NoPlan, LessonCardState.Paused, LessonCardState.PlanFinished -> null
            LessonCardState.Done -> LessonStripUi(text = copy.lessonStripAllDone, done = true)
            LessonCardState.Continue -> {
                val next = card.lines.firstOrNull { !it.done } ?: card.lines.firstOrNull()
                LessonStripUi(text = next?.let { copy.lessonStripContinue(blockName(it, copy, cardCopy)) } ?: copy.lessonTitle, done = false)
            }
            LessonCardState.Start, LessonCardState.Returning -> {
                val steps = card.lines.size
                val text = if (steps > 0 && card.minutes > 0) copy.lessonStripSteps(steps, card.minutes) else copy.lessonTitle
                LessonStripUi(text = text, done = false)
            }
        }
    }

    /** "Recent" is "Yesterday's" while the passage that is next was learned yesterday (when [cardCopy] is given). */
    private fun blockName(line: LessonLineUi, copy: HomeCopy, cardCopy: LessonCardCopy?): String = when (line.kind) {
        LessonLineKind.New -> copy.lessonBlockNew
        LessonLineKind.Recent -> if (line.yesterday && cardCopy != null) cardCopy.yesterdayTitle else copy.lessonBlockRecent
        LessonLineKind.Old -> copy.lessonBlockOld
    }
}
