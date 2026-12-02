package tj.app.quran_todo.common.analytics

import tj.app.quran_todo.ui.platform.KeyValueStore

/**
 * What the app knows about the person's set-up, as closed words. The caller (the Android root, the iOS start) reads it from the
 * preferences; [UsageSummary] adds what the ledger says.
 */
data class UsageContext(
    /** `AnalyticsValues.GOAL_*` / `GOALS_*` word of the goals in force. */
    val goals: String,
    /** `AnalyticsValues.SOURCE_TODAY` or `TAB_QURAN`: the tab that opens first. */
    val firstTab: String,
    val todayVisible: Boolean,
    /** The size of the translation text in sp. */
    val translationTextSizeSp: Int,
    /** `AnalyticsValues.ORIGIN_*`, or null when it is not known. */
    val translationOrigin: String?,
)

/**
 * The weekly summary of what the app is used for (owner request B, PHASE_5_PLAN 21-22): sets a few user properties from the
 * on-device [UsageLedger], at most once in [PERIOD_DAYS] days, and only while [consent] is true. Without consent nothing is computed,
 * nothing is sent and nothing is remembered, so the summary is due as soon as the person agrees.
 *
 * What goes out: `primary_use` (a word), `goals`, `first_tab`, `today_visible`, `text_size`, `translation_origin`, `audio_user`, the
 * `*_7d` buckets and `active_days_28d`. No counters, no ayah numbers, no ids, no text. [send] is [AppTelemetry.setUserProperty], which
 * has its own consent gate as a second line.
 */
class UsageSummary(
    private val ledger: UsageLedger,
    private val store: KeyValueStore,
    private val consent: () -> Boolean,
    private val today: () -> Int,
    private val send: (name: String, value: String?) -> Unit = AppTelemetry::setUserProperty,
) {
    /** Sends the summary when it is due and the person agreed ([contextOf] is not even called otherwise). True when it was sent. */
    fun runIfDue(contextOf: () -> UsageContext): Boolean {
        if (!consent()) return false
        val day = today()
        val last = store.getInt(KEY_LAST_DAY, 0)
        // A last day in the future means the clock went back: send again rather than wait for months.
        if (last in 1..day && day - last < PERIOD_DAYS) return false

        val context = contextOf()
        val month = ledger.totals(UsageLedger.KEEP_DAYS)
        val week = ledger.totals(PERIOD_DAYS)
        val values = LinkedHashMap<String, String?>()
        values[AnalyticsUserProps.PRIMARY_USE] = PrimaryUse.classify(month).analyticsName
        values[AnalyticsUserProps.GOALS] = context.goals
        values[AnalyticsUserProps.FIRST_TAB] = context.firstTab
        values[AnalyticsUserProps.TODAY_VISIBLE] = if (context.todayVisible) AnalyticsValues.YES else AnalyticsValues.NO
        values[AnalyticsUserProps.TEXT_SIZE] = AnalyticsBuckets.textSize(context.translationTextSizeSp)
        values[AnalyticsUserProps.TRANSLATION_ORIGIN] = context.translationOrigin
        values[AnalyticsUserProps.AUDIO_USER] = if (month.listeningSeconds > 0) AnalyticsValues.YES else AnalyticsValues.NO
        values[AnalyticsUserProps.READING_7D] = AnalyticsBuckets.count7d(week.reading)
        values[AnalyticsUserProps.LISTENING_7D] = AnalyticsBuckets.minutes7d(week.listeningSeconds)
        values[AnalyticsUserProps.MEANING_7D] = AnalyticsBuckets.count7d(week.meaning)
        values[AnalyticsUserProps.MEMORISING_7D] = AnalyticsBuckets.count7d(week.memorising)
        values[AnalyticsUserProps.ACTIVE_DAYS_28D] = AnalyticsBuckets.activeDays(month.activeDays)
        for ((name, value) in values) send(name, value)

        store.putInt(KEY_LAST_DAY, day)
        return true
    }

    companion object {
        const val PERIOD_DAYS = 7
        const val KEY_LAST_DAY = "usage_summary_last_day"
    }
}
