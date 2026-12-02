package tj.app.quran_todo.debug

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import kotlinx.datetime.LocalDate
import org.koin.mp.KoinPlatform
import tj.app.quran_todo.hifz.EpochDays
import tj.app.quran_todo.hifz.HifzRepository
import tj.app.quran_todo.season.DebugDay
import tj.app.quran_todo.ui.common.JuzIndex
import tj.app.quran_todo.ui.khatm.DebugToday
import tj.app.quran_todo.ui.khatm.IcuHijriConverter
import tj.app.quran_todo.ui.state.ReaderLayout
import tj.app.quran_todo.ui.state.UiPrefs
import tj.app.quran_todo.ui.tarawih.TarawihStore

/**
 * DEBUG ONLY (androidApp/src/debug: a release build has neither this class nor the extras), for store screenshots
 * (docs/redesign/STORE_SCREENS_V4.md). Installed as [LaunchHooks] by [DebugHooksInit]; `MainActivity` calls [prepare] before the first
 * screen, which fills [DemoScreenshot].
 *
 * Intent extras (`adb shell am start ... --ez qhSeedDemo true --es qhDemoState memory`):
 * - `qhSeedDemo` (bool): pass the onboarding and every first-run sheet, fill the demo history ([DemoSeed]).
 * - `qhRamadan` (bool, with qhSeedDemo): "today" is day 18 of the next Ramadan, the khatm is the 30-night plan with 17 juz read and
 *   taraweeh nights 1..17 are logged.
 * - `qhDemoState`: `memory` (mushaf «По памяти» frozen), `echo` (lesson listening in "your turn"), `report` (the month report picture full screen),
 *   `quiz` (the quiz opens on the ayah-order question, two ayahs numbered, nothing answered), `feed` (the swipe hint of «Листать» hidden).
 * - `qhWallpaperStyle`: the look of the wallpaper preview (`dark`, `paper`, `emerald`, `arabicOnly`, `blur`, `minimal`).
 * - `qhMushaf` / `qhTajweed` (bool): the reader as mushaf pages / tajweed colours on.
 */
object DemoHooks : LaunchHooks {
    private fun isDebuggable(context: Context) = (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0

    /** Whether [intent] asks for any of the hooks (so the activity knows to wait for [prepare]). */
    override fun requested(context: Context, intent: Intent?): Boolean =
        isDebuggable(context) && intent != null && (
            intent.hasExtra("qhSeedDemo") || intent.hasExtra("qhRamadan") || intent.hasExtra("qhDemoState") || intent.hasExtra("qhMushaf") || intent.hasExtra("qhTajweed") || intent.hasExtra("qhWallpaperStyle") || intent.hasExtra("qhWallpaperTo")
            )

    /** A native reader checks an edition before it is approved: `--ez qhTranslationReview true` (AGENTS.md: the human check). */
    override fun translationReview(context: Context, intent: Intent?): Boolean =
        isDebuggable(context) && intent?.getBooleanExtra("qhTranslationReview", false) == true

    override suspend fun prepare(context: Context, intent: Intent) {
        if (!isDebuggable(context)) return
        DemoScreenshot.mode = intent.getStringExtra("qhDemoState")
        DemoScreenshot.wallpaperStyle = intent.getStringExtra("qhWallpaperStyle")
        DemoScreenshot.wallpaperTo = if (intent.hasExtra("qhWallpaperTo")) intent.getIntExtra("qhWallpaperTo", 0).takeIf { it > 0 } else null
        val koin = KoinPlatform.getKoin()
        val prefs: UiPrefs = koin.get()
        if (intent.hasExtra("qhMushaf")) prefs.setReaderLayout(if (intent.getBooleanExtra("qhMushaf", false)) ReaderLayout.MUSHAF else ReaderLayout.LIST)
        if (intent.hasExtra("qhTajweed")) prefs.setTajweed(intent.getBooleanExtra("qhTajweed", false))
        val ramadan = intent.getBooleanExtra("qhRamadan", false)
        // The debug date is stored (DebugToday) but the shared one is not: both are set on every launch that asks for Ramadan.
        val first = if (ramadan) nextRamadanFirstDay() else null
        if (first != null) {
            DebugToday.set(context, first + 17)
            DebugDay.override.value = first + 17
        }
        if (!intent.getBooleanExtra("qhSeedDemo", false)) return

        DemoSeed.passOnboarding(prefs, isDebug = true)
        val hifz: HifzRepository = koin.get()
        if (first != null) {
            DemoSeed.seed(hifz, isDebug = true, withKhatm = true, today = first + 17, ramadanFirstDay = first)
            seedTarawih(context, first)
        } else {
            DemoSeed.seed(hifz, isDebug = true, withKhatm = true)
        }
    }

    /** The epoch day of 1 Ramadan after the real today (the first day of the Hijri month 9). */
    private fun nextRamadanFirstDay(): Int {
        val from = maxOf(EpochDays.now(), LocalDate(2026, 12, 1).toEpochDays())
        for (day in from..from + 450) {
            val hijri = IcuHijriConverter.toHijri(day)
            if (hijri.month == 9 && hijri.day == 1) return day
        }
        return from + 70
    }

    /** Nights 1..17: one juz a night (the first night is the eve of 1 Ramadan), each with its range. */
    private fun seedTarawih(context: Context, firstDay: Int) {
        val store = TarawihStore.of(context)
        for (night in 1..17) {
            val juz = JuzIndex.range(night)
            store.save(firstDay + night - 1, juz.startSurah, juz.startAyah, juz.endSurah, juz.endAyah)
        }
    }
}
