package tj.app.quran_todo.bridge

import kotlin.experimental.ExperimentalNativeApi
import kotlin.native.Platform
import org.koin.mp.KoinPlatform
import tj.app.quran_todo.debug.DemoSeed
import tj.app.quran_todo.hifz.HifzRepository
import tj.app.quran_todo.ui.platform.iosPrefs
import tj.app.quran_todo.ui.state.UiPrefs

/**
 * DEBUG ONLY (the Swift side calls it behind `#if DEBUG` and the launch argument `-qhSeedDemo`): passes the onboarding and fills a
 * fresh simulator with a believable history, so a screenshot of the plan, the progress, the drill, the quiz and the analytics has
 * something to show. The data lives in the shared [DemoSeed]; both functions do nothing in a release binary.
 */
@OptIn(ExperimentalNativeApi::class)
object IosDebugSeed {
    /** Marks the onboarding as passed. Call before `IosStartup.resolveGate()`. */
    fun passOnboarding() {
        DemoSeed.passOnboarding(iosPrefs(UiPrefs.PREFS_NAME), Platform.isDebugBinary)
    }

    /** See [DemoSeed.seed]. [withKhatm] adds a reading plan too. Skips when a plan already exists. */
    suspend fun seed(withKhatm: Boolean) {
        if (!Platform.isDebugBinary) return
        val hifz: HifzRepository = KoinPlatform.getKoin().get()
        DemoSeed.seed(hifz, isDebug = true, withKhatm = withKhatm)
    }
}
