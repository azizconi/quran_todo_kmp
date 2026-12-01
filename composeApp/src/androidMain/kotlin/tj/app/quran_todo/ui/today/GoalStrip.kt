package tj.app.quran_todo.ui.today

import tj.app.quran_todo.common.analytics.tracked
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.Pause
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import tj.app.quran_todo.ui.haptics.HapticKind
import tj.app.quran_todo.ui.haptics.LocalHaptics
import tj.app.quran_todo.ui.i18n.TodayCopy
import tj.app.quran_todo.ui.motion.LocalReducedMotion
import tj.app.quran_todo.ui.theme.QhSpacing
import tj.app.quran_todo.ui.theme.QhTheme

/** The size of one ring and of its stroke (mockup: 56 with a stroke of 6). */
private val RingSize = 56.dp
private val RingStroke = 6.dp

/** The colour of the ring of each goal (mockup): green for reading, blue for the meaning, gold for the lesson. */
@Composable
internal fun goalRingColor(goal: Goal): Color {
    val colors = QhTheme.colors
    val dark = colors.isDark
    return when (goal) {
        Goal.READ -> colors.primary
        Goal.MEANING -> if (dark) Color(0xFF7FB3C9) else Color(0xFF3F7F9A)
        Goal.MEMORIZE -> if (dark) colors.gold else Color(0xFFA97B2C)
    }
}

/**
 * The goal strip (motions 4 and 5): one ring per enabled goal in the order Read, Meaning, Lesson, each in its own colour. The rings
 * fill one after another, the value under the name rolls, a ring that completes pops its check and plays the segment tick. When
 * every ring is done the rings stay and two lines appear under them ("That is all for today." and the blessing); the success haptic
 * plays once a day ([celebrated] / [onCelebrated]). A tap opens "My goals". Reduced motion: no fill sequence, no roll, no pop.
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
    /** A tap on the «Урок» ring once today's lesson is done opens its summary (the lesson card is gone then). */
    onLessonSummary: (() -> Unit)? = null,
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

    MockCard(
        modifier = modifier.fillMaxWidth(),
        onClick = if (enabled) tracked("goal_strip_open", onClick) else null,
    ) {
        if (stacked) {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(QhSpacing.x3)) {
                strip.rings.forEachIndexed { index, ring ->
                    Box(Modifier.lessonSummaryTap(ring, enabled, onLessonSummary)) { Ring(ring, index, copy, stacked = true) }
                }
            }
        } else {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
                strip.rings.forEachIndexed { index, ring ->
                    Box(Modifier.weight(1f).lessonSummaryTap(ring, enabled, onLessonSummary), contentAlignment = Alignment.TopCenter) {
                        Ring(ring, index, copy, stacked = false)
                    }
                }
            }
        }
        AnimatedVisibility(
            visible = strip.allDone,
            enter = if (reduced) fadeIn(tween(150)) else fadeIn(tween(320, delayMillis = 200)) + slideInVertically(tween(320, delayMillis = 200)) { it / 3 },
            exit = fadeOut(tween(150)),
        ) {
            AllDoneLines(copy)
        }
    }
}

/** "That is all for today." and the blessing, under the rings that stay. */
@Composable
private fun AllDoneLines(copy: TodayCopy) {
    val colors = QhTheme.colors
    Column(
        Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) { contentDescription = copy.allDoneLine },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(QhSpacing.x3))
        Text(copy.allDoneTitle, style = QhTheme.type.title2, color = colors.ink, textAlign = TextAlign.Center)
        Text(copy.allDoneBlessing, style = QhTheme.type.callout, color = colors.inkSecondary, textAlign = TextAlign.Center)
    }
}

/** The «Урок» ring of a finished lesson takes its own tap (the summary); every other ring leaves the tap to the card («Мои цели»). */
@Composable
private fun Modifier.lessonSummaryTap(ring: GoalRingUi, enabled: Boolean, onLessonSummary: (() -> Unit)?): Modifier =
    if (enabled && onLessonSummary != null && ring.goal == Goal.MEMORIZE && ring.state == RingState.DONE) {
        clickable(onClick = tracked("lesson_summary_tap_lesson_summary", onLessonSummary))
    } else {
        this
    }

@Composable
private fun Ring(ring: GoalRingUi, index: Int, copy: TodayCopy, stacked: Boolean) {
    val colors = QhTheme.colors
    val haptics = LocalHaptics.current
    val reduced = LocalReducedMotion.current
    val accent = goalRingColor(ring.goal)
    val target = when (ring.state) {
        RingState.DONE, RingState.PLAN_FINISHED -> 1f
        RingState.NO_PLAN -> 0f
        else -> ring.fraction.coerceIn(0f, 1f)
    }
    // The rings fill one after another (180 ms apart); a change of the value later starts at once.
    var first by remember { mutableStateOf(true) }
    val fraction by animateFloatAsState(
        targetValue = target,
        animationSpec = if (reduced) tween(0) else tween(durationMillis = 700, delayMillis = if (first) index * 180 else 0, easing = FastOutSlowInEasing),
        label = "ring-fraction",
    )
    LaunchedEffect(Unit) { first = false }

    // The segment tick when this ring completes while it is on the screen.
    var wasSatisfied by remember { mutableStateOf(ring.satisfied) }
    LaunchedEffect(ring.satisfied) {
        if (ring.satisfied && !wasSatisfied) haptics.perform(HapticKind.Segment)
        wasSatisfied = ring.satisfied
    }

    val done = ring.state == RingState.DONE || ring.state == RingState.PLAN_FINISHED
    val dim = ring.state == RingState.PAUSED || ring.state == RingState.NO_PLAN
    // The check pops to 1.15 and settles; a ring that is done at the start just shows it.
    val pop = remember { Animatable(if (done) 1f else 0f) }
    LaunchedEffect(done, reduced) {
        if (!done) {
            pop.snapTo(0f)
        } else if (reduced || pop.value >= 1f) {
            pop.snapTo(1f)
        } else {
            pop.animateTo(1.15f, tween(180))
            pop.animateTo(1f, tween(120))
        }
    }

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
                    drawArc(accent.copy(alpha = alpha), -90f, 360f * fraction, false, Offset(inset, inset), arc, style = Stroke(stroke, cap = StrokeCap.Round))
                }
            }
            // The centre is empty; only a finished ring has its check, a paused or empty one a quiet mark.
            when {
                done -> Icon(
                    Icons.Rounded.Check,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(24.dp).graphicsLayer { scaleX = pop.value; scaleY = pop.value },
                )
                ring.state == RingState.NO_PLAN -> Icon(Icons.Rounded.Add, contentDescription = null, tint = colors.inkTertiary, modifier = Modifier.size(22.dp))
                ring.state == RingState.PAUSED -> Icon(Icons.Rounded.Pause, contentDescription = null, tint = colors.inkTertiary, modifier = Modifier.size(22.dp))
                else -> Unit
            }
        }
    }
    val labels: @Composable (Modifier, TextAlign) -> Unit = { modifier, align ->
        val value = copy.ringValue(ring)
        Column(modifier) {
            // The name above, the value under it (it rolls up when it changes).
            Text(copy.ringName(ring.goal), style = QhTheme.type.label, color = colors.ink, textAlign = align, modifier = Modifier.fillMaxWidth())
            if (reduced) {
                Text(value, style = QhTheme.type.label.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Normal), color = colors.inkSecondary, textAlign = align, modifier = Modifier.fillMaxWidth())
            } else {
                AnimatedContent(
                    targetState = value,
                    transitionSpec = {
                        (slideInVertically(tween(260)) { it } + fadeIn(tween(260))) togetherWith (slideOutVertically(tween(200)) { -it } + fadeOut(tween(150)))
                    },
                    label = "ring-value",
                ) { text ->
                    Text(text, style = QhTheme.type.label.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Normal), color = colors.inkSecondary, textAlign = align, modifier = Modifier.fillMaxWidth())
                }
            }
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
            Spacer(Modifier.height(8.dp))
            labels(Modifier, TextAlign.Center)
        }
    }
}
