package tj.app.quran_todo.common.mushaf

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

class MushafEditionTest {
    /** The smallest font with a `CPAL` table: the table directory (one record) and the table with [palettes] palettes of 2 colours. */
    private fun fontWithPalettes(palettes: Int): ByteArray {
        val cpalOffset = 12 + 16
        val cpal = ArrayList<Byte>()
        fun u16(v: Int) {
            cpal += (v shr 8).toByte()
            cpal += v.toByte()
        }
        u16(0) // version
        u16(2) // entries per palette
        u16(palettes)
        u16(palettes * 2) // colour records
        val records = 12 + 2 * palettes
        u16(0)
        u16(records) // offset of the colour records (32-bit)
        for (i in 0 until palettes) u16(i * 2)
        repeat(palettes * 2) { cpal += listOf(it.toByte(), 0, 0, -1) }
        val head = byteArrayOf(0, 1, 0, 0, 0, 1, 0, 16, 0, 0, 0, 0) +
            "CPAL".encodeToByteArray() + byteArrayOf(0, 0, 0, 0) +
            byteArrayOf(0, 0, 0, cpalOffset.toByte()) + byteArrayOf(0, 0, 0, cpal.size.toByte())
        return head + cpal.toByteArray()
    }

    @Test
    fun selectingAPaletteOnlyPointsTheFirstPaletteAtItsColours() {
        val font = fontWithPalettes(6)
        val dark = MushafFontPalette.select(font, 1)!!
        assertEquals(font.size, dark.size)
        val first = 28 + 12
        assertEquals(0, dark[first].toInt())
        assertEquals(2, dark[first + 1].toInt(), "palette 0 now starts at the colours of palette 1")
        assertEquals(listOf(first + 1), font.indices.filter { font[it] != dark[it] }, "nothing else in the file changes")
        assertContentEquals(fontWithPalettes(6), font, "the original is not touched")
    }

    @Test
    fun paletteZeroIsTheFontAndAMissingPaletteIsNull() {
        val font = fontWithPalettes(2)
        assertSame(font, MushafFontPalette.select(font, 0))
        assertNull(MushafFontPalette.select(font, 2))
        assertNull(MushafFontPalette.select(byteArrayOf(0, 1, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0), 1), "no CPAL table")
        assertNull(MushafFontPalette.select(ByteArray(3), 1))
    }

    @Test
    fun onlyTheTajweedFontHasADarkPaletteAndUnknownKeysFallBackToV1() {
        assertEquals(1, MushafEdition.TAJWEED.palette(dark = true))
        assertEquals(0, MushafEdition.TAJWEED.palette(dark = false))
        assertEquals(0, MushafEdition.V2.palette(dark = true))
        assertEquals(MushafEdition.V1, MushafEdition.of(null))
        assertEquals(MushafEdition.V1, MushafEdition.of("v9"))
        assertEquals(MushafEdition.TAJWEED, MushafEdition.of("v4"))
        // V2 and the tajweed font share one layout (the same glyph codes); V1 keeps the names it always had.
        assertEquals(MushafEdition.V2.layoutPrefix, MushafEdition.TAJWEED.layoutPrefix)
        assertEquals("mushaf_p", MushafEdition.V1.layoutPrefix)
        assertTrue(MushafEdition.entries.map { it.fontPrefix }.toSet().size == 3)
    }

    private fun answer(vararg verses: Pair<String, List<Triple<Int, Int, String>>>): String = buildString {
        // A verse: its key and its words as (line, page, type); the glyph is the key and the position.
        append("{\"verses\":[")
        append(
            verses.joinToString(",") { (key, words) ->
                "{\"verse_key\":\"$key\",\"words\":[" + words.mapIndexed { i, (line, page, type) ->
                    "{\"position\":${i + 1},\"char_type_name\":\"$type\",\"code_v2\":\"g$key.${i + 1}\",\"line_number\":$line,\"page_number\":$page}"
                }.joinToString(",") + "]}"
            },
        )
        append("]}")
    }

    @Test
    fun aPageOfThe1421PrintTakesItsWordsFromEveryAnswerItIsGiven() {
        // Page 120 of the 1421 print ends with 5:77, which the API gives in the answer of page 121.
        val own = answer("5:76" to listOf(Triple(14, 120, "word"), Triple(14, 120, "end")))
        val next = answer(
            "5:77" to listOf(Triple(15, 120, "word"), Triple(15, 120, "end")),
            "5:78" to listOf(Triple(1, 121, "word"), Triple(1, 121, "end")),
        )
        val page = MushafLayoutFormat.parseQuranCom(listOf(own, next), 120, MushafEdition.V2)!!
        val words = page.lines.filterIsInstance<MushafLine.Words>().flatMap { it.words }
        assertEquals(listOf("5:76", "5:76", "5:77", "5:77"), words.map { it.key.text })
        assertEquals(listOf(14, 15), page.lines.map { it.number })
        assertNull(MushafLayoutFormat.parseQuranCom(listOf(own, "<html>"), 120, MushafEdition.V2), "a broken answer is no page")
    }

    @Test
    fun the1421PrintKeepsTheHeadersOfSurahs82_86_91AboveThem() {
        // Surah 82 starts on line 3 of page 587 in the 1421 print: its header and Bismillah are above it, not on page 586.
        val start = mapOf(3 to listOf(MushafWord(82, 1, 1, "x", false)))
        val v2 = MushafLayoutRules.arrange(587, start, MushafLayoutRules.headerAtBottomV2)
        assertEquals(listOf(MushafLine.SurahHeader(1, 82), MushafLine.Bismillah(2, 82)), v2.take(2))
        assertEquals(18, MushafLayoutRules.headerAtBottomV2.size)
        assertTrue(MushafLayoutRules.headerAtBottomV2.all { (page, surah) -> MushafLayoutRules.headerAtBottom[page] == surah })
    }

    @Test
    fun thePagesFollowThePrintThatIsChosen() {
        try {
            assertEquals(121, MushafPages.pageOf(5, 77))
            MushafPages.usePrint(MushafEdition.TAJWEED)
            assertEquals(120, MushafPages.pageOf(5, 77))
            assertEquals(AyahKey(5, 78), MushafPages.firstAyahOf(121))
            assertEquals(586, MushafPages.pageOf(80, 41))
        } finally {
            MushafPages.usePrint(MushafEdition.V1)
        }
        assertEquals(585, MushafPages.pageOf(80, 41))
    }
}
