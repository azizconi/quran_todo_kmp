package tj.app.quran_todo.ui.known

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.koinInject
import tj.app.quran_todo.ui.adaptive.AdaptiveWidths
import tj.app.quran_todo.ui.adaptive.readableWidth
import tj.app.quran_todo.ui.components.QhUndoHost
import tj.app.quran_todo.ui.haptics.HapticKind
import tj.app.quran_todo.ui.haptics.LocalHaptics
import tj.app.quran_todo.ui.i18n.rememberKnownCopy
import tj.app.quran_todo.ui.navigation.LocalBottomChrome
import tj.app.quran_todo.ui.theme.QhSpacing
import tj.app.quran_todo.ui.undo.UndoState
import tj.app.quran_todo.ui.undo.rememberScreenReaderOn

/**
 * The bar «Отмечено: N аятов · Отменить» of the bulk «Знаю наизусть» (ayah, surah and juz sheets), bound to [KnownController.bar]. It lives
 * once at the root of the app, so it stays after the sheet that marked has gone; one bar for whichever screen the mark came from.
 * A success tick is felt when a mark lands. With TalkBack the bar stays until the next action ([KnownController.setScreenReaderOn]).
 */
@Composable
fun KnownUndoBar(modifier: Modifier = Modifier, controller: KnownController = koinInject()) {
    val state by controller.bar.collectAsStateWithLifecycle()
    val copy = rememberKnownCopy()
    val haptics = LocalHaptics.current
    val screenReader = rememberScreenReaderOn()
    LaunchedEffect(screenReader) { controller.setScreenReaderOn(screenReader) }
    val item = (state as? UndoState.Pending<KnownBar>)?.item
    LaunchedEffect(item) { if (item != null) haptics.perform(HapticKind.Success) }
    val barHeight = LocalBottomChrome.current.height
    QhUndoHost(
        state = state,
        message = { bar -> copy.marked(bar.ayahs) },
        undoLabel = copy.undo,
        onUndo = controller::undo,
        modifier = modifier
            .readableWidth(AdaptiveWidths.sheet)
            .then(if (barHeight > 0.dp) Modifier.padding(bottom = barHeight) else Modifier.windowInsetsPadding(WindowInsets.navigationBars))
            .padding(bottom = QhSpacing.x4),
    )
}
