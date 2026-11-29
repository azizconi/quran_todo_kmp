package tj.app.quran_todo.ayahnotif

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.koin.mp.KoinPlatform
import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.hifz.EpochDays
import tj.app.quran_todo.season.SeasonPrefs
import tj.app.quran_todo.ui.reminder.ReminderPlanner

/**
 * What Swift needs of the ayah notifications (plan §7, §9): the settings, the words, the one offer, "Show an example", and the analytics of
 * a tap. Every change plans the notifications again through the reminder planner (`IosReminderPlanner.sync`).
 */
object IosAyahNotif {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val prefs: AyahNotifPrefs get() = IosAyahNotifPlanner.prefs

    fun words(language: AppLanguage): AyahNotifCopy = ayahNotifCopy(language)

    val enabled: Boolean get() = prefs.settings.value.enabled

    /** 0 = three times a week, 1 = every day (the order of [AyahFrequency]). */
    val frequencyIndex: Int get() = AyahFrequency.entries.indexOf(prefs.settings.value.frequency)

    /** 0 = morning, 1 = evening (the order of [AyahSlot]). */
    val slotIndex: Int get() = AyahSlot.entries.indexOf(prefs.settings.value.slot)

    fun frequencyTitles(language: AppLanguage): List<String> = AyahFrequency.entries.map(words(language)::frequency)

    fun slotTitles(language: AppLanguage): List<String> {
        val afterFajr = AyahNotifPlanning.morningFollowsFajr(runCatching { KoinPlatform.getKoin().get<SeasonPrefs>() }.getOrNull())
        return AyahSlot.entries.map { words(language).slot(it, afterFajr) }
    }

    /** Turn on only after the permission was granted (Swift asks it first). */
    fun setEnabled(on: Boolean) = change { prefs.setEnabled(on) }

    fun setFrequencyIndex(index: Int) = change { AyahFrequency.entries.getOrNull(index)?.let(prefs::setFrequency) }

    /** "Hide the ayah on the lock screen" (off by default). */
    val hideOnLockScreen: Boolean get() = prefs.settings.value.hideOnLockScreen

    fun setHideOnLockScreen(on: Boolean) = change { prefs.setHideOnLockScreen(on) }

    fun setSlotIndex(index: Int) = change { AyahSlot.entries.getOrNull(index)?.let(prefs::setSlot) }

    private fun change(block: () -> Unit) {
        block()
        AyahNotifAnalytics.settingsChanged(prefs.settings.value)
        replan()
    }

    fun replan() {
        runCatching { KoinPlatform.getKoin().get<ReminderPlanner>().sync() }
    }

    /** A notification in three seconds with the next place of the person's order. [done] gets false when notifications are not allowed. */
    fun showSample(done: (Boolean) -> Unit) {
        scope.launch { done(runCatching { IosAyahNotifPlanner.scheduleSample() }.getOrDefault(false)) }
    }

    // -- the offer (plan §9.2) --------------------------------------------------------------------------------------------------

    /** Call when the app comes to the foreground. */
    fun recordOpenDay() = prefs.recordOpenDay(EpochDays.now())

    fun shouldOffer(justFinished: Boolean, onboardingDone: Boolean, lessonReminderAskedToday: Boolean): Boolean =
        AyahNotifOffer.shouldOffer(
            prefs.settings.value, prefs.offerAnswered, prefs.openDays, justFinished, onboardingDone, lessonReminderAskedToday,
            language = IosAyahNotifPlanner.currentLanguage(),
        )

    fun offerShown() = AyahNotifAnalytics.offer(AyahNotifAnalytics.ANSWER_SHOWN)

    /** The answer: [yes] with the permission granted turns the notifications on with the defaults. */
    fun answerOffer(yes: Boolean) {
        prefs.markOfferAnswered()
        AyahNotifAnalytics.offer(if (yes) AyahNotifAnalytics.ANSWER_YES else AyahNotifAnalytics.ANSWER_NO)
        if (yes) setEnabled(true)
    }

    // -- a tap (NotificationRouter) -------------------------------------------------------------------------------------------

    fun opened(theme: String?, action: String) = AyahNotifAnalytics.opened(AyahNotifAnalytics.themeOf(theme), action)

    val actionTap: String get() = AyahNotifAnalytics.ACTION_TAP
    val actionRead: String get() = AyahNotifAnalytics.ACTION_READ
    val actionShare: String get() = AyahNotifAnalytics.ACTION_SHARE
}
