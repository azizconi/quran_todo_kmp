package tj.app.quran_todo.common.similar

/**
 * One colour of the mode "Color" (section 14 of `MUTASHABIHAT_ALGORITHM.md`): [ink] is the text and the badge, [fill] the background, both as
 * ARGB (`0xFFRRGGBB`) for the light and the dark theme. The number of a group sits in a circle of [ink]; the digit is [badgeText].
 */
class SimilarColor(
    val lightInk: Long,
    val lightFill: Long,
    val darkInk: Long,
    val darkFill: Long,
) {
    fun ink(dark: Boolean): Long = if (dark) darkInk else lightInk
    fun fill(dark: Boolean): Long = if (dark) darkFill else lightFill

    /** The digit in the badge: white on a light theme, `#0D1311` on a dark one. */
    fun badgeText(dark: Boolean): Long = if (dark) BADGE_TEXT_DARK else BADGE_TEXT_LIGHT

    companion object {
        const val BADGE_TEXT_LIGHT = 0xFFFFFFFFL
        const val BADGE_TEXT_DARK = 0xFF0D1311L
    }
}

/** The six colours of the groups of a page. A group's colour is `colorOf(colorIndex)` with `colorIndex = (number - 1) % 6`. */
object SimilarPalette {
    val colors: List<SimilarColor> = listOf(
        SimilarColor(0xFF0B6B4F, 0xFFDCEFE6, 0xFF7FDDB8, 0xFF123C2F),
        SimilarColor(0xFF8A5200, 0xFFFBEACB, 0xFFF2C46B, 0xFF3A2C12),
        SimilarColor(0xFF1E4F9C, 0xFFDFE8F8, 0xFF9DBBF5, 0xFF172A4A),
        SimilarColor(0xFF7A2F78, 0xFFF2E0F1, 0xFFE3A6E1, 0xFF3A1D3A),
        SimilarColor(0xFF9A3820, 0xFFF8DFD7, 0xFFF4A68F, 0xFF42221A),
        SimilarColor(0xFF4E5A12, 0xFFE9EDD2, 0xFFCBD88A, 0xFF2C3214),
    )

    val size: Int get() = colors.size

    /** The colour for a colour index (any number; it wraps around). */
    fun colorOf(colorIndex: Int): SimilarColor = colors[((colorIndex % colors.size) + colors.size) % colors.size]
}
