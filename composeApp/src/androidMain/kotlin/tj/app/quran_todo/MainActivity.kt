package tj.app.quran_todo

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.res.Configuration
import android.os.Bundle
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.core.splashscreen.SplashScreen
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import org.koin.android.ext.android.inject
import tj.app.quran_todo.common.analytics.AppTelemetry
import tj.app.quran_todo.common.i18n.AppLocale
import tj.app.quran_todo.common.platform.AndroidContextHolder
import tj.app.quran_todo.common.settings.SettingsChangeNotifier
import tj.app.quran_todo.debug.DemoScreenshot
import tj.app.quran_todo.ui.state.HomeViewModel
import tj.app.quran_todo.ui.state.QuranLoadState
import tj.app.quran_todo.ui.QuranHifzApp
import tj.app.quran_todo.ui.SystemBars
import tj.app.quran_todo.ui.navigation.DeepLink
import tj.app.quran_todo.ui.navigation.DeepLinkRequests
import tj.app.quran_todo.ui.needsOnboarding
import tj.app.quran_todo.ui.onboarding.OnboardingStartup
import tj.app.quran_todo.ui.reminder.ReminderLink
import tj.app.quran_todo.ui.reminder.ReminderOpenRequests
import tj.app.quran_todo.ui.reminder.ReminderTarget
import tj.app.quran_todo.ui.store.AppUpdates
import tj.app.quran_todo.ui.store.InAppReview
import tj.app.quran_todo.ui.store.ReadingReview
import tj.app.quran_todo.ui.store.ReviewMoment
import tj.app.quran_todo.data.translation.TranslationCatalog

class MainActivity : ComponentActivity() {
    private val homeViewModel: HomeViewModel by inject()

    /** Asks for the rate card once the pop of the reading screen is over, unless the reader and the mushaf only swapped places. */
    private val readingReviewListener: () -> Unit = {
        lifecycleScope.launch {
            delay(READING_REVIEW_DELAY_MS)
            if (!ReadingReview.isReading) InAppReview.onMoment(this@MainActivity, ReviewMoment.READING)
        }
    }

    /** Google Play in-app updates; registered as a property, before the activity starts. */
    private val appUpdates = AppUpdates(this)

    /** Before Android 13 the app's language reaches Android through the activity's context (AppLocale). */
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLocale.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)
        // Android 13+: a language picked in the system settings becomes the app's choice (before the first screen reads it).
        AppLocale.syncFromSystem(this)
        if (savedInstanceState == null) appUpdates.check()
        // The person read and left the pages: Google Play's rate card right away (`ReviewRules` and Play's own quota decide).
        ReadingReview.listener = readingReviewListener
        // A native reader checks an edition before it is approved: debug builds only,
        // `adb shell am start -n tj.app.quran_todo/.MainActivity --ez qhTranslationReview true` (AGENTS.md: the human check).
        if ((applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0 && intent.getBooleanExtra("qhTranslationReview", false)) {
            TranslationCatalog.reviewMode = true
        }
        // The onboarding decision comes from a worker thread (it reads the stored flags, `OnboardingStartup`): the splash screen stays
        // until it is there, so the main thread never waits for the disk and the first screen is never the wrong one.
        // DEBUG screenshots: the demo hooks (seed, frozen states) run before the first screen reads anything.
        val demoHooks = savedInstanceState == null && DemoScreenshot.requested(this, intent)
        if (OnboardingStartup.isReady && !demoHooks) {
            startContent(splashScreen, savedInstanceState)
        } else {
            splashScreen.setKeepOnScreenCondition { true }
            lifecycleScope.launch {
                // On a timeout (the worker failed) needsOnboarding() reads the flags itself.
                withTimeoutOrNull(ONBOARDING_WAIT_MILLIS) { OnboardingStartup.await() }
                // DEBUG screenshots
                if (demoHooks) runCatching { DemoScreenshot.prepare(this@MainActivity, intent) }
                startContent(splashScreen, savedInstanceState)
            }
        }
    }

    private fun startContent(splashScreen: SplashScreen, savedInstanceState: Bundle?) {
        configureSplashScreen(splashScreen)
        // The app root re-applies the bar icon style whenever the theme changes.
        SystemBars.enable(window)
        // A recreated activity (state restored) keeps the screens the person had: its intent must not open the link again.
        handleReminderLink(intent, restored = savedInstanceState != null)
        handleDeepLink(intent, restored = savedInstanceState != null)
        setContent { QuranHifzApp() }
    }

    /** The app is already open and the person taps the reminder: the link arrives here (`launchMode="singleTop"`). */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleReminderLink(intent, restored = false)
        handleDeepLink(intent, restored = false)
    }

    /**
     * Takes the link of the daily reminder out of [intent] (open the lesson, or the reader at a surah and ayah) and gives it to the
     * navigation. The extras are removed from the intent in any case, so the same link is never handled twice: not after a rotation
     * or any recreation of the activity (which hands over the same intent again), and not when the app is reopened from the recents
     * (the system then repeats the intent that started the task). Before onboarding is done there is nothing to open on top of: the
     * app just starts.
     */
    private fun handleReminderLink(intent: Intent?, restored: Boolean) {
        val target = ReminderLink.targetFrom(intent)
        val fromWidget = ReminderLink.sourceFrom(intent) == ReminderLink.SOURCE_WIDGET
        val notificationKind = ReminderLink.notificationKindFrom(intent)
        if (intent != null) ReminderLink.consume(intent)
        if (restored || needsOnboarding()) return
        if (intent != null && intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0) return
        if (target == null) {
            // A widget that only opens the app (its placeholder, or no lesson to show).
            if (fromWidget) AppTelemetry.logEvent(name = "widget_opened", params = mapOf("kind" to "app"))
            return
        }
        AppTelemetry.logEvent(
            name = if (fromWidget) "widget_opened" else "reminder_opened",
            params = mapOf("kind" to if (target is ReminderTarget.Lesson) "lesson" else "reading"),
        )
        if (notificationKind != null) tj.app.quran_todo.common.analytics.NotificationTelemetry.opened(notificationKind)
        ReminderOpenRequests.post(target)
    }

    /**
     * A `quranhifz://` link (`adb shell am start -a android.intent.action.VIEW -d "quranhifz://reader/2/255"`, a widget, another app):
     * the shared [DeepLink] parser reads it and the navigation opens it over the tab root. The data is removed from the intent, so a
     * rotation or the recents never open it twice; a link that points at nothing is dropped. Before onboarding is done the app just starts.
     */
    private fun handleDeepLink(intent: Intent?, restored: Boolean) {
        val url = intent?.data?.takeIf { it.scheme.equals(DeepLink.SCHEME, ignoreCase = true) }?.toString() ?: return
        intent.data = null
        if (restored || needsOnboarding()) return
        if (intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0) return
        val target = DeepLink.parse(url) ?: return
        DeepLink.noteOpened(target)
        DeepLinkRequests.post(target)
    }

    /**
     * Keeps the splash until the Quran is read from the database (at most [SPLASH_MAX_MILLIS]); the
     * system then plays its own exit. A custom exit animation (`setOnExitAnimationListener`) left the
     * starting window stuck in its reveal on API 35 until the first touch, so it is not used.
     *
     * The keep condition is only re-checked when the content view is about to draw. A static first
     * screen requests no new frame, so the splash would stay until the first touch: when the wait
     * ends, the content view is invalidated to get that frame.
     */
    private fun configureSplashScreen(splashScreen: SplashScreen) {
        // Onboarding does not need the data, so there is nothing to wait for.
        var keepSplash = !needsOnboarding()
        splashScreen.setKeepOnScreenCondition { keepSplash }
        if (keepSplash) {
            lifecycleScope.launch {
                withTimeoutOrNull(SPLASH_MAX_MILLIS) {
                    homeViewModel.uiState.first { state ->
                        state.quranLoadState !is QuranLoadState.Loading || state.completeQuran.isNotEmpty()
                    }
                }
                keepSplash = false
                findViewById<View>(android.R.id.content)?.invalidate()
            }
        }
    }

    /**
     * The activity handles locale changes itself (`configChanges`), so a language picked in the system settings while the app runs
     * arrives here: it is saved as the app's choice and the app root re-reads it.
     */
    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        if (AppLocale.syncFromSystem(this)) SettingsChangeNotifier.notifyChanged()
    }

    override fun onResume() {
        super.onResume()
        AndroidContextHolder.activity = this
        appUpdates.onResume()
    }

    override fun onDestroy() {
        if (ReadingReview.listener === readingReviewListener) ReadingReview.listener = null
        appUpdates.onDestroy()
        super.onDestroy()
    }

    override fun onPause() {
        if (AndroidContextHolder.activity === this) {
            AndroidContextHolder.activity = null
        }
        super.onPause()
    }

    private companion object {
        /** The wait after the reading screen closed: the pop animation is over and a swap to the other reading screen has shown itself. */
        const val READING_REVIEW_DELAY_MS = 400L
        const val SPLASH_MAX_MILLIS = 900L
        const val ONBOARDING_WAIT_MILLIS = 5_000L
    }
}
