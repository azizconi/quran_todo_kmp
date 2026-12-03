package tj.app.quran_todo

import android.app.Application
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin
import org.koin.mp.KoinPlatform
import io.ktor.client.HttpClient
import tj.app.quran_todo.common.analytics.AppSessionTelemetry
import tj.app.quran_todo.common.analytics.AppTelemetry
import tj.app.quran_todo.common.audio.AudioCacheStorage
import tj.app.quran_todo.common.audio.DownloadStorage
import tj.app.quran_todo.common.platform.AndroidContextHolder
import tj.app.quran_todo.data.database.dao.AyahTranslationDao
import tj.app.quran_todo.data.translation.TranslationMigrationStartup
import tj.app.quran_todo.di.androidModule
import tj.app.quran_todo.di.commonModule
import tj.app.quran_todo.di.viewModelModule
import tj.app.quran_todo.hifz.HifzRepository
import tj.app.quran_todo.season.CalendarRepository
import tj.app.quran_todo.season.refreshAtStart
import tj.app.quran_todo.ui.components.hints.SharedPreferencesHintStore
import tj.app.quran_todo.ui.di.uiModules
import tj.app.quran_todo.ui.downloads.DownloadsManager
import tj.app.quran_todo.ui.onboarding.OnboardingStartup
import tj.app.quran_todo.ui.tafsir.TafsirStore
import tj.app.quran_todo.ui.tajweed.TajweedStore
import tj.app.quran_todo.ui.state.UiPrefs
import tj.app.quran_todo.ui.state.readOnboarding
import tj.app.quran_todo.ui.widget.LessonWidgetUpdater

class QuranTodoApplication: Application() {
    override fun onCreate() {
        super.onCreate()
        AndroidContextHolder.context = this
        // Debug builds only: timings of the start in logcat (`adb logcat -s QuranHifzStartup`).
        if (applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE != 0) {
            tj.app.quran_todo.common.startup.StartupTiming.sink = { message -> android.util.Log.d("QuranHifzStartup", message) }
            tj.app.quran_todo.common.startup.StartupTiming.mark {
                "application created ${android.os.SystemClock.uptimeMillis() - android.os.Process.getStartUptimeMillis()} ms after the process started"
            }
        }
        warmUpPreferences()
        // An error toast keeps the Play review card away for a while.
        tj.app.quran_todo.ui.components.Toaster.onError = { tj.app.quran_todo.ui.store.InAppReview.noteError(this) }
        // The onboarding decision (flags in the SharedPreferences) is made here, not on the main thread: the splash waits for it.
        Thread(OnboardingStartup::resolveInBackground, "onboarding-startup").start()
        AppTelemetry.initialize()
        // The app in front / in the background (app_opened cold|warm, app_closed, screen_time): the process, not an activity, so a rotation is not a close.
        androidx.lifecycle.ProcessLifecycleOwner.get().lifecycle.addObserver(object : androidx.lifecycle.DefaultLifecycleObserver {
            override fun onStart(owner: androidx.lifecycle.LifecycleOwner) = AppSessionTelemetry.foreground()
            override fun onStop(owner: androidx.lifecycle.LifecycleOwner) = AppSessionTelemetry.background()
        })

        startKoin {
            androidContext(this@QuranTodoApplication)
            modules(listOf(commonModule, androidModule, viewModelModule) + uiModules)
        }

        // Turns the progress of the old model (surah/ayah statuses, SM-2 reviews, weak ayahs) into passages, once.
        // The widget "Lesson of the day" is redrawn when what it shows changes (task F5b); no polling.
        LessonWidgetUpdater.start(this)
        warmUpStores()

        // The season calendar file (task S): a weekly (daily in Shaaban, Ramadan, Dhul Hijjah) plain GET, in the background, failures ignored.
        Thread({
            runCatching { kotlinx.coroutines.runBlocking { KoinPlatform.getKoin().get<CalendarRepository>().refreshAtStart() } }
        }, "season-calendar").start()
        // The banners of Today: the feature marks start, and banners.json is fetched once a day (a plain GET), failures ignored.
        Thread({
            runCatching {
                kotlinx.coroutines.runBlocking {
                    KoinPlatform.getKoin().let {
                        tj.app.quran_todo.banners.startBanners(it.get(), it.get())
                    }
                }
            }
        }, "banners").start()

        HifzStartup.importLegacyInBackground { KoinPlatform.getKoin().get<HifzRepository>() }

        // Pins the old default translation of someone who had the app, and drops the cached copies of the bundled editions, once.
        TranslationMigrationStartup.start(
            dao = { KoinPlatform.getKoin().get<AyahTranslationDao>() },
            onboardingCompleted = { UiPrefs.readOnboarding(this).completed },
        )
    }

    /**
     * Opens the SharedPreferences files of the app on a worker thread. The first getSharedPreferences() of a file starts reading it, and
     * the first read waits for it: done on the main thread, that is the disk work StrictMode shows at a cold start (hundreds of ms, seconds
     * on a busy phone). The instances are cached by the context, so the main thread later finds the file already read.
     */
    private fun warmUpPreferences() {
        Thread({
            listOf(
                "quran_todo_prefs", // language, theme, reading settings (UserSettingsStorage, LanguageStorage, ThemeStorage)
                UiPrefs.PREFS_NAME,
                SharedPreferencesHintStore.FileName,
                "downloads_prefs",
                "quran_todo_cloud_sync",
                "debug_today",
                "reminder_absence", // ReminderAbsenceStore: read when the reminders are planned
                tj.app.quran_todo.ayahnotif.AyahNotifPrefs.PREFS_NAME,
                "ayah_notif_alarm",
            ).forEach { name -> getSharedPreferences(name, MODE_PRIVATE) }
        }, "prefs-warmup").start()
    }

    /**
     * Creates the file-based singletons on a worker thread, so that the main thread finds them ready when the first screens ask for them.
     * Each of them touches the disk when it is made (the folders of the downloads and the audio cache, the saved queue, the folders of
     * the commentaries and the tajweed file). They are lazy and thread-safe: a screen that asks before this is done just waits for the
     * same object, nothing is made twice. A failure here is not fatal: the screen that needs the object makes it again and meets it.
     */
    private fun warmUpStores() {
        val koin = KoinPlatform.getKoin()
        Thread({
            listOf<() -> Unit>(
                { DownloadStorage.shared },
                { AudioCacheStorage.shared },
                { TafsirStore.shared },
                { TajweedStore.shared },
                { koin.get<UiPrefs>() },
                { koin.get<DownloadsManager>() },
                { koin.get<HttpClient>() },
            ).forEach { warm -> runCatching(warm) }
        }, "stores-warmup").start()
    }
}
