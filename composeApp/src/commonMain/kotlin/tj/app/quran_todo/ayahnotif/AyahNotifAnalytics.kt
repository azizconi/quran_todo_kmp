package tj.app.quran_todo.ayahnotif

import tj.app.quran_todo.common.analytics.AppTelemetry

/**
 * The analytics of the ayah notifications (plan §6), through [AppTelemetry] and so only with the person's consent. Only closed values: the
 * theme, the frequency, the slot, the action; never the place or the text. To be moved into `AnalyticsCatalog.kt` after the merge.
 */
object AyahNotifAnalytics {
    const val ENABLED = "ayah_notif_enabled"
    const val DISABLED = "ayah_notif_disabled"
    const val SHOWN = "ayah_notif_shown"
    const val OPENED = "ayah_notif_opened"
    const val OFFER = "ayah_notif_offer"

    const val PARAM_FREQUENCY = "frequency"
    const val PARAM_SLOT = "slot"
    const val PARAM_THEME = "theme"
    const val PARAM_ACTION = "action"
    const val PARAM_ANSWER = "answer"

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
