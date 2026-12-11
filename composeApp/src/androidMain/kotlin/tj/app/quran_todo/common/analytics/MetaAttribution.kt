package tj.app.quran_todo.common.analytics

import android.app.Application
import android.content.Context
import android.content.pm.PackageManager
import android.util.Log
import com.facebook.FacebookSdk
import com.facebook.appevents.AppEventsLogger

/**
 * Meta (Facebook) SDK, core only, so Meta Ads can measure installs of app-install campaigns. Everything is off in the manifest.
 * [start] switches it on only for real people: [AppTelemetry] calls it when the device does not stay local (no debuggable build,
 * Test Lab / Play pre-launch device or emulator), and only when `facebook.clientToken` was set at build time (an empty manifest
 * value means the SDK never starts). No custom events and no user data are passed to Meta.
 */
internal object MetaAttribution {
    private const val TOKEN_KEY = "com.facebook.sdk.ClientToken"

    fun start(context: Context) {
        runCatching {
            if (!hasClientToken(context)) return
            FacebookSdk.setAutoInitEnabled(true)
            FacebookSdk.setAutoLogAppEventsEnabled(true)
            FacebookSdk.setAdvertiserIDCollectionEnabled(true)
            FacebookSdk.fullyInitialize()
            (context.applicationContext as? Application)?.let { AppEventsLogger.activateApp(it) }
        }.onFailure { error -> Log.e("MetaAttribution", "Meta SDK start failed", error) }
    }

    private fun hasClientToken(context: Context): Boolean {
        val info = context.packageManager.getApplicationInfo(context.packageName, PackageManager.GET_META_DATA)
        return !info.metaData?.getString(TOKEN_KEY).isNullOrBlank()
    }
}
