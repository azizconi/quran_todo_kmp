package tj.app.quran_todo.banners

import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import platform.Foundation.NSData
import platform.Foundation.create
import platform.Foundation.writeToFile
import tj.app.quran_todo.ios.AppFolders
import tj.app.quran_todo.ios.File

/** The photos of the banners in Application Support/banners (kept, not in the iCloud backup). */
@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
object IosBannerImageStore : BannerImageStore {
    private val dir: File by lazy { AppFolders.noBackup("banners") }

    override fun pathOf(name: String): String? = File(dir, name).takeIf { it.isFile() && it.length() > 0 }?.path

    override fun save(name: String, bytes: ByteArray): String? {
        if (bytes.isEmpty()) return null
        val target = File(dir, name)
        val data = bytes.usePinned { NSData.create(bytes = it.addressOf(0), length = bytes.size.toULong()) }
        return if (data.writeToFile(target.path, atomically = true)) target.path else null
    }

    override fun retainOnly(names: Set<String>) {
        dir.listFiles()?.filter { it.name !in names }?.forEach { it.delete() }
    }
}
