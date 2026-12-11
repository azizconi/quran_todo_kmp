package tj.app.quran_todo.ui.onboarding

import tj.app.quran_todo.common.analytics.tracked
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import tj.app.quran_todo.ui.components.QhButton
import tj.app.quran_todo.ui.components.QhButtonSize
import tj.app.quran_todo.ui.components.QhButtonVariant
import tj.app.quran_todo.ui.components.QhSegmentedControl
import tj.app.quran_todo.ui.components.QhSheet
import tj.app.quran_todo.ui.i18n.OnboardingCopy
import tj.app.quran_todo.ui.i18n.PlanCopy
import tj.app.quran_todo.ui.i18n.TodayCopy
import tj.app.quran_todo.ui.motion.pressable
import tj.app.quran_todo.ui.theme.QhSpacing
import tj.app.quran_todo.ui.theme.QhTheme
import tj.app.quran_todo.ui.today.Goal
import tj.app.quran_todo.ui.today.GoalMeasure
import tj.app.quran_todo.ui.today.MockCard

/** The rows of the step in the one order of the goals on every screen ([Goal.displayOrder]: Read, Understand, Memorize). */
private val MeasureOrder = Goal.displayOrder

/**
 * Step 3 (mockup "How much a day?"): one white card per chosen goal with its tile, its name, the value in green and a segmented control
 * of three or four amounts (pages 1/2/4/10, ayahs 3/5/10, minutes 3/6/12). Under them "What do you already know?" (only for Memorize;
 * it opens the list of known surahs in a sheet) and the note "This is a guide, not a promise". The old menu "What to learn" is gone:
 * the list starts with Juz Amma and is changed in "My plan".
 */
@Composable
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
internal fun MeasuresStep(
    copy: OnboardingCopy,
    planCopy: PlanCopy,
    todayCopy: TodayCopy,
    ui: OnboardingUi,
    onStep: (Goal, Boolean) -> Unit,
    onToggleKnown: (Int) -> Unit,
    onAddKnown: (Int) -> Unit,
) {
    var knownOpen by rememberSaveable { mutableStateOf(false) }
    StepColumn {
        StepHeader(copy.measuresTitle, copy.measuresSubtitle)
        Column(verticalArrangement = Arrangement.spacedBy(QhSpacing.x3)) {
            MeasureOrder.filter { it in ui.goals }.forEach { goal ->
                val value = when (goal) {
                    Goal.READ -> ui.pages
                    Goal.MEANING -> ui.ayahs
                    Goal.MEMORIZE -> ui.minutes
                }
                MeasureCard(copy = copy, todayCopy = todayCopy, goal = goal, value = value, onStep = { up -> onStep(goal, up) })
            }
            if (Goal.MEMORIZE in ui.goals) {
                val known = ui.selection.known
                KnownRow(
                    title = copy.knownTitle,
                    value = if (known.isEmpty()) copy.knownNone else copy.knownCount(known.size),
                    onClick = tracked("measures_step_known_open") { knownOpen = true },
                )
            }
            Text(
                copy.measuresNote,
                style = QhTheme.type.label.copy(fontWeight = FontWeight.Normal),
                color = QhTheme.colors.inkTertiary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(horizontal = QhSpacing.x2),
            )
        }
    }
    if (knownOpen) {
        QhSheet(onDismiss = { knownOpen = false }) {
            // KnownStep scrolls itself (StepColumn); a second scroll around it measures it with infinite height and crashes.
            Box(Modifier.weight(1f, fill = false)) {
                KnownStep(copy = copy, planCopy = planCopy, ui = ui, onToggle = onToggleKnown, onAdd = onAddKnown)
            }
            Spacer(Modifier.height(QhSpacing.x2))
            QhButton(
                text = todayCopy.done,
                onClick = tracked("measures_step_known_open_2") { knownOpen = false },
                modifier = Modifier.fillMaxWidth().padding(horizontal = QhSpacing.screen),
                size = QhButtonSize.L,
            )
        }
    }
}

/**
 * The measures of the chosen [goals] and nothing else: no "What do you already know?" (the welcome for people who updated: their plan
 * exists and is not touched). The same cards as [MeasuresStep]; Memorize shows the "about N ayahs a day" line when [perDay] is known.
 */
@Composable
internal fun MeasureRows(
    copy: OnboardingCopy,
    todayCopy: TodayCopy,
    goals: Set<Goal>,
    pages: Int,
    ayahs: Int,
    minutes: Int,
    onStep: (Goal, Boolean) -> Unit,
    perDay: Int? = null,
) {
    Column(verticalArrangement = Arrangement.spacedBy(QhSpacing.x3)) {
        MeasureOrder.filter { it in goals }.forEach { goal ->
            val value = when (goal) {
                Goal.READ -> pages
                Goal.MEANING -> ayahs
                Goal.MEMORIZE -> minutes
            }
            MeasureCard(copy = copy, todayCopy = todayCopy, goal = goal, value = value, onStep = { up -> onStep(goal, up) }, perDay = if (goal == Goal.MEMORIZE) perDay else null)
        }
    }
}

@Composable
private fun MeasureCard(copy: OnboardingCopy, todayCopy: TodayCopy, goal: Goal, value: Int, onStep: (Boolean) -> Unit, perDay: Int? = null) {
    val colors = QhTheme.colors
    val label = when (goal) {
        Goal.READ -> copy.measureReadLabel
        Goal.MEANING -> copy.measureMeaningLabel
        Goal.MEMORIZE -> copy.measureMemorizeLabel
    }
    val icon = when (goal) {
        Goal.READ -> Icons.AutoMirrored.Rounded.MenuBook
        Goal.MEANING -> Icons.Rounded.FormatQuote
        Goal.MEMORIZE -> Icons.Rounded.School
    }
    val segments = when (goal) {
        Goal.READ -> copy.measureSegmentsRead
        Goal.MEANING -> copy.measureSegmentsMeaning
        Goal.MEMORIZE -> copy.measureSegmentsMemorize
    }
    // The value in green on the right is what is saved ("2 p.", "5 ayahs", "6 min"); the control picks the nearest amount.
    val line = when (goal) {
        Goal.READ -> copy.measureRead(value)
        Goal.MEANING -> copy.measureMeaning(value)
        Goal.MEMORIZE -> copy.measureMemorize(value)
    }.removePrefix("$label: ")
    val selected = segments.indices.minByOrNull { kotlin.math.abs(segments[it] - value) } ?: 0
    MockCard(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.size(36.dp).clip(RoundedCornerShape(11.dp)).background(colors.primaryContainer), contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = colors.primary, modifier = Modifier.size(20.dp))
            }
            Text(label, style = QhTheme.type.title2, color = colors.ink, modifier = Modifier.weight(1f))
            Text(line, style = QhTheme.type.title2, color = colors.primary)
        }
        Spacer(Modifier.height(12.dp))
        QhSegmentedControl(
            options = segments.map { it.toString() },
            selectedIndex = selected,
            onSelect = { index -> moveTo(goal, value, segments[index], onStep) },
        )
        if (perDay != null) {
            Spacer(Modifier.height(8.dp))
            Text(copy.perDayHint(perDay), style = QhTheme.type.callout, color = colors.primary)
        }
    }
}

/** Steps the measure along its scale until it reaches [target] (every amount of the control is a step of the scale). */
private fun moveTo(goal: Goal, from: Int, target: Int, onStep: (Boolean) -> Unit) {
    val steps = GoalMeasure.steps(goal)
    val a = steps.indexOfLast { it <= from }.coerceAtLeast(0)
    val b = steps.indexOf(target).takeIf { it >= 0 } ?: return
    if (b == a && steps[a] == from) return
    val up = b > a || (b == a && from < target)
    val count = kotlin.math.abs(b - a).coerceAtLeast(if (steps[a] != from) 1 else 0)
    repeat(count) { onStep(up) }
}

/** "What do you already know?" and its value; opens the list of surahs. */
@Composable
private fun KnownRow(title: String, value: String, onClick: () -> Unit) {
    val colors = QhTheme.colors
    MockCard(
        modifier = Modifier.semantics { role = Role.Button },
        onClick = onClick,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
    ) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 56.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(title, style = QhTheme.type.body, color = colors.ink, modifier = Modifier.weight(1f))
            Text(value, style = QhTheme.type.body, color = colors.inkSecondary)
        }
    }
}
