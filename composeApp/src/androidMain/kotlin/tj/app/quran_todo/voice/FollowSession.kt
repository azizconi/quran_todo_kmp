package tj.app.quran_todo.voice

import android.content.Context
import android.os.Build
import android.os.PowerManager
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit
import kotlin.time.TimeSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import tj.app.quran_todo.common.mushaf.AyahKey
import tj.app.quran_todo.common.voice.live.SessionFollower
import tj.app.quran_todo.common.voice.live.SessionState
import tj.app.quran_todo.ui.mushaf.FollowScope
import tj.app.quran_todo.ui.mushaf.followEnd
import tj.app.quran_todo.ui.mushaf.followLocatePlan

/**
 * «Текст виден» on Android (the twin of the iOS `ReadAlong`): the person reads aloud from an ayah and the highlight goes with the voice,
 * word by word, to the end of a [FollowScope] (it may go over the surahs and pages). It wraps [SessionFollower] on the shared
 * [MicCapture]. Free and unlimited; nothing is recorded to disk and nothing is sent anywhere. With `locate` it first listens and works
 * out where in the Quran the person reads; without, it starts exactly at the given ayah.
 */
class FollowSession(private val parent: CoroutineScope) {
    enum class Phase { Idle, Preparing, Listening, Interrupted, PermissionDenied, Failed, Done }

    data class State(
        val phase: Phase = Phase.Idle,
        /** The ayah being read and the word the voice is on (0-based, in the phonetic words of the ayah, [ayahWords] of them). */
        val surah: Int = 1,
        val ayah: Int = 1,
        val wordInAyah: Int = 0,
        val ayahWords: Int = 0,
        val ayahsDone: Int = 0,
        /** The app listens for where the person reads. */
        val locating: Boolean = false,
        /** The place was not heard in time: the session follows from the ayah it was started from. */
        val fellBack: Boolean = false,
        /** Six seconds without a new word (or without any speech while the place is searched): «читайте громче». */
        val quiet: Boolean = false,
    ) {
        val isOn: Boolean get() = phase != Phase.Idle && phase != Phase.Done
        val key: AyahKey get() = AyahKey(surah, ayah)
    }

    private val mutableState = MutableStateFlow(State())
    val state: StateFlow<State> get() = mutableState

    private val mutableLevel = MutableStateFlow(0f)

    /** 0..1 loudness of the last chunk: the "I hear you" pulse. */
    val level: StateFlow<Float> get() = mutableLevel

    private val executor = ThreadPoolExecutor(1, 1, 30, TimeUnit.SECONDS, LinkedBlockingQueue()) { task ->
        Thread(task, "follow-engine").also { it.isDaemon = true }
    }.apply { allowCoreThreadTimeOut(true) }
    private val engineThread = executor.asCoroutineDispatcher()
    private val mic = MicCapture()

    @Volatile
    private var generation = 0
    private var tickJob: Job? = null
    private var lastWords = 0
    private var lastProgress = TimeSource.Monotonic.markNow()

    /** How far the session goes (kept for the panel: the end of the passage). */
    var followScope: FollowScope = FollowScope.UntilStop
        private set

    fun start(hasMicPermission: Boolean, from: AyahKey, scope: FollowScope, locate: Boolean) {
        if (mutableState.value.phase == Phase.Preparing) return
        val mine = ++generation
        mic.stop()
        tickJob?.cancel()
        followScope = scope
        lastWords = 0
        mutableState.value = State(phase = Phase.Preparing, surah = from.surah, ayah = from.ayah)
        if (!hasMicPermission) {
            mutableState.update { it.copy(phase = Phase.PermissionDenied) }
            return
        }
        parent.launch {
            val loaded = try {
                VoiceEngineHost.shared.load()
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                if (mine == generation) mutableState.update { it.copy(phase = Phase.Failed) }
                return@launch
            }
            if (mine != generation) return@launch
            val end = followEnd(from, scope)
            val follower = SessionFollower(
                hearing = loaded.hearing, scripts = loaded.scripts, startSurah = from.surah, startAyah = from.ayah,
                endSurah = end?.first, locate = if (locate) followLocatePlan(from) else null, endAyah = end?.second,
            )
            val opened = mic.start(
                onSamples = { chunk ->
                    if (mine == generation) {
                        executor.execute { follower.push(chunk) }
                        mutableLevel.value = mic.level
                    }
                },
                onEvent = { event -> if (mine == generation) micChanged(event) },
            )
            if (!opened) {
                mutableState.update { it.copy(phase = Phase.Failed) }
                return@launch
            }
            lastProgress = TimeSource.Monotonic.markNow()
            mutableState.update { it.copy(phase = Phase.Listening, locating = locate) }
            tickJob = parent.launch { tickLoop(mine, follower, loaded) }
        }
    }

    fun stop() {
        generation++
        mic.stop()
        tickJob?.cancel()
        tickJob = null
        mutableLevel.value = 0f
        mutableState.value = State()
    }

    private fun micChanged(event: MicCapture.Event) {
        when (event) {
            MicCapture.Event.Interrupted -> {
                mutableLevel.value = 0f
                if (mutableState.value.phase == Phase.Listening) mutableState.update { it.copy(phase = Phase.Interrupted) }
            }
            // The capture goes on by itself when audio flows again (a call has ended): the follower goes on with it.
            MicCapture.Event.Resumed -> if (mutableState.value.phase == Phase.Interrupted) {
                lastProgress = TimeSource.Monotonic.markNow()
                mutableState.update { it.copy(phase = Phase.Listening) }
            }
            MicCapture.Event.Failed -> {
                mic.stop()
                tickJob?.cancel()
                mutableLevel.value = 0f
                mutableState.update { it.copy(phase = Phase.Failed) }
            }
        }
    }

    private suspend fun tickLoop(mine: Int, follower: SessionFollower, loaded: VoiceEngine) {
        var wait = TickNormal
        while (parent.isActive && mine == generation) {
            delay(wait)
            if (mine != generation) return
            val thermal = thermalStatus()
            if (thermal >= THERMAL_CRITICAL) {
                wait = TickNormal
                continue
            }
            val interval = if (thermal >= THERMAL_SEVERE) TickHot else TickNormal
            val started = TimeSource.Monotonic.markNow()
            val ticked = withContext(engineThread) { follower.tick() }
            if (mine != generation) return
            if (loaded.hasFailed) {
                mutableState.update { it.copy(phase = Phase.Failed) }
                mic.stop()
                return
            }
            if (handle(ticked)) {
                mic.stop()
                mutableLevel.value = 0f
                return
            }
            val spent = started.elapsedNow().inWholeMilliseconds
            wait = if (spent > interval) minOf(1_000L, spent / 2) else maxOf(TickMinGap, interval - spent)
        }
    }

    /** Takes what the follower says; true when the scope's last word was reached. */
    private fun handle(session: SessionState): Boolean {
        val now = mutableState.value
        if (now.phase != Phase.Listening) return false
        if (session.words > lastWords) {
            lastWords = session.words
            lastProgress = TimeSource.Monotonic.markNow()
        }
        // While it looks for the place and the voice is heard there is nothing to be quiet about; without any speech the clock runs on.
        if (session.locating && session.speechSeen) lastProgress = TimeSource.Monotonic.markNow()
        val quiet = lastProgress.elapsedNow().inWholeSeconds >= 6
        mutableState.value = now.copy(
            phase = if (session.finished) Phase.Done else Phase.Listening,
            surah = session.surah, ayah = session.ayah, wordInAyah = session.wordInAyah, ayahWords = session.ayahWords,
            ayahsDone = session.ayahsDone, locating = session.locating, fellBack = now.fellBack || session.fellBack, quiet = quiet,
        )
        return session.finished
    }

    private fun thermalStatus(): Int {
        if (Build.VERSION.SDK_INT < 29) return 0
        val power = VoiceEngineHost.shared.context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return 0
        return power.currentThermalStatus
    }

    private companion object {
        const val TickNormal = 500L
        const val TickHot = 1_500L
        const val TickMinGap = 150L
        const val THERMAL_SEVERE = 3
        const val THERMAL_CRITICAL = 4
    }
}
