package tj.app.quran_todo.voice

import java.nio.FloatBuffer

/**
 * Greedy CTC decoding of the phoneme model: the best class of each step, repeats and blanks dropped. Kept apart from the ONNX session
 * so that it can be tested on the JVM with plain numbers.
 */
object CtcDecoder {
    /**
     * The 42 signs of the model in the order of its config.json (output class i is `PHONEMES[i - 1]`, class 0 is the CTC blank). Built
     * from code points so that no editor can mangle them.
     */
    val PHONEMES: List<Char> = intArrayOf(
        0x0621, 0x0628, 0x062A, 0x062B, 0x062C, 0x062D, 0x062E, 0x062F, 0x0630, 0x0631, 0x0632, 0x0633, 0x0634, 0x0635,
        0x0636, 0x0637, 0x0638, 0x0639, 0x063A, 0x0641, 0x0642, 0x0643, 0x0644, 0x0645, 0x0646, 0x0647, 0x0648, 0x064A,
        0x0627,
        0x06E6, 0x06E5, 0x064E, 0x064F, 0x0650, 0x06EA, 0x0640, 0x0672, 0x0687, 0x06BA, 0x06FE, 0x06DC, 0x0619,
    ).map { it.toChar() }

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
