package tj.app.quran_todo.ui.onboarding

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import tj.app.quran_todo.ui.components.QhButton
import tj.app.quran_todo.ui.components.QhButtonSize
import tj.app.quran_todo.ui.components.QhButtonVariant
import tj.app.quran_todo.ui.components.QhCard
import tj.app.quran_todo.ui.haptics.HapticKind
import tj.app.quran_todo.ui.haptics.LocalHaptics
import tj.app.quran_todo.ui.i18n.OnboardingCopy
import tj.app.quran_todo.ui.i18n.PlanCopy
import tj.app.quran_todo.ui.i18n.TodayCopy
import tj.app.quran_todo.ui.motion.LocalReducedMotion
import tj.app.quran_todo.ui.motion.QhMotion
import tj.app.quran_todo.ui.plan.AddSurahSheet
import tj.app.quran_todo.ui.settings.ValueStepper
import tj.app.quran_todo.ui.theme.QhSpacing
import tj.app.quran_todo.ui.theme.QhTheme
import tj.app.quran_todo.ui.today.Goal
import tj.app.quran_todo.ui.today.GoalMeasure

/** The rows of the step in the one order of the goals on every screen ([Goal.displayOrder]: Memorize first, it has the menu under it). */
private val MeasureOrder = Goal.displayOrder

/**
 * Step 3 (phase 4): how much a day, one stepper per chosen goal (pages, ayahs, minutes, on the scales of [GoalMeasure]). Under the minutes:
 * "about N new ayahs a day" and the menu "What to learn" (Juz Amma by default, Juz Tabarak, from the start, own surahs). This is the
 * place of the old preset step; "Choose surahs" opens the search sheet and the chosen order is kept.
 */
@Composable
internal fun MeasuresStep(
    copy: OnboardingCopy,
    planCopy: PlanCopy,
    todayCopy: TodayCopy,
    ui: OnboardingUi,
    onStep: (Goal, Boolean) -> Unit,
    onChoosePreset: (PresetChoice) -> Unit,
    onAddCustom: (Int) -> Unit,
    onRemoveCustom: (Int) -> Unit,
) {
    var adding by rememberSaveable { mutableStateOf(false) }
    StepColumn {
        StepHeader(copy.measuresTitle, copy.measuresSubtitle)
        MeasureOrder.filter { it in ui.goals }.forEach { goal ->
            val value = when (goal) {
                Goal.READ -> ui.pages
                Goal.MEANING -> ui.ayahs
                Goal.MEMORIZE -> ui.minutes
            }
            QhCard(contentPadding = PaddingValues(horizontal = QhSpacing.cardLarge, vertical = QhSpacing.x3)) {
                MeasureRow(copy = copy, todayCopy = todayCopy, goal = goal, value = value, onStep = { up -> onStep(goal, up) })
                if (goal == Goal.MEMORIZE) {
                    PerDayHint(copy = copy, perDay = ui.perDayForMinutes)
                    WhatToLearn(
                        copy = copy,
                        planCopy = planCopy,
                        ui = ui,
                        onChoose = { preset ->
                            onChoosePreset(preset)
                            // An empty own list has nothing to show yet: the search opens at once.
                            if (preset == PresetChoice.Custom && ui.selection.customQueue.isEmpty()) adding = true
                        },
                        onAdd = { adding = true },
                        onRemove = onRemoveCustom,
                    )
                }
            }
        }
    }
    if (adding) {
        AddSurahSheet(
            catalog = ui.catalog,
            inQueue = ui.selection.customQueue.toSet(),
            copy = planCopy,
            onAdd = onAddCustom,
            onDismiss = { adding = false },
        )
    }
}

/**
 * The measures of the chosen [goals] and nothing else: no "What to learn" (the welcome for people who updated: their plan exists and is
 * not touched). The same rows, the same steppers as [MeasuresStep]; Memorize shows the "about N ayahs a day" line when [perDay] is known.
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
    MeasureOrder.filter { it in goals }.forEach { goal ->
        val value = when (goal) {
            Goal.READ -> pages
            Goal.MEANING -> ayahs
            Goal.MEMORIZE -> minutes
        }
        QhCard(contentPadding = PaddingValues(horizontal = QhSpacing.cardLarge, vertical = QhSpacing.x3)) {
            MeasureRow(copy = copy, todayCopy = todayCopy, goal = goal, value = value, onStep = { up -> onStep(goal, up) })
            if (goal == Goal.MEMORIZE && perDay != null) PerDayHint(copy = copy, perDay = perDay)
        }
    }
}

@Composable
private fun MeasureRow(copy: OnboardingCopy, todayCopy: TodayCopy, goal: Goal, value: Int, onStep: (Boolean) -> Unit) {
    val colors = QhTheme.colors
    val label = when (goal) {
        Goal.READ -> copy.measureReadLabel
        Goal.MEANING -> copy.measureMeaningLabel
        Goal.MEMORIZE -> copy.measureMemorizeLabel
    }
    // The unit is what is left of "Read: 2 p." after the label and the number (the number itself rolls in the stepper).
    val line = when (goal) {
        Goal.READ -> copy.measureRead(value)
        Goal.MEANING -> copy.measureMeaning(value)
        Goal.MEMORIZE -> copy.measureMemorize(value)
    }
    val unit = line.removePrefix("$label: ").removePrefix(value.toString()).trim()
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(label, style = QhTheme.type.title2, color = colors.ink)
            // Minutes carry their unit under the number in the stepper: not twice.
            if (unit.isNotEmpty() && goal != Goal.MEMORIZE) Text(unit, style = QhTheme.type.callout, color = colors.inkSecondary)
        }
        ValueStepper(
            value = value,
            onDecrease = { onStep(false) },
            onIncrease = { onStep(true) },
            canDecrease = !GoalMeasure.atBottom(goal, value),
            canIncrease = !GoalMeasure.atTop(goal, value),
            // Spoken: the value the button leads to ("Less: Memorize: 5 min"), the same as in the goals sheet.
            decreaseLabel = todayCopy.stepperDescription(up = false, goal = goal, value = GoalMeasure.stepDown(goal, value)),
            increaseLabel = todayCopy.stepperDescription(up = true, goal = goal, value = GoalMeasure.stepUp(goal, value)),
            unit = if (goal == Goal.MEMORIZE) todayCopy.minutesUnit else null,
        )
    }
}

/** "≈ 5 new ayahs a day" under the minutes; its number changes with a crossfade. Nothing until it is counted. */
@Composable
private fun PerDayHint(copy: OnboardingCopy, perDay: Int?) {
    val reduced = LocalReducedMotion.current
    val fade = if (reduced) 150 else QhMotion.Short
    // Keeps the last number while the line leaves.
    var last by rememberSaveable { mutableStateOf(0) }
    perDay?.let { last = it }
    AnimatedVisibility(
        visible = perDay != null,
        enter = if (reduced) fadeIn(tween(150)) else fadeIn(QhMotion.gentle()) + expandVertically(QhMotion.gentle()),
        exit = if (reduced) fadeOut(tween(150)) else fadeOut(tween(QhMotion.Short)) + shrinkVertically(QhMotion.gentle()),
    ) {
        AnimatedContent(
            targetState = last,
            transitionSpec = { fadeIn(tween(fade)) togetherWith fadeOut(tween(fade)) },
            label = "per-day-hint",
        ) { shown ->
            Text(
                text = copy.perDayHint(shown),
                style = QhTheme.type.callout,
                color = QhTheme.colors.primary,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = QhSpacing.x1),
            )
        }
    }
}

/** The menu "What to learn" of the goal Memorize, and under it the own list when "Choose surahs" is picked. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun WhatToLearn(
    copy: OnboardingCopy,
    planCopy: PlanCopy,
    ui: OnboardingUi,
    onChoose: (PresetChoice) -> Unit,
    onAdd: () -> Unit,
    onRemove: (Int) -> Unit,
) {
    val reduced = LocalReducedMotion.current
    val haptics = LocalHaptics.current
    var expanded by rememberSaveable { mutableStateOf(false) }
    val selected = ui.selection.preset ?: PresetChoice.JuzAmma
    fun title(preset: PresetChoice) = when (preset) {
        PresetChoice.JuzAmma -> copy.presetJuzAmma
        PresetChoice.JuzTabarak -> copy.presetJuzTabarak
        PresetChoice.FromStart -> copy.presetFromStart
        PresetChoice.Custom -> copy.presetChoose
    }
    Column(
        Modifier
            .fillMaxWidth()
            .padding(top = QhSpacing.x3),
        verticalArrangement = Arrangement.spacedBy(QhSpacing.x3),
    ) {
        ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
            OutlinedTextField(
                value = title(selected),
                onValueChange = {},
                readOnly = true,
                // The name of a list may be long ("Juz Amma (from the end)"): it wraps, it is never cut.
                singleLine = false,
                maxLines = 3,
                label = { Text(copy.whatToLearnTitle) },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                modifier = Modifier
                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    .fillMaxWidth(),
            )
            ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                PresetChoice.entries.forEach { preset ->
                    DropdownMenuItem(
                        text = { Text(title(preset)) },
                        onClick = {
                            haptics.perform(HapticKind.Segment)
                            expanded = false
                            onChoose(preset)
                        },
                    )
                }
            }
        }
        AnimatedVisibility(
            visible = selected == PresetChoice.Custom,
            enter = if (reduced) fadeIn(tween(150)) else expandVertically(QhMotion.gentle()) + fadeIn(QhMotion.gentle()),
            exit = if (reduced) fadeOut(tween(150)) else shrinkVertically(QhMotion.gentle()) + fadeOut(QhMotion.gentle()),
        ) {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(QhSpacing.x3)) {
                if (ui.selection.customQueue.isNotEmpty()) {
                    Text(copy.customOrderHint, style = QhTheme.type.callout, color = QhTheme.colors.inkSecondary)
                    FlowRow(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(QhSpacing.x2),
                        verticalArrangement = Arrangement.spacedBy(QhSpacing.x2),
                    ) {
                        ui.selection.customQueue.forEachIndexed { index, surah ->
                            val name = ui.surahName(surah) ?: surah.toString()
                            RemovableChip(label = "${index + 1}. $name", removeLabel = copy.remove(name), onRemove = { onRemove(surah) })
                        }
                    }
                } else {
                    Text(copy.customEmpty, style = QhTheme.type.callout, color = QhTheme.colors.inkSecondary)
                }
                QhButton(
                    text = planCopy.addSurah,
                    onClick = onAdd,
                    modifier = Modifier.fillMaxWidth(),
                    variant = QhButtonVariant.Tonal,
                    size = QhButtonSize.M,
                    icon = Icons.Rounded.Add,
                )
            }
        }
    }
}
