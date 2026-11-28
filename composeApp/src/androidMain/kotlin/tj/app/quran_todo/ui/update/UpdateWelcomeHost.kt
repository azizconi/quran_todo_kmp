package tj.app.quran_todo.ui.update

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.SwipeVertical
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.koin.compose.viewmodel.koinViewModel
import tj.app.quran_todo.common.i18n.LocalAppLanguage
import tj.app.quran_todo.ui.components.QhButton
import tj.app.quran_todo.ui.components.QhButtonVariant
import tj.app.quran_todo.ui.components.QhCard
import tj.app.quran_todo.ui.components.QhIconButton
import tj.app.quran_todo.ui.components.QhSwitchRow
import tj.app.quran_todo.ui.haptics.HapticKind
import tj.app.quran_todo.ui.haptics.LocalHaptics
import tj.app.quran_todo.ui.i18n.UpdateWelcomeCopy
import tj.app.quran_todo.ui.i18n.rememberConsentCopy
import tj.app.quran_todo.ui.i18n.rememberOnboardingCopy
import tj.app.quran_todo.ui.i18n.rememberSettingsCopy
import tj.app.quran_todo.ui.i18n.rememberTabsCopy
import tj.app.quran_todo.ui.i18n.rememberTodayCopy
import tj.app.quran_todo.ui.i18n.rememberUpdateWelcomeCopy
import tj.app.quran_todo.ui.motion.LocalReducedMotion
import tj.app.quran_todo.ui.motion.QhMotion
import tj.app.quran_todo.ui.motion.orSnap
import tj.app.quran_todo.ui.onboarding.ChoiceCard
import tj.app.quran_todo.ui.onboarding.FinishResult
import tj.app.quran_todo.ui.onboarding.GoalsStep
import tj.app.quran_todo.ui.onboarding.HideMiniTodayFontScale
import tj.app.quran_todo.ui.onboarding.MeasureRows
import tj.app.quran_todo.ui.onboarding.OnboardingStartup
import tj.app.quran_todo.ui.onboarding.ReadyPreview
import tj.app.quran_todo.ui.onboarding.StepColumn
import tj.app.quran_todo.ui.onboarding.StepHeader
import tj.app.quran_todo.ui.theme.QhSpacing
import tj.app.quran_todo.ui.theme.QhTheme
import tj.app.quran_todo.ui.today.Goal
import tj.app.quran_todo.ui.today.GoalMeasure
import tj.app.quran_todo.ui.today.TodayPrefs

/**
 * Whether the welcome is ahead in this launch: the decision of the start ([OnboardingStartup]) with the goals as stored now. Worked out once
 * (by `remember`) so that finishing the first run in this very session never raises it.
 */
internal fun updateWelcomePendingAtLaunch(todayPrefs: TodayPrefs): Boolean {
    val start = OnboardingStartup.current()
    val pending = UpdateWelcomeGate.pending(start.flags, goalsExplicit = todayPrefs.settings.value.storedGoals != null, launchGate = start.gate)
    // People who update come to read: the Quran is the first tab behind the welcome already (written once, never over a stored choice).
    if (pending) todayPrefs.defaultQuranFirst()
    return pending
}

/**
 * The welcome for people who updated (phase 5, A): four full-screen steps over [UpdateWelcomeViewModel], shown once, never on a new install.
 * [pending] is [updateWelcomePendingAtLaunch]; [suppressed] puts it off to the next launch (a link or the reminder opened the app).
 * "Keep as it is" on any step, the system back on the first step and anything else that closes it change nothing and mean the same.
 */
@Composable
fun UpdateWelcomeHost(pending: Boolean = false, atHome: Boolean = true, suppressed: Boolean = false) {
    var raised by rememberSaveable { mutableStateOf(false) }
    var visible by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(pending, atHome, suppressed) {
        if (pending && atHome && !suppressed && !raised) {
            delay(SettleMillis)
            raised = true
            visible = true
        }
    }
    if (visible) UpdateWelcomeDialog(onClose = { visible = false })
}

private const val SettleMillis = 600L
private const val StepMoveMillis = 380
private const val StepSlideFraction = 0.12f
private const val ReducedStepMillis = 150

@Composable
private fun UpdateWelcomeDialog(onClose: () -> Unit) {
    val viewModel = koinViewModel<UpdateWelcomeViewModel>()
    val ui by viewModel.ui.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) { viewModel.shown() }
    Dialog(
        onDismissRequest = {
            // The system back: a step back, and on the first step the welcome is closed as "keep as it is".
            if (!viewModel.back()) {
                viewModel.skip()
                onClose()
            }
        },
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false, dismissOnClickOutside = false),
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .background(QhTheme.colors.bg),
        ) {
            if (ui.loaded) UpdateWelcomeScreen(viewModel = viewModel, ui = ui, onClose = onClose)
        }
    }
}

@Composable
private fun UpdateWelcomeScreen(viewModel: UpdateWelcomeViewModel, ui: UpdateWelcomeUi, onClose: () -> Unit) {
    val language = LocalAppLanguage.current
    val copy = rememberUpdateWelcomeCopy(language)
    val onboarding = rememberOnboardingCopy(language)
    val settings = rememberSettingsCopy(language)
    val todayCopy = rememberTodayCopy()
    val tabsCopy = rememberTabsCopy()
    val consent = rememberConsentCopy(language)
    val reduced = LocalReducedMotion.current
    val haptics = LocalHaptics.current
    val scope = rememberCoroutineScope()
    var failed by remember { mutableStateOf(false) }
    val last = ui.step == UpdateWelcomeFlow.path.last()

    Column(
        Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        TopRow(
            showBack = ui.stepIndex > 0,
            count = ui.stepCount,
            index = ui.stepIndex,
            progressLabel = copy.stepOf(ui.stepIndex + 1, ui.stepCount),
            backLabel = settings.native.back,
            onBack = { viewModel.back() },
        )
        AnimatedContent(
            targetState = ui.step,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            transitionSpec = {
                if (reduced) {
                    fadeIn(tween(ReducedStepMillis)) togetherWith fadeOut(tween(ReducedStepMillis))
                } else {
                    // Shared axis X: the old step leaves toward the direction of travel, the new one arrives from it.
                    val direction = if (targetState.ordinal > initialState.ordinal) 1 else -1
                    (
                        fadeIn(tween(260, delayMillis = 60)) +
                            slideInHorizontally(tween(StepMoveMillis, easing = QhMotion.EmphasizedDecelerate)) { (it * StepSlideFraction).toInt() * direction }
                        ) togetherWith (
                        fadeOut(tween(140)) +
                            slideOutHorizontally(tween(StepMoveMillis, easing = QhMotion.Emphasized)) { -(it * StepSlideFraction).toInt() * direction }
                        )
                }
            },
            label = "update-welcome-step",
        ) { shown ->
            when (shown) {
                UpdateStep.Changes -> ChangesStep(copy)

                UpdateStep.Goals -> GoalsStep(
                    copy = onboarding,
                    goals = ui.goals,
                    onToggle = viewModel::toggleGoal,
                    title = copy.goalsTitle,
                    subtitle = copy.goalsHint,
                    extra = {
                        MeasureRows(
                            copy = onboarding,
                            todayCopy = todayCopy,
                            goals = ui.goals,
                            pages = ui.pages,
                            ayahs = ui.ayahs,
                            minutes = ui.minutes,
                            onStep = { goal, up -> stepMeasure(viewModel, ui, goal, up) },
                        )
                        // Memorize off with a plan in place: the cards go, the plan stays.
                        if (ui.showKeepPlanNote) Text(copy.keepPlanNote, style = QhTheme.type.callout, color = QhTheme.colors.inkSecondary)
                    },
                )

                UpdateStep.Screen -> ScreenStep(copy, ui, viewModel)

                UpdateStep.Ready -> ReadyStepContent(copy, onboarding.finishFailed.takeIf { failed }, ui, consent.toggle, consent.body, todayCopy, tabsCopy, viewModel)
            }
        }
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = QhSpacing.screen)
                .padding(top = QhSpacing.x3, bottom = QhSpacing.x4),
            verticalArrangement = Arrangement.spacedBy(QhSpacing.x2),
        ) {
            QhButton(
                text = if (last) copy.done else copy.next,
                onClick = {
                    if (last) {
                        failed = false
                        scope.launch {
                            when (viewModel.finish()) {
                                FinishResult.Done -> {
                                    haptics.perform(HapticKind.Success)
                                    onClose()
                                }
                                is FinishResult.Failed -> failed = true
                                FinishResult.Busy -> Unit
                            }
                        }
                    } else {
                        viewModel.next()
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = ui.canContinue,
                loading = ui.finishing,
                haptic = if (last) null else HapticKind.Step,
                maxLines = 2,
            )
            QhButton(
                text = copy.keepAsIs,
                onClick = {
                    viewModel.skip()
                    onClose()
                },
                modifier = Modifier.fillMaxWidth(),
                variant = QhButtonVariant.Ghost,
                maxLines = 2,
            )
        }
    }
}

/** One step of a stepper on the goals screen: the measure goes up or down one notch of its scale. */
private fun stepMeasure(viewModel: UpdateWelcomeViewModel, ui: UpdateWelcomeUi, goal: Goal, up: Boolean) {
    when (goal) {
        Goal.READ -> viewModel.setPages(if (up) GoalMeasure.stepUp(goal, ui.pages) else GoalMeasure.stepDown(goal, ui.pages))
        Goal.MEANING -> viewModel.setAyahs(if (up) GoalMeasure.stepUp(goal, ui.ayahs) else GoalMeasure.stepDown(goal, ui.ayahs))
        Goal.MEMORIZE -> viewModel.setMinutes(if (up) GoalMeasure.stepUp(goal, ui.minutes) else GoalMeasure.stepDown(goal, ui.minutes))
    }
}

// -- Steps -------------------------------------------------------------------------------------------------------------

/** Step 1: "What changed": three lines. */
@Composable
private fun ChangesStep(copy: UpdateWelcomeCopy) {
    val colors = QhTheme.colors
    val icons = listOf(Icons.Rounded.Dashboard, Icons.Rounded.Today, Icons.Rounded.SwipeVertical)
    StepColumn {
        Text(copy.changesTitle, style = QhTheme.type.headline, color = colors.ink, modifier = Modifier.semantics { heading() })
        copy.changesLines.forEachIndexed { index, line ->
            QhCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(QhSpacing.cardLarge)) {
                Row(horizontalArrangement = Arrangement.spacedBy(QhSpacing.x3), verticalAlignment = Alignment.Top) {
                    Icon(icons.getOrElse(index) { Icons.Rounded.Dashboard }, contentDescription = null, tint = colors.primary, modifier = Modifier.size(28.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(QhSpacing.x1)) {
                        Text(line.title, style = QhTheme.type.title1, color = colors.ink)
                        Text(line.body, style = QhTheme.type.callout, color = colors.inkSecondary)
                    }
                }
            }
        }
    }
}

/** Step 3: the main tab (Today or the Quran) and "Show Today". Without Today on the bar the Quran is the main tab. */
@Composable
private fun ScreenStep(copy: UpdateWelcomeCopy, ui: UpdateWelcomeUi, viewModel: UpdateWelcomeViewModel) {
    val colors = QhTheme.colors
    StepColumn {
        StepHeader(copy.screenTitle, copy.mainTabLabel)
        ChoiceCard(selected = ui.todayVisible && ui.todayFirst, enabled = ui.todayVisible, onClick = { viewModel.setTodayFirst(true) }) {
            Text(copy.tabToday, style = QhTheme.type.title1, color = colors.ink)
        }
        ChoiceCard(selected = !ui.todayVisible || !ui.todayFirst, onClick = { viewModel.setTodayFirst(false) }) {
            Text(copy.tabQuran, style = QhTheme.type.title1, color = colors.ink)
        }
        QhCard(contentPadding = PaddingValues(0.dp)) {
            QhSwitchRow(
                title = copy.showToday,
                checked = ui.todayVisible,
                // Showing or hiding a tab is a light action of the grammar: a tick.
                haptic = HapticKind.Tick,
                onCheckedChange = viewModel::setTodayVisible,
            )
        }
    }
}

/**
 * Step 4: the picture of the screen, the line about the translation (only when the migration changed it; "keep the previous one" only
 * where that edition is allowed), the honest line about the statistics with its switch off, and the one button below.
 */
@Composable
private fun ReadyStepContent(
    copy: UpdateWelcomeCopy,
    error: String?,
    ui: UpdateWelcomeUi,
    consentTitle: String,
    consentBody: String,
    todayCopy: tj.app.quran_todo.ui.i18n.TodayCopy,
    tabsCopy: tj.app.quran_todo.ui.i18n.TabsCopy,
    viewModel: UpdateWelcomeViewModel,
) {
    val colors = QhTheme.colors
    val showMini = LocalDensity.current.fontScale < HideMiniTodayFontScale
    StepColumn {
        StepHeader(copy.readyTitle, copy.readyHint)
        ReadyPreview(todayCopy = todayCopy, tabsCopy = tabsCopy, preview = ui.preview, todayVisible = ui.todayVisible, showMini = showMini)
        ui.translation?.let { offer ->
            QhCard(contentPadding = PaddingValues(0.dp)) {
                Column {
                    Text(
                        text = copy.translationNow(offer.newEditionName),
                        style = QhTheme.type.body,
                        color = colors.ink,
                        modifier = Modifier.padding(QhSpacing.cardLarge),
                    )
                    if (offer.canKeepPrevious) {
                        val previous = offer.previousEditionName ?: offer.previousKey.orEmpty()
                        QhSwitchRow(
                            title = copy.keepPrevious(previous),
                            checked = ui.keepPreviousTranslation,
                            onCheckedChange = viewModel::keepPreviousTranslation,
                        )
                    }
                }
            }
        }
        QhCard(contentPadding = PaddingValues(0.dp)) {
            QhSwitchRow(
                title = consentTitle,
                description = consentBody,
                checked = ui.analytics,
                onCheckedChange = viewModel::setAnalytics,
            )
        }
        if (error != null) Text(error, style = QhTheme.type.callout, color = colors.danger)
    }
}

// -- Top row -------------------------------------------------------------------------------------------------------------

/** A back arrow once there is a step to go back to, and the thin segmented progress bar (announced as "Step n of m"). */
@Composable
private fun TopRow(
    showBack: Boolean,
    count: Int,
    index: Int,
    progressLabel: String,
    backLabel: String,
    onBack: () -> Unit,
) {
    val colors = QhTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .height(56.dp)
            .padding(horizontal = QhSpacing.x1),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(SideSlot), contentAlignment = Alignment.CenterStart) {
            if (showBack) QhIconButton(icon = Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = backLabel, onClick = onBack, filled = false)
        }
        Row(
            Modifier
                .weight(1f)
                .padding(horizontal = QhSpacing.x2)
                .semantics(mergeDescendants = true) { contentDescription = progressLabel },
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            repeat(count) { segment ->
                val color by animateColorAsState(
                    targetValue = if (segment <= index) colors.primary else colors.surfaceStrong,
                    animationSpec = QhMotion.gentle<androidx.compose.ui.graphics.Color>().orSnap(),
                    label = "welcome-segment",
                )
                Box(
                    Modifier
                        .weight(1f)
                        .height(4.dp)
                        .clip(QhTheme.shapes.full)
                        .background(color),
                )
            }
        }
        Box(Modifier.width(SideSlot))
    }
}

private val SideSlot = 52.dp
