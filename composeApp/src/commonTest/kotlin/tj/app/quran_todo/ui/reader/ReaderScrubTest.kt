package tj.app.quran_todo.ui.reader

import tj.app.quran_todo.common.mushaf.MushafPages
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ReaderScrubTest {
    @Test
    fun ayahAtAndFractionOfGoBothWays() {
        for (count in listOf(1, 7, 286)) {
            assertEquals(1, SurahScrubber.ayahAt(0f, count))
            assertEquals(count, SurahScrubber.ayahAt(1f, count))
            for (ayah in 1..count) {
                assertEquals(ayah, SurahScrubber.ayahAt(SurahScrubber.fractionOf(ayah, count), count), "$ayah of $count")
            }
        }
        assertEquals(4, SurahScrubber.ayahAt(0.5f, 7))
        assertEquals(1, SurahScrubber.ayahAt(-3f, 7))
        assertEquals(7, SurahScrubber.ayahAt(9f, 7))
        assertEquals(0f, SurahScrubber.fractionOf(1, 1))
        assertEquals(1f, SurahScrubber.fractionOf(286, 286))
        assertEquals(0f, SurahScrubber.fractionOf(0, 286))
    }

    @Test
    fun theBubbleNamesTheAyahThePageAndTheJuz() {
        val bubble = SurahScrubber.bubble(2, 255)
        assertEquals(255, bubble.ayah)
        assertEquals(MushafPages.pageOf(2, 255), bubble.page)
        assertEquals(3, bubble.juz)
        assertEquals(ScrubBubble(1, 1, 1), SurahScrubber.bubble(1, 1))
        // An ayah outside the surah is the nearest one.
        assertEquals(7, SurahScrubber.bubble(1, 99).ayah)
    }

    @Test
    fun theTickIsStrongerWhereAJuzStarts() {
        assertEquals(ScrubTick.NONE, SurahScrubber.tick(2, 10, 10))
        assertEquals(ScrubTick.AYAH, SurahScrubber.tick(2, 10, 11))
        assertEquals(ScrubTick.JUZ, SurahScrubber.tick(2, 142, 141))
        assertEquals(ScrubTick.JUZ, SurahScrubber.tick(2, 141, 142))
        assertEquals(ScrubTick.AYAH, SurahScrubber.tick(2, 143, 142))
        assertEquals(ScrubTick.JUZ, SurahScrubber.tick(2, 252, 253))
    }

    @Test
    fun juzMarksAreWhereAJuzStartsInsideTheSurah() {
        assertTrue(SurahScrubber.juzMarks(1).isEmpty())
        assertTrue(SurahScrubber.juzMarks(112).isEmpty())
        assertEquals(listOf(SurahScrubber.fractionOf(142, 286), SurahScrubber.fractionOf(253, 286)), SurahScrubber.juzMarks(2))
    }

    @Test
    fun aJumpOnTheSamePageHasNoChip() {
        assertNull(SurahScrubber.jumpBack(2, 10, 11))
        val back = assertNotNull(SurahScrubber.jumpBack(2, 10, 200))
        assertEquals(JumpBack(surah = 2, ayah = 10, page = MushafPages.pageOf(2, 10)), back)
        assertEquals(8, SurahScrubber.CHIP_SECONDS)
        assertEquals(40L, SurahScrubber.TICK_MIN_INTERVAL_MS)
    }

    @Test
    fun theHeaderHidesAfterTheThresholdAndComesBackOnTheWayUp() {
        val t = HeaderAutoHide.THRESHOLD_DP
        assertTrue(HeaderAutoHide.next(visible = true, accumulatedDy = t, atTop = false, locked = false))
        assertFalse(HeaderAutoHide.next(visible = true, accumulatedDy = t + 1, atTop = false, locked = false))
        assertFalse(HeaderAutoHide.next(visible = false, accumulatedDy = 3f, atTop = false, locked = false))
        assertFalse(HeaderAutoHide.next(visible = false, accumulatedDy = -t, atTop = false, locked = false))
        assertTrue(HeaderAutoHide.next(visible = false, accumulatedDy = -t - 1, atTop = false, locked = false))
        // The top of the surah always shows it, and so does a locked state (VoiceOver, reduce motion, the sheet, the recall mode).
        assertTrue(HeaderAutoHide.next(visible = false, accumulatedDy = 500f, atTop = true, locked = false))
        assertTrue(HeaderAutoHide.next(visible = false, accumulatedDy = 500f, atTop = false, locked = true))
        assertEquals(24f, t)
    }
}
