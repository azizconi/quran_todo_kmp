package tj.app.quran_todo.ui.today

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import tj.app.quran_todo.common.analytics.tracked
import tj.app.quran_todo.common.utils.getQuranFontFamily
import tj.app.quran_todo.ui.components.QhButton
import tj.app.quran_todo.ui.components.QhButtonSize
import tj.app.quran_todo.ui.components.QhButtonVariant
import tj.app.quran_todo.ui.components.QhLinearProgress
import tj.app.quran_todo.ui.i18n.TodayCopy
import tj.app.quran_todo.ui.motion.LocalReducedMotion
import tj.app.quran_todo.ui.motion.pressable
import tj.app.quran_todo.ui.quran.displayQuranText
import tj.app.quran_todo.ui.theme.QhTheme

private val HeroLight = Color(0xFF0E6B52)
private val HeroDark = Color(0xFF10392C)
private val HeroInk = Color(0xFFFFFFFF)
private val HeroInkSoft = Color(0xFFD5EBDF)
private val HeroLabel = Color(0xFFBDEFD9)
private val HeroGold = Color(0xFFDDB76A)
private val HeroCream = Color(0xFFFAF7F1)
private val HeroShape = RoundedCornerShape(28.dp)

// -- step texts, shared by the hero and the plan card --------------------------------------------------------------------

internal fun stepTitle(step: DayStepUi, copy: TodayCopy): String = when (step.kind) {
    DayStepKind.NEW -> copy.stepTitleNew
    DayStepKind.REVIEW -> copy.stepTitleReview
    DayStepKind.READ -> copy.stepTitleRead(step.target.coerceAtLeast(1))
    DayStepKind.MEANING -> copy.stepTitleMeaning(step.target.coerceAtLeast(1))
    DayStepKind.MAKE_PLAN -> copy.stepTitleMakePlan
}

/** [inHero]: the hero shows the minutes in its label row, so the NEW line is the place only. */
internal fun stepSubtitle(step: DayStepUi, copy: TodayCopy, surahName: (Int) -> String, inHero: Boolean = false): String = when (step.kind) {
    DayStepKind.NEW -> {
        val surah = step.surah
        val place = surah?.let { copy.lessonPlace(surahName(it), step.startAyah ?: 1, step.endAyah ?: step.startAyah ?: 1) }
        if (place == null) "" else if (inHero) place else copy.stepSubtitleNew(place, step.minutes)
    }
    DayStepKind.REVIEW -> copy.stepSubtitleReview((step.target - step.current).coerceAtLeast(1), step.minutes)
    DayStepKind.READ -> {
        val surah = step.surah ?: 1
        if (step.current > 0) copy.stepProgress(step.current, step.target)
        else copy.stepSubtitleReadFrom(surahName(surah), surah, step.startAyah ?: 1)
    }
    DayStepKind.MEANING -> copy.stepSubtitleMeaning(step.current, step.target)
    DayStepKind.MAKE_PLAN -> copy.stepSubtitleMakePlan
}

internal fun stepButton(step: DayStepUi, copy: TodayCopy): String = when (step.kind) {
    DayStepKind.NEW -> copy.buttonStartLesson
    DayStepKind.REVIEW -> copy.buttonRepeat
    DayStepKind.READ -> copy.buttonContinueReading
    DayStepKind.MEANING -> copy.buttonMeaningNext
    DayStepKind.MAKE_PLAN -> copy.buttonMakePlan
}

internal fun DayStepKind.analyticsName(): String = name.lowercase()

/**
 * The "Now" card (docs/redesign/TODAY_V2_PLAN.md): the next step of the day, one line of Arabic and one button. In STEP mode it
 * changes (a fade with a slight slide) when the step changes; ALL_DONE and CONTINUE are the other two faces.
 */
@Composable
internal fun TodayHero(
    plan: DayPlanUi,
    copy: TodayCopy,
    surahName: (Int) -> String,
    continueName: String?,
    onStep: (DayStepKind) -> Unit,
    onContinue: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val hero = plan.hero
    val reduced = LocalReducedMotion.current
    val key = Triple(hero.mode, hero.index, hero.step?.kind)
    AnimatedContent(
        targetState = hero to key,
        modifier = modifier.fillMaxWidth(),
        transitionSpec = {
            val fade = fadeIn(tween(if (reduced) 160 else 280)) togetherWith fadeOut(tween(if (reduced) 160 else 160))
            if (reduced) fade else (slideInVertically(tween(280)) { it / 12 } + fadeIn(tween(280))) togetherWith fadeOut(tween(160))
        },
        contentKey = { it.second },
        label = "today-hero",
    ) { (shown, _) ->
        when (shown.mode) {
            HeroMode.STEP -> {
                val step = shown.step
                if (step != null) StepHero(shown, step, copy, surahName, onStep)
            }
            HeroMode.ALL_DONE -> AllDoneHero(plan, copy, onContinue)
            HeroMode.CONTINUE -> ContinueHero(shown, copy, continueName ?: surahName(shown.surah), onContinue)
        }
    }
}

@Composable
private fun heroColor(): Color = if (QhTheme.colors.isDark) HeroDark else HeroLight

/** Faint double arch line art in the top-right corner (opacity 0.10). */
private fun Modifier.heroArches(): Modifier = drawBehind {
    val arch = PathParser().parsePathString("M6 78 V34 Q6 12 32 4 Q58 12 58 34 V78").toPath()
    val box = 120.dp.toPx()
    val s = box / 78f
    translate(size.width - box * 0.95f, -box * 0.18f) {
        scale(s, s, pivot = Offset.Zero) {
            drawPath(arch, Color.White.copy(alpha = 0.10f), style = Stroke(width = 1.6f / 1f))
            scale(0.72f, 0.72f, pivot = Offset(32f, 78f)) {
                drawPath(arch, Color.White.copy(alpha = 0.10f), style = Stroke(width = 1.6f / 0.72f))
            }
        }
    }
}

@Composable
private fun StepHero(hero: DayHeroUi, step: DayStepUi, copy: TodayCopy, surahName: (Int) -> String, onStep: (DayStepKind) -> Unit) {
    val type = QhTheme.type
    val label = if (hero.index == hero.count) copy.heroLastStep else copy.heroLabel(hero.index, hero.count)
    val minutes = if (step.minutes > 0) copy.heroMinutes(step.minutes) else null
    val title = stepTitle(step, copy)
    val subtitle = stepSubtitle(step, copy, surahName, inHero = true)
    val button = stepButton(step, copy)
    val tap = tracked("today_hero_${step.kind.analyticsName()}") { onStep(step.kind) }
    Column(
        Modifier
            .fillMaxWidth()
            .clip(HeroShape)
            .background(heroColor())
            .heroArches()
            .semantics(mergeDescendants = true) {
                contentDescription = listOfNotNull(label, minutes, title, subtitle).joinToString(". ")
            }
            .padding(start = 20.dp, top = 18.dp, end = 20.dp, bottom = 20.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(label, style = type.label.copy(fontWeight = FontWeight.SemiBold), color = HeroLabel, modifier = Modifier.weight(1f))
            if (minutes != null) Text(minutes, style = type.label.copy(fontWeight = FontWeight.SemiBold), color = HeroLabel)
        }
        Spacer(Modifier.height(10.dp))
        Text(
            title,
            style = type.title2.copy(fontSize = 24.sp, lineHeight = 30.sp, fontWeight = FontWeight.Bold),
            color = HeroInk,
            modifier = Modifier.semantics { heading() },
        )
        if (subtitle.isNotEmpty()) {
            Spacer(Modifier.height(2.dp))
            Text(subtitle, style = type.callout.copy(fontSize = 17.sp, lineHeight = 23.sp), color = HeroInkSoft)
        }
        if ((step.kind == DayStepKind.READ || step.kind == DayStepKind.MEANING) && step.target > 0) {
            Spacer(Modifier.height(12.dp))
            QhLinearProgress(progress = step.fraction, height = 6.dp, color = HeroGold, trackColor = Color.White.copy(alpha = 0.18f))
        }
        HeroArabic(hero.arabic)
        Spacer(Modifier.height(16.dp))
        HeroButton(button, tap)
    }
}

@Composable
private fun HeroArabic(arabic: String?) {
    if (arabic.isNullOrBlank()) return
    Spacer(Modifier.height(12.dp))
    // One line, clipped at the edge (never an ellipsis in the middle of the ayah).
    Text(
        text = displayQuranText(arabic),
        style = QhTheme.type.quranBody(getQuranFontFamily(), 32.sp),
        color = HeroInk,
        maxLines = 1,
        overflow = TextOverflow.Clip,
        modifier = Modifier.fillMaxWidth(),
    )
}

/** The one button of the hero: cream fill, green text, 52 dp. */
@Composable
private fun HeroButton(text: String, onClick: () -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clip(QhTheme.shapes.full)
            .background(HeroCream)
            .pressable(onClick = onClick, shape = QhTheme.shapes.full)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = QhTheme.type.title2, color = HeroLight, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun ContinueHero(hero: DayHeroUi, copy: TodayCopy, name: String, onContinue: () -> Unit) {
    val type = QhTheme.type
    val place = "$name · ${hero.surah}:${hero.ayah}"
    val tap = tracked("today_hero_continue", onContinue)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(HeroShape)
            .background(heroColor())
            .heroArches()
            .semantics(mergeDescendants = true) { contentDescription = "${copy.heroContinueTitle}. $place" }
            .padding(start = 20.dp, top = 18.dp, end = 20.dp, bottom = 20.dp),
    ) {
        Text(copy.heroContinueLabel, style = type.label.copy(fontWeight = FontWeight.SemiBold), color = HeroLabel)
        Spacer(Modifier.height(10.dp))
        Text(
            copy.heroContinueTitle,
            style = type.title2.copy(fontSize = 24.sp, lineHeight = 30.sp, fontWeight = FontWeight.Bold),
            color = HeroInk,
            modifier = Modifier.semantics { heading() },
        )
        Spacer(Modifier.height(2.dp))
        Text(place, style = type.callout.copy(fontSize = 17.sp, lineHeight = 23.sp), color = HeroInkSoft)
        HeroArabic(hero.arabic)
        Spacer(Modifier.height(16.dp))
        HeroButton(copy.buttonRead, tap)
    }
}

@Composable
private fun AllDoneHero(plan: DayPlanUi, copy: TodayCopy, onContinue: () -> Unit) {
    val colors = QhTheme.colors
    val type = QhTheme.type
    val line = plan.steps.joinToString(", ") { stepTitle(it, copy) }
    val tap = tracked("today_hero_done", onContinue)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(HeroShape)
            .background(colors.primaryContainer)
            .semantics(mergeDescendants = true) { contentDescription = "${copy.dayDoneTitle}. $line" }
            .padding(start = 20.dp, top = 18.dp, end = 20.dp, bottom = 20.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            DoneArch(colors.primary, colors.onPrimary)
            Column(Modifier.weight(1f)) {
                Text(
                    copy.dayDoneTitle,
                    style = type.title2.copy(fontSize = 24.sp, lineHeight = 30.sp, fontWeight = FontWeight.Bold),
                    color = colors.onPrimaryContainer,
                    modifier = Modifier.semantics { heading() },
                )
                if (line.isNotEmpty()) Text(line, style = type.callout.copy(fontSize = 17.sp, lineHeight = 23.sp), color = colors.onPrimaryContainer.copy(alpha = 0.8f))
            }
        }
        if (plan.week.streak > 0) {
            Spacer(Modifier.height(12.dp))
            Box(Modifier.clip(QhTheme.shapes.full).background(colors.surface.copy(alpha = 0.7f)).padding(horizontal = 12.dp, vertical = 6.dp)) {
                Text(copy.streakDays(plan.week.streak), style = type.label.copy(fontWeight = FontWeight.SemiBold), color = colors.primary)
            }
        }
        Spacer(Modifier.height(16.dp))
        QhButton(
            text = copy.buttonReadMore,
            onClick = tap,
            modifier = Modifier.fillMaxWidth(),
            variant = QhButtonVariant.Primary,
            size = QhButtonSize.L,
            maxLines = 2,
        )
    }
}

/** A small arch with a check mark: the day is done. */
@Composable
private fun DoneArch(fill: Color, check: Color) {
    val arch = remember { PathParser().parsePathString("M6 78 V34 Q6 12 32 4 Q58 12 58 34 V78 Z").toPath() }
    Canvas(Modifier.size(46.dp, 56.dp)) {
        scale(size.width / 64f, size.height / 78f, pivot = Offset.Zero) {
            drawPath(arch, fill)
            val tick = Path().apply {
                moveTo(20f, 44f); lineTo(29f, 53f); lineTo(45f, 33f)
            }
            drawPath(tick, check, style = Stroke(width = 5f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}
