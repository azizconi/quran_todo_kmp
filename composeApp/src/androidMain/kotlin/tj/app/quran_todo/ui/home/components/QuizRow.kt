package tj.app.quran_todo.ui.home.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import tj.app.quran_todo.hifz.quiz.QuizBuilder
import tj.app.quran_todo.ui.i18n.rememberQuizCopy

/**
 * "Check · 5 questions on what you know" (task F2b): the row under "My plan" that opens the quiz. A separate calm row, not part of the
 * lesson: checking yourself is a help, it counts for nothing in the lesson, the circle or the days in a row, and it stays available
 * while the plan is paused.
 */
@Composable
internal fun QuizRow(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val copy = rememberQuizCopy()
    LessonLinkRow(
        icon = Icons.Rounded.Quiz,
        title = copy.title,
        subtitle = copy.entrySubtitle(QuizBuilder.DEFAULT_COUNT),
        onClick = onClick,
        modifier = modifier,
    )
}
