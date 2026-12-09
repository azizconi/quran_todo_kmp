package tj.app.quran_todo.ui.known

import androidx.compose.runtime.Immutable
import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.ui.common.JuzIndex
import tj.app.quran_todo.ui.common.JuzRange
import tj.app.quran_todo.ui.home.JuzRows

/** Where a juz stands in the memorizing. */
enum class JuzKnownStatus {
    /** No ayah of the juz is covered. */
    NOT_STARTED,

    /** Some ayahs are covered, or all are but some are still on the first steps of the ladder. */
    PARTLY,

    /** Every ayah of the juz is learned (its passage is past the 7-day repetition). */
    KNOWN,
}

/**
 * What the juz sheet shows ("Juz 1 · الم", "Al-Fatiha 1 — Al-Baqarah 141 · 148 ayahs", [ Not started ] [ I know it ]).
 * Build it with [of] from `HifzRepository.coveredAyahs()` and `learnedAyahs()`, or collect `KnownController.juzSheet(juz)`.
 */
@Immutable
data class JuzSheetModel(
    val juz: Int,
    /** The traditional Arabic name (the opening words), not translated. */
    val arabicName: String,
    val range: JuzRange,
    val ayahCount: Int,
    /** Ayahs of the juz that a passage covers (on the ladder or old). */
    val coveredCount: Int,
    /** Ayahs of the juz that are learned (R14, R30, OLD). */
    val learnedCount: Int,
    val status: JuzKnownStatus,
) {
    /** Ayahs a mark would add. 0 = the juz is marked already: "I know it" is the selected choice. */
    val newAyahs: Int get() = ayahCount - coveredCount

    /**
     * Ayahs whose schedule is lost when the juz is taken back ("Not started"): every covered ayah. When it is above 0 the screen asks
     * first (the same dialog as the surah sheet: `HomeCopy.removeLearnedConfirm`), like `SurahStatusChange.lostAyahs`.
     */
    val lostAyahsOnForget: Int get() = coveredCount

    val needsConfirmationOnForget: Boolean get() = coveredCount > 0

    /** "Al-Fatiha 1 — Al-Baqarah 141 · 148 ayahs" ([nameOf] gives the name of a surah). */
    fun subtitle(language: AppLanguage, nameOf: (Int) -> String): String = JuzRows.subtitle(range, ayahCount, language, nameOf)

    companion object {
        /** [covered] and [learned]: surah -> ayah numbers (`HifzRepository.coveredAyahs()` / `learnedAyahs()`). */
        fun of(juz: Int, covered: Map<Int, Set<Int>>, learned: Map<Int, Set<Int>>): JuzSheetModel {
            val range = JuzIndex.range(juz)
            val count = JuzIndex.ayahCount(juz)
            val coveredCount = JuzIndex.coveredCount(juz, covered)
            val learnedCount = JuzIndex.coveredCount(juz, learned)
            val status = when {
                coveredCount == 0 -> JuzKnownStatus.NOT_STARTED
                learnedCount >= count -> JuzKnownStatus.KNOWN
                else -> JuzKnownStatus.PARTLY
            }
            return JuzSheetModel(juz, JuzIndex.arabicName(juz), range, count, coveredCount, learnedCount, status)
        }
    }
}
