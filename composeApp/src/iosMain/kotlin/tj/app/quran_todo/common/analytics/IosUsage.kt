package tj.app.quran_todo.common.analytics

import org.koin.mp.KoinPlatform
import tj.app.quran_todo.ui.state.UiPrefs
import tj.app.quran_todo.ui.today.TodayPrefs

/** Entry point for Swift: the weekly usage summary (a no-op without consent, and at most once in 7 days). Call at launch and on foreground. */
object IosUsage {
    fun runWeeklySummaryIfDue() {
        runCatching {
            val koin = KoinPlatform.getKoin()
            koin.get<UsageSummary>().runIfDue(koin.get<UiPrefs>(), koin.get<TodayPrefs>())
        }
    }
}
