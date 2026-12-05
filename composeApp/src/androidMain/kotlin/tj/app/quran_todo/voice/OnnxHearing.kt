package tj.app.quran_todo.voice

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import tj.app.quran_todo.common.voice.LogMel
import tj.app.quran_todo.common.voice.PhonemeClasses
import tj.app.quran_todo.common.voice.live.ProbHearing

/**
 * The phoneme model (Hisnlabs/tajweed-v2, int8 ONNX, CTC) on ONNX Runtime CPU. Gives the log-probabilities ([logProbs], for the
 * forced alignment) and the greedy script made from them ([hear]). The session is made at once, so a broken file throws
 * from the constructor and the caller can delete it.
 *
 * Two threads at most: the model runs again every second and a half, and more threads only heat the phone. A run that throws is
 * answered with an empty script (the listening goes on); after two in a row [failed] turns true and the session ends in Failed.
 */
class OnnxHearing(modelFile: File) : ProbHearing, AutoCloseable {
    private val environment = OrtEnvironment.getEnvironment()
    private val session: OrtSession = environment.createSession(
        modelFile.absolutePath,
        OrtSession.SessionOptions().apply { setIntraOpNumThreads(Threads) },
    )

    @Volatile
    private var failures = 0

    /** True after two failed runs in a row. */
    val failed: Boolean get() = failures >= 2

    override fun hear(mel: FloatArray, frames: Int): String =
        logProbs(mel, frames).let { PhonemeClasses.greedy(it, it.size / PhonemeClasses.Count) }

    @Synchronized
    override fun logProbs(mel: FloatArray, frames: Int): FloatArray {
        if (frames <= 0) return FloatArray(0)
        return try {
            run(mel, frames).also { failures = 0 }
        } catch (e: Exception) {
            failures += 1
            FloatArray(0)
        }
    }

    private fun run(mel: FloatArray, frames: Int): FloatArray {
        val direct = ByteBuffer.allocateDirect(LogMel.Mels * frames * 4).order(ByteOrder.nativeOrder()).asFloatBuffer()
        direct.put(mel, 0, LogMel.Mels * frames).rewind()
        OnnxTensor.createTensor(environment, direct, longArrayOf(1, LogMel.Mels.toLong(), frames.toLong())).use { melTensor ->
            OnnxTensor.createTensor(environment, longArrayOf(0L)).use { riwaya ->
                session.run(mapOf("mel" to melTensor, "riwaya" to riwaya)).use { result ->
                    val logprobs = result.get("logprobs").get() as OnnxTensor
                    val steps = logprobs.info.shape[1].toInt()
                    val classes = logprobs.info.shape[2].toInt()
                    check(classes == PhonemeClasses.Count) { "the model gives $classes classes" }
                    return FloatArray(steps * classes).also { logprobs.floatBuffer.get(it) }
                }
            }
        }
    }

    @Synchronized
    override fun close() {
        session.close()
    }

    companion object {
        /** Four threads on a phone that has them (the tail is short now: the model run is the part that scales). */
        val Threads = minOf(4, Runtime.getRuntime().availableProcessors()).coerceAtLeast(1)
    }
}
