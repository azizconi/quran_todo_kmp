package tj.app.quran_todo.common.voice.live

import kotlin.time.TimeSource
import tj.app.quran_todo.common.voice.LogMel
import tj.app.quran_todo.common.voice.PhonemeClasses
import tj.app.quran_todo.common.voice.PhoneticCheck

/**
 * The phoneme model behind a platform (ONNX Runtime on iOS): a finished log-mel in, the signs the model wrote down out.
 * `mel` is [LogMel.Mels] rows of `frames` values (row-major), `frames` is even and at most [MaxFrames]. The signs come as the model
 * writes them (greedy CTC decoding, blanks and repeats removed), not collapsed. Blocking; called off the main thread.
 */
interface Hearing {
    fun hear(mel: FloatArray, frames: Int): String

    companion object {
        /** The model takes 30 s at most (3000 mel frames). */
        const val MaxFrames = 3000

        /** Longer audio is cut into pieces of 28 s before the model. */
        const val PieceSeconds = 28
        const val SampleRate = 16_000
    }
}

/**
 * A [Hearing] that also gives the model's log-probabilities (the real model on both platforms; test fakes give only the script). The
 * check by forced alignment ([tj.app.quran_todo.common.voice.ForcedAligner]) needs them.
 */
interface ProbHearing : Hearing {
    /**
     * The log-probabilities of the model for a finished log-mel ([Hearing.hear] takes the same input): one row of
     * [PhonemeClasses.Count] values per output step, row-major. Empty when the run failed. Blocking.
     */
    fun logProbs(mel: FloatArray, frames: Int): FloatArray
}

/**
 * What the model heard in a piece of audio: the [script] (collapsed), how long the mel and the model took, and the [logProbs]
 * ([steps] rows of [PhonemeClasses.Count]) when the hearing gives them ([ProbHearing]), else null.
 */
class Heard(val script: String, val melMillis: Long, val modelMillis: Long, val logProbs: FloatArray? = null) {
    val steps: Int get() = (logProbs?.size ?: 0) / PhonemeClasses.Count
}

/** The model with the transform in front of it: pads the audio, makes the log-mel, trims the frames and asks the [Hearing]. */
class PhonemeHearing(private val hearing: Hearing, private val mel: LogMel) {
    /** True when [hear] gives the log-probabilities ([Heard.logProbs]): the rows of the output then line up with the audio (see [RowSamples]). */
    val givesProbs: Boolean get() = hearing is ProbHearing

    /** Hears [pcm] (16 kHz mono floats). Audio longer than 28 s is cut into pieces first. Blocking. */
    fun hear(pcm: FloatArray): Heard {
        val piece = Hearing.PieceSeconds * Hearing.SampleRate
        var script = ""
        var melNanos = 0L
        var modelNanos = 0L
        val probs = if (hearing is ProbHearing) ArrayList<FloatArray>() else null
        var from = 0
        do {
            val to = minOf(pcm.size, from + piece)
            val padded = FloatArray(to - from + 2 * Pad)
            pcm.copyInto(padded, Pad, from, to)
            val started = TimeSource.Monotonic.markNow()
            val all = mel.compute(padded)
            val total = mel.frameCount(padded.size)
            // An even number of frames, 3000 at the most: what the model was trained on.
            val frames = minOf(total / 2 * 2, Hearing.MaxFrames)
            val trimmed = if (frames == total) all else FloatArray(LogMel.Mels * frames).also {
                for (row in 0 until LogMel.Mels) all.copyInto(it, row * frames, row * total, row * total + frames)
            }
            melNanos += started.elapsedNow().inWholeNanoseconds
            val modelStarted = TimeSource.Monotonic.markNow()
            val heard = when {
                frames <= 0 -> ""
                hearing is ProbHearing -> hearing.logProbs(trimmed, frames).let {
                    probs!! += it
                    PhonemeClasses.greedy(it, it.size / PhonemeClasses.Count)
                }
                else -> hearing.hear(trimmed, frames)
            }
            modelNanos += modelStarted.elapsedNow().inWholeNanoseconds
            script = PhoneticCheck.collapse(script + heard)
            from = to
        } while (from < pcm.size)
        return Heard(script, melNanos / 1_000_000, modelNanos / 1_000_000, probs?.let { join(it) })
    }

    companion object {
        /** 0.4 s of zeros at both ends of the audio, as the model was trained. */
        const val Pad = 6400

        /** Samples of audio an output row of the model stands for (20 ms): row `r` of a piece is the audio at sample `r * RowSamples - Pad`. */
        const val RowSamples = 320

        /** The arrays one after another. */
        fun join(parts: List<FloatArray>): FloatArray {
            val out = FloatArray(parts.sumOf { it.size })
            var at = 0
            for (part in parts) {
                part.copyInto(out, at)
                at += part.size
            }
            return out
        }
    }
}
