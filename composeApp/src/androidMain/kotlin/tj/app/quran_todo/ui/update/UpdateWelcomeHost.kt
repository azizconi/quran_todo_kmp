package tj.app.quran_todo.ui.update

import tj.app.quran_todo.ui.adaptive.readableWidth
import tj.app.quran_todo.common.analytics.tracked
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import kotlinx.coroutines.CoroutineScope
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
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
import tj.app.quran_todo.ui.components.QhIconButton
import tj.app.quran_todo.ui.haptics.HapticKind
import tj.app.quran_todo.ui.haptics.LocalHaptics
import tj.app.quran_todo.ui.i18n.UpdateWelcomeCopy
import tj.app.quran_todo.ui.i18n.rememberOnboardingCopy
import tj.app.quran_todo.ui.i18n.rememberSettingsCopy
import tj.app.quran_todo.ui.i18n.rememberTabsCopy
import tj.app.quran_todo.ui.i18n.rememberTodayCopy
import tj.app.quran_todo.ui.i18n.rememberUpdateWelcomeCopy
import tj.app.quran_todo.ui.ink.InkMotion
import tj.app.quran_todo.ui.ink.InkSize
import tj.app.quran_todo.ui.motion.LocalReducedMotion
import tj.app.quran_todo.ui.motion.QhMotion
import tj.app.quran_todo.ui.motion.orSnap
import tj.app.quran_todo.ui.onboarding.FinishResult
import tj.app.quran_todo.ui.onboarding.OnboardingStartup
import tj.app.quran_todo.ui.theme.QhSpacing
import tj.app.quran_todo.ui.theme.QhTheme
import tj.app.quran_todo.ui.today.TodayPrefs
import kotlin.math.abs
import kotlin.math.max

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
 * The welcome for people who updated (phase 5, A; W2): a swipeable carousel of short looping demos of what is new (one page each, nothing
 * advances by itself), then the goals, the first tab and a ready page, over [UpdateWelcomeViewModel]; shown once, never on a new install.
 * [pending] is [updateWelcomePendingAtLaunch]; [suppressed] puts it off to the next launch (a link or the reminder opened the app).
 * "Keep as it is" on any page, the system back on the first page and anything else that closes it change nothing and mean the same.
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

/** The demo pages. */
private val Demos = UpdateDemos.all

/** The moves of the welcome that both the dialog (system back) and the screen (buttons) need. */
private class WelcomeNav(
    val viewModel: UpdateWelcomeViewModel,
    val pager: PagerState,
    val scope: CoroutineScope,
    val reduced: Boolean,
) {
    private val onDemos get() = viewModel.ui.value.step == UpdateStep.Changes

    private fun scrollTo(page: Int) {
        scope.launch {
            if (reduced) pager.scrollToPage(page) else pager.animateScrollToPage(page, animationSpec = spring(dampingRatio = 0.9f, stiffness = 320f))
        }
    }

    /** One page back; false on the first page of all. */
    fun back(): Boolean {
        if (onDemos && pager.currentPage > 0) {
            scrollTo(pager.currentPage - 1)
            return true
        }
        return viewModel.back()
    }

    /** One page forward. */
    fun next() {
        if (onDemos && pager.currentPage < Demos.lastIndex) scrollTo(pager.currentPage + 1) else viewModel.next()
    }
}

@Composable
private fun UpdateWelcomeDialog(onClose: () -> Unit) {
    val viewModel = koinViewModel<UpdateWelcomeViewModel>()
    val ui by viewModel.ui.collectAsStateWithLifecycle()
    val pager = rememberPagerState { Demos.size }
    val scope = rememberCoroutineScope()
    val reduced = LocalReducedMotion.current
    val nav = remember(viewModel, pager, scope, reduced) { WelcomeNav(viewModel, pager, scope, reduced) }
    LaunchedEffect(viewModel) { viewModel.shown() }
    Dialog(
        onDismissRequest = {
            // The system back: a page back, and on the first page the welcome is closed as "keep as it is".
            if (!nav.back()) {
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
            if (ui.loaded) UpdateWelcomeScreen(viewModel = viewModel, ui = ui, nav = nav, onClose = onClose)
        }
    }
}

@Composable
private fun UpdateWelcomeScreen(viewModel: UpdateWelcomeViewModel, ui: UpdateWelcomeUi, nav: WelcomeNav, onClose: () -> Unit) {
    val language = LocalAppLanguage.current
    val copy = rememberUpdateWelcomeCopy(language)
    val onboarding = rememberOnboardingCopy(language)
    val settings = rememberSettingsCopy(language)
    val todayCopy = rememberTodayCopy()
    val tabsCopy = rememberTabsCopy()
    val reduced = LocalReducedMotion.current
    val haptics = LocalHaptics.current
    val scope = rememberCoroutineScope()
    var failed by remember { mutableStateOf(false) }
    val last = ui.step == UpdateWelcomeFlow.path.last()
    val onDemos = ui.step == UpdateStep.Changes
    // One row of dots for the whole welcome: the demos, then goals, tab and ready.
    val pageCount = Demos.size + UpdateWelcomeFlow.count - 1
    val pageIndex = if (onDemos) nav.pager.currentPage else Demos.size + ui.stepIndex - 1

    Column(
        Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        TopRow(
            showBack = pageIndex > 0,
            count = pageCount,
            index = pageIndex,
            progressLabel = copy.stepOf(pageIndex + 1, pageCount),
            backLabel = settings.native.back,
            closeLabel = copy.keepAsIs,
            onBack = { nav.back() },
            onClose = {
                viewModel.skip()
                onClose()
            },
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
                    // Shared axis X: the old page leaves toward the direction of travel, the new one arrives from it.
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
                UpdateStep.Changes -> DemoCarousel(copy = copy, pager = nav.pager, visible = shown == ui.step)

                UpdateStep.Goals -> GoalsPage(
                    copy = copy,
                    onboarding = onboarding,
                    todayCopy = todayCopy,
                    ui = ui,
                    onToggle = viewModel::toggleGoal,
                    onStep = { goal, up -> stepMeasure(viewModel, ui, goal, up) },
                )

                UpdateStep.Screen -> ScreenPage(copy, tabsCopy, ui, viewModel)

                UpdateStep.Ready -> ReadyPage(copy, onboarding, onboarding.finishFailed.takeIf { failed }, ui, todayCopy, tabsCopy, viewModel)
            }
        }
        Column(
            Modifier
                .readableWidth()
                .padding(horizontal = QhSpacing.screen)
                .padding(top = QhSpacing.x2, bottom = QhSpacing.x3),
            verticalArrangement = Arrangement.spacedBy(QhSpacing.x3),
        ) {
            QhButton(
                text = if (last) copy.done else copy.next,
                onClick = tracked("update_welcome_screen_failed") {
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
                        nav.next()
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
                onClick = tracked("update_welcome_screen_skip") {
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
private fun stepMeasure(viewModel: UpdateWelcomeViewModel, ui: UpdateWelcomeUi, goal: tj.app.quran_todo.ui.today.Goal, up: Boolean) {
    val gm = tj.app.quran_todo.ui.today.GoalMeasure
    when (goal) {
        tj.app.quran_todo.ui.today.Goal.READ -> viewModel.setPages(if (up) gm.stepUp(goal, ui.pages) else gm.stepDown(goal, ui.pages))
        tj.app.quran_todo.ui.today.Goal.MEANING -> viewModel.setAyahs(if (up) gm.stepUp(goal, ui.ayahs) else gm.stepDown(goal, ui.ayahs))
        tj.app.quran_todo.ui.today.Goal.MEMORIZE -> viewModel.setMinutes(if (up) gm.stepUp(goal, ui.minutes) else gm.stepDown(goal, ui.minutes))
    }
}

// -- The carousel of demos -----------------------------------------------------------------------------------------------

/** How much of the height the picture takes at the sizes of text: 45% and a bit, smaller from a font scale of 1.5, none from 2.0. */
private fun pictureHeight(available: Dp, fontScale: Float): Dp? = when (InkMotion.sizeFor(fontScale)) {
    InkSize.FULL -> available.coerceIn(210.dp, 420.dp)
    InkSize.COMPACT_64 -> 130.dp
    InkSize.HIDDEN -> null
}

@Composable
private fun DemoCarousel(copy: UpdateWelcomeCopy, pager: PagerState, visible: Boolean) {
    val reduced = LocalReducedMotion.current
    val fontScale = LocalDensity.current.fontScale
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val height = pictureHeight(maxHeight - 190.dp, fontScale)
        HorizontalPager(state = pager, modifier = Modifier.fillMaxSize(), beyondViewportPageCount = 1) { page ->
            val demo = Demos[page]
            val words = copy.demo(demo)
            // How far this page is from the middle (-1 on the left, 1 on the right); the picture travels a little faster than the text.
            fun offset() = (page - pager.currentPage) - pager.currentPageOffsetFraction
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .readableWidth()
                    .padding(horizontal = QhSpacing.screen)
                    .padding(top = QhSpacing.x2, bottom = QhSpacing.x4),
                verticalArrangement = Arrangement.spacedBy(QhSpacing.x5),
            ) {
                if (height != null) {
                    val scene = remember(demo) { sceneOf(demo) }
                    run {
                        DemoPicture(
                            demo = demo,
                            active = visible && pager.currentPage == page,
                            description = words.spoken,
                            anchorBottom = demo != UpdateDemo.OFFLINE,
                            modifier = Modifier
                                .height(height)
                                .graphicsLayer {
                                    if (!reduced) {
                                        translationX = offset() * size.width * 0.16f
                                        alpha = (1f - abs(offset()) * 0.5f).coerceIn(0f, 1f)
                                    }
                                },
                            scene = scene,
                        )
                    }
                }
                Column(
                    Modifier
                        .fillMaxWidth()
                        .graphicsLayer { alpha = if (reduced) 1f else (1f - abs(offset()) * 1.4f).coerceIn(0f, 1f) },
                    verticalArrangement = Arrangement.spacedBy(QhSpacing.x2),
                ) {
                    Text(copy.whatsNew, style = QhTheme.type.callout, color = QhTheme.colors.primary)
                    Text(
                        words.title,
                        style = QhTheme.type.headline,
                        color = QhTheme.colors.ink,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(words.caption, style = QhTheme.type.body, color = QhTheme.colors.inkSecondary)
                }
            }
        }
    }
}

// -- Top row -------------------------------------------------------------------------------------------------------------

/** A back arrow once there is a page to go back to, and the dots of the pages (announced as "Page n of m"). */
@Composable
private fun TopRow(
    showBack: Boolean,
    count: Int,
    index: Int,
    progressLabel: String,
    backLabel: String,
    closeLabel: String,
    onBack: () -> Unit,
    onClose: () -> Unit,
) {
    val colors = QhTheme.colors
    Row(
        Modifier
            .readableWidth()
            .height(56.dp)
            .padding(horizontal = QhSpacing.x1),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(SideSlot), contentAlignment = Alignment.CenterStart) {
            if (showBack) QhIconButton(icon = Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = backLabel, onClick = tracked("top_row_back", onBack), filled = false)
        }
        Row(
            Modifier
                .weight(1f)
                .padding(horizontal = QhSpacing.x2)
                .semantics(mergeDescendants = true) { contentDescription = progressLabel },
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            repeat(count) { dot ->
                val width by animateDpAsState(
                    targetValue = if (dot == index) 20.dp else 7.dp,
                    animationSpec = QhMotion.snappy<Dp>().orSnap(),
                    label = "welcome-dot-width",
                )
                val color by animateColorAsState(
                    targetValue = if (dot == index) colors.primary else if (dot < index) colors.primary.copy(alpha = 0.4f) else colors.surfaceStrong,
                    animationSpec = QhMotion.gentle<androidx.compose.ui.graphics.Color>().orSnap(),
                    label = "welcome-dot",
                )
                Box(
                    Modifier
                        .width(width)
                        .height(7.dp)
                        .clip(QhTheme.shapes.full)
                        .background(color),
                )
            }
        }
        Box(Modifier.width(SideSlot), contentAlignment = Alignment.CenterEnd) {
            QhIconButton(icon = Icons.Rounded.Close, contentDescription = closeLabel, onClick = tracked("top_row_close", onClose), filled = false)
        }
    }
}

private val SideSlot = 52.dp
