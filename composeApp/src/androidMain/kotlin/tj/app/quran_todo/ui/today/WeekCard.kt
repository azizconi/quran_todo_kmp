package tj.app.quran_todo.ui.today

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import tj.app.quran_todo.ui.i18n.TodayCopy
import tj.app.quran_todo.ui.motion.QhMotion
import tj.app.quran_todo.ui.motion.orSnap
import tj.app.quran_todo.ui.theme.QhTheme

/** The week: the streak and the calendar week from Monday (done = filled, today = a ring of the day's share, dashed when nothing is done yet). */
@Composable
internal fun WeekCard(week: WeekUi, copy: TodayCopy, modifier: Modifier = Modifier) {
    if (week.days.isEmpty()) return
    val colors = QhTheme.colors
    val type = QhTheme.type
    MockCard(modifier = modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (week.streak > 0) {
                Text(
                    copy.streakDays(week.streak),
                    style = type.title2,
                    color = colors.ink,
                    modifier = Modifier.weight(1f).semantics { heading() },
                )
                Text(copy.weekTitle, style = type.callout, color = colors.inkSecondary)
            } else {
                Text(copy.weekTitle, style = type.title2, color = colors.ink, modifier = Modifier.weight(1f).semantics { heading() })
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            week.days.forEach { day -> WeekDay(day, copy, Modifier.weight(1f)) }
        }
    }
}

@Composable
private fun WeekDay(day: WeekDayUi, copy: TodayCopy, modifier: Modifier) {
    val colors = QhTheme.colors
    val arc by animateFloatAsState(day.fraction.coerceIn(0f, 1f), QhMotion.snappy<Float>().orSnap(), label = "week-arc")
    val primary = colors.primary
    val muted = colors.surfaceMuted
    val onPrimary = colors.onPrimary
    val dashColor = colors.inkTertiary
    Column(
        modifier.semantics(mergeDescendants = true) { contentDescription = copy.weekDayDescription(day.weekday, day.done, day.isToday) },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Canvas(Modifier.size(32.dp)) {
            val w = 2.5.dp.toPx()
            when {
                day.done -> {
                    drawCircle(primary)
                    val k = size.minDimension / 32f
                    val tick = Path().apply { moveTo(9.5f * k, 16.5f * k); lineTo(14f * k, 21f * k); lineTo(22.5f * k, 11.5f * k) }
                    drawPath(tick, onPrimary, style = Stroke(2.6f * k, cap = StrokeCap.Round, join = StrokeJoin.Round))
                }
                day.isToday -> {
                    drawCircle(muted.copy(alpha = 0.5f))
                    val inset = w / 2f
                    if (arc > 0f) {
                        drawArc(muted, 0f, 360f, false, Offset(inset, inset), Size(size.width - w, size.height - w), style = Stroke(w))
                        drawArc(primary, -90f, 360f * arc, false, Offset(inset, inset), Size(size.width - w, size.height - w), style = Stroke(w, cap = StrokeCap.Round))
                    } else {
                        drawCircle(
                            dashColor, radius = size.minDimension / 2f - inset,
                            style = Stroke(w / 1.4f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx()))),
                        )
                    }
                }
                else -> drawCircle(muted)
            }
        }
        Text(
            copy.weekdayInitial(day.weekday),
            style = QhTheme.type.label.copy(fontSize = 12.sp, fontWeight = if (day.isToday) FontWeight.Bold else FontWeight.Normal),
            color = if (day.isToday) colors.primary else colors.inkSecondary,
            modifier = Modifier.clearAndSetSemantics { },
        )
    }
}
