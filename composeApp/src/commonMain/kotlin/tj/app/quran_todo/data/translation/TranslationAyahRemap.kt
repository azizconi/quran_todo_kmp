package tj.app.quran_todo.data.translation

/**
 * A declared difference in the numbering of ONE surah of an edition (owner decision 2026-12-06, docs/redesign/TRANSLATION_PICKER_PLAN.md
 * section 7): the lines of the source are not under the ayah of the Quran they translate. The text is not edited and not moved in the
 * file; only the place it is shown under changes, when the text is loaded ([BundledTranslations]).
 *
 * @property surah the surah the table is for; every other surah of the edition is taken as it is.
 * @property shown standard ayah of the surah to the ayahs of the source that are shown there, joined with a space. A standard ayah
 *   that is not a key has no text from this edition (the reader shows nothing under it; the check of the catalog knows about it).
 */
class AyahRemap(val surah: Int, private val shown: Map<Int, List<Int>>) {
    /** The ayahs of the source (numbered inside the surah) shown under the standard ayah [ayah]; empty when the edition has no text there. */
    fun sourcesOf(ayah: Int): List<Int> = shown[ayah].orEmpty()

    /** The standard ayahs of the surah that have no text from this edition. */
    fun emptyAyahs(ayahCount: Int): List<Int> = (1..ayahCount).filter { it !in shown }

    companion object {
        /**
         * Kalam Sharif (Tanzil `ru.kalam`) does not count the basmala of Al-Fatiha as an ayah and splits the last ayah in two: its 1:1..1:5
         * are the standard 1:2..1:6, its 1:6 and 1:7 together the standard 1:7; the standard 1:1 (the basmala) has no translation.
         */
        val KALAM_FATIHA = AyahRemap(1, mapOf(2 to listOf(1), 3 to listOf(2), 4 to listOf(3), 5 to listOf(4), 6 to listOf(5), 7 to listOf(6, 7)))
    }
}
