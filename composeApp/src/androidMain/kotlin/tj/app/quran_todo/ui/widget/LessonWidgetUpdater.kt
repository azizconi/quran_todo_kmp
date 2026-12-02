package tj.app.quran_todo.ui.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.updateAll
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import org.koin.mp.KoinPlatform
import tj.app.quran_todo.common.analytics.AppTelemetry
import tj.app.quran_todo.hifz.EpochDayTicker
import tj.app.quran_todo.hifz.EpochDays
import tj.app.quran_todo.hifz.HifzRepository
import tj.app.quran_todo.ui.home.LessonCardBuilder
import tj.app.quran_todo.ui.home.LessonCardUi

/**
 * When the "Lesson of the day" widget is redrawn (task F5b), with no polling at all:
 *
 * - **A change of what it shows.** [start] (called once by the application) subscribes to the lesson and the streak of the day in the
 *   app process, the same flows the home screen reads. The card is built again on every change and the widget is redrawn only when the
 *   card or the streak differ from the last one - a grade of a passage, a new lesson, a pause, a plan, a day that turned.
 * - **Midnight.** One `AlarmManager` alarm just after midnight redraws the widget for the new day and plans the next one. It does not wake
 *   the phone; a phone that sleeps through midnight redraws at the first wake.
 * - **The clock.** [LessonWidgetSystemReceiver] moves the alarm and redraws after `TIME_SET`, `TIMEZONE_CHANGED`, a reboot, an update of
 *   the app and a change of language.
 * - **The language of the app**, when the person changes it ([refresh]).
 *
 * Nothing runs while no widget is on a home screen: [refresh] looks for widgets first, and the alarm is cancelled with the last one.
 */
internal object LessonWidgetUpdater {
    const val ACTION_MIDNIGHT = "tj.app.quran_todo.widget.MIDNIGHT"

    private const val REQUEST_MIDNIGHT = 9120
    private const val REQUEST_MIDNIGHT_WINDOW = 9121
    const val EXTRA_PLANNED_AT = "tj.app.quran_todo.widget.PLANNED_AT"
    private const val WINDOW_MILLIS = 10L * 60L * 1000L
    private const val STATE_PREFS = "widget_alarm_state"
    private const val KEY_LAST_CLAIMED = "last_claimed_planned_at"

    /** The redraw comes a few seconds after midnight, so the clock of the day has surely turned. */
    private const val MIDNIGHT_SLACK_MS = 5_000L

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var started = false

    /** Starts the subscription in this process (once). Koin must be running. */
    @Synchronized
    fun start(context: Context) {
        if (started) return
        started = true
        val app = context.applicationContext
        ReadingWidgetUpdater.start(app)
        scope.launch {
            try {
                val koin = KoinPlatform.getKoin()
                observe(koin.get<HifzRepository>(), koin.get<EpochDayTicker>().day)
                    .collect { refresh(app) }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                AppTelemetry.logError(throwable = error, context = "widget_observe_failed")
            }
        }
    }

    /** The values that the widget shows change: one value per change, none for a repeat. */
    @OptIn(ExperimentalCoroutinesApi::class)
    fun observe(hifz: HifzRepository, day: Flow<Int>): Flow<Pair<LessonCardUi, Int>> =
        day.distinctUntilChanged().flatMapLatest { today ->
            combine(hifz.lesson(today), hifz.streak(today)) { lesson, streak ->
                // The names of the surahs do not matter for "did it change": the card is compared as it is.
                LessonCardBuilder.build(lesson) { "$it" } to streak
            }
        }
            .distinctUntilChanged()
            .catch { error ->
                AppTelemetry.logError(throwable = error, context = "widget_flow_failed")
            }

    /** Redraws every widget of the app; does nothing when there is none. */
    suspend fun refresh(context: Context) {
        val app = context.applicationContext
        // The reading widgets (parity P7.3) follow the day and the language with the lesson widget.
        ReadingWidgetUpdater.refresh(app)
        if (GlanceAppWidgetManager(app).getGlanceIds(LessonWidget::class.java).isEmpty()) return
        LessonWidget().updateAll(app)
    }

    /** Whether the lesson widget is on a home screen (the answer of the system, no coroutine needed). */
    fun lessonWidgetInstalled(context: Context): Boolean {
        val app = context.applicationContext
        return android.appwidget.AppWidgetManager.getInstance(app)
            .getAppWidgetIds(android.content.ComponentName(app, LessonWidgetReceiver::class.java)).isNotEmpty()
    }

    /** Plans the alarm for the first seconds of the next day, replacing the earlier one. Returns the planned moment. */
    fun scheduleMidnight(context: Context, now: Long = System.currentTimeMillis(), zone: TimeZone = TimeZone.currentSystemDefault()): Long {
        val at = now + EpochDays.millisUntilNextMidnight(Instant.fromEpochMilliseconds(now), zone) + MIDNIGHT_SLACK_MS
        val alarms = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return at
        // Two copies of the same moment, the first to arrive is taken ([claim]), like the lesson reminder (ReminderAlarms): `setWindow` is on
        // time while the phone is awake, `setAndAllowWhileIdle` comes in Doze.
        val window = pending(context, REQUEST_MIDNIGHT_WINDOW, PendingIntent.FLAG_UPDATE_CURRENT, at) ?: return at
        val idle = pending(context, REQUEST_MIDNIGHT, PendingIntent.FLAG_UPDATE_CURRENT, at) ?: return at
        alarms.setWindow(AlarmManager.RTC, at, WINDOW_MILLIS, window)
        alarms.setAndAllowWhileIdle(AlarmManager.RTC, at, idle)
        return at
    }

    fun cancelMidnight(context: Context) {
        val alarms = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        listOf(REQUEST_MIDNIGHT, REQUEST_MIDNIGHT_WINDOW).forEach { request ->
            val pending = pending(context, request, PendingIntent.FLAG_NO_CREATE, null) ?: return@forEach
            alarms.cancel(pending)
            pending.cancel()
        }
    }

    /** True for the first of the two copies of the midnight alarm (the same planned moment); written at once, the process may end right after. */
    fun claim(context: Context, intent: Intent): Boolean {
        val planned = intent.getLongExtra(EXTRA_PLANNED_AT, 0L)
        if (planned == 0L) return true
        val prefs = context.getSharedPreferences(STATE_PREFS, Context.MODE_PRIVATE)
        if (planned == prefs.getLong(KEY_LAST_CLAIMED, 0L)) return false
        prefs.edit().putLong(KEY_LAST_CLAIMED, planned).commit()
        return true
    }

    private fun pending(context: Context, request: Int, flag: Int, plannedAt: Long?): PendingIntent? = PendingIntent.getBroadcast(
        context,
        request,
        Intent(context, LessonWidgetSystemReceiver::class.java).setAction(ACTION_MIDNIGHT).also {
            if (plannedAt != null) it.putExtra(EXTRA_PLANNED_AT, plannedAt)
        },
        flag or PendingIntent.FLAG_IMMUTABLE,
    )

    /** Whether any widget of the app is on a home screen. */
    suspend fun hasWidgets(context: Context): Boolean =
        GlanceAppWidgetManager(context.applicationContext).getGlanceIds(LessonWidget::class.java).isNotEmpty() ||
            ReadingWidgetUpdater.hasWidgets(context)
}

/**
 * Redraws the widget and plans the midnight alarm again after what the alarm does not survive or follow on its own (reboot, update of the
 * app, clock, time zone, language) and when the midnight alarm itself arrives. `exported="false"`: the system delivers its protected
 * broadcasts to it, and no other app can address it.
 */
class LessonWidgetSystemReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        val app = context.applicationContext
        // The midnight alarm is set twice; the second copy of the same moment is dropped.
        if (action == LessonWidgetUpdater.ACTION_MIDNIGHT && !LessonWidgetUpdater.claim(app, intent)) return
        val pending = goAsync()
        scope.launch {
            try {
                withTimeout(WORK_TIMEOUT_MS) {
                    if (LessonWidgetUpdater.hasWidgets(app)) {
                        // The next midnight first, so nothing that goes wrong while drawing can lose the following days.
                        LessonWidgetUpdater.scheduleMidnight(app)
                        LessonWidgetUpdater.refresh(app)
                    } else {
                        LessonWidgetUpdater.cancelMidnight(app)
                    }
                }
            } catch (_: TimeoutCancellationException) {
                AppTelemetry.logEvent("widget_receiver_timeout")
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                AppTelemetry.logError(throwable = error, context = "widget_receiver_failed:$action")
            } finally {
                pending.finish()
            }
        }
    }

    private companion object {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        const val WORK_TIMEOUT_MS = 8_000L
    }
}
