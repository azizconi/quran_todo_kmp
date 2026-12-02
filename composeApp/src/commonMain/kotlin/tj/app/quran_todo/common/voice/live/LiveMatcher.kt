package tj.app.quran_todo.common.voice.live

import tj.app.quran_todo.common.voice.PhoneticCheck
import tj.app.quran_todo.common.voice.WordVerdict

/**
 * What the live check shows about a word of the passage that the reciter has reached (M2): [Correct], [Pending] (it does not match
 * yet, but the model may still be writing it down: nothing is shown), or [Missed] / [Replaced] once that has held for
 * [LiveMatcher.ConfirmTicks] ticks and the reciter has gone on past the word (or the passage ended).
 */
enum class LiveMark { Correct, Pending, Missed, Replaced }

/**
 * The matching of the live check without the audio (M2): takes the heard script of every tick and says how far the reciter has come
 * and what to show about each word. Split from [LiveFollower] so that it can be tuned on recorded traces (`TraceReplayTest`).
 *
 * Why a word is not marked at once: the model writes the end of what it hears again on every tick, so the last words of a tick often
 * differ from the next tick's (a word that is still being said, the fading end of a piece heard twice). A mistake is shown only when
 * the same verdict stood for [ConfirmTicks] ticks in a row and a later word is already there, which is what a real mistake looks like.
 * A word the model got right once stays shown as right unless the match turns against it for as many ticks (then it is Pending again).
 */
class LiveMatcher(
    private val words: List<String>,
    private val options: PhoneticCheck.Options = PhoneticCheck.Options.Tuned,
    private val confirmTicks: Int = ConfirmTicks,
) {
    /** Words the reciter has reached; never goes down. */
    var shown = 0
        private set

    /** The raw verdicts of the words shown (the last tick that moved forward). */
    var verdicts: List<WordVerdict> = emptyList()
        private set

    /** What to show about the words shown. */
    var marks: List<LiveMark> = emptyList()
        private set

    private var streak = IntArray(words.size)

    /** One tick: the whole [heard] script (collapsed) so far. */
    fun update(heard: String) = update(PhoneticCheck.follow(words, heard, options))

    /** One tick, the progress found another way (the forced alignment of [LiveFollower]). */
    fun update(progress: PhoneticCheck.Progress) {
        if (progress.shown < shown) return
        shown = progress.shown
        verdicts = progress.verdicts
        val next = ArrayList<LiveMark>(shown)
        for (index in 0 until shown) {
            val verdict = verdicts[index]
            if (verdict == WordVerdict.Correct) {
                streak[index] = 0
                next += LiveMark.Correct
                continue
            }
            streak[index]++
            // The last word shown may still be growing: it needs one more tick than the words before it.
            val needed = if (index == shown - 1 && shown < words.size) confirmTicks + 1 else confirmTicks
            val behind = index < shown - 1
            val confirmed = streak[index] >= needed && (behind || shown == words.size)
            next += when {
                !confirmed -> LiveMark.Pending
                verdict == WordVerdict.Missed -> LiveMark.Missed
                else -> LiveMark.Replaced
            }
        }
        marks = next
    }

    /** The marks as the end of the recording judges them: no waiting, and the words the reciter never reached are missed. */
    fun finalMarks(judgement: PhoneticCheck.Judgement): List<LiveMark> = judgement.verdicts.map {
        when (it) {
            WordVerdict.Correct -> LiveMark.Correct
            WordVerdict.Missed -> LiveMark.Missed
            WordVerdict.Replaced -> LiveMark.Replaced
        }
    }

    companion object {
        /** Ticks (about a second each) a mistake has to hold. */
        const val ConfirmTicks = 2
    }
}
