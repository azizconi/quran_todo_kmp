package tj.app.quran_todo.ui.today

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import tj.app.quran_todo.common.analytics.AnalyticsEvents
import tj.app.quran_todo.common.analytics.AnalyticsParams
import tj.app.quran_todo.common.analytics.AnalyticsValues
import tj.app.quran_todo.common.analytics.AppTelemetry
import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.common.i18n.LanguageStorage
import tj.app.quran_todo.data.bundled.QuranFacts
import tj.app.quran_todo.data.translation.TranslationChoice
import tj.app.quran_todo.domain.repository.QuranReferenceRepository
import tj.app.quran_todo.hifz.model.AyahRange
import tj.app.quran_todo.hifz.model.HifzPlan
import tj.app.quran_todo.hifz.model.SurahHifzStatus
import tj.app.quran_todo.hifz.schedule.PlanForecast
import kotlinx.coroutines.flow.first
import tj.app.quran_todo.hifz.EpochDayTicker
import tj.app.quran_todo.hifz.HifzRepository
import tj.app.quran_todo.hifz.schedule.LessonPlan
import tj.app.quran_todo.hifz.schedule.ReturnInfo
import tj.app.quran_todo.khatm.HijriDate
import tj.app.quran_todo.khatm.KhatmState
import tj.app.quran_todo.season.IslamicCalendar
import tj.app.quran_todo.season.currentMinuteOfDay
import tj.app.quran_todo.ui.reader.cutBismillah
import tj.app.quran_todo.ui.reading.ReadingPlace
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

/**
 * The measure line of the goal Memorize (phase 4, decisions 6 and 10): the [minutes] of the day (the saved ones, or the lesson's own
 * estimate until they are saved), the new ayahs a day ([perDay], null without a plan), and what the stepper may do. [editable] is true
 * for a plan without a target date: the stepper changes `dailyNewAyahs`. [dateMode] is a plan with a target date: no stepper, the line
 * says "By date: N ayahs a day".
 */
@Immutable
data class MemorizeMeasureUi(
    val minutes: Int = GoalMeasure.MINUTES_DEFAULT,
    val perDay: Int? = null,
    val editable: Boolean = false,
    val noPlan: Boolean = true,
    val dateMode: Boolean = false,
)

/** The content of the "Review" card: "N passages ≈ M min" of what is still to repeat today; [lessonDone] after the lesson, [hasHard] with difficult ayahs. */
@Immutable
data class ReviewCardUi(
    val passages: Int = 0,
    val minutes: Int = 0,
    val lessonDone: Boolean = false,
    val hasHard: Boolean = false,
)

/** The content of the "My surahs" card: "Learning N · Learned M". */
@Immutable
data class MySurahsSummary(val learning: Int = 0, val learned: Int = 0)

/** Where "Listen from where you stopped" starts: the place the person stopped at (Al-Fatihah 1 on a fresh start). */
@Immutable
data class ListenPlace(val surah: Int, val ayah: Int)

/** The ayah of the shared reading place with the translation of the chosen edition (never cut). */
@Immutable
data class FeedAyahUi(val surah: Int, val ayah: Int, val translation: String)

/** The ayah of the day as the card shows it: the Arabic text, the translation of the chosen edition (never cut here) and its source line. */
data class DayAyahText(val arabic: String, val translation: String?, val source: String?)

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
    /** No card is left: the screen asks "Hide the Today tab?". */
    val empty: Boolean = false,
    /** The Arabic text of the ayah the person stopped at (Al-Fatihah 1 on a fresh start); null until the Quran is loaded. */
    val continueArabic: String? = null,
    /** The ayah of the day for [today]. */
    val dayAyah: DayAyah.Ref = DayAyah.pick(0),
    val tabs: TabConfig = TabConfig.Default,
    /** The "all done" line was already celebrated today (the success haptic and the animation play once a day). */
    val allDoneCelebrated: Boolean = false,
    /** The path of every enabled goal (khatm / whole Quran, meaning percent, forecast). */
    val paths: Map<Goal, GoalPathUi> = emptyMap(),
    val memorize: MemorizeMeasureUi = MemorizeMeasureUi(),
    val review: ReviewCardUi = ReviewCardUi(),
    val mySurahs: MySurahsSummary = MySurahsSummary(),
    val listenPlace: ListenPlace = ListenPlace(1, 1),
    /** The ayah of the day with its translation; null until the Quran is loaded. */
    val dayAyahText: DayAyahText? = null,
    /** The ayah of the shared reading place with its translation (the card "Browse the meanings"); null while unknown. */
    val feedAyah: FeedAyahUi? = null,
    /** The plan of the day, its hero and the week (Today v2). */
    val plan: DayPlanUi = DayPlanUi(),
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
    /** The translations of the ayah of the day; without it the card shows the Arabic only. */
    private val reference: QuranReferenceRepository? = null,
    /** The language of the app at the start (the saved or the device one when null); [setLanguage] follows later changes. */
    language: AppLanguage? = null,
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

    private val languageState = MutableStateFlow(language ?: LanguageStorage.getSavedLanguage() ?: LanguageStorage.getDeviceLanguage())

    /** The language of the app changed: the translation of the ayah of the day follows. */
    fun setLanguage(next: AppLanguage) {
        languageState.value = next
    }

    @kotlin.concurrent.Volatile
    private var latestLesson: LessonPlan? = null
    private var paceJob: Job? = null

    private val khatm: Flow<KhatmState?> = hifz.khatm().catch { emit(null) }

    private val extras: Flow<Extras> = combine(
        combine(
            hifz.plan().catch { emit(null) },
            hifz.forecast(ticker.day).catch { emit(null) },
            hifz.surahStatuses().catch { emit(emptyMap()) },
        ) { plan, forecast, statuses -> Triple(plan, forecast, statuses) },
        combine(
            hifz.hardAyahs().map { hard -> hard.values.any { it.isNotEmpty() } }.catch { emit(false) },
            activity.meaningSeen.map { it.count },
            dayAyahText(),
            uiPrefs.lastReadPosition,
            feedAyahText(),
        ) { hasHard, seen, text, position, feed -> Tail(hasHard, seen, text, position, feed) },
    ) { (plan, forecast, statuses), tail -> Extras(plan, forecast, statuses, tail.hasHard, tail.meaningSeen, tail.dayText, tail.position, tail.feed) }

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
        combine(extras, uiPrefs.readingPlace, ::Pair),
    ) { basics, hifzInputs, (done, arabic), (extras, readingPlace) -> Inputs(basics, hifzInputs, done, arabic, extras, readingPlace) }

    private val base: SharedFlow<TodayUi> = inputs
        .map { build(it) }
        .flowOn(Dispatchers.Default)
        .shareIn(viewModelScope, SharingStarted.Eagerly, replay = 1)

    /** The Arabic line of the hero: one ayah, one short query, off the main thread; paired with the place it belongs to. */
    private val heroArabic: Flow<Pair<HeroPlace?, String?>> = base
        .map { DayPlan.heroPlace(it.plan.hero) }
        .distinctUntilChanged()
        .mapLatest { place -> place to place?.let { arabicOf(it.surah, it.ayah) } }
        .flowOn(Dispatchers.Default)

    val ui: StateFlow<TodayUi> = combine(base, heroArabic.onStart { emit(null to null) }) { ui, (place, arabic) ->
        val hero = ui.plan.hero
        if (arabic == null || place != DayPlan.heroPlace(hero)) ui else ui.copy(plan = ui.plan.copy(hero = hero.copy(arabic = arabic)))
    }.stateIn(viewModelScope, SharingStarted.Eagerly, TodayUi(today = today.value, tabs = todayPrefs.settings.value.tabs))

    init {
        // The day the plan was all done is kept for the week and the streak (a collector, not part of build).
        viewModelScope.launch {
            ui.map { it.plan.allDone to it.today }
                .distinctUntilChanged()
                .collect { (allDone, day) -> if (allDone && day > 0) todayPrefs.markPlanDone(day) }
        }
    }

    private class Basics(
        val settings: TodaySettings,
        val onboardingGoals: Set<String>,
        val editing: Boolean,
        val today: Int,
        val minuteOfDay: Int,
    )

    private class HifzInputs(val hasPlan: Boolean, val khatm: KhatmState?, val lesson: LessonPlan?, val returnInfo: ReturnInfo?)

    private class Tail(val hasHard: Boolean, val meaningSeen: Int, val dayText: DayAyahText?, val position: LastReadPosition?, val feed: FeedAyahUi?)

    private class Extras(
        val plan: HifzPlan?,
        val forecast: PlanForecast?,
        val statuses: Map<Int, SurahHifzStatus>,
        val hasHard: Boolean,
        val meaningSeen: Int,
        val dayText: DayAyahText?,
        val position: LastReadPosition?,
        val feed: FeedAyahUi?,
    )

    private class Inputs(val basics: Basics, val hifz: HifzInputs, val done: DayActivityState, val arabic: String?, val extras: Extras, val readingPlace: ReadingPlace?)

    private fun build(inputs: Inputs): TodayUi {
        val basics = inputs.basics
        val settings = basics.settings
        val day = basics.today
        val goals = GoalsResolver.state(settings, basics.onboardingGoals, inputs.hifz.hasPlan, inputs.hifz.khatm != null)
        val cards = TodayLayout.visible(settings.storedCards, goals.enabled)
        // The lesson card is there only while a lesson waits (the "Lesson" ring shows the check, and opens the summary). While editing
        // every card of the layout stays, so the places the screen reports are the places of the stored list.
        val shownCards = if (basics.editing || inputs.hifz.lesson?.isComplete != true) cards else cards.filter { it != TodayCardId.LESSON }
        val extras = inputs.extras
        latestLesson = inputs.hifz.lesson
        val memorize = memorizeMeasure(settings, goals, inputs.hifz.lesson, extras.plan, extras.forecast)
        val strip = GoalRings.of(goals, inputs.done, inputs.hifz.lesson, inputs.hifz.khatm, day, inputs.hifz.returnInfo, memorizeMinutes = memorize.minutes)
        return TodayUi(
            loaded = true,
            today = day,
            date = TodayDate(day, weekdayOf(day), calendar.hijriDate(day)),
            horizon = HorizonPhase.of(basics.minuteOfDay),
            goals = goals,
            strip = strip,
            cards = shownCards,
            addable = TodayLayout.addable(cards, goals.enabled),
            editing = basics.editing,
            empty = cards.isEmpty(),
            continueArabic = inputs.arabic,
            dayAyah = DayAyah.pick(day),
            tabs = settings.tabs,
            allDoneCelebrated = settings.allDoneDay == day,
            paths = GoalPaths.of(goals, inputs.hifz.khatm, extras.forecast, extras.meaningSeen, day),
            memorize = memorize,
            review = reviewCard(inputs.hifz.lesson, extras.hasHard),
            mySurahs = MySurahsSummary(
                learning = extras.statuses.count { it.value == SurahHifzStatus.LEARNING },
                learned = extras.statuses.count { it.value == SurahHifzStatus.LEARNED },
            ),
            listenPlace = listenPlaceOf(extras.position),
            dayAyahText = extras.dayText,
            feedAyah = extras.feed,
            plan = DayPlan.build(
                goals = goals,
                strip = strip,
                lesson = inputs.hifz.lesson,
                lastRead = extras.position,
                readingPlace = inputs.readingPlace,
                today = day,
                doneDays = settings.doneDays,
            ),
        )
    }

    /**
     * The minutes are the saved ones, or the lesson's own estimate until they were saved (old installs, decision 10). With a plan that
     * has a target date the stepper is off and the line is the pace the date needs.
     */
    private fun memorizeMeasure(settings: TodaySettings, goals: GoalsState, lesson: LessonPlan?, plan: HifzPlan?, forecast: PlanForecast?): MemorizeMeasureUi {
        val estimate = lesson?.totalMinutes?.takeIf { it > 0 }
        val minutes = if (settings.minutesSaved) goals.minutes else GoalMeasure.minutes(estimate ?: goals.minutes)
        val dateMode = plan?.targetEpochDay != null
        return MemorizeMeasureUi(
            minutes = minutes,
            perDay = if (plan == null) null else if (dateMode) forecast?.requiredPerDay ?: plan.dailyNewAyahs else plan.dailyNewAyahs,
            editable = plan != null && !dateMode,
            noPlan = plan == null,
            dateMode = dateMode,
        )
    }

    private fun reviewCard(lesson: LessonPlan?, hasHard: Boolean): ReviewCardUi {
        lesson ?: return ReviewCardUi(hasHard = hasHard)
        val left = (lesson.recent + lesson.old).filter { !it.done }
        val seconds = left.sumOf { it.estimateSeconds }
        return ReviewCardUi(
            passages = left.size,
            minutes = if (left.isEmpty()) 0 else ((seconds + 59) / 60).coerceAtLeast(1),
            lessonDone = lesson.isComplete,
            hasHard = hasHard,
        )
    }

    private fun listenPlaceOf(position: LastReadPosition?): ListenPlace {
        val surah = position?.surah?.takeIf { it in 1..QuranFacts.SURAH_COUNT } ?: return ListenPlace(1, 1)
        val ayah = (position.ayahInSurah ?: 1).coerceIn(1, QuranFacts.ayahCount(surah))
        return ListenPlace(surah, ayah)
    }

    /** The ayah of the day with its Arabic text and the translation of the edition chosen for the language (the text is never changed). */
    private fun dayAyahText(): Flow<DayAyahText?> = combine(
        languageState.combine(TranslationChoice.store.revision) { language, _ -> language },
        today.map { DayAyah.pick(it) }.distinctUntilChanged(),
        ::Pair,
    )
        .mapLatest { (language, ref) -> loadDayText(language, ref) }
        .flowOn(Dispatchers.Default)

    private suspend fun loadDayText(language: AppLanguage, ref: DayAyah.Ref): DayAyahText? {
        // One ayah, one short query: the card does not wait for the whole Quran.
        val entity = home.ayah(ref.surah, ref.ayah) ?: return null
        val arabic = cutBismillah(ref.surah, ref.ayah, entity.text).trim().takeIf { it.isNotEmpty() } ?: return null
        val translation = try {
            reference?.getAyahTranslations(ref.surah, language, QuranFacts.ayahCount(ref.surah))?.get(entity.number)?.takeIf { it.isNotBlank() }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            null
        }
        val source = translation?.let { TranslationChoice.selection.editionFor(language).name.of(language) }
        return DayAyahText(arabic = arabic, translation = translation, source = source)
    }

    /** The translation of the ayah of the shared reading place (the card "Browse the meanings"); null without a place or a translation. */
    private fun feedAyahText(): Flow<FeedAyahUi?> = combine(
        languageState.combine(TranslationChoice.store.revision) { language, _ -> language },
        uiPrefs.readingPlace,
        ::Pair,
    )
        .mapLatest { (language, place) ->
            // Without a saved place (a fresh install) the card shows the meaning of 1:1.
            val surahNumber = place?.surah ?: 1
            val ayahNumber = place?.ayah ?: 1
            val entity = home.ayah(surahNumber, ayahNumber) ?: return@mapLatest null
            val text = try {
                reference?.getAyahTranslations(surahNumber, language, QuranFacts.ayahCount(surahNumber))?.get(entity.number)?.takeIf { it.isNotBlank() }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                null
            } ?: return@mapLatest null
            FeedAyahUi(surahNumber, ayahNumber, text)
        }
        .flowOn(Dispatchers.Default)

    /** The Arabic text of the last-read ayah: one ayah, one short query; off the main thread. */
    private fun continueArabic(): Flow<String?> = uiPrefs.lastReadPosition
        .mapLatest { position -> arabicOf(position) }
        .flowOn(Dispatchers.Default)

    private suspend fun arabicOf(position: LastReadPosition?): String? {
        val surah = position?.surah?.takeIf { it in 1..114 } ?: 1
        return arabicOf(surah, position?.ayahInSurah ?: 1)
    }

    private suspend fun arabicOf(surah: Int, ayah: Int): String? {
        val entity = home.ayah(surah, ayah) ?: return null
        return cutBismillah(surah, ayah, entity.text).trim().takeIf { it.isNotEmpty() }
    }

    // -- Edit mode -----------------------------------------------------------------------------------------------------

    fun startEditing() {
        setEditing(true)
    }

    fun finishEditing() {
        setEditing(false)
    }

    fun toggleEditing() {
        setEditing(!editing.value)
    }

    private fun setEditing(value: Boolean) {
        if (editing.value == value) return
        editing.value = value
        AppTelemetry.logEvent(AnalyticsEvents.TODAY_EDIT_MODE, mapOf(AnalyticsParams.SETTING_VALUE to if (value) AnalyticsValues.ON else AnalyticsValues.OFF))
    }

    // -- Goals ---------------------------------------------------------------------------------------------------------

    /** Switches a goal on or off. Its cards leave or come back; plans and progress are not touched. The first change saves the derived set. */
    fun setGoalEnabled(goal: Goal, enabled: Boolean) = setGoalEnabled(goal, enabled, AnalyticsValues.SOURCE_TODAY)

    /** [source] is the place the change was made in (`AnalyticsValues.SOURCE_TODAY`, `SOURCE_MY_GOALS`): it goes to the `goals_changed` event. */
    fun setGoalEnabled(goal: Goal, enabled: Boolean, source: String) {
        val current = ui.value.goals
        if (current.explicit && (goal in current.enabled) == enabled) return
        val next = if (enabled) current.enabled + goal else current.enabled - goal
        todayPrefs.saveGoals(next)
        val stored = todayPrefs.settings.value.storedCards
        if (enabled && stored != null) todayPrefs.saveCards(TodayLayout.enable(stored, goal))
        AppTelemetry.logEvent(
            AnalyticsEvents.GOALS_CHANGED,
            mapOf(AnalyticsParams.GOALS to Goal.analyticsValue(next), AnalyticsParams.SOURCE to source),
        )
    }

    fun setPages(value: Int) = setPages(value, AnalyticsValues.SOURCE_TODAY)

    fun setPages(value: Int, source: String) {
        todayPrefs.setPages(value)
        logMeasure(Goal.READ, todayPrefs.settings.value.pages, source)
    }

    fun setAyahs(value: Int) = setAyahs(value, AnalyticsValues.SOURCE_TODAY)

    fun setAyahs(value: Int, source: String) {
        todayPrefs.setAyahs(value)
        logMeasure(Goal.MEANING, todayPrefs.settings.value.ayahs, source)
    }

    /** Only saves the minutes of the day; [setLessonMinutes] also changes the pace of the plan. */
    fun setMinutes(value: Int) = setMinutes(value, AnalyticsValues.SOURCE_TODAY)

    fun setMinutes(value: Int, source: String) {
        todayPrefs.setMinutes(value)
        logMeasure(Goal.MEMORIZE, todayPrefs.settings.value.minutes, source)
    }

    /**
     * The minutes of the day were stepped (decision 6): they are saved at once, and a plan without a target date gets the new ayahs a
     * day that fit them (`MemorizePace`), through `setPlan` with the same queue, so the start of the plan does not move. After a pause of
     * [PACE_DEBOUNCE_MS] (a quick run of taps counts once). A plan with a date, or no plan, keeps its pace.
     */
    fun setLessonMinutes(value: Int) = setLessonMinutes(value, AnalyticsValues.SOURCE_TODAY)

    fun setLessonMinutes(value: Int, source: String) {
        val minutes = GoalMeasure.minutes(value)
        todayPrefs.setMinutes(minutes)
        logMeasure(Goal.MEMORIZE, minutes, source)
        paceJob?.cancel()
        paceJob = viewModelScope.launch {
            delay(PACE_DEBOUNCE_MS)
            try {
                applyPace(minutes)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                AppTelemetry.logError(throwable = error, context = "today_pace_failed")
            }
        }
    }

    private suspend fun applyPace(minutes: Int) {
        val plan = hifz.plan().first() ?: return
        if (plan.targetEpochDay != null) return
        val lesson = latestLesson
        val start = lesson?.newBlock?.let { it.surah to it.startAyah } ?: lesson?.tomorrow?.newPassage?.let { it.surah to it.startAyah } ?: return
        val perDay = MemorizePace.perDayFrom(
            minutes = minutes,
            surah = start.first,
            startAyah = start.second,
            estimateSeconds = { range -> hifz.estimateSeconds(range.surah, range.startAyah, range.endAyah, isNew = true) },
        )
        if (perDay == plan.dailyNewAyahs) return
        hifz.setPlan(
            scope = plan.scope,
            surahOrder = plan.surahOrder,
            dailyNewAyahs = perDay,
            targetEpochDay = null,
            manzilDays = plan.manzilDays,
            today = today.value,
        )
    }

    /** One step of the measure of [goal]: the pages, ayahs or minutes of the day go up or down along `GoalMeasure.steps`; nothing at the end of the scale. */
    fun stepMeasure(goal: Goal, up: Boolean) = stepMeasure(goal, up, AnalyticsValues.SOURCE_TODAY)

    fun stepMeasure(goal: Goal, up: Boolean, source: String) {
        val state = ui.value
        val current = when (goal) {
            Goal.READ -> state.goals.pages
            Goal.MEANING -> state.goals.ayahs
            Goal.MEMORIZE -> state.memorize.minutes
        }
        val next = if (up) GoalMeasure.stepUp(goal, current) else GoalMeasure.stepDown(goal, current)
        if (next == current) return
        when (goal) {
            Goal.READ -> setPages(next, source)
            Goal.MEANING -> setAyahs(next, source)
            Goal.MEMORIZE -> setLessonMinutes(next, source)
        }
    }

    private fun logMeasure(goal: Goal, value: Int, source: String) {
        AppTelemetry.logEvent(
            AnalyticsEvents.GOAL_MEASURE_SET,
            mapOf(AnalyticsParams.GOAL to goal.key, AnalyticsParams.SETTING_VALUE to value.toString(), AnalyticsParams.SOURCE to source),
        )
    }

    // -- Cards ---------------------------------------------------------------------------------------------------------

    /** [log] is false for the remove and the undo: the screen reports them as `item_deleted` / `item_restored` (one event, not two). */
    private fun editCards(
        action: String,
        card: TodayCardId?,
        source: String,
        log: Boolean = true,
        change: (List<TodayCardId>) -> List<TodayCardId>,
    ) {
        val goals = ui.value.goals.enabled
        val stored = todayPrefs.settings.value.storedCards
        val shown = TodayLayout.visible(stored, goals)
        val next = change(shown)
        if (next == shown) return
        todayPrefs.saveCards(TodayLayout.commit(stored, next, goals))
        if (log) logCardEdit(action, card, source)
    }

    private fun logCardEdit(action: String, card: TodayCardId?, source: String) {
        val params = buildMap {
            put(AnalyticsParams.ACTION, action)
            card?.let { put(AnalyticsParams.CARD, it.key) }
            put(AnalyticsParams.SOURCE, source)
        }
        AppTelemetry.logEvent(AnalyticsEvents.TODAY_CARD_EDIT, params)
    }

    fun removeCard(id: TodayCardId) = removeCard(id, AnalyticsValues.SOURCE_TODAY)
    fun removeCard(id: TodayCardId, source: String) = editCards(AnalyticsValues.EDIT_REMOVE, id, source, log = false) { TodayLayout.remove(it, id) }

    /**
     * "Undo" of [removeCard]: puts [card] back at [index] of the cards on the screen (the index it had before it was removed), through
     * the same write as adding, so the stored order of the other cards is kept. Does nothing when the card is already there.
     */
    fun restoreCard(card: TodayCardId, index: Int) = restoreCard(card, index, AnalyticsValues.SOURCE_TODAY)

    fun restoreCard(card: TodayCardId, index: Int, source: String) =
        editCards(AnalyticsValues.EDIT_ADD, card, source, log = false) { TodayLayout.insert(it, card, index) }

    fun addCard(id: TodayCardId) = addCard(id, AnalyticsValues.SOURCE_TODAY)
    fun addCard(id: TodayCardId, source: String) = editCards(AnalyticsValues.EDIT_ADD, id, source) { TodayLayout.add(it, id) }

    fun moveCard(from: Int, to: Int) = moveCard(from, to, AnalyticsValues.SOURCE_TODAY)
    fun moveCard(from: Int, to: Int, source: String) = editCards(AnalyticsValues.EDIT_MOVE, null, source) { TodayLayout.move(it, from, to) }

    fun moveCardUp(id: TodayCardId) = moveCardUp(id, AnalyticsValues.SOURCE_TODAY)
    fun moveCardUp(id: TodayCardId, source: String) = editCards(AnalyticsValues.EDIT_MOVE, id, source) { TodayLayout.moveUp(it, id) }

    fun moveCardDown(id: TodayCardId) = moveCardDown(id, AnalyticsValues.SOURCE_TODAY)
    fun moveCardDown(id: TodayCardId, source: String) = editCards(AnalyticsValues.EDIT_MOVE, id, source) { TodayLayout.moveDown(it, id) }

    fun moveCardFirst(id: TodayCardId) = moveCardFirst(id, AnalyticsValues.SOURCE_TODAY)
    fun moveCardFirst(id: TodayCardId, source: String) = editCards(AnalyticsValues.EDIT_MOVE, id, source) { TodayLayout.moveFirst(it, id) }

    /** Back to the cards the goals give by default ("Reset the cards"). */
    fun resetCards() = resetCards(AnalyticsValues.SOURCE_TODAY)

    fun resetCards(source: String) {
        todayPrefs.resetCards()
        logCardEdit(AnalyticsValues.EDIT_RESET, null, source)
    }

    // -- Tabs ----------------------------------------------------------------------------------------------------------

    /** Shows or hides the Today tab. Hiding it (the empty state, the last row of the edit mode) also ends the edit mode. */
    fun setTodayTabVisible(visible: Boolean) = setTodayTabVisible(visible, AnalyticsValues.SOURCE_TODAY)

    fun setTodayTabVisible(visible: Boolean, source: String) {
        val was = todayPrefs.settings.value.todayVisible
        todayPrefs.setTodayVisible(visible)
        if (!visible) editing.value = false
        if (was != visible) {
            AppTelemetry.logEvent(
                AnalyticsEvents.TODAY_TAB_VISIBILITY,
                mapOf(AnalyticsParams.TODAY_TAB to if (visible) AnalyticsValues.TAB_SHOWN else AnalyticsValues.TAB_HIDDEN, AnalyticsParams.SOURCE to source),
            )
        }
    }

    /** Today first (true) or second (false) on the bar. */
    fun setTodayTabFirst(first: Boolean) = todayPrefs.setTodayFirst(first)

    // -- Celebration -------------------------------------------------------------------------------------------

    /** The "all done" line was shown and celebrated: it does not play again today. */
    fun markAllDoneCelebrated() = todayPrefs.markAllDone(today.value)

    private companion object {
        const val MINUTE_TICK_MS = 5 * 60 * 1000L

        /** A pause after the last tap of the minutes stepper before the pace of the plan is counted. */
        const val PACE_DEBOUNCE_MS = 150L

        /** 0 for Monday up to 6 for Sunday (1 January 1970 was a Thursday). */
        fun weekdayOf(epochDay: Int): Int = (((epochDay + 3) % 7) + 7) % 7
    }
}
