package tj.app.quran_todo.common.analytics

import tj.app.quran_todo.common.settings.SurahReaderPreferences

/**
 * `setting_changed{key, setting_value}` (docs/redesign/ANALYTICS_SCREENS_PLAN.md, 3.5): one event for every setting the person changes.
 *
 * Two rules keep it honest. It is written only when the value really changes ([logIfChanged] compares the old value with the new
 * one), and never while a backup is being restored or the app sets a value on its own ([quietly]; `applyTo` of the transfer
 * settings runs inside it). Keys and values come from [AnalyticsValues]: `on` / `off`, a word of a closed list or a small number as
 * text; never free text.
 */
object SettingTelemetry {
    private var quietDepth = 0

    /** Where the event goes; replaced by the unit test. */
    internal var sink: (name: String, params: Map<String, String>) -> Unit = { name, params -> AppTelemetry.logEvent(name, params) }

    /** Runs [block] without writing any `setting_changed` (a restore of a backup is not a choice made on the screen). */
    fun <T> quietly(block: () -> T): T {
        quietDepth++
        try {
            return block()
        } finally {
            quietDepth--
        }
    }

    internal val isQuiet: Boolean get() = quietDepth > 0

    fun onOff(on: Boolean): String = if (on) AnalyticsValues.ON else AnalyticsValues.OFF

    /** Writes the event for [key] with [value] unless the telemetry is quiet. */
    fun log(key: String, value: String) {
        if (isQuiet) return
        sink(AnalyticsEvents.SETTING_CHANGED, mapOf(AnalyticsParams.KEY to key, AnalyticsParams.SETTING_VALUE to value))
    }

    /** Writes the event only when [next] differs from [previous]. */
    fun <T> logIfChanged(key: String, previous: T, next: T, value: (T) -> String) {
        if (previous != next) log(key, value(next))
    }

    fun logIfChanged(key: String, previous: Boolean, next: Boolean) = logIfChanged(key, previous, next, ::onOff)

    /**
     * The three reader preferences that are settings of the person (`translation`, `highlight_ayah`, `autoplay`). The audio options
     * of the same object (speed, repeats, auto advance) have their own event, `audio_option_changed`.
     */
    fun logReaderPreferences(previous: SurahReaderPreferences, next: SurahReaderPreferences) {
        logIfChanged(AnalyticsValues.SETTING_KEY_TRANSLATION, previous.showTranslation, next.showTranslation)
        logIfChanged(AnalyticsValues.SETTING_KEY_HIGHLIGHT_AYAH, previous.highlightPlayingAyah, next.highlightPlayingAyah)
        logIfChanged(AnalyticsValues.SETTING_KEY_AUTOPLAY, previous.autoplayOnOpen, next.autoplayOnOpen)
    }
}
