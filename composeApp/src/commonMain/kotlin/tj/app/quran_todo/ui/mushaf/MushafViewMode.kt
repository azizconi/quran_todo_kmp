package tj.app.quran_todo.ui.mushaf

/**
 * How the mushaf is laid out on a wide window (adaptive stage 2, docs/redesign/ADAPTIVE_PLAN.md). The enum names are what is stored
 * (and what iOS stores), so they never change. A phone has no modes.
 */
enum class MushafViewMode {
    /** Two printed pages side by side; only in landscape on a wide enough window. */
    SPREAD,

    /** One page that fits the height, in the middle. */
    SINGLE,

    /** The page and a pane with translation, tafsir or word meanings of its ayahs. */
    MEANINGS,

    /** The page as wide as the window, scrolling down inside the page. */
    LARGE,

    /** The page and the pane of «По памяти». */
    MEMORIZE;

    /** Whether the page shares the window with a pane. */
    val hasPane: Boolean get() = this == MEANINGS || this == MEMORIZE

    companion object {
        /** The stored [name] as a mode; [fallback] for nothing stored or a name this version does not know. */
        fun of(name: String?, fallback: MushafViewMode): MushafViewMode = entries.firstOrNull { it.name == name } ?: fallback

        /** The mode to draw: [SPREAD] where no spread fits becomes [SINGLE]. */
        fun effective(stored: MushafViewMode, spreadFits: Boolean): MushafViewMode =
            if (stored == SPREAD && !spreadFits) SINGLE else stored
    }
}
