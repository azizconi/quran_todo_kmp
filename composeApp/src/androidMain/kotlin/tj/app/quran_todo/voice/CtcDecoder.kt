package tj.app.quran_todo.voice

import java.nio.FloatBuffer
import tj.app.quran_todo.common.voice.PhonemeClasses

/**
 * Greedy CTC decoding of the phoneme model: the best class of each step, repeats and blanks dropped. Kept apart from the ONNX session
 * so that it can be tested on the JVM with plain numbers.
 */
object CtcDecoder {
    /** The 42 signs of the model (output class i is `PHONEMES[i - 1]`, class 0 is the CTC blank): [PhonemeClasses.Signs]. */
    val PHONEMES: List<Char> = PhonemeClasses.Signs

    /** [values] is `steps` rows of `classes` log-probabilities, row-major, read from the buffer's position. */
    fun greedy(values: FloatBuffer, steps: Int, classes: Int): String {
        val out = StringBuilder()
        var previous = 0
        for (t in 0 until steps) {
            val base = values.position() + t * classes
            var best = 0
            var bestValue = values.get(base)
            for (c in 1 until classes) {
                val value = values.get(base + c)
                if (value > bestValue) {
                    bestValue = value
                    best = c
                }
            }
            if (best != 0 && best != previous && best <= PHONEMES.size) out.append(PHONEMES[best - 1])
            previous = best
        }
        return out.toString()
    }
}
