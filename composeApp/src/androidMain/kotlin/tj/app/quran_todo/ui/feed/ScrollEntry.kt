package tj.app.quran_todo.ui.feed

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import tj.app.quran_todo.ui.components.QhButton
import tj.app.quran_todo.ui.components.QhButtonSize
import tj.app.quran_todo.ui.components.QhButtonVariant
import tj.app.quran_todo.ui.i18n.rememberReadingCopy
import tj.app.quran_todo.ui.reading.ReadingPlace
import tj.app.quran_todo.ui.theme.QhSpacing
import tj.app.quran_todo.ui.theme.QhTheme

/**
 * The two big buttons «Читать» and «Листать» of the Quran tab and, under them, one line with the shared place («Аль-Бакара · 255»), stage 3.
 * It replaces the old card of the feed and the «Continue» row. «Читать» is the tab's one primary action; both start from the same place,
 * so the line answers «where». [placeName] is the surah name in the language of the app; with no place saved the line is absent.
 */
@Composable
fun ScrollEntryButtons(
    place: ReadingPlace?,
    onRead: () -> Unit,
    onScroll: () -> Unit,
    modifier: Modifier = Modifier,
    placeName: String? = null,
) {
    val copy = rememberReadingCopy()
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(QhSpacing.x2)) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(QhSpacing.x3),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            QhButton(text = copy.quranRead, onClick = onRead, size = QhButtonSize.L, modifier = Modifier.weight(1f))
            QhButton(
                text = copy.quranScroll,
                onClick = onScroll,
                variant = QhButtonVariant.Tonal,
                size = QhButtonSize.L,
                modifier = Modifier.weight(1f),
            )
        }
        place?.let {
            val line = copy.quranContinue(placeName ?: "№ ${it.surah}", it.ayah)
            Text(
                text = line,
                style = QhTheme.type.callout,
                color = QhTheme.colors.inkSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().semantics { contentDescription = line },
            )
        }
    }
}
