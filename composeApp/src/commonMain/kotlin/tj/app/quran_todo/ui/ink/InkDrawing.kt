package tj.app.quran_todo.ui.ink

import androidx.compose.runtime.Immutable

/**
 * The nine line drawings of the app (phase 5, decision 1). One source for both platforms: the strokes are SVG path strings that
 * [InkPath] turns into M / L / C / Z segments; Compose draws them with `PathMeasure`, SwiftUI with a `Shape` and `trim`.
 *
 * The style rules (PERSONAL_APP_PLAN_2, 2.1): an ink line, round caps, exactly one gold line per drawing, a pale green fill on at
 * most 15 % of the picture. Never people, faces, hands, animals, birds, stars or star patterns, number rings, a crescent, or Arabic
 * letters drawn as paths (calligraphy is a font, never a path).
 */
enum class InkId(
    /** The code of the catalogue (`I-01`, ...) used in the plans and in the debug catalogue. */
    val catalogCode: String,
) {
    /** A rehal (book stand) with an open book under a mihrab arch: the first run, "Today: first time". */
    REHAL_ARCH("I-01"),

    /** A closed book with a ribbon: no bookmarks yet. */
    BOOK_RIBBON("I-10"),

    /** An open book and a qalam: no notes yet. */
    BOOK_QALAM("I-11"),

    /** An open book with empty pages: no commentary. */
    OPEN_BOOK("I-12"),

    /** A rehal under an arch with a gold arc: a lesson is done. */
    ARCH_GOLD("I-20"),

    /** A niche with a shelf and one book: "My surahs" is empty. */
    SHELF("I-21"),

    /** A lantern in an arched window: no network. */
    LANTERN("I-40"),

    /** A small chest with a scroll: no downloads. */
    CHEST("I-41"),

    /** The line of the horizon: the end of the scroll. */
    HORIZON("horizon"),
}

/** The colour of a stroke, resolved from the tokens of the theme by each platform (never a literal colour here). */
enum class InkRole {
    /** The main line: the ink token. */
    INK,

    /** A fainter line: the secondary ink token. */
    INK_SOFT,

    /** The single gold line of the drawing: the gold token. */
    GOLD,

    /** A pale green area (fill only): the primary container token. */
    GREEN_FILL,

    /** A paper-coloured area (fill only) that hides what lies behind it: the background token. */
    PAPER,
    ;

    /** True for the roles that are filled areas, not lines. */
    val isFill: Boolean get() = this == GREEN_FILL || this == PAPER
}

/**
 * One path of a drawing. A line ([InkRole.INK], [InkRole.INK_SOFT], [InkRole.GOLD]) is stroked with [widthPt] and drawn on by the
 * animation; a fill ([InkRole.GREEN_FILL], [InkRole.PAPER]) has [closedFill] set and is painted as an area (the green one fades in
 * after the lines, the paper one is always there). [alpha] multiplies the colour of the role.
 */
@Immutable
class InkStroke(
    val role: InkRole,
    /** The path as in an SVG `d` attribute, in the coordinates of the drawing. */
    val d: String,
    val widthPt: Float = 1.4f,
    val alpha: Float = 1f,
    val closedFill: Boolean = false,
) {
    /** The path as M / L / C / Z segments; computed once. */
    val segments: InkSegments by lazy(LazyThreadSafetyMode.PUBLICATION) { InkPath.normalize(d) }

    /** The length of the line in the units of the drawing (0 for a fill). */
    val length: Float by lazy(LazyThreadSafetyMode.PUBLICATION) { if (role.isFill) 0f else InkPath.length(segments) }

    override fun toString(): String = "InkStroke($role, $d)"
}

/** A drawing: its [width] x [height] box (the SVG `viewBox`) and its [strokes] in painting order. */
@Immutable
class InkDrawing(
    val id: InkId,
    val width: Float,
    val height: Float,
    val strokes: List<InkStroke>,
) {
    override fun toString(): String = "InkDrawing($id)"
}

/**
 * A path as plain numbers, for the platforms. [commands] holds `0` = move (2 numbers in [points]), `1` = line (2), `2` = cubic
 * (6: two control points and the end), `3` = close (0).
 */
class InkSegments(
    val commands: IntArray,
    val points: FloatArray,
) {
    val isEmpty: Boolean get() = commands.isEmpty()

    companion object {
        const val MOVE = 0
        const val LINE = 1
        const val CUBIC = 2
        const val CLOSE = 3
    }
}
