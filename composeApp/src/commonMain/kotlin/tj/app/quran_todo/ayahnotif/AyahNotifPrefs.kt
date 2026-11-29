package tj.app.quran_todo.ayahnotif

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.random.Random
import tj.app.quran_todo.ui.platform.KeyValueStore

/**
 * What the ayah notifications remember, in a store of their own (`ayah_notif`; the shared `UiPrefs` stays as it is): the settings, the
 * history of the places shown, the seed of the person's order, the days the app was opened (for the one offer) and the answer to the offer.
 * Android: `SharedPreferencesStore`; iOS: UserDefaults. Not in the backup: losing it only restarts the order.
 */
class AyahNotifPrefs(private val store: KeyValueStore) {
    private val _settings = MutableStateFlow(readSettings())
    val settings: StateFlow<AyahNotifSettings> = _settings.asStateFlow()

    fun setEnabled(on: Boolean) = write { putBoolean(KEY_ENABLED, on) }
    fun setFrequency(value: AyahFrequency) = write { putString(KEY_FREQUENCY, value.analyticsName) }
    fun setSlot(value: AyahSlot) = write { putString(KEY_SLOT, value.analyticsName) }

    fun setHideOnLockScreen(on: Boolean) = write { putBoolean(KEY_HIDE_ON_LOCK, on) }

    private fun write(block: KeyValueStore.() -> Unit) {
        store.block()
        _settings.value = readSettings()
    }

    private fun readSettings() = AyahNotifSettings(
        enabled = store.getBoolean(KEY_ENABLED, false),
        frequency = AyahFrequency.entries.firstOrNull { it.analyticsName == store.getString(KEY_FREQUENCY, null) }
            ?: AyahFrequency.THREE_A_WEEK,
        slot = AyahSlot.entries.firstOrNull { it.analyticsName == store.getString(KEY_SLOT, null) } ?: AyahSlot.MORNING,
        hideOnLockScreen = store.getBoolean(KEY_HIDE_ON_LOCK, false),
    )

    // -- history and order ----------------------------------------------------------------------------------------------------

    fun history(): List<AyahShown> = AyahNotifHistory.decode(store.getString(KEY_HISTORY, null))

    fun setHistory(history: List<AyahShown>) = store.putString(KEY_HISTORY, AyahNotifHistory.encode(history))

    /** The seed of the person's order: made once, then kept. */
    fun seed(): Long {
        if (store.contains(KEY_SEED)) return store.getLong(KEY_SEED, 0L)
        val seed = Random.nextLong()
        store.putLong(KEY_SEED, seed)
        return seed
    }

    // -- the offer ------------------------------------------------------------------------------------------------------------

    /** Call when the app comes to the foreground: counts the distinct days the app was opened. */
    fun recordOpenDay(epochDay: Int) {
        if (store.getInt(KEY_LAST_OPEN_DAY, Int.MIN_VALUE) == epochDay) return
        store.putInt(KEY_LAST_OPEN_DAY, epochDay)
        store.putInt(KEY_OPEN_DAYS, openDays + 1)
    }

    val openDays: Int get() = store.getInt(KEY_OPEN_DAYS, 0)

    val offerAnswered: Boolean get() = store.getBoolean(KEY_OFFER_ANSWERED, false)

    fun markOfferAnswered() = store.putBoolean(KEY_OFFER_ANSWERED, true)

    // -- iOS: the delivered notifications already counted ------------------------------------------------------------------

    /** The day of the last delivered notification that analytics counted (iOS reads the delivered list at start). */
    var deliveredCountedUntil: Int
        get() = store.getInt(KEY_DELIVERED_UNTIL, Int.MIN_VALUE)
        set(value) = store.putInt(KEY_DELIVERED_UNTIL, value)

    companion object {
        const val PREFS_NAME = "ayah_notif"
        private const val KEY_ENABLED = "enabled"
        private const val KEY_FREQUENCY = "frequency"
        private const val KEY_SLOT = "slot"
        private const val KEY_HIDE_ON_LOCK = "hide_on_lock_screen"
        private const val KEY_HISTORY = "history"
        private const val KEY_SEED = "seed"
        private const val KEY_OPEN_DAYS = "open_days"
        private const val KEY_LAST_OPEN_DAY = "last_open_day"
        private const val KEY_OFFER_ANSWERED = "offer_answered"
        private const val KEY_DELIVERED_UNTIL = "delivered_until"
    }
}
