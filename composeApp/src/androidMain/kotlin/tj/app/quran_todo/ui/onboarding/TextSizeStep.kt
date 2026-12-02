package tj.app.quran_todo.ui.onboarding

import tj.app.quran_todo.common.analytics.UiTelemetry
import tj.app.quran_todo.common.analytics.LocalTrackScreen
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import org.koin.compose.koinInject
import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.common.settings.LocalAppSettings
import tj.app.quran_todo.common.settings.LocalAppSettingsSetter
import tj.app.quran_todo.common.settings.ReadingSizes
import tj.app.quran_todo.common.theme.LocalReadingFontStyle
import tj.app.quran_todo.data.translation.TranslationChoice
import tj.app.quran_todo.ui.haptics.HapticKind
import tj.app.quran_todo.ui.haptics.LocalHaptics
import tj.app.quran_todo.ui.i18n.OnboardingCopy
import tj.app.quran_todo.ui.i18n.rememberSettingsCopy
import tj.app.quran_todo.ui.motion.LocalReducedMotion
import tj.app.quran_todo.ui.motion.QhMotion
import tj.app.quran_todo.ui.motion.orSnap
import tj.app.quran_todo.ui.settings.FatihaSecondAyah
import tj.app.quran_todo.ui.settings.ReaderPreviewCard
import tj.app.quran_todo.ui.settings.ReadingPreviewSource
import tj.app.quran_todo.ui.settings.TextPreset
import tj.app.quran_todo.ui.settings.TextPresets
import tj.app.quran_todo.ui.state.UiPrefs
import tj.app.quran_todo.ui.theme.QhSpacing
import tj.app.quran_todo.ui.theme.QhTheme
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Page 2 (onboarding v2): the text size, on its own. A live ayah (1:2, its translation in the chosen language) and a three-stop dial
 * (Normal, Large, Extra large). Drag the thumb or tap a stop; or pinch the ayah with two fingers. Every stop gives a tick and sets the
 * app text step and both reading sizes at once ([TextPresets]), so the ayah and the page itself grow under the finger. One finger on
 * the ayah still swipes the page; the dial keeps its own drags.
 */
@Composable
internal fun TextSizeStep(
    copy: OnboardingCopy,
    language: AppLanguage,
    /** The name of Al-Fatihah in the language of the app (from the catalog); null until the names are loaded. */
    surahName: String?,
) {
    val colors = QhTheme.colors
    val haptics = LocalHaptics.current
    val form = rememberSettingsCopy(language).form
    val uiPrefs = koinInject<UiPrefs>()
    val step by uiPrefs.uiTextStep.collectAsState()
    val translationSize by uiPrefs.translationTextSize.collectAsState()
    val settings = LocalAppSettings.current
    val setSettings = LocalAppSettingsSetter.current
    val arabicSize = settings.readingFontSize.coerceIn(ReadingSizes.MIN, ReadingSizes.MAX)
    val revision by TranslationChoice.store.revision.collectAsState()
    var translation by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(language, revision) { translation = ReadingPreviewSource.translation(language) }

    // Nine fine steps (owner 2026-12-01: three are not enough); Normal, Large and Extra large are steps 2, 4 and 6.
    val ladder = TextPresets.ladder
    val index = TextPresets.ladderIndex(step, arabicSize, translationSize)

    val latestSettings by rememberUpdatedState(settings)
    val choose: (Int) -> Unit = { target ->
        val to = target.coerceIn(0, ladder.lastIndex)
        val preset: TextPreset = ladder[to]
        val now = uiPrefs.uiTextStep.value to latestSettings.readingFontSize
        if (now != (preset.uiStep to preset.arabic) || uiPrefs.translationTextSize.value != preset.translation) {
            haptics.perform(HapticKind.Tick)
            uiPrefs.setUiTextStep(preset.uiStep)
            setSettings(latestSettings.copy(readingFontSize = ReadingSizes.clampArabic(preset.arabic)))
            uiPrefs.setTranslationTextSize(ReadingSizes.clampTranslation(preset.translation))
        }
    }
    val latestIndex by rememberUpdatedState(index)
    val pageDensity = LocalDensity.current
    val dialDensity = remember { pageDensity }

    // The ayah grows with the size, so it scrolls in its own area; the dial stays put under the finger at the bottom.
    Column(
        Modifier
            .fillMaxSize()
            .padding(horizontal = QhSpacing.screen)
            .padding(top = QhSpacing.x2, bottom = QhSpacing.x4),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = copy.textTitle,
            style = QhTheme.type.display,
            color = colors.ink,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { heading() },
        )
        Spacer(Modifier.height(QhSpacing.x2))
        CrossfadeText(
            text = copy.textHint,
            style = QhTheme.type.body,
            color = colors.inkSecondary,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(QhSpacing.x4))
        Box(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
        ) {
            ReaderPreviewCard(
                caption = if (surahName == null) "1:2" else "$surahName · 1:2",
                ayahs = listOf(FatihaSecondAyah),
                fontStyle = LocalReadingFontStyle.current,
                fontSize = arabicSize,
                translation = translation,
                translationSize = translationSize,
                modifier = Modifier.pinchToStep { delta -> choose(latestIndex + delta) },
            )
        }
        Spacer(Modifier.height(QhSpacing.x4))
        // The size changes the density of the page; a pointer node resets its gesture on every density change, so the dial keeps
        // the density the page opened with and the finger can run across all three stops in one drag.
        CompositionLocalProvider(LocalDensity provides dialDensity) {
            SizeDial(
                index = index,
                stops = ladder.size,
                anchors = TextPresets.ladderAnchors.mapValues { form.presetName(it.value) },
                onChoose = choose,
            )
        }
    }
}

/**
 * Two fingers on the element: every [PinchStep] of scale change calls [onStep] with +1 (apart) or -1 (together). One finger is left
 * alone, so the page swipe behind it still works.
 */
private fun Modifier.pinchToStep(onStep: (Int) -> Unit): Modifier = pointerInput(Unit) {
    awaitEachGesture {
        awaitFirstDown(requireUnconsumed = false)
        var scale = 1f
        do {
            val event = awaitPointerEvent()
            val fingers = event.changes.count { it.pressed }
            if (fingers >= 2) {
                scale *= event.calculateZoom()
                if (scale > 1f + PinchStep) {
                    onStep(1)
                    scale = 1f
                } else if (scale < 1f - PinchStep) {
                    onStep(-1)
                    scale = 1f
                }
                event.changes.forEach { it.consume() }
            }
        } while (event.changes.any { it.pressed })
    }
}

private const val PinchStep = 0.18f

/**
 * The size dial: a small "A" and a large "A" at the ends of a track with three stops, the stop names under it. The thumb follows the
 * finger and springs to the nearest stop; crossing a stop chooses it (with a tick). A tap on the track or a name jumps there.
 */
@Composable
private fun SizeDial(index: Int, stops: Int, anchors: Map<Int, String>, onChoose: (Int) -> Unit) {
    val screen = LocalTrackScreen.current
    val colors = QhTheme.colors
    val density = LocalDensity.current
    val reduced = LocalReducedMotion.current
    val scope = rememberCoroutineScope()
    val latestIndex by rememberUpdatedState(index)
    val latestChoose by rememberUpdatedState(onChoose)
    Column(
        Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {
                stateDescription = anchors[index] ?: "${index + 1} / $stops"
                progressBarRangeInfo = ProgressBarRangeInfo(index.toFloat(), 0f..(stops - 1).toFloat(), steps = stops - 2)
                setProgress { value ->
                    latestChoose(value.roundToInt())
                    true
                }
            },
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("A", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = colors.inkSecondary, modifier = Modifier.width(24.dp), textAlign = TextAlign.Center)
            BoxWithConstraints(
                Modifier
                    .weight(1f)
                    .height(48.dp)
                    .padding(horizontal = QhSpacing.x2),
            ) {
                val widthPx = with(density) { maxWidth.toPx() }
                val thumbPx = with(density) { ThumbSize.toPx() }
                val travel = (widthPx - thumbPx).coerceAtLeast(1f)
                val latestTravel by rememberUpdatedState(travel)
                // The thumb lives in fractions of the track (0..1): the page grows while the finger is down, and a width change
                // must neither strand the thumb between stops nor restart the gesture.
                val stopFraction: (Int) -> Float = { it.toFloat() / (stops - 1) }
                val stopX: (Int) -> Float = { travel * stopFraction(it) }
                val thumb = remember { Animatable(stopFraction(index)) }
                var dragging by remember { mutableStateOf(false) }
                LaunchedEffect(index) {
                    if (!dragging) {
                        if (reduced) thumb.snapTo(stopFraction(index)) else thumb.animateTo(stopFraction(index), QhMotion.bouncy())
                    }
                }
                val nearest: (Float) -> Int = { f -> (f * (stops - 1)).roundToInt().coerceIn(0, stops - 1) }
                val settle: () -> Unit = {
                    dragging = false
                    scope.launch {
                        if (reduced) thumb.snapTo(stopFraction(latestIndex)) else thumb.animateTo(stopFraction(latestIndex), QhMotion.bouncy<Float>())
                    }
                }
                val trackModifier = Modifier
                    .pointerInput(Unit) {
                        detectTapGestures { offset ->
                            UiTelemetry.tap(screen, "text_size_track")
                            latestChoose(nearest((offset.x - thumbPx / 2) / latestTravel)) }
                    }
                    .pointerInput(Unit) {
                        try {
                            detectHorizontalDragGestures(
                                onDragStart = { offset ->
                                    dragging = true
                                    scope.launch { thumb.snapTo(((offset.x - thumbPx / 2) / latestTravel).coerceIn(0f, 1f)) }
                                },
                                onDragEnd = settle,
                                onDragCancel = settle,
                            ) { change, dx ->
                                change.consume()
                                val f = (thumb.value + dx / latestTravel).coerceIn(0f, 1f)
                                scope.launch { thumb.snapTo(f) }
                                val stop = nearest(f)
                                if (stop != latestIndex) latestChoose(stop)
                            }
                        } finally {
                            if (dragging) settle()
                        }
                    }
                Box(Modifier.fillMaxWidth().height(48.dp).then(trackModifier), contentAlignment = Alignment.CenterStart) {
                    // The track, the part already passed, and the stop dots.
                    Box(
                        Modifier
                            .padding(horizontal = ThumbSize / 2)
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(CircleShape)
                            .background(colors.surfaceStrong),
                    )
                    Box(
                        Modifier
                            .padding(start = ThumbSize / 2)
                            .width(with(density) { (thumb.value * travel).toDp() })
                            .height(6.dp)
                            .clip(CircleShape)
                            .background(colors.primary),
                    )
                    repeat(stops) { stop ->
                        val reached = stop <= index
                        val dot by animateColorAsState(
                            if (reached) colors.primary else colors.inkTertiary,
                            QhMotion.snappy<Color>().orSnap(),
                            label = "dial-dot",
                        )
                        // The named stops are larger dots; the steps between them are small ticks.
                        val dotSize = if (stop in anchors) 10.dp else 6.dp
                        Box(
                            Modifier
                                .offset { IntOffset((stopX(stop) + thumbPx / 2 - (dotSize / 2).toPx()).roundToInt(), 0) }
                                .size(dotSize)
                                .clip(CircleShape)
                                .background(dot),
                        )
                    }
                    val grow by animateFloatAsState(if (dragging) 1.12f else 1f, QhMotion.press<Float>().orSnap(), label = "thumb-grow")
                    Box(
                        Modifier
                            .offset { IntOffset((thumb.value * travel).roundToInt(), 0) }
                            .size(ThumbSize * grow)
                            .shadow(6.dp, CircleShape)
                            .clip(CircleShape)
                            .background(colors.surface),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(colors.primary),
                        )
                    }
                }
            }
            Text("A", fontSize = 26.sp, fontWeight = FontWeight.SemiBold, color = colors.ink, modifier = Modifier.width(28.dp), textAlign = TextAlign.Center)
        }
        Spacer(Modifier.height(QhSpacing.x1))
        // The names stand under their own stops (2, 4, 6 of 0..8); a tap on a name jumps there.
        Layout(
            content = {
                anchors.forEach { (stop, label) ->
                    val chosen = stop == index
                    val ink by animateColorAsState(
                        if (chosen) colors.primary else colors.inkSecondary,
                        QhMotion.snappy<Color>().orSnap(),
                        label = "dial-label",
                    )
                    Text(
                        text = label,
                        style = QhTheme.type.callout,
                        fontWeight = if (chosen) FontWeight.SemiBold else FontWeight.Normal,
                        color = ink,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        modifier = Modifier
                            .clip(QhTheme.shapes.sm)
                            .pointerInput(stop) { detectTapGestures { UiTelemetry.tap(screen, "text_size_stop"); latestChoose(stop) } }
                            .padding(horizontal = QhSpacing.x1, vertical = QhSpacing.x2),
                    )
                }
            },
            modifier = Modifier.fillMaxWidth(),
        ) { measurables, constraints ->
            val width = constraints.maxWidth
            // The track starts after the small "A" (24dp) and the padding, and ends before the large "A" (28dp).
            val trackStart = (24.dp + QhSpacing.x2 + ThumbSize / 2).roundToPx()
            val trackEnd = width - (28.dp + QhSpacing.x2 + ThumbSize / 2).roundToPx()
            val slot = (trackEnd - trackStart) * 2 / (stops - 1)
            val placeables = measurables.map { it.measure(Constraints(maxWidth = slot.coerceAtLeast(1))) }
            val height = placeables.maxOfOrNull { it.height } ?: 0
            layout(width, height) {
                anchors.keys.toList().forEachIndexed { i, stop ->
                    val p = placeables[i]
                    val center = trackStart + (trackEnd - trackStart) * stop / (stops - 1)
                    p.placeRelative((center - p.width / 2).coerceIn(0, width - p.width), 0)
                }
            }
        }
    }
}

private val ThumbSize = 32.dp
