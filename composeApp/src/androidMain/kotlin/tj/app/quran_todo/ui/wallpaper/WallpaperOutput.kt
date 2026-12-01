package tj.app.quran_todo.ui.wallpaper

import android.app.WallpaperManager
import android.content.ClipData
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.core.content.FileProvider
import java.io.File
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import tj.app.quran_todo.ui.ayah.ShareCardShare
import tj.app.quran_todo.ui.settings.TransferIo

/** Where the wallpaper picture goes: the gallery (MediaStore), the system wallpaper, or another app. */
internal object WallpaperOutput {
    /** The folder of the gallery: `Pictures/Quran Hifz`. */
    const val GalleryFolder = "Quran Hifz"

    enum class SaveResult { Saved, Unsupported, Failed }

    /** The part of the system wallpaper that is replaced. */
    enum class Target(val flags: Int) {
        Home(WallpaperManager.FLAG_SYSTEM),
        Lock(WallpaperManager.FLAG_LOCK),
        Both(WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK),
    }

    /** `quran-hifz-94-5-6.png`. */
    fun fileName(reference: String): String = "quran-hifz-${reference.replace(':', '-')}.png"

    /**
     * Writes the PNG through MediaStore into `Pictures/Quran Hifz`: no storage permission is needed on Android 10 and newer. Older
     * Android needs `WRITE_EXTERNAL_STORAGE`, which the app does not ask for, so nothing is saved there ([SaveResult.Unsupported]).
     */
    suspend fun saveToGallery(context: Context, image: ImageBitmap, reference: String): SaveResult = withContext(Dispatchers.IO) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return@withContext SaveResult.Unsupported
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, fileName(reference))
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/$GalleryFolder")
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }
        val uri = try {
            resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
        } catch (_: Exception) {
            null
        } ?: return@withContext SaveResult.Failed
        try {
            val written = resolver.openOutputStream(uri)?.use { out -> image.asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, out) } ?: false
            if (!written) throw IOException("png was not written")
            resolver.update(uri, ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) }, null, null)
            SaveResult.Saved
        } catch (_: Exception) {
            runCatching { resolver.delete(uri, null, null) }
            SaveResult.Failed
        }
    }

    /** Sets the picture as the wallpaper of [target]; false when the system refuses. */
    suspend fun setWallpaper(context: Context, image: ImageBitmap, target: Target): Boolean = withContext(Dispatchers.IO) {
        try {
            val manager = WallpaperManager.getInstance(context)
            if (!manager.isWallpaperSupported || !manager.isSetWallpaperAllowed) return@withContext false
            manager.setBitmap(image.asAndroidBitmap(), null, true, target.flags)
            true
        } catch (_: Exception) {
            false
        }
    }

    /**
     * The picture as a file in `cache/share_card/` (the folder the FileProvider already hands out, one file at a time) and the chooser
     * for it; null when the file could not be written.
     */
    suspend fun shareIntent(context: Context, image: ImageBitmap, reference: String, chooserTitle: String): Intent? = withContext(Dispatchers.IO) {
        try {
            val dir = File(context.cacheDir, ShareCardShare.DIR).apply { mkdirs() }
            dir.listFiles()?.forEach { it.delete() }
            val file = File(dir, fileName(reference))
            file.outputStream().use { out ->
                if (!image.asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, out)) throw IOException("png was not written")
            }
            val uri: Uri = FileProvider.getUriForFile(context, TransferIo.authority(context), file)
            Intent(Intent.ACTION_SEND).apply {
                type = ShareCardShare.MIME_PNG
                putExtra(Intent.EXTRA_STREAM, uri)
                clipData = ClipData.newRawUri("", uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }.let { Intent.createChooser(it, chooserTitle) }
        } catch (_: Exception) {
            null
        }
    }
}
