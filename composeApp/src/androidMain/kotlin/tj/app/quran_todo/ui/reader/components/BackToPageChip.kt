package tj.app.quran_todo.ui.reader.components

import tj.app.quran_todo.common.analytics.tracked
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
import tj.app.quran_todo.ui.motion.LocalReducedMotion
import tj.app.quran_todo.ui.motion.QhMotion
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
    val reduced = LocalReducedMotion.current
    AnimatedVisibility(
        visible = jump != null,
        modifier = modifier,
        // A snappy spring (the app's chip motion), not a stiff tween; under reduced motion it only fades.
        enter = fadeIn(QhMotion.snappy()) + slideInVertically(QhMotion.snappy()) { if (reduced) 0 else it / 2 },
        exit = fadeOut(tween(120)) + slideOutVertically(tween(160)) { it / 2 },
    ) {
        val current = shown
        if (current != null) {
            FloatingPill(label = label(current.page), onClick = tracked("back_to_page_chip_back") { onBack(current) }) {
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
