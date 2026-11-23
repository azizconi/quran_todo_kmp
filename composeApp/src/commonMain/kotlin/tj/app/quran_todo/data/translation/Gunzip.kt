package tj.app.quran_todo.data.translation

/** Unpacks a gzip stream (RFC 1952) completely; throws when the bytes are not whole gzip data. Android: `GZIPInputStream`, iOS: zlib. */
expect fun gunzip(bytes: ByteArray): ByteArray
