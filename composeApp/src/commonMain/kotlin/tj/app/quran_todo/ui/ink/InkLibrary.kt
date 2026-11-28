package tj.app.quran_todo.ui.ink

/**
 * The nine drawings. The paths are drawn by eye on a fixed grid (the sketches of the design brief, "Tush and qalam"): a line of
 * constant width, no pressure; the variable line is the work of an illustrator later. A drawing has 5 to 9 strokes, exactly one of
 * them gold. Fills come first in the list where they must lie under a line.
 */
object InkLibrary {
    private const val INK = 0.85f

    private fun ink(d: String, alpha: Float = INK) = InkStroke(InkRole.INK, d, alpha = alpha)
    private fun soft(d: String, alpha: Float = 0.5f) = InkStroke(InkRole.INK_SOFT, d, alpha = alpha)
    private fun gold(d: String) = InkStroke(InkRole.GOLD, d, widthPt = 2f)
    private fun paper(d: String) = InkStroke(InkRole.PAPER, d, closedFill = true)
    private fun green(d: String) = InkStroke(InkRole.GREEN_FILL, d, closedFill = true)

    // I-01: a book on a rehal under a mihrab arch (220 x 140).
    private val rehalArch = InkDrawing(
        id = InkId.REHAL_ARCH,
        width = 220f,
        height = 140f,
        strokes = listOf(
            ink("M50 130V62a60 60 0 0 1 120 0v68"),
            soft("M64 130V64a46 46 0 0 1 92 0v66", alpha = 0.45f),
            ink("M86 128l48-34M134 128L86 94"),
            paper("M110 82c-8-5-17-6-26-4.5V96c9-1.5 18-.5 26 4 8-4.5 17-5.5 26-4V77.5c-9-1.5-18-.5-26 4.5z"),
            green("M110 82c-8-5-17-6-26-4.5V96c9-1.5 18-.5 26 4 8-4.5 17-5.5 26-4V77.5c-9-1.5-18-.5-26 4.5z"),
            ink("M110 82c-8-5-17-6-26-4.5V96c9-1.5 18-.5 26 4 8-4.5 17-5.5 26-4V77.5c-9-1.5-18-.5-26 4.5zM110 82v18"),
            gold("M30 130h160"),
        ),
    )

    // I-10: a closed book with a ribbon (240 x 200). The ribbon is the gold line; the plate on the cover is the green fill.
    private val bookRibbon = InkDrawing(
        id = InkId.BOOK_RIBBON,
        width = 240f,
        height = 200f,
        strokes = listOf(
            ink("M82 36h84a6 6 0 0 1 6 6v116a6 6 0 0 1-6 6H82a6 6 0 0 1-6-6V42a6 6 0 0 1 6-6z"),
            soft("M92 36v128", alpha = 0.45f),
            green("M102 64h38v34h-38z"),
            ink("M102 64h38v34h-38z"),
            soft("M60 168H188", alpha = 0.45f),
            gold("M148 36V182l6-8 6 8V36"),
        ),
    )

    // I-11: an open book on a rehal and a reed pen (qalam) standing beside it: a thin shaft and a slanted nib cut (240 x 200).
    private val bookQalam = InkDrawing(
        id = InkId.BOOK_QALAM,
        width = 240f,
        height = 200f,
        strokes = listOf(
            ink("M120 62C100 52 72 52 46 60V112C72 104 100 104 120 116C140 104 168 104 194 112V60C168 52 140 52 120 62Z"),
            ink("M120 62V116"),
            soft("M58 74C72 71 86 71 100 74M58 86C72 83 86 83 100 86M58 98C72 95 86 95 100 98M140 74C154 71 168 71 182 74M140 86C154 83 168 83 182 86", alpha = 0.45f),
            ink("M82 120L160 178M158 120L80 178M66 178H174"),
            ink("M223 75L205 156L211.5 172L229 76.6Z"),
            soft("M211.5 172L208.5 161", alpha = 0.7f),
            gold("M30 190H236"),
        ),
    )

    // I-12: an open book with empty pages (220 x 110); the sketch of the sound arcs is left out.
    private val openBook = InkDrawing(
        id = InkId.OPEN_BOOK,
        width = 220f,
        height = 110f,
        strokes = listOf(
            ink("M110 100C95 92 74 92 56 98V68C74 62 95 62 110 70C125 62 146 62 164 68V98C146 92 125 92 110 100Z"),
            ink("M110 70V100"),
            soft("M58 104C75 98 95 98 110 106C125 98 145 98 162 104", alpha = 0.45f),
            soft("M68 76C80 73 94 74 104 78M116 78C126 74 140 73 152 76", alpha = 0.35f),
            gold("M70 108H150"),
        ),
    )

    // I-20: a book on a rehal under an arch, a gold arc over it (260 x 200).
    private val archGold = InkDrawing(
        id = InkId.ARCH_GOLD,
        width = 260f,
        height = 200f,
        strokes = listOf(
            ink("M50 190V90a80 80 0 0 1 160 0v100"),
            soft("M62 190V92a68 68 0 0 1 136 0v98", alpha = 0.35f),
            ink("M20 190h220"),
            ink("M95 190l35-52 35 52M165 190l-35-52-35 52"),
            paper("M130 138c-10-7-24-9-38-6v-28c14-3 28-1 38 6 10-7 24-9 38-6v28c-14-3-28-1-38 6z"),
            ink("M130 138c-10-7-24-9-38-6v-28c14-3 28-1 38 6 10-7 24-9 38-6v28c-14-3-28-1-38 6zM130 110v28"),
            gold("M72 78a58 58 0 0 1 116 0"),
        ),
    )

    // I-21: a niche with a shelf and one book (240 x 200).
    private val shelf = InkDrawing(
        id = InkId.SHELF,
        width = 240f,
        height = 200f,
        strokes = listOf(
            ink("M50 190V80a70 70 0 0 1 140 0v110"),
            ink("M50 150h140"),
            soft("M50 158h140", alpha = 0.45f),
            green("M92 74h26v76H92z"),
            ink("M92 74h26v76H92z"),
            soft("M92 90h26M92 134h26", alpha = 0.55f),
            gold("M30 190h180"),
        ),
    )

    // I-40: a lantern in an arched window (240 x 200).
    private val lantern = InkDrawing(
        id = InkId.LANTERN,
        width = 240f,
        height = 200f,
        strokes = listOf(
            ink("M70 190V84a50 50 0 0 1 100 0V190Z"),
            soft("M80 190V86a40 40 0 0 1 80 0V190", alpha = 0.4f),
            ink("M120 34V66M104 82L112 66H128L136 82Z"),
            green("M104 82h32v56h-32z"),
            ink("M104 82h32a2 2 0 0 1 2 2v52a2 2 0 0 1-2 2h-32a2 2 0 0 1-2-2V84a2 2 0 0 1 2-2z"),
            soft("M114 82V140M126 82V140M102 111H138", alpha = 0.55f),
            ink("M100 140H140L136 148H104Z"),
            gold("M54 190H186"),
        ),
    )

    // I-41: a small chest: a domed lid, two bands and a clasp (240 x 200).
    private val chest = InkDrawing(
        id = InkId.CHEST,
        width = 240f,
        height = 200f,
        strokes = listOf(
            ink("M62 170V112C62 94 90 84 120 84C150 84 178 94 178 112V170Z"),
            ink("M62 124H178"),
            soft("M92 89V170M148 89V170", alpha = 0.5f),
            ink("M111 117h18v17h-18z"),
            soft("M120 123v6", alpha = 0.6f),
            gold("M44 176h152"),
        ),
    )

    // The end of the scroll: the horizon (260 x 84).
    private val horizon = InkDrawing(
        id = InkId.HORIZON,
        width = 260f,
        height = 84f,
        strokes = listOf(
            ink("M10 56h240"),
            ink("M10 56c40-18 70-18 110-6s80 12 130 6"),
            soft("M60 68h140", alpha = 0.5f),
            soft("M104 78h52", alpha = 0.3f),
            gold("M92 44h76"),
        ),
    )

    /** The nine drawings in the order of [InkId], each cut to its strokes (see [fitted]). */
    val all: List<InkDrawing> =
        listOf(rehalArch, bookRibbon, bookQalam, openBook, archGold, shelf, lantern, chest, horizon).map(::fitted)

    private val byId: Map<InkId, InkDrawing> = all.associateBy { it.id }

    /** The drawing of [id]. */
    fun drawing(id: InkId): InkDrawing = byId.getValue(id)

    /** The margin kept around the strokes, as a share of the long side of the strokes. */
    const val MARGIN_SHARE = 0.04f

    /**
     * [raw] with its box cut to the real bounds of its strokes plus [MARGIN_SHARE] of the long side on every side: the paths are moved
     * to the new origin, so the drawing fills its box and [InkMotion.extent] gives the long side 160 pt (64 pt) of the drawing itself,
     * not of a box with wide empty margins. The platforms read only `width`, `height` and the paths, so they need no change.
     */
    private fun fitted(raw: InkDrawing): InkDrawing {
        var minX = Float.MAX_VALUE
        var minY = Float.MAX_VALUE
        var maxX = -Float.MAX_VALUE
        var maxY = -Float.MAX_VALUE
        for (stroke in raw.strokes) {
            val b = InkPath.bounds(stroke.segments)
            minX = minOf(minX, b[0]); minY = minOf(minY, b[1]); maxX = maxOf(maxX, b[2]); maxY = maxOf(maxY, b[3])
        }
        val margin = MARGIN_SHARE * maxOf(maxX - minX, maxY - minY)
        val dx = margin - minX
        val dy = margin - minY
        return InkDrawing(
            id = raw.id,
            width = (maxX - minX) + 2 * margin,
            height = (maxY - minY) + 2 * margin,
            strokes = raw.strokes.map { InkStroke(it.role, pathData(it.segments, dx, dy), it.widthPt, it.alpha, it.closedFill) },
        )
    }

    /** The segments as an absolute SVG path (M / L / C / Z), moved by ([dx], [dy]). */
    private fun pathData(segments: InkSegments, dx: Float, dy: Float): String {
        val out = StringBuilder()
        var at = 0
        for (command in segments.commands) {
            when (command) {
                InkSegments.MOVE -> { out.append('M'); at = appendPoints(out, segments.points, at, 1, dx, dy) }
                InkSegments.LINE -> { out.append('L'); at = appendPoints(out, segments.points, at, 1, dx, dy) }
                InkSegments.CUBIC -> { out.append('C'); at = appendPoints(out, segments.points, at, 3, dx, dy) }
                InkSegments.CLOSE -> out.append('Z')
            }
        }
        return out.toString()
    }

    private fun appendPoints(out: StringBuilder, points: FloatArray, from: Int, count: Int, dx: Float, dy: Float): Int {
        var i = from
        repeat(count) { n ->
            if (n > 0) out.append(' ')
            out.append(number(points[i] + dx)).append(' ').append(number(points[i + 1] + dy))
            i += 2
        }
        return i
    }

    /** A number with at most two decimals and never an exponent. */
    private fun number(value: Float): String {
        val hundredths = kotlin.math.round(value * 100f).toLong()
        val sign = if (hundredths < 0) "-" else ""
        val abs = kotlin.math.abs(hundredths)
        val fraction = (abs % 100).toInt()
        val whole = abs / 100
        return when {
            fraction == 0 -> "$sign$whole"
            fraction % 10 == 0 -> "$sign$whole.${fraction / 10}"
            else -> "$sign$whole.${fraction.toString().padStart(2, '0')}"
        }
    }
}
