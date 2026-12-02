package tj.app.quran_todo.voice

import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

/**
 * The model file on the phone: `files/voice/tajweed-v2-int8.onnx` (23 MB, downloaded once). The download resumes from a `.part` file
 * with an HTTP Range request, so a lost connection does not start over. The SHA-256 is checked at the end; a file with another hash is
 * deleted and the call throws.
 */
class VoiceModel(filesDir: File, private val url: String = MODEL_URL, private val sha256: String = MODEL_SHA256) {
    val file = File(File(filesDir, "voice"), MODEL_FILE)
    private val part = File(file.parentFile, "$MODEL_FILE.part")

    fun isOnPhone(): Boolean = file.isFile && file.length() > 0

    /** Deletes the model (an unloadable file): the next [ensure] downloads a good one. */
    fun delete() {
        file.delete()
        part.delete()
    }

    /** Makes sure the model file is there; [onProgress] gets 0..1 while downloading. Blocking: call it off the main thread. */
    fun ensure(onProgress: (Float) -> Unit) {
        if (isOnPhone()) return
        file.parentFile?.mkdirs()
        for (attempt in 1..Attempts) {
            try {
                download(onProgress)
                return
            } catch (e: HashMismatch) {
                throw e
            } catch (e: IOException) {
                // The .part file stays: the next attempt resumes from it.
                if (attempt == Attempts) throw e
                Thread.sleep(1_000L * attempt)
            }
        }
    }

    private fun download(onProgress: (Float) -> Unit) {
        val have = if (part.isFile) part.length() else 0L
        val connection = URL(url).openConnection() as HttpURLConnection
        connection.instanceFollowRedirects = true
        connection.connectTimeout = 20_000
        connection.readTimeout = 30_000
        if (have > 0) connection.setRequestProperty("Range", "bytes=$have-")
        try {
            val code = connection.responseCode
            val plan = ResumePlan.of(code, have, connection.contentLengthLong)
            if (plan == null) {
                // A range that starts at the end of a complete file is refused with 416: the file may be whole, check its hash.
                if (code != 416) throw IOException("HTTP $code")
            } else {
                val start = if (plan.restart) 0L else have
                connection.inputStream.use { input ->
                    FileOutputStream(part, !plan.restart).use { output -> copy(input, output, start, plan.total, onProgress) }
                }
            }
        } finally {
            connection.disconnect()
        }
        val actual = sha256Of(part)
        if (actual != sha256) {
            part.delete()
            throw HashMismatch(actual)
        }
        file.delete()
        if (!part.renameTo(file)) throw IOException("cannot move the model into place")
        onProgress(1f)
    }

    private fun copy(input: InputStream, output: OutputStream, start: Long, total: Long, onProgress: (Float) -> Unit) {
        val block = ByteArray(64 * 1024)
        var done = start
        while (true) {
            val read = input.read(block)
            if (read < 0) break
            output.write(block, 0, read)
            done += read
            if (total > 0) onProgress((done.toFloat() / total).coerceIn(0f, 1f))
        }
    }

    class HashMismatch(actual: String) : IOException("SHA-256 mismatch: $actual")

    /**
     * What to do with the answer to a (possibly ranged) request: [restart] drops the bytes already on disk (the server ignored the
     * Range and sent the whole file), [total] is the size of the whole file or -1.
     */
    class ResumePlan(val restart: Boolean, val total: Long) {
        companion object {
            /** [have] bytes are on disk, [length] is the Content-Length of the answer. Null: nothing to read from this answer. */
            fun of(code: Int, have: Long, length: Long): ResumePlan? = when (code) {
                206 -> ResumePlan(restart = false, total = if (length >= 0) have + length else -1)
                200 -> ResumePlan(restart = true, total = length)
                else -> null
            }
        }
    }

    companion object {
        const val MODEL_FILE = "tajweed-v2-int8.onnx"
        const val MODEL_URL = "https://huggingface.co/Hisnlabs/tajweed-v2/resolve/main/onnx/model-int8.onnx"
        const val MODEL_SHA256 = "79cca1a2fc7ef81e325a3071a5f26cfec69203ef2c63177549065cdc1022c373"
        private const val Attempts = 3

        fun sha256Of(file: File): String {
            val digest = MessageDigest.getInstance("SHA-256")
            file.inputStream().use { input ->
                val block = ByteArray(64 * 1024)
                while (true) {
                    val read = input.read(block)
                    if (read < 0) break
                    digest.update(block, 0, read)
                }
            }
            return digest.digest().joinToString("") { "%02x".format(it) }
        }
    }
}
