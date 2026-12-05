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
    /** True while the session is still looking for where the reciter is ([LocatePlan]); [surah] and [ayah] are the place it was started from. */
    val locating: Boolean = false,
    /** True when the place was found by listening (not the one the session was started from). */
    val located: Boolean = false,
    /** While [locating]: false until the first speech was heard (the panel then says to read louder). Always true after it. */
    val speechSeen: Boolean = true,
    /** True when the locating phase ended without an answer: the session follows from the place it was started from. */
    val fellBack: Boolean = false,
    /** How many words the ayah being read has in the phonetic script ([wordInAyah] counts in these; the page may draw another number). */
    val ayahWords: Int = 0,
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
 *
 * With a [locate] plan (P4) the session first listens and works out *what* is being recited: it keeps the audio, hears it piece by piece,
 * and when the [Locator] has a clear answer the session starts at that ayah and word and the audio kept so far is played into it, so
 * nothing is lost. [startSurah]:[startAyah] is then the place to fall back to: after [LocatePlan.timeoutSeconds] of speech without an
 * answer the session follows from there, as it always did. [startWord] starts inside the first ayah.
 */
class SessionFollower(
    private val hearing: PhonemeHearing,
    private val scripts: PhoneticScripts,
    startSurah: Int,
    startAyah: Int,
    private val windowWords: Int = WindowWords,
    private val rollWords: Int = RollWords,
    private val endSurah: Int? = null,
    startWord: Int = 0,
    locate: LocatePlan? = null,
    /** With [endSurah]: the last ayah of that surah to follow (the page or the juz may end inside it); null = to the end of the surah. */
    private val endAyah: Int? = null,
) {
    /** The constructor of the previous shape, for Swift (it passes every argument). */
    constructor(
        hearing: PhonemeHearing,
        scripts: PhoneticScripts,
        startSurah: Int,
        startAyah: Int,
        windowWords: Int,
        rollWords: Int,
        endSurah: Int?,
        startWord: Int,
        locate: LocatePlan?,
    ) : this(hearing, scripts, startSurah, startAyah, windowWords, rollWords, endSurah, startWord, locate, null)

    /** The constructor without an end surah, for Swift (it passes every argument): the text goes on to the end of the Quran. */
    constructor(
        hearing: PhonemeHearing,
        scripts: PhoneticScripts,
        startSurah: Int,
        startAyah: Int,
        windowWords: Int,
        rollWords: Int,
    ) : this(hearing, scripts, startSurah, startAyah, windowWords, rollWords, null, 0, null, null)

    /** The words of the ayah before the first one heard are left out of the first slot. */
    private class Slot(val surah: Int, val ayah: Int, val firstWord: Int, val words: Int, val skipped: Int = 0)

    private val slots = ArrayList<Slot>()
    private val allWords = ArrayList<String>()
    private var nextSurah = startSurah
    private var nextAyah = startAyah
    private var skipFirst = startWord.coerceAtLeast(0)

    private var consumed = 0
    private var follower: LiveFollower?
    private var stage: LocatingStage? = locate?.let { LocatingStage(hearing, scripts, it) }
    private var located = false
    private var fellBack = false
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
        follower = if (stage == null) LiveFollower(hearing, window(0)) else null
        state = describe(LiveState())
    }

    fun push(samples: FloatArray) = push(samples, samples.size)

    fun push(samples: FloatArray, count: Int) {
        val locating = stage
        if (locating != null) locating.push(samples, count) else follower!!.push(samples, count)
    }

    /** True while the session listens for where the reciter is, before it follows. */
    val isLocating: Boolean get() = stage != null

    /** One run (about once a second, from a background thread). Slides the window when enough is finished. Blocking. */
    fun tick(): SessionState {
        val locating = stage
        if (locating != null) return locateTick(locating)
        val follower = this.follower!!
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

    /** One tick of the locating phase: when the place is known (or the time is up) the follower starts and the kept audio is played into it. */
    private fun locateTick(locating: LocatingStage): SessionState {
        when (val outcome = locating.tick()) {
            is LocatingStage.Outcome.Located -> {
                val found = outcome.found
                located = true
                restart(found.surah, found.ayah, found.word)
                begin(outcome.audio)
            }
            is LocatingStage.Outcome.TimedOut -> { fellBack = true; begin(outcome.audio) }
            LocatingStage.Outcome.Searching -> {}
        }
        state = describe(state.live)
        return state
    }

    private fun begin(replay: FloatArray) {
        stage = null
        val next = LiveFollower(hearing, window(0))
        next.push(replay)
        follower = next
    }

    /** Lists the words again from [surah]:[ayah], starting at [word] of the ayah. */
    private fun restart(surah: Int, ayah: Int, word: Int) {
        slots.clear()
        allWords.clear()
        nextSurah = surah
        nextAyah = ayah
        skipFirst = word
        consumed = 0
        rolls = 0
        reached = 0
        lastAyahFor = -1
        fill(windowWords)
    }

    private fun roll(finishedWords: Int): Boolean {
        val tail = follower!!.tailAudio()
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
            wordInAyah = (words - current.firstWord + current.skipped).coerceIn(0, maxOf(0, current.words + current.skipped - 1)),
            ayahsDone = done, lastDoneSurah = last?.surah, lastDoneAyah = last?.ayah, words = words, rolls = rolls,
            finished = endSurah != null && exhausted && words >= allWords.size,
            locating = stage != null,
            located = located,
            speechSeen = stage?.speechSeen ?: true,
            fellBack = fellBack,
            ayahWords = current.words + current.skipped,
        )
    }

    private fun window(from: Int): List<String> = allWords.subList(from, minOf(allWords.size, from + windowWords))

    /** Makes sure the words up to [count] are listed (the ayahs from the next one on, over the end of a surah into the next). */
    private fun fill(count: Int) {
        while (allWords.size < count && nextSurah <= lastSurah) {
            var words = scripts.ayah(nextSurah, nextAyah)
            if (words != null) {
                val skip = if (skipFirst < words.size) skipFirst else 0
                skipFirst = 0
                if (skip > 0) words = words.subList(skip, words.size)
                slots += Slot(nextSurah, nextAyah, allWords.size, words.size, skip)
                allWords += words
            }
            if (lastAyahFor != nextSurah) {
                lastAyahFor = nextSurah
                lastAyahOfSurah = scripts.ayahs(nextSurah).lastOrNull() ?: 0
            }
            if (endAyah != null && nextSurah == lastSurah && nextAyah >= endAyah) {
                // the last ayah of the scope: nothing after it is listed
                nextSurah = lastSurah + 1
                nextAyah = 1
            } else if (lastAyahOfSurah > 0 && nextAyah >= lastAyahOfSurah) {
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
