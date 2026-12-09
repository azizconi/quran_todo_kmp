package tj.app.quran_todo.ui.ayah

import tj.app.quran_todo.common.analytics.tracked
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.rounded.RadioButtonChecked
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.Icon
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import tj.app.quran_todo.ui.components.QhButton
import tj.app.quran_todo.ui.i18n.rememberKnownCopy
import tj.app.quran_todo.ui.motion.pressable
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import tj.app.quran_todo.ui.i18n.ReadingCopy
import tj.app.quran_todo.ui.theme.QhSpacing
import tj.app.quran_todo.ui.theme.QhTheme

/**
 * The page «Учить этот аят» of the ayah sheet. The plan holds surahs, not single ayahs, so for an ayah that is not in it the two
 * choices are «Учить с этой суры» and «Я уже знаю этот аят»; for an ayah that is in it, its state, «Проверить себя отсюда» (where the
 * host has the recall) and «Убрать из выученных».
 */
@Composable
internal fun AyahLearnPage(
    ui: AyahSheetUi,
    copy: ReadingCopy,
    onLearnFromSurah: () -> Unit,
    onMarkKnown: () -> Unit,
    onMarkKnownUpTo: () -> Unit,
    surah: Int,
    ayah: Int,
    onForget: () -> Unit,
    onCheckFromHere: (() -> Unit)?,
    checkFromHereLabel: String? = null,
    checkFromHereEvent: String? = null,
) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(QhSpacing.x1)) {
        when (ui.learn) {
            LearnState.NOT_IN_PLAN -> {
                SheetRow(Icons.Rounded.School, copy.learnFromSurah, onClick = tracked("ayah_learn_page_learn_from_surah", onLearnFromSurah))
                KnownChoices(ui, surah, ayah, copy, onMarkKnown, onMarkKnownUpTo)
            }
            LearnState.LEARNING, LearnState.LEARNED -> {
                ui.stateLine?.let { line ->
                    Text(
                        text = line,
                        style = QhTheme.type.callout,
                        color = if (ui.stateDue) QhTheme.colors.due else QhTheme.colors.inkSecondary,
                    )
                }
                if (onCheckFromHere != null) SheetRow(Icons.Rounded.Visibility, checkFromHereLabel ?: copy.checkFromHere, onClick = tracked(checkFromHereEvent ?: "ayah_learn_page_check_from_here", onCheckFromHere))
                SheetRow(Icons.Rounded.Delete, copy.removeLearned, onClick = tracked("ayah_learn_page_forget", onForget))
            }
        }
    }
}

/**
 * «Знаю наизусть»: «Только этот аят» / «С начала суры до 2:141» and one button. The second choice is hidden for the first ayah and when
 * nothing before it is new; then the old row «Я уже знаю этот аят» marks the one ayah at once.
 */
@Composable
private fun KnownChoices(
    ui: AyahSheetUi,
    surah: Int,
    ayah: Int,
    copy: ReadingCopy,
    onMarkKnown: () -> Unit,
    onMarkKnownUpTo: () -> Unit,
) {
    val known = rememberKnownCopy()
    val colors = QhTheme.colors
    if (ayah <= 1 || ui.knownUpToNewAyahs <= 0) {
        SheetRow(Icons.Rounded.Check, copy.alreadyKnow, onClick = tracked("ayah_learn_page_mark_known", onMarkKnown))
        return
    }
    var upTo by remember { mutableStateOf(false) }
    Spacer(Modifier.height(QhSpacing.x2))
    Text(known.knownTitle, style = QhTheme.type.title2, color = colors.ink)
    KnownChoiceRow(known.onlyThisAyah, null, selected = !upTo, onClick = tracked("ayah_known_choice_ayah") { upTo = false })
    KnownChoiceRow(
        title = known.fromSurahStartTo("$surah:$ayah"),
        detail = known.upToAyahCount(ui.knownUpToNewAyahs),
        selected = upTo,
        onClick = tracked("ayah_known_choice_up_to") { upTo = true },
    )
    Spacer(Modifier.height(QhSpacing.x2))
    QhButton(
        text = known.markButton,
        onClick = tracked("ayah_known_mark") { if (upTo) onMarkKnownUpTo() else onMarkKnown() },
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun KnownChoiceRow(title: String, detail: String?, selected: Boolean, onClick: () -> Unit) {
    val colors = QhTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .pressable(onClick = onClick, shape = QhTheme.shapes.md, role = Role.RadioButton)
            .semantics { this.selected = selected }
            .padding(vertical = QhSpacing.x2),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(QhSpacing.x3),
    ) {
        Icon(
            if (selected) Icons.Rounded.RadioButtonChecked else Icons.Rounded.RadioButtonUnchecked,
            contentDescription = null,
            tint = if (selected) colors.primary else colors.inkSecondary,
            modifier = Modifier.padding(horizontal = QhSpacing.x1),
        )
        Column(Modifier.weight(1f)) {
            Text(title, style = QhTheme.type.body, color = colors.ink)
            if (detail != null) Text(detail, style = QhTheme.type.callout, color = colors.inkSecondary)
        }
    }
}
