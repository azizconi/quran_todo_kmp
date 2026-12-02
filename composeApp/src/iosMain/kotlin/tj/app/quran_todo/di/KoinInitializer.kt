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
import tj.app.quran_todo.ui.platform.iosPrefs
import tj.app.quran_todo.ui.state.UiPrefs
import tj.app.quran_todo.ui.di.sharedUiModule
import tj.app.quran_todo.common.analytics.usageAnalyticsModule

@OptIn(kotlin.experimental.ExperimentalNativeApi::class)
fun InitKoinIos() {
    // Debug binaries only: launch argument -QHDebugDate 2027-02-08 moves "today" of the season and khatm screens.
    if (Platform.isDebugBinary) DebugDay.setFromText(NSUserDefaults.standardUserDefaults.stringForKey("QHDebugDate"))
    startKoin {
        modules(
            commonModule, iosModule, viewModelModule, iosUiPlatformModule, iosServicesModule, sharedUiModule,
            usageAnalyticsModule { iosPrefs(UiPrefs.PREFS_NAME) },
        )
    }
    // Pins the old default translation of someone who had the app, and drops the cached copies of the bundled editions, once.
    TranslationMigrationStartup.start(
        dao = { KoinPlatform.getKoin().get<AyahTranslationDao>() },
        onboardingCompleted = { iosPrefs(UiPrefs.PREFS_NAME).getBoolean(UiPrefs.KEY_ONBOARDING_COMPLETED, false) },
    )
    // The season calendar file (task S): a plain GET when due, in the background, failures ignored.
    CoroutineScope(SupervisorJob() + Dispatchers.Default).launch {
        runCatching { KoinPlatform.getKoin().get<CalendarRepository>().refreshAtStart() }
    }
}
