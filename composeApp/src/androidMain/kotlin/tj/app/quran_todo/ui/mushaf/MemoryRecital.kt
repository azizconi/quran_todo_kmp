package tj.app.quran_todo.ui.mushaf

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import tj.app.quran_todo.common.mushaf.AyahKey
import tj.app.quran_todo.common.voice.live.LiveMark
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
        session.cancel()
        this.end = end
        extraTexts = texts
        val pass = MemoryPass.start(page, from, end, texts)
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

    /** The same passage again, from where it started. */
    fun again(micGranted: Boolean) {
        val pass = base ?: return
        val first = pass.items.firstOrNull()?.key ?: return
        start(pass.page, first, end, extraTexts, micGranted)
    }

    /** The ayah after the passage's last one (null at the end of the Quran). */
    val nextAfter: AyahKey?
        get() {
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
        base = null
        laidOut = null
        frozen = null
    }

    // DEBUG screenshots: a frozen picture of the mode (no listening, no microphone): [ratio] of the page's words are open, one wrong word.
    private var frozen by mutableStateOf<MemoryPass?>(null)

    // DEBUG screenshots
    fun startFrozen(page: Int, texts: Map<AyahKey, List<String>>, ratio: Float = 0.6f) {
        session.cancel()
        var next = 0
        val items = MemoryPass.ayahsOf(page, null).map { key ->
            val words = texts[key].orEmpty()
            MemoryItem(key, next, words.size, words).also { next += words.size }
        }
        val shown = (next * ratio).toInt()
        val marks = MutableList(next) { if (it < shown) LiveMark.Correct else LiveMark.Pending }
        // The wrong word: the second word of the last ayah that is already open (its line is the one the panel shows).
        items.lastOrNull { it.count >= 3 && it.start + it.count <= shown }?.let { marks[it.start + 1] = LiveMark.Replaced }
        val pass = MemoryPass(page, items, shown = shown, marks = marks, finished = false, following = true)
        base = pass
        frozen = pass
    }

    /** The state of the panel for the listening [state]. */
    fun stateOf(state: VoiceSession.State): State = when {
        base == null -> State.Idle
        frozen != null -> State.Listening // DEBUG screenshots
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
        frozen?.let { return it } // DEBUG screenshots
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
        )
    }
}
