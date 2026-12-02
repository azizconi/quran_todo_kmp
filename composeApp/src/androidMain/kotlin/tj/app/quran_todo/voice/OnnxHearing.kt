package tj.app.quran_todo.voice

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import tj.app.quran_todo.common.voice.LogMel
import tj.app.quran_todo.common.voice.live.Hearing

/**
 * The phoneme model (Hisnlabs/tajweed-v2, int8 ONNX, CTC) on ONNX Runtime CPU. The session is made at once, so a broken file throws
 * from the constructor and the caller can delete it.
 *
 * Two threads at most: the model runs again every second and a half, and more threads only heat the phone. A run that throws is
 * answered with an empty script (the listening goes on); after two in a row [failed] turns true and the session ends in Failed.
 */
class OnnxHearing(modelFile: File) : Hearing, AutoCloseable {
    private val environment = OrtEnvironment.getEnvironment()
    private val session: OrtSession = environment.createSession(
        modelFile.absolutePath,
        OrtSession.SessionOptions().apply { setIntraOpNumThreads(Threads) },
    )

    @Volatile
    private var failures = 0

    /** True after two failed runs in a row. */
    val failed: Boolean get() = failures >= 2

    @Synchronized
    override fun hear(mel: FloatArray, frames: Int): String {
        if (frames <= 0) return ""
        return try {
            run(mel, frames).also { failures = 0 }
        } catch (e: Exception) {
            failures += 1
            ""
        }
    }

    private fun run(mel: FloatArray, frames: Int): String {
        val direct = ByteBuffer.allocateDirect(LogMel.Mels * frames * 4).order(ByteOrder.nativeOrder()).asFloatBuffer()
        direct.put(mel, 0, LogMel.Mels * frames).rewind()
        OnnxTensor.createTensor(environment, direct, longArrayOf(1, LogMel.Mels.toLong(), frames.toLong())).use { melTensor ->
            OnnxTensor.createTensor(environment, longArrayOf(0L)).use { riwaya ->
                session.run(mapOf("mel" to melTensor, "riwaya" to riwaya)).use { result ->
                    val logprobs = result.get("logprobs").get() as OnnxTensor
                    val steps = logprobs.info.shape[1].toInt()
                    val classes = logprobs.info.shape[2].toInt()
                    return CtcDecoder.greedy(logprobs.floatBuffer, steps, classes)
                }
            }
        }
    }

    @Synchronized
    override fun close() {
        session.close()
    }

    companion object {
        const val Threads = 2
    }
}
