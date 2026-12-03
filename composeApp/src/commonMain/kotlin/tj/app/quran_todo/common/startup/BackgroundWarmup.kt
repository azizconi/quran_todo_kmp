package tj.app.quran_todo.common.startup

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.IO
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import tj.app.quran_todo.common.i18n.LanguageStorage
import tj.app.quran_todo.data.translation.BundledTranslations
import tj.app.quran_todo.data.translation.TranslationChoice
import tj.app.quran_todo.ui.state.HomeViewModel
import kotlin.concurrent.Volatile

/**
 * What loads after the first screen is drawn (docs/redesign/STARTUP_LOADING_PLAN.md, level P2): one queue on one thread, one task after
 * another, so the work never competes with the screen or with itself. Start it once, after the first frame; it waits [START_DELAY_MS]
 * more. No screen waits for it: a screen that needs the data sooner asks for it itself (`HomeViewModel.ensureFullQuran`), and the
 * same work is never done twice.
 *
 * Order: 1) the chosen bundled translation (the reader finds it ready), 2) the whole Quran in memory (search, feed, quiz, similar ayahs,
 * the old "listen" lists). The stores that `QuranTodoApplication.warmUpStores` opens stay where they are: the first screen needs them.
 */
object BackgroundWarmup {
    @Volatile
    private var started = false

    @OptIn(ExperimentalCoroutinesApi::class)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO.limitedParallelism(1))

    /** Starts the queue once; later calls do nothing. [home] is the shared home view model that loads the whole Quran. */
    fun start(home: HomeViewModel, delayMs: Long = START_DELAY_MS) {
        if (started) return
        started = true
        scope.launch {
            delay(delayMs)
            StartupTiming.mark { "warmup queue starts" }
            run("chosen translation") { warmTranslation() }
            run("whole Quran") { home.awaitFullQuran() }
            StartupTiming.mark { "warmup queue done" }
        }
    }

    private suspend fun run(name: String, task: suspend () -> Unit) {
        try {
            StartupTiming.mark { "warmup: $name" }
            task()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            // A warm-up only saves time later: the screen that needs the data loads it itself.
            StartupTiming.mark { "warmup failed: $name: ${error.message}" }
        }
    }

    /** Unpacks the edition chosen for the language of the app, if it is bundled; the reader then finds it in memory. */
    private suspend fun warmTranslation() {
        val language = LanguageStorage.getSavedLanguage() ?: LanguageStorage.getDeviceLanguage()
        val key = TranslationChoice.selection.editionFor(language).key
        val bundled = BundledTranslations.shared
        bundled.ensureLoaded()
        if (bundled.has(key)) withContext(Dispatchers.Default) { bundled.surah(key, 1) }
    }

    private const val START_DELAY_MS = 1_000L
}
