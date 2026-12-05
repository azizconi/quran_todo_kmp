package tj.app.quran_todo.ui.onboarding

import tj.app.quran_todo.ui.adaptive.readableWidth
import tj.app.quran_todo.common.analytics.tracked
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import tj.app.quran_todo.ui.haptics.HapticKind
import tj.app.quran_todo.ui.haptics.LocalHaptics
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.launch
import kotlin.math.abs
import tj.app.quran_todo.common.i18n.LocalAppLanguage
import tj.app.quran_todo.common.i18n.LocalAppLanguageSetter
import tj.app.quran_todo.ui.components.DotSpinner
import tj.app.quran_todo.ui.components.LocalToaster
import tj.app.quran_todo.ui.components.QhButton
import tj.app.quran_todo.ui.components.QhButtonSize
import tj.app.quran_todo.ui.components.QhButtonVariant
import tj.app.quran_todo.ui.components.QhIconButton
import tj.app.quran_todo.ui.components.ToastKind
import tj.app.quran_todo.ui.components.softShadow
import tj.app.quran_todo.ui.i18n.planCopy
import tj.app.quran_todo.ui.i18n.rememberOnboardingCopy
import tj.app.quran_todo.ui.today.Goal
import tj.app.quran_todo.ui.i18n.rememberSettingsCopy
import tj.app.quran_todo.ui.i18n.rememberTabsCopy
import tj.app.quran_todo.ui.i18n.rememberTodayCopy
import tj.app.quran_todo.ui.i18n.rememberTrustCopy
import tj.app.quran_todo.ui.motion.LocalReducedMotion
import tj.app.quran_todo.ui.motion.QhMotion
import tj.app.quran_todo.ui.motion.orSnap
import tj.app.quran_todo.ui.motion.pressable
import tj.app.quran_todo.ui.theme.QhSpacing
import tj.app.quran_todo.ui.theme.QhTheme

/**
 * The first run (onboarding v2): five screens - the language, the text size on a live ayah, what to learn, how much, the plan - one
 * question at a time, in a shared-axis transition. The pages also move with a horizontal swipe: the page follows the finger, the
 * progress bar fills with the drag, and a release past [SwipeThreshold] of the width (or a fling) moves on; forward only when the main
 * button is enabled. Every page change gives a step haptic. No tour, no feature slides, no permission requests: the first lesson is the tutorial. "Back" (the arrow and the system gesture) returns to the previous step, on the
 * first step the system gesture leaves the app. The language applies at once through the root's setter; the memorization progress
 * is written only by the button of the last screen or by the "just read and listen" link (see [OnboardingViewModel.finish]).
 * The font, the size and the theme keep their defaults (they live in the reader's text sheet and the settings); the reminder is
 * not asked here.
 */
@Composable
internal fun OnboardingScreen(onFinished: (OnboardingExit) -> Unit) {
    val viewModel: OnboardingViewModel = viewModel(factory = OnboardingViewModelFactory)
    val ui by viewModel.ui.collectAsStateWithLifecycle()
    val toaster = LocalToaster.current
    val colors = QhTheme.colors
    val reduced = LocalReducedMotion.current

    val language = LocalAppLanguage.current
    val setLanguage = LocalAppLanguageSetter.current
    // The footer keeps the first [next] it was given, so [leave] must read the language of now, not of the first frame.
    val latestLanguage by rememberUpdatedState(language)

    val copy = rememberOnboardingCopy(language)
    val settingsCopy = rememberSettingsCopy(language)
    val planCopy = remember(language) { planCopy(language) }
    val todayCopy = rememberTodayCopy()
    val tabsCopy = rememberTabsCopy()
    LaunchedEffect(language) { viewModel.setLanguage(language) }

    val position = ui.position
    val step = position.step


    val haptics = LocalHaptics.current
    val seenFirstStep = remember { booleanArrayOf(false) }
    LaunchedEffect(step) {
        if (seenFirstStep[0]) haptics.perform(HapticKind.Step) else seenFirstStep[0] = true
    }

    LaunchedEffect(viewModel) {
        viewModel.eventFlow.collect { event ->
            when (event) {
                is OnboardingEvent.Finished -> onFinished(event.exit)
                OnboardingEvent.FinishFailed -> toaster.show(copy.finishFailed, ToastKind.Error)
            }
        }
    }

    /** What is saved when a step is left: even a kept default counts as a choice (the old install check reads these). */
    fun leave() {
        when (step) {
            OnboardingStep.Language -> setLanguage(latestLanguage)
            else -> Unit
        }
    }

    // Where the page that leaves stands when the move starts: after a swipe, where the finger left it (so it slides on from there
    // instead of jumping back); after a button, in place.
    var exitOffset by remember { mutableStateOf(0f) }

    fun next() {
        exitOffset = 0f
        leave()
        viewModel.next()
    }

    fun back() {
        exitOffset = 0f
        viewModel.back()
    }

    BackHandler(enabled = position != FlowPosition.First) { back() }

    // The footer: the main button is always at the bottom, whatever the font size. One call for every step, so
    // the label crossfades, the colours animate and the second button / the note grow and shrink instead of popping.
    val footer = when (step) {
        OnboardingStep.Language -> FooterSpec(copy.start, onPrimary = ::next)

        OnboardingStep.TextSize -> FooterSpec(copy.next, onPrimary = ::next)

        OnboardingStep.Goals -> FooterSpec(primary = copy.next, enabled = ui.goals.isNotEmpty(), onPrimary = ::next)

        // Memorize needs a list with something in it ("Choose surahs" stays off until a surah is added).
        OnboardingStep.Measures -> FooterSpec(
            primary = copy.next,
            enabled = !(Goal.MEMORIZE in ui.goals && ui.selection.queue.isEmpty()),
            onPrimary = ::next,
        )

        OnboardingStep.Known -> FooterSpec(primary = copy.next, onPrimary = ::next)

        OnboardingStep.Ready -> FooterSpec(
            primary = firstActionLabel(copy, ui),
            showArrow = false,
            loading = ui.finishing,
            onPrimary = viewModel::finish,
        )
    }

    // The swipe: the drag in pixels (negative = toward the next page) and the width it is measured against.
    val scope = rememberCoroutineScope()
    val drag = remember { Animatable(0f) }
    var dragging by remember { mutableStateOf(false) }
    var pageWidth by remember { mutableStateOf(1f) }
    val canForward = footer.enabled && !footer.loading && OnboardingFlow.next(position, ui.goals) != null
    val canBack = position != FlowPosition.First
    val latestCanForward by rememberUpdatedState(canForward)
    val latestCanBack by rememberUpdatedState(canBack)
    val latestNext by rememberUpdatedState<() -> Unit>(::next)
    val dragFraction = (drag.value / pageWidth).coerceIn(-1f, 1f)

    Box(
        Modifier
            .fillMaxSize()
            .background(colors.bg),
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
        ) {
            OnboardingTopRow(
                showBack = position != FlowPosition.First,
                segmentCount = ui.segmentCount,
                segmentIndex = ui.segmentIndex,
                progress = ui.segmentIndex - dragFraction,
                dragging = dragging,
                progressLabel = copy.stepLabel(ui.segmentIndex + 1, ui.segmentCount),
                backLabel = settingsCopy.native.back,
                onBack = { back() },
            )
            AnimatedContent(
                targetState = step,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .pointerInput(Unit) {
                        var velocity = 0f
                        var lastTime = 0L
                        detectHorizontalDragGestures(
                            onDragStart = {
                                pageWidth = size.width.toFloat().coerceAtLeast(1f)
                                dragging = true
                                velocity = 0f
                                lastTime = 0L
                            },
                            onDragEnd = {
                                dragging = false
                                val width = pageWidth
                                val value = drag.value
                                val flung = abs(velocity) > FlingVelocity
                                when {
                                    (value < -width * SwipeThreshold || (flung && velocity < 0 && value < 0)) && latestCanForward -> {
                                        latestNext()
                                        exitOffset = value * DragFollow
                                        scope.launch { drag.snapTo(0f) }
                                    }
                                    (value > width * SwipeThreshold || (flung && velocity > 0 && value > 0)) && latestCanBack -> {
                                        back()
                                        exitOffset = value * DragFollow
                                        scope.launch { drag.snapTo(0f) }
                                    }
                                    else -> scope.launch { drag.animateTo(0f, QhMotion.bouncy()) }
                                }
                            },
                            onDragCancel = {
                                dragging = false
                                scope.launch { drag.animateTo(0f, QhMotion.bouncy()) }
                            },
                        ) { change, dx ->
                            change.consume()
                            val dt = (change.uptimeMillis - lastTime).coerceAtLeast(1L)
                            if (lastTime != 0L) velocity = dx / dt * 1000f
                            lastTime = change.uptimeMillis
                            // A page that cannot be left this way follows the finger with resistance, so the swipe still feels alive.
                            val raw = drag.value + dx
                            val blocked = (raw < 0 && !latestCanForward) || (raw > 0 && !latestCanBack)
                            val next = if (blocked) drag.value + dx * BlockedResistance else raw
                            scope.launch { drag.snapTo(next.coerceIn(-pageWidth, pageWidth)) }
                        }
                    },
                transitionSpec = {
                    if (reduced) {
                        fadeIn(tween(ReducedStepMillis)) togetherWith fadeOut(tween(ReducedStepMillis))
                    } else {
                        // Shared axis X: the old step leaves toward the direction of travel, the new one arrives from it.
                        val direction = if (targetState.ordinal > initialState.ordinal) 1 else -1
                        (
                            fadeIn(tween(260, delayMillis = 60)) +
                                slideInHorizontally(tween(StepMoveMillis, easing = QhMotion.EmphasizedDecelerate)) {
                                    (it * StepSlideFraction).toInt() * direction
                                }
                            ) togetherWith (
                            fadeOut(tween(140)) +
                                slideOutHorizontally(tween(StepMoveMillis, easing = QhMotion.Emphasized)) {
                                    -(it * StepSlideFraction).toInt() * direction
                                }
                            )
                    }
                },
                label = "onboarding-step",
            ) { shown ->
                Box(
                    Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            if (!reduced) {
                                if (shown == step) {
                                    translationX = drag.value * DragFollow
                                    alpha = 1f - abs(drag.value / pageWidth).coerceIn(0f, 1f) * 0.35f
                                } else {
                                    translationX = exitOffset
                                }
                            }
                        },
                ) {
                Box(Modifier.readableWidth().fillMaxHeight()) {
                when (shown) {
                    OnboardingStep.Language -> LanguageStep(copy = copy, language = language, onSelectLanguage = setLanguage)

                    OnboardingStep.TextSize -> TextSizeStep(copy = copy, language = language, surahName = ui.surahName(1))

                    OnboardingStep.Goals -> GoalsStep(copy = copy, goals = ui.goals, onToggle = viewModel::toggleGoal)

                    OnboardingStep.Measures -> MeasuresStep(
                        copy = copy,
                        planCopy = planCopy,
                        todayCopy = todayCopy,
                        ui = ui,
                        onStep = viewModel::stepMeasure,
                        onToggleKnown = viewModel::toggleKnown,
                        onAddKnown = viewModel::addKnown,
                    )

                    // Not a step any more: "What do you already know?" is a row of the measures step.
                    OnboardingStep.Known -> Unit

                    OnboardingStep.Ready -> ReadyStep(
                        copy = copy,
                        todayCopy = todayCopy,
                        tabsCopy = tabsCopy,
                        ui = ui,
                        onTodayVisible = viewModel::setTodayVisible,
                    )
                }
                }
                }
            }

            OnboardingFooter(footer)
        }
    }
}

private const val StepMoveMillis = 380
private const val StepSlideFraction = 0.12f
private const val ReducedStepMillis = 150

/** The share of the page width a drag must pass to move to the next / previous page. */
private const val SwipeThreshold = 0.28f
/** A release faster than this (px/s) moves even below the threshold. */
private const val FlingVelocity = 900f
/** How much of the finger's travel the page follows. */
private const val DragFollow = 0.6f
/** A blocked direction (no back on page 1, forward with a disabled button) follows with this resistance. */
private const val BlockedResistance = 0.18f

// -- Top row -----------------------------------------------------------------------------------------

/**
 * The row above the steps: a back arrow once there is something to go back to, and the thin segmented progress bar (one segment
 * per step; the story's three slides fill one segment in thirds).
 */
@Composable
private fun OnboardingTopRow(
    showBack: Boolean,
    segmentCount: Int,
    segmentIndex: Int,
    progress: Float,
    dragging: Boolean,
    progressLabel: String,
    backLabel: String,
    onBack: () -> Unit,
) {
    val reduced = LocalReducedMotion.current
    val enter = if (reduced) fadeIn(snap()) else fadeIn(QhMotion.snappy()) + scaleIn(QhMotion.snappy(), initialScale = 0.6f)
    val exit = if (reduced) fadeOut(snap()) else fadeOut(QhMotion.snappy()) + scaleOut(QhMotion.snappy(), targetScale = 0.6f)
    // Side slots of one width keep the bar centered.
    Row(
        Modifier
            .readableWidth()
            .height(56.dp)
            .padding(horizontal = QhSpacing.x1),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(SideSlot), contentAlignment = Alignment.CenterStart) {
            TopRowSlot(visible = showBack, enter = enter, exit = exit) {
                QhIconButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = backLabel,
                    onClick = tracked("onboarding_top_row_back", onBack),
                    filled = false,
                )
            }
        }
        SegmentBar(
            count = segmentCount,
            progress = progress,
            dragging = dragging,
            label = progressLabel,
            modifier = Modifier.weight(1f),
        )
        Box(Modifier.width(SideSlot))
    }
}

private val SideSlot = 52.dp

/** Shows [content] with [enter] / [exit]; a plain function so it is not resolved against the enclosing Row. */
@Composable
private fun TopRowSlot(
    visible: Boolean,
    enter: EnterTransition,
    exit: ExitTransition,
    content: @Composable () -> Unit,
) {
    AnimatedVisibility(visible = visible, enter = enter, exit = exit) { content() }
}

/**
 * A thin bar cut into [count] segments, filled up to [progress] (the index of the current page, minus the swipe in pages: a drag toward
 * the next page fills its segment with the finger, a drag back empties the current one). Announced as "Step n of m".
 */
@Composable
private fun SegmentBar(count: Int, progress: Float, dragging: Boolean, label: String, modifier: Modifier = Modifier) {
    val colors = QhTheme.colors
    Row(
        modifier
            .padding(horizontal = QhSpacing.x2)
            .semantics(mergeDescendants = true) { contentDescription = label },
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        repeat(count) { segment ->
            val target = (progress + 1f - segment).coerceIn(0f, 1f)
            val fill by animateFloatAsState(
                targetValue = target,
                animationSpec = if (dragging) snap() else QhMotion.gentle<Float>().orSnap(),
                label = "segment-fill",
            )
            Box(
                Modifier
                    .weight(1f)
                    .height(4.dp)
                    .clip(QhTheme.shapes.full)
                    .background(colors.surfaceStrong),
            ) {
                Box(
                    Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(fill.coerceIn(0f, 1f))
                        .clip(QhTheme.shapes.full)
                        .background(colors.primary),
                )
            }
        }
    }
}

// -- Footer ------------------------------------------------------------------------------------------

/** What the footer shows for one step. */
private class FooterSpec(
    val primary: String,
    val onPrimary: () -> Unit,
    val enabled: Boolean = true,
    val loading: Boolean = false,
    val showArrow: Boolean = false,
    val note: String? = null,
    val secondary: String? = null,
    val secondaryEnabled: Boolean = true,
    val onSecondary: () -> Unit = {},
)

/**
 * The bottom of every step: an optional line of text, the main button, and an optional quiet second one. The line and the second
 * button open and close with a spring (a step that has one slides the main button up smoothly instead of jumping), and keep their
 * last text while they leave.
 */
@Composable
private fun OnboardingFooter(spec: FooterSpec) {
    val reduced = LocalReducedMotion.current
    val expand = if (reduced) {
        fadeIn(snap()) + expandVertically(snap())
    } else {
        fadeIn(QhMotion.gentle()) + expandVertically(QhMotion.gentle())
    }
    val shrink = if (reduced) {
        fadeOut(snap()) + shrinkVertically(snap())
    } else {
        fadeOut(tween(QhMotion.Short)) + shrinkVertically(QhMotion.gentle())
    }
    // The text and the handler of a slot that is leaving stay as they were.
    var lastNote by remember { mutableStateOf("") }
    spec.note?.let { lastNote = it }
    var lastSecondary by remember { mutableStateOf("") }
    spec.secondary?.let { lastSecondary = it }
    val latestOnSecondary by rememberUpdatedState(spec.onSecondary)
    Column(
        Modifier
            .readableWidth()
            .padding(horizontal = QhSpacing.screen)
            .padding(top = QhSpacing.x3, bottom = QhSpacing.x4),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AnimatedVisibility(visible = spec.note != null, enter = expand, exit = shrink) {
            Text(
                text = lastNote,
                style = QhTheme.type.callout,
                color = QhTheme.colors.inkSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = QhSpacing.x2),
            )
        }
        OnboardingCta(
            text = spec.primary,
            showArrow = spec.showArrow,
            enabled = spec.enabled,
            loading = spec.loading,
            onClick = tracked("onboarding_footer_primary", spec.onPrimary),
        )
        AnimatedVisibility(visible = spec.secondary != null, enter = expand, exit = shrink) {
            QhButton(
                text = lastSecondary,
                onClick = tracked("onboarding_footer_latest_on_secondary") { latestOnSecondary() },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = QhSpacing.x2),
                variant = QhButtonVariant.Ghost,
                size = QhButtonSize.M,
                enabled = spec.secondaryEnabled,
            )
        }
    }
}

/**
 * The main action of every step: a full-width pill whose label crossfades between steps and whose arrow gives a small push to the
 * right when pressed. Greyed out while [enabled] is false; [loading] swaps the label for three dots and ignores presses.
 */
@Composable
private fun OnboardingCta(
    text: String,
    showArrow: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
) {
    val colors = QhTheme.colors
    val shape = QhTheme.shapes.full
    val reduced = LocalReducedMotion.current
    val scope = rememberCoroutineScope()
    val nudge = remember { Animatable(0f) }
    val active = enabled && !loading
    val container by animateColorAsState(
        targetValue = if (enabled) colors.primary else colors.surfaceStrong,
        animationSpec = QhMotion.snappy<Color>().orSnap(),
        label = "cta-container",
    )
    val content by animateColorAsState(
        targetValue = if (enabled) colors.onPrimary else colors.inkTertiary,
        animationSpec = QhMotion.snappy<Color>().orSnap(),
        label = "cta-content",
    )

    Box(
        modifier
            .fillMaxWidth()
            .then(if (enabled) Modifier.softShadow(shape) else Modifier)
            .heightIn(min = 52.dp)
            .pressable(
                onClick = tracked("onboarding_cta_animate_to") {
                    if (!reduced) {
                        scope.launch {
                            nudge.animateTo(ArrowNudge, QhMotion.press())
                            nudge.animateTo(0f, QhMotion.bouncy())
                        }
                    }
                    onClick()
                },
                enabled = active,
                shape = shape,
                highlight = false,
            )
            .clip(shape)
            .background(container)
            .padding(horizontal = 28.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (loading) {
            DotSpinner(color = content)
        } else {
            Row(
                horizontalArrangement = Arrangement.spacedBy(QhSpacing.x2),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Crossfade(
                    targetState = text,
                    animationSpec = if (reduced) snap() else tween(QhMotion.Medium),
                    label = "cta-label",
                ) { label ->
                    Text(
                        text = label,
                        style = QhTheme.type.title2,
                        color = content,
                        maxLines = 2,
                        textAlign = TextAlign.Center,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                AnimatedVisibility(
                    visible = showArrow,
                    enter = if (reduced) fadeIn(snap()) else fadeIn(QhMotion.snappy()),
                    exit = if (reduced) fadeOut(snap()) else fadeOut(QhMotion.snappy()),
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        tint = content,
                        modifier = Modifier
                            .size(QhSpacing.iconInline)
                            .offset { IntOffset(nudge.value.dp.roundToPx(), 0) },
                    )
                }
            }
        }
    }
}

private const val ArrowNudge = 8f
