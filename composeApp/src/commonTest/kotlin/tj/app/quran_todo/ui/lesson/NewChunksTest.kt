package tj.app.quran_todo.ui.lesson

import tj.app.quran_todo.ui.hifz.AyahMark
import tj.app.quran_todo.ui.hifz.HifzItem
import tj.app.quran_todo.ui.hifz.HifzSession
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class NewChunksTest {
    private fun chunks(count: Int, from: Int = 1, chars: (Int) -> Int = { 50 }) = NewChunks.of((from until from + count).toList(), chars)

    private fun shape(chunks: List<NewChunk>) = chunks.map { it.startAyah to it.endAyah }

    @Test
    fun nothingGivesNoParts() {
        assertTrue(NewChunks.of(emptyList()) { 10 }.isEmpty())
    }

    @Test
    fun upToThreeAyahsAreOnePartAndHaveNoWhole() {
        for (count in 1..3) {
            val parts = chunks(count, from = 10)
            assertEquals(listOf(10 to 9 + count), shape(parts), "$count ayahs")
            assertFalse(NewChunks.hasWhole(parts))
        }
    }

    @Test
    fun aShortPassageStaysOnePartEvenWhenItIsLong() {
        // Three ayahs of 400 characters: still one part (the rule is about the count), and no "Whole".
        val parts = chunks(3) { 400 }
        assertEquals(listOf(1 to 3), shape(parts))
        assertFalse(NewChunks.hasWhole(parts))
    }

    @Test
    fun fourShortAyahsAreTwoAndTwo() {
        val parts = chunks(4)
        assertEquals(listOf(1 to 2, 3 to 4), shape(parts))
        assertTrue(NewChunks.hasWhole(parts))
    }

    @Test
    fun fiveAndSevenShortAyahsAreSplitWithoutALoneAyahAtTheEnd() {
        assertEquals(listOf(1 to 3, 4 to 5), shape(chunks(5)))
        assertEquals(listOf(1 to 3, 4 to 5, 6 to 7), shape(chunks(7)))
        assertEquals(listOf(1 to 3, 4 to 6), shape(chunks(6)))
    }

    @Test
    fun aPartHoldsNoMoreThanAboutTwoHundredAndFortyCharacters() {
        // 100 + 100 = 200 fits, a third one would make 300: parts of two.
        val parts = chunks(6) { 100 }
        assertEquals(listOf(1 to 2, 3 to 4, 5 to 6), shape(parts))
        for (part in parts) assertTrue(part.ayahCount * 100 <= NewChunks.MAX_CHARS)
    }

    @Test
    fun aLongAyahIsAPartOfItsOwn() {
        // Ayah 3 has 500 characters: the short ones around it do not join it.
        val parts = chunks(6) { if (it == 3) 500 else 50 }
        assertEquals(listOf(1 to 2, 3 to 3, 4 to 6), shape(parts))
    }

    @Test
    fun twoLongAyahsFollowingEachOtherAreTwoParts() {
        val parts = chunks(4) { 300 }
        assertEquals(listOf(1 to 1, 2 to 2, 3 to 3, 4 to 4), shape(parts))
    }

    @Test
    fun theTrailingAyahIsNotMovedWhenItWouldMakeTheLastPartTooLong() {
        // 1,2,3 are 90 each (270 > 240 so the first part is two), so the greedy result is already balanced.
        val parts = chunks(5) { 90 }
        assertEquals(listOf(1 to 2, 3 to 4, 5 to 5), shape(parts))
    }

    @Test
    fun partsCoverTheWholePassageInOrderWithoutGaps() {
        for (count in 1..30) {
            for (chars in listOf(20, 80, 130, 260)) {
                val parts = chunks(count, from = 5) { chars }
                assertEquals(5, parts.first().startAyah)
                assertEquals(4 + count, parts.last().endAyah)
                parts.zipWithNext { a, b -> assertEquals(a.endAyah + 1, b.startAyah) }
                assertTrue(parts.all { it.ayahCount in 1..NewChunks.MAX_AYAHS }, "$count ayahs of $chars chars: $parts")
            }
        }
    }

    // -- The steps of a card ---------------------------------------------------------------------------------

    @Test
    fun aCardOfOnePartIsListenReadReadReadRecall() {
        val steps = NewSteps.all(1).map { it.phase to it.repeat }
        assertEquals(
            listOf(
                CardPhase.Listen to 1, CardPhase.Read to 1, CardPhase.Read to 2, CardPhase.Read to 3, CardPhase.Recall to 1,
            ),
            steps,
        )
        assertTrue(NewSteps.isGraded(NewSteps.all(1).last(), 1), "the only Recall is graded")
    }

    @Test
    fun aCardOfTwoPartsGoesPartByPartAndEndsWithWhole() {
        val steps = NewSteps.all(2)
        assertEquals(
            listOf(
                NewStep(CardPhase.Listen, 0), NewStep(CardPhase.Read, 0, 1), NewStep(CardPhase.Read, 0, 2), NewStep(CardPhase.Read, 0, 3),
                NewStep(CardPhase.Recall, 0),
                NewStep(CardPhase.Listen, 1), NewStep(CardPhase.Read, 1, 1), NewStep(CardPhase.Read, 1, 2), NewStep(CardPhase.Read, 1, 3),
                NewStep(CardPhase.Recall, 1),
                NewStep(CardPhase.Whole, 0),
            ),
            steps,
        )
        assertEquals(CardPhase.Whole, steps.last().phase)
        assertFalse(NewSteps.isGraded(NewStep(CardPhase.Recall, 0), 2), "the Recall of a part is not graded")
        assertFalse(NewSteps.isGraded(NewStep(CardPhase.Recall, 1), 2))
        assertTrue(NewSteps.isGraded(NewStep(CardPhase.Whole), 2))
        assertNull(NewSteps.next(NewStep(CardPhase.Whole), 2))
    }

    // -- The saved position -------------------------------------------------------------------------------

    private fun session(first: Int, last: Int) =
        HifzSession(78, (first..last).map { HifzItem(it, it, AyahMark.REMEMBERED) }, index = last - first + 1)

    @Test
    fun thePartAndTheRepeatSurviveBeingSavedAsText() {
        val progress = CardProgress("new", CardPhase.Read, null, chunk = 2, repeat = 3)
        assertEquals(progress, CardProgress.decode(progress.encode()))
        val recall = CardProgress("new", CardPhase.Recall, session(4, 5), chunk = 1)
        assertEquals(recall, CardProgress.decode(recall.encode()))
        val whole = CardProgress("new", CardPhase.Whole, session(1, 5))
        assertEquals(whole, CardProgress.decode(whole.encode()))
    }

    @Test
    fun theFirstVersionOfTheTextIsReadAsPartZero() {
        assertEquals(CardProgress("new", CardPhase.Read), CardProgress.decode("c1~new~1~"))
        assertEquals(CardProgress("p42", CardPhase.Intro), CardProgress.decode("c1~p42~3~"))
        val recall = session(1, 3).copy(index = 1, revealed = true)
        val old = "c1~new~2~" + recall.encode()
        val decoded = CardProgress.decode(old)
        assertEquals(CardProgress("new", CardPhase.Recall, recall, chunk = 0, repeat = 1), decoded)
    }

    @Test
    fun brokenTextsOfTheNewVersionAreNotAPosition() {
        assertNull(CardProgress.decode("c2~new~1~0~1"))
        assertNull(CardProgress.decode("c2~new~1~x~1~"))
        assertNull(CardProgress.decode("c2~new~1~0~11~"), "a repeat past the last one")
        assertNull(CardProgress.decode("c2~new~2~0~1~"), "Recall without its session")
        assertNull(CardProgress.decode("c2~new~4~0~1~"), "Whole without its session")
        assertNull(CardProgress.decode("c2~~1~0~1~"))
        assertNull(CardProgress.decode("c2~new~9~0~1~"))
    }

    @Test
    fun anOldRecallOfTheWholePassageBecomesWholeWhenThePassageHasParts() {
        val parts = chunks(5)
        val saved = CardProgress("new", CardPhase.Recall, session(1, 5).copy(index = 2, revealed = false))
        val fit = CardProgressFit.of(saved, isNew = true, chunks = parts)
        assertEquals(CardPhase.Whole, fit.phase)
        assertEquals(saved.recall, fit.recall)
        // The same session of a one-part passage is its Recall.
        val short = CardProgressFit.of(
            CardProgress("new", CardPhase.Recall, session(1, 3).copy(index = 1)),
            isNew = true,
            chunks = chunks(3),
        )
        assertEquals(CardPhase.Recall, short.phase)
    }

    @Test
    fun theFitKeepsTheCardInsideItsOwnSteps() {
        val parts = chunks(5)
        assertEquals(CardPhase.Listen, CardProgressFit.of(CardProgress("new", CardPhase.Intro), true, parts).phase)
        assertEquals(1, CardProgressFit.of(CardProgress("new", CardPhase.Read, null, chunk = 9), true, parts).chunk)
        assertEquals(CardPhase.Recall, CardProgressFit.of(CardProgress("new", CardPhase.Whole, session(1, 3)), true, chunks(3)).phase)
        val review = CardProgressFit.of(CardProgress("p1", CardPhase.Read, null, chunk = 2, repeat = 2), false, emptyList())
        assertEquals(CardProgress("p1", CardPhase.Intro), review)
    }
}
