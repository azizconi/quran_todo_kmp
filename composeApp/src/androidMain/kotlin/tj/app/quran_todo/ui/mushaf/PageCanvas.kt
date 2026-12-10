package tj.app.quran_todo.ui.mushaf

import tj.app.quran_todo.common.analytics.UiTelemetry
import tj.app.quran_todo.common.analytics.LocalTrackScreen
import tj.app.quran_todo.ui.haptics.LocalHaptics
import tj.app.quran_todo.ui.haptics.HapticKind
import android.os.Build
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import tj.app.quran_todo.common.mushaf.MushafWord
import tj.app.quran_todo.ui.motion.LocalReducedMotion
import androidx.compose.ui.graphics.lerp as lerpColor
import androidx.compose.ui.util.lerp
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import tj.app.quran_todo.common.mushaf.AyahKey
import tj.app.quran_todo.common.similar.PageColoring
import tj.app.quran_todo.ui.similar.GroupColors
import tj.app.quran_todo.ui.similar.groupColors
import tj.app.quran_todo.ui.theme.QhColors
import tj.app.quran_todo.ui.theme.QhTheme

/** How an ayah is drawn: as it is, dimmed (outside "Check yourself"), marked hard, or hidden (the one being recalled, the ones waiting). */
internal enum class AyahLook { Normal, Dimmed, Hard, Hidden, Waiting }

/** What marks the ayahs of a page: the picked one, the one that sounds, and the looks of "Check yourself". */
@Immutable
internal class PageMarks(
    val selected: AyahKey? = null,
    val playing: AyahKey? = null,
    /** The ayah of "Check yourself" that is being recalled: it has the underlay too, also while it is hidden. */
    val current: AyahKey? = null,
    val looks: Map<AyahKey, AyahLook> = emptyMap(),
    /** «По памяти»: the words of a hidden ayah already read (positions 1..n) are drawn as they are, one by one. */
    val openWords: Map<AyahKey, Int> = emptyMap(),
    /** «По памяти»: the words the check found wrong (positions from 1), drawn in the colour of a mistake. */
    val flagged: Map<AyahKey, Set<Int>> = emptyMap(),
    /** «По памяти»: pale bars lie under the hidden lines, so a blurred page keeps the shape of its lines. */
    val veil: Boolean = false,
    /** «По памяти»: how the hidden words look (blurred, first letters only, or nothing). */
    val level: MemoryVeil = MemoryVeil.Outline,
    /** «По памяти»: the words «Подсказка» opened and that were not mistakes (positions from 1): drawn in gold. */
    val hinted: Map<AyahKey, Set<Int>> = emptyMap(),
    /** «Текст виден»: the word the voice is on (its ayah and its position from 1): drawn in the accent colour. */
    val voiceWord: Pair<AyahKey, Int>? = null,
) {
    fun lookOf(key: AyahKey): AyahLook = looks[key] ?: AyahLook.Normal

    /** The word is open although its ayah is hidden (it was read). */
    fun isOpen(word: tj.app.quran_todo.common.mushaf.MushafWord): Boolean =
        !word.isAyahEnd && word.position <= (openWords[word.key] ?: 0)

    val anyHidden: Boolean get() = looks.values.any { it == AyahLook.Hidden || it == AyahLook.Waiting }
}

/** Hidden text blurs on Android 12+; below it, rounded bars stand in for the words (the same as "Check yourself" in the text reader). */
private val BlurSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

/** Where the glyphs of a line sit inside it, as a share of the line height: a little under the middle, the way the mushaf sets them. */
private const val GlyphCenter = 0.5f

/**
 * One page of the mushaf drawn on a canvas: the underlays, the headers and Bismillahs, the words (every glyph measured once in
 * [layout]), the hidden ayahs behind a blur. The canvas is as wide as the screen and [contentHeight] px high; the block of text is
 * in the middle of it. [slot] is the height of a line in px, read while drawing, so a height that changes does not recompose.
 *
 * A tap on an ayah is [onTapAyah]; anywhere else it is [onTapBlank] (the margins show and hide the bars). A long press on an ayah is
 * [onLongPressAyah].
 */
@Composable
internal fun PageBody(
    layout: PageLayout,
    /** The page font draws its own colours (the tajweed font): a word in another ink or faded is drawn through a layer. */
    colored: Boolean = false,
    marks: PageMarks,
    slot: State<Float>,
    modifier: Modifier = Modifier,
    interactive: Boolean = true,
    onTapAyah: (AyahKey) -> Unit,
    onLongPressAyah: (AyahKey) -> Unit,
    onTapBlank: () -> Unit,
    /** UX26-J: a double tap zooms (2x, then back); the point is given from the middle of the page. Null: a double tap is two taps. */
    onDoubleTap: ((Offset) -> Unit)? = null,
    /** M5 mode "Color": the colours of the ayahs of this page (null: nothing coloured). The ayah-end circles get the fill and the ink of their group. */
    coloring: PageColoring? = null,
    /** M5: a tap on a coloured ayah-end circle (the sheet of similar ayahs); the long press and the other taps are not touched. */
    onTapColor: ((AyahKey) -> Unit)? = null,
) {
    val colors = QhTheme.colors
    val latestColoring by rememberUpdatedState(coloring)
    val latestTapColor by rememberUpdatedState(onTapColor)
    val haptics = LocalHaptics.current
    val screen = LocalTrackScreen.current
    val latestDouble by rememberUpdatedState(onDoubleTap)
    val lineCount = layout.page.lineCount
    val latestTapAyah by rememberUpdatedState(onTapAyah)
    val latestLong by rememberUpdatedState(onLongPressAyah)
    val latestBlank by rememberUpdatedState(onTapBlank)
    val reduced = LocalReducedMotion.current
    // The picked, the sounding and the recalled ayah fade in and out (0.2 s) instead of switching on; read while drawing.
    val pickedFade = rememberKeyFade(marks.selected, reduced)
    val currentFade = rememberKeyFade(marks.current, reduced)
    val playingFade = rememberKeyFade(marks.playing, reduced)
    // «Check yourself» / «По памяти»: the hidden <-> shown change of the ayahs and the colour of a mistake are eased too.
    val fade = rememberMarksFade(marks, reduced)
    // «По памяти», first letters: the letter of a hidden word is measured once, in the style of the word.
    val measurer = rememberTextMeasurer()
    val letters = remember(layout) { HashMap<PlacedWord, TextLayoutResult?>() }

    fun lineAt(y: Float, height: Float): Int {
        val top = pageTop(height, slot.value, lineCount)
        val line = ((y - top) / slot.value).toInt() + 1
        return if (y < top || line !in 1..lineCount) -1 else line
    }

    Box(
        modifier
            .then(
                if (interactive) {
                    Modifier.pointerInput(layout) {
                        detectTapGestures(
                            onDoubleTap = if (onDoubleTap != null) {
                                { point -> latestDouble?.invoke(Offset(point.x - size.width / 2f, point.y - size.height / 2f)) }
                            } else {
                                null
                            },
                            onTap = { point ->
                                val x = point.x - (size.width - layout.blockWidth) / 2f
                                val line = lineAt(point.y, size.height.toFloat())
                                val colored = latestColoring
                                val circle = if (line > 0 && colored != null) {
                                    val slack = 24.dp.toPx()
                                    layout.words.firstOrNull {
                                        it.lineNumber == line && it.word.isAyahEnd && colored[it.word.key] != null &&
                                            kotlin.math.abs(x - (it.x + it.width / 2f)) <= maxOf(it.width / 2f, slack)
                                    }?.word?.key
                                } else {
                                    null
                                }
                                val key = if (line > 0) layout.ayahAt(x, line) else null
                                if (circle != null && latestTapColor != null) {
                                    UiTelemetry.tap(screen, "page_similar_circle")
                                    latestTapColor?.invoke(circle)
                                } else if (key != null) {
                                    UiTelemetry.tap(screen, "page_ayah")
                                    latestTapAyah(key)
                                } else {
                                    UiTelemetry.tap(screen, "page_blank")
                                    latestBlank()
                                }
                            },
                            onLongPress = { point ->
                                val x = point.x - (size.width - layout.blockWidth) / 2f
                                val line = lineAt(point.y, size.height.toFloat())
                                val key = if (line > 0) layout.ayahAt(x, line) else null
                                if (key != null) {
                                    haptics.perform(HapticKind.LongPress)
                                    UiTelemetry.gesture(screen, UiTelemetry.Gestures.LONG_PRESS, "page_ayah")
                                    latestLong(key)
                                }
                            },
                        )
                    }
                } else {
                    Modifier
                },
            ),
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val left = (size.width - layout.blockWidth) / 2f
            val top = pageTop(size.height, slot.value, lineCount)
            drawUnderlays(layout, pickedFade, currentFade, playingFade, colors, left, top, slot.value)
            if (fade.cur.veil && fade.cur.level == MemoryVeil.Outline && BlurSupported) drawVeil(layout, fade, colors, left, top, slot.value)
            drawHeaders(layout, colors, left, top, slot.value)
            drawBismillahs(layout, colors, left, top, slot.value)
            drawWords(layout, fade, colors, left, top, slot.value, hidden = false, colored = colored, coloring = coloring)
            if (fade.cur.level == MemoryVeil.FirstLetters) drawFirstLetters(layout, fade, colors, measurer, letters, left, top, slot.value)
            if (!BlurSupported && fade.cur.level == MemoryVeil.Outline) drawBars(layout, fade, colors, left, top, slot.value)
        }
        if (BlurSupported && fade.cur.level == MemoryVeil.Outline && (fade.cur.anyHidden || fade.prev.anyHidden)) {
            val radius = layout.glyphSize * BlurOfGlyph
            Canvas(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        renderEffect = BlurEffect(radius, radius, TileMode.Decal)
                    },
            ) {
                val left = (size.width - layout.blockWidth) / 2f
                val top = pageTop(size.height, slot.value, lineCount)
                drawWords(layout, fade, colors, left, top, slot.value, hidden = true, colored = colored, coloring = coloring)
            }
        }
    }
}

/** Blur radius of a hidden ayah in glyph sizes (about 14 dp for the glyphs of a phone, as in the text reader). */
private const val BlurOfGlyph = 0.5f

private const val HiddenAlpha = 0.55f
private const val WaitingAlpha = 0.4f
private const val DimmedAlpha = 0.4f

/** The top of the first line place: pages with fewer lines than the body can hold (1 and 2) are centred in it. */
internal fun pageTop(height: Float, slot: Float, lineCount: Int): Float = ((height - lineCount * slot) / 2f).coerceAtLeast(0f)

private fun lineCenter(top: Float, slot: Float, number: Int): Float = top + (number - 1) * slot + slot * GlyphCenter

/** An ayah mark that fades (0.2 s) when the ayah appears or goes; [alpha] and [key] are read while drawing. */
@Stable
private class KeyFade(initial: AyahKey?) {
    var key by mutableStateOf(initial)
    val alpha = Animatable(if (initial != null) 1f else 0f)
}

@Composable
private fun rememberKeyFade(target: AyahKey?, reduced: Boolean): KeyFade {
    val fade = remember { KeyFade(target) }
    LaunchedEffect(target, reduced) {
        if (target != null) {
            if (fade.key != target) {
                fade.key = target
                fade.alpha.snapTo(if (reduced) 1f else 0f)
            }
            if (reduced) fade.alpha.snapTo(1f) else fade.alpha.animateTo(1f, tween(200, easing = LinearOutSlowInEasing))
        } else {
            if (reduced) fade.alpha.snapTo(0f) else fade.alpha.animateTo(0f, tween(200, easing = LinearOutSlowInEasing))
            fade.key = null
        }
    }
    return fade
}

/**
 * The looks of the ayahs the page is drawn with and the ones before them, with the progress of the change: [veil] (0.55 s, ease in and
 * out) for hidden / shown and the alpha of the words, [tone] (0.3 s) for the colour of a mistake. Both are read while drawing.
 */
@Stable
private class MarksFade(initial: PageMarks) {
    var prev by mutableStateOf(initial)
    var cur by mutableStateOf(initial)
    val veil = Animatable(1f)
    val tone = Animatable(1f)
}

@Composable
private fun rememberMarksFade(marks: PageMarks, reduced: Boolean): MarksFade {
    val fade = remember { MarksFade(marks) }
    LaunchedEffect(marks.looks, marks.openWords, marks.flagged, marks.hinted, marks.level, marks.veil, marks.voiceWord, reduced) {
        if (fade.cur === marks) return@LaunchedEffect
        if (reduced) {
            fade.cur = marks
            fade.prev = marks
            fade.veil.snapTo(1f)
            fade.tone.snapTo(1f)
            return@LaunchedEffect
        }
        fade.prev = fade.cur
        fade.cur = marks
        fade.veil.snapTo(0f)
        fade.tone.snapTo(0f)
        coroutineScope {
            launch { fade.tone.animateTo(1f, tween(300)) }
            // Short on purpose: a word opens right after it is said (was 550 ms with a slow start).
            launch { fade.veil.animateTo(1f, tween(200, easing = LinearOutSlowInEasing)) }
        }
        fade.prev = marks
    }
    return fade
}

private fun wordHidden(marks: PageMarks, word: MushafWord): Boolean {
    // The ayah-end markers stay in the levels without a blur.
    if (word.isAyahEnd && marks.level != MemoryVeil.Outline) return false
    val look = marks.lookOf(word.key)
    return (look == AyahLook.Hidden || look == AyahLook.Waiting) && !marks.isOpen(word)
}

private fun wordAlpha(marks: PageMarks, word: MushafWord): Float = when {
    marks.isOpen(word) -> 1f
    word.isAyahEnd && marks.level != MemoryVeil.Outline -> 1f
    else -> when (marks.lookOf(word.key)) {
        AyahLook.Dimmed -> DimmedAlpha
        AyahLook.Hidden -> HiddenAlpha
        AyahLook.Waiting -> WaitingAlpha
        else -> 1f
    }
}

private fun wordInk(marks: PageMarks, word: MushafWord, colors: QhColors): Color {
    val wrong = marks.flagged[word.key]?.contains(word.position) == true && !word.isAyahEnd
    return when {
        word.isAyahEnd -> colors.primary
        marks.voiceWord?.let { it.first == word.key && it.second == word.position } == true -> colors.primary
        marks.lookOf(word.key) == AyahLook.Hard || wrong -> colors.due
        marks.hinted[word.key]?.contains(word.position) == true -> colors.gold
        else -> colors.ink
    }
}

/** How hidden (0..1) the lines of an ayah are now, between the look before and the look now. */
private fun spanHidden(fade: MarksFade, key: AyahKey): Float {
    fun hidden(marks: PageMarks) = marks.lookOf(key).let { if (it == AyahLook.Hidden || it == AyahLook.Waiting) 1f else 0f }
    val now = hidden(fade.cur)
    return if (fade.prev === fade.cur) now else lerp(hidden(fade.prev), now, fade.veil.value)
}

private fun DrawScope.drawUnderlays(
    layout: PageLayout,
    picked: KeyFade,
    current: KeyFade,
    playing: KeyFade,
    colors: QhColors,
    left: Float,
    top: Float,
    slot: Float,
) {
    val pad = layout.glyphSize * 0.12f
    val glyphCorner = CornerRadius(layout.glyphSize * 0.28f)
    fun paint(fade: KeyFade, color: Color, corner: CornerRadius) {
        val key = fade.key ?: return
        val alpha = fade.alpha.value
        if (alpha <= 0f) return
        for (span in layout.spansOf(key)) {
            val y = top + (span.lineNumber - 1) * slot
            drawRoundRect(
                color = color.copy(alpha = color.alpha * alpha),
                topLeft = Offset(left + span.left - pad, y + slot * 0.1f),
                size = Size(span.right - span.left + 2 * pad, slot * 0.8f),
                cornerRadius = corner,
            )
        }
    }
    // The picked one first, so the sound lies over it. The picked ayah has the wash of a picked row of the text reader (primary 8 %,
    // 16 % in the dark, radius 16); gold stays for the ayah being recalled in «Check yourself».
    paint(picked, colors.primary.copy(alpha = if (colors.isDark) 0.16f else 0.08f), CornerRadius(16.dp.toPx()))
    paint(current, colors.gold.copy(alpha = if (colors.isDark) 0.30f else 0.24f), glyphCorner)
    paint(playing, colors.primary.copy(alpha = if (colors.isDark) 0.30f else 0.18f), glyphCorner)
}

private fun DrawScope.drawWords(
    layout: PageLayout,
    fade: MarksFade,
    colors: QhColors,
    left: Float,
    top: Float,
    slot: Float,
    hidden: Boolean,
    colored: Boolean = false,
    coloring: PageColoring? = null,
) {
    val now = fade.cur
    val was = fade.prev
    val animating = was !== now
    val veil = fade.veil.value
    val tone = fade.tone.value
    for (placed in layout.words) {
        val word = placed.word
        // Without a blur (first letters, blank) a hidden word is not drawn here: the sharp layer fades it out, the letters come apart.
        if (hidden && now.level != MemoryVeil.Outline) continue
        val hiddenNow = if (wordHidden(now, word)) 1f else 0f
        val weight = if (animating) lerp(if (wordHidden(was, word)) 1f else 0f, hiddenNow, veil) else hiddenNow
        // A word that changes between hidden and shown is in both layers (the blurred one and the sharp one) for a moment.
        val share = if (hidden) weight else 1f - weight
        if (share <= 0.003f) continue
        val alphaNow = wordAlpha(now, word)
        val alpha = (if (animating) lerp(wordAlpha(was, word), alphaNow, veil) else alphaNow) * share
        val inkNow = wordInk(now, word, colors)
        val base = if (animating) lerpColor(wordInk(was, word, colors), inkNow, tone) else inkNow
        val y = lineCenter(top, slot, placed.lineNumber) - placed.layout.size.height / 2f
        // M5: the colour of the group of this ayah, for the circle at its end (only that; the text is never recoloured).
        val similar = if (word.isAyahEnd) coloring?.get(word.key)?.let { groupColors(it.colorIndex, colors.isDark) } else null
        if (placed.isMarker) {
            drawAyahEnd(placed, colors, base, alpha, left, lineCenter(top, slot, placed.lineNumber), similar)
            continue
        }
        // The medallion of a printed font is a glyph and is not tinted: our circle (fill and an ink ring) lies under it.
        if (similar != null) drawSimilarCircle(placed, similar, alpha, left, lineCenter(top, slot, placed.lineNumber))
        if (colored) {
            // A colour font keeps its own colours whatever the paint says: a mistake, a hint or a faded word is the word drawn into a
            // layer that takes the ink (tinted) and the alpha. The ayah-end medallion of the font is never tinted (it would be a blot).
            val tint = base.takeIf { it != colors.ink && !word.isAyahEnd }
            if (tint != null || alpha < 0.999f) {
                drawTintedWord(placed, tint, base.alpha * alpha, Offset(left + placed.x, y), layout.glyphSize)
                continue
            }
        }
        drawText(placed.layout, color = base.copy(alpha = base.alpha * alpha), topLeft = Offset(left + placed.x, y))
    }
}

private fun DrawScope.drawTintedWord(placed: PlacedWord, tint: Color?, alpha: Float, at: Offset, glyphSize: Float) {
    if (alpha <= 0f) return
    val pad = glyphSize * 0.6f
    val bounds = androidx.compose.ui.geometry.Rect(
        at.x - pad, at.y - pad, at.x + placed.layout.size.width + pad, at.y + placed.layout.size.height + pad,
    )
    val paint = androidx.compose.ui.graphics.Paint().apply {
        this.alpha = alpha.coerceIn(0f, 1f)
        if (tint != null) colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(tint.copy(alpha = 1f), androidx.compose.ui.graphics.BlendMode.SrcIn)
    }
    drawContext.canvas.saveLayer(bounds, paint)
    drawText(placed.layout, topLeft = at)
    drawContext.canvas.restore()
}

/** «По памяти», first letters: only the first letter of every hidden word, at the right edge of its place (the words run right to left). */
private fun DrawScope.drawFirstLetters(
    layout: PageLayout,
    fade: MarksFade,
    colors: QhColors,
    measurer: TextMeasurer,
    cache: HashMap<PlacedWord, TextLayoutResult?>,
    left: Float,
    top: Float,
    slot: Float,
) {
    val now = fade.cur
    val was = fade.prev
    val animating = was !== now
    for (placed in layout.words) {
        val word = placed.word
        if (placed.isMarker || word.isAyahEnd || !wordHidden(now, word)) continue
        val letter = cache.getOrPut(placed) {
            // A printed page draws glyph codes: the letter comes from the bundled text ([PlacedWord.veilText]).
            val input = placed.layout.layoutInput
            val text = placed.veilText ?: input.text.text
            val style = placed.veilStyle ?: input.style
            MemoryVeils.firstLetter(text).takeIf { it.isNotEmpty() }?.let { measurer.measure(it, style) }
        } ?: continue
        val look = if (now.lookOf(word.key) == AyahLook.Waiting) LetterWaitingAlpha else LetterAlpha
        val come = if (animating && !wordHidden(was, word)) fade.veil.value else 1f
        val y = lineCenter(top, slot, placed.lineNumber) - letter.size.height / 2f
        drawText(letter, color = colors.ink.copy(alpha = colors.ink.alpha * look * come), topLeft = Offset(left + placed.x + placed.width - letter.size.width, y))
    }
}

private const val LetterAlpha = 0.8f
private const val LetterWaitingAlpha = 0.5f

/**
 * The end of an ayah in a reading font: two thin gold circles, one in the other, and the number in the middle. A plain circle, as
 * wide as [PlacedWord.width] (a fixed share of the text size), so the justified line and the tap on it stay as measured.
 */
private fun DrawScope.drawAyahEnd(
    placed: PlacedWord,
    colors: QhColors,
    ink: Color,
    alpha: Float,
    left: Float,
    centerY: Float,
    similar: GroupColors? = null,
) {
    val radius = placed.width / 2f
    val center = Offset(left + placed.x + radius, centerY)
    val outer = 1.dp.toPx().coerceAtMost(radius * 0.12f)
    val inner = 0.75.dp.toPx().coerceAtMost(radius * 0.09f)
    if (similar != null) {
        // M5: the circle of the group, a fill with a ring of the ink (the number stays as it was).
        drawCircle(similar.fill.copy(alpha = alpha), radius - outer, center)
        drawCircle(similar.ink.copy(alpha = alpha), radius - 0.75.dp.toPx(), center, style = Stroke(1.5.dp.toPx()))
    } else {
        drawCircle(colors.goldContainer.copy(alpha = colors.goldContainer.alpha * alpha), radius - outer, center)
        drawCircle(colors.gold.copy(alpha = alpha), radius - outer / 2f, center, style = Stroke(outer))
        drawCircle(colors.gold.copy(alpha = 0.7f * alpha), radius * 0.8f, center, style = Stroke(inner))
    }
    drawText(
        placed.layout,
        color = ink.copy(alpha = ink.alpha * alpha),
        topLeft = Offset(center.x - placed.layout.size.width / 2f, centerY - placed.layout.size.height / 2f),
    )
}

/**
 * M5: the circle of a group behind the medallion glyph of a printed page: as wide as the glyph, a fill of the group with a ring of its ink.
 * The glyph is drawn over it as it is.
 */
private fun DrawScope.drawSimilarCircle(placed: PlacedWord, similar: GroupColors, alpha: Float, left: Float, centerY: Float) {
    val radius = placed.width / 2f * 0.96f
    val center = Offset(left + placed.x + placed.width / 2f, centerY)
    drawCircle(similar.fill.copy(alpha = alpha), radius, center)
    drawCircle(similar.ink.copy(alpha = alpha), radius - 0.75.dp.toPx(), center, style = Stroke(1.5.dp.toPx()))
}

/** Without a blur, the words of a hidden ayah are covered by rounded bars, one for each line the ayah is on. */
private fun DrawScope.drawBars(layout: PageLayout, fade: MarksFade, colors: QhColors, left: Float, top: Float, slot: Float) {
    val marks = fade.cur
    if (!marks.anyHidden && !fade.prev.anyHidden) return
    val corner = CornerRadius(layout.glyphSize * 0.2f)
    // «По памяти»: an ayah being read is covered word by word, so the words already read stand free.
    val wordByWord = marks.openWords.keys
    for (placed in layout.words) {
        if (placed.word.key !in wordByWord || placed.word.isAyahEnd || marks.isOpen(placed.word)) continue
        val barHeight = layout.glyphSize * 0.62f
        drawRoundRect(
            color = colors.ink.copy(alpha = 0.34f),
            topLeft = Offset(left + placed.x, lineCenter(top, slot, placed.lineNumber) - barHeight / 2f),
            size = Size(placed.width, barHeight),
            cornerRadius = corner,
        )
    }
    for (span in layout.spans) {
        if (span.key in wordByWord) continue
        val shown = spanHidden(fade, span.key)
        if (shown <= 0.003f) continue
        val alpha = (if (marks.lookOf(span.key) == AyahLook.Waiting) 0.22f else 0.34f) * shown
        val barHeight = layout.glyphSize * 0.62f
        val y = lineCenter(top, slot, span.lineNumber) - barHeight / 2f
        drawRoundRect(
            color = colors.ink.copy(alpha = alpha),
            topLeft = Offset(left + span.left, y),
            size = Size(span.right - span.left, barHeight),
            cornerRadius = corner,
        )
    }
}

/** Under a blurred ayah of «По памяти», one pale bar per line it is on: the hidden page keeps the shape of its lines. */
private fun DrawScope.drawVeil(layout: PageLayout, fade: MarksFade, colors: QhColors, left: Float, top: Float, slot: Float) {
    val color = colors.ink.copy(alpha = if (colors.isDark) 0.10f else 0.06f)
    val height = slot * 0.42f
    for (span in layout.spans) {
        val shown = spanHidden(fade, span.key)
        if (shown <= 0.003f) continue
        drawRoundRect(
            color = color.copy(alpha = color.alpha * shown),
            topLeft = Offset(left + span.left, lineCenter(top, slot, span.lineNumber) - height / 2f),
            size = Size(span.right - span.left, height),
            cornerRadius = CornerRadius(height / 2f),
        )
    }
}

private fun DrawScope.drawBismillahs(layout: PageLayout, colors: QhColors, left: Float, top: Float, slot: Float) {
    for (text in layout.bismillahs) {
        val y = lineCenter(top, slot, text.lineNumber) - text.layout.size.height / 2f
        drawText(text.layout, color = colors.ink, topLeft = Offset(left + text.x, y))
    }
}

/**
 * The header of a surah: a thin double frame with rounded corners in the gold of the app, a small rhombus between two dots at each
 * end, and the name of the surah between them in the reading font. Lines, dots and rhombi only: no stars and no eight-sided figures.
 */
private fun DrawScope.drawHeaders(layout: PageLayout, colors: QhColors, left: Float, top: Float, slot: Float) {
    val outerStroke = 1.5.dp.toPx()
    val innerStroke = 1.dp.toPx()
    val gold = colors.gold
    for (header in layout.headers) {
        val height = (slot * 0.84f).coerceAtMost(layout.glyphSize * 1.9f)
        val y = top + (header.lineNumber - 1) * slot + (slot - height) / 2f
        val width = layout.blockWidth
        val corner = height * 0.42f
        drawRoundRect(
            color = gold,
            topLeft = Offset(left + outerStroke / 2f, y + outerStroke / 2f),
            size = Size(width - outerStroke, height - outerStroke),
            cornerRadius = CornerRadius(corner),
            style = Stroke(outerStroke),
        )
        val gap = 4.dp.toPx()
        drawRoundRect(
            color = gold.copy(alpha = 0.55f),
            topLeft = Offset(left + gap, y + gap),
            size = Size(width - 2 * gap, height - 2 * gap),
            cornerRadius = CornerRadius((corner - gap).coerceAtLeast(0f)),
            style = Stroke(innerStroke),
        )
        // The rhombus with its two dots, at both ends of the frame.
        val centerY = y + height / 2f
        val half = height * 0.17f
        val inset = corner * 0.95f + half
        for (side in intArrayOf(-1, 1)) {
            val cx = if (side < 0) left + inset else left + width - inset
            val rhombus = Path().apply {
                moveTo(cx, centerY - half)
                lineTo(cx + half, centerY)
                lineTo(cx, centerY + half)
                lineTo(cx - half, centerY)
                close()
            }
            drawPath(rhombus, gold)
            val dotRadius = 1.6.dp.toPx()
            drawCircle(gold.copy(alpha = 0.8f), dotRadius, Offset(cx - half * 2.2f, centerY))
            drawCircle(gold.copy(alpha = 0.8f), dotRadius, Offset(cx + half * 2.2f, centerY))
        }
        val nameY = centerY - header.layout.size.height / 2f
        drawText(header.layout, color = colors.ink, topLeft = Offset(left + header.x, nameY))
    }
}
