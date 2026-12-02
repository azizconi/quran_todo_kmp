package tj.app.quran_todo.ui.lesson

import tj.app.quran_todo.common.analytics.tracked
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import tj.app.quran_todo.ui.components.QhButton
import tj.app.quran_todo.ui.components.QhSheet
import tj.app.quran_todo.ui.features.FeatureId
import tj.app.quran_todo.ui.i18n.rememberFeaturesCopy
import tj.app.quran_todo.ui.theme.QhSpacing
import tj.app.quran_todo.ui.theme.QhTheme

/**
 * "How the lesson works" (UX26-K): the one-sheet explanation of the lesson (the LESSON texts of `FeaturesCopy`: the title, what it is in
 * one line, three steps). It opens on request only, from the Lesson tab and from the "⋯" menu of the lesson; the lesson itself is its own
 * tutorial (the step row, the plain hints and the labelled buttons), so nothing shows it by itself.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LessonIntroSheet(onDismiss: () -> Unit) {
    val colors = QhTheme.colors
    val copy = rememberFeaturesCopy()
    val text = copy.text(FeatureId.LESSON)
    val teacherNote = tj.app.quran_todo.ui.i18n.lessonCardCopy(tj.app.quran_todo.common.i18n.LocalAppLanguage.current).teacherNote
    QhSheet(onDismiss = onDismiss) {
        Column(
            Modifier.verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(QhSpacing.x3),
        ) {
            Text(
                text = text.title,
                style = QhTheme.type.title1,
                color = colors.ink,
                modifier = Modifier.semantics { heading() },
            )
            Text(text = text.oneLine, style = QhTheme.type.body, color = colors.inkSecondary)
            text.steps.forEachIndexed { index, step ->
                Row(horizontalArrangement = Arrangement.spacedBy(QhSpacing.x3), verticalAlignment = Alignment.Top) {
                    Box(
                        Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(colors.primaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(text = "${index + 1}", style = QhTheme.type.label, color = colors.primary)
                    }
                    Text(text = step, style = QhTheme.type.body, color = colors.ink, modifier = Modifier.weight(1f))
                }
            }
            // The app does not replace a teacher: said once, where the method is explained.
            Text(text = teacherNote, style = QhTheme.type.callout, color = colors.inkSecondary)
            QhButton(text = copy.gotIt, onClick = tracked("lesson_intro_sheet_dismiss", onDismiss), modifier = Modifier.fillMaxWidth())
        }
    }
}
