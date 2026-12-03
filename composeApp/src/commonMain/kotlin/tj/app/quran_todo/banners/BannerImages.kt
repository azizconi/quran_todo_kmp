package tj.app.quran_todo.banners

/**
 * The downloaded photos of the banners on this device (a folder of the app, not the backup). Each platform implements it over its
 * files; the names come from [BannerImageNames].
 */
interface BannerImageStore {
    /** The file of [name] when it is there, else null. */
    fun pathOf(name: String): String?

    /** Writes [bytes] as [name]; the path, or null when it could not be written. */
    fun save(name: String, bytes: ByteArray): String?

    /** Deletes every photo whose name is not in [names] (banners that left the file). */
    fun retainOnly(names: Set<String>)
}

/** A stable file name for a photo url: a 64-bit FNV-1a hash and the extension of the url. */
object BannerImageNames {
    fun of(url: String): String {
        var hash = -0x340d631b7bdddcdbL
        for (c in url) {
            hash = hash xor c.code.toLong()
            hash *= 0x100000001b3L
        }
        val ext = url.substringBefore('?').substringBefore('#').substringAfterLast('/').substringAfterLast('.', "").lowercase()
        val safe = if (ext in setOf("jpg", "jpeg", "png", "webp")) ext else "img"
        return hash.toULong().toString(16).padStart(16, '0') + "." + safe
    }
}

/** For tests and previews: photos kept in memory. */
class MemoryBannerImageStore : BannerImageStore {
    val files = mutableMapOf<String, ByteArray>()
    override fun pathOf(name: String): String? = if (name in files) "mem/$name" else null
    override fun save(name: String, bytes: ByteArray): String? { files[name] = bytes; return "mem/$name" }
    override fun retainOnly(names: Set<String>) { files.keys.retainAll(names) }
}
