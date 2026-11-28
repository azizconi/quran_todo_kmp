package tj.app.quran_todo.ui.today

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import tj.app.quran_todo.ui.i18n.TodayCopy
import tj.app.quran_todo.ui.motion.LocalReducedMotion
import tj.app.quran_todo.ui.motion.QhMotion
import tj.app.quran_todo.ui.motion.orSnap
import tj.app.quran_todo.ui.theme.QhTheme

/**
 * The horizon band under the title (motion 12): a calm gradient that follows the time of day (dawn, day, sunset, night). The colors
 * change with `animateColorAsState`; the gradient drifts very slowly. Under reduced motion it is static (colors snap, no drift). The
 * caller does not draw it at accessibility text sizes.
 */
@Composable
internal fun HorizonBand(phase: HorizonPhase, copy: TodayCopy, modifier: Modifier = Modifier) {
    val colors = QhTheme.colors
    val (from, to) = when (phase) {
        HorizonPhase.DAWN -> colors.goldContainer to colors.primaryContainer
        HorizonPhase.DAY -> colors.primaryContainer to colors.surface
        HorizonPhase.SUNSET -> colors.goldContainer to colors.dueContainer
        HorizonPhase.NIGHT -> colors.surfaceStrong to colors.primaryContainer
    }
    val start by animateColorAsState(from, QhMotion.gentle<Color>().orSnap(), label = "horizon-from")
    val end by animateColorAsState(to, QhMotion.gentle<Color>().orSnap(), label = "horizon-to")
    val reduced = LocalReducedMotion.current
    val drift = if (reduced) {
        0f
    } else {
        val transition = rememberInfiniteTransition(label = "horizon-drift")
        val value by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(40_000, easing = LinearEasing), RepeatMode.Reverse),
            label = "horizon-drift-value",
        )
        value
    }
    Box(
        modifier
            .fillMaxWidth()
            .height(12.dp)
            .clip(QhTheme.shapes.full)
            .semantics { contentDescription = copy.horizonDescription(phase) },
    ) {
        Canvas(Modifier.matchParentSize()) {
            val shift = size.width * 0.4f * drift
            drawRect(
                Brush.linearGradient(
                    colors = listOf(start, end, start),
                    start = Offset(-shift, 0f),
                    end = Offset(size.width * 1.4f - shift, size.height),
                ),
            )
        }
    }
}
