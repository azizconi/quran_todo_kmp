package tj.app.quran_todo.common.voice.live

/** Where a long recitation has come to: the place the reciter is at now and the ayahs that are fully behind them. */
class SessionState(
    val live: LiveState,
    /** The ayah the next word belongs to (the one being read now). */
    val surah: Int,
    val ayah: Int,
    /** Ayahs of the session fully reached, from the start. */
    val ayahsDone: Int,
    /** The last ayah fully reached, or null before the first one. */
    val lastDoneSurah: Int?,
    val lastDoneAyah: Int?,
    /** Words reached since the start of the session. */
    val words: Int,
    /** The window slid this many times (a long session is followed piece by piece, see [SessionFollower]). */
    val rolls: Int,
)

/**
 * "Taraweeh with me" (R3): follows a recitation that goes on for an hour, from a known place ([startSurah]:[startAyah]) on, over the
 * ayahs of the mushaf in order. A [LiveFollower] over the whole rest of the Quran would match more and more audio against more and more
 * text on every tick; instead it follows a window of [WindowWords] words, and when [RollWords] words are *finished* (heard in full, cut at
 * a pause) the window slides: a new follower starts from the next word with the audio that is not finished yet.
 *
 * It follows forward only: a reciter who jumps (another surah, a repeat) is not found again. What it says is the ayahs reached, not a
 * check of the words: nothing here marks a mistake.
 */
class SessionFollower(
    private val hearing: PhonemeHearing,
    private val scripts: PhoneticScripts,
    startSurah: Int,
    startAyah: Int,
    private val windowWords: Int = WindowWords,
    private val rollWords: Int = RollWords,
) {
    private class Slot(val surah: Int, val ayah: Int, val firstWord: Int, val words: Int)

    private val slots = ArrayList<Slot>()
    private val allWords = ArrayList<String>()
    private var nextSurah = startSurah
    private var nextAyah = startAyah

    private var consumed = 0
    private var follower: LiveFollower
    private var rolls = 0
    private var reached = 0
    private var lastAyahOfSurah = 0
    private var lastAyahFor = -1

    /** Latency of every tick of the session, for the evaluation and the debug screen. */
    val latency = LatencyStats()
    var state: SessionState
        private set

    init {
        fill(windowWords)
        follower = LiveFollower(hearing, window(0))
        state = describe(LiveState())
    }

    fun push(samples: FloatArray) = follower.push(samples)

    fun push(samples: FloatArray, count: Int) = follower.push(samples, count)

    /** One run (about once a second, from a background thread). Slides the window when enough is finished. Blocking. */
    fun tick(): SessionState {
        val live = follower.tick()
        latency.add(live.tickMillis)
        if (live.ticks > 0 && follower.finishedWordCount().let { it >= rollWords && roll(it) }) {
            // the new follower has not heard anything yet: what the person sees stays where it was
            state = describe(state.live, keepWords = true)
            return state
        }
        state = describe(live)
        return state
    }

    private fun roll(finishedWords: Int): Boolean {
        val tail = follower.tailAudio()
        consumed += finishedWords
        rolls++
        fill(consumed + windowWords)
        val next = LiveFollower(hearing, window(consumed))
        next.push(tail)
        follower = next
        return true
    }

    private fun describe(live: LiveState, keepWords: Boolean = false): SessionState {
        // Never goes back: after a roll the new follower has heard nothing yet.
        reached = maxOf(reached, if (keepWords) reached else consumed + live.shown)
        val words = reached
        // slot of the next word
        var index = 0
        while (index < slots.size && slots[index].firstWord + slots[index].words <= words) index++
        val done = index
        val current = slots.getOrNull(index) ?: slots.last()
        val last = slots.getOrNull(done - 1)
        return SessionState(
            live = live, surah = current.surah, ayah = current.ayah, ayahsDone = done,
            lastDoneSurah = last?.surah, lastDoneAyah = last?.ayah, words = words, rolls = rolls,
        )
    }

    private fun window(from: Int): List<String> = allWords.subList(from, minOf(allWords.size, from + windowWords))

    /** Makes sure the words up to [count] are listed (the ayahs from the next one on, over the end of a surah into the next). */
    private fun fill(count: Int) {
        while (allWords.size < count && nextSurah <= 114) {
            val words = scripts.ayah(nextSurah, nextAyah)
            if (words != null) {
                slots += Slot(nextSurah, nextAyah, allWords.size, words.size)
                allWords += words
            }
            if (lastAyahFor != nextSurah) {
                lastAyahFor = nextSurah
                lastAyahOfSurah = scripts.ayahs(nextSurah).lastOrNull() ?: 0
            }
            if (lastAyahOfSurah > 0 && nextAyah >= lastAyahOfSurah) {
                nextSurah++
                nextAyah = 1
            } else {
                nextAyah++
            }
        }
    }

    companion object {
        /** Words in the window the follower matches against. */
        const val WindowWords = 160

        /** Finished words after which the window slides (the window keeps at least 100 words ahead of the reciter). */
        const val RollWords = 40
    }
}
