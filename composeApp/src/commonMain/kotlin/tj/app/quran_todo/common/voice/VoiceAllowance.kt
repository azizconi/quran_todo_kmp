package tj.app.quran_todo.common.voice

import tj.app.quran_todo.ui.state.UiPrefs

/**
 * The free daily uses of "Check yourself by voice" (UX26, decision 15.2a of the iOS plan): [perDay] uses a day without Hifz+; the
 * counter starts again on the next day. It only counts: whether the person has Hifz+ is decided where the voice check starts.
 * "Recite aloud" in the lesson shares this allowance.
 *
 * The day is an epoch day (days since 1970-01-01, local time), given by the caller so that the class stays pure. The counter lives in
 * [UiPrefs] (`voiceCheckDay`, `voiceCheckCount`). A clock moved back does not give a new day: only a later day resets the count.
 */
class VoiceAllowance(private val prefs: UiPrefs, private val perDay: Int = 1) {
    /** How many free uses are left on [today]. */
    fun remaining(today: Long): Int {
        if (today > prefs.voiceCheckDay) return perDay.coerceAtLeast(0)
        return (perDay - prefs.voiceCheckCount).coerceAtLeast(0)
    }

    fun canUse(today: Long): Boolean = remaining(today) > 0

    /** Counts one use on [today]. */
    fun use(today: Long) {
        if (today > prefs.voiceCheckDay) {
            prefs.voiceCheckDay = today
            prefs.voiceCheckCount = 1
        } else {
            prefs.voiceCheckCount = prefs.voiceCheckCount + 1
        }
    }
}
