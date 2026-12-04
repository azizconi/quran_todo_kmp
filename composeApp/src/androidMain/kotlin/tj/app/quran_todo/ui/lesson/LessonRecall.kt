package tj.app.quran_todo.ui.lesson

import tj.app.quran_todo.ui.adaptive.readableWidth
import tj.app.quran_todo.common.analytics.tracked
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.snap
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInParent
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import tj.app.quran_todo.data.database.entity.quran.AyahEntity
import tj.app.quran_todo.ui.components.AyahNumberRing
import tj.app.quran_todo.ui.components.QhButton
import tj.app.quran_todo.ui.components.QhButtonSize
import tj.app.quran_todo.ui.components.QhButtonVariant
import tj.app.quran_todo.ui.components.QhSheet
import tj.app.quran_todo.ui.haptics.HapticKind
import tj.app.quran_todo.ui.hifz.AyahMark
import tj.app.quran_todo.ui.hifz.HifzItem
import tj.app.quran_todo.ui.hifz.HifzSession
import tj.app.quran_todo.ui.hifz.HintLadder
import tj.app.quran_todo.ui.hifz.HintStep
import tj.app.quran_todo.ui.hifz.HintedAyah
import tj.app.quran_todo.ui.hifz.RecallGrading
import tj.app.quran_todo.ui.hifz.VoiceProtoHook
import tj.app.quran_todo.ui.i18n.HifzCopy
import tj.app.quran_todo.ui.i18n.LessonCopy
import tj.app.quran_todo.ui.i18n.LessonListenCopy
import tj.app.quran_todo.ui.i18n.rememberLessonListenCopy
import tj.app.quran_todo.ui.motion.LocalReducedMotion
import tj.app.quran_todo.ui.motion.QhMotion
import tj.app.quran_todo.ui.motion.pressable
import tj.app.quran_todo.ui.quran.displayQuranText
import tj.app.quran_todo.ui.reader.splitBismillah
import tj.app.quran_todo.ui.theme.QhSpacing
import tj.app.quran_todo.ui.theme.QhTheme

// -- Recall -------------------------------------------------------------------------------------------------

/** The ayah in focus changes: [afterMistake] says the one before it was answered "With a mistake" (it does not fly away, it shakes). */
private data class FocusKey(val index: Int, val afterMistake: Boolean)

/** The shake of motion 25: this far (dp) to each side, in this long. */
private const val ShakeDp = 6
private const val ShakeMillis = 300

/** A part of the day's review waits this long after its last answer before the next part opens (the answer is seen first). */
private const val NextPartDelayMillis = 280L

/**
 * "Recall" of a part, of "Whole" and of a repetition (phase 6): the text is hidden and ONE ayah is in focus (large); the ayahs answered
 * are above it, small; the ones to come are not drawn. At the bottom: "Hint" (every press opens the next step for THIS ayah) and the two
 * answers "I remember" / "With a mistake". After the last ayah of a part the next part opens by itself; after the last ayah of a graded
 * recall (a repetition, the only part, "Whole") the bar shows the result, "Hard", "Change" and "Next".
 */
@Composable
internal fun RecallStage(viewModel: LessonViewModel, copy: LessonCopy, work: LessonUi.Working) {
    val listenCopy = rememberLessonListenCopy()
    val hifzCopy = rememberHifzCopy()
    val workState = rememberUpdatedState(work)
    val session = work.progress.recall
    if (session == null) {
        PassageLoading()
        return
    }
    val key = work.card.key
    val graded = work.recallIsGraded
    val finished = session.finished
    val saving by viewModel.isSaving.collectAsState()

    // The recall of a part is not graded: when its last ayah is answered the next part (or "Whole") opens by itself.
    LaunchedEffect(finished, graded, work.progress.phase, work.progress.chunk) {
        if (finished && !graded) {
            delay(NextPartDelayMillis)
            viewModel.nextChunk(workState.value)
        }
    }

    val arabicStyle = rememberLessonArabicStyle()
    // The line of what to do is for the first lesson only; a repetition keeps its counter ("2 of 5") alone.
    val firstLesson = viewModel.isFirstLesson.collectAsState().value
    val reviewCounter = (work.card as? LessonCard.Review)?.takeIf { it.total > 1 }?.let { copy.stepProgress(it.position, it.total) }
    val hintText = when {
        work.progress.phase == CardPhase.Whole -> listenCopy.wholeHint
        else -> copy.recallStepHint
    }
    val review = work.card as? LessonCard.Review
    val reviewTitle = review?.let { rememberReviewTitle(viewModel, copy, it) }

    Column(Modifier.fillMaxSize()) {
        // Debug builds only (F7 prototype): "Check by voice"; null, so nothing, in a release build.
        VoiceProtoHook.passageEntry?.invoke(work.ayahs)
        AyahProgress(session = session, listenCopy = listenCopy)
        Box(Modifier.fillMaxWidth().weight(1f)) {
            RecallBody(
                work = work,
                session = session,
                arabicStyle = arabicStyle,
                hiddenLabel = hifzCopy.hiddenText,
                linkLabel = work.linkAyah?.let { listenCopy.linkAyah(it.numberInSurah) },
                listenCopy = listenCopy,
                header = {
                    Column {
                        if (work.card is LessonCard.New) StepBar(viewModel = viewModel, copy = copy, work = work)
                        PassageHeader(viewModel = viewModel, copy = copy, work = work, overline = reviewTitle)
                        // Every ayah answered: the "text is hidden" line is no longer true, so it goes.
                        if (!session.finished) {
                            if (reviewCounter != null) PhaseHint(text = reviewCounter) else PhaseHint(text = hintText, visible = firstLesson)
                        }
                    }
                },
            )
        }
        LessonBottomBar {
            when {
                finished && graded -> ResultBar(
                    viewModel = viewModel,
                    copy = copy,
                    listenCopy = listenCopy,
                    hifzCopy = hifzCopy,
                    work = work,
                    session = session,
                    saving = saving,
                )
                finished -> {
                    // After a mistake the next step is to read the part again, and the button says so.
                    val redo = work.partRedoPending
                    if (redo) {
                        Text(text = listenCopy.redoHint, style = QhTheme.type.callout, color = QhTheme.colors.inkSecondary)
                    }
                    QhButton(
                        text = if (redo) listenCopy.redoButton else copy.next,
                        onClick = tracked("recall_stage_next_chunk") { viewModel.nextChunk(workState.value) },
                        modifier = Modifier.fillMaxWidth(),
                        maxLines = 2,
                    )
                }
                else -> AnswerBar(
                    viewModel = viewModel,
                    listenCopy = listenCopy,
                    hifzCopy = hifzCopy,
                    work = work,
                    item = session.current ?: return@LessonBottomBar,
                    key = key,
                )
            }
        }
    }
}

// -- The text ---------------------------------------------------------------------------------------------

@OptIn(ExperimentalAnimationApi::class)
@Composable
private fun RecallBody(
    work: LessonUi.Working,
    session: HifzSession,
    arabicStyle: TextStyle,
    hiddenLabel: String,
    linkLabel: String?,
    listenCopy: LessonListenCopy,
    header: @Composable () -> Unit,
) {
    val colors = QhTheme.colors
    val reduced = LocalReducedMotion.current
    val density = LocalDensity.current
    val scroll = rememberScrollState()
    val index = session.index
    val afterMistake = session.items.getOrNull(index - 1)?.mark == AyahMark.HARD
    val focus = FocusKey(index, afterMistake)
    val focusStyle = remember(arabicStyle) {
        val scale = RecallFocus.scaleFor(arabicStyle.fontSize.value.toInt())
        arabicStyle.copy(fontSize = arabicStyle.fontSize * scale, lineHeight = arabicStyle.lineHeight * scale)
    }
    val small = remember(arabicStyle) { arabicStyle.copy(fontSize = arabicStyle.fontSize * 0.72f, lineHeight = arabicStyle.lineHeight * 0.72f) }
    val byNumber = remember(work.ayahs) { work.ayahs.associateBy { it.numberInSurah } }

    // Motion 25: the ayah answered "With a mistake" shakes where it is (no haptic; nothing with reduced motion).
    val shake = remember { Animatable(0f) }
    var shaking by remember { mutableIntStateOf(-1) }
    var seen by remember { mutableIntStateOf(index) }
    LaunchedEffect(index) {
        val moved = index > seen
        seen = index
        if (moved && afterMistake && !reduced) {
            val d = with(density) { ShakeDp.dp.toPx() }
            shaking = index - 1
            shake.snapTo(0f)
            shake.animateTo(
                0f,
                keyframes {
                    durationMillis = ShakeMillis
                    0f at 0
                    d at 60
                    -d at 120
                    (d * 0.6f) at 180
                    (-d * 0.3f) at 240
                    0f at ShakeMillis
                },
            )
        }
    }
    // The ayah in focus rests in the upper third of the screen: the answers above it scroll out of the way, and a spacer below
    // gives the scroll room, so the text is not left at the bottom with empty space under it.
    var viewportHeight by remember { mutableIntStateOf(0) }
    var focusTop by remember { mutableIntStateOf(-1) }
    LaunchedEffect(index, viewportHeight, focusTop) {
        if (viewportHeight == 0 || focusTop < 0) return@LaunchedEffect
        delay(if (reduced) 0L else 120L)
        val target = (focusTop - viewportHeight * FocusTopFraction).toInt().coerceIn(0, scroll.maxValue)
        if (reduced) scroll.scrollTo(target) else scroll.animateScrollTo(target)
    }

    Column(
        Modifier
            .fillMaxSize()
            .onSizeChanged { viewportHeight = it.height }
            .verticalScroll(scroll)
            .readableWidth(),
    ) {
        header()
        if (work.linkAyah != null && linkLabel != null) {
            LinkRow(ayah = work.linkAyah, label = linkLabel, style = small)
        }
        // The ayahs answered: small, with the mark at the start.
        for (position in 0 until index.coerceAtMost(session.items.size)) {
            val item = session.items[position]
            val ayah = byNumber[item.inSurah] ?: continue
            DoneRow(
                ayah = ayah,
                mark = item.mark,
                style = small,
                label = if (item.mark == AyahMark.HARD) listenCopy.markMistake else listenCopy.markRemembered,
            )
        }
        // The ayah in focus sits in the upper third, not against the header.
        if (index < session.size) Spacer(Modifier.height(QhSpacing.x4))
        AnimatedContent(
            targetState = focus,
            modifier = Modifier.fillMaxWidth().onGloballyPositioned { focusTop = it.positionInParent().y.toInt() },
            transitionSpec = {
                val spec = when {
                    reduced -> fadeIn(tween(QhMotion.Short)) togetherWith fadeOut(tween(QhMotion.Instant))
                    // Motion 25: it stays and shakes while it fades; the next one comes in after it.
                    targetState.afterMistake ->
                        fadeIn(tween(QhMotion.Medium, delayMillis = ShakeMillis - 100)) togetherWith fadeOut(tween(ShakeMillis, delayMillis = 60))
                    // Motion 24: the ayah goes up, the next one comes from below.
                    else ->
                        (slideInVertically(tween(QhMotion.Medium, easing = QhMotion.EmphasizedDecelerate)) { it / 2 } + fadeIn(tween(QhMotion.Medium))) togetherWith
                            (slideOutVertically(tween(QhMotion.Medium, easing = QhMotion.EmphasizedAccelerate)) { -it / 2 } + fadeOut(tween(QhMotion.Short)))
                }
                spec.using(SizeTransform(clip = false))
            },
            label = "recall-focus",
        ) { state ->
            val item = session.items.getOrNull(state.index)
            val ayah = item?.let { byNumber[it.inSurah] }
            if (item != null && ayah != null) {
                // The item of THIS state (an ayah on its way out keeps its own hint step and look).
                FocusAyah(
                    ayah = ayah,
                    level = item.hint,
                    style = focusStyle,
                    hiddenLabel = hiddenLabel,
                    modifier = Modifier.graphicsLayer { translationX = if (state.index == shaking) shake.value else 0f },
                )
            } else {
                Spacer(Modifier.height(1.dp))
            }
        }
        Spacer(Modifier.height(with(density) { (viewportHeight * (1f - FocusTopFraction)).toDp() }.coerceAtLeast(QhSpacing.x4)))
    }
}

/**
 * The progress of the recall, pinned under the bar: one segment per ayah (filled as the ayahs are answered, the one in focus outlined;
 * gold for an ayah answered "With a mistake") and the counter "Ayah 2 of 6", whose number rolls up when the next ayah comes (with
 * reduced motion it is replaced without moving).
 */
@Composable
private fun AyahProgress(session: HifzSession, listenCopy: LessonListenCopy) {
    val colors = QhTheme.colors
    val reduced = LocalReducedMotion.current
    val size = session.size
    if (size <= 0) return
    val shown = (session.index + 1).coerceAtMost(size)
    val label = listenCopy.ayahOf(shown, size)
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = QhSpacing.screen)
            .padding(top = QhSpacing.x2),
        verticalArrangement = Arrangement.spacedBy(QhSpacing.x2),
    ) {
        Row(Modifier.fillMaxWidth().clearAndSetSemantics {}, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            for (position in 0 until size) {
                val item = session.items.getOrNull(position)
                val answered = position < session.index
                val current = position == session.index
                val fill by animateColorAsState(
                    targetValue = when {
                        answered && item?.mark == AyahMark.HARD -> colors.gold
                        answered -> colors.learned
                        else -> colors.surfaceMuted
                    },
                    animationSpec = if (reduced) snap() else tween(QhMotion.Medium),
                    label = "recall-segment",
                )
                Box(
                    Modifier
                        .weight(1f)
                        .height(if (size > 24) 4.dp else 6.dp)
                        .clip(QhTheme.shapes.full)
                        .background(fill)
                        .then(if (current) Modifier.border(1.dp, colors.primary, QhTheme.shapes.full) else Modifier),
                )
            }
        }
        AnimatedContent(
            targetState = label,
            transitionSpec = {
                if (reduced) {
                    fadeIn(snap()) togetherWith fadeOut(snap())
                } else {
                    (slideInVertically(tween(QhMotion.Medium, easing = QhMotion.EmphasizedDecelerate)) { it } + fadeIn(tween(QhMotion.Medium))) togetherWith
                        (slideOutVertically(tween(QhMotion.Medium, easing = QhMotion.EmphasizedAccelerate)) { -it } + fadeOut(tween(QhMotion.Short)))
                }.using(SizeTransform(clip = true))
            },
            label = "recall-counter",
        ) { text ->
            Text(text = text, style = QhTheme.type.label, color = colors.inkSecondary)
        }
    }
}

/** Where the top of the focused ayah rests, as a fraction of the visible height (the upper third). */
private const val FocusTopFraction = 0.16f

/** The ayah in focus: a large number ring and the text (1.25 times the reading size) at the step of the hint it has. */
@Composable
private fun FocusAyah(ayah: AyahEntity, level: Int, style: TextStyle, hiddenLabel: String, modifier: Modifier = Modifier) {
    val arabic = displayQuranText(splitBismillah(ayah.surahNumber, ayah.numberInSurah, ayah.text))
    Column(
        modifier
            .fillMaxWidth()
            .padding(horizontal = QhSpacing.screen, vertical = QhSpacing.x3),
        verticalArrangement = Arrangement.spacedBy(QhSpacing.x2),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(QhSpacing.x3)) {
            AyahNumberRing(number = ayah.numberInSurah, size = 44.dp, modifier = Modifier.padding(top = QhSpacing.x2))
            HintedAyah(arabic = arabic, level = level, arabicStyle = style, hiddenLabel = hiddenLabel, modifier = Modifier.weight(1f))
        }
    }
}

/**
 * An ayah answered: small, dimmed, with the answer on the number ring (a check: "I remember", "!": "With a mistake", never the colour
 * alone) and the bar of the answer at the start (green: remembered, gold: with a mistake). A screen reader hears "3, With a mistake".
 */
@Composable
private fun DoneRow(ayah: AyahEntity, mark: AyahMark?, style: TextStyle, label: String) {
    val colors = QhTheme.colors
    val arabic = displayQuranText(splitBismillah(ayah.surahNumber, ayah.numberInSurah, ayah.text))
    val hard = mark == AyahMark.HARD
    val spoken = "${ayah.numberInSurah}, $label"
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = QhSpacing.screen, vertical = QhSpacing.x1)
            .semantics(mergeDescendants = true) { contentDescription = spoken },
        horizontalArrangement = Arrangement.spacedBy(QhSpacing.x3),
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            Modifier
                .padding(top = QhSpacing.x2)
                .width(3.dp)
                .height(24.dp)
                .clip(QhTheme.shapes.full)
                .background(if (hard) colors.gold else colors.learned),
        )
        Box(Modifier.padding(top = QhSpacing.x2).size(30.dp), contentAlignment = Alignment.TopStart) {
            AyahNumberRing(number = ayah.numberInSurah, size = 24.dp)
            Box(
                Modifier
                    .align(Alignment.BottomEnd)
                    .size(14.dp)
                    .clip(CircleShape)
                    .background(if (hard) colors.gold else colors.learned),
                contentAlignment = Alignment.Center,
            ) {
                if (hard) {
                    Text(text = "!", style = QhTheme.type.label.copy(fontWeight = FontWeight.Bold), color = colors.onPrimary)
                } else {
                    Icon(Icons.Rounded.Check, contentDescription = null, tint = colors.onPrimary, modifier = Modifier.size(10.dp))
                }
            }
        }
        Text(text = arabic, style = style, color = colors.ink, modifier = Modifier.weight(1f).alpha(0.7f).clearAndSetSemantics {})
    }
}

/** "Link: ayah 3": the ayah before the part, dimmed; it is not asked and not graded. */
@Composable
private fun LinkRow(ayah: AyahEntity, label: String, style: TextStyle) {
    val colors = QhTheme.colors
    val arabic = displayQuranText(splitBismillah(ayah.surahNumber, ayah.numberInSurah, ayah.text))
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = QhSpacing.screen, vertical = QhSpacing.x1)
            .alpha(0.55f),
    ) {
        Text(text = label, style = QhTheme.type.label, color = colors.inkSecondary, modifier = Modifier.semantics { heading() })
        Text(text = arabic, style = style, color = colors.ink)
    }
}

// -- The controls -----------------------------------------------------------------------------------------

/** "Hint" (the name of the step it opens) and the two answers of the ayah in focus, equal in size; stacked from the large font scale. */
@Composable
private fun AnswerBar(
    viewModel: LessonViewModel,
    listenCopy: LessonListenCopy,
    hifzCopy: HifzCopy,
    work: LessonUi.Working,
    item: HifzItem,
    key: String,
) {
    val workState = rememberUpdatedState(work)
    val wrapped = LocalDensity.current.fontScale >= BarWrapFontScale
    val nextStep: HintStep? = HintLadder.nextLevel(item.hint)?.let(HintLadder::stepAt)
    // Two hints or more: the line says an honest answer is "With a mistake". The buttons stay where they are and keep their colours.
    if (item.suggestsHard) {
        Text(text = listenCopy.hintsTaken(item.peeks), style = QhTheme.type.label, color = QhTheme.colors.inkSecondary)
    }
    if (nextStep != null) {
        QhButton(
            text = "${listenCopy.hintButton} · ${listenCopy.hintStepName(nextStep)}",
            onClick = tracked("answer_bar_once") {
                // The audio step plays the ayah once.
                if (viewModel.hintStep(key, item.inSurah) == HintStep.AUDIO) viewModel.toggleListenAyah(workState.value, item.inSurah)
            },
            modifier = Modifier.fillMaxWidth(),
            variant = QhButtonVariant.Tonal,
            size = QhButtonSize.M,
            icon = Icons.Rounded.Lightbulb,
            haptic = HapticKind.Tick,
            maxLines = 2,
        )
    }
    // "With a mistake" on the left (tonal), "I remember" on the right (filled): the same on both platforms, the colours never swap.
    val remembered: @Composable (Modifier) -> Unit = { modifier ->
        QhButton(
            text = listenCopy.markRemembered,
            onClick = tracked("answer_bar_mark_ayah") { viewModel.markAyah(key, item.inSurah, remembered = true) },
            modifier = modifier,
            variant = QhButtonVariant.Primary,
            haptic = HapticKind.Success,
            maxLines = 2,
        )
    }
    val mistake: @Composable (Modifier) -> Unit = { modifier ->
        QhButton(
            text = listenCopy.markMistake,
            onClick = tracked("answer_bar_mark_ayah_2") { viewModel.markAyah(key, item.inSurah, remembered = false) },
            modifier = modifier,
            variant = QhButtonVariant.Tonal,
            haptic = HapticKind.Reject,
            maxLines = 2,
        )
    }
    if (wrapped) {
        remembered(Modifier.fillMaxWidth())
        mistake(Modifier.fillMaxWidth())
    } else {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(QhSpacing.x2)) {
            mistake(Modifier.weight(1f))
            remembered(Modifier.weight(1f))
        }
    }
}

/**
 * Every ayah of a graded recall is answered: the result the answers give (no sheet of four grades), the one-tap "Hard" mark of the
 * passage, "Change" (two options for the whole passage) and the main button. The grade is written by [LessonViewModel.finishRecall].
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ResultBar(
    viewModel: LessonViewModel,
    copy: LessonCopy,
    listenCopy: LessonListenCopy,
    hifzCopy: HifzCopy,
    work: LessonUi.Working,
    session: HifzSession,
    saving: Boolean,
) {
    val colors = QhTheme.colors
    val wrapped = LocalDensity.current.fontScale >= BarWrapFontScale
    val resetKey = "${work.card.key}/${work.progress.phase}/${work.progress.chunk}"
    // "Change" and "Hard" survive a rotation and a process death.
    var ratingName by rememberSaveable(resetKey) { mutableStateOf("") }
    // "Hard" starts ON when half of the ayahs or more were answered "With a mistake".
    var markHard by rememberSaveable(resetKey) { mutableStateOf(PassageResults.hardByDefault(session)) }
    var changeOpen by rememberSaveable(resetKey) { mutableStateOf(false) }
    val rating = PassageRating.entries.firstOrNull { it.name == ratingName }
    val result = PassageResults.of(session, rating)
    val stage = (work.card as? LessonCard.Review)?.item?.stage
    val returnDays = result?.let { RecallGrading.returnDays(stage, it.grade) }

    // Line 1: the answers in their own words ("You remember every ayah" / "With a mistake: 2 of 6"); line 2: when it comes back.
    Column(Modifier.fillMaxWidth()) {
        if (result != null) Text(text = listenCopy.resultLine(result, session.size), style = QhTheme.type.title2, color = colors.ink)
        if (returnDays != null) {
            Text(text = listenCopy.returnLine(returnDays), style = QhTheme.type.callout, color = colors.inkSecondary)
        }
    }
    val hardToggle: @Composable (Modifier) -> Unit = { modifier ->
        HardToggle(
            on = markHard,
            offLabel = listenCopy.markHard,
            onLabel = listenCopy.markedHard,
            onClick = tracked("result_bar_mark_hard") { markHard = !markHard },
            modifier = modifier,
        )
    }
    val change: @Composable (Modifier) -> Unit = { modifier ->
        QhButton(
            text = hifzCopy.change,
            onClick = tracked("result_bar_change_open") { changeOpen = true },
            modifier = modifier,
            variant = QhButtonVariant.Ghost,
            size = QhButtonSize.M,
            maxLines = 2,
        )
    }
    if (wrapped) {
        hardToggle(Modifier.fillMaxWidth())
        change(Modifier.fillMaxWidth())
    } else {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(QhSpacing.x2), verticalAlignment = Alignment.CenterVertically) {
            hardToggle(Modifier.weight(1f))
            change(Modifier.weight(1f))
        }
    }
    QhButton(
        text = copy.next,
        onClick = tracked("result_bar_finish_recall") { viewModel.finishRecall(work, rating, markHard) },
        modifier = Modifier.fillMaxWidth(),
        loading = saving,
        enabled = !saving && result != null,
    )
    if (changeOpen) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val scope = rememberCoroutineScope()
        fun choose(value: PassageRating) {
            scope.launch { sheetState.hide() }.invokeOnCompletion {
                ratingName = value.name
                changeOpen = false
            }
        }
        QhSheet(onDismiss = { changeOpen = false }, sheetState = sheetState) {
            Column(verticalArrangement = Arrangement.spacedBy(QhSpacing.x2)) {
                Text(
                    text = hifzCopy.change,
                    style = QhTheme.type.title1,
                    color = colors.ink,
                    modifier = Modifier.semantics { heading() },
                )
                QhButton(
                    text = listenCopy.changeRememberedAll,
                    onClick = tracked("choose_choose") { choose(PassageRating.ALL_REMEMBERED) },
                    modifier = Modifier.fillMaxWidth(),
                    haptic = HapticKind.Segment,
                    maxLines = 2,
                )
                QhButton(
                    text = listenCopy.changeWasHard,
                    onClick = tracked("choose_choose_2") { choose(PassageRating.WAS_HARD) },
                    modifier = Modifier.fillMaxWidth(),
                    variant = QhButtonVariant.Tonal,
                    haptic = HapticKind.Segment,
                    maxLines = 2,
                )
            }
        }
    }
}

/**
 * "Hard": the one-tap mark of the passage (it comes first next time). Off it is an outlined pill with a flag, clearly not pressed; on it is
 * filled with a check and says "Marked hard".
 */
@Composable
private fun HardToggle(on: Boolean, offLabel: String, onLabel: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = QhTheme.colors
    val shape = QhTheme.shapes.full
    val label = if (on) onLabel else offLabel
    Row(
        modifier
            .heightIn(min = QhSpacing.minTouch)
            .semantics { selected = on }
            .pressable(onClick = onClick, haptic = HapticKind.Tick, shape = shape, role = Role.Switch, onClickLabel = label)
            .clip(shape)
            .then(
                if (on) {
                    Modifier.background(colors.goldContainer)
                } else {
                    Modifier.border(1.5.dp, colors.inkSecondary.copy(alpha = 0.55f), shape)
                },
            )
            .padding(horizontal = QhSpacing.x4, vertical = QhSpacing.x2),
        horizontalArrangement = Arrangement.spacedBy(QhSpacing.x2, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = if (on) Icons.Rounded.Check else Icons.Outlined.Flag,
            contentDescription = null,
            tint = if (on) colors.ink else colors.inkSecondary,
            modifier = Modifier.size(18.dp),
        )
        Text(text = label, style = QhTheme.type.label, color = colors.ink)
    }
}
