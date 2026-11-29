package tj.app.quran_todo.common.voice.live

import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import tj.app.quran_todo.common.voice.LogMel

/**
 * The locating stage of [SessionFollower] (P4) on a made-up recitation: every word of the script is a tone at its own pitch, the
 * "model" reads the pitch back. The words are made of Arabic letters so the [Locator] can index them. The reciter starts in the middle of
 * surah 1, and the follower must find that out, start there, and not lose the words said while it was looking.
 */
class SessionLocateTest {
    private val letters = "ءبتثجحخدذرزسشصضطظعغفقكلمنهوي"
    private val scripts: PhoneticScripts
    private val all: List<String>

    init {
        val random = Random(11)
        val seen = HashSet<String>()
        fun word(): String {
            while (true) {
                val w = buildString { repeat(5) { append(letters[random.nextInt(letters.length)]) } }
                if (seen.add(w) && w.zipWithNext().none { it.first == it.second }) return w
            }
        }
        val text = buildString {
            for (ayah in 1..8) append("1\t$ayah\t${(1..4).joinToString(" ") { word() }}\n")
            for (ayah in 1..3) append("2\t$ayah\t${(1..3).joinToString(" ") { word() }}\n")
        }
        scripts = PhoneticScripts.parse(text)
        all = scripts.surahWords(1) + scripts.surahWords(2)
    }

    private fun mel() = LogMel(FloatArray(LogMel.Mels * LogMel.Bins) { if (it % LogMel.Bins == (it / LogMel.Bins) * 2) 1f else 0f })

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

    /** [count] words of surah 1 from word number [from] of the surah: 0.5 s a word, a pause of 0.8 s after every ayah. */
    private fun recitation(from: Int, count: Int): FloatArray {
        var out = FloatArray(0)
        var word = 0
        for (ayah in 1..8) {
            for (i in 0 until 4) {
                if (word >= from && word < from + count) out += tone(word, 0.5)
                word++
            }
            if (word > from && word <= from + count) out += FloatArray(12_800)
        }
        return out
    }

    private fun run(follower: SessionFollower, audio: FloatArray): List<SessionState> {
        val states = ArrayList<SessionState>()
        var at = 0
        while (at < audio.size) {
            val to = minOf(audio.size, at + 16_000)
            follower.push(audio.copyOfRange(at, to))
            states += follower.tick()
            at = to
        }
        return states
    }

    private val plan = LocatePlan(listOf(AyahSpan.surah(1, 8)), timeoutSeconds = 12.0)

    private fun follower(plan: LocatePlan = this.plan) =
        SessionFollower(PhonemeHearing(ToneHearing(), mel()), scripts, 1, 1, windowWords = 12, rollWords = 8, endSurah = 1, startWord = 0, locate = plan)

    @Test
    fun isLocatingUntilThePlaceIsFoundThenFollowsFromThere() {
        // starts at ayah 5 (word 16), 14 words
        val states = run(follower(), recitation(16, 14) + FloatArray(16_000 * 2))
        assertTrue(states.first().locating, "starts by looking")
        val foundAt = states.indexOfFirst { !it.locating }
        assertTrue(foundAt in 1 until states.size, "found at tick $foundAt")
        val last = states.last()
        assertTrue(last.located)
        assertEquals(1, last.surah)
        assertTrue(last.ayah in 5..8, "at ayah ${last.ayah}")
        // what was said while it looked is not lost: the words reached count from the start of the recitation
        assertTrue(last.words >= 10, "words reached ${last.words}")
        assertTrue(last.ayahsDone >= 2, "ayahs done ${last.ayahsDone}")
        // it did not wait for the end: the place was found within the first seconds
        assertTrue(foundAt <= 9, "found after $foundAt ticks")
    }

    @Test
    fun theStateBeforeTheAnswerIsThePlaceItWasStartedFrom() {
        val f = follower()
        assertTrue(f.isLocating)
        assertEquals(1, f.state.ayah)
        assertTrue(f.state.locating)
        assertEquals(false, f.state.located)
    }

    @Test
    fun startsInTheMiddleOfAnAyahAtTheRightWord() {
        // from the third word of ayah 6 (word 22)
        val states = run(follower(), recitation(22, 10) + FloatArray(16_000 * 2))
        val first = states.first { !it.locating }
        assertTrue(first.located)
        assertEquals(1, first.surah)
        assertTrue(first.ayah in 6..7, "ayah ${first.ayah}")
        val last = states.last()
        assertTrue(last.words >= 6, "words ${last.words}")
    }

    @Test
    fun withNoAnswerItFollowsFromTheStartAfterTheTimeout() {
        // the tones of words that are not in surah 1's scope at all: the words of surah 2, said with nothing to match in the plan
        val plan = LocatePlan(listOf(AyahSpan.surah(1, 8)), timeoutSeconds = 6.0)
        val f = follower(plan)
        val noise = (0 until 20).fold(FloatArray(0)) { acc, i -> acc + tone(32 + i % 3, 0.5) }
        val states = run(f, noise + FloatArray(16_000))
        val done = states.firstOrNull { !it.locating }
        assertNotNull(done, "gave up")
        assertEquals(false, done.located)
        assertEquals(1, done.surah)
        assertTrue(done.ayah <= 2, "back to the place it was started from: ayah ${done.ayah}")
    }

    @Test
    fun silenceCostsNothingAndDoesNotTimeOut() {
        val f = follower()
        val states = run(f, FloatArray(16_000 * 20))
        assertTrue(states.all { it.locating })
    }

    @Test
    fun aSessionWithoutAPlanFollowsAsBefore() {
        val f = SessionFollower(PhonemeHearing(ToneHearing(), mel()), scripts, 1, 3, windowWords = 12, rollWords = 8, endSurah = 1)
        assertEquals(false, f.isLocating)
        assertEquals(false, f.state.locating)
        assertEquals(3, f.state.ayah)
    }
}
