package tj.app.quran_todo.ui.similar

import tj.app.quran_todo.common.mushaf.AyahKey
import tj.app.quran_todo.common.mushaf.MushafPages
import tj.app.quran_todo.common.similar.FamilyKind
import tj.app.quran_todo.common.similar.SimilarColoring
import tj.app.quran_todo.common.similar.SimilarIndex
import tj.app.quran_todo.common.similar.SimilarMarksMode
import tj.app.quran_todo.common.similar.SimilarPalette
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The colours of the similar ayahs of a page (M5) over the real `similar.tsv`. */
class SimilarColoringTest {
    private val index = SimilarIndex.parse(File("src/commonMain/composeResources/files/quran/similar.tsv").readText())

    private fun key(text: String) = AyahKey.parse(text)!!

    @Test
    fun page23EasyOnlyHasThreeGroups() {
        val coloring = SimilarColoring.page(index, 23, easyOnly = true)
        assertEquals(listOf(229, 227, 66), coloring.groups.map { it.familyId })
        assertEquals(listOf(listOf(key("2:146")), listOf(key("2:149"), key("2:150")), listOf(key("2:153"))), coloring.groups.map { it.ayahsOnPage })
        assertEquals(listOf(1, 2, 3), coloring.groups.map { it.number })
        assertEquals(listOf(0, 1, 2), coloring.groups.map { it.colorIndex })
        assertNull(coloring[key("2:152")])
        assertEquals(2, coloring[key("2:150")]!!.number)
    }

    @Test
    fun page23AllSimilarHasSixGroupsInTheOrderOfTheFamilies() {
        val coloring = SimilarColoring.page(index, 23, easyOnly = false)
        assertEquals(listOf(229, 231, 233, 227, 235, 66), coloring.groups.map { it.familyId })
        assertNull(coloring[key("2:152")])
        assertEquals(listOf(0, 1, 2, 3, 4, 5), coloring.groups.map { it.colorIndex })
    }

    @Test
    fun anAyahCarriesItsOthersAndItsDifferingWords() {
        val color = assertNotNull(SimilarColoring.ayah(index, key("2:149"), easyOnly = true))
        assertTrue(color.others.isNotEmpty())
        assertTrue(key("2:149") !in color.others)
        assertEquals(color.others, color.others.distinct())
        assertTrue(key("2:150") in color.others)
        assertTrue(color.differingWords.zipWithNext().all { (a, b) -> a.last < b.first })
    }

    @Test
    fun theColourWrapsAroundAfterSixGroups() {
        var found = false
        for (page in 1..MushafPages.COUNT) {
            val groups = SimilarColoring.page(index, page, easyOnly = false).groups
            groups.forEachIndexed { i, g ->
                assertEquals(i + 1, g.number)
                assertEquals(i % 6, g.colorIndex)
            }
            if (groups.size > 6) {
                found = true
                assertEquals(0, groups[6].colorIndex)
            }
        }
        assertTrue(found, "no page has more than six groups")
    }

    @Test
    fun refrainsAndHiddenFamiliesNeverColour() {
        for (page in 1..MushafPages.COUNT) {
            for (group in SimilarColoring.page(index, page, easyOnly = false).groups) {
                val family = index.family(group.familyId)!!
                assertTrue(family.shown && family.kind != FamilyKind.Refrain)
            }
        }
    }

    @Test
    fun easyOnlyColoursNoMoreThanAll() {
        for (page in 1..MushafPages.COUNT) {
            val easy = SimilarColoring.page(index, page, easyOnly = true)
            val all = SimilarColoring.page(index, page, easyOnly = false)
            assertTrue(easy.byAyah.size <= all.byAyah.size, "page $page")
            easy.groups.forEach { assertTrue(index.family(it.familyId)!!.confusability >= SimilarColoring.EASY_FROM) }
        }
    }

    @Test
    fun theModeKeysAreStable() {
        assertEquals(listOf("off", "marks", "color"), SimilarMarksMode.entries.map { it.key })
        assertEquals(SimilarMarksMode.Color, SimilarMarksMode.fromKey("color"))
        assertNull(SimilarMarksMode.fromKey("nope"))
    }

    @Test
    fun thePaletteHasSixColoursThatWrap() {
        assertEquals(6, SimilarPalette.size)
        assertEquals(0xFF0B6B4FL, SimilarPalette.colorOf(0).lightInk)
        assertEquals(0xFF2C3214L, SimilarPalette.colorOf(5).darkFill)
        assertEquals(SimilarPalette.colorOf(1), SimilarPalette.colorOf(7))
        assertEquals(0xFF0D1311L, SimilarPalette.colorOf(0).badgeText(dark = true))
    }
}
