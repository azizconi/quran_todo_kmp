package tj.app.quran_todo.common.voice.live

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import tj.app.quran_todo.common.voice.PhoneticCheck
import tj.app.quran_todo.common.voice.WordVerdict

class LiveMatcherTest {
    private val words = listOf("abcd", "efgh", "ijkl", "mnop", "qrst", "uvwx")

    @Test
    fun rightWordsAreShownAtOnce() {
        val matcher = LiveMatcher(words)
        matcher.update("abcdefghijkl")
        assertTrue(matcher.shown >= 2)
        assertTrue(matcher.marks.all { it == LiveMark.Correct }, "${matcher.marks}")
    }

    @Test
    fun aWrongWordWaitsForItsConfirmation() {
        val matcher = LiveMatcher(words)
        val heard = "abcdzzzzijklmnop"
        matcher.update(heard)
        assertEquals(LiveMark.Pending, matcher.marks[1], "first tick: not shown yet")
        matcher.update(heard)
        assertEquals(LiveMark.Replaced, matcher.marks[1], "the same verdict twice, and a later word is there")
        assertEquals(LiveMark.Correct, matcher.marks[0])
    }

    @Test
    fun aWordThatTheNextTickFixesIsNeverMarked() {
        val matcher = LiveMatcher(words)
        // the model is still writing the word down: first a part of it, then all of it
        matcher.update("abcdeijklmnop")
        matcher.update("abcdefghijklmnop")
        matcher.update("abcdefghijklmnopqrst")
        assertTrue(matcher.marks.none { it == LiveMark.Missed || it == LiveMark.Replaced }, "${matcher.marks}")
    }

    @Test
    fun shownNeverGoesDown() {
        val matcher = LiveMatcher(words)
        matcher.update("abcdefghijklmnop")
        val before = matcher.shown
        matcher.update("abcd")
        assertEquals(before, matcher.shown)
    }

    @Test
    fun aRepeatedEndOfAPieceIsNotAMistake() {
        // the model heard the fading end of "ijkl" again at the start of the next piece
        val judgement = PhoneticCheck.judge(words, "abcdefghijklklmnopqrstuvwx", PhoneticCheck.Options.Tuned)
        assertTrue(judgement.verdicts.all { it == WordVerdict.Correct }, "${judgement.verdicts}")
        assertTrue(judgement.extras.isEmpty(), "${judgement.extras.map { it.signs }}")
        // the reference rule counts it
        val strict = PhoneticCheck.judge(words, "abcdefghijklklmnopqrstuvwx", PhoneticCheck.Options.Reference)
        assertTrue(strict.verdicts.any { it != WordVerdict.Correct } || strict.extras.isNotEmpty())
    }

    @Test
    fun aRealExtraWordIsStillFound() {
        val judgement = PhoneticCheck.judge(words, "abcdefghzyxwvijklmnopqrstuvwx", PhoneticCheck.Options.Tuned)
        assertEquals(1, judgement.extras.size)
    }

    @Test
    fun aMissedWordIsStillFound() {
        val judgement = PhoneticCheck.judge(words, "abcdijklmnopqrstuvwx", PhoneticCheck.Options.Tuned)
        assertEquals(WordVerdict.Missed, judgement.verdicts[1])
    }

    @Test
    fun theTunedThresholdForgivesAWordTheModelBlurred() {
        // 3 of 7 signs of the word differ: the model's own slip, not the reciter's
        val seven = listOf("abcdefg", "hijklmn")
        val heard = "abxxxfghijklmn"
        assertEquals(WordVerdict.Replaced, PhoneticCheck.judge(seven, heard, PhoneticCheck.Options.Reference).verdicts[0])
        assertEquals(WordVerdict.Correct, PhoneticCheck.judge(seven, heard, PhoneticCheck.Options.Tuned).verdicts[0])
    }
}
