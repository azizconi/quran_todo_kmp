package tj.app.quran_todo.ui.tajweed

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import tj.app.quran_todo.common.tajweed.CpfairTajweed
import tj.app.quran_todo.common.tajweed.TajweedAlignment
import tj.app.quran_todo.data.BundledFiles
import tj.app.quran_todo.data.bundled.QuranFacts
import tj.app.quran_todo.data.bundled.QuranTsvParser
import tj.app.quran_todo.ui.reader.splitBismillah

/** The file that iOS bundles (`files/tajweed/cpfair-v1.tsv`, made by `scripts/fetch_tajweed_cpfair.sh`) is whole and fits the bundled text. */
class CpfairBundledFileTest {
    private val file = BundledFiles.file("../tajweed/cpfair-v1.tsv")

    @Test
    fun everySurahReadsBackWithTheRightNumberOfAyahs() {
        val text = file.readText(Charsets.UTF_8)
        var ayahs = 0
        for (surah in 1..QuranFacts.SURAH_COUNT) {
            val decoded = assertNotNull(CpfairTajweed.decodeSurah(text, surah, QuranFacts.ayahCount(surah)), "surah $surah")
            ayahs += decoded.size
        }
        assertEquals(6236, ayahs)
    }

    @Test
    fun theRulesOfTheFirstSurahsLandOnTheDrawnText() {
        val text = file.readText(Charsets.UTF_8)
        val quran = QuranTsvParser.parse(BundledFiles.quranTsv()).ayahs.associateBy { it.surahNumber * 1000 + it.numberInSurah }
        var theirRules = 0
        var movedRules = 0
        for (surah in listOf(1, 2, 36, 112, 114)) {
            val theirs = assertNotNull(CpfairTajweed.decodeSurah(text, surah, QuranFacts.ayahCount(surah)))
            theirs.forEachIndexed { index, ayah ->
                val drawn = splitBismillah(surah, index + 1, quran.getValue(surah * 1000 + index + 1).text)
                theirRules += ayah.spans.size
                movedRules += TajweedAlignment.align(ayah, drawn).size
            }
        }
        assertTrue(theirRules > 1000)
        assertTrue(movedRules.toDouble() / theirRules > 0.995, "$movedRules of $theirRules")
    }
}
