package tj.app.quran_todo.common.tajweed

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest

/** The mapping of the data of cpfair/quran-tajweed (a small hand-made fixture in the shape of the real file) onto the app's rules and text. */
class CpfairTajweedTest {
    // 1:1 as the 2017 Tanzil text has it; the offsets below are those of the real data file (hamzat wasl 7..8 and 15..16, lam shamsiyyah 16..17).
    private val their = "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ"

    private val fixture = """
        [
          {"surah": 1, "ayah": 1, "annotations": [
            {"rule": "hamzat_wasl", "start": 7, "end": 8},
            {"rule": "hamzat_wasl", "start": 15, "end": 16},
            {"rule": "lam_shamsiyyah", "start": 16, "end": 17},
            {"rule": "madd_2", "start": 24, "end": 25},
            {"rule": "some_future_rule", "start": 1, "end": 2}
          ]},
          {"surah": 1, "ayah": 2, "annotations": [
            {"rule": "ghunnah", "start": 2, "end": 6},
            {"rule": "iqlab", "start": 4, "end": 8}
          ]}
        ]
    """.trimIndent()

    @Test
    fun everyNameOfTheDataIsOneRuleOfTheApp() {
        val names = listOf(
            "ghunnah", "idghaam_ghunnah", "idghaam_no_ghunnah", "idghaam_mutajanisayn", "idghaam_mutaqaribayn", "idghaam_shafawi",
            "ikhfa", "ikhfa_shafawi", "iqlab", "madd_2", "madd_246", "madd_muttasil", "madd_munfasil", "madd_6", "qalqalah",
            "hamzat_wasl", "lam_shamsiyyah", "silent",
        )
        assertEquals(18, names.size)
        names.forEach { assertNotNull(CpfairTajweed.ruleOf(it), it) }
        assertEquals(TajweedRule.MaddObligatory, CpfairTajweed.ruleOf("madd_muttasil"))
        assertEquals(TajweedRule.MaddObligatory, CpfairTajweed.ruleOf("madd_munfasil"))
        assertEquals(TajweedRule.MaddPermissible, CpfairTajweed.ruleOf("madd_246"))
        // Every rule of the app is reachable from the data.
        assertEquals(TajweedRule.entries.toSet(), names.mapNotNull(CpfairTajweed::ruleOf).toSet())
        assertNull(CpfairTajweed.ruleOf("tafkhim"))
    }

    @Test
    fun readsTheAnnotationsByAyahAndSkipsANameItDoesNotKnow() {
        val parsed = assertNotNull(CpfairTajweed.parseAnnotations(fixture))
        assertEquals(setOf(1001, 1002), parsed.keys)
        val first = parsed.getValue(1001)
        assertEquals(4, first.size, "the unknown rule is skipped")
        assertEquals(TajweedRule.HamzatWasl, first[0].rule)
        assertEquals(7, first[0].start)
        assertEquals(8, first[0].end)
        assertNull(CpfairTajweed.parseAnnotations("{}"))
        assertNull(CpfairTajweed.parseAnnotations("not json"))
        assertNull(CpfairTajweed.parseAnnotations("""[{"surah":1}]"""))
    }

    @Test
    fun theOffsetsAreTheCharactersOfTheirText() {
        val ayah = CpfairTajweed.toAyah(their, assertNotNull(CpfairTajweed.parseAnnotations(fixture)).getValue(1001))
        assertEquals(their, ayah.plain)
        assertEquals(listOf("ٱ", "ٱ", "ل", "ٰ"), ayah.spans.map { their.substring(it.range.first, it.range.last + 1) })
        assertEquals(
            listOf(TajweedRule.HamzatWasl, TajweedRule.HamzatWasl, TajweedRule.LamShamsiyah, TajweedRule.MaddNormal),
            ayah.spans.map { it.rule },
        )
    }

    @Test
    fun overlappingRulesNeverOverlapInTheResult() {
        val text = "abcdefghij"
        val ayah = CpfairTajweed.toAyah(
            text,
            listOf(
                CpfairTajweed.Annotation(TajweedRule.Ghunna, 2, 6),
                CpfairTajweed.Annotation(TajweedRule.Iqlab, 4, 8),
                CpfairTajweed.Annotation(TajweedRule.Qalqalah, 20, 25),
                CpfairTajweed.Annotation(TajweedRule.Ikhfa, 3, 3),
            ),
        )
        // The shorter rule keeps the characters both hold; empty and outside annotations are dropped.
        assertEquals(listOf(2..3, 4..7), ayah.spans.map { it.range })
        assertEquals(listOf(TajweedRule.Ghunna, TajweedRule.Iqlab), ayah.spans.map { it.rule })
        assertEquals(2, ayah.ruleCount)
    }

    @Test
    fun theBundledLineReadsBackAsItWasWritten() {
        val ayah = CpfairTajweed.toAyah(their, assertNotNull(CpfairTajweed.parseAnnotations(fixture)).getValue(1001))
        val line = CpfairTajweed.encode(1, 1, ayah)
        assertEquals("1\t1\t$their\th7-8,h15-16,l16-17,n24-25", line)

        val back = assertNotNull(CpfairTajweed.decodeSurah(line + "\n", 1, 1)).single()
        assertEquals(their, back.plain)
        assertEquals(ayah.spans.map { it.rule to it.range }, back.spans.map { it.rule to it.range })
    }

    @Test
    fun aDamagedFileIsNeverUsed() {
        val ok = "1\t1\tabc\tg0-2\n1\t2\tdef\t"
        assertNotNull(CpfairTajweed.decodeSurah(ok, 1, 2))
        assertNull(CpfairTajweed.decodeSurah(ok, 1, 3), "an ayah is missing")
        assertNull(CpfairTajweed.decodeSurah("1\t1\tabc\tz0-2", 1, 1), "unknown rule code")
        assertNull(CpfairTajweed.decodeSurah("1\t1\tabc\tg0-9", 1, 1), "range outside the text")
        assertNull(CpfairTajweed.decodeSurah("1\t1\tabc\tg1-2,g0-1", 1, 1), "ranges out of order")
        assertNull(CpfairTajweed.decodeSurah("1\t2\tabc\t", 1, 1), "ayah numbers do not run from 1")
        assertNull(CpfairTajweed.decodeSurah("1\t1\tabc", 1, 1), "a column is missing")
    }

    @Test
    fun theRulesMoveOntoAnotherSpellingOfTheSameText() {
        // Ours spells the wasla alefs as plain alefs (as Tanzil's later versions do in places): the rules follow the letters.
        val ours = their.replace('ٱ', 'ا')
        val ayah = CpfairTajweed.toAyah(their, assertNotNull(CpfairTajweed.parseAnnotations(fixture)).getValue(1001))
        val moved = TajweedAlignment.align(ayah, ours)
        assertEquals(ayah.spans.size, moved.size)
        assertEquals(ayah.spans.map { it.range }, moved.map { it.range })
        assertEquals(listOf("ا", "ا", "ل", "ٰ"), moved.map { ours.substring(it.range.first, it.range.last + 1) })
    }

    @Test
    fun theStoreCutsOneSurahOutOfTheFileAndReadsTheFileOnce() = runTest {
        var reads = 0
        val file = buildString {
            for (ayah in 1..7) appendLine("1\t$ayah\tabc$ayah\tg0-2")
            for (ayah in 1..286) appendLine("2\t$ayah\tdef\t")
        }
        val store = CpfairTajweedStore(readBytes = {
            reads++
            file.encodeToByteArray()
        })
        assertEquals(7, assertNotNull(store.surah(1)).size)
        assertEquals(286, assertNotNull(store.surah(2)).size)
        assertNull(store.surah(3), "the file has no such surah")
        assertNull(store.surah(0))
        assertEquals(1, reads)

        val broken = CpfairTajweedStore(readBytes = { throw IllegalStateException("missing") })
        assertNull(broken.surah(1))
        assertTrue(CpfairTajweedStore.PATH.endsWith("cpfair-v1.tsv"))
    }
}
