package tj.app.quran_todo.common.mushaf

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import tj.app.quran_todo.ui.mushaf.PageGeometry

class MushafFontChoiceTest {
    @Test
    fun compactIsTheSameFilesAsV2() {
        assertEquals(MushafEdition.V2, MushafFontChoice.V2_COMPACT.edition)
        assertEquals(MushafFontChoice.V2_COMPACT, MushafFontChoice.of(MushafEdition.V2, compact = true))
        assertEquals(MushafFontChoice.V2, MushafFontChoice.of(MushafEdition.V2, compact = false))
        // The flag means nothing for another print.
        assertEquals(MushafFontChoice.V1, MushafFontChoice.of(MushafEdition.V1, compact = true))
        assertEquals(MushafFontChoice.TAJWEED, MushafFontChoice.of(MushafEdition.TAJWEED, compact = true))
    }

    @Test
    fun keysAreUnique() {
        assertEquals(MushafFontChoice.entries.size, MushafFontChoice.entries.map { it.key }.toSet().size)
    }

    @Test
    fun compactAndFullWidthGiveLargerGlyphs() {
        val plain = PageGeometry.glyphSize(PageGeometry.blockWidth(390f, 1f))
        val compact = PageGeometry.glyphSize(PageGeometry.blockWidth(390f, 1f, compact = true), compact = true)
        val wide = PageGeometry.glyphSize(PageGeometry.blockWidth(390f, 1f, fullWidth = true))
        assertTrue(compact > plain * 1.05f)
        assertTrue(wide > plain)
        assertEquals(compact / plain, PageGeometry.compactGain(390f), 0.0001f)
    }
}
