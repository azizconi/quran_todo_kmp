package tj.app.quran_todo.common.voice.live

import kotlin.math.PI
import kotlin.math.sin
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import tj.app.quran_todo.common.voice.LogMel
import tj.app.quran_todo.common.voice.WordVerdict

class LiveFollowerTest {
    private val words = listOf("abcd", "efgh", "ijkl", "mnop", "qrst", "uvwx")

    /** A model that hears one word per [FramesPerWord] frames of the audio (padding included), in order from the first word. */
    private class FakeHearing(private val words: List<String>, private val damage: Map<Int, String> = emptyMap()) : Hearing {
        var calls = 0
        override fun hear(mel: FloatArray, frames: Int): String {
            calls++
            val padFrames = 2 * 6400 / 160
            val count = ((frames - padFrames) / FramesPerWord).coerceIn(0, words.size)
            return (0 until count).joinToString("") { damage[it] ?: words[it] }
        }
    }

    private fun mel() = LogMel(FloatArray(LogMel.Mels * LogMel.Bins) { if (it % LogMel.Bins == (it / LogMel.Bins) * 2) 1f else 0f })

    private fun tone(seconds: Double) = FloatArray((seconds * 16_000).toInt()) { (0.4 * sin(2 * PI * 220 * it / 16_000)).toFloat() }

    private fun follower(fake: Hearing) = LiveFollower(PhonemeHearing(fake, mel()), words)

    @Test
    fun wordsAreShownAsTheAudioGrowsAndNeverGoDown() {
        val follower = follower(FakeHearing(words))
        var previous = 0
        repeat(6) {
            follower.push(tone(1.0))
            val state = follower.tick()
            assertTrue(state.shown >= previous, "shown ${state.shown} after $previous")
            previous = state.shown
        }
        assertTrue(previous > 0, "nothing was shown")
        assertEquals(6, follower.latency.count)
        assertTrue(follower.state.audioSeconds >= 5.9)
    }

    @Test
    fun aTickWithoutNewAudioDoesNothing() {
        val fake = FakeHearing(words)
        val follower = follower(fake)
        follower.push(FloatArray(1000))
        assertEquals(0, follower.tick().ticks)
        assertEquals(0, fake.calls)
    }

    @Test
    fun aTickWithLessThanASecondOfNewAudioIsSkipped() {
        val fake = FakeHearing(words)
        val follower = follower(fake)
        follower.push(tone(2.0))
        assertEquals(1, follower.tick().ticks)
        follower.push(tone(0.6))
        assertEquals(1, follower.tick().ticks)
        assertEquals(1, fake.calls)
        follower.push(tone(0.5))
        assertEquals(2, follower.tick().ticks)
    }

    @Test
    fun finishJudgesTheWholePassage() {
        val follower = follower(FakeHearing(words))
        follower.push(tone(words.size * FramesPerWord / 100.0 + 0.5))
        val result = follower.finish()
        assertEquals(words.size, result.judgement.verdicts.size)
        assertTrue(result.judgement.verdicts.all { it == WordVerdict.Correct }, "${result.judgement.verdicts}")
    }

    @Test
    fun aWrongWordIsFoundByFinish() {
        val follower = follower(FakeHearing(words, damage = mapOf(2 to "zzzz")))
        follower.push(tone(words.size * FramesPerWord / 100.0 + 0.5))
        val result = follower.finish()
        assertTrue(result.judgement.verdicts[2] != WordVerdict.Correct, "${result.judgement.verdicts}")
        assertEquals(WordVerdict.Correct, result.judgement.verdicts[0])
    }

    @Test
    fun aLongTailIsFinishedByForce() {
        val fake = FakeHearing(words)
        val follower = follower(fake)
        follower.push(tone(30.0))
        val state = follower.tick()
        assertEquals(1, state.ticks)
        // forced pieces of at most 10 s, cut near their end, and the open tail
        assertTrue(fake.calls in 3..4, "calls ${fake.calls}")
        val before = fake.calls
        follower.push(tone(1.0))
        follower.tick()
        // at most one more forced piece and the open tail: the finished pieces are not heard again
        assertTrue(fake.calls - before in 1..2, "calls ${fake.calls - before} more")
    }

    @Test
    fun latencyStatsUseTheNearestRank() {
        val stats = LatencyStats()
        for (v in 1L..100L) stats.add(v)
        assertEquals(50, stats.median())
        assertEquals(95, stats.p95())
        assertEquals(100, stats.max())
        assertEquals(0, LatencyStats().p95())
    }

    @Test
    fun scriptsAreParsed() {
        val scripts = PhoneticScripts.parse("1\t1\tab cd\n1\t2\t!\n1\t3\tef\n2\t1\tgh ij kl\n")
        assertEquals(listOf("ab", "cd"), scripts.ayah(1, 1))
        assertEquals(null, scripts.ayah(1, 2))
        assertEquals(listOf("ab", "cd", "ef"), scripts.surahWords(1))
        assertEquals(listOf(1, 2, 3), scripts.ayahs(1))
    }

    @Test
    fun benchJsonHasTheKeysOfTheEvalScript() {
        val entry = BenchEntry(listOf("ab\"c", "d"), 1.234, 2, 3.04, 5.0)
        val json = RecitationBench.toJson(mapOf("p1" to entry))
        assertTrue(json.contains("\"p1\": {\"parts\": [\"ab\\\"c\", \"d\"], \"wall\": 1.23, \"chunks\": 2, \"longest\": 3.0}"), json)
    }

    @Test
    fun benchHearsEveryPiece() {
        val pcm = tone(3.0) + FloatArray(8000) + tone(3.0)
        val entry = RecitationBench.hear(PhonemeHearing(FakeHearing(words), mel()), pcm)
        assertEquals(2, entry.chunks)
        assertEquals(2, entry.parts.size)
    }

    companion object {
        const val FramesPerWord = 40
    }
}
