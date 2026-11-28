package tj.app.quran_todo.ui.feed

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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

/** The air between the text strip and the peek of the next ayah. */
private val PeekGap = 8.dp

/** The arabic lags behind the page by this share of the page height while the pager moves (motion №13). */
private const val ArabicLag = 0.15f

/** The size of the hop of the first-time hint (motion №15). */
private val HintHop = 24.dp

/**
 * One ayah on one screen (§3.3): the translation, big and centred (its size comes from the settings), the arabic above it, smaller and
 * muted (it can be turned off in «⋯»), «2:255» under them, and the beginning of the next ayah peeking out over the bottom bar.
 * [pageOffset] is how far this page is from the middle of the pager (pages, signed); it only moves the arabic (№13), and it is read in a
 * graphics layer, so a swipe recomposes nothing. A long ayah at a big size scrolls inside its page and is never cut.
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
    pageOffset: () -> Float,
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
    val peekSpace = PeekHeight + (if (showHint) 24.dp else 0.dp)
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
                Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(text = copy.loadFailed, style = type.body, color = colors.inkSecondary, textAlign = TextAlign.Center)
                    Text(
                        text = copy.retry,
                        style = type.callout,
                        color = colors.primary,
                        modifier = Modifier
                            .pressable(onClick = onRetry, shape = QhTheme.shapes.md)
                            .heightIn(min = QhSpacing.minTouch)
                            .padding(QhSpacing.x3),
                    )
                }
            }
            return@Box
        }
        val size = textSize
        // The viewport of the text is the strip between the top bar and the peek of the next ayah; a long ayah scrolls inside it
        // (clipped by the scroll, so it never runs under the pill or the peek) and a swipe past its end goes on to the pager.
        Column(
            Modifier
                .fillMaxSize()
                .padding(top = topSpace, bottom = bottomSpace + peekSpace + PeekGap)
                .verticalScroll(rememberScrollState())
                .padding(start = QhSpacing.screen, end = EndInset, top = QhSpacing.x2, bottom = QhSpacing.x2)
                .semantics(mergeDescendants = true) {},
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            if (showArabic) {
                Text(
                    text = displayQuranText(ayah.arabic),
                    style = type.quranBody(quranFamily, (arabicSize * 0.72f).sp),
                    color = colors.inkSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            if (!reduced) translationY = pageOffset() * ArabicLag * this.size.height
                        },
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
                style = type.body.copy(fontSize = (size * 1.35f).sp, lineHeight = (size * 1.35f * 1.5f).sp),
                color = if (translation != null) colors.ink else colors.inkTertiary,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = if (showArabic) QhSpacing.x6 else 0.dp),
            )
            Text(
                text = ayah.reference,
                style = type.label,
                color = colors.inkTertiary,
                modifier = Modifier.padding(top = QhSpacing.x4, bottom = QhSpacing.x2),
            )
        }
        if (isCurrent && peek != null) {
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
    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier
                .fillMaxWidth()
                .height40()
                .semantics { invisibleToUser() }
                .graphicsLayer { translationY = hop.value }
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
        if (hint != null) {
            Text(
                text = hint,
                style = QhTheme.type.label,
                color = colors.inkSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = QhSpacing.x1),
            )
        }
    }
}

private fun Modifier.height40(): Modifier = this.then(Modifier.heightIn(min = PeekHeight, max = PeekHeight))
