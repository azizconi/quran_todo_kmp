package tj.app.quran_todo.season

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import tj.app.quran_todo.common.prayer.KhatmByPrayersPlanner
import tj.app.quran_todo.common.prayer.PrayerName
import tj.app.quran_todo.ui.platform.KeyValueStore
import tj.app.quran_todo.ui.reminder.ReminderPlanner

/** The seasonal notifications, each with its own switch. [defaultOn]: all are on before the person chooses (owner 2026-12-02). */
enum class SeasonNotifyKind(val key: String, val defaultOn: Boolean) {
    RAMADAN("ramadan", true),
    SHAABAN("shaaban", true),
    DHUL_HIJJAH("dhul_hijjah", true),
    MUHARRAM("muharram", true),
    FRIDAY("friday", true),
}

/**
 * What the season screens remember, in a store of their own (so the shared [tj.app.quran_todo.ui.state.UiPrefs] stays as it is):
 * the switches of the seasonal notifications, the card dismissed today, the nights marked as read, the city of the prayer times and
 * the prayers of the khatm by prayers, the caption of the summary. Android: `SharedPreferencesStore`; iOS: UserDefaults.
 */
class SeasonPrefs(private val store: KeyValueStore) {
    private val _notify = MutableStateFlow(readNotify())

    /** The kinds of notification that are switched on. */
    val notify: StateFlow<Set<SeasonNotifyKind>> = _notify.asStateFlow()

    fun isOn(kind: SeasonNotifyKind): Boolean = kind in _notify.value

    fun setNotify(kind: SeasonNotifyKind, on: Boolean) {
        store.putBoolean(KEY_NOTIFY + kind.key, on)
        _notify.value = readNotify()
    }

    private fun readNotify(): Set<SeasonNotifyKind> =
        SeasonNotifyKind.entries.filter { store.getBoolean(KEY_NOTIFY + it.key, it.defaultOn) }.toSet()

    // -- the card of the day ------------------------------------------------------------------------------------------------

    private val _dismissed = MutableStateFlow(readDismissed())

    /** The ids of the cards dismissed on [day]; the list of an earlier day is not read. */
    val dismissed: StateFlow<Pair<Int, Set<String>>> = _dismissed.asStateFlow()

    fun dismissedOn(day: Int): Set<String> = _dismissed.value.takeIf { it.first == day }?.second.orEmpty()

    fun dismiss(day: Int, id: String) {
        val ids = dismissedOn(day) + id
        store.putString(KEY_DISMISSED, "$day|${ids.joinToString(",")}")
        _dismissed.value = day to ids
    }

    private fun readDismissed(): Pair<Int, Set<String>> {
        val text = store.getString(KEY_DISMISSED, null) ?: return -1 to emptySet()
        val day = text.substringBefore('|').toIntOrNull() ?: return -1 to emptySet()
        return day to text.substringAfter('|', "").split(',').filter { it.isNotEmpty() }.toSet()
    }

    // -- the last ten nights ------------------------------------------------------------------------------------------------

    private val _nights = MutableStateFlow(readNights())

    /** (first day of the Ramadan, the nights marked as read in it). */
    val nights: StateFlow<Pair<Int, Set<Int>>> = _nights.asStateFlow()

    fun nightsDone(ramadanFirstDay: Int): Set<Int> = _nights.value.takeIf { it.first == ramadanFirstDay }?.second.orEmpty()

    fun toggleNight(ramadanFirstDay: Int, night: Int) {
        val done = nightsDone(ramadanFirstDay).let { if (night in it) it - night else it + night }
        store.putString(KEY_NIGHTS, "$ramadanFirstDay|${done.sorted().joinToString(",")}")
        _nights.value = ramadanFirstDay to done
    }

    private fun readNights(): Pair<Int, Set<Int>> {
        val text = store.getString(KEY_NIGHTS, null) ?: return -1 to emptySet()
        val first = text.substringBefore('|').toIntOrNull() ?: return -1 to emptySet()
        return first to text.substringAfter('|', "").split(',').mapNotNull { it.toIntOrNull() }.toSet()
    }

    // -- the khatm by prayers -----------------------------------------------------------------------------------------------

    private val _city = MutableStateFlow(store.getString(KEY_CITY, null))

    /** The id of the chosen [PrayerCity], null before the person chose one. */
    val cityId: StateFlow<String?> = _city.asStateFlow()

    fun setCity(id: String) {
        store.putString(KEY_CITY, id)
        _city.value = id
    }

    private val _prayers = MutableStateFlow(readPrayers())

    /** The prayers after which a slot of the khatm is read (all five by default). */
    val prayers: StateFlow<List<PrayerName>> = _prayers.asStateFlow()

    fun setPrayers(value: List<PrayerName>) {
        val chosen = KhatmByPrayersPlanner.FIVE_PRAYERS.filter { it in value }.ifEmpty { KhatmByPrayersPlanner.FIVE_PRAYERS }
        store.putString(KEY_PRAYERS, chosen.joinToString(",") { it.name })
        _prayers.value = chosen
    }

    private fun readPrayers(): List<PrayerName> {
        val saved = store.getString(KEY_PRAYERS, null)?.split(',')?.mapNotNull { name -> PrayerName.entries.firstOrNull { it.name == name } }
        return KhatmByPrayersPlanner.FIVE_PRAYERS.filter { saved?.contains(it) ?: true }.ifEmpty { KhatmByPrayersPlanner.FIVE_PRAYERS }
    }

    // -- the summary --------------------------------------------------------------------------------------------------------

    private val _caption = MutableStateFlow(store.getBoolean(KEY_CAPTION, false))

    /** The small "Quran Hifz" line under the shared summary; off by default. */
    val summaryCaption: StateFlow<Boolean> = _caption.asStateFlow()

    fun setSummaryCaption(value: Boolean) {
        store.putBoolean(KEY_CAPTION, value)
        _caption.value = value
    }

    companion object {
        const val PREFS_NAME = "season_prefs"
        private const val KEY_NOTIFY = "notify_"
        private const val KEY_DISMISSED = "dismissed"
        private const val KEY_NIGHTS = "nights_done"
        private const val KEY_CITY = "city"
        private const val KEY_PRAYERS = "prayers"
        private const val KEY_CAPTION = "summary_caption"
    }
}

/** The switches of the seasonal notifications on the settings screen: stores the value and plans the notifications again. */
class SeasonNotifyController(private val prefs: SeasonPrefs, private val planner: ReminderPlanner) {
    val notify: StateFlow<Set<SeasonNotifyKind>> get() = prefs.notify

    fun setEnabled(kind: SeasonNotifyKind, enabled: Boolean) {
        prefs.setNotify(kind, enabled)
        planner.sync()
    }
}
