package tj.app.quran_todo.ui.motion

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

/** Scale a glyph starts from (and shrinks to) while it fades in (out) in [playPauseTransition]. */
private const val GlyphScale = 0.8f

/**
 * The swap of two glyphs of a play/pause (or similar) button: the new one fades in while growing from 0.8 to 1, the old one fades out
 * and shrinks. Instant (no animation) under reduced motion. Motion #19 of docs/redesign/PERSONAL_APP_PLAN_3.md.
 */
fun playPauseTransition(reduced: Boolean): ContentTransform =
    if (reduced) {
        EnterTransition.None togetherWith ExitTransition.None
    } else {
        (fadeIn(QhMotion.snappy()) + scaleIn(QhMotion.snappy(), initialScale = GlyphScale)) togetherWith
            (fadeOut(tween(QhMotion.Instant)) + scaleOut(tween(QhMotion.Instant), targetScale = GlyphScale))
    }

/** A play/pause glyph that flows into the other one ([playPauseTransition]). */
@Composable
fun AnimatedPlayPauseIcon(
    playing: Boolean,
    tint: Color,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
) {
    val reduced = LocalReducedMotion.current
    AnimatedContent(
        targetState = playing,
        transitionSpec = { playPauseTransition(reduced) },
        label = "play-pause-icon",
    ) { isPlaying ->
        Icon(
            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
            contentDescription = contentDescription,
            tint = tint,
            modifier = modifier,
        )
    }
}

/** The same swap for any [icon] that changes with state (the icon of a button that turns play into pause). */
@Composable
fun AnimatedGlyph(icon: ImageVector, tint: Color, modifier: Modifier = Modifier) {
    val reduced = LocalReducedMotion.current
    AnimatedContent(
        targetState = icon,
        transitionSpec = { playPauseTransition(reduced) },
        label = "glyph",
    ) { target ->
        Icon(imageVector = target, contentDescription = null, tint = tint, modifier = modifier)
    }
}
