package tj.app.quran_todo.ui.playback

import android.content.Context
import android.content.SharedPreferences

/** Where [PlaybackKillTracker] keeps its three numbers; a plain map in the tests, `SharedPreferences` in the app. */
interface KillFlagStore {
    /** The time sound started to be wanted ("playing since T"), or 0 when it is not. */
    var playingSince: Long

    /** The system killed the playback and the person has not yet been told what to do about it. */
    var cardPending: Boolean

    /** How many times the card has been shown, in all. */
    var cardShown: Int
}

/**
 * UX26-J: «Звук при выключенном экране», taught at the event.
 *
 * While audio runs the tracker keeps a flag, "playing since T" ([KillFlagStore.playingSince]). The flag is cleared when the audio stops
 * for any reason that the app knows: a pause by the person, a stop, the end of the queue, a sleep timer, a call. If a new process starts
 * and finds the flag still set, nobody stopped the audio: the system killed the app (a battery saver on Xiaomi, Huawei, Oppo, Vivo, some
 * Samsung) and [onProcessStart] raises [KillFlagStore.cardPending]. The card is then shown on the next open of the reader, only while
 * the app is not exempt from battery optimization ([shouldShowCard]), and at most [MaxCardShows] times in all.
 *
 * The class knows nothing of Android but the store, so it is tested without a phone.
 */
class PlaybackKillTracker(
    private val store: KillFlagStore,
    private val now: () -> Long,
) {
    private var checked = false

    /** The audio runs (playing, preparing, or in the silence between two ayahs) or it does not. Call it on every change. */
    fun onSound(running: Boolean) {
        if (running) {
            if (store.playingSince == 0L) store.playingSince = now().coerceAtLeast(1L)
        } else {
            store.playingSince = 0L
        }
    }

    /**
     * Call once when the process starts, before any audio of this process: the app is opened, or the service is created. A second call in
     * the same process does nothing, so the audio that plays now is never taken for one that was killed. Returns whether a kill was found.
     */
    fun onProcessStart(): Boolean {
        if (checked) return false
        checked = true
        if (store.playingSince == 0L) return false
        store.playingSince = 0L
        store.cardPending = true
        return true
    }

    /** Whether to show the card now. [ignoringBatteryOptimizations] is `PowerManager.isIgnoringBatteryOptimizations(packageName)`. */
    fun shouldShowCard(ignoringBatteryOptimizations: Boolean): Boolean =
        store.cardPending && !ignoringBatteryOptimizations && store.cardShown < MaxCardShows

    /** The card went on screen: counts one of the two. */
    fun onCardShown() {
        store.cardShown = store.cardShown + 1
    }

    /** «Открыть настройки» or «Не сейчас»: the event is answered, the card waits for the next kill. */
    fun onCardAnswered() {
        store.cardPending = false
    }

    companion object {
        const val MaxCardShows = 2

        @Volatile
        private var instance: PlaybackKillTracker? = null

        /** The one tracker of the process, over `SharedPreferences`. */
        fun get(context: Context): PlaybackKillTracker = instance ?: synchronized(this) {
            instance ?: PlaybackKillTracker(PrefsKillFlagStore(context.applicationContext), System::currentTimeMillis).also { instance = it }
        }
    }
}

private class PrefsKillFlagStore(context: Context) : KillFlagStore {
    private val prefs: SharedPreferences = context.getSharedPreferences("playback_kill", Context.MODE_PRIVATE)

    // The flag is written at once (commit): a kill may come a moment later and an `apply` could still be in memory.
    override var playingSince: Long
        get() = prefs.getLong("playing_since", 0L)
        set(value) {
            prefs.edit().putLong("playing_since", value).commit()
        }

    override var cardPending: Boolean
        get() = prefs.getBoolean("card_pending", false)
        set(value) {
            prefs.edit().putBoolean("card_pending", value).apply()
        }

    override var cardShown: Int
        get() = prefs.getInt("card_shown", 0)
        set(value) {
            prefs.edit().putInt("card_shown", value).apply()
        }
}
