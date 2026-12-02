package tj.app.quran_todo.ui.hifz

import tj.app.quran_todo.hifz.model.ReviewGrade
import tj.app.quran_todo.ui.lesson.PassageRating
import tj.app.quran_todo.ui.lesson.PassageResults
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class HintLadderTest {
    private fun session(vararg ayahs: Int) = HifzSession(78, ayahs.map { HifzItem(100 + it, it) })

    @Test
    fun theStepsGoFromTheFirstLetterToTheWholeAyah() {
        assertNull(HintLadder.stepAt(0))
        assertEquals(
            listOf(HintStep.FIRST_LETTER, HintStep.FIRST_WORD, HintStep.AUDIO, HintStep.SHOW),
            (1..HintLadder.STEPS).map { HintLadder.stepAt(it) },
        )
        assertNull(HintLadder.stepAt(5))
        assertEquals(1, HintLadder.nextLevel(0))
        assertEquals(4, HintLadder.nextLevel(3))
        assertNull(HintLadder.nextLevel(4))
    }

    @Test
    fun whatEachLevelLeavesReadable() {
        assertEquals(emptySet(), HintLadder.shownWords(0, 5))
        assertEquals(emptySet(), HintLadder.shownWords(1, 5), "the first letter is drawn alone")
        assertTrue(HintLadder.showsOnlyFirstLetter(1))
        assertFalse(HintLadder.showsOnlyFirstLetter(2))
        assertEquals(setOf(0), HintLadder.shownWords(2, 5))
        assertEquals(setOf(0), HintLadder.shownWords(3, 5))
        assertTrue(HintLadder.playsAudio(3))
        assertFalse(HintLadder.playsAudio(2))
        assertEquals((0 until 5).toSet(), HintLadder.shownWords(4, 5))
        assertTrue(HintLadder.shows(4))
        assertEquals(emptySet(), HintLadder.shownWords(2, 0))
    }

    @Test
    fun theFirstLetterIsTheLetterOfTheFirstWordWithoutItsMarks() {
        assertEquals("ب", HintLadder.firstLetter(listOf("بِسْمِ", "ٱللَّهِ")))
        assertEquals("ا", HintLadder.firstLetter(listOf("ٱللَّهِ")), "alif wasla is a plain alif")
        assertNull(HintLadder.firstLetter(emptyList()))
    }

    @Test
    fun everyPressOpensTheNextStepForTheAyahInFocusAndCountsAsAPeek() {
        var s = session(1, 2)
        s = s.hintStep(0)
        assertEquals(1, s.items[0].hint)
        assertEquals(1, s.items[0].peeks)
        assertFalse(s.items[0].suggestsHard)
        s = s.hintStep(0)
        assertEquals(2, s.items[0].hint)
        assertEquals(2, s.items[0].peeks)
        assertTrue(s.items[0].suggestsHard, "two peeks: offered 'with a mistake'")
        assertFalse(s.revealed)
        s = s.hintStep(0).hintStep(0)
        assertEquals(4, s.items[0].hint)
        assertTrue(s.revealed, "the last step shows the ayah")
        assertEquals(0, s.items[1].hint, "another ayah is not touched")
    }

    @Test
    fun theLadderStopsAtTheEndAndIgnoresAnAyahThatIsNotInFocus() {
        val s = session(1, 2)
        assertEquals(s, s.hintStep(1), "the second ayah is not in focus yet")
        assertEquals(s, s.hintStep(9))
        val shown = s.hintStep(0).hintStep(0).hintStep(0).hintStep(0)
        assertEquals(shown, shown.hintStep(0), "after the ayah is shown there is nothing to open")
        assertEquals(4, shown.items[0].peeks)
    }

    @Test
    fun theHintStepOfTheNextAyahStartsAgainFromTheFirstStep() {
        var s = session(1, 2).hintStep(0).hintStep(0)
        s = s.markWithoutReveal(AyahMark.HARD)
        assertEquals(1, s.index)
        s = s.hintStep(1)
        assertEquals(1, s.items[1].hint)
        assertEquals(2, s.items[0].hint)
    }

    @Test
    fun theHintSurvivesBeingSavedAsTextAndTheOlderFormsAreStillRead() {
        val s = session(1, 2, 3).hintStep(0).hintStep(0).hintStep(0)
        assertTrue(s.encode().startsWith("h4|"))
        assertEquals(s, assertNotNull(HifzSession.decode(s.encode())))
        val h3 = assertNotNull(HifzSession.decode("h3|78|0|0|101:1:-1:0::0,102:2:-1:1:3:0"))
        assertEquals(listOf(0, 0), h3.items.map { it.hint })
        assertEquals(listOf(0, 1), h3.items.map { it.peeks })
        assertNull(HifzSession.decode("h4|78|0|0|101:1:-1:0::0:9"), "a hint level past the ladder")
        assertNull(HifzSession.decode("h4|78|0|0|101:1:-1:0::0"), "a field is missing")
    }

    // -- The passage result from the two answers ---------------------------------------------------------

    private fun answered(total: Int, mistakes: Int): HifzSession {
        val items = (1..total).map { HifzItem(100 + it, it, if (it <= mistakes) AyahMark.HARD else AyahMark.REMEMBERED) }
        return HifzSession(78, items, index = total)
    }

    @Test
    fun noMistakeIsGoodFewerThanHalfIsHardHalfOrMoreIsForgot() {
        assertEquals(ReviewGrade.GOOD, PassageResults.of(answered(5, 0))!!.grade)
        assertEquals(ReviewGrade.HARD, PassageResults.of(answered(5, 2))!!.grade)
        assertEquals(ReviewGrade.FORGOT, PassageResults.of(answered(4, 2))!!.grade)
        assertEquals(ReviewGrade.FORGOT, PassageResults.of(answered(5, 3))!!.grade)
        assertEquals(setOf(1, 2), PassageResults.of(answered(5, 2))!!.hard)
    }

    @Test
    fun theLessonNeverGivesEasyAndWaitsForTheLastAnswer() {
        for (total in 1..8) for (mistakes in 0..total) {
            assertTrue(PassageResults.of(answered(total, mistakes))!!.grade != ReviewGrade.EASY)
        }
        assertNull(PassageResults.of(session(1, 2)))
    }

    @Test
    fun changeOffersRememberedAllAndWasHard() {
        val s = answered(4, 2)
        val all = PassageResults.of(s, PassageRating.ALL_REMEMBERED)!!
        assertEquals(ReviewGrade.GOOD, all.grade)
        assertEquals(emptySet(), all.hard)
        val hard = PassageResults.of(s, PassageRating.WAS_HARD)!!
        assertEquals(ReviewGrade.HARD, hard.grade)
        assertEquals(setOf(1, 2), hard.hard)
        assertEquals(ReviewGrade.HARD, PassageResults.of(answered(3, 0), PassageRating.WAS_HARD)!!.grade)
    }
}
