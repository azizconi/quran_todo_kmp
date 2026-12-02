package tj.app.quran_todo.debug

import android.content.Context
import android.content.Intent

/**
 * DEBUG ONLY: what `MainActivity` asks before its first screen (store screenshot states, the demo seed, the translation review mode). The
 * implementation lives in the debug source set of the app module (androidApp/src/debug, `DemoHooks`) and is installed by a debug-only content
 * provider (`DebugHooksInit`) at process start, before the application's onCreate; a release build installs nothing, so [installed] stays null and none of the extras is ever read.
 */
interface LaunchHooks {
    /** Whether [intent] asks for any of the hooks (so the activity knows to wait for [prepare]). */
    fun requested(context: Context, intent: Intent?): Boolean

    /** Whether [intent] opens the translation review mode. */
    fun translationReview(context: Context, intent: Intent?): Boolean

    /** Runs the hooks [intent] asks for, before the first screen reads anything. */
    suspend fun prepare(context: Context, intent: Intent)

    companion object {
        @Volatile
        var installed: LaunchHooks? = null
    }
}
