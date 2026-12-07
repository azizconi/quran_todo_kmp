package tj.app.quran_todo.common.voice.live

import kotlin.math.ceil
import kotlin.time.TimeSource
import tj.app.quran_todo.common.voice.PhonemeClasses
import tj.app.quran_todo.common.voice.live.PhonemeHearing.Companion.RowSamples
import tj.app.quran_todo.common.voice.PhoneticCheck
import tj.app.quran_todo.common.voice.SilenceSplitter
import tj.app.quran_todo.common.voice.WordVerdict

/**
 * What the live check shows: the number of words the reciter has [shown] so far and their [verdicts], the [heard] script, and the
 * milliseconds of the last tick (the mel, the model and the matching apart, [tickMillis] in all).
 */
class LiveState(
    val shown: Int = 0,
    val verdicts: List<WordVerdict> = emptyList(),
    /** What to show about the shown words ([LiveMatcher]): the verdicts, but a mistake only once it is confirmed. */
    val marks: List<LiveMark> = emptyList(),
    val heard: String = "",
    val melMillis: Long = 0,
    val modelMillis: Long = 0,
    val followMillis: Long = 0,
    val tickMillis: Long = 0,
    val ticks: Int = 0,
    val audioSeconds: Double = 0.0,
)

/** The final verdict of a recording: the [judgement] of the whole passage, the [heard] script and the milliseconds it took. */
class FinalState(
    val judgement: PhoneticCheck.Judgement,
    /** The verdicts of [judgement] as marks, one to one with the words of the passage. */
    val marks: List<LiveMark>,
    val heard: String,
    val melMillis: Long,
    val modelMillis: Long,
    val judgeMillis: Long,
    val audioSeconds: Double,
)

/** Median and 95th percentile of a series of milliseconds (nearest rank). */
class LatencyStats {
    private val values = ArrayList<Long>()
    val count: Int get() = values.size
    fun add(millis: Long) {
        values += millis
    }

    fun median(): Long = percentile(50)
    fun p95(): Long = percentile(95)
    fun max(): Long = values.maxOrNull() ?: 0L
    fun percentile(p: Int): Long {
        if (values.isEmpty()) return 0
        val sorted = values.sorted()
        val rank = ceil(p / 100.0 * sorted.size).toInt().coerceIn(1, sorted.size)
        return sorted[rank - 1]
    }
}

/**
 * The live check of a recitation (task F7 prototype, ported to shared code): the audio is pushed in with [push]; the caller calls
 * [tick] about once a second from a background thread (a tick never overlaps another one: that is the caller's job), and the audio
 * recorded so far is heard by the phoneme model and matched with the beginning of the passage ([PhoneticCheck.follow]).
 *
 * The audio is kept as *finished pieces* (cut at a pause, heard once, the script cached) and an *open tail* after the last of them
 * that is heard again on every tick. A tail longer than [MaxTailSeconds] is finished by force. The number of shown words never goes
 * down. [finish] hears the rest once more and judges the whole passage.
 *
 * When the hearing gives the model's log-probabilities ([ProbHearing], the real model), the words are judged by forced alignment
 * ([WindowAligner], VOICE_ACCURACY_PLAN step 2); otherwise (test fakes) by the greedy script ([PhoneticCheck]).
 */
class LiveFollower(private val hearing: PhonemeHearing, private val words: List<String>) {
    private var audio = FloatArray(Hearing.SampleRate * 60)
    private var size = 0
    /** Samples dropped from the front of [audio] (finished pieces are heard once; their audio is not kept). */
    private var droppedSamples = 0L
    private val finished = ArrayList<String>()
    private var finishedEnd = 0

    /** The model's log-probabilities of the finished pieces: [probRows] rows from frame [probOffset] on; null once a piece had none. */
    private var probs: FloatArray? = FloatArray(0)
    private var probRows = 0
    private var probOffset = 0
    private val aligner = WindowAligner(words)
    private var lastTickSize = 0

    /** True when the last finished piece was cut by force (in the middle of a sound): the audio after it is heard with some audio before it. */
    private var contextWanted = false
    private val matcher = LiveMatcher(words)

    /** Per-tick latency, for the debug screen and the gate G1. */
    val latency = LatencyStats()
    var state = LiveState()
        private set

    val sampleCount: Long get() = droppedSamples + size

    fun push(samples: FloatArray) = push(samples, samples.size)

    fun push(samples: FloatArray, count: Int) {
        if (size + count > audio.size) audio = audio.copyOf(maxOf(audio.size * 2, size + count))
        samples.copyInto(audio, size, 0, count)
        size += count
    }

    /** One run: finishes the pieces before the last pause, hears the open tail, matches. Blocking. Returns the new state. */
    fun tick(): LiveState {
        if (size - finishedEnd < MinTailSamples) return state
        // Less than 0.4 s of new audio since the last run is not worth the model (heat: the open tail is heard again each run).
        if (size - lastTickSize < MinNewSamples) return state
        lastTickSize = size
        val started = TimeSource.Monotonic.markNow()
        var melMillis = 0L
        var modelMillis = 0L
        val base = finishedEnd
        fun closePiece(from: Int, to: Int, lookTo: Int, forced: Boolean) {
            val heard = hearRange(from, to, lookTo)
            melMillis += heard.melMillis
            modelMillis += heard.modelMillis
            finishedEnd = to
            finished += heard.script
            appendProbs(heard.logProbs)
            contextWanted = forced
        }
        val pieces = SilenceSplitter.split(audio.copyOfRange(base, size))
        for (piece in pieces.dropLast(1)) closePiece(base + piece.first, base + piece.last + 1, base + piece.last + 1, false)
        val forcedLen = MaxTailSeconds * Hearing.SampleRate
        while (size - finishedEnd > forcedLen) {
            // Cut at the quietest moment near the end of the piece (not in the middle of a word): nothing is heard twice as a word.
            // The cut is a whole number of model rows, and the piece is heard with some audio after it (see hearRange).
            val cut = maxOf(RowSamples, quietestCut(audio.copyOfRange(finishedEnd, size), forcedLen) / RowSamples * RowSamples)
            closePiece(finishedEnd, finishedEnd + cut, minOf(size, finishedEnd + cut + LookaheadSamples), true)
        }
        compactAudio()
        var script = finished.joinToString("")
        var tailProbs: FloatArray? = FloatArray(0)
        if (size - finishedEnd >= MinTailSamples) {
            val heard = hearRange(finishedEnd, size, size)
            melMillis += heard.melMillis
            modelMillis += heard.modelMillis
            script += heard.script
            tailProbs = heard.logProbs
        }
        script = PhoneticCheck.collapse(script)
        val followStarted = TimeSource.Monotonic.markNow()
        // The shown words only grow: a later, shorter reading does not hide what was shown (the matcher keeps that).
        val probs = probsWith(tailProbs)
        val steps = probOffset + (probs?.size ?: 0) / PhonemeClasses.Count
        val window = if (probs != null) aligner.progress(probs, steps, probOffset) else null
        if (window != null) dropProbsBefore(aligner.droppable(steps))
        if (window != null) {
            matcher.update(window)
        } else {
            matcher.update(script)
        }
        val followMillis = followStarted.elapsedNow().inWholeMilliseconds
        val tickMillis = started.elapsedNow().inWholeMilliseconds
        latency.add(tickMillis)
        val before = state
        state = LiveState(
            shown = matcher.shown,
            verdicts = matcher.verdicts,
            marks = matcher.marks,
            heard = script,
            melMillis = melMillis,
            modelMillis = modelMillis,
            followMillis = followMillis,
            tickMillis = tickMillis,
            ticks = before.ticks + 1,
            audioSeconds = sampleCount / Hearing.SampleRate.toDouble(),
        )
        return state
    }


    /**
     * Hears the audio from [from] to [to] (indexes of [audio]). A piece cut in the middle of a long sound (a forced cut: the
     * 6-count madd of «الضالين» lasts 3 s) is not heard on its own: a model that starts inside a sound writes a sign that is not there
     * (a "qa" before the sound goes on), and the word is then marked wrong. So when the audio before [from] is a forced cut the piece
     * is heard with [ContextSamples] of the audio before it, and a piece that ends at a forced cut with the audio up to [lookTo]
     * after it; the rows of that audio are dropped again (rows are 20 ms, [PhonemeHearing.RowSamples]), so every frame is kept once.
     */
    private fun hearRange(from: Int, to: Int, lookTo: Int): Heard {
        val whole = hearing.givesProbs
        val context = if (whole && contextWanted && from == finishedEnd) minOf(ContextSamples, from) / RowSamples * RowSamples else 0
        val look = if (whole && lookTo > to) lookTo - to else 0
        if ((context == 0 && look == 0) || context + (to - from) + look > MaxContextedSamples) return hearing.hear(audio.copyOfRange(from, to))
        val heard = hearing.hear(audio.copyOfRange(from - context, to + look))
        val probs = heard.logProbs ?: return heard
        val pad = PhonemeHearing.Pad / RowSamples
        val endRow = minOf(heard.steps, if (look > 0) pad + (context + (to - from)) / RowSamples else heard.steps)
        val startRow = minOf(endRow, if (context > 0) pad + context / RowSamples else 0)
        val kept = probs.copyOfRange(startRow * PhonemeClasses.Count, endRow * PhonemeClasses.Count)
        return Heard(PhonemeClasses.greedy(kept, endRow - startRow), heard.melMillis, heard.modelMillis, kept)
    }

    /**
     * For a long session (the rolling [SessionFollower]): how many words of the passage the audio that is already *finished* (heard in
     * full, cut at pauses) covers, matched with no guard (nothing can still change in it). Blocking.
     */
    fun finishedWordCount(): Int {
        if (finished.isEmpty()) return 0
        val script = PhoneticCheck.collapse(finished.joinToString(""))
        return PhoneticCheck.follow(words, script, PhoneticCheck.Options.Tuned, guard = 0).shown
    }

    /** The sample (at most [limit]) in the last [CutSearchSeconds] before [limit] where the audio is the quietest. */
    private fun quietestCut(audio: FloatArray, limit: Int): Int {
        val window = Hearing.SampleRate / 20
        val from = maxOf(window, limit - CutSearchSeconds * Hearing.SampleRate)
        var best = limit
        var bestEnergy = Double.MAX_VALUE
        var start = from
        while (start + window <= limit) {
            var energy = 0.0
            for (i in start until start + window) energy += audio[i].toDouble() * audio[i]
            if (energy <= bestEnergy) {
                bestEnergy = energy
                best = start + window / 2
            }
            start += window / 2
        }
        return best
    }

    /** The log-probabilities kept (from frame [probOffset]) and then [tail]; null when the hearing does not give them. */
    private fun probsWith(tail: FloatArray?): FloatArray? {
        val kept = probs ?: return null
        if (tail == null) return null
        val out = FloatArray(probRows * PhonemeClasses.Count + tail.size)
        kept.copyInto(out, 0, 0, probRows * PhonemeClasses.Count)
        tail.copyInto(out, probRows * PhonemeClasses.Count)
        return out
    }

    private fun appendProbs(part: FloatArray?) {
        val kept = probs ?: return
        if (part == null) {
            probs = null
            return
        }
        val used = probRows * PhonemeClasses.Count
        val grown = if (used + part.size > kept.size) kept.copyOf(maxOf(kept.size * 2, used + part.size)) else kept
        part.copyInto(grown, used)
        probs = grown
        probRows += part.size / PhonemeClasses.Count
    }

    /** Forgets the log-probabilities of the frames before [frame] (the window aligner no longer needs them). */
    private fun dropProbsBefore(frame: Int) {
        val kept = probs ?: return
        val rows = frame - probOffset
        if (rows < DropRows || rows > probRows) return
        kept.copyInto(kept, 0, rows * PhonemeClasses.Count, probRows * PhonemeClasses.Count)
        probRows -= rows
        probOffset = frame
    }

    /** Drops the audio of the finished pieces (heard once, never again) when there is a lot of it; the last [ContextSamples] stay, see [hearRange]. */
    private fun compactAudio() {
        if (finishedEnd < KeepSamples) return
        val drop = finishedEnd - ContextSamples
        audio.copyInto(audio, 0, drop, size)
        size -= drop
        lastTickSize = maxOf(0, lastTickSize - drop)
        droppedSamples += drop
        finishedEnd = ContextSamples
    }

    /** The audio after the finished pieces (the open tail), for the follower that takes over in a long session. */
    fun tailAudio(): FloatArray = audio.copyOfRange(minOf(finishedEnd, size), size)

    /** Hears what is not finished (cut at its pauses) and judges the whole passage. Blocking. */
    fun finish(): FinalState {
        var script = finished.joinToString("")
        var melMillis = 0L
        var modelMillis = 0L
        val restProbs = ArrayList<FloatArray?>()
        val rest = audio.copyOfRange(minOf(finishedEnd, size), size)
        if (rest.isNotEmpty()) {
            val restFrom = minOf(finishedEnd, size)
            for (range in SilenceSplitter.split(rest)) {
                val heard = hearRange(restFrom + range.first, restFrom + range.last + 1, restFrom + range.last + 1)
                script += heard.script
                melMillis += heard.melMillis
                modelMillis += heard.modelMillis
                restProbs += heard.logProbs
            }
        }
        val collapsed = PhoneticCheck.collapse(script)
        val judgeStarted = TimeSource.Monotonic.markNow()
        val probs = if (restProbs.any { it == null }) null else probsWith(PhonemeHearing.join(restProbs.filterNotNull()))
        val judgement = if (probs != null) {
            aligner.judge(probs, probOffset + probs.size / PhonemeClasses.Count, probOffset)
        } else {
            PhoneticCheck.judge(words, collapsed, PhoneticCheck.Options.Tuned)
        }
        return FinalState(
            judgement = judgement,
            marks = matcher.finalMarks(judgement),
            heard = collapsed,
            melMillis = melMillis,
            modelMillis = modelMillis,
            judgeMillis = judgeStarted.elapsedNow().inWholeMilliseconds,
            audioSeconds = sampleCount / Hearing.SampleRate.toDouble(),
        )
    }

    companion object {
        /**
         * An open tail longer than this is finished by force. Short on purpose: the open tail is heard again on every tick, so its
         * length is the cost of a tick (a 25 s tail kept the phone at full load). The cut is made at the quietest moment of the last
         * [CutSearchSeconds], so no audio is heard twice and no word is split when there is a breath to cut at.
         */
        const val MaxTailSeconds = 4

        /** Audio heard before a piece that starts at a forced cut, and after a piece that ends at one (see [hearRange]). */
        const val ContextSamples = Hearing.SampleRate
        const val LookaheadSamples = Hearing.SampleRate / 2

        /** Longer than this (with its context) a piece is heard alone: the model takes 30 s at most, one run. */
        const val MaxContextedSamples = Hearing.SampleRate * 20
        const val CutSearchSeconds = 1

        /**
         * A run needs at least 0.2 s of audio that was not heard yet (was 0.4 s: with a 0.5 s tick a word waited for the next run for
         * 0.25 s on average, the main part of the delay measured on the simulator; the voice check now ticks every 0.25 s).
         */
        const val MinNewSamples = Hearing.SampleRate / 5

        /** Less than half a second of new audio is not worth a run. */
        const val MinTailSamples = Hearing.SampleRate / 2

        /** Finished audio beyond this is dropped from the buffer (a long reading does not keep all its audio). */
        const val KeepSamples = Hearing.SampleRate * 30

        /** Log-probabilities are dropped in steps of at least this many frames (about 20 s), not on every tick. */
        const val DropRows = 1000
    }
}
