package tj.app.quran_todo.ui.banners

import android.content.Context
import java.io.File
import tj.app.quran_todo.banners.BannerImageStore

/** The photos of the banners in `files/banners` (not the cache: the system must not clear a photo while its banner is shown). */
class AndroidBannerImageStore(context: Context) : BannerImageStore {
    private val dir = File(context.filesDir, "banners")

    override fun pathOf(name: String): String? = File(dir, name).takeIf { it.isFile && it.length() > 0 }?.absolutePath

    override fun save(name: String, bytes: ByteArray): String? = runCatching {
        dir.mkdirs()
        val part = File(dir, "$name.part")
        part.writeBytes(bytes)
        val target = File(dir, name)
        if (!part.renameTo(target)) error("rename failed")
        target.absolutePath
    }.getOrNull()

    override fun retainOnly(names: Set<String>) {
        dir.listFiles()?.filter { it.name !in names }?.forEach { it.delete() }
    }
}
