package tj.app.quran_todo.voice

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.AudioRecordingConfiguration
import android.media.MediaRecorder
import android.os.Build
import java.util.concurrent.Executor
import kotlin.math.abs
import tj.app.quran_todo.common.voice.live.Hearing

/**
 * The microphone of the voice features: 16 kHz mono, read on its own thread, handed on as float chunks. Nothing is written to disk and
 * nothing is sent anywhere: the samples go to [onSamples] and are dropped.
 *
 * Another app can take the microphone (a call, a recorder): the system then silences this client (API 29+) or the reads fail. That is
 * reported as [Event.Interrupted]; the capture keeps trying and reports [Event.Resumed] when audio flows again. Silenced blocks are not
 * passed on, so the follower does not hear a gap of zeros. [Event.Failed] means the microphone cannot be opened at all.
 */
class MicCapture {
    enum class Event { Interrupted, Resumed, Failed }

    private var onSamples: (FloatArray) -> Unit = {}
    private var onEvent: (Event) -> Unit = {}

    @Volatile
    private var running = false
    private var thread: Thread? = null

    @Volatile
    private var silenced = false

    /** The loudness of the last chunk, 0..1 (peak times three, so quiet recitation still moves the meter). */
    @Volatile
    var level: Float = 0f
        private set

    /** Opens the microphone and starts reading. False when it cannot be opened (no event is sent then). */
    fun start(onSamples: (FloatArray) -> Unit, onEvent: (Event) -> Unit): Boolean {
        stop()
        this.onSamples = onSamples
        this.onEvent = onEvent
        val first = open() ?: return false
        running = true
        silenced = false
        thread = Thread({ loop(first) }, "mic-capture").also { it.start() }
        return true
    }

    fun stop() {
        running = false
        thread?.join(2_000)
        thread = null
        level = 0f
    }

    @SuppressLint("MissingPermission")
    private fun open(): AudioRecord? {
        val minimum = AudioRecord.getMinBufferSize(Hearing.SampleRate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
        if (minimum <= 0) return null
        // The recognition source skips the voice-call processing (echo cancelling, strong gain) that hurts the phonemes; not every
        // phone has it, then the plain microphone is used.
        for (source in intArrayOf(MediaRecorder.AudioSource.VOICE_RECOGNITION, MediaRecorder.AudioSource.MIC)) {
            val audio = try {
                AudioRecord(source, Hearing.SampleRate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, minimum * 4)
            } catch (e: Exception) {
                continue
            }
            if (audio.state != AudioRecord.STATE_INITIALIZED) {
                audio.release()
                continue
            }
            try {
                audio.startRecording()
            } catch (e: IllegalStateException) {
                audio.release()
                continue
            }
            if (audio.recordingState != AudioRecord.RECORDSTATE_RECORDING) {
                audio.release()
                continue
            }
            return audio
        }
        return null
    }

    private fun loop(first: AudioRecord) {
        var record: AudioRecord? = first
        var interrupted = false
        var zeroSamples = 0
        var callback: android.media.AudioManager.AudioRecordingCallback? = null
        fun watch(audio: AudioRecord) {
            if (Build.VERSION.SDK_INT < 29) return
            val watcher = object : android.media.AudioManager.AudioRecordingCallback() {
                override fun onRecordingConfigChanged(configs: MutableList<AudioRecordingConfiguration>) {
                    val mine = configs.firstOrNull { it.clientAudioSessionId == audio.audioSessionId } ?: return
                    silenced = mine.isClientSilenced
                }
            }
            callback = watcher
            audio.registerAudioRecordingCallback(DirectExecutor, watcher)
        }
        fun release(audio: AudioRecord) {
            if (Build.VERSION.SDK_INT >= 29) callback?.let { runCatching { audio.unregisterAudioRecordingCallback(it) } }
            callback = null
            runCatching { audio.stop() }
            audio.release()
        }
        record?.let { watch(it) }
        val block = ShortArray(Hearing.SampleRate / 10)
        while (running) {
            val audio = record
            if (audio == null) {
                // Lost the microphone: look again every second.
                Thread.sleep(1_000)
                if (!running) break
                record = open()?.also { watch(it) }
                continue
            }
            val read = audio.read(block, 0, block.size)
            if (read < 0) {
                release(audio)
                record = null
                if (!interrupted) {
                    interrupted = true
                    level = 0f
                    onEvent(Event.Interrupted)
                }
                continue
            }
            if (read == 0) continue
            // Before API 29 there is no flag: a long run of exact zeros is what a silenced client reads.
            var peak = 0
            var zeros = true
            for (i in 0 until read) {
                val value = abs(block[i].toInt())
                if (value != 0) zeros = false
                if (value > peak) peak = value
            }
            zeroSamples = if (zeros) zeroSamples + read else 0
            val taken = silenced || (Build.VERSION.SDK_INT < 29 && zeroSamples > Hearing.SampleRate * 3)
            if (taken) {
                if (!interrupted) {
                    interrupted = true
                    level = 0f
                    onEvent(Event.Interrupted)
                }
                continue
            }
            if (interrupted) {
                interrupted = false
                onEvent(Event.Resumed)
            }
            level = (peak / 32768f * 3f).coerceIn(0f, 1f)
            onSamples(FloatArray(read) { block[it] / 32768f })
        }
        record?.let { release(it) }
    }

    private object DirectExecutor : Executor {
        override fun execute(command: Runnable) = command.run()
    }
}
