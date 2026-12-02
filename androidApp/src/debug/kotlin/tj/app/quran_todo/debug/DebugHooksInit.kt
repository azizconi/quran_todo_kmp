package tj.app.quran_todo.debug

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.net.Uri

/**
 * Debug builds only (src/debug, with its manifest entry): installs [DemoHooks] as the [LaunchHooks] of `MainActivity` at process start
 * (content providers are created before `Application.onCreate`). A release build has neither this provider nor [DemoHooks].
 */
class DebugHooksInit : ContentProvider() {
    override fun onCreate(): Boolean {
        LaunchHooks.installed = DemoHooks
        return true
    }

    override fun query(uri: Uri, projection: Array<out String>?, selection: String?, selectionArgs: Array<out String>?, sortOrder: String?): Cursor? = null
    override fun getType(uri: Uri): String? = null
    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int = 0
    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?): Int = 0
}
