package tj.app.quran_todo.ui.reader.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import tj.app.quran_todo.ui.reader.JumpBack
import tj.app.quran_todo.ui.reader.SurahScrubber
import tj.app.quran_todo.ui.theme.QhTheme

/**
 * The chip «Назад к стр. N» after a jump of the scrubber: a tap takes the person back to where they were, and it goes away by itself
 * after [SurahScrubber.CHIP_SECONDS] seconds. [jump] null hides it.
 */
@Composable
fun BackToPageChip(
    jump: JumpBack?,
    label: (Int) -> String,
    onBack: (JumpBack) -> Unit,
    onExpire: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LaunchedEffect(jump) {
        if (jump != null) {
            delay(SurahScrubber.CHIP_SECONDS * 1_000L)
            onExpire()
        }
    }
    // The last text stays while the chip leaves, so it does not blank out.
    var shown by remember { mutableStateOf<JumpBack?>(null) }
    if (jump != null) shown = jump
    AnimatedVisibility(
        visible = jump != null,
        modifier = modifier,
        enter = fadeIn(tween(160)) + slideInVertically(tween(220)) { it / 2 },
        exit = fadeOut(tween(120)) + slideOutVertically(tween(160)) { it / 2 },
    ) {
        val current = shown
        if (current != null) {
            FloatingPill(label = label(current.page), onClick = { onBack(current) }) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Undo,
                    contentDescription = null,
                    tint = QhTheme.colors.primary,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}
