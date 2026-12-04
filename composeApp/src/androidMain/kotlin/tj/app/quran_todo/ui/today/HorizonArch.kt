package tj.app.quran_todo.ui.today

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import tj.app.quran_todo.ui.motion.LocalReducedMotion

private const val ArchPath = "M6 78 V34 Q6 12 32 4 Q58 12 58 34 V78 Z"
private const val CrescentPath = "M38 30 a12 12 0 1 1 -12 -14 a9.5 9.5 0 1 0 12 14 Z"

/**
 * The horizon arch of the title (46 x 56 dp, viewBox 0 0 64 78): a window with the sun or the moon of the hour. No stars, ever.
 * Decoration only: it says nothing to a screen reader. The same colours on a light and a dark screen: the arch has its own fill.
 */
@Composable
internal fun HorizonArch(phase: HorizonPhase, modifier: Modifier = Modifier) {
    val reduced = LocalReducedMotion.current
    val arch = remember { PathParser().parsePathString(ArchPath).toPath() }
    val crescent = remember { PathParser().parsePathString(CrescentPath).toPath() }
    Box(modifier.size(46.dp, 56.dp).clearAndSetSemantics { }) {
        Crossfade(targetState = phase, animationSpec = tween(if (reduced) 120 else 600), label = "horizon-arch") { shown ->
            Canvas(Modifier.size(46.dp, 56.dp)) { drawArch(shown, arch, crescent) }
        }
    }
}

private fun DrawScope.drawArch(phase: HorizonPhase, arch: Path, crescent: Path) {
    scale(size.width / 64f, size.height / 78f, pivot = Offset.Zero) {
        val fill: Color
        val ground: Color
        val groundY: Float
        val outline: Color
        var line: Color? = null
        when (phase) {
            HorizonPhase.DAWN -> { fill = Color(0xFFF3E7CA); ground = Color(0xFFE9DCB8); groundY = 58f; outline = Color(0xFFA97B2C); line = outline }
            HorizonPhase.DAY -> { fill = Color(0xFFE6F1EC); ground = Color(0xFFD5EBDF); groundY = 60f; outline = Color(0xFF0E6B52) }
            HorizonPhase.SUNSET -> { fill = Color(0xFFF6DDD3); ground = Color(0xFFEFC9B8); groundY = 60f; outline = Color(0xFFB4573A); line = outline }
            HorizonPhase.NIGHT -> { fill = Color(0xFF16332B); ground = Color(0xFF0F2620); groundY = 62f; outline = Color(0xFF0E6B52) }
        }
        clipPath(arch) {
            drawRect(fill, Offset.Zero, Size(64f, 78f))
            when (phase) {
                HorizonPhase.DAWN -> drawCircle(Color(0xFFD9A441), 13f, Offset(32f, 58f))
                HorizonPhase.DAY -> drawCircle(Color(0xFFD9A441), 11f, Offset(32f, 34f))
                HorizonPhase.SUNSET -> drawCircle(Color(0xFFC9683F), 14f, Offset(32f, 60f))
                HorizonPhase.NIGHT -> drawPath(crescent, Color(0xFFF3E7CA))
            }
            drawRect(ground, Offset(0f, groundY), Size(64f, 78f - groundY))
            line?.let { drawLine(it, Offset(0f, groundY), Offset(64f, groundY), strokeWidth = 1.5f) }
        }
        drawPath(arch, outline, style = Stroke(width = 2f))
    }
}
