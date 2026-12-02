package tj.app.quran_todo.common.analytics

expect object AppTelemetry {
    fun initialize()
    /** The person's analytics choice: collection starts or stops at once. */
    fun setEnabled(enabled: Boolean)
    fun logScreen(screenName: String, params: Map<String, String> = emptyMap())
    fun logEvent(name: String, params: Map<String, String> = emptyMap())

    /** The app came to the front / went to the background: drives `screen_time` (call through [AppSessionTelemetry]). */
    fun appForeground()
    fun appBackground()

    /**
     * Sets (or, with a null [value], clears) a user property: a state of the person such as the app language, attached by the
     * analytics SDK to every later event. Goes through the same consent gate as the events; names and values come from
     * [AnalyticsUserProps] and [AnalyticsValues], never free text.
     */
    fun setUserProperty(name: String, value: String?)
    fun logError(
        throwable: Throwable,
        context: String? = null,
        params: Map<String, String> = emptyMap(),
    )
}
