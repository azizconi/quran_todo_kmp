package tj.app.quran_todo.ui.player

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.viewmodel.koinViewModel
import tj.app.quran_todo.ui.components.QhButton
import tj.app.quran_todo.ui.components.QhButtonSize
import tj.app.quran_todo.ui.components.QhButtonVariant
import tj.app.quran_todo.ui.i18n.rememberReadingCopy
import tj.app.quran_todo.ui.navigation.Dest
import tj.app.quran_todo.ui.theme.QhSpacing

/**
 * «Слушать с аята N» of the reader and the pages (stage 3). This is the contract stub of package K: a button that starts the sound from the
 * ayah on the reading line, and while the sound is on a plain row with play/pause and «open in the reader». Package P replaces the body with
 * the mini player that opens into the sheet of the player; the signature stays.
 */
@Composable
fun ListenDock(
    surah: Int,
    currentAyah: Int,
    onOpenReader: (Dest.Reader) -> Unit,
    modifier: Modifier = Modifier,
    bottomInset: Dp = 0.dp,
) {
    val viewModel = koinViewModel<PlayerViewModel>()
    val mini by viewModel.mini.collectAsStateWithLifecycle()
    val copy = rememberReadingCopy()
    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = QhSpacing.x4).padding(bottom = bottomInset),
        horizontalArrangement = Arrangement.spacedBy(QhSpacing.x2),
    ) {
        val playing = mini
        if (playing == null) {
            QhButton(text = copy.listenFrom(currentAyah), onClick = { viewModel.listenFrom(surah, currentAyah) }, size = QhButtonSize.M)
        } else {
            QhButton(text = "${playing.name} · ${playing.ayah}", onClick = viewModel::toggle, size = QhButtonSize.M)
            QhButton(
                text = copy.openInReader,
                onClick = { viewModel.readerRoute()?.let(onOpenReader) },
                variant = QhButtonVariant.Tonal,
                size = QhButtonSize.M,
            )
        }
    }
}
