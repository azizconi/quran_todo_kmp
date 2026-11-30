package tj.app.quran_todo.ui.feed

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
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
import tj.app.quran_todo.ui.components.AyahNumberRing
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

/** How much of the next ayah peeks out under the current one. */
internal val PeekHeight = 40.dp

/** The faded edge of the text strip where an ayah goes on. */
private val FadeEdge = 24.dp

/** The air between the text strip and the peek of the next ayah. */
private val PeekGap = 8.dp

/** The arabic lags behind the page by this share of the page height while the pager moves (motion №13). */

/** The size of the hop of the first-time hint (motion №15). */
private val HintHop = 24.dp

/**
 * One ayah on one screen (§3.3): the translation, big and centred (its size comes from the settings), the arabic above it, smaller and
 * muted (it can be turned off in «⋯»), the ayah number in its ring with the surah name under them, and the beginning of the next ayah
 * peeking out over the bottom bar. A long ayah at a big size scrolls inside its page and is never cut.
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
    peek: String?,
    showHint: Boolean,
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
    val peekSpace = PeekHeight + (if (showHint) 44.dp else 0.dp)
    Box(
        Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTapGestures(onTap = { onTap() }, onDoubleTap = { onDoubleTap() }, onLongPress = { onLongPress() })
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
        // The viewport of the text is the strip between the top bar and the peek of the next ayah; a long ayah scrolls inside it
        // (clipped by the scroll, so it never runs under the pill or the peek) and a swipe past its end goes on to the pager.
        // A short ayah sits in the middle of the strip. The edges that go on are faded and a thin scrollbar shows the place.
        val scroll = rememberScrollState()
        val barColor = colors.inkSecondary.copy(alpha = 0.55f)
        // The arabic stops growing past 1.3 of the font scale: at the big sizes of the system it would push the translation away.
        val fontScale = LocalDensity.current.fontScale
        val arabicCap = maxOf(1f, fontScale / 1.3f)
        BoxWithConstraints(
            Modifier
                .fillMaxSize()
                .padding(top = topSpace, bottom = bottomSpace + peekSpace + PeekGap)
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
                    .padding(start = QhSpacing.screen, end = EndInset, top = QhSpacing.x2, bottom = QhSpacing.x2)
                    .semantics(mergeDescendants = true) {},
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
                // Which ayah this is, said once and plainly: its number in the ring and the name of the surah (as on iOS).
                Row(
                    Modifier
                        .padding(top = QhSpacing.x5, bottom = QhSpacing.x2)
                        .clearAndSetSemantics { contentDescription = "${ayah.surahName}, ${ayah.ayah}" },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(QhSpacing.x2),
                ) {
                    AyahNumberRing(number = ayah.ayah, size = 30.dp)
                    Text(
                        text = ayah.surahName,
                        style = type.callout.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.inkSecondary,
                        maxLines = 1,
                    )
                }
            }
        }
        // While a long ayah goes on below, a small arrow stands instead of the peek of the next one.
        if (isCurrent && scroll.canScrollForward) {
            Icon(
                imageVector = Icons.Rounded.KeyboardArrowDown,
                contentDescription = reading.ayahContinues,
                tint = colors.inkSecondary,
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = bottomSpace + 8.dp).size(28.dp),
            )
        }
        if (isCurrent && peek != null && !scroll.canScrollForward) {
            NextPeek(
                text = peek,
                hint = if (showHint) reading.scrollHint else null,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = bottomSpace)
                    .padding(start = QhSpacing.screen, end = EndInset),
            )
        }
    }
}

/**
 * The beginning of the next ayah, 40 dp high and fading out downwards, so it is clear that there is more. The first time it hops once
 * (motion №15) and «Листайте вверх» stands under it until the first swipe; under «reduce motion» there is only the words.
 */
@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
@Composable
private fun NextPeek(text: String, hint: String?, modifier: Modifier = Modifier) {
    val colors = QhTheme.colors
    val reduced = LocalReducedMotion.current
    val hop = remember { Animatable(0f) }
    val hopPx = with(LocalDensity.current) { HintHop.toPx() }
    LaunchedEffect(hint != null, reduced) {
        if (hint != null && !reduced) {
            delay(800)
            hop.animateTo(-hopPx, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium))
            hop.animateTo(0f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow))
        }
    }
    val background = colors.bg
    Column(modifier.fillMaxWidth().graphicsLayer { translationY = hop.value }, horizontalAlignment = Alignment.CenterHorizontally) {
        if (hint != null) {
            // The first time only (mockup ScrollFirst): a green chip «↑ Листайте вверх» over the peek of the next ayah.
            Row(
                Modifier
                    .padding(bottom = QhSpacing.x2)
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
        Box(
            Modifier
                .fillMaxWidth()
                .height40()
                .semantics { invisibleToUser() }
                .clipToBounds()
                .drawWithContent {
                    drawContent()
                    drawRect(Brush.verticalGradient(listOf(Color.Transparent, background)))
                },
        ) {
            Text(
                text = text,
                style = QhTheme.type.body,
                color = colors.inkTertiary,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Clip,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

private fun Modifier.height40(): Modifier = this.then(Modifier.heightIn(min = PeekHeight, max = PeekHeight))
