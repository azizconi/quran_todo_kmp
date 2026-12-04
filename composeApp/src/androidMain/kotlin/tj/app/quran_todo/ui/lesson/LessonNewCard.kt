package tj.app.quran_todo.ui.lesson

import tj.app.quran_todo.ui.adaptive.LocalWindowLayout
import tj.app.quran_todo.ui.components.readableSidePadding
import tj.app.quran_todo.debug.DemoScreenshot
import tj.app.quran_todo.ui.hifz.RecallAudioState
import tj.app.quran_todo.common.analytics.tracked
import tj.app.quran_todo.common.analytics.trackedValue
import tj.app.quran_todo.ui.quran.displayQuranText
import tj.app.quran_todo.ui.motion.AnimatedPlayPauseIcon
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.unit.IntSize
import tj.app.quran_todo.ui.haptics.LocalHaptics
import tj.app.quran_todo.ui.motion.QhMotion
import tj.app.quran_todo.ui.motion.orSnap
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Check
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import tj.app.quran_todo.common.settings.ReadingSizes
import tj.app.quran_todo.ui.components.QhChip
import tj.app.quran_todo.ui.haptics.HapticKind
import tj.app.quran_todo.ui.i18n.LessonListenCopy
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.Stable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlinx.coroutines.delay
import org.koin.compose.koinInject
import tj.app.quran_todo.common.i18n.LocalAppLanguage
import tj.app.quran_todo.common.settings.LocalAppSettings
import tj.app.quran_todo.common.utils.getQuranFontFamily
import tj.app.quran_todo.data.database.entity.quran.AyahEntity
import tj.app.quran_todo.hifz.model.ReviewGrade
import tj.app.quran_todo.ui.components.AyahNumberRing
import tj.app.quran_todo.ui.components.QhButton
import tj.app.quran_todo.ui.components.QhButtonVariant
import tj.app.quran_todo.ui.components.QhCard
import tj.app.quran_todo.ui.components.QhSwitchRow
import tj.app.quran_todo.ui.components.QhSegmentedControl
import tj.app.quran_todo.ui.components.QhSheet
import tj.app.quran_todo.ui.components.Skeleton
import tj.app.quran_todo.ui.hifz.AyahMark
import tj.app.quran_todo.ui.i18n.HifzCopy
import tj.app.quran_todo.ui.i18n.LessonCopy
import tj.app.quran_todo.ui.i18n.rememberLessonListenCopy
import tj.app.quran_todo.ui.i18n.rememberListenCopy
import tj.app.quran_todo.ui.reader.components.TranslationMissingNote
import tj.app.quran_todo.ui.translation.FootnoteText
import tj.app.quran_todo.ui.listen.EchoRing
import tj.app.quran_todo.ui.listen.YourTurnLine
import tj.app.quran_todo.ui.motion.LocalReducedMotion
import tj.app.quran_todo.ui.motion.pressable
import tj.app.quran_todo.ui.playback.FollowedArabicText
import tj.app.quran_todo.ui.playback.PrepareWordTimings
import tj.app.quran_todo.ui.playback.WordFollow
import tj.app.quran_todo.ui.reader.AyahWords
import tj.app.quran_todo.ui.reader.displayWords
import tj.app.quran_todo.ui.reader.splitBismillah
import tj.app.quran_todo.ui.similar.SimilarLessonHint
import tj.app.quran_todo.common.mushaf.AyahKey
import tj.app.quran_todo.ui.state.HifzHintMode
import tj.app.quran_todo.ui.state.LESSON_AYAH_REPEATS_RANGE
import tj.app.quran_todo.ui.state.UiPrefs
import tj.app.quran_todo.ui.tajweed.TajweedArabicText
import tj.app.quran_todo.ui.theme.QhSpacing
import tj.app.quran_todo.ui.theme.QhTheme

/** The size of the play button of the "Listen" phase. */
private val PlayButtonSize = 64.dp

/**
 * The new passage: "Listen", "Read", "Recall" (UX26-K). The steps are visible at the top of the scroll as one row "Listen › Read › Recall"
 * (each is a button that jumps to it); the surah, the plain hint and the ayahs scroll with it, and ONE bottom bar holds the controls.
 * The result is written when the passage is graded at the end of "Recall".
 */
@Composable
internal fun NewPassageCard(viewModel: LessonViewModel, copy: LessonCopy, work: LessonUi.Working) {
    val progress = work.progress
    Box(Modifier.fillMaxSize()) {
        when {
            work.ayahs.isEmpty() -> PassageLoading()
            progress.phase == CardPhase.Listen -> ListenPhase(viewModel, copy, work)
            progress.phase == CardPhase.Read -> ReadPhase(viewModel, copy, work)
            progress.phase == CardPhase.Recall || progress.phase == CardPhase.Whole -> RecallStage(viewModel, copy, work)
        }
    }
}

/** The steps of a new passage in order: "Listen", "Read", "Recall" and, for a passage of several parts, "Whole" after them. */
@Composable
internal fun lessonSteps(work: LessonUi.Working): List<Pair<CardPhase, String>> {
    val listenCopy = rememberLessonListenCopy()
    val onWholeNow = work.progress.phase == CardPhase.Whole
    return buildList {
        add(CardPhase.Listen to listenCopy.stepListen)
        add(CardPhase.Read to listenCopy.stepRead)
        add(CardPhase.Recall to listenCopy.stepRecall)
        // "All together" is in the row of the last part and of "Whole" only (before that it looks like the next step of the part).
        if (work.hasWhole && (onWholeNow || work.chunkIndex >= work.chunks.size - 1)) add(CardPhase.Whole to listenCopy.stepWhole)
    }
}

/**
 * The steps of a new passage as one bar (phase 6): "Listen · Read · Recall" and, for a passage of several parts, "Whole" after them;
 * "Part 2 of 3" under it. The step now is bold, the ones before it are green, and a moving indicator shows where the person is
 * (motion 22: the indicator slides and the bar grows with its content; with reduced motion it jumps). The step names that are not "Whole"
 * are buttons that jump to the step in the part. At large font scales only the name of the step now is shown, so no name is cut.
 */
@Composable
internal fun StepBar(viewModel: LessonViewModel, copy: LessonCopy, work: LessonUi.Working) {
    val colors = QhTheme.colors
    val listenCopy = rememberLessonListenCopy()
    val reduced = LocalReducedMotion.current
    val haptics = LocalHaptics.current
    val onWholeNow = work.progress.phase == CardPhase.Whole
    val steps = lessonSteps(work)
    val current = steps.indexOfFirst { it.first == work.progress.phase }.coerceAtLeast(0)
    val onWhole = work.progress.phase == CardPhase.Whole
    val large = LocalDensity.current.fontScale >= if (steps.size > 3) 1.15f else BarWrapFontScale
    val stepsLabel = copy.stepsLabel
    var shown by remember { mutableIntStateOf(current) }
    LaunchedEffect(current) {
        if (shown != current) haptics.perform(HapticKind.Tick)
        shown = current
    }
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = QhSpacing.screen)
            .padding(top = QhSpacing.x2)
            .animateContentSize(QhMotion.gentle<IntSize>().orSnap())
            .semantics { contentDescription = stepsLabel },
        verticalArrangement = Arrangement.spacedBy(QhSpacing.x1),
    ) {
        BoxWithConstraints(Modifier.fillMaxWidth().height(4.dp)) {
            val cell = maxWidth / steps.size
            val offset by animateDpAsState(
                targetValue = cell * current,
                animationSpec = if (reduced) snap() else tween(QhMotion.Medium, easing = QhMotion.EmphasizedDecelerate),
                label = "step-indicator",
            )
            Row(Modifier.fillMaxSize()) {
                steps.forEachIndexed { index, _ ->
                    Box(
                        Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .padding(horizontal = 2.dp)
                            .clip(QhTheme.shapes.full)
                            .background(if (index < current) colors.learned else colors.hairline),
                    )
                }
            }
            Box(
                Modifier
                    .offset(x = offset)
                    .width(cell)
                    .fillMaxHeight()
                    .padding(horizontal = 2.dp)
                    .clip(QhTheme.shapes.full)
                    .background(colors.primary),
            )
        }
        if (large) {
            Text(
                text = steps[current].second,
                style = QhTheme.type.title2,
                color = colors.primary,
                modifier = Modifier.semantics { heading() },
            )
        } else {
            Row(Modifier.fillMaxWidth()) {
                steps.forEachIndexed { index, (phase, name) ->
                    val isCurrent = index == current
                    val jumps = phase != CardPhase.Whole && !onWhole
                    Box(
                        Modifier
                            .weight(1f)
                            .heightIn(min = QhSpacing.minTouch)
                            .clip(QhTheme.shapes.sm)
                            .semantics { selected = isCurrent }
                            .then(
                                if (jumps) {
                                    Modifier.pressable(
                                        onClick = tracked("step_bar_go_to") { viewModel.goTo(work, phase) },
                                        haptic = HapticKind.Segment,
                                        shape = QhTheme.shapes.sm,
                                        role = Role.Button,
                                        onClickLabel = name,
                                    )
                                } else {
                                    Modifier
                                },
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = name,
                            style = QhTheme.type.label,
                            color = if (isCurrent) colors.primary else colors.inkSecondary,
                            fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }
    }
}

/** The surah and the range of the card: the name, the Arabic name on the other side, "Ayahs 1–5 · 5 ayahs". It scrolls with the ayahs. */
@Composable
internal fun PassageHeader(viewModel: LessonViewModel, copy: LessonCopy, work: LessonUi.Working, overline: String?) {
    val colors = QhTheme.colors
    val language = LocalAppLanguage.current
    val names by viewModel.chapterNames.collectAsState()
    val range = work.card.range
    val title = viewModel.surahTitle(range.surah, language, names)
    val arabic = viewModel.surahArabicName(range.surah, names)
    val family = getQuranFontFamily()
    val type = QhTheme.type
    val arabicStyle = remember(type, family) { type.quranInline(family, 26.sp) }
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = QhSpacing.screen)
            .padding(top = QhSpacing.x2, bottom = QhSpacing.x2),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            if (overline != null) {
                // Sentence case and the secondary ink (the gold on the mint card is under 4.5:1).
                Text(text = overline, style = type.label, color = colors.inkSecondary)
            }
            Text(
                text = title,
                style = type.title1,
                color = colors.ink,
                modifier = Modifier.semantics { heading() },
            )
            // "Ayahs 1–3" is not said (the rings show the numbers); a passage of several parts still names the part.
            if (work.chunks.size > 1 && work.progress.phase != CardPhase.Whole) {
                Text(
                    text = LessonDays.rangeLine(
                        copy, rememberLessonListenCopy(), range, work.chunks, work.chunkIndex, false,
                    ),
                    style = type.callout,
                    color = colors.inkSecondary,
                )
            }
        }
        if (arabic.isNotEmpty()) {
            Text(
                text = displayQuranText(arabic),
                style = arabicStyle,
                color = colors.primary,
                modifier = Modifier.padding(start = QhSpacing.x3),
            )
        }
    }
}

/**
 * The one line of what to do in this step, in plain words. It is drawn only in the person's first lesson ([visible]); the translation
 * switch lives in the "⋯" menu of the lesson.
 */
@Composable
internal fun PhaseHint(text: String, visible: Boolean = true) {
    if (!visible) return
    Text(
        text = text,
        style = QhTheme.type.callout,
        color = QhTheme.colors.inkSecondary,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = QhSpacing.screen)
            .padding(bottom = QhSpacing.x1),
    )
}

@Composable
internal fun PassageLoading() {
    Column(
        Modifier.padding(horizontal = QhSpacing.screen, vertical = QhSpacing.x4),
        verticalArrangement = Arrangement.spacedBy(QhSpacing.x4),
    ) {
        Skeleton(Modifier.fillMaxWidth().size(width = 300.dp, height = 70.dp))
        Skeleton(Modifier.fillMaxWidth().size(width = 300.dp, height = 70.dp))
    }
}

// -- Text ---------------------------------------------------------------------------------------------------

/** The Arabic text of the passage at the reading size of the person (the same as the reader's "Aa"). */
@Composable
internal fun rememberLessonArabicStyle(): TextStyle {
    val settings = LocalAppSettings.current
    val family = getQuranFontFamily()
    val type = QhTheme.type
    val size = ReadingSizes.clampArabic(settings.readingFontSize)
    return remember(type, family, size) {
        type.quranBody(family, size.sp).copy(
            lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
        )
    }
}

/** The translation under an ayah at the translation size of the person (sp, so it follows the font scale of the system). */
@Composable
internal fun rememberLessonTranslationStyle(): TextStyle {
    val uiPrefs = koinInject<UiPrefs>()
    val size by uiPrefs.translationTextSize.collectAsState()
    val base = QhTheme.type.body
    return remember(base, size) { base.copy(fontSize = size.sp, lineHeight = (size * 1.5f).sp) }
}

// -- Listen -------------------------------------------------------------------------------------------------

@Composable
private fun ListenPhase(viewModel: LessonViewModel, copy: LessonCopy, work: LessonUi.Working) {
    val uiPrefs = koinInject<UiPrefs>()
    val liveAudio by viewModel.audioState.collectAsState()
    val ayahRepeats by uiPrefs.lessonAyahRepeats.collectAsState()
    val listenCopy = rememberListenCopy()
    val lessonListenCopy = rememberLessonListenCopy()
    val progress by viewModel.listenProgress.collectAsState()
    // The line of what to do is for the first lesson only (no lesson completed yet).
    val firstLesson = viewModel.isFirstLesson.collectAsState().value
    // The «Similar to … — compare» link is for people who have memorized something by now, not for the first lessons.
    val showSimilar by viewModel.showSimilarCompare.collectAsState()
    val translation = rememberPassageTranslation(viewModel, work)
    val shown = rememberChunkAyahs(work)
    // DEBUG screenshots: `qhDemoState=echo` freezes the listening in "your turn" on the second ayah (ring 4 of 6 seconds), no sound.
    val audio = if (DemoScreenshot.mode == "echo") {
        RecallAudioState(ayah = (shown.getOrNull(1) ?: shown.firstOrNull())?.numberInSurah, playing = true, silenceSeconds = 4, silenceTotalSeconds = 6)
    } else {
        liveAudio
    }
    // The whole sequence has played to its end by itself: on to "Read" (leaving the phase, pausing or restarting never gets here).
    val finished = progress?.done == true
    LaunchedEffect(finished) {
        if (finished) viewModel.onListenFinished(work)
    }
    val running = progress?.takeIf { !it.done }
    // "Next" turns into the main button once this part was played (the play button used, or the sound ran through).
    var played by rememberSaveable(work.card.key, work.chunkIndex) { mutableStateOf(false) }
    // Also when the sound failed (no network, not downloaded): "Next" is the main button, the part is read by the text.
    LaunchedEffect(audio.playing, finished, audio.hasError) {
        if (audio.playing || finished || audio.hasError) played = true
    }
    // Where the listening is, always: "Ayah 2 of 6 · repeat 1 of 3" (before it starts, the first ayah).
    val place = running?.place?.label(lessonListenCopy) ?: lessonListenCopy.ayahProgress(1, shown.size, 1, ayahRepeats)

    // A wide window: the ayah big, the steps and the passage beside it (or under it, upright); the phone keeps the one column below.
    if (LocalWindowLayout.current.wide) {
        val arabicStyle = rememberLessonArabicStyle()
        val follow = remember(audio.playing) { WordFollow(playing = audio.playing) }
        WideLessonLayout(
            viewModel = viewModel,
            copy = copy,
            work = work,
            big = shown.firstOrNull { it.numberInSurah == audio.ayah.takeIf { audio.active } } ?: shown.firstOrNull(),
            follow = follow,
            translation = translation,
            hint = copy.listenStepHint.takeIf { firstLesson },
            passage = { passageModifier, header ->
                PassageList(
                    ayahs = shown,
                    current = audio.ayah.takeIf { audio.active },
                    arabicStyle = arabicStyle,
                    onTap = null,
                    modifier = passageModifier,
                    follow = follow,
                    similarHints = showSimilar,
                    translation = translation,
                    linkAyahs = if (work.chunkIndex == 0) work.linkAyahs else emptyList(),
                    linkTitle = copy.linkTitle,
                    header = header,
                )
            },
            controls = {
                ListenStatusLine(
                    place = place,
                    yourTurn = listenCopy.yourTurn,
                    secondsShort = listenCopy.secondsShort,
                    remaining = audio.silenceSeconds,
                    active = audio.yourTurn,
                )
                ListenControls(
                    copy = copy,
                    playing = audio.playing,
                    silenceRemaining = audio.silenceSeconds,
                    silenceTotal = audio.silenceTotalSeconds,
                    yourTurn = audio.yourTurn,
                    played = played,
                    onReplay = { viewModel.replayListen(work) },
                    onPlay = { viewModel.toggleListen(work) },
                    onNext = { viewModel.next(work) },
                )
            },
        )
        return
    }

    Column(Modifier.fillMaxSize()) {
        PassageList(
            ayahs = shown,
            current = audio.ayah.takeIf { audio.active },
            arabicStyle = rememberLessonArabicStyle(),
            onTap = null,
            modifier = Modifier.weight(1f),
            follow = remember(audio.playing) { WordFollow(playing = audio.playing) },
            similarHints = showSimilar,
            translation = translation,
            linkAyahs = if (work.chunkIndex == 0) work.linkAyahs else emptyList(),
            linkTitle = copy.linkTitle,
            header = {
                Column {
                    StepBar(viewModel, copy, work)
                    PassageHeader(viewModel, copy, work, overline = null)
                    PhaseHint(text = copy.listenStepHint, visible = firstLesson)
                }
            },
        )
        LessonBottomBar {
            ListenStatusLine(
                place = place,
                yourTurn = listenCopy.yourTurn,
                secondsShort = listenCopy.secondsShort,
                remaining = audio.silenceSeconds,
                active = audio.yourTurn,
            )
            ListenControls(
                copy = copy,
                playing = audio.playing,
                silenceRemaining = audio.silenceSeconds,
                silenceTotal = audio.silenceTotalSeconds,
                yourTurn = audio.yourTurn,
                played = played,
                onReplay = { viewModel.replayListen(work) },
                onPlay = { viewModel.toggleListen(work) },
                onNext = { viewModel.next(work) },
            )
        }
    }
}

/** "Ayah 2 of 6 · repeat 1 of 3" always, and "Your turn · 3 s" beside it while the echo silence runs (under it at large font scales). */
@Composable
private fun ListenStatusLine(place: String, yourTurn: String, secondsShort: String, remaining: Int, active: Boolean) {
    val colors = QhTheme.colors
    val turn = active && remaining > 0
    val stacked = LocalDensity.current.fontScale >= BarWrapFontScale
    if (stacked) {
        Column(Modifier.fillMaxWidth()) {
            Text(text = place, style = QhTheme.type.callout, color = colors.inkSecondary)
            if (turn) Text(text = "$yourTurn · $remaining $secondsShort", style = QhTheme.type.callout, color = colors.primary)
        }
    } else {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(text = place, style = QhTheme.type.callout, color = colors.inkSecondary, modifier = Modifier.weight(1f))
            if (turn) Text(text = "$yourTurn · $remaining $secondsShort", style = QhTheme.type.callout, color = colors.primary)
        }
    }
}

/**
 * Play with the echo ring, "Restart" (icon and text in one row, a standard button) and "Next". "Next" is quiet (tonal) until the part was
 * played once, then it becomes the main button; the play button is always the filled one. Two stacked rows at large font scales.
 */
@Composable
private fun ListenControls(
    copy: LessonCopy,
    playing: Boolean,
    silenceRemaining: Int,
    silenceTotal: Int,
    yourTurn: Boolean,
    played: Boolean,
    onReplay: () -> Unit,
    onPlay: () -> Unit,
    onNext: () -> Unit,
) {
    val wrapped = LocalDensity.current.fontScale >= BarWrapFontScale
    val play: @Composable () -> Unit = {
        Box(Modifier.size(PlayButtonSize + 12.dp), contentAlignment = Alignment.Center) {
            EchoRing(remaining = silenceRemaining, total = silenceTotal, active = yourTurn)
            PlayButton(playing = playing, label = if (playing) copy.listenPause else copy.listenPlay, onClick = tracked("listen_controls_play", onPlay))
        }
    }
    val restart: @Composable (Modifier) -> Unit = { modifier ->
        QhButton(
            text = copy.listenReplay,
            onClick = tracked("listen_controls_replay", onReplay),
            modifier = modifier,
            variant = QhButtonVariant.Tonal,
            icon = Icons.Rounded.Replay,
            haptic = HapticKind.Segment,
            maxLines = 2,
        )
    }
    val next: @Composable (Modifier) -> Unit = { modifier ->
        QhButton(
            text = copy.next,
            onClick = tracked("listen_controls_next", onNext),
            modifier = modifier,
            variant = QhButtonVariant.Primary,
            maxLines = 2,
        )
    }
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { play() }
    if (wrapped) {
        next(Modifier.fillMaxWidth())
        restart(Modifier.fillMaxWidth())
    } else {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(QhSpacing.x2), verticalAlignment = Alignment.CenterVertically) {
            restart(Modifier.weight(1f))
            next(Modifier.weight(1f))
        }
    }
}

@Composable
private fun PlayButton(playing: Boolean, label: String, onClick: () -> Unit) {
    val colors = QhTheme.colors
    Box(
        Modifier
            .size(PlayButtonSize)
            .pressable(onClick = onClick, haptic = HapticKind.Tick, shape = CircleShape, onClickLabel = label)
            .clip(CircleShape)
            .background(colors.primary),
        contentAlignment = Alignment.Center,
    ) {
        AnimatedPlayPauseIcon(playing = playing, tint = colors.onPrimary, contentDescription = label, modifier = Modifier.size(32.dp))
    }
}

/** The small sheet of the lesson: how many times every ayah sounds in "Listen" (there is no pass over the whole passage) and the echo. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ListenSettingsSheet(
    copy: LessonCopy,
    ayahRepeats: Int,
    echo: Boolean,
    onAyahRepeats: (Int) -> Unit,
    onEcho: (Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = QhTheme.colors
    val listenCopy = rememberListenCopy()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    QhSheet(onDismiss = onDismiss, sheetState = sheetState) {
        Column(verticalArrangement = Arrangement.spacedBy(QhSpacing.x3)) {
            Text(
                text = copy.settingsTitle,
                style = QhTheme.type.title1,
                color = colors.ink,
                modifier = Modifier.semantics { heading() },
            )
            Text(text = copy.ayahRepeatsLabel, style = QhTheme.type.title2, color = colors.ink)
            val ayahOptions = LESSON_AYAH_REPEATS_RANGE.toList()
            QhSegmentedControl(
                options = ayahOptions.map { it.toString() },
                selectedIndex = ayahOptions.indexOf(ayahRepeats).coerceAtLeast(0),
                onSelect = { onAyahRepeats(ayahOptions[it]) },
            )
            Text(
                text = copy.listenHint(ayahRepeats),
                style = QhTheme.type.callout,
                color = colors.inkSecondary,
                modifier = Modifier.padding(top = QhSpacing.x1),
            )
            // "I repeat after the reciter": silence for the person after every reading (task F1b).
            QhCard(contentPadding = PaddingValues(0.dp), modifier = Modifier.padding(top = QhSpacing.x2, bottom = QhSpacing.x2)) {
                QhSwitchRow(
                    title = listenCopy.echoSwitch,
                    checked = echo,
                    onCheckedChange = trackedValue("listen_settings_sheet_echo", onEcho),
                    description = listenCopy.echoSwitchHint,
                )
            }
        }
    }
}

/** "Listening settings" of the "⋯" menu: the sheet with the repeats and the echo, reading and writing the prefs itself. */
@Composable
internal fun ListenSettingsHost(copy: LessonCopy, onDismiss: () -> Unit) {
    val uiPrefs = koinInject<UiPrefs>()
    val ayahRepeats by uiPrefs.lessonAyahRepeats.collectAsState()
    val echo by uiPrefs.lessonEcho.collectAsState()
    ListenSettingsSheet(
        copy = copy,
        ayahRepeats = ayahRepeats,
        echo = echo,
        onAyahRepeats = uiPrefs::setLessonAyahRepeats,
        onEcho = uiPrefs::setLessonEcho,
        onDismiss = onDismiss,
    )
}

// -- Read ---------------------------------------------------------------------------------------------------

/** The ayahs of the part the person is on (all of them for a passage of one part). */
@Composable
internal fun rememberChunkAyahs(work: LessonUi.Working): List<AyahEntity> =
    remember(work.ayahs, work.chunk) {
        val chunk = work.chunk
        if (chunk == null) work.ayahs else work.ayahs.filter { it.numberInSurah in chunk.ayahs }
    }

@Composable
private fun ReadPhase(viewModel: LessonViewModel, copy: LessonCopy, work: LessonUi.Working) {
    val audio by viewModel.audioState.collectAsState()
    // The line of what to do is for the first lesson only (no lesson completed yet).
    val firstLesson = viewModel.isFirstLesson.collectAsState().value
    // The «Similar to … — compare» link is for people who have memorized something by now, not for the first lessons.
    val showSimilar by viewModel.showSimilarCompare.collectAsState()
    val translation = rememberPassageTranslation(viewModel, work)
    val listenCopy = rememberLessonListenCopy()
    val shown = rememberChunkAyahs(work)
    val wrapped = LocalDensity.current.fontScale >= BarWrapFontScale
    val repeats = work.readRepeats
    val repeat = work.progress.repeat.coerceIn(1, repeats)
    val last = repeat >= repeats
    // One counter: "Ayah 1 of 3 · 2 more times" (the place in the part, then the repeats that are left).
    val ayahIndex = (shown.indexOfFirst { it.numberInSurah == audio.ayah }.takeIf { audio.active && it >= 0 } ?: 0) + 1
    val arabicStyle = rememberLessonArabicStyle()
    val follow = remember(audio.playing) { WordFollow(playing = audio.playing) }
    val passage: @Composable (Modifier, (@Composable () -> Unit)?) -> Unit = { passageModifier, header ->
        PassageList(
            ayahs = shown,
            current = audio.ayah.takeIf { audio.active },
            arabicStyle = arabicStyle,
            onTap = { viewModel.toggleListenAyah(work, it) },
            modifier = passageModifier,
            follow = follow,
            similarHints = showSimilar,
            translation = translation,
            linkAyahs = if (work.chunkIndex == 0) work.linkAyahs else emptyList(),
            linkTitle = copy.linkTitle,
            header = header,
        )
    }
    val controls: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit = {
        ReadRepeatLine(text = listenCopy.ayahProgressLeft(ayahIndex, shown.size.coerceAtLeast(1), repeats - repeat))
        val pause: @Composable (Modifier) -> Unit = { modifier ->
            BarAction(Icons.Rounded.Pause, copy.listenPause, onClick = tracked("read_phase_stop_audio", viewModel::stopAudio), modifier = modifier)
        }
        val label = if (last) copy.startRecall else copy.next
        if (wrapped) {
            QhButton(text = label, onClick = tracked("read_phase_next") { viewModel.next(work) }, modifier = Modifier.fillMaxWidth(), maxLines = 2)
            if (audio.active) pause(Modifier.fillMaxWidth())
        } else {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(QhSpacing.x2), verticalAlignment = Alignment.CenterVertically) {
                if (audio.active) pause(Modifier.width(88.dp))
                QhButton(text = label, onClick = tracked("read_phase_next_2") { viewModel.next(work) }, modifier = Modifier.weight(1f), maxLines = 2)
            }
        }
    }
    // A wide window: the ayah big, the steps and the passage beside it (or under it, upright); the phone keeps the one column.
    if (LocalWindowLayout.current.wide) {
        WideLessonLayout(
            viewModel = viewModel,
            copy = copy,
            work = work,
            big = shown.firstOrNull { it.numberInSurah == audio.ayah.takeIf { audio.active } } ?: shown.firstOrNull(),
            follow = follow,
            translation = translation,
            hint = copy.readHint.takeIf { firstLesson },
            passage = passage,
            controls = controls,
        )
        return
    }
    Column(Modifier.fillMaxSize()) {
        passage(Modifier.weight(1f)) {
            Column {
                StepBar(viewModel, copy, work)
                PassageHeader(viewModel, copy, work, overline = null)
                PhaseHint(text = copy.readHint, visible = firstLesson)
            }
        }
        LessonBottomBar { controls() }
    }
}

/** "Ayah 1 of 3 · 2 more times": the one counter of the Read step (no second indicator beside it). */
@Composable
private fun ReadRepeatLine(text: String) {
    Text(text = text, style = QhTheme.type.title2, color = QhTheme.colors.ink, modifier = Modifier.fillMaxWidth())
}

/**
 * The passage as the reader shows it: a number ring with the number, the Arabic text. [current] is the ayah being heard
 * (a wash and a gold bar, and the list scrolls it into the middle); a tap on an ayah calls [onTap] when it is given.
 */
@Composable
internal fun PassageList(
    ayahs: List<AyahEntity>,
    current: Int?,
    arabicStyle: TextStyle,
    onTap: ((Int) -> Unit)?,
    modifier: Modifier = Modifier,
    /** F1a: the word that sounds is washed in the text of the [current] ayah (null: the passage is drawn without it). */
    follow: WordFollow? = null,
    /** F6: under an ayah that looks like one that is already memorized, the line "Similar to Al-A'raf 19 - compare" (Listen and Read only). */
    similarHints: Boolean = false,
    /** U8: the translation under every ayah while the chip is on (null: none). */
    translation: PassageTranslation? = null,
    /** UX26-K: the last ayahs of the previous passage, dimmed, under [linkTitle] ("Link with the last lesson"); not graded. */
    linkAyahs: List<AyahEntity> = emptyList(),
    linkTitle: String = "",
    /** Scrolls with the ayahs, above the first one (the step row, the surah and the hint). */
    header: (@Composable () -> Unit)? = null,
) {
    val headerCount = if (header != null) 1 else 0
    val linkCount = if (linkAyahs.isNotEmpty()) linkAyahs.size + 2 else 0
    val translationStyle = rememberLessonTranslationStyle()
    // The ayahs of this passage are being learned: they are not "already memorized" for the hints.
    val passage = remember(ayahs) { ayahs.mapTo(HashSet()) { AyahKey(it.surahNumber, it.numberInSurah) } }
    // The timings of the surah are read now, so that they are there when the first ayah sounds.
    if (follow != null) ayahs.firstOrNull()?.let { PrepareWordTimings(it.surahNumber) }
    val reduced = LocalReducedMotion.current
    val listState = rememberLazyListState()
    val latestReduced by rememberUpdatedState(reduced)
    LaunchedEffect(current) {
        val index = ayahs.indexOfFirst { it.numberInSurah == current }
        if (index >= 0) listState.centerItem(index + headerCount + linkCount, animate = !latestReduced)
    }
    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(start = readableSidePadding(inset = 0.dp), end = readableSidePadding(inset = 0.dp), bottom = QhSpacing.x4),
        modifier = modifier.fillMaxWidth(),
    ) {
        if (header != null) item(key = "header") { header() }
        if (linkAyahs.isNotEmpty()) {
            item(key = "link-title") {
                Text(
                    text = linkTitle,
                    style = QhTheme.type.label,
                    color = QhTheme.colors.inkSecondary,
                    modifier = Modifier
                        .padding(horizontal = QhSpacing.screen)
                        .padding(top = QhSpacing.x2)
                        .semantics { heading() },
                )
            }
            items(linkAyahs, key = { "link-${it.number}" }) { ayah ->
                PassageRow(
                    ayah = ayah,
                    marked = false,
                    arabicStyle = arabicStyle,
                    onTap = null,
                    translation = translation?.byAyah?.get(ayah.number),
                    footnotes = translation?.footnotes?.get(ayah.number),
                    translationStyle = translationStyle,
                    dimmed = true,
                )
            }
            item(key = "link-divider") {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = QhSpacing.screen)
                        .height(1.dp)
                        .background(QhTheme.colors.hairline),
                )
            }
        }
        items(ayahs, key = { it.number }) { ayah ->
            val marked = ayah.numberInSurah == current
            PassageRow(
                ayah = ayah,
                marked = marked,
                arabicStyle = arabicStyle,
                translationStyle = translationStyle,
                onTap = onTap,
                follow = if (marked) follow else null,
                similarHint = if (similarHints) passage else null,
                translation = translation?.byAyah?.get(ayah.number),
                footnotes = translation?.footnotes?.get(ayah.number),
                translationMissing = translation?.takeIf { it.missing && ayah === ayahs.first() },
            )
        }
    }
}

@Composable
internal fun PassageRow(
    ayah: AyahEntity,
    marked: Boolean,
    arabicStyle: TextStyle,
    onTap: ((Int) -> Unit)?,
    follow: WordFollow? = null,
    similarHint: Set<AyahKey>? = null,
    translation: String? = null,
    footnotes: String? = null,
    translationMissing: PassageTranslation? = null,
    translationStyle: TextStyle = QhTheme.type.callout,
    dimmed: Boolean = false,
) {
    val colors = QhTheme.colors
    val reduced = LocalReducedMotion.current
    val highlight by animateFloatAsState(
        targetValue = if (marked) 1f else 0f,
        animationSpec = if (reduced) tween(0) else tween(200),
        label = "passage-highlight",
    )
    val number = ayah.numberInSurah
    Row(
        Modifier
            .fillMaxWidth()
            .alpha(if (dimmed) 0.6f else 1f)
            .then(
                if (onTap != null) {
                    Modifier.pressable(onClick = tracked("passage_row_tap") { onTap(number) }, scale = 0.995f)
                } else {
                    Modifier
                },
            )
            .semantics { selected = marked }
            .drawBehind {
                if (highlight > 0f) {
                    drawRect(colors.readerHighlight.copy(alpha = colors.readerHighlight.alpha * highlight))
                    val barWidth = 3.dp.toPx()
                    val barHeight = size.height * highlight
                    drawRoundRect(
                        color = colors.gold,
                        topLeft = Offset(0f, (size.height - barHeight) / 2f),
                        size = Size(barWidth, barHeight),
                        cornerRadius = CornerRadius(barWidth / 2f),
                    )
                }
            }
            .heightIn(min = QhSpacing.minTouch)
            .padding(horizontal = QhSpacing.screen, vertical = QhSpacing.x2),
        horizontalArrangement = Arrangement.spacedBy(QhSpacing.x3),
    ) {
        // U9: the number sits in the line of the text (at the start side), so a short ayah takes a short row.
        AyahNumberRing(number = number, size = 30.dp, modifier = Modifier.padding(top = QhSpacing.x2))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(QhSpacing.x1)) {
            if (follow != null) {
                FollowedArabicText(
                    surah = ayah.surahNumber,
                    ayahInSurah = number,
                    words = remember(ayah) { displayWords(ayah.surahNumber, number, ayah.text) },
                    follow = follow,
                    style = arabicStyle,
                    color = colors.ink,
                    textAlign = TextAlign.Start,
                    modifier = Modifier.fillMaxWidth(),
                )
            } else {
                // Tajweed (F3b): the colours of the rules over this very text when the setting is on.
                TajweedArabicText(
                    surah = ayah.surahNumber,
                    ayahInSurah = number,
                    text = remember(ayah) { splitBismillah(ayah.surahNumber, number, ayah.text) },
                    style = arabicStyle,
                    color = colors.ink,
                    textAlign = TextAlign.Start,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (!translation.isNullOrBlank()) {
                FootnoteText(text = translation, footnotes = footnotes, style = translationStyle, color = colors.inkSecondary)
            } else if (translationMissing != null) {
                TranslationMissingNote(copy = translationMissing.copy, onRetry = translationMissing.onRetry)
            }
            if (similarHint != null) SimilarLessonHint(surah = ayah.surahNumber, ayah = number, passage = similarHint)
        }
    }
}

/** Scrolls so that the list item [index] sits in the middle of the list. */
private suspend fun LazyListState.centerItem(index: Int, animate: Boolean) {
    if (layoutInfo.viewportSize.height <= 0) return
    if (layoutInfo.visibleItemsInfo.none { it.index == index }) {
        if (animate) animateScrollToItem(index) else scrollToItem(index)
    }
    val item = layoutInfo.visibleItemsInfo.firstOrNull { it.index == index } ?: return
    val middle = (layoutInfo.viewportStartOffset + layoutInfo.viewportEndOffset) / 2f
    val delta = item.offset + item.size / 2f - middle
    if (abs(delta) < 8f) return
    if (animate) animateScrollBy(delta) else scrollBy(delta)
}
