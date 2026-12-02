package tj.app.quran_todo.ui.today

import tj.app.quran_todo.common.analytics.tracked
import tj.app.quran_todo.common.analytics.trackedValue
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import tj.app.quran_todo.common.i18n.LocalAppLanguage
import tj.app.quran_todo.ui.components.QhCard
import tj.app.quran_todo.ui.components.QhRowDivider
import tj.app.quran_todo.ui.components.QhSheet
import tj.app.quran_todo.ui.components.QhSwitchRow
import tj.app.quran_todo.ui.i18n.TodayCopy
import tj.app.quran_todo.ui.i18n.planCopy
import tj.app.quran_todo.ui.motion.pressable
import tj.app.quran_todo.ui.settings.ValueStepper
import tj.app.quran_todo.ui.theme.QhSpacing
import tj.app.quran_todo.ui.theme.QhTheme

/** The analytics `source` of a change made in the goals sheet. */
internal const val SourceGoalsSheet = "goals_sheet"

/**
 * "My goals" as a sheet (tap on the goal strip): first a summary (per goal the measure, today's value and the path), "Edit" in the top
 * row switches to the form with a switch and a stepper per goal. Turning a goal off never erases anything (the footer says so).
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
internal fun GoalsSheet(
    ui: TodayUi,
    copy: TodayCopy,
    viewModel: TodayViewModel,
    onChangePlan: () -> Unit,
    onOpenMyGoals: () -> Unit,
    onMakeKhatm: () -> Unit,
    onDismiss: () -> Unit,
) {
    var editing by rememberSaveable { mutableStateOf(false) }
    QhSheet(onDismiss = onDismiss) {
        Column(Modifier.verticalScroll(rememberScrollState())) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(copy.myGoalsTitle, style = QhTheme.type.headline, color = QhTheme.colors.ink, modifier = Modifier.weight(1f))
                Box(
                    Modifier
                        .heightIn(min = QhSpacing.minTouch)
                        .pressable(onClick = tracked("goals_sheet_editing") { editing = !editing }, role = Role.Button, shape = QhTheme.shapes.full)
                        .padding(horizontal = QhSpacing.x3),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(if (editing) copy.done else copy.goalsEdit, style = QhTheme.type.title2, color = QhTheme.colors.primary)
                }
            }
            Spacer(Modifier.height(QhSpacing.x4))
            val changePlan = {
                onDismiss()
                onChangePlan()
            }
            if (editing) {
                GoalsForm(ui = ui, copy = copy, viewModel = viewModel, source = SourceGoalsSheet, onChangePlan = changePlan)
            } else {
                GoalsSummary(
                    ui = ui,
                    copy = copy,
                    viewModel = viewModel,
                    onChangePlan = changePlan,
                    onMakeKhatm = {
                        onDismiss()
                        onMakeKhatm()
                    },
                )
            }
            Spacer(Modifier.height(QhSpacing.x3))
            LinkRow(title = copy.myGoalsScreenTitle, onClick = tracked("goals_sheet_dismiss") {
                onDismiss()
                onOpenMyGoals()
            })
        }
    }
}

/** The summary of the sheet: per enabled goal the measure of the day, today's value and the path. */
@Composable
private fun GoalsSummary(
    ui: TodayUi,
    copy: TodayCopy,
    viewModel: TodayViewModel,
    onChangePlan: () -> Unit,
    onMakeKhatm: () -> Unit,
) {
    val colors = QhTheme.colors
    val goals = Goal.displayOrder.filter { it in ui.goals.enabled }
    if (goals.isEmpty()) {
        Text(copy.goalsFooter, style = QhTheme.type.callout, color = colors.inkSecondary, modifier = Modifier.padding(horizontal = QhSpacing.x2))
        return
    }
    QhCard(contentPadding = PaddingValues(0.dp)) {
        goals.forEachIndexed { index, goal ->
            if (index > 0) QhRowDivider(startIndent = QhSpacing.x4)
            val ring = ui.strip.rings.firstOrNull { it.goal == goal }
            val measure = when (goal) {
                Goal.READ -> ui.goals.pages
                Goal.MEANING -> ui.goals.ayahs
                Goal.MEMORIZE -> ui.memorize.minutes
            }
            val path = pathLine(goal, ui, copy)
            Column(Modifier.fillMaxWidth().padding(horizontal = QhSpacing.x4, vertical = QhSpacing.x3)) {
                Text(copy.goalName(goal), style = QhTheme.type.title2, color = colors.ink)
                Spacer(Modifier.height(QhSpacing.x1))
                SummaryLine(copy.goalMeasureCaption, copy.measureLine(goal, measure))
                if (ring != null) SummaryLine(copy.goalTodayCaption, copy.ringValue(ring))
                if (path != null) SummaryLine(copy.goalPathCaption, path)
                if (goal == Goal.READ && ui.paths[Goal.READ] is GoalPathUi.WholeQuran) {
                    LinkLine("${copy.pathMakeKhatm} ›", tracked("goals_make_khatm", onMakeKhatm))
                }
                if (goal == Goal.MEMORIZE) {
                    // The summary only reads: the stepper lives in the form behind "Edit".
                    MemorizeMeasureRow(ui = ui, copy = copy, viewModel = viewModel, source = SourceGoalsSheet, onChangePlan = onChangePlan, readOnly = true)
                }
            }
        }
    }
}

@Composable
private fun SummaryLine(caption: String, value: String) {
    val colors = QhTheme.colors
    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), horizontalArrangement = Arrangement.spacedBy(QhSpacing.x2)) {
        Text(caption, style = QhTheme.type.callout, color = colors.inkTertiary, modifier = Modifier.weight(0.38f))
        Text(value, style = QhTheme.type.callout, color = colors.ink, modifier = Modifier.weight(0.62f))
    }
}

/** The line of the path of [goal] ("Left 120 p., about 2 months"), null while there is nothing to say. */
@Composable
internal fun pathLine(goal: Goal, ui: TodayUi, copy: TodayCopy): String? {
    val language = LocalAppLanguage.current
    return when (val path = ui.paths[goal]) {
        null -> null
        is GoalPathUi.Khatm -> copy.pathKhatm(path.pagesLeft, path.daysLeft)
        is GoalPathUi.WholeQuran -> copy.pathWholeQuran(path.daysAtPace, ui.goals.pages)
        is GoalPathUi.Meaning -> copy.pathMeaning(path.percent)
        is GoalPathUi.Memorize -> {
            val date = path.finishEpochDay?.let { planCopy(language).dateLabel(it, ui.today) }
            copy.pathMemorize(path.covered, path.total, date)
        }
        GoalPathUi.NoPlan -> copy.pathNoPlan
    }
}

/**
 * The measure line of Memorize (phase 4, decision 6): a plan without a date has a stepper of minutes and "about N new ayahs a day";
 * a plan with a date says "By date: N ayahs a day" and a link to the plan; without a plan the link makes one.
 */
@Composable
internal fun MemorizeMeasureRow(
    ui: TodayUi,
    copy: TodayCopy,
    viewModel: TodayViewModel,
    source: String,
    onChangePlan: () -> Unit,
    modifier: Modifier = Modifier,
    /** The summary shows "about N new ayahs a day" without the stepper (the form behind "Edit" has it). */
    readOnly: Boolean = false,
) {
    val colors = QhTheme.colors
    val memorize = ui.memorize
    Column(modifier.fillMaxWidth()) {
        when {
            memorize.noPlan -> LinkLine("${copy.makePlan} ›", tracked("goals_make_plan", onChangePlan))
            memorize.dateMode -> {
                val perDay = memorize.perDay
                val line = if (perDay != null) "${copy.byDatePerDay(perDay)} · ${copy.changePlanLink} ›" else "${copy.changePlanLink} ›"
                LinkLine(line, tracked("goals_change_plan", onChangePlan))
            }
            else -> Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(QhSpacing.x3),
            ) {
                val perDay = memorize.perDay
                Text(
                    text = if (perDay != null) copy.newPerDay(perDay) else copy.measureLine(Goal.MEMORIZE, memorize.minutes),
                    style = QhTheme.type.callout,
                    color = colors.inkSecondary,
                    modifier = Modifier.weight(1f),
                )
                if (!readOnly) MeasureStepper(Goal.MEMORIZE, memorize.minutes, copy, viewModel, source)
            }
        }
    }
}

@Composable
private fun LinkLine(text: String, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = QhSpacing.minTouch)
            .pressable(onClick = onClick, role = Role.Button),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text, style = QhTheme.type.callout, color = QhTheme.colors.primary)
    }
}

/** A stepper along the scale of the measure of [goal] ([GoalMeasure.stepUp] / [GoalMeasure.stepDown]). */
@Composable
internal fun MeasureStepper(goal: Goal, value: Int, copy: TodayCopy, viewModel: TodayViewModel, source: String) {
    val down = GoalMeasure.stepDown(goal, value)
    val up = GoalMeasure.stepUp(goal, value)
    ValueStepper(
        value = value,
        onDecrease = { viewModel.stepMeasure(goal, false, source) },
        onIncrease = { viewModel.stepMeasure(goal, true, source) },
        canDecrease = down != value,
        canIncrease = up != value,
        // The spoken label names the value the button leads to (the same on every screen that has this stepper).
        decreaseLabel = copy.stepperDescription(false, goal, down),
        increaseLabel = copy.stepperDescription(true, goal, up),
        unit = if (goal == Goal.MEMORIZE) copy.minutesUnit else null,
        element = "goal_${goal.name.lowercase()}_measure",
    )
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
 * [TodayCopy.goalsFooter]. [source] is the analytics place of the edits; [pathAsFooter] puts the path of each goal under its row.
 */
@Composable
internal fun GoalsForm(
    ui: TodayUi,
    copy: TodayCopy,
    viewModel: TodayViewModel,
    source: String,
    onChangePlan: () -> Unit,
    modifier: Modifier = Modifier,
    pathAsFooter: Boolean = false,
) {
    val colors = QhTheme.colors
    Column(modifier.fillMaxWidth()) {
        QhCard(contentPadding = PaddingValues(0.dp)) {
            Goal.displayOrder.forEachIndexed { index, goal ->
                if (index > 0) QhRowDivider(startIndent = QhSpacing.x4)
                val enabled = goal in ui.goals.enabled
                val description: String? = when (goal) {
                    Goal.READ -> copy.pagesPerDay(ui.goals.pages)
                    Goal.MEANING -> copy.ayahsPerDay(ui.goals.ayahs)
                    Goal.MEMORIZE -> if (ui.memorize.noPlan) null else copy.lessonMinutes(ui.memorize.minutes)
                }
                val path = if (pathAsFooter && enabled) pathLine(goal, ui, copy) else null
                Column {
                    QhSwitchRow(
                        title = copy.goalName(goal),
                        description = description,
                        checked = enabled,
                        onCheckedChange = trackedValue("goals_form_set_goal_enabled") { viewModel.setGoalEnabled(goal, it, source) },
                    )
                    when {
                        !enabled -> Unit
                        goal == Goal.MEMORIZE -> MemorizeMeasureRow(
                            ui = ui,
                            copy = copy,
                            viewModel = viewModel,
                            source = source,
                            onChangePlan = onChangePlan,
                            modifier = Modifier.padding(horizontal = QhSpacing.x4),
                        )
                        else -> Row(
                            Modifier
                                .fillMaxWidth()
                                .padding(start = QhSpacing.x4, end = QhSpacing.x4, bottom = QhSpacing.x2),
                            horizontalArrangement = Arrangement.End,
                        ) {
                            MeasureStepper(goal, if (goal == Goal.READ) ui.goals.pages else ui.goals.ayahs, copy, viewModel, source)
                        }
                    }
                    if (path != null) {
                        Text(
                            text = path,
                            style = QhTheme.type.callout,
                            color = colors.inkSecondary,
                            modifier = Modifier.padding(start = QhSpacing.x4, end = QhSpacing.x4, bottom = QhSpacing.x3),
                        )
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
