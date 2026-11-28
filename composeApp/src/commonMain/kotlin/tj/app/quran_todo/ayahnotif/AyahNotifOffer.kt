package tj.app.quran_todo.ayahnotif

/**
 * The one offer (plan §4): never in the onboarding, only to someone who came back on [MIN_OPEN_DAYS] different days, only right after they
 * finished reading or a lesson, never on the day the lesson reminder was asked about, and never again once answered ("Not now" too).
 */
object AyahNotifOffer {
    const val MIN_OPEN_DAYS = 3

    fun shouldOffer(
        settings: AyahNotifSettings,
        offerAnswered: Boolean,
        openDays: Int,
        justFinished: Boolean,
        onboardingDone: Boolean,
        lessonReminderAskedToday: Boolean,
    ): Boolean = !settings.enabled && !offerAnswered && onboardingDone && justFinished && !lessonReminderAskedToday &&
        openDays >= MIN_OPEN_DAYS
}
