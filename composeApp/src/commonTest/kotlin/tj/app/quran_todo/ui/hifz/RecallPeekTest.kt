package tj.app.quran_todo.ui.hifz

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** UX26-D: peeking in "Вспомнить" is allowed and counted; the text is hidden until it is shown. */
class RecallPeekTest {
    private fun session() = HifzSession(
        surah = 67,
        items = listOf(HifzItem(number = 5_000, inSurah = 1), HifzItem(number = 5_001, inSurah = 2)),
    )

    @Test
    fun theTextIsHiddenUntilItIsShown() {
        val s = session()
        assertFalse(s.revealed)
        assertEquals(HifzPhase.Current, s.phaseOf(1))
        assertEquals(HifzPhase.Upcoming, s.phaseOf(2))
    }

    @Test
    fun aTappedWordIsOnePeekAndOnlyOnce() {
        val once = session().peekWord(position = 0, word = 3)
        assertEquals(1, once.current?.peeks)
        assertEquals(once, once.peekWord(position = 0, word = 3))
        assertEquals(2, once.peekWord(0, 4).current?.peeks)
    }

    @Test
    fun holdingTheWholeAyahIsTwoPeeksAndTwoPeeksSuggestAMistake() {
        val held = session().peekAyah(0)
        assertEquals(WholeAyahPeeks, held.current?.peeks)
        assertTrue(held.current!!.suggestsHard)
        assertFalse(session().peekWord(0, 1).current!!.suggestsHard)
    }

    @Test
    fun peeksAreCountedPerAyahAndStopOnceTheAnswerIsShown() {
        val peeked = session().peekWord(0, 1)
        val shown = peeked.reveal()
        assertEquals(shown, shown.peekWord(0, 2))
        assertEquals(shown, shown.peekAyah(0))
        val next = shown.mark(AyahMark.REMEMBERED)
        assertEquals(0, next.current?.peeks)
        assertEquals(1, next.items[0].peeks)
    }

    @Test
    fun theTwoAnswersAreRememberedAndMistaken() {
        val mistaken = session().reveal().mark(AyahMark.HARD)
        assertEquals(setOf(1), mistaken.hardAyahs)
        val remembered = mistaken.reveal().mark(AyahMark.REMEMBERED)
        assertTrue(remembered.finished)
        assertEquals(setOf(1), remembered.hardAyahs)
    }
}
