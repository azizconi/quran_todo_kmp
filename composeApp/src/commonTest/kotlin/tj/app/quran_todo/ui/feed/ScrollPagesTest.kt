package tj.app.quran_todo.ui.feed

import tj.app.quran_todo.data.bundled.QuranFacts
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ScrollPagesTest {
    @Test
    fun thereIsOneEndPageAfterEverySurah() {
        assertEquals(FeedMath.TOTAL + 114, ScrollPages.COUNT)
        assertEquals(6350, ScrollPages.COUNT)
        val ends = (0 until ScrollPages.COUNT).count { ScrollPages.itemAt(it) is ScrollItem.SurahEnd }
        assertEquals(114, ends)
    }

    @Test
    fun theAyahsComeBackFromTheirPages() {
        for (index in listOf(0, 6, 7, 6235) + (0 until FeedMath.TOTAL step 53)) {
            val page = ScrollPages.pageOfIndex(index)
            assertEquals(ScrollItem.Ayah(index), ScrollPages.itemAt(page), "index $index")
            assertEquals(index, ScrollPages.indexOfPage(page))
        }
    }

    @Test
    fun theEndPageOfAlFatihaFollowsItsLastAyah() {
        // 1:7 is index 6 on page 6; the end page of Al-Fatiha is 7; 2:1 (index 7) is page 8.
        assertEquals(6, ScrollPages.pageOfIndex(6))
        assertEquals(7, ScrollPages.endPageOf(1))
        assertEquals(ScrollItem.SurahEnd(1, 2), ScrollPages.itemAt(7))
        assertEquals(8, ScrollPages.pageOfIndex(7))
        assertEquals(6, ScrollPages.indexOfPage(7))
    }

    @Test
    fun theLastSurahEndsTheScroll() {
        assertEquals(ScrollItem.SurahEnd(114, null), ScrollPages.itemAt(ScrollPages.COUNT - 1))
        assertEquals(ScrollPages.COUNT - 1, ScrollPages.endPageOf(114))
        assertEquals(FeedMath.TOTAL - 1, ScrollPages.indexOfPage(ScrollPages.COUNT - 1))
        // A page outside the list is the nearest one.
        assertEquals(ScrollItem.Ayah(0), ScrollPages.itemAt(-5))
        assertEquals(ScrollItem.SurahEnd(114, null), ScrollPages.itemAt(ScrollPages.COUNT + 40))
    }

    @Test
    fun everyEndPageStandsForTheLastAyahOfItsSurah() {
        for (surah in 1..114) {
            val end = ScrollPages.endPageOf(surah)
            assertEquals(ScrollItem.SurahEnd(surah, if (surah < 114) surah + 1 else null), ScrollPages.itemAt(end))
            assertEquals(FeedMath.indexOf(surah, QuranFacts.ayahCount(surah)), ScrollPages.indexOfPage(end))
            assertTrue(ScrollPages.itemAt(end - 1) is ScrollItem.Ayah)
        }
    }
}
