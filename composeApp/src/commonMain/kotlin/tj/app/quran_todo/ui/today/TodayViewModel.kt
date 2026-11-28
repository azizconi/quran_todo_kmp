package tj.app.quran_todo.ui.today

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import tj.app.quran_todo.data.database.entity.quran.SurahWithAyahs
import tj.app.quran_todo.hifz.EpochDayTicker
import tj.app.quran_todo.hifz.HifzRepository
import tj.app.quran_todo.hifz.schedule.LessonPlan
import tj.app.quran_todo.hifz.schedule.ReturnInfo
import tj.app.quran_todo.khatm.HijriDate
import tj.app.quran_todo.khatm.KhatmState
import tj.app.quran_todo.season.IslamicCalendar
import tj.app.quran_todo.season.currentMinuteOfDay
import tj.app.quran_todo.ui.reader.cutBismillah
import tj.app.quran_todo.ui.state.HomeViewModel
import tj.app.quran_todo.ui.state.LastReadPosition
import tj.app.quran_todo.ui.state.UiPrefs

/** The band under the title that follows the time of the day (plan 3, 2.4): hidden at accessibility text sizes by the screen. */
enum class HorizonPhase {
    DAWN, DAY, SUNSET, NIGHT;

    companion object {
        /** The phase of [minuteOfDay] (0..1439): dawn 05:00-07:30, day to 17:00, sunset to 19:30, night otherwise. */
        fun of(minuteOfDay: Int): HorizonPhase {
            val minute = ((minuteOfDay % MINUTES_IN_DAY) + MINUTES_IN_DAY) % MINUTES_IN_DAY
            return when {
                minute in 300 until 450 -> DAWN
                minute in 450 until 1020 -> DAY
                minute in 1020 until 1170 -> SUNSET
                else -> NIGHT
            }
        }

        private const val MINUTES_IN_DAY = 1440
    }
}

/** The line under the title: the weekday and the Hijri date ("Friday · 7 Jumada al-Akhirah"). [weekday] is 0 for Monday up to 6 for Sunday. */
@Immutable
data class TodayDate(val epochDay: Int, val weekday: Int, val hijri: HijriDate)

/** Everything the Today screen draws. */
@Immutable
data class TodayUi(
    val loaded: Boolean = false,
    /** Today as the screen sees it (the epoch day). */
    val today: Int = 0,
    val date: TodayDate? = null,
    val horizon: HorizonPhase = HorizonPhase.DAY,
    val goals: GoalsState = GoalsState(),
    val strip: GoalStripUi = GoalStripUi(),
    /** The cards on the screen, in the person's order (cards of disabled goals are out). */
    val cards: List<TodayCardId> = emptyList(),
    /** The cards the "+" sheet offers, grouped by goal. */
    val addable: List<AddableGroup> = emptyList(),
    val editing: Boolean = false,
    /** The one-time tip (third distinct day of use, not closed yet). */
    val tipVisible: Boolean = false,
    /** No card is left: the screen asks "Hide the Today tab?". */
    val empty: Boolean = false,
    /** The Arabic text of the ayah the person stopped at (Al-Fatihah 1 on a fresh start); null until the Quran is loaded. */
    val continueArabic: String? = null,
    /** The ayah of the day for [today]. */
    val dayAyah: DayAyah.Ref = DayAyah.pick(0),
    val tabs: TabConfig = TabConfig.Default,
    /** The "all done" line was already celebrated today (the success haptic and the animation play once a day). */
    val allDoneCelebrated: Boolean = false,
)

/**
 * The state of the Today tab (phase 2) and the actions of its edit mode. It reads the goals and what was done today, never the
 * memorized data directly: the cards themselves reuse `HomeUiViewModel` (continue, lesson, plan row), `KhatmViewModel` and
 * `SeasonCardViewModel` on the screen. Every setter writes [TodayPrefs] only.
 */
class TodayViewModel(
    private val hifz: HifzRepository,
    private val uiPrefs: UiPrefs,
    private val todayPrefs: TodayPrefs,
    private val activity: DailyActivity,
    private val ticker: EpochDayTicker,
    private val home: HomeViewModel,
    private val calendar: IslamicCalendar,
    /** The day the debug build moved "today" to; a flow of null in a release build. */
    debugDay: StateFlow<Int?> = MutableStateFlow(null),
    private val minuteOfDay: () -> Int = ::currentMinuteOfDay,
) : ViewModel() {
    private val today: StateFlow<Int> = combine(ticker.day, debugDay) { real, override -> override ?: real }
        .stateIn(viewModelScope, SharingStarted.Eagerly, debugDay.value ?: ticker.day.value)

    /** The minute of the day, again every five minutes: the horizon follows while the app is open. */
    private val minutes: Flow<Int> = flow {
        while (true) {
            emit(minuteOfDay())
            delay(MINUTE_TICK_MS)
        }
    }

    private val editing = MutableStateFlow(false)

    private val khatm: Flow<KhatmState?> = hifz.khatm().catch { emit(null) }

    private val inputs: Flow<Inputs> = combine(
        combine(todayPrefs.settings, uiPrefs.onboardingGoals, editing, today, minutes, ::Basics),
        combine(
            hifz.plan().map { it != null }.catch { emit(false) },
            khatm,
            hifz.lesson(ticker.day).map<LessonPlan, LessonPlan?> { it }.catch { emit(null) },
            hifz.returnInfo(ticker.day).map<ReturnInfo, ReturnInfo?> { it }.catch { emit(null) },
            ::HifzInputs,
        ),
        combine(activity.state, continueArabic()) { done, arabic -> done to arabic },
    ) { basics, hifzInputs, (done, arabic) -> Inputs(basics, hifzInputs, done, arabic) }

    val ui: StateFlow<TodayUi> = inputs
        .map { build(it) }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.Eagerly, TodayUi(today = today.value, tabs = todayPrefs.settings.value.tabs))

    init {
        // The days the screen was used: the third distinct one shows the tip.
        viewModelScope.launch { today.collect { todayPrefs.recordUseDay(it) } }
    }

    private class Basics(
        val settings: TodaySettings,
        val onboardingGoals: Set<String>,
        val editing: Boolean,
        val today: Int,
        val minuteOfDay: Int,
    )

    private class HifzInputs(val hasPlan: Boolean, val khatm: KhatmState?, val lesson: LessonPlan?, val returnInfo: ReturnInfo?)

    private class Inputs(val basics: Basics, val hifz: HifzInputs, val done: DayActivityState, val arabic: String?)

    private fun build(inputs: Inputs): TodayUi {
        val basics = inputs.basics
        val settings = basics.settings
        val day = basics.today
        val goals = GoalsResolver.state(settings, basics.onboardingGoals, inputs.hifz.hasPlan, inputs.hifz.khatm != null)
        val cards = TodayLayout.visible(settings.storedCards, goals.enabled)
        return TodayUi(
            loaded = true,
            today = day,
            date = TodayDate(day, weekdayOf(day), calendar.hijriDate(day)),
            horizon = HorizonPhase.of(basics.minuteOfDay),
            goals = goals,
            strip = GoalRings.of(goals, inputs.done, inputs.hifz.lesson, inputs.hifz.khatm, day, inputs.hifz.returnInfo),
            cards = cards,
            addable = TodayLayout.addable(cards, goals.enabled),
            editing = basics.editing,
            tipVisible = TodayTip.visible(settings.useDays, settings.tipDismissed),
            empty = cards.isEmpty(),
            continueArabic = inputs.arabic,
            dayAyah = DayAyah.pick(day),
            tabs = settings.tabs,
            allDoneCelebrated = settings.allDoneDay == day,
        )
    }

    /** The Arabic text of the last-read ayah, from the loaded Quran; off the main thread. */
    private fun continueArabic(): Flow<String?> = combine(
        uiPrefs.lastReadPosition,
        home.uiState.map { it.completeQuran }.distinctUntilChanged { a, b -> a === b },
    ) { position, quran -> arabicOf(position, quran) }
        .flowOn(Dispatchers.Default)

    private fun arabicOf(position: LastReadPosition?, quran: List<SurahWithAyahs>): String? {
        val surah = position?.surah?.takeIf { it in 1..114 } ?: 1
        val ayah = position?.ayahInSurah ?: 1
        val ayahs = quran.firstOrNull { it.surah.number == surah }?.ayahs ?: return null
        val entity = ayahs.firstOrNull { it.numberInSurah == ayah } ?: return null
        return cutBismillah(surah, ayah, entity.text).trim().takeIf { it.isNotEmpty() }
    }

    // -- Edit mode -----------------------------------------------------------------------------------------------------

    fun startEditing() {
        editing.value = true
    }

    fun finishEditing() {
        editing.value = false
    }

    fun toggleEditing() {
        editing.value = !editing.value
    }

    // -- Goals ---------------------------------------------------------------------------------------------------------

    /** Switches a goal on or off. Its cards leave or come back; plans and progress are not touched. The first change saves the derived set. */
    fun setGoalEnabled(goal: Goal, enabled: Boolean) {
        val current = ui.value.goals
        if (current.explicit && (goal in current.enabled) == enabled) return
        val next = if (enabled) current.enabled + goal else current.enabled - goal
        todayPrefs.saveGoals(next)
        val stored = todayPrefs.settings.value.storedCards
        if (enabled && stored != null) todayPrefs.saveCards(TodayLayout.enable(stored, goal))
    }

    fun setPages(value: Int) = todayPrefs.setPages(value)

    fun setAyahs(value: Int) = todayPrefs.setAyahs(value)

    fun setMinutes(value: Int) = todayPrefs.setMinutes(value)

    // -- Cards ---------------------------------------------------------------------------------------------------------

    private fun editCards(change: (List<TodayCardId>) -> List<TodayCardId>) {
        val goals = ui.value.goals.enabled
        val stored = todayPrefs.settings.value.storedCards
        val shown = TodayLayout.visible(stored, goals)
        val next = change(shown)
        if (next == shown) return
        todayPrefs.saveCards(TodayLayout.commit(stored, next, goals))
    }

    fun removeCard(id: TodayCardId) = editCards { TodayLayout.remove(it, id) }

    fun addCard(id: TodayCardId) = editCards { TodayLayout.add(it, id) }

    fun moveCard(from: Int, to: Int) = editCards { TodayLayout.move(it, from, to) }

    fun moveCardUp(id: TodayCardId) = editCards { TodayLayout.moveUp(it, id) }

    fun moveCardDown(id: TodayCardId) = editCards { TodayLayout.moveDown(it, id) }

    fun moveCardFirst(id: TodayCardId) = editCards { TodayLayout.moveFirst(it, id) }

    /** Back to the cards the goals give by default. */
    fun resetCards() = todayPrefs.resetCards()

    // -- Tabs ----------------------------------------------------------------------------------------------------------

    /** Shows or hides the Today tab. Hiding it (the empty state, the last row of the edit mode) also ends the edit mode. */
    fun setTodayTabVisible(visible: Boolean) {
        todayPrefs.setTodayVisible(visible)
        if (!visible) editing.value = false
    }

    /** Today first (true) or second (false) on the bar. */
    fun setTodayTabFirst(first: Boolean) = todayPrefs.setTodayFirst(first)

    // -- Tip and celebration -------------------------------------------------------------------------------------------

    fun dismissTip() = todayPrefs.dismissTip()

    /** The "all done" line was shown and celebrated: it does not play again today. */
    fun markAllDoneCelebrated() = todayPrefs.markAllDone(today.value)

    private companion object {
        const val MINUTE_TICK_MS = 5 * 60 * 1000L

        /** 0 for Monday up to 6 for Sunday (1 January 1970 was a Thursday). */
        fun weekdayOf(epochDay: Int): Int = (((epochDay + 3) % 7) + 7) % 7
    }
}
