package tj.app.quran_todo.ui.today

import androidx.compose.runtime.Immutable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import tj.app.quran_todo.common.analytics.AnalyticsEvents
import tj.app.quran_todo.common.analytics.AppTelemetry
import tj.app.quran_todo.ui.platform.KeyValueStore

/** Everything [TodayPrefs] keeps, read as one value. */
@Immutable
data class TodaySettings(
    /** The goals the person saved; null until they did ([GoalsResolver] derives them then). */
    val storedGoals: Set<Goal>? = null,
    val pages: Int = GoalMeasure.PAGES_DEFAULT,
    val ayahs: Int = GoalMeasure.AYAHS_DEFAULT,
    val minutes: Int = GoalMeasure.MINUTES_DEFAULT,
    /** The minutes were saved once (onboarding or a step on the screen); until then the lesson's own estimate is the measure. */
    val minutesSaved: Boolean = false,
    /** The cards the person arranged; null until they did ([TodayLayout.default] then). */
    val storedCards: List<TodayCardId>? = null,
    val todayVisible: Boolean = true,
    val todayFirst: Boolean = true,
    /** The person (or the welcome for people who updated) wrote [todayFirst] once; until then it is only the default. */
    val todayFirstStored: Boolean = false,
    /** The epoch day the "all done" line was celebrated on (0: never). */
    val allDoneDay: Int = 0,
    /** The days (epoch, ascending, the newest [DayPlan.KEEP_DONE_DAYS]) the day plan was all done: the week and the streak. */
    val doneDays: List<Int> = emptyList(),
) {
    val tabs: TabConfig get() = TabConfig(todayVisible, todayFirst)
}

/**
 * The device-local settings of the Today screen: goals and their measure, the arranged cards, the tab (shown, first) and the
 * day of the celebration. Nothing here is backed up or synced in phase 2. It shares the file of [tj.app.quran_todo.ui.state.UiPrefs]
 * ([tj.app.quran_todo.ui.state.UiPrefs.PREFS_NAME]) and registers as a single next to it.
 */
class TodayPrefs(private val prefs: KeyValueStore) {
    private val _settings = MutableStateFlow(read())
    val settings: StateFlow<TodaySettings> = _settings.asStateFlow()

    private fun read(): TodaySettings = TodaySettings(
        storedGoals = if (prefs.contains(KEY_GOALS)) Goal.decode(prefs.getString(KEY_GOALS, null)) else null,
        pages = GoalMeasure.pages(prefs.getInt(KEY_PAGES, GoalMeasure.PAGES_DEFAULT)),
        ayahs = GoalMeasure.ayahs(prefs.getInt(KEY_AYAHS, GoalMeasure.AYAHS_DEFAULT)),
        minutes = GoalMeasure.minutes(prefs.getInt(KEY_MINUTES, GoalMeasure.MINUTES_DEFAULT)),
        minutesSaved = prefs.contains(KEY_MINUTES),
        storedCards = if (prefs.contains(KEY_CARDS)) TodayLayout.decode(prefs.getString(KEY_CARDS, null)) else null,
        todayVisible = prefs.getBoolean(KEY_TODAY_VISIBLE, true),
        todayFirst = prefs.getBoolean(KEY_TODAY_FIRST, true),
        todayFirstStored = prefs.contains(KEY_TODAY_FIRST),
        allDoneDay = prefs.getInt(KEY_ALL_DONE_DAY, 0),
        doneDays = DayPlan.decodeDays(prefs.getString(KEY_DONE_DAYS, null)),
    )

    // -- goals ------------------------------------------------------------------------------------------------------

    /** Saves the goals (the person chose; from now on they are not derived any more). */
    fun saveGoals(enabled: Set<Goal>) {
        prefs.putString(KEY_GOALS, Goal.encode(enabled))
        _settings.update { it.copy(storedGoals = enabled) }
    }

    fun setPages(value: Int) {
        val v = GoalMeasure.pages(value)
        prefs.putInt(KEY_PAGES, v)
        _settings.update { it.copy(pages = v) }
    }

    fun setAyahs(value: Int) {
        val v = GoalMeasure.ayahs(value)
        prefs.putInt(KEY_AYAHS, v)
        _settings.update { it.copy(ayahs = v) }
    }

    fun setMinutes(value: Int) {
        val v = GoalMeasure.minutes(value)
        prefs.putInt(KEY_MINUTES, v)
        _settings.update { it.copy(minutes = v, minutesSaved = true) }
    }

    // -- cards ------------------------------------------------------------------------------------------------------

    fun saveCards(cards: List<TodayCardId>) {
        val list = cards.distinct()
        prefs.putString(KEY_CARDS, TodayLayout.encode(list))
        _settings.update { it.copy(storedCards = list) }
    }

    /** Back to the cards derived from the goals. */
    fun resetCards() {
        prefs.remove(KEY_CARDS)
        _settings.update { it.copy(storedCards = null) }
    }

    // -- tabs -------------------------------------------------------------------------------------------------------

    fun setTodayVisible(value: Boolean) {
        prefs.putBoolean(KEY_TODAY_VISIBLE, value)
        _settings.update { it.copy(todayVisible = value) }
    }

    fun setTodayFirst(value: Boolean) {
        prefs.putBoolean(KEY_TODAY_FIRST, value)
        _settings.update { it.copy(todayFirst = value, todayFirstStored = true) }
    }

    /**
     * People who updated open the app to read: until they choose themselves, the Quran is the first tab. Writes `todayFirst = false`
     * once when nothing was stored; a stored choice is never touched. A new install does not call this (the onboarding writes its own).
     */
    fun defaultQuranFirst() {
        if (!_settings.value.todayFirstStored) setTodayFirst(false)
    }

    // -- celebration -----------------------------------------------------------------------------------------

    fun markAllDone(today: Int) {
        // Once per day: the celebration may be asked for again on the same day.
        if (prefs.getInt(KEY_ALL_DONE_DAY, 0) != today) {
            AppTelemetry.logEvent(AnalyticsEvents.GOAL_DAY_COMPLETED)
        }
        prefs.putInt(KEY_ALL_DONE_DAY, today)
        _settings.update { it.copy(allDoneDay = today) }
    }

    /** Remembers that the plan of [day] was all done (idempotent; keeps the newest 120 days). */
    fun markPlanDone(day: Int) {
        val current = _settings.value.doneDays
        if (day in current) return
        val next = DayPlan.withDay(current, day)
        prefs.putString(KEY_DONE_DAYS, DayPlan.encodeDays(next))
        _settings.update { it.copy(doneDays = next) }
    }

    // -- what was done today (written by [DailyActivity]) -----------------------------------------------------------

    internal fun readActivity(): DayActivityState = DayActivityState(
        day = prefs.getInt(KEY_ACTIVITY_DAY, 0),
        pages = decodeInts(prefs.getString(KEY_PAGES_TODAY, null)),
        ayahs = decodeInts(prefs.getString(KEY_MEANING_TODAY, null)),
    )

    internal fun writeActivity(state: DayActivityState) {
        prefs.putInt(KEY_ACTIVITY_DAY, state.day)
        prefs.putString(KEY_PAGES_TODAY, state.pages.joinToString(","))
        prefs.putString(KEY_MEANING_TODAY, state.ayahs.joinToString(","))
    }

    /**
     * Every ayah the person ever met with its meaning (phase 4, decision 11): a bit set over the 6236 ayahs of the feed, 780 bytes, kept
     * as base64 under [KEY_MEANING_SEEN]. The count starts at phase 4: older reading is not known.
     */
    internal fun readMeaningSeen(): MeaningSeen = MeaningSeen.decode(prefs.getString(KEY_MEANING_SEEN, null))

    internal fun writeMeaningSeen(seen: MeaningSeen) {
        prefs.putString(KEY_MEANING_SEEN, seen.encode())
    }

    private fun decodeInts(text: String?): Set<Int> =
        text.orEmpty().split(',').mapNotNullTo(LinkedHashSet()) { it.trim().toIntOrNull() }

    companion object {
        const val KEY_GOALS = "goals_enabled"
        const val KEY_PAGES = "goal_pages"
        const val KEY_AYAHS = "goal_ayahs"
        const val KEY_MINUTES = "goal_minutes"
        const val KEY_CARDS = "today_cards"
        const val KEY_TODAY_VISIBLE = "tab_today_visible"
        const val KEY_TODAY_FIRST = "tab_today_first"
        const val KEY_ACTIVITY_DAY = "day_activity_day"
        const val KEY_PAGES_TODAY = "day_pages"
        const val KEY_MEANING_TODAY = "day_meaning"
        const val KEY_MEANING_SEEN = "meaning_seen"
        const val KEY_ALL_DONE_DAY = "goals_all_done_day"
        const val KEY_DONE_DAYS = "today_done_days"
    }
}
