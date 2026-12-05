package tj.app.quran_todo.common.voice.live

import kotlin.math.PI
import kotlin.math.sin
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import tj.app.quran_todo.common.voice.LogMel

/**
 * [SessionFollower] on a made-up recitation: every word of the script is a tone at its own pitch (one mel row per word), the "model"
 * reads the pitch back and writes the word down. So the audio carries its words, and a follower that starts again in the middle of the
 * audio hears the right words from there.
 */
class SessionFollowerTest {
    // Surah 1: 8 ayahs of 4 words, surah 2: 3 ayahs of 3 words. Words are made of letters of their own so none looks like another.
    private val scripts = PhoneticScripts.parse(
        buildString {
            var n = 0
            fun word() = "${('a' + n / 26)}${('A' + n % 26)}${('a' + n % 26)}${('A' + n / 26)}".also { n++ }
            for (ayah in 1..8) append("1\t$ayah\t${(1..4).joinToString(" ") { word() }}\n")
            for (ayah in 1..3) append("2\t$ayah\t${(1..3).joinToString(" ") { word() }}\n")
        },
    )
    private val all: List<String> = scripts.surahWords(1) + scripts.surahWords(2)

    private fun mel() = LogMel(FloatArray(LogMel.Mels * LogMel.Bins) { if (it % LogMel.Bins == (it / LogMel.Bins) * 2) 1f else 0f })

    /** Reads the pitch of every frame back as the word of that pitch. */
    private inner class ToneHearing : Hearing {
        override fun hear(mel: FloatArray, frames: Int): String {
            var quiet = Float.MAX_VALUE
            for (v in mel) if (v < quiet) quiet = v
            val out = StringBuilder()
            var previous = -1
            var run = 0
            for (frame in 0 until frames) {
                var best = -1
                var value = quiet + 1f
                for (row in 0 until LogMel.Mels) {
                    val v = mel[row * frames + frame]
                    if (v > value) { value = v; best = row }
                }
                if (best == previous) run++ else { previous = best; run = 1 }
                if (best >= 0 && run == 8) out.append(all[best - 3])
            }
            return out.toString()
        }
    }

    private fun tone(word: Int, seconds: Double): FloatArray {
        val hz = 80.0 * (word + 3)
        return FloatArray((seconds * 16_000).toInt()) { (0.4 * sin(2 * PI * hz * it / 16_000)).toFloat() }
    }

    /** The recitation of [wordCount] words from the first one: 0.5 s a word, a pause of 0.8 s after every ayah. */
    private fun recitation(wordCount: Int): FloatArray {
        val sizes = scripts.ayahs(1).map { scripts.ayah(1, it)!!.size } + scripts.ayahs(2).map { scripts.ayah(2, it)!!.size }
        var out = FloatArray(0)
        var word = 0
        for (size in sizes) {
            for (i in 0 until size) {
                if (word >= wordCount) return out
                out += tone(word, 0.5)
                word++
            }
            out += FloatArray(12_800)
        }
        return out
    }

    private fun run(follower: SessionFollower, audio: FloatArray): List<SessionState> {
        val states = ArrayList<SessionState>()
        var from = 0
        while (from < audio.size) {
            val to = minOf(audio.size, from + 16_000)
            follower.push(audio.copyOfRange(from, to))
            states += follower.tick()
            from = to
        }
        return states
    }

    @Test
    fun followsOverTheEndOfASurahAndSlidesItsWindow() {
        val follower = SessionFollower(PhonemeHearing(ToneHearing(), mel()), scripts, 1, 1, windowWords = 12, rollWords = 8)
        val states = run(follower, recitation(all.size) + FloatArray(16_000 * 2))
        val last = states.last()
        assertTrue(last.rolls >= 2, "the window slid ${last.rolls} times")
        assertTrue(last.words >= all.size - 1, "words reached ${last.words} of ${all.size}")
        assertTrue(last.ayahsDone >= 10, "ayahs done ${last.ayahsDone}")
        assertEquals(2, last.lastDoneSurah)
        var words = 0
        var ayahs = 0
        for (state in states) {
            assertTrue(state.words >= words, "words never go back: ${state.words} after $words")
            assertTrue(state.ayahsDone >= ayahs, "ayahs never go back")
            words = state.words
            ayahs = state.ayahsDone
        }
    }

    @Test
    fun startsFromTheChosenAyah() {
        val follower = SessionFollower(PhonemeHearing(ToneHearing(), mel()), scripts, 1, 3, windowWords = 12, rollWords = 8)
        val state = follower.state
        assertEquals(1, state.surah)
        assertEquals(3, state.ayah)
        assertEquals(0, state.ayahsDone)
        assertEquals(null, state.lastDoneAyah)
    }

    @Test
    fun theCurrentAyahIsTheOneBeingRead() {
        val follower = SessionFollower(PhonemeHearing(ToneHearing(), mel()), scripts, 1, 1, windowWords = 12, rollWords = 8)
        // 6 words: the first ayah is done, the second is being read
        val states = run(follower, recitation(6) + FloatArray(8_000))
        val last = states.last()
        assertEquals(1, last.surah)
        assertTrue(last.ayah in 1..2, "ayah ${last.ayah}")
        assertTrue(last.ayahsDone >= 1, "done ${last.ayahsDone}")
    }

    @Test
    fun theWordInTheAyahCountsFromZeroAndAgreesWithTheWordsReached() {
        val follower = SessionFollower(PhonemeHearing(ToneHearing(), mel()), scripts, 1, 1, windowWords = 12, rollWords = 8)
        assertEquals(0, follower.state.wordInAyah)
        val states = run(follower, recitation(6) + FloatArray(8_000))
        for (state in states) {
            assertTrue(state.wordInAyah in 0..3, "word ${state.wordInAyah}")
        }
        val last = states.last()
        assertTrue(last.words in 4..7, "words ${last.words}")
        assertEquals(last.words - (last.ayah - 1) * 4, last.wordInAyah)
    }

    @Test
    fun withAnEndSurahItStopsAtTheEndOfThatSurahAndSaysFinished() {
        val follower = SessionFollower(PhonemeHearing(ToneHearing(), mel()), scripts, 1, 1, windowWords = 12, rollWords = 8, endSurah = 1)
        val states = run(follower, recitation(32) + FloatArray(16_000 * 2))
        val last = states.last()
        assertTrue(last.finished, "finished at ${last.words} words")
        assertEquals(32, last.words)
        assertEquals(1, last.surah, "does not go on into surah 2")
        assertEquals(8, last.ayahsDone)
        assertEquals(1, last.lastDoneSurah)
        assertEquals(8, last.lastDoneAyah)
        // never reported finished before the last word
        assertTrue(states.dropLast(1).none { it.finished && it.words < 32 })
    }

    @Test
    fun withoutAnEndSurahItIsNeverFinished() {
        val follower = SessionFollower(PhonemeHearing(ToneHearing(), mel()), scripts, 1, 1, windowWords = 12, rollWords = 8)
        val states = run(follower, recitation(all.size) + FloatArray(16_000 * 2))
        assertTrue(states.none { it.finished })
    }

    @Test
    fun anEndSurahOfTheStartingSurahKeepsTheTextShort() {
        // start in the middle of surah 1, stop at its end: 5 ayahs of 4 words
        val follower = SessionFollower(PhonemeHearing(ToneHearing(), mel()), scripts, 1, 4, windowWords = 12, rollWords = 8, endSurah = 1)
        assertEquals(1, follower.state.surah)
        assertEquals(4, follower.state.ayah)
        assertTrue(!follower.state.finished)
    }

    @Test
    fun anEndAyahStopsInsideTheSurah() {
        // the scope is the first 3 ayahs of surah 1 (12 words): finished when the last of them is reached
        val follower = SessionFollower(PhonemeHearing(ToneHearing(), mel()), scripts, 1, 1, windowWords = 12, rollWords = 8, endSurah = 1, endAyah = 3)
        val states = run(follower, recitation(12) + FloatArray(16_000 * 2))
        val last = states.last()
        assertTrue(last.finished, "finished at ${last.words} words")
        assertEquals(12, last.words)
        assertEquals(3, last.ayahsDone)
        assertTrue(states.dropLast(1).none { it.finished && it.words < 12 })
    }

    @Test
    fun withoutAnEndTheVoiceGoesOverTheSurahBoundary() {
        val follower = SessionFollower(PhonemeHearing(ToneHearing(), mel()), scripts, 1, 1, windowWords = 12, rollWords = 8)
        val states = run(follower, recitation(36) + FloatArray(16_000 * 2))
        // surah 1 has 32 words, then surah 2 begins
        assertTrue(states.any { it.surah == 2 }, "reached surah 2")
        assertTrue(states.none { it.finished })
    }
}
