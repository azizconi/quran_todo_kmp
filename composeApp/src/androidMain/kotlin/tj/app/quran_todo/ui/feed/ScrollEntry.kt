package tj.app.quran_todo.ui.feed

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import tj.app.quran_todo.ui.components.QhButton
import tj.app.quran_todo.ui.components.QhButtonSize
import tj.app.quran_todo.ui.components.QhButtonVariant
import tj.app.quran_todo.ui.i18n.rememberReadingCopy
import tj.app.quran_todo.ui.reading.ReadingPlace
import tj.app.quran_todo.ui.theme.QhSpacing
import tj.app.quran_todo.ui.theme.QhTheme

/**
 * The two big buttons «Читать» and «Листать» of the Quran tab and the line of the one place under them (stage 3). This is the contract stub
 * of package K; package E replaces the body (names of the surahs, the look) and keeps the signature.
 */
@Composable
fun ScrollEntryButtons(place: ReadingPlace?, onRead: () -> Unit, onScroll: () -> Unit, modifier: Modifier = Modifier) {
    val copy = rememberReadingCopy()
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(QhSpacing.x2)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(QhSpacing.x3)) {
            QhButton(text = copy.quranRead, onClick = onRead, size = QhButtonSize.L, modifier = Modifier.weight(1f))
            QhButton(
                text = copy.quranScroll,
                onClick = onScroll,
                variant = QhButtonVariant.Tonal,
                size = QhButtonSize.L,
                modifier = Modifier.weight(1f),
            )
        }
        place?.let { Text(text = "${it.surah} · ${it.ayah}", style = QhTheme.type.callout, color = QhTheme.colors.inkSecondary) }
    }
}
