package tj.app.quran_todo.ui.feed

import tj.app.quran_todo.common.analytics.UiTelemetry
import tj.app.quran_todo.common.analytics.LocalTrackScreen
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.unit.Velocity
import kotlin.math.abs
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import tj.app.quran_todo.ui.components.AyahSkeleton
import tj.app.quran_todo.ui.components.LoadingGateBox
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import tj.app.quran_todo.ui.states.StateKind
import tj.app.quran_todo.ui.states.StateScreen
import tj.app.quran_todo.ui.states.StateView
import androidx.compose.ui.draw.clip
import androidx.compose.material3.Icon
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import tj.app.quran_todo.ui.adaptive.AdaptiveWidths
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.invisibleToUser
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import tj.app.quran_todo.common.settings.LocalAppSettings
import tj.app.quran_todo.common.utils.getQuranFontFamily
import tj.app.quran_todo.ui.i18n.FeedCopy
import tj.app.quran_todo.ui.i18n.ReadingCopy
import tj.app.quran_todo.ui.motion.LocalReducedMotion
import tj.app.quran_todo.ui.motion.pressable
import tj.app.quran_todo.ui.quran.displayQuranText
import tj.app.quran_todo.ui.theme.QhSpacing
import tj.app.quran_todo.ui.theme.QhTheme
import tj.app.quran_todo.ui.translation.styleFootnoteMarks

/** The faded edge of the text strip where an ayah goes on. */
private val FadeEdge = 24.dp

/** The arabic lags behind the page by this share of the page height while the pager moves (motion №13). */

/** How far the person pulls past the end of a page before it turns (as on iOS). */
private val PullStep = 48.dp

/**
 * One ayah on one screen (§3.3): the translation, big and centred (its size comes from the settings), the arabic above it, smaller and
 * muted (it can be turned off in «⋯»), the ayah number in its ring with the surah name under them, and nothing of the next ayah (the page fills the screen). A long ayah at a big size scrolls inside its page and is never cut.
 *
 * Gestures: a tap hides or shows the bars, a double tap sets the bookmark, a long press opens the preview of «Поделиться».
 */
@Composable
internal fun ScrollPage(
    ayah: FeedAyah?,
    showArabic: Boolean,
    textSize: Int,
    translationMissing: Boolean,
    isCurrent: Boolean,
    onStep: (Int) -> Unit,
    onAdjust: (Int) -> Unit,
    /** How far the pager is pulled from this page, in px: positive toward the next page. */
    pagerPull: () -> Float,
    copy: FeedCopy,
    reading: ReadingCopy,
    topSpace: Dp,
    bottomSpace: Dp,
    onTap: () -> Unit,
    onDoubleTap: () -> Unit,
    onLongPress: () -> Unit,
    onRetry: () -> Unit,
) {
    val colors = QhTheme.colors
    val type = QhTheme.type
    val reduced = LocalReducedMotion.current
    val quranFamily = getQuranFontFamily()
    val arabicSize = LocalAppSettings.current.readingFontSize
    // A long ayah scrolls inside its page.
    val scroll = rememberScrollState()
    // A pull past the end of a long ayah turns the page once it is 48 dp long, both ways, like on iOS (the pager alone only turns it after
    // a quarter of the screen). Only for a long ayah: a short one is turned by the pager itself, as on iOS. The pull is measured as the
    // pager's own offset when the finger lifts (once the pager moves it takes every later delta itself), so it is net: past the end and
    // back again turns nothing.
    val pullPx = with(LocalDensity.current) { PullStep.toPx() }
    val onStepNow by rememberUpdatedState(onStep)
    val pagerPullNow by rememberUpdatedState(pagerPull)
    val pull = remember(scroll) {
        object : NestedScrollConnection {
            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                if (scroll.maxValue > 0) {
                    val past = pagerPullNow()
                    if (past >= pullPx && !scroll.canScrollForward) {
                        onStepNow(1)
                    } else if (past <= -pullPx && !scroll.canScrollBackward) {
                        onStepNow(-1)
                    }
                }
                return Velocity.Zero
            }
        }
    }
    val screen = LocalTrackScreen.current
    Box(
        Modifier
            .fillMaxSize()
            .nestedScroll(pull)
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = { UiTelemetry.tap(screen, "page"); onTap() },
                    onDoubleTap = { UiTelemetry.gesture(screen, UiTelemetry.Gestures.DOUBLE_TAP, "page"); onDoubleTap() },
                    onLongPress = { UiTelemetry.gesture(screen, UiTelemetry.Gestures.LONG_PRESS, "page"); onLongPress() },
                )
            },
    ) {
        if (ayah == null) {
            // The text of this surah is not there yet (it appears in a moment), or it could not be read.
            if (isCurrent && translationMissing) {
                // The shared error state of the app: the generic words and the button «Ещё раз».
                StateView(StateScreen.GENERAL, StateKind.ERROR, modifier = Modifier.align(Alignment.Center)) { onRetry() }
            } else {
                // The text is on its way: the lines of an ayah on paper after 300 ms, "Loading..." after 5 s (still under reduced motion).
                LoadingGateBox(
                    loading = true,
                    modifier = Modifier.padding(top = topSpace + QhSpacing.x8, start = QhSpacing.screen, end = QhSpacing.screen),
                    skeleton = { AyahSkeleton(lines = 5) },
                ) {}
            }
            return@Box
        }
        val bodySize = textSize
        // The viewport of the text is the strip between the top bar and the row of actions; a long ayah scrolls inside it (clipped by
        // the scroll, so it never runs under the pill or the row) and a swipe past its end goes on to the pager.
        // A short ayah sits in the middle of the strip. The edges that go on are faded and a thin scrollbar shows the place.
        val barColor = colors.inkSecondary.copy(alpha = 0.55f)
        // The arabic stops growing past 1.3 of the font scale: at the big sizes of the system it would push the translation away.
        val fontScale = LocalDensity.current.fontScale
        val arabicCap = maxOf(1f, fontScale / 1.3f)
        BoxWithConstraints(
            Modifier
                .fillMaxSize()
                .padding(top = topSpace, bottom = bottomSpace)
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                .drawWithContent {
                    drawContent()
                    val edge = FadeEdge.toPx()
                    if (scroll.canScrollBackward) {
                        drawRect(
                            Brush.verticalGradient(listOf(Color.Transparent, Color.Black), startY = 0f, endY = edge),
                            size = Size(size.width, edge),
                            blendMode = BlendMode.DstIn,
                        )
                    }
                    if (scroll.canScrollForward) {
                        drawRect(
                            Brush.verticalGradient(listOf(Color.Black, Color.Transparent), startY = size.height - edge, endY = size.height),
                            topLeft = Offset(0f, size.height - edge),
                            size = Size(size.width, edge),
                            blendMode = BlendMode.DstIn,
                        )
                    }
                    if (scroll.maxValue > 0) {
                        val track = size.height
                        val thumb = (track * track / (track + scroll.maxValue)).coerceAtLeast(24.dp.toPx())
                        val top = (track - thumb) * scroll.value / scroll.maxValue
                        val width = 2.dp.toPx()
                        drawRoundRect(
                            barColor,
                            topLeft = Offset(size.width - width - 2.dp.toPx(), top),
                            size = Size(width, thumb),
                            cornerRadius = CornerRadius(width / 2f),
                        )
                    }
                },
        ) {
            Column(
                Modifier
                    .verticalScroll(scroll)
                    .heightIn(min = maxHeight)
                    // On a wide window the text keeps a reading width and the scroll area stays the whole window.
                    .padding(horizontal = maxOf(SideInset, (maxWidth - AdaptiveWidths.reading) / 2), vertical = QhSpacing.x2)
                    .semantics(mergeDescendants = true) {
                        // TalkBack: one ayah down or up without a swipe on the pager.
                        customActions = listOf(
                            CustomAccessibilityAction(reading.scrollNextAyah) { onAdjust(1); true },
                            CustomAccessibilityAction(reading.scrollPreviousAyah) { onAdjust(-1); true },
                        )
                    },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                if (showArabic) {
                    Text(
                        text = displayQuranText(ayah.arabic),
                        style = type.quranBody(quranFamily, (arabicSize * 0.72f / arabicCap).sp),
                        color = colors.inkSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                val translation = ayah.translation
                val markColor = colors.inkSecondary
                Text(
                    // The QuranEnc footnote marks small and raised, as in the reader; the characters stay as they are.
                    text = if (translation != null) {
                        buildAnnotatedString { append(translation); styleFootnoteMarks(translation, markColor) }
                    } else {
                        buildAnnotatedString { append(copy.noTranslation) }
                    },
                    style = type.body.copy(fontSize = (bodySize * 1.35f).sp, lineHeight = (bodySize * 1.35f * 1.5f).sp),
                    color = if (translation != null) colors.ink else colors.inkTertiary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = if (showArabic) QhSpacing.x6 else 0.dp),
                )
                // Which ayah this is, said once and plainly: the surah, its number and the ayah, «Аль-Фатиха · 1:4» (as on iOS).
                Text(
                    text = "${ayah.surahName} · ${ayah.reference}",
                    style = type.callout.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.inkSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = QhSpacing.x5, bottom = QhSpacing.x2),
                )
            }
        }
        // While a long ayah goes on below, a small arrow stands in the gap between the text and the row of actions (its centre about
        // 8 dp under the text strip, in the middle of the 16 dp gap: never on the faded last line and never on the row).
        if (isCurrent && scroll.canScrollForward) {
            Icon(
                imageVector = Icons.Rounded.KeyboardArrowDown,
                contentDescription = reading.ayahContinues,
                tint = colors.inkSecondary,
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = bottomSpace - 18.dp).size(20.dp),
            )
        }
    }
}

/**
 * The first-time chip «↑ Листайте вверх» (mockup ScrollFirst): it stands in the chrome just above the row of actions, fades with a tap
 * and goes at the first swipe. It does not hop (iOS has no hop either).
 */
@Composable
internal fun SwipeHint(hint: String, modifier: Modifier = Modifier) {
    val colors = QhTheme.colors
    Row(
        modifier
            .clip(QhTheme.shapes.full)
            .background(colors.primaryContainer)
            .padding(start = QhSpacing.x3, end = QhSpacing.x3 + 2.dp, top = QhSpacing.x1 + 2.dp, bottom = QhSpacing.x1 + 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(Icons.Rounded.ArrowUpward, contentDescription = null, tint = colors.onPrimaryContainer, modifier = Modifier.size(16.dp))
        Text(text = hint, style = QhTheme.type.label, color = colors.onPrimaryContainer)
    }
}
