package tj.app.quran_todo.ui.ayah

import tj.app.quran_todo.common.analytics.tracked
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
    onForget: () -> Unit,
    onCheckFromHere: (() -> Unit)?,
    checkFromHereLabel: String? = null,
    checkFromHereEvent: String? = null,
) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(QhSpacing.x1)) {
        when (ui.learn) {
            LearnState.NOT_IN_PLAN -> {
                SheetRow(Icons.Rounded.School, copy.learnFromSurah, onClick = tracked("ayah_learn_page_learn_from_surah", onLearnFromSurah))
                SheetRow(Icons.Rounded.Check, copy.alreadyKnow, onClick = tracked("ayah_learn_page_mark_known", onMarkKnown))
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
