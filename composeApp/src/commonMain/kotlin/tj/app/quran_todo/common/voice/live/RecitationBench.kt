package tj.app.quran_todo.common.voice.live

import kotlin.math.roundToLong
import kotlin.time.TimeSource
import tj.app.quran_todo.common.voice.SilenceSplitter

/**
 * One passage heard the way `scripts/voice_eval_hisn.py hear` does it (its `results/hisn_heard.json`): the recording is cut at its
 * silences, every piece (28 s at most) is heard once. [parts] are the signs of the pieces, [wallSeconds] the time the model and the mel
 * took, [longest] the longest piece in seconds.
 */
class BenchEntry(val parts: List<String>, val wallSeconds: Double, val chunks: Int, val longest: Double, val audioSeconds: Double)

/** The WAV -> signs bench (task Движок-1, M1): the same pipeline as the live check, but a whole file at once. */
object RecitationBench {
    fun hear(hearing: PhonemeHearing, pcm: FloatArray): BenchEntry {
        val parts = ArrayList<String>()
        var wallNanos = 0L
        var longest = 0.0
        val ranges = SilenceSplitter.split(pcm)
        val piece = Hearing.PieceSeconds * Hearing.SampleRate
        for (range in ranges) {
            val chunk = pcm.copyOfRange(range.first, range.last + 1)
            longest = maxOf(longest, chunk.size / Hearing.SampleRate.toDouble())
            var from = 0
            while (from < chunk.size) {
                val to = minOf(chunk.size, from + piece)
                val started = TimeSource.Monotonic.markNow()
                parts += hearing.hear(chunk.copyOfRange(from, to)).script
                wallNanos += started.elapsedNow().inWholeNanoseconds
                from = to
            }
        }
        return BenchEntry(parts, wallNanos / 1e9, ranges.size, longest, pcm.size / Hearing.SampleRate.toDouble())
    }

    /** The JSON of `hisn_heard.json` for [entries] by passage id (same keys: parts, wall, chunks, longest). */
    fun toJson(entries: Map<String, BenchEntry>): String {
        val out = StringBuilder("{\n")
        entries.entries.forEachIndexed { index, (id, entry) ->
            out.append(" ").append(quote(id)).append(": {\"parts\": [")
            out.append(entry.parts.joinToString(", ") { quote(it) })
            out.append("], \"wall\": ").append((entry.wallSeconds * 100).roundToLong() / 100.0)
            out.append(", \"chunks\": ").append(entry.chunks)
            out.append(", \"longest\": ").append((entry.longest * 10).roundToLong() / 10.0)
            out.append("}").append(if (index < entries.size - 1) ",\n" else "\n")
        }
        return out.append("}\n").toString()
    }

    private fun quote(text: String): String {
        val out = StringBuilder("\"")
        for (c in text) when {
            c == '"' -> out.append("\\\"")
            c == '\\' -> out.append("\\\\")
            c.code < 0x20 -> out.append("\\u").append(c.code.toString(16).padStart(4, '0'))
            else -> out.append(c) // Arabic signs stay as they are (json.dump(ensure_ascii=False) does the same)
        }
        return out.append('"').toString()
    }
}
