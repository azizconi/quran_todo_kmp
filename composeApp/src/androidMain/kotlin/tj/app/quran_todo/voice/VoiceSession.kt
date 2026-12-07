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
import tj.app.quran_todo.common.voice.live.FinalState
import tj.app.quran_todo.common.voice.live.LiveFollower
import tj.app.quran_todo.common.voice.live.LiveMark
import tj.app.quran_todo.common.voice.live.LiveState

/**
 * One listening of the microphone against a passage (the engine of the lesson's "Recite aloud" and of the reader's follow mode):
 * follows the words live ([LiveFollower]) and, when it stops, judges the whole passage. Nothing is recorded to disk and nothing is
 * sent anywhere. Same behaviour as the iOS `VoiceSession`.
 *
 * The follower is not thread safe, so every push, tick and finish runs on one engine thread, in order: the final judgement comes
 * after the last pushed chunk. A generation counter makes a cancelled or restarted session ignore what a late coroutine brings back.
 */
class VoiceSession(private val scope: CoroutineScope) {
    enum class Phase { Idle, Preparing, Listening, Finishing, Finished, PermissionDenied, Interrupted, Failed }

    data class State(
        val phase: Phase = Phase.Idle,
        /** Words the reciter has reached, never going down. */
        val shown: Int = 0,
        /** What to show about each word reached. */
        val marks: List<LiveMark> = emptyList(),
        /** The words of the passage (phonetic script), one to one with the words of the text. */
        val words: List<String> = emptyList(),
        val result: FinalState? = null,
    )

    private val mutableState = MutableStateFlow(State())
    val state: StateFlow<State> get() = mutableState

    private val mutableLevel = MutableStateFlow(0f)

    /** 0..1 loudness of the last chunk: the "I hear you" pulse. 0 when not listening. */
    val level: StateFlow<Float> get() = mutableLevel

    private val mutableHeat = MutableStateFlow(false)

    /** True while the listening is paused because the phone is too hot (the phase is Interrupted then); it goes on by itself. */
    val pausedByHeat: StateFlow<Boolean> get() = mutableHeat

    /** Stops by itself about two ticks after the last word of the passage was reached (the lesson checks one ayah and ends there). */
    @Volatile
    var stopsWhenDone: Boolean = false

    private val executor = ThreadPoolExecutor(1, 1, 30, TimeUnit.SECONDS, LinkedBlockingQueue()) { task ->
        Thread(task, "voice-engine").also { it.isDaemon = true }
    }.apply { allowCoreThreadTimeOut(true) }
    private val engineThread = executor.asCoroutineDispatcher()
    private val mic = MicCapture()

    @Volatile
    private var generation = 0
    private var follower: LiveFollower? = null
    private var engine: VoiceEngine? = null
    private var tickJob: Job? = null
    private var endTicks = 0

    private val isBusy: Boolean
        get() = mutableState.value.phase.let { it == Phase.Preparing || it == Phase.Listening || it == Phase.Finishing }

    /**
     * Starts listening for the words [words] gives (called with the loaded engine, so it can look the passage up in the scripts).
     * The UI asks for the permission before; [hasMicPermission] false ends in PermissionDenied. The model is downloaded first when it is
     * not on the phone (Preparing; see [VoiceEngineHost.downloadProgress]).
     */
    fun start(hasMicPermission: Boolean, words: (VoiceEngine) -> List<String>) {
        if (isBusy) return
        val mine = ++generation
        reset()
        endTicks = 0
        if (!hasMicPermission) {
            setPhase(Phase.PermissionDenied)
            return
        }
        setPhase(Phase.Preparing)
        scope.launch {
            val loaded = try {
                VoiceEngineHost.shared.load()
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                if (mine == generation) setPhase(Phase.Failed)
                return@launch
            }
            if (mine != generation) return@launch
            val wanted = try {
                words(loaded)
            } catch (e: Exception) {
                emptyList()
            }
            if (wanted.isEmpty()) {
                setPhase(Phase.Failed)
                return@launch
            }
            val live = LiveFollower(loaded.hearing, wanted)
            follower = live
            engine = loaded
            mutableState.update { it.copy(words = wanted) }
            val opened = mic.start(
                onSamples = { chunk ->
                    if (mine == generation) {
                        executor.execute { live.push(chunk) }
                        mutableLevel.value = mic.level
                    }
                },
                onEvent = { event -> if (mine == generation) micChanged(event) },
            )
            if (!opened) {
                setPhase(Phase.Failed)
                return@launch
            }
            setPhase(Phase.Listening)
            tickJob = scope.launch { tickLoop(mine, live, loaded) }
        }
    }

    /** Stops the microphone and judges the whole passage; `state.result` and the marks are the final ones when the phase is Finished. */
    fun stop() {
        val phase = mutableState.value.phase
        if (phase != Phase.Listening && phase != Phase.Interrupted) return
        val live = follower ?: return
        mic.stop()
        tickJob?.cancel()
        tickJob = null
        mutableLevel.value = 0f
        mutableHeat.value = false
        setPhase(Phase.Finishing)
        val mine = generation
        scope.launch {
            val final = try {
                withContext(engineThread) { live.finish() }
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                if (mine == generation) setPhase(Phase.Failed)
                return@launch
            }
            if (mine != generation) return@launch
            mutableState.update { it.copy(phase = Phase.Finished, result = final, marks = final.marks, shown = it.words.size) }
        }
    }

    /** Drops the listening without a verdict. */
    fun cancel() {
        generation++
        mic.stop()
        tickJob?.cancel()
        tickJob = null
        mutableLevel.value = 0f
        mutableHeat.value = false
        reset()
        setPhase(Phase.Idle)
    }

    private fun reset() {
        follower = null
        engine = null
        mutableState.value = State(phase = mutableState.value.phase)
    }

    private fun setPhase(phase: Phase) = mutableState.update { it.copy(phase = phase) }

    private fun micChanged(event: MicCapture.Event) {
        when (event) {
            MicCapture.Event.Interrupted -> {
                mutableLevel.value = 0f
                if (mutableState.value.phase == Phase.Listening) setPhase(Phase.Interrupted)
            }
            MicCapture.Event.Resumed ->
                if (mutableState.value.phase == Phase.Interrupted && !mutableHeat.value) setPhase(Phase.Listening)
            MicCapture.Event.Failed -> fail()
        }
    }

    private fun fail() {
        val phase = mutableState.value.phase
        if (phase != Phase.Listening && phase != Phase.Interrupted) return
        mic.stop()
        tickJob?.cancel()
        mutableLevel.value = 0f
        setPhase(Phase.Failed)
    }

    private suspend fun tickLoop(mine: Int, live: LiveFollower, loaded: VoiceEngine) {
        var wait = TickNormal
        while (scope.isActive && mine == generation) {
            delay(wait)
            if (mine != generation) return
            val thermal = thermalStatus()
            if (thermal >= THERMAL_CRITICAL) {
                // Too hot: the microphone goes on, the model rests until the phone has cooled down.
                if (!mutableHeat.value) {
                    mutableHeat.value = true
                    if (mutableState.value.phase == Phase.Listening) setPhase(Phase.Interrupted)
                }
                wait = TickNormal
                continue
            }
            if (mutableHeat.value) {
                mutableHeat.value = false
                if (mutableState.value.phase == Phase.Interrupted) setPhase(Phase.Listening)
            }
            val interval = if (thermal >= THERMAL_SEVERE) TickHot else TickNormal
            val started = TimeSource.Monotonic.markNow()
            val ticked = withContext(engineThread) { live.tick() }
            if (mine != generation) return
            if (loaded.hasFailed) {
                fail()
                return
            }
            handle(ticked)
            // Back-off: a tick that took longer than the interval is followed by a rest of half its time (at most a second), so a slow
            // phone is not kept at full load; a quick one by the rest of the interval (at least TickMinGap).
            val spent = started.elapsedNow().inWholeMilliseconds
            wait = if (spent > interval) minOf(1_000L, spent / 2) else maxOf(TickMinGap, interval - spent)
            android.util.Log.d("VoiceTick", "tick ${ticked.tickMillis} ms (mel ${ticked.melMillis}, model ${ticked.modelMillis}, follow ${ticked.followMillis}), audio ${ticked.audioSeconds} s, wait $wait")
            if (finishedByItself()) return
        }
    }

    private fun handle(live: LiveState) {
        if (mutableState.value.phase != Phase.Listening) return
        mutableState.update { it.copy(shown = live.shown, marks = live.marks) }
    }

    private fun finishedByItself(): Boolean {
        val now = mutableState.value
        if (stopsWhenDone && now.words.isNotEmpty() && now.shown >= now.words.size) {
            endTicks += 1
            if (endTicks >= 2) {
                stop()
                return true
            }
        } else {
            endTicks = 0
        }
        return false
    }

    private fun thermalStatus(): Int {
        if (Build.VERSION.SDK_INT < 29) return 0
        val power = VoiceEngineHost.shared.context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return 0
        return power.currentThermalStatus
    }

    private companion object {
        // 250 ms, not 500: the voice check opens a word at the next run after it is said, so the run period is most of the delay.
        const val TickNormal = 250L
        const val TickHot = 1_500L
        const val TickMinGap = 150L

        // PowerManager.THERMAL_STATUS_SEVERE and _CRITICAL (API 29), as numbers so that the class loads on older phones too.
        const val THERMAL_SEVERE = 3
        const val THERMAL_CRITICAL = 4
    }
}
