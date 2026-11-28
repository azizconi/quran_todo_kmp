package tj.app.quran_todo.ui.ink

import androidx.compose.runtime.Immutable
import kotlin.math.max
import kotlin.math.roundToInt

/** How big a drawing is drawn at the text size the person uses. */
enum class InkSize {
    /** 160 pt on the long side. */
    FULL,

    /** 64 pt on the long side (large accessibility text). */
    COMPACT_64,

    /** Not drawn at all (the largest text sizes): the text and the button get the room. */
    HIDDEN,
}

/** When one stroke starts to be drawn and how long it takes (milliseconds from the start of the drawing). */
@Immutable
class InkStrokeTiming(
    /** The index of the stroke in [InkDrawing.strokes]. */
    val strokeIndex: Int,
    val startMs: Int,
    val durationMs: Int,
) {
    val endMs: Int get() = startMs + durationMs
}

/**
 * The whole animation of a drawing (movement no. 28): the lines are drawn one after another within [InkMotion.DRAW_MS], the gold
 * line last; then the fills fade in during [InkMotion.FILL_MS]. Once per appearance.
 */
@Immutable
class InkSchedule(
    /** The lines in the order they are drawn (the gold ones last). */
    val lines: List<InkStrokeTiming>,
    /** When the green fills start to appear (the end of the lines). */
    val fillStartMs: Int,
    val fillMs: Int,
) {
    val totalMs: Int get() = fillStartMs + fillMs

    /** The timing of the line [strokeIndex]; null for a fill. */
    fun timingOf(strokeIndex: Int): InkStrokeTiming? = lines.firstOrNull { it.strokeIndex == strokeIndex }
}

/** The long side of a drawing in points. */
@Immutable
class InkExtent(val width: Float, val height: Float)

/** The timing and the sizes of the drawings (the same numbers on both platforms). */
object InkMotion {
    const val DRAW_MS = 800
    const val FILL_MS = 200

    /** Under "reduce motion" the drawing is not drawn: it fades in over this time. */
    const val REDUCED_FADE_MS = 150

    /** The long side of a drawing at [InkSize.FULL] and at [InkSize.COMPACT_64], in points. */
    const val FULL_LONG_SIDE_PT = 160f
    const val COMPACT_LONG_SIDE_PT = 64f

    /** A line is never faster than this, so a short line is still seen to be drawn. */
    private const val MIN_LINE_MS = 60

    /**
     * The order and the times of the lines of [drawing]: each gets a share of [DRAW_MS] by its length, the gold one is the last. The
     * lines are not overlapped. Fills have no timing (they come at [InkSchedule.fillStartMs]).
     */
    fun schedule(drawing: InkDrawing): InkSchedule {
        val lineIndexes = drawing.strokes.indices.filter { !drawing.strokes[it].role.isFill }
        val ordered = lineIndexes.filter { drawing.strokes[it].role != InkRole.GOLD } + lineIndexes.filter { drawing.strokes[it].role == InkRole.GOLD }
        val total = ordered.sumOf { drawing.strokes[it].length.toDouble() }.coerceAtLeast(1.0)
        // Raw shares; short lines are lifted to the minimum and the others give back what that took, so the sum stays DRAW_MS.
        var shares = ordered.map { DRAW_MS * drawing.strokes[it].length / total }
        val short = shares.count { it < MIN_LINE_MS }
        if (short in 1 until shares.size) {
            val fixed = short * MIN_LINE_MS.toDouble()
            val longSum = shares.filter { it >= MIN_LINE_MS }.sum()
            val factor = (DRAW_MS - fixed) / longSum
            shares = shares.map { if (it < MIN_LINE_MS) MIN_LINE_MS.toDouble() else it * factor }
        }
        var at = 0.0
        val timings = ordered.mapIndexed { n, index ->
            val start = at.roundToInt()
            at += shares[n]
            val end = if (n == ordered.lastIndex) DRAW_MS else at.roundToInt()
            InkStrokeTiming(index, start, max(1, end - start))
        }
        return InkSchedule(lines = timings, fillStartMs = DRAW_MS, fillMs = FILL_MS)
    }

    /**
     * The size for a text scale (Android: the font scale of the system times the step of the app): up to 1.5 the full size, below 2.0
     * (the accessibility sizes of the third and fourth step) 64 pt, from 2.0 hidden.
     */
    fun sizeFor(textScale: Float): InkSize = when {
        textScale >= 2.0f -> InkSize.HIDDEN
        textScale >= 1.5f -> InkSize.COMPACT_64
        else -> InkSize.FULL
    }

    /**
     * The same for the iOS accessibility sizes: [level] 0 is a normal size, 1 to 5 are AX1 to AX5. Up to AX2 the full size, AX3 and AX4
     * 64 pt, AX5 hidden.
     */
    fun sizeForAccessibilityLevel(level: Int): InkSize = when {
        level >= 5 -> InkSize.HIDDEN
        level >= 3 -> InkSize.COMPACT_64
        else -> InkSize.FULL
    }

    /** The box of [drawing] at [size] with the long side of the size and the proportions of the drawing; 0 x 0 for [InkSize.HIDDEN]. */
    fun extent(drawing: InkDrawing, size: InkSize): InkExtent {
        val longSide = when (size) {
            InkSize.FULL -> FULL_LONG_SIDE_PT
            InkSize.COMPACT_64 -> COMPACT_LONG_SIDE_PT
            InkSize.HIDDEN -> return InkExtent(0f, 0f)
        }
        val scale = longSide / max(drawing.width, drawing.height)
        return InkExtent(drawing.width * scale, drawing.height * scale)
    }
}
