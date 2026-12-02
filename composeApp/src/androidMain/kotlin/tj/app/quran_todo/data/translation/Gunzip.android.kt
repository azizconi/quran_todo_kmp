package tj.app.quran_todo.data.translation

import java.io.ByteArrayInputStream
import java.util.zip.GZIPInputStream

actual fun gunzip(bytes: ByteArray): ByteArray = GZIPInputStream(ByteArrayInputStream(bytes)).use { it.readBytes() }
