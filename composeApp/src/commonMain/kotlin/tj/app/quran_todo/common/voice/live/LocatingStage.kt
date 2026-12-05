package tj.app.quran_todo.common.voice.live

import kotlin.math.sqrt
import tj.app.quran_todo.common.voice.SilenceSplitter

/**
 * The first stage of a [SessionFollower] with a [LocatePlan] (P4): keeps the audio, hears it the way [LiveFollower] does (pieces cut at
 * the pauses, each heard once; the open tail heard again, at most [MaxTailSeconds] long) and asks the [Locator] where the reciter is.
 * Nothing is heard before there is speech, so a quiet room costs nothing. [tick] says when the place is known (with the audio from the
 * piece it begins in, to be played into the follower), when the time is up, or that it is still searching. Blocking; called from the
 * background thread of the mic loop.
 */
internal class LocatingStage(
    private val hearing: PhonemeHearing,
    private val scripts: PhoneticScripts,
    private val plan: LocatePlan,
) {
    sealed interface Outcome {
        class Located(val found: Locator.Found, val audio: FloatArray) : Outcome
        class TimedOut(val audio: FloatArray) : Outcome
        object Searching : Outcome
    }

    private class Piece(val startSample: Int, val skeletonStart: Int)

    private var audio = FloatArray(Hearing.SampleRate * 30)
    private var size = 0
    private var finishedEnd = 0
    private val pieces = ArrayList<Piece>()
    private val finishedSkeleton = StringBuilder()
    private var checked = 0
    private var loudRun = 0
    private var speechStart = -1
    private var heardAt = 0
    /** The level of the room: follows the quietest frames down quickly and up slowly, so a loud voice does not become the "noise". */
    private var floor = -1.0

    /** True once speech was heard (the first stretch louder than the room). */
    val speechSeen: Boolean get() = speechStart >= 0
    private val locator: Locator by lazy { Locator(scripts.index) }

    fun push(samples: FloatArray, count: Int) {
        if (size + count > audio.size) audio = audio.copyOf(maxOf(audio.size * 2, size + count))
        samples.copyInto(audio, size, 0, count)
        size += count
    }

    fun tick(): Outcome {
        findSpeech()
        if (speechStart < 0) {
            // never any speech: give up after a long time, the old behaviour then waits for it
            return if (size > HardLimitSeconds * Hearing.SampleRate) Outcome.TimedOut(audio.copyOf(size)) else Outcome.Searching
        }
        val spoken = (size - speechStart) / Hearing.SampleRate.toDouble()
        if (size - heardAt < MinNewSamples && spoken < plan.timeoutSeconds) return Outcome.Searching
        heardAt = size
        var tail = audio.copyOfRange(finishedEnd, size)
        fun closePiece(piece: FloatArray) {
            pieces += Piece(finishedEnd, finishedSkeleton.length)
            finishedSkeleton.append(Skeleton.of(hearing.hear(piece).script))
            finishedEnd += piece.size
        }
        val cuts = SilenceSplitter.split(tail)
        for (range in cuts.dropLast(1)) closePiece(tail.copyOfRange(range.first, range.last + 1))
        tail = tail.copyOfRange(cuts.last().first, tail.size)
        val forced = MaxTailSeconds * Hearing.SampleRate
        while (tail.size > forced) {
            closePiece(tail.copyOfRange(0, forced))
            tail = tail.copyOfRange(forced, tail.size)
        }
        val tailStart = finishedEnd
        val tailSkeleton = if (tail.size >= Hearing.SampleRate / 2) Skeleton.of(hearing.hear(tail).script) else ""
        val query = finishedSkeleton.toString() + tailSkeleton
        val result = locator.locate(query, plan)
        if (result is Locator.Found) {
            // play in from the piece the located text begins in (the isti'adha before it is a piece of its own, mostly)
            var from = tailStart
            if (result.queryStart < finishedSkeleton.length || tailSkeleton.isEmpty()) {
                from = pieces.lastOrNull { it.skeletonStart <= result.queryStart }?.startSample ?: tailStart
            }
            return Outcome.Located(result, audio.copyOfRange(minOf(from, size), size))
        }
        if (spoken >= plan.timeoutSeconds) return Outcome.TimedOut(audio.copyOf(size))
        return Outcome.Searching
    }

    /** Marks where the first speech is: [LoudFrames] frames of 20 ms in a row louder than [Gate] (a click is not speech). */
    private fun findSpeech() {
        if (speechStart >= 0) return
        val frame = SilenceSplitter.FrameSize
        while (checked + frame <= size) {
            var sum = 0.0
            for (i in checked until checked + frame) sum += audio[i].toDouble() * audio[i]
            val rms = sqrt(sum / frame)
            // The gate is relative to the noise floor (a quiet phone mic with no gain control still passes, a noisy room does not trip it).
            floor = if (floor < 0 || rms < floor) (if (floor < 0) rms else floor * 0.7 + rms * 0.3) else floor + (rms - floor) * FloorRise
            val gate = maxOf(MinGate, floor * GateFactor)
            loudRun = if (rms > gate || rms > ClearVoice) loudRun + 1 else 0
            checked += frame
            if (loudRun >= LoudFrames) {
                speechStart = checked - loudRun * frame
                return
            }
        }
    }

    companion object {
        /** The loudness of a frame (RMS of samples in -1..1) below which it is never a voice, whatever the room: a quiet mic still passes. */
        const val MinGate = 0.0012

        /** A frame this loud is a voice whatever the noise floor says (someone who starts reading at once would otherwise set the floor). */
        const val ClearVoice = 0.03

        /** A voice is this many times louder than the noise floor of the room. */
        const val GateFactor = 2.6

        /** How fast the floor follows louder frames up (per frame of 20 ms). */
        const val FloorRise = 0.004

        /** ... for this many frames of 20 ms in a row. */
        const val LoudFrames = 5

        /** The open tail is finished by force when it is longer than this (shorter than the live check: the first answer is wanted soon). */
        const val MaxTailSeconds = 10

        /** The model is asked again when this much new audio has come (a second at 16 kHz). */
        const val MinNewSamples = Hearing.SampleRate * 3 / 4

        /** Without any speech at all, after this long the stage ends. */
        const val HardLimitSeconds = 45
    }
}
