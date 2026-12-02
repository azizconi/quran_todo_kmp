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

    /** The person read (the reader or the mushaf, [ReadingReview.MIN_SECONDS] or more) and left the pages. */
    READING("reading"),
}

/**
 * The rule of when the card may be asked for, the same on both platforms (each platform keeps the numbers; this decides).
 * Never earlier than [MIN_DAYS_SINCE_INSTALL] days after install, never twice within [ASK_AGAIN_DAYS] days (neither applies to
 * [ReviewMoment.READING]), never within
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
        // Owner decision 2026-12-02: the card comes right after reading, from the first days on (the store's own quota still holds).
        // Owner decision 2026-12-02 (same day): after every reading, no gap of our own; only the store's quota limits it.
        if (moment != ReviewMoment.READING && (now - installedAt) / DAY_MS < MIN_DAYS_SINCE_INSTALL) return false
        if (moment != ReviewMoment.READING && lastAskedAt > 0L && (now - lastAskedAt) / DAY_MS < ASK_AGAIN_DAYS) return false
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

/**
 * The end of reading: the reader and the mushaf call [onVisitStarted] when their view model is made and [onVisitFinished] from
 * `onCleared()`. When the last open visit ends (the person left the pages, not a switch between the reader and the mushaf, which
 * makes the new screen before the old one is cleared) and the visits together lasted [MIN_SECONDS] or more, [listener] is called.
 * The platform sets [listener] and asks for the card with [ReviewMoment.READING] after a short wait, re-checking [isReading].
 * Main thread only.
 */
object ReadingReview {
    const val MIN_SECONDS = 30L

    private var open = 0
    private var seconds = 0L

    var listener: (() -> Unit)? = null

    /** A reader or a mushaf is open (a new one may have replaced the one that just closed). */
    val isReading: Boolean get() = open > 0

    fun onVisitStarted() {
        open++
    }

    /** A visit ended after [shownSeconds] seconds in the foreground. */
    fun onVisitFinished(shownSeconds: Long) {
        open = (open - 1).coerceAtLeast(0)
        seconds += shownSeconds
        if (open > 0) return
        val total = seconds
        seconds = 0L
        if (total >= MIN_SECONDS) listener?.invoke()
    }
}
