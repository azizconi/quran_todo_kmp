package tj.app.quran_todo.ui.reader.components

import tj.app.quran_todo.ui.haptics.LocalHaptics
import tj.app.quran_todo.ui.haptics.HapticKind
import androidx.compose.material3.LocalContentColor
import tj.app.quran_todo.ui.motion.AnimatedGlyph
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import tj.app.quran_todo.ui.theme.QhSpacing
import tj.app.quran_todo.ui.theme.QhTheme

/**
 * UX26-J: the labelled actions under the surah header, the twin of iOS `ReaderActionStrip`: «Слушать» (a pause while the audio of this
 * surah plays), «Проверьте себя», «Страницы». Every app-specific action is an icon with a word, as outlined Material buttons at least 48dp
 * high. The row scrolls sideways at large font scales and scrolls away with the content; the same entries are in the «⋯» menu of the bar.
 * Android has no voice features until the iOS 2.1 results, so there is no «Следить за чтением» here.
 */
@Composable
fun ReaderActionStrip(
    playing: Boolean,
    listenLabel: String,
    pauseLabel: String,
    checkLabel: String,
    pagesLabel: String,
    onListen: () -> Unit,
    onCheck: () -> Unit,
    onPages: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHaptics.current
    Row(
        modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = QhSpacing.screen, vertical = QhSpacing.x1),
        horizontalArrangement = Arrangement.spacedBy(QhSpacing.x2),
    ) {
        StripButton(if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, if (playing) pauseLabel else listenLabel, onClick = {
            haptics.perform(HapticKind.Tick)
            onListen()
        })
        StripButton(Icons.Rounded.Visibility, checkLabel, onCheck)
        StripButton(Icons.Rounded.MenuBook, pagesLabel, onPages)
    }
}

@Composable
private fun StripButton(icon: ImageVector, label: String, onClick: () -> Unit) {
    val colors = QhTheme.colors
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier.heightIn(min = QhSpacing.minTouch),
        border = BorderStroke(1.dp, colors.primary),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.primary),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
    ) {
        AnimatedGlyph(icon, tint = LocalContentColor.current, modifier = Modifier.size(20.dp))
        Text(label, style = QhTheme.type.label, modifier = Modifier.padding(start = QhSpacing.x2), maxLines = 1)
    }
}
