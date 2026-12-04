package tj.app.quran_todo.ui.today

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.viewmodel.koinViewModel
import tj.app.quran_todo.common.analytics.tracked
import tj.app.quran_todo.season.SeasonActionKind
import tj.app.quran_todo.season.SeasonCardViewModel
import tj.app.quran_todo.ui.haptics.HapticKind
import tj.app.quran_todo.ui.haptics.LocalHaptics
import tj.app.quran_todo.ui.i18n.TodayCopy
import tj.app.quran_todo.ui.i18n.rememberSeasonUiCopy
import tj.app.quran_todo.ui.khatm.KhatmViewModel
import tj.app.quran_todo.ui.motion.LocalReducedMotion
import tj.app.quran_todo.ui.motion.QhMotion
import tj.app.quran_todo.ui.motion.orSnap
import tj.app.quran_todo.ui.motion.pressable
import tj.app.quran_todo.ui.theme.QhTheme

private val MarkSize = 28.dp
private val RowPad = 16.dp

/**
 * "Plan for the day": one row per step with a status mark, joined by a thin line, and the card of the season as the last row. When the
 * whole plan is done it folds into one row that a tap opens.
 */
@Composable
internal fun DayPlanCard(
    plan: DayPlanUi,
    copy: TodayCopy,
    surahName: (Int) -> String,
    actions: TodayActions,
    onStep: (DayStepKind) -> Unit,
    onOpenGoals: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = QhTheme.colors
    val type = QhTheme.type
    var expanded by rememberSaveable(plan.allDone) { mutableStateOf(!plan.allDone) }
    val collapsed = plan.allDone && !expanded
    val count = copy.planCount(plan.doneCount, plan.steps.size)
    val first = plan.steps.indexOfFirst { !it.done }
    MockCard(modifier = modifier.fillMaxWidth(), contentPadding = PaddingValues(0.dp)) {
        // Title row: the title opens the goals sheet, the count says how far the day is.
        val headerTap = if (collapsed) tracked("today_plan_expand") { expanded = true } else tracked("today_plan_goals", onOpenGoals)
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .pressable(onClick = headerTap, shape = MockCardShape)
                .padding(start = RowPad, end = RowPad, top = 8.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                copy.planTitle,
                style = type.title2,
                color = colors.ink,
                modifier = Modifier.weight(1f).semantics { heading() },
            )
            if (collapsed) {
                OverlappedDots(plan.steps.size)
                Box(Modifier.size(8.dp))
            }
            Text(
                count,
                style = type.callout.copy(fontWeight = FontWeight.SemiBold),
                color = if (plan.doneCount > 0) colors.primary else colors.inkSecondary,
            )
        }
        if (!collapsed) {
            plan.steps.forEachIndexed { index, step ->
                StepRow(
                    step = step,
                    current = index == first,
                    linked = index < plan.steps.lastIndex,
                    upperDone = if (index > 0) plan.steps[index - 1].done else null,
                    copy = copy,
                    surahName = surahName,
                    onClick = onStep,
                )
            }
        }
        // The season stays open after the day is done (Friday Al-Kahf is still worth doing).
        SeasonPlanRow(actions, copy, hasSteps = plan.steps.isNotEmpty())
    }
}

@Composable
private fun OverlappedDots(count: Int) {
    val colors = QhTheme.colors
    Row(horizontalArrangement = Arrangement.spacedBy((-6).dp)) {
        repeat(count.coerceIn(1, 4)) {
            Box(Modifier.size(16.dp).clip(androidx.compose.foundation.shape.CircleShape).background(colors.primary).padding(2.dp))
        }
    }
}

@Composable
private fun StepRow(
    step: DayStepUi,
    current: Boolean,
    linked: Boolean,
    upperDone: Boolean?,
    copy: TodayCopy,
    surahName: (Int) -> String,
    onClick: (DayStepKind) -> Unit,
) {
    val colors = QhTheme.colors
    val type = QhTheme.type
    val title = stepTitle(step, copy)
    val subtitle = if (step.done) copy.stepDoneWord else stepSubtitle(step, copy, surahName)
    val status = when {
        step.done -> copy.markDone
        step.target > 0 && step.current > 0 -> copy.markProgress(step.current, step.target)
        else -> copy.markNotDone
    }
    val tap = tracked("today_step_${step.kind.analyticsName()}") { onClick(step.kind) }
    val lineColor = if (step.done) colors.primary else colors.hairline
    val primaryLine = colors.primary
    val hairlineLine = colors.hairline
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .then(if (step.done) Modifier else Modifier.pressable(onClick = tap, shape = MockCardShape))
            .drawBehind {
                // The line from this mark down to the next one.
                if (linked) {
                    val x = RowPad.toPx() + MarkSize.toPx() / 2f
                    drawLine(lineColor, Offset(x, size.height / 2f + MarkSize.toPx() / 2f + 2.dp.toPx()), Offset(x, size.height), strokeWidth = 2.dp.toPx())
                }
                // …and from the one above (primary when that step is done).
                if (upperDone != null) {
                    val x = RowPad.toPx() + MarkSize.toPx() / 2f
                    val color = if (upperDone) primaryLine else hairlineLine
                    drawLine(color, Offset(x, 0f), Offset(x, size.height / 2f - MarkSize.toPx() / 2f - 2.dp.toPx()), strokeWidth = 2.dp.toPx())
                }
            }
            .semantics(mergeDescendants = true) {
                contentDescription = "$title. $subtitle. $status"
                if (!step.done) role = Role.Button
            }
            .padding(horizontal = RowPad, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        StatusMark(step, current)
        Column(Modifier.weight(1f)) {
            Text(
                title,
                style = type.body.copy(fontWeight = FontWeight.SemiBold),
                color = if (step.done) colors.inkSecondary else colors.ink,
            )
            Text(subtitle, style = type.callout, color = colors.inkSecondary)
        }
        if (!step.done) {
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = colors.inkTertiary, modifier = Modifier.size(20.dp))
        }
    }
}

/** The mark of a step: empty circle, current (container and a dot), partial (a ring arc), done (filled with a check). */
@Composable
private fun StatusMark(step: DayStepUi, current: Boolean) {
    val colors = QhTheme.colors
    val reduced = LocalReducedMotion.current
    val haptics = LocalHaptics.current
    val fill by animateFloatAsState(if (step.done) 1f else 0f, if (reduced) QhMotion.snappy<Float>().orSnap() else QhMotion.snappy<Float>(), label = "mark-fill")
    val arc by animateFloatAsState(step.fraction.coerceIn(0f, 1f), QhMotion.snappy<Float>().orSnap(), label = "mark-arc")
    // The success haptic once, when the step turns done while the screen is open.
    var seenDone by remember { mutableStateOf(step.done) }
    LaunchedEffect(step.done) {
        if (step.done && !seenDone) haptics.perform(HapticKind.Success)
        seenDone = step.done
    }
    val stroke = colors.inkTertiary.copy(alpha = 0.55f)
    val primary = colors.primary
    val container = colors.primaryContainer
    val onPrimary = colors.onPrimary
    Canvas(Modifier.size(MarkSize)) {
        val w = 2.dp.toPx()
        val r = size.minDimension / 2f - w / 2f
        val center = Offset(size.width / 2f, size.height / 2f)
        val partial = !step.done && arc > 0f
        when {
            fill > 0f -> {
                drawCircle(primary, radius = (size.minDimension / 2f) * fill.coerceAtLeast(0.001f), center = center)
                if (fill > 0.6f) {
                    val k = size.minDimension / 28f
                    val tick = Path().apply {
                        moveTo(8f * k, 14.5f * k); lineTo(12.2f * k, 18.6f * k); lineTo(19.6f * k, 10f * k)
                    }
                    drawPath(tick, onPrimary.copy(alpha = ((fill - 0.6f) / 0.4f).coerceIn(0f, 1f)), style = Stroke(2.4f * k, cap = StrokeCap.Round, join = StrokeJoin.Round))
                }
            }
            current -> {
                drawCircle(container, radius = size.minDimension / 2f, center = center)
                drawCircle(primary, radius = r, center = center, style = Stroke(w))
                if (partial) drawArc(primary, -90f, 360f * arc, false, topLeft = Offset(w / 2f, w / 2f), size = Size(size.width - w, size.height - w), style = Stroke(w * 1.6f, cap = StrokeCap.Round))
                else drawCircle(primary, radius = 4.dp.toPx(), center = center)
            }
            else -> {
                drawCircle(stroke, radius = r, center = center, style = Stroke(w))
                if (partial) drawArc(primary, -90f, 360f * arc, false, topLeft = Offset(w / 2f, w / 2f), size = Size(size.width - w, size.height - w), style = Stroke(w, cap = StrokeCap.Round))
            }
        }
    }
}

/**
 * The card of the season (Friday, Ramadan, Eid …) as the last row of the plan, after a hairline: a gold tile with a small arch, the
 * title, "If you like" and a chevron; the small cross hides it for the day. Without steps it stands alone as the old season card.
 */
@Composable
private fun SeasonPlanRow(actions: TodayActions, copy: TodayCopy, hasSteps: Boolean) {
    if (!hasSteps) return
    val viewModel = koinViewModel<SeasonCardViewModel>()
    val khatm = koinViewModel<KhatmViewModel>()
    val ui by viewModel.ui.collectAsStateWithLifecycle()
    val seasonCopy = rememberSeasonUiCopy()
    val card = ui.card ?: return
    LaunchedEffect(card.id) { viewModel.track("season_card_shown") }
    val colors = QhTheme.colors
    val title = seasonCopy.cardTitle(card)
    val line = "${seasonCopy.cardBody(card)} · ${copy.stepOptional}"
    val act: (() -> Unit)? = if (card.action == SeasonActionKind.NONE) null else {
        {
            viewModel.track("season_card_action")
            if (card.action == SeasonActionKind.CREATE_KHATM) khatm.create(days = card.days, targetEpochDay = null, fromPage = 1)
            else actions.openSeason(card)
        }
    }
    val open = if (act != null) tracked("today_season_row", act) else null
    Box(Modifier.padding(horizontal = RowPad).fillMaxWidth().size(1.dp).background(colors.hairline))
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .then(if (open != null) Modifier.pressable(onClick = open, shape = MockCardShape) else Modifier)
            .semantics(mergeDescendants = false) { contentDescription = "$title. $line" }
            .padding(start = RowPad, end = 4.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        SeasonTile()
        Column(Modifier.weight(1f)) {
            Text(title, style = QhTheme.type.body.copy(fontWeight = FontWeight.SemiBold), color = colors.ink)
            Text(line, style = QhTheme.type.callout, color = colors.inkSecondary)
        }
        if (open != null) {
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = colors.inkTertiary, modifier = Modifier.size(20.dp))
        }
        IconButton(onClick = tracked("today_season_card_dismiss", viewModel::dismiss), modifier = Modifier.size(48.dp)) {
            Icon(Icons.Rounded.Close, contentDescription = seasonCopy.dismiss, tint = colors.inkTertiary, modifier = Modifier.size(18.dp))
        }
    }
}

/** A 28 dp gold tile with a small arch in it. */
@Composable
private fun SeasonTile() {
    val arch = remember { PathParser().parsePathString("M6 78 V34 Q6 12 32 4 Q58 12 58 34 V78").toPath() }
    val gold = QhTheme.colors.gold
    Canvas(Modifier.size(MarkSize)) {
        drawRoundRect(gold, cornerRadius = androidx.compose.ui.geometry.CornerRadius(8.dp.toPx()))
        val h = size.height * 0.58f
        val s = h / 78f
        drawScope(s, Offset((size.width - 64f * s) / 2f, (size.height - h) / 2f), arch)
    }
}

private fun DrawScope.drawScope(s: Float, at: Offset, arch: Path) {
    translate(at.x, at.y) {
        scale(s, s, pivot = Offset.Zero) {
            drawPath(arch, Color.White, style = Stroke(width = 6f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}
