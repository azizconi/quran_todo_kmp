package tj.app.quran_todo.common.voice

import tj.app.quran_todo.ui.state.UiPrefs

/** Where [VoiceAllowance] keeps its counter: the epoch day of the last use and how many uses that day had. */
internal interface VoiceAllowanceStore {
    var day: Long
    var count: Int
}

/**
 * The free daily uses of "Check yourself by voice" (UX26, decision 15.2a of the iOS plan): [perDay] uses a day without Hifz+; the
 * counter starts again on the next day. It only counts: whether the person has Hifz+ is decided where the voice check starts.
 * "Recite aloud" in the lesson shares this allowance.
 *
 * The day is an epoch day (days since 1970-01-01, local time), given by the caller so that the class stays pure. The counter lives in
 * [UiPrefs] (`voiceCheckDay`, `voiceCheckCount`). A clock moved back does not give a new day: only a later day resets the count.
 */
class VoiceAllowance private constructor(private val store: VoiceAllowanceStore, private val perDay: Int) {
    constructor(prefs: UiPrefs, perDay: Int = 1) : this(UiPrefsStore(prefs), perDay)

    /** How many free uses are left on [today]. */
    fun remaining(today: Long): Int {
        if (today > store.day) return perDay.coerceAtLeast(0)
        return (perDay - store.count).coerceAtLeast(0)
    }

    fun canUse(today: Long): Boolean = remaining(today) > 0

    /** Counts one use on [today]. */
    fun use(today: Long) {
        if (today > store.day) {
            store.day = today
            store.count = 1
        } else {
            store.count = store.count + 1
        }
    }

    internal companion object {
        /** For tests: the counter in memory instead of [UiPrefs] (which needs the platform storage). */
        fun forTest(store: VoiceAllowanceStore, perDay: Int) = VoiceAllowance(store, perDay)
    }
}

private class UiPrefsStore(private val prefs: UiPrefs) : VoiceAllowanceStore {
    override var day: Long
        get() = prefs.voiceCheckDay
        set(value) { prefs.voiceCheckDay = value }
    override var count: Int
        get() = prefs.voiceCheckCount
        set(value) { prefs.voiceCheckCount = value }
}
