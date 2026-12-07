package tj.app.quran_todo.common.voice.live

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import tj.app.quran_todo.common.voice.PhonemeClasses
import tj.app.quran_todo.common.voice.WordVerdict

class WindowAlignerTest {
    /** A long passage of made-up words (2 to 5 signs, no sign twice in a row). */
    private val words: List<String> = Random(3).let { rng ->
        List(150) {
            val out = StringBuilder()
            repeat(rng.nextInt(2, 6)) {
                var sign: Char
                do sign = PhonemeClasses.Signs[rng.nextInt(PhonemeClasses.Signs.size)] while (out.isNotEmpty() && out.last() == sign)
                out.append(sign)
            }
            out.toString()
        }
    }

    /** Log-probabilities of a model sure of every frame: each sign two frames and a blank, three blanks between words. */
    private fun sure(read: List<String>): Pair<FloatArray, Int> {
        val frames = ArrayList<Int>()
        repeat(5) { frames += 0 }
        for (word in read) {
            for (label in PhonemeClasses.labels(word)) {
                frames += label
                frames += label
                frames += 0
            }
            repeat(3) { frames += 0 }
        }
        repeat(5) { frames += 0 }
        val lp = FloatArray(frames.size * PhonemeClasses.Count) { -20f }
        frames.forEachIndexed { t, label -> lp[t * PhonemeClasses.Count + label] = 0f }
        return lp to frames.size
    }

    /** Ticks every 50 frames as the recording grows; returns the last progress. */
    private fun live(aligner: WindowAligner, lp: FloatArray, steps: Int): List<WordVerdict> {
        var shown = 0
        var verdicts = emptyList<WordVerdict>()
        var t = 50
        while (true) {
            val now = minOf(t, steps)
            val progress = aligner.progress(lp.copyOf(now * PhonemeClasses.Count), now)!!
            assertTrue(progress.shown >= shown - 1, "shown ${progress.shown} after $shown")
            assertEquals(progress.shown, progress.verdicts.size)
            shown = maxOf(shown, progress.shown)
            verdicts = progress.verdicts
            if (now == steps) break
            t += 50
        }
        return verdicts
    }

    @Test
    fun aLongPassageMovesTheWindowAndStaysCorrect() {
        val (lp, steps) = sure(words)
        val aligner = WindowAligner(words)
        val verdicts = live(aligner, lp, steps)
        assertTrue(aligner.settledWords >= 80, "settled ${aligner.settledWords}")
        assertEquals(words.size, verdicts.size)
        assertTrue(verdicts.all { it == WordVerdict.Correct }, "$verdicts")
        val judgement = aligner.judge(lp, steps)
        assertEquals(List(words.size) { WordVerdict.Correct }, judgement.verdicts)
        assertTrue(judgement.extras.isEmpty())
    }

    @Test
    fun aWordSkippedLateInALongPassageIsMissed() {
        val (lp, steps) = sure(words.filterIndexed { index, _ -> index != 120 })
        val aligner = WindowAligner(words)
        val verdicts = live(aligner, lp, steps)
        assertEquals(WordVerdict.Missed, verdicts[120], "$verdicts")
        assertEquals(1, verdicts.count { it != WordVerdict.Correct }, "$verdicts")
        val judgement = aligner.judge(lp, steps)
        assertEquals(WordVerdict.Missed, judgement.verdicts[120])
        assertEquals(1, judgement.verdicts.count { it != WordVerdict.Correct })
    }

    @Test
    fun theFramesOfSettledWordsCanBeDropped() {
        val (lp, steps) = sure(words.filterIndexed { index, _ -> index != 120 })
        // A small limit: the whole passage can never be judged at once, so the settled frames go.
        val aligner = WindowAligner(words, maxFinishCells = 10_000)
        var offset = 0
        var kept = lp
        var t = 50
        var dropped = false
        var last: List<WordVerdict> = emptyList()
        while (true) {
            val now = minOf(t, steps)
            val rows = kept.copyOf((now - offset) * PhonemeClasses.Count)
            last = aligner.progress(rows, now, offset)!!.verdicts
            val drop = aligner.droppable(now)
            if (drop > offset) {
                kept = kept.copyOfRange((drop - offset) * PhonemeClasses.Count, kept.size)
                offset = drop
                dropped = true
            }
            if (now == steps) break
            t += 50
        }
        assertTrue(dropped)
        assertEquals(WordVerdict.Missed, last[120])
        val judgement = aligner.judge(kept, steps, offset)
        assertEquals(words.size, judgement.verdicts.size)
        assertEquals(WordVerdict.Missed, judgement.verdicts[120])
        assertEquals(1, judgement.verdicts.count { it != WordVerdict.Correct }, "${judgement.verdicts}")
    }

    @Test
    fun theLastWordOpensWithoutItsClosingPauseSignWhenSilenceFollows() {
        // The real model writes the closing pause sign (ڇ) of a word only when more speech follows; after the last word of a
        // passage it is never written, and the word used to stay shut for good (the session never ended).
        val stop = PhonemeClasses.Signs[PhonemeClasses.StopClass - 1].toString()
        val passage = listOf("abc".map { PhonemeClasses.Signs[it - 'a'] }.joinToString(""), PhonemeClasses.Signs[3].toString() + PhonemeClasses.Signs[4] + stop)
        // The model hears the whole passage but leaves the stop sign out of the last word; then a second of silence.
        val heard = passage.dropLast(1) + passage.last().dropLast(1)
        val (lp, steps) = sure(heard)
        val progress = WindowAligner(passage).progress(lp.copyOf(steps * PhonemeClasses.Count), steps)!!
        assertEquals(passage.size, progress.shown, "the last word did not open: ${progress.shown}")
        assertEquals(List(passage.size) { WordVerdict.Correct }, progress.verdicts)
        // Not before it is said: only the first word heard, the last stays shut.
        val (lp1, steps1) = sure(heard.take(1))
        assertEquals(1, WindowAligner(passage).progress(lp1.copyOf(steps1 * PhonemeClasses.Count), steps1)!!.shown)
    }
}
