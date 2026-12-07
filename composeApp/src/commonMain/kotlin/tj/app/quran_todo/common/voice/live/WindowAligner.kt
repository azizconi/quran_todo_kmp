package tj.app.quran_todo.common.voice.live

import tj.app.quran_todo.common.voice.ForcedAligner
import tj.app.quran_todo.common.voice.PhonemeClasses
import tj.app.quran_todo.common.voice.PhoneticCheck
import tj.app.quran_todo.common.voice.WordVerdict

/**
 * The forced alignment of a recitation as it grows ([LiveFollower]). Live, only a window of the passage is aligned: once the reciter is
 * [AnchorLag] words into it, the words before the last [AnchorKeep] are settled (their verdicts kept, their frames dropped) and the
 * window starts at the end of the last settled word, so a tick costs the same on the first page and on the tenth. Not thread-safe.
 *
 * The log-probabilities are passed in from frame `offset` on (row 0 is frame `offset`): a long recitation may drop the frames before
 * [droppable] (the settled words), so an hour of reading does not keep an hour of model output.
 */
class WindowAligner(private val words: List<String>, private val maxFinishCells: Long = MaxFinishCells, private val openEarly: Boolean = true) {
    private val labels = words.map { PhonemeClasses.labels(it) }
    private val aligner = ForcedAligner()

    /** The words before [anchorWord] are [settled]; the window's audio starts at frame [anchorFrame]. */
    private var anchorWord = 0
    private var anchorFrame = 0
    private val settled = ArrayList<WordVerdict>()

    /** The words settled so far (for tests and the debug screen). */
    val settledWords: Int get() = anchorWord

    /**
     * One tick: [steps] rows of [logProbs] are all the audio so far. The progress of the whole passage, the settled words in front;
     * moves the window on when the reciter is far enough into it. Null when the window is too big to align in a tick (a long silence):
     * the caller falls back to the greedy match.
     */
    fun progress(logProbs: FloatArray, steps: Int, offset: Int = 0): PhoneticCheck.Progress? {
        require(offset <= anchorFrame) { "frame $anchorFrame was dropped (offset $offset)" }
        val windowEnd = minOf(words.size, anchorWord + WindowWords)
        val window = labels.subList(anchorWord, windowEnd)
        val frames = steps - anchorFrame
        if (frames <= 0) return PhoneticCheck.Progress(anchorWord, settled.toList())
        if (frames.toLong() * states(window) > MaxAlignCells) return null
        // The window that ends the passage opens its last word without the closing pause sign, which the model does not write when
        // nothing follows (a passage's last word otherwise never opens, so the session never ends).
        val result = aligner.align(from(logProbs, anchorFrame - offset, steps - offset), frames, window, prefix = true, closeOnStop = windowEnd == words.size, openEarly = openEarly)
        val progress = PhoneticCheck.Progress(anchorWord + result.marks.size, settled + result.verdicts)
        if (result.marks.size > AnchorLag) {
            // Settle up to the last clearly read word (with an end on the path) at least AnchorKeep words back.
            var count = result.marks.size - AnchorKeep
            while (count > 0 && (result.ends[count - 1] < 0 || result.marks[count - 1] != ForcedAligner.Mark.Ok)) count--
            if (count > 0) {
                settled += result.verdicts.subList(0, count)
                anchorFrame += result.ends[count - 1] + 1
                anchorWord += count
            }
        }
        return progress
    }

    /**
     * The final judgement of the whole passage: aligned at once when it fits in [MaxFinishCells], otherwise the settled words keep
     * their live verdicts and the rest is aligned from the window's start. Blocking.
     */
    fun judge(logProbs: FloatArray, steps: Int, offset: Int = 0): PhoneticCheck.Judgement {
        if (offset == 0 && (anchorWord == 0 || steps.toLong() * states(labels) <= maxFinishCells)) {
            return aligner.align(logProbs, steps, labels).judgement()
        }
        require(offset <= anchorFrame) { "frame $anchorFrame was dropped (offset $offset)" }
        val start = minOf(anchorFrame, steps)
        val rest = aligner.align(from(logProbs, start - offset, steps - offset), steps - start, labels.subList(anchorWord, words.size))
        return PhoneticCheck.Judgement(
            settled + rest.verdicts,
            rest.extras.map { PhoneticCheck.Extra(it.gap + anchorWord, it.signs) },
        )
    }

    /**
     * The frames before this are no longer needed: the passage is too long to be judged at once with [steps] frames (it only gets
     * longer), so [judge] starts from the window and the settled words keep their live verdicts. 0 while the whole may still be judged.
     */
    fun droppable(steps: Int): Int = if (anchorWord > 0 && steps.toLong() * states(labels) > maxFinishCells) anchorFrame else 0

    /** Rows [row] until [rows] of [logProbs]. */
    private fun from(logProbs: FloatArray, row: Int, rows: Int): FloatArray =
        if (row == 0 && rows * PhonemeClasses.Count == logProbs.size) logProbs
        else logProbs.copyOfRange(row * PhonemeClasses.Count, rows * PhonemeClasses.Count)

    private fun states(words: List<IntArray>) = 2L * (words.size + 1) + 2L * words.sumOf { it.size }

    companion object {
        /** The words of the live window. */
        const val WindowWords = 60

        /** The window moves on once the reciter is this many words into it ... */
        const val AnchorLag = 40

        /** ... and keeps this many of the read words. */
        const val AnchorKeep = 10

        /**
         * Frames times states of the live window above which a tick gives up (a long silence in the window): about 3 minutes of 60
         * words, tens of milliseconds on a phone.
         */
        const val MaxAlignCells = 8_000_000L

        /** Above this the final judgement aligns from the live window's start, not the whole passage (a byte of memory a cell). */
        const val MaxFinishCells = 40_000_000L
    }
}
