package tj.app.quran_todo.ui.lesson

import tj.app.quran_todo.ui.adaptive.readableWidth
import tj.app.quran_todo.common.analytics.tracked
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import org.koin.compose.koinInject
import tj.app.quran_todo.common.i18n.LocalAppLanguage
import tj.app.quran_todo.hifz.HifzRepository
import tj.app.quran_todo.hifz.quiz.QuizBuilder
import tj.app.quran_todo.hifz.schedule.SurahCompletion
import tj.app.quran_todo.ui.Features
import tj.app.quran_todo.ui.components.OrnamentDivider
import tj.app.quran_todo.ui.components.QhButton
import tj.app.quran_todo.ui.components.QhButtonSize
import tj.app.quran_todo.ui.components.QhButtonVariant
import tj.app.quran_todo.ui.haptics.HapticKind
import tj.app.quran_todo.ui.haptics.LocalHaptics
import tj.app.quran_todo.ui.i18n.LessonCopy
import tj.app.quran_todo.ui.i18n.SummaryExtrasCopy
import tj.app.quran_todo.ui.i18n.rememberDrillCopy
import tj.app.quran_todo.ui.i18n.rememberQuizCopy
import tj.app.quran_todo.ui.i18n.rememberSummaryExtrasCopy
import tj.app.quran_todo.ui.motion.AnimatedCounter
import tj.app.quran_todo.ui.motion.LocalReducedMotion
import tj.app.quran_todo.ui.motion.QhMotion
import tj.app.quran_todo.ui.theme.QhSpacing
import tj.app.quran_todo.ui.theme.QhTheme

/** The gold line of motion 26 draws itself in this long. */
private const val LineMillis = 800

/**
 * The end of the lesson (phase 6): the title ("An-Nas 1-6 learned" or "Lesson done"), when the next repetitions are, a thin gold line
 * that draws itself over the three numbers (motion 26: the line, then the numbers roll up), the one main button "Read the meaning of
 * these ayahs" (only when something new was learned), the quiet line about the prayer and "Done". The drill of the hard ayahs and the
 * quiz live in the "..." of the bar ([SummaryMoreMenu]). The reminder ask stays: this is the moment of need. The motion plays only when
 * the lesson was closed in this visit (not when it is opened again).
 */
@Composable
internal fun LessonSummary(
    viewModel: LessonViewModel,
    copy: LessonCopy,
    summary: LessonUi.Summary,
    onHome: () -> Unit,
    onReadMeaning: (MeaningTarget) -> Unit = {},
) {
    val colors = QhTheme.colors
    val language = LocalAppLanguage.current
    val extras = rememberSummaryExtrasCopy(language)
    val ui = summary.summary
    val plan = summary.plan
    val reduced = LocalReducedMotion.current
    val haptics = LocalHaptics.current

    // A surah of the plan that today's new passage completed (task U13).
    val hifz = koinInject<HifzRepository>()
    val hifzPlan by remember(hifz) { hifz.plan() }.collectAsState(initial = null)
    val covered by remember(hifz) { hifz.coveredAyahs() }.collectAsState(initial = emptyMap())
    val finishedSurah = remember(plan, hifzPlan, covered) {
        SurahCompletion.finishedToday(plan.newBlock, hifzPlan?.surahOrder.orEmpty(), covered)
    }
    val streak by viewModel.streak.collectAsState()
    val names by viewModel.chapterNames.collectAsState()

    // The motion plays when the lesson was closed just now; otherwise the summary is simply there.
    var played by rememberSaveable { mutableStateOf(false) }
    val animate = summary.closedNow && !played && !reduced
    val line = remember { Animatable(if (animate) 0f else 1f) }
    var rolled by remember { mutableIntStateOf(if (animate) 0 else 1) }
    LaunchedEffect(Unit) {
        if (summary.closedNow && !played) {
            played = true
            haptics.perform(HapticKind.Success)
        }
        if (animate) {
            line.animateTo(1f, tween(LineMillis, easing = QhMotion.EmphasizedDecelerate))
            rolled = 1
        }
    }
    val full = ui != null
    val largeFont = LocalDensity.current.fontScale >= BarWrapFontScale
    val ayahs = if (rolled == 1) ui?.ayahsToday ?: 0 else 0
    val minutes = if (rolled == 1) ui?.minutesToday ?: 0 else 0
    val days = if (rolled == 1) ui?.streakDays ?: streak else 0

    Column(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .readableWidth()
                .padding(horizontal = QhSpacing.screen)
                .padding(top = QhSpacing.x8, bottom = QhSpacing.x3),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(QhSpacing.x4),
        ) {
            Text(
                text = ui?.learnedTitle ?: extras.lessonDone,
                style = QhTheme.type.headline,
                color = colors.ink,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics { heading() },
            )
            // No "Learned 3 · Repeated 6" line: the numbers under the gold line already count the day.
            ui?.nextReviewLine?.let { text ->
                Text(text = text, style = QhTheme.type.body, color = colors.inkSecondary, textAlign = TextAlign.Center)
            }
            GoldLine(progress = { line.value }, modifier = Modifier.padding(top = QhSpacing.x4))
            if (full) {
                SummaryNumbers(
                    extras = extras,
                    ayahs = ayahs,
                    minutes = minutes,
                    days = days,
                    ayahsTarget = ui?.ayahsToday ?: 0,
                    minutesTarget = ui?.minutesToday ?: 0,
                    daysTarget = ui?.streakDays ?: 0,
                )
            } else if (streak > 0) {
                Text(text = copy.streak(streak), style = QhTheme.type.callout, color = colors.inkSecondary, textAlign = TextAlign.Center)
            }
            finishedSurah?.let { surah ->
                OrnamentDivider(Modifier.padding(top = QhSpacing.x2))
                Text(
                    text = extras.surahComplete(viewModel.surahTitle(surah, language, names)),
                    style = QhTheme.type.title2,
                    color = colors.ink,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            ReminderAskCard(language = language)
            if (largeFont) {
                Column(
                    Modifier.fillMaxWidth().navigationBarsPadding(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(QhSpacing.x2),
                ) {
                    SummaryButtons(extras = extras, ui = ui, onReadMeaning = onReadMeaning, onHome = onHome)
                }
            }
        }

        // At a large font the buttons scroll with the content (a pinned footer of three rows would cover the numbers and the reminder).
        if (!largeFont) {
            Column(
                Modifier
                    .readableWidth()
                    .padding(horizontal = QhSpacing.screen)
                    .padding(top = QhSpacing.x2, bottom = QhSpacing.x3)
                    .navigationBarsPadding(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(QhSpacing.x2),
            ) {
                SummaryButtons(extras = extras, ui = ui, onReadMeaning = onReadMeaning, onHome = onHome)
            }
        }
    }
}

/** The main button "Meaning of these ayahs" (only when something new was learned), the quiet line about the prayer and "Done". */
@Composable
private fun ColumnScope.SummaryButtons(
    extras: SummaryExtrasCopy,
    ui: LessonSummaryUi?,
    onReadMeaning: (MeaningTarget) -> Unit,
    onHome: () -> Unit,
) {
    val colors = QhTheme.colors
    val target = ui?.meaningTarget
    val doneIsPrimary = ui?.doneIsPrimary ?: true
    val meaning: @Composable () -> Unit = {
        if (target != null) {
            QhButton(
                text = extras.readMeaning,
                variant = if (doneIsPrimary) QhButtonVariant.Tonal else QhButtonVariant.Primary,
                onClick = tracked("summary_buttons_read_meaning") { onReadMeaning(target) },
                modifier = Modifier.fillMaxWidth(),
                haptic = HapticKind.Tick,
                maxLines = 2,
            )
        }
    }
    // The one filled button goes first: "Done" above "Meaning" when it is the primary one, the other way round otherwise.
    if (!doneIsPrimary) meaning()
    ui?.salahLine?.let { text ->
        Text(text = text, style = QhTheme.type.callout, color = colors.inkSecondary, textAlign = TextAlign.Center)
    }
    QhButton(
        text = extras.doneButton,
        onClick = tracked("summary_buttons_home", onHome),
        modifier = Modifier.fillMaxWidth(),
        variant = if (target == null || doneIsPrimary) QhButtonVariant.Primary else QhButtonVariant.Ghost,
        size = if (target != null && !doneIsPrimary) QhButtonSize.M else QhButtonSize.L,
    )
    if (doneIsPrimary) meaning()
}

/** The thin gold line over the numbers: a path that is drawn from one end as far as [progress] (0..1) says. */
@Composable
private fun GoldLine(progress: () -> Float, modifier: Modifier = Modifier) {
    val gold = QhTheme.colors.gold
    val hairline = QhTheme.colors.hairline
    Canvas(
        modifier
            .fillMaxWidth(0.6f)
            .height(8.dp),
    ) {
        val y = size.height / 2f
        val path = Path().apply {
            moveTo(0f, y)
            cubicTo(size.width * 0.3f, y - size.height * 0.4f, size.width * 0.7f, y + size.height * 0.4f, size.width, y)
        }
        val stroke = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round)
        drawPath(path, hairline.copy(alpha = 0.5f), style = stroke)
        val measure = PathMeasure().apply { setPath(path, false) }
        val drawn = Path()
        measure.getSegment(0f, measure.length * progress().coerceIn(0f, 1f), drawn, true)
        drawPath(drawn, gold, style = stroke)
    }
}

/** Ayahs today, minutes and days in a row: the numbers roll up after the line; stacked from the large font scale. */
@Composable
private fun SummaryNumbers(
    extras: SummaryExtrasCopy,
    ayahs: Int,
    minutes: Int,
    days: Int,
    ayahsTarget: Int,
    minutesTarget: Int,
    daysTarget: Int,
) {
    val stacked = LocalDensity.current.fontScale >= BarWrapFontScale
    val items = listOf(
        Triple(ayahs, extras.ayahsTodayLabel(ayahsTarget), ayahsTarget),
        Triple(minutes, extras.minutesLabel(minutesTarget), minutesTarget),
        Triple(days, extras.streakLabel(daysTarget), daysTarget),
    )
    if (stacked) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(QhSpacing.x3), horizontalAlignment = Alignment.CenterHorizontally) {
            items.forEach { (value, label, _) -> NumberCell(value, label) }
        }
    } else {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(QhSpacing.x2), verticalAlignment = Alignment.Top) {
            items.forEach { (value, label, _) -> NumberCell(value, label, Modifier.weight(1f)) }
        }
    }
}

@Composable
private fun NumberCell(value: Int, label: String, modifier: Modifier = Modifier) {
    val colors = QhTheme.colors
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        AnimatedCounter(value = value, style = QhTheme.type.display, color = colors.ink)
        Text(text = label, style = QhTheme.type.callout, color = colors.inkSecondary, textAlign = TextAlign.Center)
    }
}

/**
 * "..." of the summary: the drill of the hard ayahs and the quiz, so that the one main button stays alone. Nothing is drawn when
 * neither is on offer.
 */
@Composable
internal fun SummaryMoreMenu(
    viewModel: LessonViewModel,
    onOpenDrill: () -> Unit,
    onOpenQuiz: () -> Unit,
) {
    val colors = QhTheme.colors
    val language = LocalAppLanguage.current
    val extras = rememberSummaryExtrasCopy(language)
    val hifz = koinInject<HifzRepository>()
    val quizCopy = rememberQuizCopy(language)
    val drillCopy = rememberDrillCopy()
    val quizReady by remember(hifz) { hifz.coveredAyahs().map { QuizBuilder.isAvailable(it) }.distinctUntilChanged() }
        .collectAsState(initial = false)
    val hardCount by viewModel.hardCount.collectAsState()
    val showDrill = Features.HARD_DRILL_FROM_LESSON && hardCount > 0
    if (!showDrill && !quizReady) return
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = tracked("summary_more_menu_open") { open = true }, modifier = Modifier.size(QhSpacing.minTouch)) {
            Icon(Icons.Rounded.MoreVert, contentDescription = extras.moreActions, tint = colors.ink)
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }, containerColor = colors.surface) {
            if (showDrill) {
                DropdownMenuItem(
                    text = { Text(drillCopy.train(hardCount), style = QhTheme.type.body, color = colors.ink) },
                    leadingIcon = { Icon(Icons.Rounded.Headphones, contentDescription = null, tint = colors.primary) },
                    onClick = tracked("summary_more_menu_open_2") {
                        open = false
                        onOpenDrill()
                    },
                    modifier = Modifier.heightIn(min = QhSpacing.minTouch),
                )
            }
            if (quizReady) {
                DropdownMenuItem(
                    text = { Text(quizCopy.lessonButton(QuizBuilder.DEFAULT_COUNT), style = QhTheme.type.body, color = colors.ink) },
                    leadingIcon = { Icon(Icons.Rounded.Quiz, contentDescription = null, tint = colors.primary) },
                    onClick = tracked("summary_more_menu_open_3") {
                        open = false
                        onOpenQuiz()
                    },
                    modifier = Modifier.heightIn(min = QhSpacing.minTouch),
                )
            }
        }
    }
}
