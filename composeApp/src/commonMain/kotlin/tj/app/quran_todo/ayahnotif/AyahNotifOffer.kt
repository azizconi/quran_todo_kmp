package tj.app.quran_todo.ayahnotif

import tj.app.quran_todo.common.i18n.AppLanguage

/**
 * The one offer (plan §4): never in the onboarding, only to someone who came back on [MIN_OPEN_DAYS] different days, only right after they
 * finished reading or a lesson, never on the day the lesson reminder was asked about, and never again once answered ("Not now" too).
 * Only in a language whose notification texts a native speaker with religious knowledge has read ([NATIVE_REVIEWED]); someone who already
 * turned the notifications on keeps them.
 */
object AyahNotifOffer {
    const val MIN_OPEN_DAYS = 3

    /** Languages whose notification texts (title, channel, offer, actions) were read by a native speaker. tg, uz, tr wait for their review. */
    val NATIVE_REVIEWED: Set<AppLanguage> = setOf(AppLanguage.RU, AppLanguage.EN)

    fun shouldOffer(
        settings: AyahNotifSettings,
        offerAnswered: Boolean,
        openDays: Int,
        justFinished: Boolean,
        onboardingDone: Boolean,
        lessonReminderAskedToday: Boolean,
        language: AppLanguage,
    ): Boolean = language in NATIVE_REVIEWED && !settings.enabled && !offerAnswered && onboardingDone && justFinished &&
        !lessonReminderAskedToday && openDays >= MIN_OPEN_DAYS
}
