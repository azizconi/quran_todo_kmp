package tj.app.quran_todo.ui.today

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import tj.app.quran_todo.common.i18n.LocalAppLanguage
import tj.app.quran_todo.ui.components.QhCard
import tj.app.quran_todo.ui.components.QhRowDivider
import tj.app.quran_todo.ui.components.QhSheet
import tj.app.quran_todo.ui.components.QhSwitchRow
import tj.app.quran_todo.ui.haptics.HapticKind
import tj.app.quran_todo.ui.i18n.TodayCopy
import tj.app.quran_todo.ui.i18n.rememberA11yCopy
import tj.app.quran_todo.ui.motion.pressable
import tj.app.quran_todo.ui.settings.ValueStepper
import tj.app.quran_todo.ui.theme.QhSpacing
import tj.app.quran_todo.ui.theme.QhTheme

/**
 * "My goals" as a sheet (tap on the goal strip): per goal a switch and a stepper; Memorize shows "Lesson ≈ N min" and "Change plan"
 * instead of a stepper. Turning a goal off never erases anything (the footer says so).
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
internal fun GoalsSheet(
    ui: TodayUi,
    copy: TodayCopy,
    viewModel: TodayViewModel,
    onChangePlan: () -> Unit,
    onOpenMyGoals: () -> Unit,
    onDismiss: () -> Unit,
) {
    QhSheet(onDismiss = onDismiss) {
        Column(Modifier.verticalScroll(rememberScrollState())) {
            Text(copy.myGoalsTitle, style = QhTheme.type.headline, color = QhTheme.colors.ink)
            Spacer(Modifier.height(QhSpacing.x4))
            GoalsForm(ui = ui, copy = copy, viewModel = viewModel, onChangePlan = {
                onDismiss()
                onChangePlan()
            })
            Spacer(Modifier.height(QhSpacing.x3))
            LinkRow(title = copy.myGoalsScreenTitle, onClick = {
                onDismiss()
                onOpenMyGoals()
            })
        }
    }
}

/** A text row with a chevron: at least 48 dp high. */
@Composable
internal fun LinkRow(title: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = QhTheme.colors
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = QhSpacing.minTouch)
            .pressable(onClick = onClick, role = Role.Button)
            .padding(horizontal = QhSpacing.x1),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(title, style = QhTheme.type.callout, color = colors.primary, modifier = Modifier.weight(1f))
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = colors.inkTertiary)
    }
}

/**
 * The goals form shared by the sheet and `MyGoalsScreen`: a card of rows (switch + stepper per goal) and the footer
 * [TodayCopy.goalsFooter].
 */
@Composable
internal fun GoalsForm(
    ui: TodayUi,
    copy: TodayCopy,
    viewModel: TodayViewModel,
    onChangePlan: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val a11y = rememberA11yCopy(LocalAppLanguage.current)
    val colors = QhTheme.colors
    Column(modifier.fillMaxWidth()) {
        QhCard(contentPadding = PaddingValues(0.dp)) {
            val noPlan = ui.strip.rings.firstOrNull { it.goal == Goal.MEMORIZE }?.state == RingState.NO_PLAN
            GoalRings.Order.forEachIndexed { index, goal ->
                if (index > 0) QhRowDivider(startIndent = QhSpacing.x4)
                val enabled = goal in ui.goals.enabled
                val lessonMinutes = ui.strip.rings.firstOrNull { it.goal == Goal.MEMORIZE }?.target?.takeIf { it > 0 } ?: ui.goals.minutes
                val description: String? = when (goal) {
                    Goal.READ -> copy.pagesPerDay(ui.goals.pages)
                    Goal.MEANING -> copy.ayahsPerDay(ui.goals.ayahs)
                    Goal.MEMORIZE -> if (noPlan) null else copy.lessonMinutes(lessonMinutes)
                }
                Column {
                    QhSwitchRow(
                        title = copy.goalName(goal),
                        description = description,
                        checked = enabled,
                        onCheckedChange = { viewModel.setGoalEnabled(goal, it) },
                    )
                    when {
                        !enabled -> Unit
                        goal == Goal.MEMORIZE -> Row(
                            Modifier
                                .fillMaxWidth()
                                .heightIn(min = QhSpacing.minTouch)
                                .pressable(onClick = onChangePlan, role = Role.Button)
                                .padding(horizontal = QhSpacing.x4),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("${if (noPlan) copy.makePlan else copy.changePlan} ›", style = QhTheme.type.callout, color = colors.primary)
                        }
                        else -> Row(
                            Modifier
                                .fillMaxWidth()
                                .padding(start = QhSpacing.x4, end = QhSpacing.x4, bottom = QhSpacing.x2),
                            horizontalArrangement = Arrangement.End,
                        ) {
                            val value = if (goal == Goal.READ) ui.goals.pages else ui.goals.ayahs
                            val min = if (goal == Goal.READ) GoalMeasure.PAGES_MIN else GoalMeasure.AYAHS_MIN
                            val max = if (goal == Goal.READ) GoalMeasure.PAGES_MAX else GoalMeasure.AYAHS_MAX
                            val set: (Int) -> Unit = if (goal == Goal.READ) viewModel::setPages else viewModel::setAyahs
                            ValueStepper(
                                value = value,
                                onDecrease = { set((value - 1).coerceAtLeast(min)) },
                                onIncrease = { set((value + 1).coerceAtMost(max)) },
                                canDecrease = value > min,
                                canIncrease = value < max,
                                decreaseLabel = a11y.wheelLess,
                                increaseLabel = a11y.wheelMore,
                            )
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(QhSpacing.x2))
        Text(
            text = copy.goalsFooter,
            style = QhTheme.type.callout,
            color = colors.inkSecondary,
            modifier = Modifier.padding(horizontal = QhSpacing.x2),
        )
    }
}
