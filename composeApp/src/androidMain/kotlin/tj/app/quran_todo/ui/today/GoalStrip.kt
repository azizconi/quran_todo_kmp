package tj.app.quran_todo.ui.today

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.School
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import tj.app.quran_todo.ui.components.QhCard
import tj.app.quran_todo.ui.haptics.HapticKind
import tj.app.quran_todo.ui.haptics.LocalHaptics
import tj.app.quran_todo.ui.i18n.TodayCopy
import tj.app.quran_todo.ui.motion.LocalReducedMotion
import tj.app.quran_todo.ui.motion.QhMotion
import tj.app.quran_todo.ui.motion.orSnap
import tj.app.quran_todo.ui.theme.QhSpacing
import tj.app.quran_todo.ui.theme.QhTheme

/** The size of one ring and of its stroke. */
private val RingSize = 56.dp
private val RingStroke = 6.dp

/**
 * The goal strip (motions 4 and 5): one ring per enabled goal in the order Memorize, Read, Meaning. A ring fills on a spring, the
 * number in it rolls, and a ring that completes plays the segment tick. When every ring is done the rings shrink into a gold line with
 * [TodayCopy.allDoneLine]; the success haptic plays once a day ([celebrated] / [onCelebrated]). A tap opens "My goals".
 *
 * At accessibility text sizes (font scale 1.5 and up) the rings stack as rows so nothing is cut.
 */
@Composable
internal fun GoalStrip(
    strip: GoalStripUi,
    copy: TodayCopy,
    celebrated: Boolean,
    onCelebrated: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    if (strip.rings.isEmpty()) return
    val colors = QhTheme.colors
    val haptics = LocalHaptics.current
    val reduced = LocalReducedMotion.current
    val stacked = LocalDensity.current.fontScale >= 1.5f

    LaunchedEffect(strip.allDone, celebrated) {
        if (strip.allDone && !celebrated) {
            haptics.perform(HapticKind.Success)
            onCelebrated()
        }
    }

    QhCard(
        modifier = modifier.fillMaxWidth(),
        onClick = if (enabled) onClick else null,
        contentPadding = androidx.compose.foundation.layout.PaddingValues(QhSpacing.card),
    ) {
        if (strip.welcomeBack) {
            Text(copy.welcomeBack, style = QhTheme.type.title2, color = colors.ink)
            Text(copy.welcomeBackBody, style = QhTheme.type.callout, color = colors.inkSecondary)
            Spacer(Modifier.height(QhSpacing.x3))
        }
        val transition = updateTransition(strip.allDone, label = "goals-all-done")
        transition.AnimatedContent(
            transitionSpec = {
                if (reduced) {
                    fadeIn(tween(150)) togetherWith fadeOut(tween(150))
                } else {
                    (fadeIn(tween(260, delayMillis = 180)) + scaleIn(tween(260, delayMillis = 180), initialScale = 0.92f)) togetherWith
                        (fadeOut(tween(160)) + scaleOut(tween(220), targetScale = 0.6f))
                }
            },
            contentAlignment = Alignment.Center,
        ) { done ->
            if (done) {
                AllDoneLine(copy)
            } else if (stacked) {
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(QhSpacing.x3)) {
                    strip.rings.forEach { ring -> Ring(ring, copy, stacked = true, suppressTick = false) }
                }
            } else {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.Top) {
                    strip.rings.forEach { ring ->
                        Box(Modifier.weight(1f), contentAlignment = Alignment.TopCenter) { Ring(ring, copy, stacked = false, suppressTick = false) }
                    }
                }
            }
        }
    }
}

@Composable
private fun AllDoneLine(copy: TodayCopy) {
    val colors = QhTheme.colors
    Column(
        Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) { contentDescription = copy.allDoneLine },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier
                .fillMaxWidth(0.5f)
                .height(6.dp)
                .background(colors.gold, QhTheme.shapes.full),
        )
        Spacer(Modifier.height(QhSpacing.x3))
        Text(
            text = copy.allDoneLine,
            style = QhTheme.type.title2,
            color = colors.ink,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun Ring(ring: GoalRingUi, copy: TodayCopy, stacked: Boolean, suppressTick: Boolean) {
    val colors = QhTheme.colors
    val haptics = LocalHaptics.current
    val target = when (ring.state) {
        RingState.DONE, RingState.PLAN_FINISHED -> 1f
        RingState.NO_PLAN -> 0f
        else -> ring.fraction.coerceIn(0f, 1f)
    }
    val fraction by animateFloatAsState(target, QhMotion.gentle<Float>().orSnap(), label = "ring-fraction")

    // The segment tick when this ring completes while it is on the screen.
    var wasSatisfied by remember { mutableStateOf(ring.satisfied) }
    LaunchedEffect(ring.satisfied) {
        if (ring.satisfied && !wasSatisfied && !suppressTick) haptics.perform(HapticKind.Segment)
        wasSatisfied = ring.satisfied
    }

    val done = ring.state == RingState.DONE || ring.state == RingState.PLAN_FINISHED
    val accent = if (done) colors.learned else colors.primary
    val dim = ring.state == RingState.PAUSED || ring.state == RingState.NO_PLAN
    val disc: @Composable () -> Unit = {
        Box(Modifier.size(RingSize), contentAlignment = Alignment.Center) {
            val track = colors.hairline
            val alpha = if (dim) 0.45f else 1f
            Canvas(Modifier.matchParentSize()) {
                val stroke = RingStroke.toPx()
                val inset = stroke / 2f
                val arc = Size(size.width - stroke, size.height - stroke)
                drawArc(track, 0f, 360f, false, Offset(inset, inset), arc, style = Stroke(stroke))
                if (fraction > 0f) {
                    drawArc(
                        accent.copy(alpha = alpha),
                        -90f,
                        360f * fraction,
                        false,
                        Offset(inset, inset),
                        arc,
                        style = Stroke(stroke, cap = StrokeCap.Round),
                    )
                }
            }
            when (ring.state) {
                RingState.DONE, RingState.PLAN_FINISHED ->
                    Icon(Icons.Rounded.Check, contentDescription = null, tint = colors.learned, modifier = Modifier.size(24.dp))
                RingState.NO_PLAN ->
                    Icon(Icons.Rounded.Add, contentDescription = null, tint = colors.inkTertiary, modifier = Modifier.size(24.dp))
                RingState.PAUSED ->
                    Icon(Icons.Rounded.Pause, contentDescription = null, tint = colors.inkTertiary, modifier = Modifier.size(24.dp))
                RingState.ACTIVE ->
                    Icon(goalIcon(ring.goal), contentDescription = null, tint = colors.ink, modifier = Modifier.size(24.dp))
            }
        }
    }
    val labels: @Composable (Modifier, TextAlign) -> Unit = { modifier, align ->
        Column(modifier) {
            Text(copy.ringValue(ring), style = QhTheme.type.label, color = colors.ink, textAlign = align)
            Text(copy.ringName(ring.goal), style = QhTheme.type.callout, color = colors.inkSecondary, textAlign = align)
        }
    }
    val semantic = Modifier.clearAndSetSemantics { contentDescription = copy.ringDescription(ring) }
    if (stacked) {
        Row(
            Modifier.fillMaxWidth().then(semantic),
            horizontalArrangement = Arrangement.spacedBy(QhSpacing.x4),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            disc()
            labels(Modifier.weight(1f), TextAlign.Start)
        }
    } else {
        Column(semantic, horizontalAlignment = Alignment.CenterHorizontally) {
            disc()
            Spacer(Modifier.height(QhSpacing.x2))
            labels(Modifier, TextAlign.Center)
        }
    }
}

private fun goalIcon(goal: Goal): ImageVector = when (goal) {
    Goal.MEMORIZE -> Icons.Rounded.School
    Goal.READ -> Icons.Rounded.MenuBook
    Goal.MEANING -> Icons.Rounded.Lightbulb
}
