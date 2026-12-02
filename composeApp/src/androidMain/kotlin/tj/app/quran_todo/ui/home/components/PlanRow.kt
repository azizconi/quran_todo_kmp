package tj.app.quran_todo.ui.home.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import tj.app.quran_todo.common.i18n.LocalAppLanguage
import tj.app.quran_todo.ui.home.PlanRowUi
import tj.app.quran_todo.ui.i18n.TabsCopy
import tj.app.quran_todo.ui.i18n.homeCopy
import tj.app.quran_todo.ui.i18n.planCopy
import tj.app.quran_todo.ui.i18n.progressCopy
import tj.app.quran_todo.ui.i18n.rememberTabsCopy

/** The words of the row, one string: "Juz Amma · covered 10 of 564 · finish ~2 March" (UX task U15). Pure of Compose. */
internal fun planRowText(row: PlanRowUi, copy: TabsCopy): String {
    val language = copy.language
    // The end date is in «My plan» (its forecast says it); on the Today list the row stays short.
    return copy.planRow(progressCopy(language).scopeName(row.scope), row.covered, row.total, null)
}

/**
 * "My plan" (UX26-K): always on the Lesson tab. With a plan that runs it says "Juz Amma · covered 10 of 564 · finish ~2 March"; with
 * none ([row] null) it is only the way in. The whole row opens "My plan". Coverage, not memorizing: the word is "covered".
 */
@Composable
internal fun PlanRow(row: PlanRowUi?, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val copy = rememberTabsCopy()
    // The language is read here so a change of it rebuilds the text.
    val language = LocalAppLanguage.current
    val title = remember(language) { homeCopy(language).myPlan }
    val text = remember(row, copy, language) { row?.let { planRowText(it, copy) } }
    LessonLinkRow(icon = Icons.Rounded.Flag, title = title, subtitle = text, onClick = onClick, modifier = modifier)
}
