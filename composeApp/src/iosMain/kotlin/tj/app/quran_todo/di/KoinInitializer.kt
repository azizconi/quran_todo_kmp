package tj.app.quran_todo.di

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.koin.core.context.startKoin
import org.koin.mp.KoinPlatform
import tj.app.quran_todo.data.database.dao.AyahTranslationDao
import tj.app.quran_todo.data.translation.TranslationMigrationStartup
import platform.Foundation.NSUserDefaults
import tj.app.quran_todo.season.CalendarRepository
import tj.app.quran_todo.season.DebugDay
import tj.app.quran_todo.season.refreshAtStart
import tj.app.quran_todo.banners.BannerRepository
import tj.app.quran_todo.banners.FeaturesSeen
import tj.app.quran_todo.banners.startBanners
import tj.app.quran_todo.ui.platform.iosPrefs
import tj.app.quran_todo.ui.state.HomeViewModel
import tj.app.quran_todo.ui.state.UiPrefs
import tj.app.quran_todo.common.startup.StartupTiming
import tj.app.quran_todo.ui.di.sharedUiModule
import tj.app.quran_todo.common.analytics.usageAnalyticsModule

@OptIn(kotlin.experimental.ExperimentalNativeApi::class)
fun InitKoinIos() {
    // Debug binaries only: timings of the start in the console (lines starting with "QuranHifzStartup:").
    if (Platform.isDebugBinary) StartupTiming.sink = { message -> println("QuranHifzStartup: $message") }
    StartupTiming.mark { "InitKoinIos starts" }
    // Debug binaries only: launch argument -QHDebugDate 2027-02-08 moves "today" of the season and khatm screens.
    if (Platform.isDebugBinary) DebugDay.setFromText(NSUserDefaults.standardUserDefaults.stringForKey("QHDebugDate"))
    startKoin {
        modules(
            commonModule, iosModule, viewModelModule, iosUiPlatformModule, iosServicesModule, sharedUiModule,
            usageAnalyticsModule { iosPrefs(UiPrefs.PREFS_NAME) },
        )
    }
    // The home view model is made now, not when the first screen asks: its small first reads (the surah rows, the progress) run while
    // the screen is built. The whole Quran is not loaded here (the background queue does it, see [IosStartup.startBackgroundWarmup]).
    KoinPlatform.getKoin().get<HomeViewModel>()
    // Pins the old default translation of someone who had the app, and drops the cached copies of the bundled editions, once.
    TranslationMigrationStartup.start(
        dao = { KoinPlatform.getKoin().get<AyahTranslationDao>() },
        onboardingCompleted = { iosPrefs(UiPrefs.PREFS_NAME).getBoolean(UiPrefs.KEY_ONBOARDING_COMPLETED, false) },
    )
    // The season calendar file (task S): a plain GET when due, in the background, failures ignored.
    CoroutineScope(SupervisorJob() + Dispatchers.Default).launch {
        runCatching { KoinPlatform.getKoin().get<CalendarRepository>().refreshAtStart() }
    }
    // The banners of Today: the feature marks start, and banners.json is fetched once a day (a plain GET), failures ignored.
    CoroutineScope(SupervisorJob() + Dispatchers.Default).launch {
        runCatching { KoinPlatform.getKoin().let { startBanners(it.get<BannerRepository>(), it.get<FeaturesSeen>(), always = Platform.isDebugBinary) } }
    }
}
