package tj.app.quran_todo.ui.hifz

import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.material3.Text
import tj.app.quran_todo.common.audio.timing.wordRanges
import tj.app.quran_todo.ui.motion.LocalReducedMotion
import tj.app.quran_todo.ui.motion.QhMotion
import tj.app.quran_todo.ui.theme.QhTheme

/** The hidden ayah blurs on Android 12+; below it, rounded bars stand in for the words. */
private val BlurSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

private val VeilBlur = 14.dp
private const val VeilAlpha = 0.35f
private const val BarAlpha = 0.16f
private const val BarHeightOfLine = 0.4f

/** The blur a step of the hint melts from (motion 23). */
private const val RevealBlurPx = 12f
private const val RevealMillis = 250

/** Tatweel is a "letter" for Kotlin but never the first letter of a word. */
private const val Tatweel = 'ـ'

/**
 * The ayah in focus of the lesson's recall (phase 6), drawn at the step of the [HintLadder] it has reached: [level] 0 = hidden behind a
 * blur (or bars below Android 12), 1 = the first letter of the first word, 2 and 3 = the first word, 4 = the whole ayah. A step that
 * comes in melts out of a blur (motion 23: opacity and blur 12 to 0 in 250 ms; with reduced motion opacity only).
 *
 * [arabic] is the display text of the ayah (the Bismillah of the first ayah is already cut off). A screen reader hears "text is hidden"
 * ([hiddenLabel]) until the whole ayah is shown.
 */
@Composable
fun HintedAyah(
    arabic: String,
    level: Int,
    arabicStyle: TextStyle,
    hiddenLabel: String,
    modifier: Modifier = Modifier,
) {
    val colors = QhTheme.colors
    val reduced = LocalReducedMotion.current
    val ranges = remember(arabic) { wordRanges(arabic) }
    var previous by remember(arabic) { mutableIntStateOf(level) }
    val progress = remember(arabic) { Animatable(1f) }
    LaunchedEffect(arabic, level) {
        if (level == previous) return@LaunchedEffect
        if (level < previous) {
            previous = level
            progress.snapTo(1f)
            return@LaunchedEffect
        }
        progress.snapTo(0f)
        progress.animateTo(1f, tween(if (reduced) QhMotion.Short else RevealMillis, easing = QhMotion.EmphasizedDecelerate))
        previous = level
    }

    val now = remember(arabic, ranges, level) { visibleChars(arabic, ranges, level) }
    val before = remember(arabic, ranges, previous) { visibleChars(arabic, ranges, previous) }
    val fresh = remember(now, before) { BooleanArray(now.size) { now[it] && !before[it] } }
    val blurs = BlurSupported && !reduced
    var layout by remember(arabic) { mutableStateOf<TextLayoutResult?>(null) }

    val veil = remember(arabic, now) { spans(arabic, transparentChars = now) }
    Box(
        modifier
            .fillMaxWidth()
            .clearAndSetSemantics { contentDescription = if (level >= HintLadder.STEPS) arabic else hiddenLabel },
    ) {
        // The covered words: blurred on 12+, bars below.
        Text(
            text = veil,
            style = arabicStyle,
            color = if (BlurSupported) colors.ink.copy(alpha = VeilAlpha) else Color.Transparent,
            textAlign = TextAlign.Start,
            onTextLayout = { layout = it },
            modifier = Modifier
                .fillMaxWidth()
                .then(if (BlurSupported) Modifier.blur(VeilBlur) else Modifier)
                .then(if (!BlurSupported) Modifier.drawBehind { drawBars(layout, colors.ink.copy(alpha = BarAlpha)) } else Modifier),
        )
        // What the earlier steps opened: stays sharp.
        if (before.any { it }) {
            Text(
                text = spans(arabic, shownChars = before, shownColor = colors.ink),
                style = arabicStyle,
                color = Color.Transparent,
                textAlign = TextAlign.Start,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        // What the step that just came opened: melts in.
        if (fresh.any { it }) {
            Text(
                text = spans(arabic, shownChars = fresh, shownColor = colors.ink),
                style = arabicStyle,
                color = Color.Transparent,
                textAlign = TextAlign.Start,
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        val p = progress.value
                        alpha = p
                        if (blurs && p < 1f) {
                            val radius = (1f - p) * RevealBlurPx
                            renderEffect = BlurEffect(radius, radius, TileMode.Decal)
                        }
                    },
            )
        }
    }
}

/** Which characters of [arabic] are readable at [level]. */
internal fun visibleChars(arabic: String, ranges: List<IntRange>, level: Int): BooleanArray {
    val result = BooleanArray(arabic.length)
    fun show(range: IntRange) {
        for (i in range) if (i in result.indices) result[i] = true
    }
    when {
        level >= HintLadder.STEPS -> show(arabic.indices)
        level >= 2 -> ranges.firstOrNull()?.let(::show)
        level == 1 -> ranges.firstOrNull()?.let { word -> firstLetterRange(arabic, word)?.let(::show) }
    }
    return result
}

/** The first letter of the word with the marks that belong to it (its vowel), as a range of characters. */
internal fun firstLetterRange(arabic: String, word: IntRange): IntRange? {
    val start = word.firstOrNull { it in arabic.indices && arabic[it].isLetter() && arabic[it] != Tatweel } ?: return null
    var end = start
    while (end + 1 <= word.last && end + 1 in arabic.indices && arabic[end + 1].category == CharCategory.NON_SPACING_MARK) end++
    return start..end
}

/** [arabic] with the characters of [transparentChars] left as they are and the rest transparent, or only [shownChars] coloured [shownColor]. */
private fun spans(arabic: String, transparentChars: BooleanArray): AnnotatedString = buildAnnotatedString {
    append(arabic)
    runs(transparentChars) { range -> addStyle(SpanStyle(color = Color.Transparent), range.first, range.last + 1) }
}

private fun spans(arabic: String, shownChars: BooleanArray, shownColor: Color): AnnotatedString = buildAnnotatedString {
    append(arabic)
    runs(shownChars) { range -> addStyle(SpanStyle(color = shownColor), range.first, range.last + 1) }
}

private inline fun runs(flags: BooleanArray, onRun: (IntRange) -> Unit) {
    var i = 0
    while (i < flags.size) {
        if (!flags[i]) {
            i++
            continue
        }
        var j = i
        while (j + 1 < flags.size && flags[j + 1]) j++
        onRun(i..j)
        i = j + 1
    }
}

/** Rounded bars where the text is, one per line, for Android below 12 (no blur there). */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawBars(layout: TextLayoutResult?, color: Color) {
    layout ?: return
    for (line in 0 until layout.lineCount) {
        val left = layout.getLineLeft(line)
        val right = layout.getLineRight(line)
        val top = layout.getLineTop(line)
        val bottom = layout.getLineBottom(line)
        val height = (bottom - top) * BarHeightOfLine
        val y = (top + bottom) / 2f - height / 2f
        drawRoundRect(color, Offset(left, y), Size(right - left, height), CornerRadius(height / 2f))
    }
}
