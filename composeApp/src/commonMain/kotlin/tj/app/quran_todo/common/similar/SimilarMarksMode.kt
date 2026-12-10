package tj.app.quran_todo.common.similar

/**
 * What the reader shows of the similar ayahs (M5, `docs/redesign/MUTASHABIHAT_ALGORITHM.md` section 14). [key] is the stable string that
 * is stored, sent to analytics and put into the backup file: `off`, `marks`, `color`.
 */
enum class SimilarMarksMode(val key: String) {
    /** Nothing is marked; the sheet of similar ayahs is still reachable from the ayah menu. */
    Off("off"),

    /** A small mark under an ayah that has similar ayahs (the old "Similar verse marks" switch), and the line in the lesson. */
    Marks("marks"),

    /** The similar ayahs of a page are coloured, each group with its own colour and number (see [SimilarColoring]). */
    Color("color");

    /** The mark or the lesson line is on (what the old Boolean said). */
    val marksOn: Boolean get() = this != Off

    companion object {
        /** The mode with this [key], or null for anything else. */
        fun fromKey(key: String?): SimilarMarksMode? = entries.firstOrNull { it.key == key }
    }
}
