package tj.app.quran_todo.ui.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.updateAll
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.koin.mp.KoinPlatform
import tj.app.quran_todo.common.analytics.AppTelemetry
import tj.app.quran_todo.ui.state.UiPrefs

/**
 * When the reading widgets ("Continue reading", "Ayah of the day") are redrawn (parity P7.3), with no polling:
 *
 * - **The reading place changes.** [start] (called with the lesson widget's, once per process) subscribes to `UiPrefs.readingPlace`, the one
 *   saved place of the reader, the feed and the mushaf, and redraws on every change.
 * - **The day turns.** The ayah of the day changes at midnight: the inexact midnight alarm of [LessonWidgetUpdater] redraws all widgets of
 *   the app, these ones too ([refresh] is called from [LessonWidgetUpdater.refresh]). The language of the app does the same.
 */
internal object ReadingWidgetUpdater {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var started = false

    @Synchronized
    fun start(context: Context) {
        if (started) return
        started = true
        val app = context.applicationContext
        scope.launch {
            try {
                KoinPlatform.getKoin().get<UiPrefs>().readingPlace.collect { refresh(app) }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                AppTelemetry.logError(throwable = error, context = "reading_widget_observe_failed")
            }
        }
    }

    /** Redraws every reading widget of the app; does nothing when there is none. */
    suspend fun refresh(context: Context) {
        val app = context.applicationContext
        val manager = GlanceAppWidgetManager(app)
        if (manager.getGlanceIds(ContinueReadingWidget::class.java).isNotEmpty()) ContinueReadingWidget().updateAll(app)
        if (manager.getGlanceIds(AyahOfDayWidget::class.java).isNotEmpty()) AyahOfDayWidget().updateAll(app)
    }

    /** Whether any reading widget is on a home screen (the answer of the system, no coroutine needed). */
    fun anyInstalled(context: Context): Boolean {
        val app = context.applicationContext
        val manager = AppWidgetManager.getInstance(app)
        return listOf(ContinueReadingWidgetReceiver::class.java, AyahOfDayWidgetReceiver::class.java).any {
            manager.getAppWidgetIds(ComponentName(app, it)).isNotEmpty()
        }
    }

    suspend fun hasWidgets(context: Context): Boolean = anyInstalled(context)
}
