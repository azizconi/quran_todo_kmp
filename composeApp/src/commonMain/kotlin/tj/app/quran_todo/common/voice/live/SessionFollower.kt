package tj.app.quran_todo.common.voice.live

/** Where a long recitation has come to: the place the reciter is at now and the ayahs that are fully behind them. */
class SessionState(
    val live: LiveState,
    /** The ayah the next word belongs to (the one being read now). */
    val surah: Int,
    val ayah: Int,
    /** The 0-based index of the word being read inside [ayah] (the first word not yet heard; the last word of the ayah when all are heard). */
    val wordInAyah: Int,
    /** Ayahs of the session fully reached, from the start. */
    val ayahsDone: Int,
    /** The last ayah fully reached, or null before the first one. */
    val lastDoneSurah: Int?,
    val lastDoneAyah: Int?,
    /** Words reached since the start of the session. */
    val words: Int,
    /** The window slid this many times (a long session is followed piece by piece, see [SessionFollower]). */
    val rolls: Int,
    /** True when the session has an end surah ([SessionFollower]'s `endSurah`) and its last word has been reached. */
    val finished: Boolean = false,
)

/**
 * "Taraweeh with me" (R3): follows a recitation that goes on for an hour, from a known place ([startSurah]:[startAyah]) on, over the
 * ayahs of the mushaf in order. A [LiveFollower] over the whole rest of the Quran would match more and more audio against more and more
 * text on every tick; instead it follows a window of [WindowWords] words, and when [RollWords] words are *finished* (heard in full, cut at
 * a pause) the window slides: a new follower starts from the next word with the audio that is not finished yet.
 *
 * It follows forward only: a reciter who jumps (another surah, a repeat) is not found again. What it says is the ayahs reached, not a
 * check of the words: nothing here marks a mistake.
 *
 * With [endSurah] set the text stops at the end of that surah (it does not go on into the next one): "Follow my reading" of a surah.
 * The state then says `finished` when the last word of the surah is reached.
 */
class SessionFollower(
    private val hearing: PhonemeHearing,
    private val scripts: PhoneticScripts,
    startSurah: Int,
    startAyah: Int,
    private val windowWords: Int = WindowWords,
    private val rollWords: Int = RollWords,
    private val endSurah: Int? = null,
) {
    /** The constructor without an end surah, for Swift (it passes every argument): the text goes on to the end of the Quran. */
    constructor(
        hearing: PhonemeHearing,
        scripts: PhoneticScripts,
        startSurah: Int,
        startAyah: Int,
        windowWords: Int,
        rollWords: Int,
    ) : this(hearing, scripts, startSurah, startAyah, windowWords, rollWords, null)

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
    private val lastSurah = (endSurah ?: 114).coerceAtMost(114)

    /** Every word of the session is listed (only possible with an [endSurah], or at the end of the Quran). */
    private val exhausted: Boolean get() = nextSurah > lastSurah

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
        if (live.ticks > 0 && follower.finishedWordCount().let { it >= rollWords && !(exhausted && consumed + it >= allWords.size) && roll(it) }) {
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
            live = live, surah = current.surah, ayah = current.ayah,
            wordInAyah = (words - current.firstWord).coerceIn(0, maxOf(0, current.words - 1)),
            ayahsDone = done, lastDoneSurah = last?.surah, lastDoneAyah = last?.ayah, words = words, rolls = rolls,
            finished = endSurah != null && exhausted && words >= allWords.size,
        )
    }

    private fun window(from: Int): List<String> = allWords.subList(from, minOf(allWords.size, from + windowWords))

    /** Makes sure the words up to [count] are listed (the ayahs from the next one on, over the end of a surah into the next). */
    private fun fill(count: Int) {
        while (allWords.size < count && nextSurah <= lastSurah) {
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
