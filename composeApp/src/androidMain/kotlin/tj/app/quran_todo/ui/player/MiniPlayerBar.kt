package tj.app.quran_todo.ui.player

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.max
import kotlinx.coroutines.flow.collectLatest
import tj.app.quran_todo.ui.components.DotSpinner
import tj.app.quran_todo.ui.haptics.HapticKind
import tj.app.quran_todo.ui.home.MiniPlayerUi
import tj.app.quran_todo.ui.i18n.HomeCopy
import tj.app.quran_todo.ui.motion.LocalReducedMotion
import tj.app.quran_todo.ui.motion.playPauseTransition
import tj.app.quran_todo.ui.motion.pressable
import tj.app.quran_todo.ui.theme.QhSpacing
import tj.app.quran_todo.ui.theme.QhTheme

/** Height of the bar: 64dp, taller when the system font is large so two lines of text fit. */
internal fun playerBarHeight(fontScale: Float): Dp = max(64f, 40f * fontScale + 16f).dp

private enum class BarGlyph { Preparing, Error, Playing, Paused }

/**
 * The mini player (the collapsed player sheet): play / pause in a ring that fills as the ayah plays, the surah with the number of the ayah
 * that sounds (it rolls when the ayah changes) and the next ayah. A tap on the text part opens the sheet through [onOpen]; the cross stops
 * the sound. [progress] is read only inside the ring, so the five updates a second recompose nothing else.
 */
@Composable
internal fun MiniPlayerBar(
    player: MiniPlayerUi,
    progress: State<Float>,
    copy: HomeCopy,
    nextLabel: String,
    onOpen: () -> Unit,
    onToggle: () -> Unit,
    onNext: () -> Unit,
    onStop: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = QhTheme.colors
    val type = QhTheme.type
    val reduced = LocalReducedMotion.current
    val height = playerBarHeight(LocalDensity.current.fontScale)
    Row(
        modifier
            .height(height)
            .padding(start = QhSpacing.x2, end = QhSpacing.x1),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BarPlayButton(player = player, progress = progress, copy = copy, onToggle = onToggle)
        Column(
            Modifier
                .weight(1f)
                .height(height)
                .pressable(onClick = onOpen, scale = 0.99f, onClickLabel = copy.openPlayer, haptic = null)
                .padding(horizontal = QhSpacing.x3),
            verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
        ) {
            Text(
                text = player.name,
                style = type.title2.copy(fontSize = 15.sp, lineHeight = 20.sp),
                color = colors.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (player.hasError) {
                Text(text = copy.audioError, style = type.callout, color = colors.danger, maxLines = 1, overflow = TextOverflow.Ellipsis)
            } else {
                // The live ayah number: the line rolls up when the next ayah comes, in the order of reading.
                AnimatedContent(
                    targetState = player.ayah,
                    transitionSpec = {
                        if (reduced) {
                            fadeIn(tween(150)) togetherWith fadeOut(tween(150))
                        } else {
                            val up = targetState >= initialState
                            (slideInVertically(tween(220)) { if (up) it else -it } + fadeIn(tween(220))) togetherWith
                                (slideOutVertically(tween(220)) { if (up) -it else it } + fadeOut(tween(160))) using
                                SizeTransform(clip = true)
                        }
                    },
                    label = "mini-ayah",
                ) { ayah ->
                    Text(
                        text = copy.playerSub(ayah, player.speed),
                        style = type.callout,
                        color = colors.inkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    )
                }
            }
        }
        BarIconButton(Icons.Rounded.FastForward, nextLabel, onNext)
        BarIconButton(Icons.Rounded.Close, copy.stop, onStop)
    }
}

@Composable
private fun BarIconButton(icon: ImageVector, label: String, onClick: () -> Unit) {
    Box(
        Modifier
            .size(QhSpacing.minTouch)
            .pressable(onClick = onClick, shape = CircleShape, onClickLabel = label)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = QhTheme.colors.inkSecondary, modifier = Modifier.size(QhSpacing.iconInline))
    }
}

/** Play / pause in a 34dp disc inside a ring that fills as the ayah plays; the glyph flows from one to the other (№19). */
@Composable
private fun BarPlayButton(
    player: MiniPlayerUi,
    progress: State<Float>,
    copy: HomeCopy,
    onToggle: () -> Unit,
) {
    val colors = QhTheme.colors
    val reduced = LocalReducedMotion.current
    val glyph = when {
        player.hasError -> BarGlyph.Error
        player.isPreparing -> BarGlyph.Preparing
        player.isPlaying -> BarGlyph.Playing
        else -> BarGlyph.Paused
    }
    val label = if (player.isPlaying) copy.pause else copy.play

    // The ring follows the ayah smoothly between the position updates and jumps back at once.
    val smooth = remember { Animatable(progress.value) }
    LaunchedEffect(reduced) {
        snapshotFlow { progress.value }.collectLatest { target ->
            if (reduced || target < smooth.value) smooth.snapTo(target) else smooth.animateTo(target, tween(220, easing = LinearEasing))
        }
    }
    val track = colors.hairline
    val arc = colors.primary

    Box(
        Modifier
            .size(QhSpacing.minTouch)
            .pressable(onClick = onToggle, haptic = HapticKind.Tick, shape = CircleShape, onClickLabel = label)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = 3.dp.toPx()
            val diameter = size.minDimension - stroke
            val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f)
            drawArc(track, 0f, 360f, false, topLeft, Size(diameter, diameter), style = Stroke(stroke))
            val sweep = 360f * smooth.value
            if (sweep > 0f) drawArc(arc, -90f, sweep, false, topLeft, Size(diameter, diameter), style = Stroke(stroke, cap = StrokeCap.Round))
        }
        Box(
            Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(colors.primary),
            contentAlignment = Alignment.Center,
        ) {
            AnimatedContent(targetState = glyph, transitionSpec = { playPauseTransition(reduced) }, label = "bar-play-glyph") { target ->
                when (target) {
                    BarGlyph.Preparing -> DotSpinner(colors.onPrimary)
                    BarGlyph.Error -> BarGlyphIcon(Icons.Rounded.Refresh)
                    BarGlyph.Playing -> BarGlyphIcon(Icons.Rounded.Pause)
                    BarGlyph.Paused -> BarGlyphIcon(Icons.Rounded.PlayArrow)
                }
            }
        }
    }
}

@Composable
private fun BarGlyphIcon(icon: ImageVector) {
    Icon(icon, contentDescription = null, tint = QhTheme.colors.onPrimary, modifier = Modifier.size(22.dp))
}
