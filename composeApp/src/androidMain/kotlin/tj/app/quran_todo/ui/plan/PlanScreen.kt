package tj.app.quran_todo.ui.plan

import tj.app.quran_todo.ui.adaptive.readableWidth
import tj.app.quran_todo.common.analytics.trackedDismiss
import tj.app.quran_todo.common.analytics.tracked
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.TextButton
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import tj.app.quran_todo.ui.components.QhDialogButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.annotation.KoinExperimentalAPI
import tj.app.quran_todo.common.i18n.LocalAppLanguage
import tj.app.quran_todo.hifz.model.HifzScope
import tj.app.quran_todo.hifz.schedule.HifzConstants
import tj.app.quran_todo.ui.components.AyahWheel
import tj.app.quran_todo.ui.components.LocalToaster
import tj.app.quran_todo.ui.components.QhButton
import tj.app.quran_todo.ui.components.QhButtonSize
import tj.app.quran_todo.ui.components.QhButtonVariant
import tj.app.quran_todo.ui.components.QhCard
import tj.app.quran_todo.ui.components.QhChip
import tj.app.quran_todo.ui.components.QhIconButton
import tj.app.quran_todo.ui.components.QhLargeTopBar
import tj.app.quran_todo.ui.components.QhLinearProgress
import tj.app.quran_todo.ui.components.QhSectionHeader
import tj.app.quran_todo.ui.components.QhSegmentedControl
import tj.app.quran_todo.ui.components.QhSlider
import tj.app.quran_todo.ui.components.Skeleton
import tj.app.quran_todo.ui.states.StateKind
import tj.app.quran_todo.ui.states.StateScreen
import tj.app.quran_todo.ui.states.StateView
import tj.app.quran_todo.ui.undo.UndoBar
import tj.app.quran_todo.ui.undo.UndoKind
import tj.app.quran_todo.ui.undo.rememberUndoHandle
import tj.app.quran_todo.ui.components.ToastKind
import tj.app.quran_todo.ui.components.rememberQhTopBarState
import tj.app.quran_todo.ui.i18n.PlanCopy
import tj.app.quran_todo.ui.i18n.planCopy
import tj.app.quran_todo.ui.i18n.rememberPauseCopy
import tj.app.quran_todo.ui.lesson.formatDay
import tj.app.quran_todo.ui.motion.LocalReducedMotion
import tj.app.quran_todo.ui.motion.QhMotion
import tj.app.quran_todo.ui.motion.orSnap
import tj.app.quran_todo.ui.motion.pressable
import tj.app.quran_todo.ui.motion.rememberStaggerState
import tj.app.quran_todo.ui.motion.staggeredEnter
import tj.app.quran_todo.ui.theme.QhSpacing
import tj.app.quran_todo.ui.theme.QhTheme
import tj.app.quran_todo.ui.theme.tabular
import kotlin.math.roundToInt

/**
 * "My plan" (docs/redesign/PRODUCT_PLAN.md, 2.4 and 3.2): what is learned and in which order, the pace
 * (ayahs a day, or a date to finish by), the circle of the old, and a live forecast. The person edits a
 * draft; nothing changes until "Save" (an explicit button, because changing the queue restarts the plan's
 * clock and the forecast should not follow every accidental drag). Leaving with unsaved changes asks first.
 * "Delete the plan" (with a confirmation) keeps what is memorized.
 */
@OptIn(KoinExperimentalAPI::class)
@Composable
fun PlanScreen(onBack: () -> Unit) {
    val viewModel = koinViewModel<PlanViewModel>()
    val language = LocalAppLanguage.current
    val copy = remember(language) { planCopy(language) }
    val pauseCopy = rememberPauseCopy(language)
    val toaster = LocalToaster.current
    val latestOnBack by rememberUpdatedState(onBack)
    val latestCopy by rememberUpdatedState(copy)
    val latestPauseCopy by rememberUpdatedState(pauseCopy)

    LaunchedEffect(language) { viewModel.setLanguage(language) }
    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                PlanEvent.Saved -> {
                    toaster.show(latestCopy.savedToast, ToastKind.Success)
                    latestOnBack()
                }

                PlanEvent.Cleared -> {
                    toaster.show(latestCopy.deletedToast, ToastKind.Info)
                    latestOnBack()
                }

                PlanEvent.Failed -> toaster.show(latestCopy.saveFailed, ToastKind.Error)

                is PlanEvent.Paused -> toaster.show(latestPauseCopy.pausedToast(formatDay(event.untilEpochDay, language)), ToastKind.Success)

                PlanEvent.Resumed -> toaster.show(latestPauseCopy.resumedToast, ToastKind.Info)

                PlanEvent.PauseFailed -> toaster.show(latestPauseCopy.failed, ToastKind.Error)
            }
        }
    }

    val ui by viewModel.ui.collectAsStateWithLifecycle()
    // A surah taken off the queue goes at once; "Undo" puts it back in the same place (movement no. 29).
    val undo = rememberUndoHandle<PlanRemoval>(
        UndoKind.PLAN_SURAH,
        onRestore = { removal ->
            viewModel.add(removal.surah)
            viewModel.move(viewModel.ui.value.draft.queue.lastIndex, removal.index)
        },
    )
    val removeSurah: (Int) -> Unit = { surah ->
        val index = ui.draft.queue.indexOf(surah)
        viewModel.remove(surah)
        if (index >= 0) undo.offer(PlanRemoval(surah, index, ui.catalog.firstOrNull { it.number == surah }?.name ?: "$surah"))
    }
    var askDelete by rememberSaveable { mutableStateOf(false) }
    var askUnsaved by rememberSaveable { mutableStateOf(false) }
    var pickDate by rememberSaveable { mutableStateOf(false) }
    var addSurah by rememberSaveable { mutableStateOf(false) }
    // The pause (task F2b): its sheet and the question before "Continue now".
    val pause by viewModel.pause.collectAsStateWithLifecycle()
    var pauseSheet by rememberSaveable { mutableStateOf(false) }
    var askResume by rememberSaveable { mutableStateOf(false) }

    // A plan that exists is saved at once, a moment after the last change (no grey «Save»); a new plan is made with «Create».
    val autoSave = ui.loaded && ui.hasSavedPlan
    LaunchedEffect(autoSave, ui.draft) {
        if (autoSave && ui.dirty && ui.canSave) {
            delay(AutoSaveMillis)
            viewModel.save(silent = true)
        }
    }
    // Leaving with an invalid draft (or a new plan that was not created) asks first; a valid change of a saved plan is saved on the way out.
    val asksBeforeLeaving = ui.edited && (!ui.hasSavedPlan || (ui.dirty && !ui.canSave))
    val leave = {
        if (asksBeforeLeaving) {
            askUnsaved = true
        } else {
            if (autoSave && ui.dirty && ui.canSave) viewModel.save(silent = true)
            onBack()
        }
    }
    BackHandler(enabled = ui.edited) { leave() }

    val density = LocalDensity.current
    val scrollState = rememberScrollState()
    val topBarState = rememberQhTopBarState(scrollState)
    val stagger = rememberStaggerState(ready = ui.loaded)
    val statusBarTop = WindowInsets.statusBars.getTop(density)
    val estimatedBarPx = statusBarTop + with(density) {
        (56.dp + QhTheme.type.display.lineHeight.toDp() + QhSpacing.x2).roundToPx()
    }
    var expandedBarPx by remember { mutableIntStateOf(estimatedBarPx) }
    val listTopPadding = with(density) { expandedBarPx.toDp() } + QhSpacing.x2
    val navigationBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    // The save bar is its own row under the content (not laid over it): the content ends where the bar begins at any font size.
    Column(Modifier.fillMaxSize().background(QhTheme.colors.bg)) {
    Box(Modifier.weight(1f).fillMaxWidth()) {
        if (ui.loaded) {
            PlanContent(
                ui = ui,
                copy = copy,
                viewModel = viewModel,
                scrollState = scrollState,
                topPadding = listTopPadding,
                bottomPadding = QhSpacing.x6,
                stagger = stagger,
                onPickDate = { pickDate = true },
                onAddSurah = { addSurah = true },
                onRemoveSurah = removeSurah,
                onDelete = { askDelete = true },
                pause = pause,
                pauseCopy = pauseCopy,
                onPause = { pauseSheet = true },
                onResume = { askResume = true },
            )
        }
        UndoBar(
            handle = undo,
            kind = UndoKind.PLAN_SURAH,
            modifier = Modifier.align(Alignment.BottomCenter),
            itemName = { it.name },
            bottom = QhSpacing.x2,
        )
        QhLargeTopBar(
            title = copy.title,
            state = topBarState,
            modifier = Modifier.onSizeChanged { size ->
                // Only an unscrolled bar is fully expanded.
                if (scrollState.value == 0) expandedBarPx = size.height
            },
            navigation = {
                QhIconButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = copy.back,
                    onClick = tracked("plan_screen_leave") { leave() },
                    filled = false,
                )
            },
        )
    }
        if (!ui.hasSavedPlan) SaveBar(
            copy = copy,
            enabled = ui.loaded && ui.canSave && ui.dirty,
            creating = !ui.hasSavedPlan,
            onSave = viewModel::save,
            navigationBottom = navigationBottom,
        )
    }

    if (pickDate) {
        TargetDateDialog(
            initialDay = ui.draft.targetDay ?: ui.suggestedTarget,
            today = ui.today,
            copy = copy,
            onPick = viewModel::setTarget,
            onDismiss = { pickDate = false },
        )
    }
    if (addSurah) {
        AddSurahSheet(
            catalog = ui.catalog,
            inQueue = ui.draft.queue.toSet(),
            copy = copy,
            onAdd = viewModel::add,
            onDismiss = { addSurah = false },
        )
    }
    if (pauseSheet) {
        PauseSheet(
            pause = pause?.takeIf { ui.today in it },
            today = ui.today,
            copy = pauseCopy,
            onConfirm = { days ->
                pauseSheet = false
                viewModel.pausePlan(days)
            },
            onDismiss = { pauseSheet = false },
        )
    }
    if (askResume) {
        AlertDialog(
            onDismissRequest = trackedDismiss("plan_resume_dialog", { askResume = false }),
            containerColor = QhTheme.colors.surface,
            title = { Text(pauseCopy.resumeTitle, style = QhTheme.type.title1, color = QhTheme.colors.ink) },
            text = { Text(pauseCopy.resumeBody, style = QhTheme.type.body, color = QhTheme.colors.inkSecondary) },
            confirmButton = {
                QhDialogButton(text = pauseCopy.resumeConfirm, color = QhTheme.colors.primary, onClick = tracked("plan_screen_ask_resume") {
                    askResume = false
                    viewModel.resumePlan()
                })
            },
            dismissButton = {
                QhDialogButton(text = pauseCopy.cancel, color = QhTheme.colors.inkSecondary, onClick = tracked("plan_screen_ask_resume_2") { askResume = false })
            },
        )
    }
    if (askDelete) {
        AlertDialog(
            onDismissRequest = trackedDismiss("plan_delete_dialog", { askDelete = false }),
            containerColor = QhTheme.colors.surface,
            title = { Text(copy.deleteTitle, style = QhTheme.type.title1, color = QhTheme.colors.ink) },
            text = { Text(copy.deleteBody, style = QhTheme.type.body, color = QhTheme.colors.inkSecondary) },
            confirmButton = {
                QhDialogButton(text = copy.deleteConfirm, color = QhTheme.colors.danger, onClick = tracked("plan_screen_ask_delete") {
                        askDelete = false
                        viewModel.clear()
                    })
            },
            dismissButton = {
                QhDialogButton(text = copy.cancel, color = QhTheme.colors.primary, onClick = tracked("plan_screen_ask_delete_2") { askDelete = false })
            },
        )
    }
    if (askUnsaved) {
        // "Save" and "Don't save" are the two buttons; tapping outside or back keeps editing.
        AlertDialog(
            onDismissRequest = trackedDismiss("plan_unsaved_dialog", { askUnsaved = false }),
            containerColor = QhTheme.colors.surface,
            title = { Text(copy.unsavedTitle, style = QhTheme.type.title1, color = QhTheme.colors.ink) },
            text = { Text(copy.unsavedBody, style = QhTheme.type.body, color = QhTheme.colors.inkSecondary) },
            confirmButton = {
                QhDialogButton(text = copy.save, color = QhTheme.colors.primary, onClick = tracked("plan_screen_ask_unsaved") {
                        askUnsaved = false
                        if (ui.canSave) viewModel.save()
                    }, enabled = ui.canSave)
            },
            dismissButton = {
                QhDialogButton(text = copy.discard, color = QhTheme.colors.danger, onClick = tracked("plan_screen_ask_unsaved_2") {
                        askUnsaved = false
                        onBack()
                    })
            },
        )
    }
}

@Composable
private fun PlanContent(
    ui: PlanUi,
    copy: PlanCopy,
    viewModel: PlanViewModel,
    scrollState: androidx.compose.foundation.ScrollState,
    topPadding: Dp,
    bottomPadding: Dp,
    stagger: tj.app.quran_todo.ui.motion.StaggerState,
    onPickDate: () -> Unit,
    onAddSurah: () -> Unit,
    onRemoveSurah: (Int) -> Unit,
    onDelete: () -> Unit,
    pause: tj.app.quran_todo.hifz.model.PlanPause?,
    pauseCopy: tj.app.quran_todo.ui.i18n.PauseCopy,
    onPause: () -> Unit,
    onResume: () -> Unit,
) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .readableWidth()
            .padding(top = topPadding, bottom = bottomPadding)
            .padding(horizontal = QhSpacing.screen),
        verticalArrangement = Arrangement.spacedBy(QhSpacing.section),
    ) {
        PlanSection(copy.sectionWhat, Modifier.staggeredEnter(0, stagger)) {
            WhatSection(ui, copy, viewModel, onAddSurah, onRemoveSurah)
        }
        PlanSection(copy.sectionPace, Modifier.staggeredEnter(1, stagger)) {
            PaceSection(ui, copy, viewModel, onPickDate)
        }
        PlanSection(copy.sectionOld, Modifier.staggeredEnter(2, stagger)) {
            OldSection(ui, copy, viewModel)
        }
        PlanSection(copy.repeatsPerPart, Modifier.staggeredEnter(3, stagger)) {
            RepeatsSection()
        }
        PlanSection(copy.sectionForecast, Modifier.staggeredEnter(4, stagger)) {
            ForecastSection(ui, copy)
        }
        // "Pause" (task F2b): a row of its own, outside "Save": setting or ending a pause is an action, not a draft edit.
        if (ui.hasSavedPlan || pause != null) {
            PauseSection(
                pause = pause,
                today = ui.today,
                copy = pauseCopy,
                onPause = onPause,
                onExtend = onPause,
                onResume = onResume,
                modifier = Modifier.staggeredEnter(4, stagger),
            )
        }
        if (ui.hasSavedPlan) {
            TextButton(
                onClick = tracked("plan_content_delete", onDelete),
                modifier = Modifier.align(Alignment.CenterHorizontally).staggeredEnter(5, stagger),
                colors = ButtonDefaults.textButtonColors(contentColor = QhTheme.colors.danger),
            ) {
                Text(copy.delete, style = QhTheme.type.title2)
            }
        }
    }
}

/** A titled card: an overline header, then the card with its content. */
@Composable
private fun PlanSection(title: String, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Column(modifier.fillMaxWidth()) {
        QhSectionHeader(title)
        Spacer(Modifier.height(QhSpacing.x2))
        QhCard(contentPadding = PaddingValues(QhSpacing.card)) {
            Column(
                Modifier.fillMaxWidth().animateContentSize(QhMotion.gentle<androidx.compose.ui.unit.IntSize>().orSnap()),
                verticalArrangement = Arrangement.spacedBy(QhSpacing.x3),
            ) { content() }
        }
    }
}

// -- What I learn ---------------------------------------------------------------------------------

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WhatSection(ui: PlanUi, copy: PlanCopy, viewModel: PlanViewModel, onAddSurah: () -> Unit, onRemoveSurah: (Int) -> Unit) {
    val colors = QhTheme.colors
    val draft = ui.draft
    var expanded by rememberSaveable { mutableStateOf(false) }

    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(QhSpacing.x2),
        verticalArrangement = Arrangement.spacedBy(QhSpacing.x1),
    ) {
        listOf(
            HifzScope.JUZ_30 to copy.scopeJuz30,
            HifzScope.JUZ_29 to copy.scopeJuz29,
            HifzScope.FROM_START to copy.scopeFromStart,
            HifzScope.CUSTOM to copy.scopeCustom,
        ).forEach { (scope, label) ->
            QhChip(label = label, selected = draft.scope == scope, onClick = tracked("what_section_select_scope") { viewModel.selectScope(scope) })
        }
    }
    val description = when (draft.scope) {
        HifzScope.JUZ_30 -> copy.describeJuz30
        HifzScope.JUZ_29 -> copy.describeJuz29
        HifzScope.FROM_START -> copy.describeFromStart
        HifzScope.CUSTOM -> copy.describeCustom
    }
    Column {
        Text(description, style = QhTheme.type.callout, color = colors.inkSecondary)
        if (ui.queue.isNotEmpty()) {
            Text(
                text = copy.scopeInfo(draft.queue.distinct().size, PlanMath.total(draft.queue)),
                style = QhTheme.type.callout,
                color = colors.inkSecondary,
            )
        }
    }
    if (ui.queue.isEmpty()) {
        // The state "Plan, empty": the drawing of the rehal and "Make a plan" (it opens the list of surahs).
        StateView(StateScreen.PLAN, StateKind.EMPTY) { onAddSurah() }
    } else {
        SurahQueue(
            rows = ui.queue,
            editable = draft.isCustom,
            copy = copy,
            expanded = expanded,
            onMove = viewModel::move,
            onRemove = onRemoveSurah,
        )
        if (!draft.isCustom && ui.queue.size > FoldLimit) {
            // A preset is long (up to 114 rows): fold it, one tap shows all of it.
            Row(
                Modifier
                    .fillMaxWidth()
                    .pressable(onClick = tracked("what_section_expanded") { expanded = !expanded })
                    .padding(vertical = QhSpacing.x2),
                horizontalArrangement = Arrangement.spacedBy(QhSpacing.x2, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = null,
                    tint = colors.primary,
                    modifier = Modifier.size(QhSpacing.iconBar),
                )
                Text(
                    text = if (expanded) copy.showLess else copy.showAll(ui.queue.size),
                    style = QhTheme.type.title2,
                    color = colors.primary,
                )
            }
        }
    }
    if (draft.isCustom) {
        QhButton(
            text = copy.addSurah,
            onClick = tracked("what_section_add_surah", onAddSurah),
            modifier = Modifier.fillMaxWidth(),
            variant = QhButtonVariant.Tonal,
            size = QhButtonSize.M,
            icon = Icons.Rounded.Add,
        )
    } else {
        QhButton(
            text = copy.editOrder,
            onClick = tracked("what_section_edit_order", viewModel::editOrder),
            modifier = Modifier.fillMaxWidth(),
            variant = QhButtonVariant.Tonal,
            size = QhButtonSize.M,
            icon = Icons.Rounded.Edit,
        )
    }
}

/** A queue of up to this many rows is shown whole. */
private const val FoldLimit = 6

// -- Pace -----------------------------------------------------------------------------------------

@Composable
private fun PaceSection(ui: PlanUi, copy: PlanCopy, viewModel: PlanViewModel, onPickDate: () -> Unit) {
    val colors = QhTheme.colors
    val type = QhTheme.type
    val draft = ui.draft
    QhSegmentedControl(
        options = listOf(copy.modePerDay, copy.modeByDate),
        selectedIndex = if (draft.mode == PaceMode.PerDay) 0 else 1,
        onSelect = { viewModel.setMode(if (it == 0) PaceMode.PerDay else PaceMode.ByDate) },
    )
    when (draft.mode) {
        PaceMode.PerDay -> AyahWheel(
            label = copy.perDayLabel,
            minimum = HifzConstants.DAILY_NEW_MIN,
            maximum = HifzConstants.DAILY_NEW_MAX,
            value = draft.perDay,
            onValueChange = viewModel::setPerDay,
            modifier = Modifier.fillMaxWidth(),
        )

        PaceMode.ByDate -> {
            val target = draft.targetDay ?: ui.suggestedTarget
            Row(
                Modifier
                    .fillMaxWidth()
                    .pressable(onClick = tracked("pace_section_pick_date", onPickDate), shape = QhTheme.shapes.md)
                    .background(colors.surfaceMuted, QhTheme.shapes.md)
                    .padding(horizontal = QhSpacing.card, vertical = QhSpacing.x3)
                    .semantics(mergeDescendants = true) {
                        contentDescription = "${copy.finishBy}: ${copy.dateLabel(target, ui.today)}"
                    },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(QhSpacing.x3),
            ) {
                Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = colors.primary, modifier = Modifier.size(QhSpacing.iconBar))
                Text(copy.finishBy, style = type.callout, color = colors.inkSecondary, modifier = Modifier.weight(1f))
                Text(copy.dateLabel(target, ui.today), style = type.title2.tabular(), color = colors.primary)
            }
            val summary = ui.summary
            summary?.requiredPerDay?.let { required ->
                Text(
                    text = copy.needPerDay(required.coerceAtLeast(1)),
                    style = type.title2,
                    color = if (summary.tooFast) colors.due else colors.ink,
                )
            }
            if (summary != null && summary.tooFast) {
                Warning(copy.tooFast(summary.requiredPerDay ?: HifzConstants.DAILY_NEW_MAX))
            }
        }
    }
    // The time of one day's new passage, in the minutes the lesson counts.
    ui.estimate?.let { estimate ->
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(QhSpacing.x2)) {
            Icon(Icons.Rounded.Schedule, contentDescription = null, tint = colors.inkSecondary, modifier = Modifier.size(QhSpacing.iconInline))
            Text(copy.minutesPerDay(estimate.minutes), style = type.callout.tabular(), color = colors.inkSecondary)
        }
        if (estimate.overBudget) Warning(copy.longLesson(estimate.minutes))
    }
}

/** A soft warning: a warning icon and a line in the "due" color. Not a red error: the plan can still be saved. */
@Composable
private fun Warning(text: String) {
    val colors = QhTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .background(colors.dueContainer, QhTheme.shapes.md)
            .padding(QhSpacing.x3),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(QhSpacing.x2),
    ) {
        Icon(Icons.Rounded.Warning, contentDescription = null, tint = colors.due, modifier = Modifier.size(QhSpacing.iconInline))
        Text(text, style = QhTheme.type.callout, color = colors.ink)
    }
}

// -- The circle of the old ------------------------------------------------------------------------

@Composable
private fun OldSection(ui: PlanUi, copy: PlanCopy, viewModel: PlanViewModel) {
    val colors = QhTheme.colors
    val days = ui.draft.manzilDays
    Text(copy.oldTitle(days), style = QhTheme.type.title2, color = colors.ink)
    QhSlider(
        value = days.toFloat(),
        onValueChange = { viewModel.setManzilDays(it.roundToInt()) },
        valueRange = HifzConstants.MANZIL_DAYS_MIN.toFloat()..HifzConstants.MANZIL_DAYS_MAX.toFloat(),
        steps = HifzConstants.MANZIL_DAYS_MAX - HifzConstants.MANZIL_DAYS_MIN - 1,
        modifier = Modifier.semantics { contentDescription = copy.oldTitle(days) },
        element = "manzil_days_slider",
    )
    val pages = ui.oldPagesPerDay
    val minutes = ui.oldMinutesPerDay
    // "≈ 1,5 pages a day · ≈ 12 minutes a day": the size of the portion and what it costs.
    Text(
        // Minutes, not a fraction of a page: «≈ 1 min a day», never «0.1 pages».
        text = when {
            pages == null -> copy.oldNone
            minutes != null -> copy.minutesPerDay(minutes.coerceAtLeast(1))
            pages >= 1f -> copy.oldPages(pages)
            else -> copy.minutesPerDay(1)
        },
        style = QhTheme.type.callout.tabular(),
        color = QhTheme.colors.inkSecondary,
    )
    // A long day of the old circle: only a hint and a chip that moves the slider; nothing is saved by it.
    ui.oldHint?.let { hint ->
        Column(
            Modifier
                .fillMaxWidth()
                .background(colors.surfaceMuted, QhTheme.shapes.md)
                .padding(QhSpacing.x3),
            verticalArrangement = Arrangement.spacedBy(QhSpacing.x3),
        ) {
            Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(QhSpacing.x2)) {
                Icon(Icons.Rounded.Schedule, contentDescription = null, tint = colors.inkSecondary, modifier = Modifier.size(QhSpacing.iconInline))
                Text(
                    text = copy.oldHint(hint.minutesPerDay, hint.suggestedDays, hint.suggestedMinutes),
                    style = QhTheme.type.callout,
                    color = colors.ink,
                )
            }
            QhButton(
                text = copy.daysLabel(hint.suggestedDays),
                onClick = tracked("old_section_apply_suggested_manzil_days", viewModel::applySuggestedManzilDays),
                variant = QhButtonVariant.Tonal,
                size = QhButtonSize.S,
                modifier = Modifier.semantics { contentDescription = copy.oldSetDays(hint.suggestedDays) },
            )
        }
    }
}

// -- Repeats per part -----------------------------------------------------------------------------

/** «Repeats per part: 3 / 5 / 10» — the lesson's own setting, written at once (it is not part of the plan draft). */
@Composable
private fun RepeatsSection() {
    val prefs = org.koin.compose.koinInject<tj.app.quran_todo.ui.state.UiPrefs>()
    val value by prefs.lessonReadRepeats.collectAsStateWithLifecycle()
    val options = tj.app.quran_todo.ui.lesson.NewSteps.READ_REPEAT_OPTIONS
    QhSegmentedControl(
        options = options.map { it.toString() },
        selectedIndex = options.indexOf(value).coerceAtLeast(0),
        onSelect = { prefs.setLessonReadRepeats(options[it]) },
    )
}

// -- Forecast -------------------------------------------------------------------------------------

@Composable
private fun ForecastSection(ui: PlanUi, copy: PlanCopy) {
    val colors = QhTheme.colors
    val type = QhTheme.type
    val summary = ui.summary
    if (summary == null) {
        Skeleton(Modifier.fillMaxWidth(0.6f).height(28.dp))
        Skeleton(Modifier.fillMaxWidth(0.4f).height(18.dp))
        return
    }
    val reduced = LocalReducedMotion.current
    val headline = when (val h = summary.headline) {
        ForecastHeadline.Empty -> copy.forecastEmpty
        ForecastHeadline.Finished -> copy.finished
        is ForecastHeadline.FinishOn -> copy.finishOn(h.epochDay, ui.today)
    }
    AnimatedContent(
        targetState = headline,
        transitionSpec = {
            if (reduced) {
                androidx.compose.animation.EnterTransition.None togetherWith androidx.compose.animation.ExitTransition.None
            } else {
                fadeIn(androidx.compose.animation.core.tween(QhMotion.Short)) togetherWith fadeOut(androidx.compose.animation.core.tween(QhMotion.Instant))
            }
        },
        label = "forecast-headline",
    ) { text ->
        Text(text, style = type.title1, color = colors.ink)
    }
    if (summary.headline !is ForecastHeadline.Empty) {
        if (summary.totalAyahs > 0) {
            QhLinearProgress(
                progress = (summary.totalAyahs - summary.remainingAyahs).toFloat() / summary.totalAyahs,
                modifier = Modifier.semantics {
                    contentDescription = copy.remaining(summary.remainingAyahs, summary.totalAyahs)
                },
            )
            Text(copy.remaining(summary.remainingAyahs, summary.totalAyahs), style = type.callout.tabular(), color = colors.inkSecondary)
        }
        summary.requiredPerDay?.let { required ->
            if (summary.remainingAyahs > 0) {
                Text(copy.needPerDay(required.coerceAtLeast(1)), style = type.title2, color = colors.ink)
            }
        }
        if (summary.behindAyahs > 0) {
            Text(copy.behind(summary.behindAyahs), style = type.title2, color = colors.due)
        }
    }
}

// -- Save bar -------------------------------------------------------------------------------------

/** The button that saves the plan, pinned to the bottom over a soft fade of the page color. */
@Composable
private fun SaveBar(
    copy: PlanCopy,
    enabled: Boolean,
    creating: Boolean,
    onSave: () -> Unit,
    navigationBottom: Dp,
    modifier: Modifier = Modifier,
) {
    val colors = QhTheme.colors
    Box(
        modifier
            .fillMaxWidth()
            .background(colors.bg)
            .drawBehind { drawRect(colors.hairline, topLeft = Offset.Zero, size = androidx.compose.ui.geometry.Size(size.width, 1.dp.toPx())) }
            .padding(start = QhSpacing.screen, end = QhSpacing.screen, top = QhSpacing.x3, bottom = navigationBottom + QhSpacing.x3),
    ) {
        QhButton(
            text = if (creating) copy.create else copy.save,
            onClick = tracked("save_bar_save", onSave),
            modifier = Modifier.fillMaxWidth(),
            enabled = enabled,
        )
    }
}

private const val AutoSaveMillis = 700L

/** A surah taken off the queue of the plan and where it stood. */
private data class PlanRemoval(val surah: Int, val index: Int, val name: String)
