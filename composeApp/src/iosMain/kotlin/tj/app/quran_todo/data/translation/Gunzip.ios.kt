@file:OptIn(ExperimentalForeignApi::class)

package tj.app.quran_todo.data.translation

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.alloc
import kotlinx.cinterop.convert
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.reinterpret
import kotlinx.cinterop.sizeOf
import kotlinx.cinterop.usePinned
import platform.posix.memset
import platform.zlib.Z_BUF_ERROR
import platform.zlib.Z_NO_FLUSH
import platform.zlib.Z_OK
import platform.zlib.Z_STREAM_END
import platform.zlib.inflate
import platform.zlib.inflateEnd
import platform.zlib.inflateInit2_
import platform.zlib.z_stream

/** zlib `inflate` with window bits 15 + 16: a gzip header and trailer (zlib checks the CRC). */
actual fun gunzip(bytes: ByteArray): ByteArray {
    if (bytes.isEmpty()) throw IllegalArgumentException("empty gzip data")
    val chunk = ByteArray(CHUNK)
    val out = ByteArrayBuilder(bytes.size * 4)
    memScoped {
        val stream = alloc<z_stream>()
        memset(stream.ptr, 0, sizeOf<z_stream>().convert())
        val init = inflateInit2_(stream.ptr, WINDOW_BITS_GZIP, "1.2.12", sizeOf<z_stream>().toInt())
        if (init != Z_OK) throw IllegalStateException("inflateInit2: $init")
        try {
            bytes.usePinned { input ->
                stream.next_in = input.addressOf(0).reinterpret()
                stream.avail_in = bytes.size.convert()
                var status = Z_OK
                do {
                    chunk.usePinned { output ->
                        stream.next_out = output.addressOf(0).reinterpret()
                        stream.avail_out = CHUNK.convert()
                        status = inflate(stream.ptr, Z_NO_FLUSH)
                        if (status != Z_OK && status != Z_STREAM_END && status != Z_BUF_ERROR) {
                            throw IllegalStateException("inflate: $status")
                        }
                        out.append(chunk, CHUNK - stream.avail_out.toInt())
                    }
                    // Input used up, room left in the buffer and still no end: the data is cut short.
                    if (status != Z_STREAM_END && stream.avail_in.toInt() == 0 && stream.avail_out.toInt() != 0) {
                        throw IllegalStateException("truncated gzip data")
                    }
                } while (status != Z_STREAM_END)
            }
        } finally {
            inflateEnd(stream.ptr)
        }
    }
    return out.toByteArray()
}

private const val CHUNK = 64 * 1024
private const val WINDOW_BITS_GZIP = 15 + 16

/** A growing byte buffer (`ByteArrayOutputStream` is JVM only). */
private class ByteArrayBuilder(initial: Int) {
    private var data = ByteArray(maxOf(initial, 1024))
    private var size = 0

    fun append(source: ByteArray, count: Int) {
        if (size + count > data.size) data = data.copyOf(maxOf(data.size * 2, size + count))
        source.copyInto(data, size, 0, count)
        size += count
    }

    fun toByteArray(): ByteArray = data.copyOf(size)
}
