package tj.app.quran_todo.ui.store

/** The happy moments at which the app may ask for the store's "rate the app" card. [analyticsName] is the `source` of `review_prompt_requested`. */
enum class ReviewMoment(val analyticsName: String) {
    /** A lesson was finished (needs lessons on [ReviewRules.MIN_LESSON_DAYS] different days). */
    LESSON("lesson"),

    /** The streak reached 7 days in a row. */
    STREAK_7("streak_7"),

    /** A juz of the khatm was finished. */
    JUZ_DONE("juz_done"),

    /** The summary of Ramadan was opened. */
    RAMADAN_SUMMARY("ramadan_summary"),
}

/**
 * The rule of when the card may be asked for, the same on both platforms (each platform keeps the numbers; this decides).
 * Never earlier than [MIN_DAYS_SINCE_INSTALL] days after install, never twice within [ASK_AGAIN_DAYS] days, never within
 * [QUIET_AFTER_ERROR_MS] after an error was shown to the person, and a lesson needs [MIN_LESSON_DAYS] lesson days first.
 */
object ReviewRules {
    const val MIN_LESSON_DAYS = 3
    const val MIN_DAYS_SINCE_INSTALL = 3L
    const val ASK_AGAIN_DAYS = 90L
    const val QUIET_AFTER_ERROR_MS = 30L * 60 * 1000
    private const val DAY_MS = 86_400_000L

    /**
     * True when the card may be asked for at [moment]. [lessonDays] is the number of days with a finished lesson; [installedAt],
     * [lastAskedAt] and [lastErrorAt] are epoch milliseconds (0 = never).
     */
    fun mayAsk(moment: ReviewMoment, now: Long, installedAt: Long, lastAskedAt: Long, lastErrorAt: Long, lessonDays: Int): Boolean {
        if (moment == ReviewMoment.LESSON && lessonDays < MIN_LESSON_DAYS) return false
        if ((now - installedAt) / DAY_MS < MIN_DAYS_SINCE_INSTALL) return false
        if (lastAskedAt > 0L && (now - lastAskedAt) / DAY_MS < ASK_AGAIN_DAYS) return false
        if (lastErrorAt > 0L && now - lastErrorAt in 0 until QUIET_AFTER_ERROR_MS) return false
        return true
    }
}

/**
 * The store's "rate the app" card, asked for at a happy moment: on the summary of a finished lesson, at a 7-day streak, at a finished
 * juz of the khatm and at the summary of Ramadan ([ReviewMoment]). The UI calls [onMoment] (or [onLessonFinished]) when the moment has
 * come and [noteError] whenever it shows an error to the person (a toast of a failed save ...): the card stays away for a while after that.
 *
 * Android: Google Play in-app review (`InAppReview`, needs the activity). iOS (S2): `AppStore.requestReview(in:)` /
 * `SKStoreReviewController.requestReview(in:)` from the active scene. Both decide by [ReviewRules]; the platform may show nothing,
 * so the app never waits for it.
 */
interface ReviewPrompt {
    /** A lesson was finished: counts it and, when the conditions hold, asks the store for its card. Every failure is swallowed. */
    suspend fun onLessonFinished()

    /** One of the happy moments came ([ReviewMoment.LESSON] is the same as [onLessonFinished]). Every failure is swallowed. */
    suspend fun onMoment(moment: ReviewMoment) {
        if (moment == ReviewMoment.LESSON) onLessonFinished()
    }

    /** The person was shown an error: no card for [ReviewRules.QUIET_AFTER_ERROR_MS]. */
    fun noteError() = Unit
}

/** Does nothing: tests, previews and a platform without a card. */
object NoReviewPrompt : ReviewPrompt {
    override suspend fun onLessonFinished() = Unit
}
