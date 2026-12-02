package tj.app.quran_todo.ui.today

import tj.app.quran_todo.hifz.model.SurahHifzStatus
import tj.app.quran_todo.ui.home.SurahRowUi
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The lists of "My surahs": "Learning" and "Learned", in surah order, with "12 of 40 ayahs". */
class MySurahsRowsTest {
    private fun row(number: Int, name: String, ayahs: Int) = SurahRowUi(
        number = number, name = name, latinName = name, translatedName = "", arabicName = "", ayahCount = ayahs,
        status = null, learnedFraction = 0f, canOpen = true, isPinned = false,
    )

    private val rows = listOf(row(1, "Al-Fatihah", 7), row(78, "An-Naba", 40), row(112, "Al-Ikhlas", 4), row(114, "An-Nas", 6))

    @Test
    fun surahsFallIntoTheTwoListsInSurahOrder() {
        val ui = MySurahsRows.build(
            rows,
            statuses = mapOf(114 to SurahHifzStatus.LEARNED, 78 to SurahHifzStatus.LEARNING, 112 to SurahHifzStatus.LEARNED, 1 to SurahHifzStatus.LEARNING),
            covered = mapOf(78 to 12, 1 to 3, 112 to 4, 114 to 6),
        )
        assertTrue(ui.loaded)
        assertEquals(listOf(MySurahRow(1, "Al-Fatihah", 3, 7), MySurahRow(78, "An-Naba", 12, 40)), ui.learning)
        assertEquals(listOf(MySurahRow(112, "Al-Ikhlas", 4, 4), MySurahRow(114, "An-Nas", 6, 6)), ui.learned)
        assertFalse(ui.isEmpty)
    }

    @Test
    fun aSurahThatWasNotStartedIsInNeitherList() {
        val ui = MySurahsRows.build(rows, statuses = mapOf(78 to SurahHifzStatus.LEARNING), covered = mapOf(78 to 1))
        assertEquals(listOf(78), ui.learning.map { it.surah })
        assertTrue(ui.learned.isEmpty())
    }

    @Test
    fun coveredAyahsNeverExceedTheSurahAndAMissingCountIsZero() {
        val ui = MySurahsRows.build(rows, mapOf(112 to SurahHifzStatus.LEARNING, 114 to SurahHifzStatus.LEARNING), covered = mapOf(112 to 99))
        assertEquals(4, ui.learning.first { it.surah == 112 }.covered)
        assertEquals(0, ui.learning.first { it.surah == 114 }.covered)
    }

    @Test
    fun aStatusWithoutARowIsSkippedAndNothingStartedIsAnEmptyScreen() {
        assertEquals(emptyList(), MySurahsRows.build(rows, mapOf(99 to SurahHifzStatus.LEARNING), emptyMap()).learning)
        val empty = MySurahsRows.build(rows, emptyMap(), emptyMap())
        assertTrue(empty.isEmpty)
        // Before anything is loaded the screen is not "empty" yet.
        assertFalse(MySurahsUi().isEmpty)
    }
}
