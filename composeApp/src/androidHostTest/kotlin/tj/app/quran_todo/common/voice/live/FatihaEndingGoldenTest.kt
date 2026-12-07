package tj.app.quran_todo.common.voice.live

import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.sin
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import tj.app.quran_todo.common.voice.ForcedAligner
import tj.app.quran_todo.common.voice.LogMel
import tj.app.quran_todo.common.voice.PhonemeClasses

/**
 * The ending of Al-Fatiha (1:7, Minshawi, a 13 s ayah without a pause; its last word «الضّالّين» has a 6-count madd of 2.7 s) with the
 * real model's log-probabilities (Hisnlabs tajweed-v2 int8, recorded with `FatihaTickScheduleEvalTest.lastWordProbe`).
 *
 * The false error: the live check cuts a long sound without a pause by force (every 4 s) and used to hear the second piece on its own;
 * a model that starts inside a sound writes an onset sign that is not there («قَ» before the madd goes on), and the last word was marked
 * wrong in 2 runs of 3. Now such a piece is heard with a second of the audio before it ([LiveFollower]).
 */
class FatihaEndingGoldenTest {
    private fun load(name: String): FloatArray {
        val bytes = javaClass.classLoader!!.getResourceAsStream("voice/golden/$name.f32")!!.use { it.readBytes() }
        return FloatArray(bytes.size / 4).also { ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN).asFloatBuffer().get(it) }
    }

    private val ayah7 = listOf("صِرَاطَ", "لَذِۦنَ", "ءَنعَمتَ", "عَلَيهِم", "غَيرِ", "لمَغضُۥبِ", "عَلَيهِم", "وَلَ", "ضَالِۦن")
        .map { PhonemeClasses.labels(it) }

    private fun lastLoss(probs: FloatArray): Double {
        val steps = probs.size / PhonemeClasses.Count
        return ForcedAligner().align(probs, steps, ayah7).losses.last()
    }

    @Test
    fun theWholeEndingIsRead() {
        val whole = load("fatiha17_whole")
        val result = ForcedAligner().align(whole, whole.size / PhonemeClasses.Count, ayah7)
        assertTrue(result.verdicts.all { it == tj.app.quran_todo.common.voice.WordVerdict.Correct }, "${result.marks}")
        assertTrue(lastLoss(whole) < 1.0, "loss ${lastLoss(whole)}")
    }

    @Test
    fun aPieceThatStartsInsideTheMaddWritesASignThatIsNotThere() {
        // The old chunking: the piece cut at 44.5 s (inside the madd) heard alone, the rows joined. Documents why the piece needs context.
        val joined = load("fatiha17_seam_a") + load("fatiha17_seam_b")
        assertTrue(lastLoss(joined) > lastLoss(load("fatiha17_whole")), "the seam is not worse than the whole")
    }

    /** A model that writes only blanks; remembers how many frames every call had. */
    private class Recording : ProbHearing {
        val frames = ArrayList<Int>()
        override fun hear(mel: FloatArray, frames: Int) = ""
        override fun logProbs(mel: FloatArray, frames: Int): FloatArray {
            this.frames += frames
            val rows = frames / 2
            return FloatArray(rows * PhonemeClasses.Count) { if (it % PhonemeClasses.Count == 0) 0f else -20f }
        }
    }

    @Test
    fun aPieceCutByForceIsHeardWithItsNeighbours() {
        val recording = Recording()
        val mel = LogMel(FloatArray(LogMel.Mels * LogMel.Bins) { if (it % LogMel.Bins == (it / LogMel.Bins) * 2) 1f else 0f })
        val follower = LiveFollower(PhonemeHearing(recording, mel), listOf("abcd", "efgh"))
        val seconds = 12
        // one long sound with no pause, ticks of 0.25 s
        for (i in 0 until seconds * 4) {
            follower.push(FloatArray(4000) { (0.4 * sin(2 * PI * 220 * (i * 4000 + it) / 16_000)).toFloat() })
            follower.tick()
        }
        // The open tail is 4.25 s at most (about 5 s with the padding): a call that is longer than that has context.
        val longest = recording.frames.max()
        assertTrue(longest >= 560, "no piece was heard with context: longest $longest frames")
        // The rows kept are the rows of the audio: no frame twice, none lost.
        val final = follower.finish()
        assertEquals(seconds.toDouble(), final.audioSeconds, 1e-6)
    }
}
