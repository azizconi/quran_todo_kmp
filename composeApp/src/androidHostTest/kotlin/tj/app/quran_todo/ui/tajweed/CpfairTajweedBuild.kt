package tj.app.quran_todo.ui.tajweed

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.Assume.assumeTrue
import tj.app.quran_todo.common.tajweed.CpfairTajweed
import tj.app.quran_todo.common.tajweed.TajweedAlignment
import tj.app.quran_todo.data.BundledFiles
import tj.app.quran_todo.data.bundled.QuranFacts
import tj.app.quran_todo.data.bundled.QuranTsvParser
import tj.app.quran_todo.ui.reader.splitBismillah

/**
 * Builds the file that iOS bundles (`files/tajweed/cpfair-v1.tsv`) from the data of cpfair/quran-tajweed, and checks it against the whole
 * bundled text. It needs the two downloaded files, so it is skipped without them: run it with `scripts/fetch_tajweed_cpfair.sh`, which
 * downloads and verifies them and sets the environment:
 *
 * - `CPFAIR_JSON`: `output/tajweed.hafs.uthmani-pause-sajdah.json` of the repository;
 * - `CPFAIR_TEXT`: `quran-uthmani.txt` (Tanzil, April 2017) that the offsets refer to (attached to the README of the repository);
 * - `CPFAIR_OUT`: where to write the bundled file.
 *
 * The bismillah that the 2017 text puts in front of the first ayah of every surah (except 1 and 9) is cut off with the offsets shifted:
 * the app draws the bismillah apart ([splitBismillah]) and the data colours its words as part of the first ayah only in that text.
 */
class CpfairTajweedBuild {
    @Test
    fun buildsTheBundledFileAndEveryRuleReachesTheBundledText() {
        val jsonFile = System.getenv("CPFAIR_JSON")?.let(::File)?.takeIf(File::isFile)
        val textFile = System.getenv("CPFAIR_TEXT")?.let(::File)?.takeIf(File::isFile)
        val out = System.getenv("CPFAIR_OUT")?.let(::File)
        assumeTrue("no CPFAIR_JSON / CPFAIR_TEXT: run scripts/fetch_tajweed_cpfair.sh", jsonFile != null && textFile != null && out != null)

        val annotations = requireNotNull(CpfairTajweed.parseAnnotations(jsonFile!!.readText())) { "the data file is not the expected list" }
        assertEquals(TOTAL_AYAHS, annotations.size)

        val theirText = HashMap<Int, String>()
        for (line in textFile!!.readLines()) {
            val parts = line.split('|', limit = 3)
            if (parts.size != 3) continue
            val surah = parts[0].toIntOrNull() ?: continue
            val ayah = parts[1].toIntOrNull() ?: continue
            theirText[surah * 1000 + ayah] = parts[2]
        }
        assertEquals(TOTAL_AYAHS, theirText.size)

        val bismillah = theirText.getValue(1001) + " "
        val ours = QuranTsvParser.parse(BundledFiles.quranTsv()).ayahs.associateBy { it.surahNumber * 1000 + it.numberInSurah }
        val lines = ArrayList<String>(TOTAL_AYAHS)
        var rules = 0
        var spans = 0
        var movedRules = 0
        var droppedInBismillah = 0
        val byRule = sortedMapOf<Char, IntArray>()
        for (surah in 1..QuranFacts.SURAH_COUNT) {
            for (ayah in 1..QuranFacts.ayahCount(surah)) {
                val key = surah * 1000 + ayah
                var text = theirText.getValue(key)
                var list = annotations.getValue(key)
                if (ayah == 1 && surah != 1 && surah != 9 && text.startsWith(bismillah)) {
                    val cut = bismillah.length
                    droppedInBismillah += list.count { it.start < cut }
                    list = list.filter { it.start >= cut }.map { CpfairTajweed.Annotation(it.rule, it.start - cut, it.end - cut) }
                    text = text.substring(cut)
                }
                val theirs = CpfairTajweed.toAyah(text, list)
                rules += theirs.ruleCount
                spans += theirs.spans.size
                lines += CpfairTajweed.encode(surah, ayah, theirs)

                val drawn = splitBismillah(surah, ayah, ours.getValue(key).text)
                val moved = TajweedAlignment.align(theirs, drawn)
                movedRules += moved.size
                for (span in theirs.spans) byRule.getOrPut(span.rule.code) { IntArray(2) }[0]++
                for (span in moved) byRule.getOrPut(span.rule.code) { IntArray(2) }[1]++
            }
        }
        out!!.parentFile.mkdirs()
        out.writeText(lines.joinToString("\n", postfix = "\n"))

        // The file reads back whole.
        val back = out.readText()
        for (surah in 1..QuranFacts.SURAH_COUNT) {
            val decoded = CpfairTajweed.decodeSurah(back, surah, QuranFacts.ayahCount(surah))
            assertTrue(decoded != null, "surah $surah does not read back")
        }
        val share = movedRules.toDouble() / spans
        println("CPFAIR: annotations $rules, pieces $spans, reaching the bundled text $movedRules (${"%.3f".format(share * 100)} %), cut with the bismillah $droppedInBismillah, file ${out.length()} bytes")
        println("CPFAIR by code (pieces, moved): " + byRule.entries.joinToString { "${it.key}=${it.value[0]}/${it.value[1]}" })
        assertTrue(share > 0.995, "only ${"%.3f".format(share * 100)} % of the pieces reach the bundled text")
    }
}

private const val TOTAL_AYAHS = 6236
