package tj.app.quran_todo.common.voice.live

import kotlin.math.PI
import kotlin.math.sin
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import tj.app.quran_todo.common.voice.LogMel
import tj.app.quran_todo.common.voice.PhonemeClasses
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
    fun aTickWithLessThanFourTenthsOfASecondOfNewAudioIsSkipped() {
        val fake = FakeHearing(words)
        val follower = follower(fake)
        follower.push(tone(2.0))
        assertEquals(1, follower.tick().ticks)
        follower.push(tone(0.3))
        assertEquals(1, follower.tick().ticks)
        assertEquals(1, fake.calls)
        follower.push(tone(0.2))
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
        // forced pieces of at most 4 s, cut near their end, and the open tail
        assertTrue(fake.calls in 7..9, "calls ${fake.calls}")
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

    /**
     * The real model's side ([ProbHearing]): one word of [arabic] per [FramesPerWord] frames, as sure log-probabilities (each sign
     * one step, a blank after it); the word at [skip] is not said.
     */
    private class ProbFake(private val arabic: List<String>, private val skip: Int = -1) : ProbHearing {
        override fun hear(mel: FloatArray, frames: Int): String =
            logProbs(mel, frames).let { PhonemeClasses.greedy(it, it.size / PhonemeClasses.Count) }

        override fun logProbs(mel: FloatArray, frames: Int): FloatArray {
            val padFrames = 2 * 6400 / 160
            val count = ((frames - padFrames) / FramesPerWord).coerceIn(0, arabic.size)
            val steps = frames / 2
            val out = FloatArray(steps * PhonemeClasses.Count) { if (it % PhonemeClasses.Count == 0) 0f else -20f }
            var t = 10
            for (index in 0 until count) {
                if (index != skip) {
                    for (label in PhonemeClasses.labels(arabic[index])) {
                        if (t + 1 >= steps) break
                        out[t * PhonemeClasses.Count] = -20f
                        out[t * PhonemeClasses.Count + label] = 0f
                        t += 2
                    }
                }
                t += 4
            }
            return out
        }
    }

    /** Surah Al-Ikhlas, the phonetic words of the app (`quran-phonetics.tsv`). */
    private val ikhlas = listOf("قُل", "هُوَ", "لَاهُ", "ءَحَدڇ", "ءَلَاهُ", "صَمَدڇ")

    @Test
    fun withTheModelsProbabilitiesTheWordsAreAligned() {
        val follower = LiveFollower(PhonemeHearing(ProbFake(ikhlas), mel()), ikhlas)
        follower.push(tone(2.0))
        val early = follower.tick()
        assertTrue(early.shown in 1 until ikhlas.size, "shown ${early.shown}")
        assertTrue(early.verdicts.all { it == WordVerdict.Correct }, "${early.verdicts}")
        follower.push(tone(ikhlas.size * FramesPerWord / 100.0 - 1.5))
        val final = follower.finish()
        assertEquals(List(ikhlas.size) { WordVerdict.Correct }, final.judgement.verdicts)
    }

    @Test
    fun withTheModelsProbabilitiesAWordNotSaidIsMissed() {
        val follower = LiveFollower(PhonemeHearing(ProbFake(ikhlas, skip = 2), mel()), ikhlas)
        follower.push(tone(ikhlas.size * FramesPerWord / 100.0 + 0.5))
        val final = follower.finish()
        assertEquals(WordVerdict.Missed, final.judgement.verdicts[2], "${final.judgement.verdicts}")
        assertEquals(1, final.judgement.verdicts.count { it != WordVerdict.Correct })
    }

    @Test
    fun aLongRecordingDropsItsFinishedAudioAndKeepsTheTime() {
        val follower = LiveFollower(PhonemeHearing(ProbFake(ikhlas), mel()), ikhlas)
        repeat(70) {
            follower.push(tone(1.0))
            follower.tick()
        }
        assertEquals(70 * 16_000L, follower.sampleCount)
        assertTrue(follower.state.audioSeconds >= 69.9, "${follower.state.audioSeconds}")
        assertTrue(follower.tailAudio().size < 16_000 * 12, "tail ${follower.tailAudio().size}")
        assertEquals(ikhlas.size, follower.finish().judgement.verdicts.size)
    }

    companion object {
        const val FramesPerWord = 40
    }
}
