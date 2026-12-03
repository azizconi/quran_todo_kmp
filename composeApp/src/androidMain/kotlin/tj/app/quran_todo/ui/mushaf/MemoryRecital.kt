package tj.app.quran_todo.ui.mushaf

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import tj.app.quran_todo.common.mushaf.AyahKey
import tj.app.quran_todo.common.voice.live.LiveMark
import tj.app.quran_todo.ui.hifz.CheckSaved
import tj.app.quran_todo.common.mushaf.MushafPages
import tj.app.quran_todo.ui.home.QuranMeta
import tj.app.quran_todo.voice.VoiceSession

/**
 * «По памяти» on the pages of Android: the ayahs of the passage are hidden, the person reads them aloud from memory, every word opens
 * as it is heard and the ayah opens with its last word; wrong words are red and the panel names them. One listening ([VoiceSession])
 * covers the ayahs from the chosen one to the end of the page, the surah or the juz ([MemoryEnd]), over all the pages between; at the
 * end the whole passage is judged once more. What the page shows
 * is [MemoryPass] (shared, tested); this class only joins it to the listening. Android is free: no gate. Nothing is recorded and
 * nothing is sent anywhere.
 */
@Stable
class MemoryRecital(scope: CoroutineScope) {
    enum class State { Idle, Preparing, Listening, Interrupted, MicDenied, Failed, Checking, Done }

    val session = VoiceSession(scope)

    /** The ayahs of the passage (their words once the model is loaded); null when the mode is off. */
    var base by mutableStateOf<MemoryPass?>(null)
        private set

    val isOn: Boolean get() = base != null

    /** How the passage ends (kept for «Ещё раз» and «Дальше»). */
    var end by mutableStateOf(MemoryEnd.Page)
        private set

    /** Arabic words of ayahs loaded after the start (page by page), to name mistakes. */
    private var extraTexts by mutableStateOf<Map<AyahKey, List<String>>>(emptyMap())

    /** Starts on [page] from [from] (the first ayah of the page when null) to [end]; [texts] are the Arabic words known so far. */
    fun start(page: Int, from: AyahKey?, end: MemoryEnd, texts: Map<AyahKey, List<String>>, micGranted: Boolean) {
        this.end = end
        resumeAfter = null
        isRepeat = false
        fixedRange = null
        begin(MemoryPass.start(page, from, end, texts), texts, micGranted)
    }

    /** Starts on exactly the ayahs [from]..[last] (a passage of the lesson); «Ещё раз» repeats that range. */
    fun startRange(from: AyahKey, last: AyahKey, texts: Map<AyahKey, List<String>>, micGranted: Boolean) {
        end = MemoryEnd.Page
        resumeAfter = null
        isRepeat = false
        fixedRange = from to last
        begin(MemoryPass.range(from, last, texts), texts, micGranted)
    }

    /** The range of [startRange] while it is the session's passage. */
    private var fixedRange: Pair<AyahKey, AyahKey>? = null

    private var sessionNo = 0
    private var savedNo = -1

    /** What the result of this session was written as (null until written, or when nothing was judged). */
    var savedAs by mutableStateOf<CheckSaved?>(null)
        private set

    /** Writes the session's result into the progress, once per session (a new session saves on its own). */
    fun saveOnce(pass: MemoryPass?, viewModel: MushafViewModel) {
        if (pass == null || frozen != null || savedNo == sessionNo) return
        savedNo = sessionNo
        val no = sessionNo
        viewModel.saveMemory(pass) { saved -> if (no == sessionNo) savedAs = saved }
    }

    /** Starts the listening over [pass] (the hints are cleared). */
    private fun begin(pass: MemoryPass, texts: Map<AyahKey, List<String>>, micGranted: Boolean) {
        session.cancel()
        sessionNo++
        savedAs = null
        extraTexts = texts
        hinted = emptySet()
        frozen = null
        base = pass
        session.stopsWhenDone = true
        session.start(hasMicPermission = micGranted) { engine ->
            val (laid, words) = pass.withWords { engine.scripts.ayah(it.surah, it.ayah) }
            // The words are known: the panel and the page follow them from now on.
            laidOut = laid
            words
        }
    }

    /** Adds the Arabic words of more ayahs (a page that has loaded since the start). */
    fun addTexts(texts: Map<AyahKey, List<String>>) {
        if (texts.isEmpty() || base == null) return
        extraTexts = extraTexts + texts
    }

    /** The passage with its words laid out, set when the engine is loaded (a snapshot write, safe from another thread). */
    private var laidOut by mutableStateOf<MemoryPass?>(null)

    /** The words «Подсказка» opened in this session (indices in the passage); they show on the page at once. */
    var hinted by mutableStateOf<Set<Int>>(emptySet())
        private set

    /** Set while the passage is the hard ayahs of the one before: «Дальше» goes on after that one, not after these. */
    private var resumeAfter: AyahKey? = null

    /** True while the passage is the hard ayahs of an earlier session, not a stretch of the mushaf. */
    private var isRepeat by mutableStateOf(false)

    /** «Подсказка»: opens the word the listening waits for (or the one after the last hint); does nothing when there is none. */
    fun hint(state: VoiceSession.State) {
        val next = view(state)?.nextHint ?: return
        hinted = hinted + next
    }

    /** The same passage again, from where it started. */
    fun again(micGranted: Boolean) {
        val pass = base ?: return
        val first = pass.items.firstOrNull()?.key ?: return
        val fixed = fixedRange
        if (isRepeat) {
            begin(MemoryPass.of(pass.items.map { it.key }, extraTexts), extraTexts, micGranted)
        } else if (fixed != null) {
            startRange(fixed.first, fixed.second, extraTexts, micGranted)
        } else {
            start(pass.page, first, end, extraTexts, micGranted)
        }
    }

    /** «Повторить трудные»: a new session over the ayahs of the finished one that had a mistake or a hint (only those are hidden). */
    fun repeatHard(state: VoiceSession.State, micGranted: Boolean) {
        val done = view(state) ?: return
        val keys = done.hardAyahs
        if (keys.isEmpty()) return
        val after = nextAfter
        begin(MemoryPass.of(keys, extraTexts), extraTexts, micGranted)
        resumeAfter = after
        isRepeat = true
    }

    /** The ayah after the passage's last one (null at the end of the Quran). */
    val nextAfter: AyahKey?
        get() {
            if (isRepeat) return resumeAfter
            val last = base?.items?.lastOrNull()?.key ?: return null
            return when {
                last.ayah < QuranMeta.ayahCount(last.surah) -> AyahKey(last.surah, last.ayah + 1)
                last.surah < 114 -> AyahKey(last.surah + 1, 1)
                else -> null
            }
        }

    /** A new session of the same kind from the ayah after the passage (does nothing at the end of the Quran). */
    fun continueOn(micGranted: Boolean) {
        val next = nextAfter ?: return
        start(MushafPages.pageOf(next.surah, next.ayah), next, end, extraTexts, micGranted)
    }

    /** Ends the mode (the page opens again). */
    fun stop() {
        session.cancel()
        sessionNo++
        savedAs = null
        fixedRange = null
        base = null
        laidOut = null
        frozen = null
        hinted = emptySet()
        isRepeat = false
        resumeAfter = null
    }

    // DEBUG screenshots: a frozen picture of the mode (no listening, no microphone): [ratio] of the page's words are open, one wrong word.
    private var frozen by mutableStateOf<MemoryPass?>(null)
    private var frozenDone = false

    // DEBUG screenshots: [done] shows the end of the passage (every word open, two ayahs with a wrong word, one hint).
    fun startFrozen(page: Int, texts: Map<AyahKey, List<String>>, ratio: Float = 0.6f, done: Boolean = false) {
        session.cancel()
        frozenDone = done
        var next = 0
        val items = MemoryPass.ayahsOf(page, null).map { key ->
            val words = texts[key].orEmpty()
            MemoryItem(key, next, words.size, words).also { next += words.size }
        }
        val shown = (next * ratio).toInt()
        val marks = MutableList(next) { if (it < shown) LiveMark.Correct else LiveMark.Pending }
        // The wrong word: the second word of the last ayah that is already open (its line is the one the panel shows).
        items.lastOrNull { it.count >= 3 && it.start + it.count <= shown }?.let { marks[it.start + 1] = LiveMark.Replaced }
        if (done) {
            val long = items.filter { it.count >= 3 }
            long.getOrNull(0)?.let { marks[it.start + 1] = LiveMark.Replaced }
            long.getOrNull(1)?.let { marks[it.start + 2] = LiveMark.Missed }
            hinted = setOf(long.getOrNull(2)?.let { it.start + 1 } ?: 0)
            for (i in marks.indices) if (marks[i] == LiveMark.Pending) marks[i] = LiveMark.Correct
        }
        val pass = MemoryPass(page, items, shown = if (done) next else shown, marks = marks, finished = done, following = !done)
        base = pass
        frozen = pass
    }

    /** The state of the panel for the listening [state]. */
    fun stateOf(state: VoiceSession.State): State = when {
        base == null -> State.Idle
        frozen != null -> if (frozenDone) State.Done else State.Listening // DEBUG screenshots
        else -> when (state.phase) {
            VoiceSession.Phase.Idle, VoiceSession.Phase.Preparing -> State.Preparing
            VoiceSession.Phase.Listening -> State.Listening
            VoiceSession.Phase.Interrupted -> State.Interrupted
            VoiceSession.Phase.PermissionDenied -> State.MicDenied
            VoiceSession.Phase.Failed -> State.Failed
            VoiceSession.Phase.Finishing -> State.Checking
            VoiceSession.Phase.Finished -> State.Done
        }
    }

    /** What the page and the panel show now: the passage with the words reached and their marks. */
    fun view(state: VoiceSession.State): MemoryPass? {
        frozen?.let { return it.copy(hinted = hinted) } // DEBUG screenshots
        val pass = base ?: return null
        val laid = (laidOut?.takeIf { it.page == pass.page && it.items.map { i -> i.key } == pass.items.map { i -> i.key } } ?: pass)
            .withTexts(extraTexts)
        val phase = state.phase
        return laid.copy(
            shown = state.shown,
            marks = state.marks,
            finished = phase == VoiceSession.Phase.Finished,
            following = phase == VoiceSession.Phase.Idle || phase == VoiceSession.Phase.Preparing ||
                phase == VoiceSession.Phase.Listening || phase == VoiceSession.Phase.Interrupted,
            hinted = hinted,
        )
    }
}
