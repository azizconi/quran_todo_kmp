package tj.app.quran_todo.ayahnotif

import tj.app.quran_todo.common.analytics.AnalyticsEvents
import tj.app.quran_todo.common.analytics.AnalyticsParams
import tj.app.quran_todo.common.analytics.AppTelemetry

/**
 * The analytics of the ayah notifications (plan §6), through [AppTelemetry] and so only with the person's consent. Only closed values: the
 * theme, the frequency, the slot, the action; never the place or the text. The names live in `AnalyticsCatalog.kt`.
 */
object AyahNotifAnalytics {
    val ENABLED = AnalyticsEvents.AYAH_NOTIF_ENABLED
    val DISABLED = AnalyticsEvents.AYAH_NOTIF_DISABLED
    val SHOWN = AnalyticsEvents.AYAH_NOTIF_SHOWN
    val OPENED = AnalyticsEvents.AYAH_NOTIF_OPENED
    val OFFER = AnalyticsEvents.AYAH_NOTIF_OFFER

    val PARAM_FREQUENCY = AnalyticsParams.FREQUENCY
    val PARAM_SLOT = AnalyticsParams.SLOT
    val PARAM_THEME = AnalyticsParams.AYAH_THEME
    val PARAM_ACTION = AnalyticsParams.ACTION
    val PARAM_ANSWER = AnalyticsParams.ANSWER

    const val ACTION_TAP = "tap"
    const val ACTION_READ = "read"
    const val ACTION_SHARE = "share"

    const val ANSWER_SHOWN = "shown"
    const val ANSWER_YES = "yes"
    const val ANSWER_NO = "no"

    fun settingsChanged(settings: AyahNotifSettings) {
        if (settings.enabled) {
            AppTelemetry.logEvent(
                ENABLED,
                mapOf(PARAM_FREQUENCY to settings.frequency.analyticsName, PARAM_SLOT to settings.slot.analyticsName),
            )
        } else {
            AppTelemetry.logEvent(DISABLED)
        }
    }

    fun shown(theme: AyahTheme) = AppTelemetry.logEvent(SHOWN, mapOf(PARAM_THEME to theme.analyticsName))

    fun opened(theme: AyahTheme?, action: String) = AppTelemetry.logEvent(
        OPENED,
        buildMap {
            theme?.let { put(PARAM_THEME, it.analyticsName) }
            put(PARAM_ACTION, action)
        },
    )

    fun offer(answer: String) = AppTelemetry.logEvent(OFFER, mapOf(PARAM_ANSWER to answer))

    fun themeOf(name: String?): AyahTheme? = AyahTheme.entries.firstOrNull { it.analyticsName == name }
}
