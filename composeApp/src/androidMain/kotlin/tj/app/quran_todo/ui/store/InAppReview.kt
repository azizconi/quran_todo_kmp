package tj.app.quran_todo.ui.store

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import com.google.android.play.core.review.ReviewManagerFactory
import com.google.android.play.core.ktx.launchReview
import com.google.android.play.core.ktx.requestReview
import java.util.concurrent.TimeUnit
import tj.app.quran_todo.common.analytics.AnalyticsEvents
import tj.app.quran_todo.common.analytics.AnalyticsParams
import tj.app.quran_todo.common.analytics.AppTelemetry

/**
 * The Google Play in-app review card (the stars and the review text in a sheet over the app).
 *
 * It is asked for at a happy moment ([ReviewMoment]): a finished lesson, a 7-day streak, a finished juz, the summary of Ramadan; the
 * rule is [ReviewRules] (lesson days, days since install, a quiet period after an ask and after an error).
 * Play has its own quota on top of this and may show nothing at all, so the app never tells the person a card is coming and
 * never waits for it. The "Rate the app" row of the settings keeps opening the store listing, which always works.
 */
object InAppReview {
    private const val TAG = "InAppReview"
    private const val PREFS_NAME = "store_prompts"
    private const val KEY_LESSON_DAYS = "review_lesson_days"
    private const val KEY_LAST_LESSON_DAY = "review_last_lesson_day"
    private const val KEY_LAST_ASKED_AT = "review_last_asked_at"

    private const val KEY_LAST_ERROR_AT = "review_last_error_at"

    /**
     * Counts the finished lesson (once per calendar day) and, when [ReviewRules] allow, asks Play for the review card.
     * Safe to call from a coroutine of the lesson screen: every failure is swallowed.
     */
    suspend fun onLessonFinished(context: Context) = onMoment(context, ReviewMoment.LESSON)

    /** True when the reading plan went from page [before] to page [after] over the end of a juz. */
    fun juzFinishedBetween(before: Int, after: Int): Boolean =
        after > before && (before.coerceAtLeast(1)..after.coerceAtMost(603)).any { page ->
            tj.app.quran_todo.common.mushaf.MushafPages.juzOf(page) != tj.app.quran_todo.common.mushaf.MushafPages.juzOf(page + 1)
        }

    /** The person was shown an error (a failed save, a failed download ...): no card for [ReviewRules.QUIET_AFTER_ERROR_MS]. */
    fun noteError(context: Context) {
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putLong(KEY_LAST_ERROR_AT, System.currentTimeMillis()).apply()
    }

    /**
     * A happy moment came (a finished lesson, a 7-day streak, a finished juz, the summary of Ramadan). Asks Play for the card when
     * [ReviewRules] allow it; never right after an error. Every failure is swallowed.
     */
    suspend fun onMoment(context: Context, moment: ReviewMoment) {
        val activity = context.findActivity() ?: return
        val prefs = activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        val today = TimeUnit.MILLISECONDS.toDays(now)

        var lessonDays = prefs.getInt(KEY_LESSON_DAYS, 0)
        if (moment == ReviewMoment.LESSON && prefs.getLong(KEY_LAST_LESSON_DAY, -1L) != today) {
            lessonDays += 1
            prefs.edit().putInt(KEY_LESSON_DAYS, lessonDays).putLong(KEY_LAST_LESSON_DAY, today).apply()
        }
        val allowed = ReviewRules.mayAsk(
            moment = moment,
            now = now,
            installedAt = installTime(activity),
            lastAskedAt = prefs.getLong(KEY_LAST_ASKED_AT, 0L),
            lastErrorAt = prefs.getLong(KEY_LAST_ERROR_AT, 0L),
            lessonDays = lessonDays,
        )
        if (!allowed) return

        try {
            val manager = ReviewManagerFactory.create(activity)
            val info = manager.requestReview()
            if (activity.isFinishing || activity.isDestroyed) return
            manager.launchReview(activity, info)
            prefs.edit().putLong(KEY_LAST_ASKED_AT, now).apply()
            AppTelemetry.logEvent(
                name = AnalyticsEvents.REVIEW_PROMPT_REQUESTED,
                params = mapOf(AnalyticsParams.LESSON_DAYS to lessonDays.toString(), AnalyticsParams.SOURCE to moment.analyticsName),
            )
        } catch (error: Exception) {
            // No Play Store, no Play services, an app not installed from Play: the card simply does not appear.
            Log.w(TAG, "The review card could not be requested", error)
        }
    }

    private fun installTime(context: Context): Long = try {
        context.packageManager.getPackageInfo(context.packageName, 0).firstInstallTime
    } catch (_: Exception) {
        0L
    }

}

internal tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
