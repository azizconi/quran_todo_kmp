package tj.app.quran_todo.ui.ayah

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import org.koin.compose.koinInject
import tj.app.quran_todo.common.analytics.tracked
import tj.app.quran_todo.data.translation.CompareRow
import tj.app.quran_todo.ui.translation.FootnoteText
import tj.app.quran_todo.ui.components.QhButton
import tj.app.quran_todo.ui.components.QhButtonSize
import tj.app.quran_todo.ui.components.QhButtonVariant
import tj.app.quran_todo.ui.haptics.HapticKind
import tj.app.quran_todo.ui.i18n.AyahActionsCopy
import tj.app.quran_todo.ui.state.UiPrefs
import tj.app.quran_todo.ui.theme.QhSpacing
import tj.app.quran_todo.ui.theme.QhTheme

/**
 * The page "Compare translations" of the ayah sheet: a card per edition that is readable offline (the one being read first), with
 * its language, title and author, one line about it and the text exactly as stored. "Read with this" switches the reading
 * translation and closes the sheet.
 */
@Composable
internal fun CompareTranslationsPage(
    surah: Int,
    ayah: Int,
    copy: AyahActionsCopy,
    onUsed: () -> Unit,
) {
    val viewModel = viewModel(key = "compare-$surah-$ayah") { CompareTranslationsViewModel(surah, ayah) }
    val ui by viewModel.ui.collectAsStateWithLifecycle()
    val uiPrefs = koinInject<UiPrefs>()
    val size by uiPrefs.translationTextSize.collectAsState()
    val colors = QhTheme.colors
    val bodyStyle = QhTheme.type.body.copy(fontSize = size.sp, lineHeight = (size * 1.5f).sp)

    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(QhSpacing.x3)) {
        if (ui.loaded && ui.rows.isEmpty()) {
            Text(copy.compareEmpty, style = QhTheme.type.body, color = colors.inkSecondary)
        }
        ui.rows.forEach { row ->
            CompareCard(row, copy, bodyStyle) {
                if (viewModel.useEdition(row.key)) onUsed()
            }
        }
    }
}

@Composable
private fun CompareCard(row: CompareRow, copy: AyahActionsCopy, bodyStyle: androidx.compose.ui.text.TextStyle, onUse: () -> Unit) {
    val colors = QhTheme.colors
    Column(
        Modifier
            .fillMaxWidth()
            .clip(QhTheme.shapes.xl)
            .background(colors.surface)
            .semantics { selected = row.current }
            .padding(QhSpacing.x4),
        verticalArrangement = Arrangement.spacedBy(QhSpacing.x2),
    ) {
        Text("${row.languageName} · ${row.title}", style = QhTheme.type.title2, color = colors.ink)
        Text(
            listOf(row.author, row.description).filter { it.isNotBlank() }.joinToString(" · "),
            style = QhTheme.type.callout,
            color = colors.inkSecondary,
        )
        FootnoteText(row.text, footnotes = null, style = bodyStyle, color = colors.ink, modifier = Modifier.padding(vertical = QhSpacing.x1))
        if (row.current) {
            Text(copy.readingNow, style = QhTheme.type.label, color = colors.primary)
        } else {
            QhButton(
                text = copy.readWithThis,
                onClick = tracked("compare_use", onUse),
                variant = QhButtonVariant.Tonal,
                size = QhButtonSize.M,
                haptic = HapticKind.Segment,
            )
        }
    }
}
