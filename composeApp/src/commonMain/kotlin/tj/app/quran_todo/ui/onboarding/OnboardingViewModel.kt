package tj.app.quran_todo.ui.onboarding

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import tj.app.quran_todo.common.analytics.AnalyticsEvents
import tj.app.quran_todo.common.analytics.AnalyticsParams
import tj.app.quran_todo.common.analytics.AnalyticsValues
import tj.app.quran_todo.common.analytics.AppTelemetry
import tj.app.quran_todo.common.analytics.SettingTelemetry
import tj.app.quran_todo.common.i18n.AppLanguage
import org.koin.core.parameter.parametersOf
import org.koin.mp.KoinPlatform
import tj.app.quran_todo.common.i18n.LanguageStorage
import tj.app.quran_todo.data.database.entity.quran.SurahWithAyahs
import tj.app.quran_todo.hifz.EpochDayTicker
import tj.app.quran_todo.hifz.HifzRepository
import tj.app.quran_todo.hifz.model.AyahRange
import tj.app.quran_todo.hifz.schedule.HifzConstants
import tj.app.quran_todo.ui.state.HomeViewModel
import tj.app.quran_todo.ui.home.HomeRows
import tj.app.quran_todo.ui.home.QuranIndex
import tj.app.quran_todo.ui.home.RowsInput
import tj.app.quran_todo.ui.home.SurahRowUi
import tj.app.quran_todo.ui.state.OnboardingGoal
import tj.app.quran_todo.ui.state.LastReadPosition
import tj.app.quran_todo.ui.state.UiPrefs
import tj.app.quran_todo.ui.today.Goal
import tj.app.quran_todo.ui.today.GoalMeasure
import tj.app.quran_todo.ui.today.MemorizePace
import tj.app.quran_todo.ui.today.TodayPrefs

/** What the last button of the onboarding opens. */
enum class OnboardingExit(val analyticsName: String) {
    /** Home with the first lesson over it. */
    Lesson("lesson"),

    /** Home. Removed in the clean-up package (Z); the old last screen still uses it. */
    Later("later"),

    /** Home with the reader over it: from the last place, or from Al-Fatihah. */
    Reader("reader"),

    /** Home with the scroll («Листать») over it, from Al-Fatihah 1:1. */
    Scroll("scroll"),
}

/** One-time things the screen reacts to. */
sealed interface OnboardingEvent {
    /** All is written: leave through [exit]. */
    data class Finished(val exit: OnboardingExit) : OnboardingEvent

    /** The write failed: a toast, the screen stays. */
    data object FinishFailed : OnboardingEvent
}

/** Everything the screen draws. */
data class OnboardingUi(
    val position: FlowPosition = FlowPosition.First,
    val selection: PlanSelection = PlanSelection(),
    /** The 114 rows with the names in the language of the app; empty until the surah list is there. */
    val catalog: List<SurahRowUi> = emptyList(),
    /** One card per preset, with the first lesson counted with nothing known (the "known" step comes after the presets). */
    val presets: List<PresetInfo> = emptyList(),
    val firstLesson: AyahRange? = null,
    /** The estimate of the first lesson in minutes; null until counted (or when it can not be). */
    val lessonMinutes: Int? = null,
    val forecast: OnboardingForecast = OnboardingForecast(0, 0, 0, null, null, false),
    val today: Int = 0,
    val finishing: Boolean = false,
    /** The goals chosen on the "Goals" step; empty until the person chooses (then "Next" is off). */
    val goals: Set<Goal> = emptySet(),
    /** The measures of the day: pages (Read), ayahs (Understand), minutes (Memorize); the defaults until stepped. */
    val pages: Int = GoalMeasure.PAGES_DEFAULT,
    val ayahs: Int = GoalMeasure.AYAHS_DEFAULT,
    val minutes: Int = GoalMeasure.MINUTES_DEFAULT,
    /** New ayahs a day that [minutes] give for the chosen list ("about N new ayahs a day"); null without the goal Memorize or until counted. */
    val perDayForMinutes: Int? = null,
    /** Whether the Today tab is shown ("Show the Today tab"). */
    val todayVisible: Boolean = true,
    /** What the last step draws: a small Today (or the Quran strip) and the tab bar. */
    val preview: ScreenPreviewUi = ScreenPreviewUi(),
    /** The one button of the last step. */
    val firstAction: FirstAction = FirstAction.READ_FROM_START,
    /** The place "Continue from ..." names; null when nothing was read yet. */
    val continuePlace: LastReadPosition? = null,
) {
    val segmentCount: Int get() = OnboardingFlow.segmentCount(goals)
    val segmentIndex: Int get() = OnboardingFlow.segmentIndex(position, goals)

    fun surahName(number: Int): String? = catalog.firstOrNull { it.number == number }?.name
}

/**
 * Creates the [OnboardingViewModel] with the [androidx.lifecycle.SavedStateHandle] of the navigation entry. Koin's own
 * `koinViewModel` does not hand a `SavedStateHandle` to a definition, so the handle is made here, from the creation extras of the
 * entry, and passed to the Koin definition (`onboardingUiModule`) as a parameter; everything else comes from Koin through `get()`.
 */
val OnboardingViewModelFactory: ViewModelProvider.Factory = viewModelFactory {
    initializer { KoinPlatform.getKoin().get<OnboardingViewModel> { parametersOf(createSavedStateHandle()) } }
}

/**
 * State of the onboarding. The step and every choice live here and in the [SavedStateHandle], so a killed process
 * continues from the same step; **nothing of the progress is written until the last screen** ([finish], through
 * [OnboardingFinisher] and `HifzRepository` only). The language, the font and the theme are applied at once through the root's
 * setters by the screen, the goal is written to `UiPrefs` by the last button. The reminder is not asked here; it stays at its stored default.
 *
 * The shared `HomeViewModel` (the Quran text and the surah names) and `HifzRepository` arrive through the constructor, never
 * `koinViewModel`: they are singletons (docs/redesign/API.md).
 */
@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
class OnboardingViewModel(
    private val handle: SavedStateHandle,
    private val home: HomeViewModel,
    private val hifz: HifzRepository,
    private val ticker: EpochDayTicker,
    private val uiPrefs: UiPrefs,
    private val todayPrefs: TodayPrefs,
) : ViewModel() {

    private data class Choices(
        val position: FlowPosition,
        val selection: PlanSelection,
        val goals: Set<Goal> = emptySet(),
        val pages: Int = GoalMeasure.PAGES_DEFAULT,
        val ayahs: Int = GoalMeasure.AYAHS_DEFAULT,
        /** Null until the person stepped it or left the "Measures" step: then the plan keeps the pace of the old pace row. */
        val minutes: Int? = null,
        val todayVisible: Boolean = true,
    )

    private val choices = MutableStateFlow(restore())
    private val finishing = MutableStateFlow(false)
    private val language = MutableStateFlow(LanguageStorage.getSavedLanguage() ?: LanguageStorage.getDeviceLanguage())
    private val events = Channel<OnboardingEvent>(Channel.BUFFERED)
    private val finisher = OnboardingFinisher(hifz, writeScreen = ::writeScreen) { uiPrefs.setOnboardingCompleted() }

    /** One-shot events. */
    val eventFlow: Flow<OnboardingEvent> = events.receiveAsFlow()

    @kotlin.concurrent.Volatile
    private var cachedIndex: Pair<List<SurahWithAyahs>, QuranIndex>? = null

    private fun indexFor(complete: List<SurahWithAyahs>): QuranIndex {
        cachedIndex?.takeIf { it.first === complete }?.let { return it.second }
        return QuranIndex.from(complete).also { cachedIndex = complete to it }
    }

    private val quran = home.uiState
        .map { Triple(it.surahList, it.chapterNames, it.completeQuran) }
        .distinctUntilChanged { a, b -> a.first === b.first && a.second === b.second && a.third === b.third }

    /** The 114 rows with the names in the language of the app (the same rule as on the home screen). */
    private val catalog: Flow<List<SurahRowUi>> = combine(quran, language) { (surahList, chapterNames, complete), language ->
        HomeRows.build(
            RowsInput(
                language = language,
                surahList = surahList,
                index = indexFor(complete),
                chapterNames = chapterNames,
                statuses = emptyMap(),
                coveredAyahs = emptyMap(),
                currentPlanSurah = null,
                pinned = emptySet(),
            ),
        )
    }.flowOn(Dispatchers.Default)

    /** The estimate of the first lesson, counted by the repository's own formulas (a read; nothing is written). */
    private val lessonMinutes: Flow<Int?> = combine(choices, ticker.day) { c, today -> OnboardingPlanMath.firstLesson(c.selection, today) }
        .distinctUntilChanged()
        .debounce(EstimateDebounceMillis)
        .mapLatest { range -> range?.let { estimate(it) } }

    /** New ayahs a day that the chosen minutes give (decision 6); null without the goal Memorize. */
    private val perDayForMinutes: Flow<Int?> = choices
        .map { c -> if (Goal.MEMORIZE in c.goals) Triple(c.selection.queue, c.selection.known, c.minutes ?: GoalMeasure.MINUTES_DEFAULT) else null }
        .distinctUntilChanged()
        .debounce(EstimateDebounceMillis)
        .mapLatest { key -> key?.let { (queue, known, minutes) -> paceFor(queue, known, minutes) } }

    /**
     * The pace the chosen minutes give for the list as it will be saved: the known surahs of the "known" step are out of the way (the
     * plan starts after them), and the same [MemorizePace] as the "My goals" sheet counts it. Recounted at "Ready" and at the end.
     */
    private suspend fun paceFor(queue: List<Int>, known: List<Int>, minutes: Int): Int {
        val start = OnboardingPlanMath.firstLesson(queue, known, HifzConstants.DAILY_NEW_MIN) ?: return HifzConstants.DAILY_NEW_MAX
        return MemorizePace.perDayFrom(minutes, start.surah, start.startAyah) { range -> estimateSeconds(range) }
    }

    private data class Core(val choices: Choices, val finishing: Boolean, val today: Int)

    private val core: Flow<Core> = combine(choices, finishing, ticker.day, ::Core)

    private data class Extras(val perDay: Int?, val lastRead: LastReadPosition?)

    private val extras: Flow<Extras> = combine(perDayForMinutes, uiPrefs.lastReadPosition, ::Extras)

    val ui: StateFlow<OnboardingUi> = combine(core, catalog, lessonMinutes, extras) { core, catalog, minutes, extras ->
        val c = core.choices
        val selection = c.selection
        val shownMinutes = c.minutes ?: GoalMeasure.MINUTES_DEFAULT
        OnboardingUi(
            goals = c.goals,
            pages = c.pages,
            ayahs = c.ayahs,
            minutes = shownMinutes,
            perDayForMinutes = extras.perDay,
            todayVisible = c.todayVisible,
            preview = OnboardingPreview.of(c.goals, c.pages, c.ayahs, shownMinutes, c.todayVisible, extras.lastRead),
            firstAction = OnboardingPreview.firstAction(c.goals, extras.lastRead),
            continuePlace = extras.lastRead,
            position = c.position,
            selection = selection,
            catalog = catalog,
            presets = PresetChoice.entries.map {
                OnboardingPlanMath.presetInfo(it, selection.customQueue, emptyList(), OnboardingPlanMath.effectivePerDay(selection, core.today))
            },
            firstLesson = OnboardingPlanMath.firstLesson(selection, core.today),
            lessonMinutes = minutes,
            forecast = OnboardingPlanMath.forecast(selection, core.today),
            today = core.today,
            finishing = core.finishing,
        )
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(StopTimeoutMillis), OnboardingUi(position = choices.value.position))

    init {
        // From now on a half-passed onboarding is not mistaken for an old install that only updated.
        uiPrefs.markOnboardingStarted()
        logStep(choices.value.position)
        // The surah grid shows the names of the app language, as Home does; Home is not open yet to load them.
        home.loadChapterNames(language.value)
    }

    fun setLanguage(next: AppLanguage) {
        if (language.value == next) return
        language.value = next
        home.loadChapterNames(next)
    }

    /** "System" in the theme control; light and dark go through the root's mode setter. */
    val themeFollowsSystem: StateFlow<Boolean> = uiPrefs.themeFollowsSystem

    /** Quiet: the onboarding is not a change of a setting (`setting_changed` is for the settings of a person who is in the app). */
    fun setThemeFollowsSystem(value: Boolean) = SettingTelemetry.quietly { uiPrefs.setThemeFollowsSystem(value) }

    /** The "anonymous statistics" switch of the last screen (the same switch as in the settings). */
    val analyticsEnabled: StateFlow<Boolean> = uiPrefs.analyticsEnabled

    fun setAnalyticsEnabled(value: Boolean) = uiPrefs.setAnalyticsEnabled(value)

    // -- Moving -------------------------------------------------------------------------------

    private fun update(change: (Choices) -> Choices) {
        val next = change(choices.value)
        choices.value = next
        save(next)
    }

    private fun moveTo(position: FlowPosition) {
        update { it.copy(position = position) }
        logStep(position)
    }

    /**
     * "Next". On the "Goals" step it does nothing while no goal is chosen. Leaving "Measures" with the goal Memorize fixes the shown
     * minutes (the plan then follows them, decision 6).
     */
    fun next() {
        val c = choices.value
        if (c.position.step == OnboardingStep.Goals && c.goals.isEmpty()) return
        val target = OnboardingFlow.next(c.position, c.goals) ?: return
        if (c.position.step == OnboardingStep.Measures && Goal.MEMORIZE in c.goals && c.minutes == null) {
            update { it.copy(minutes = GoalMeasure.MINUTES_DEFAULT) }
        }
        moveTo(target)
    }

    /** "Back" (the arrow and the system gesture). False on the first step: back then leaves the app. */
    fun back(): Boolean {
        val c = choices.value
        val previous = OnboardingFlow.back(c.position, c.goals) ?: return false
        moveTo(previous)
        return true
    }

    /**
     * Moves to [step] without any other effect, for a screen that has no UI for a step of the path and passes over it. A step that is
     * not on the path of the chosen goals is ignored.
     */
    fun goTo(step: OnboardingStep) {
        val c = choices.value
        if (step !in OnboardingFlow.path(c.goals) || step == c.position.step) return
        moveTo(FlowPosition(step))
    }

    // -- Goals and measures -------------------------------------------------------------------

    /** Switches [goal] on or off on the "Goals" step. */
    fun toggleGoal(goal: Goal) = update { c ->
        c.copy(goals = if (goal in c.goals) c.goals - goal else c.goals + goal)
    }

    fun setPages(value: Int) = update { it.copy(pages = GoalMeasure.pages(value)) }

    fun setAyahs(value: Int) = update { it.copy(ayahs = GoalMeasure.ayahs(value)) }

    fun setMinutes(value: Int) = update { it.copy(minutes = GoalMeasure.minutes(value)) }

    /** One step of the measure of [goal] up or down (the scales of `GoalMeasure.steps`); at the end of the scale nothing changes. */
    fun stepMeasure(goal: Goal, up: Boolean) {
        val c = choices.value
        val current = when (goal) {
            Goal.READ -> c.pages
            Goal.MEANING -> c.ayahs
            Goal.MEMORIZE -> c.minutes ?: GoalMeasure.MINUTES_DEFAULT
        }
        val next = if (up) GoalMeasure.stepUp(goal, current) else GoalMeasure.stepDown(goal, current)
        if (next == current) return
        when (goal) {
            Goal.READ -> setPages(next)
            Goal.MEANING -> setAyahs(next)
            Goal.MEMORIZE -> setMinutes(next)
        }
    }

    /** "Show the Today tab" of the last step. */
    fun setTodayVisible(value: Boolean) = update { it.copy(todayVisible = value) }

    // -- Choices ------------------------------------------------------------------------------

    private fun editSelection(change: (PlanSelection) -> PlanSelection) = update { it.copy(selection = change(it.selection)) }

    fun toggleKnown(surah: Int) = editSelection { selection ->
        val known = if (surah in selection.known) selection.known - surah else (selection.known + surah).sorted()
        selection.copy(known = known)
    }

    fun addKnown(surah: Int) = editSelection { selection ->
        if (surah in selection.known || surah !in 1..114) selection else selection.copy(known = (selection.known + surah).sorted())
    }

    fun choosePreset(preset: PresetChoice) = editSelection { it.copy(preset = preset) }

    fun addCustom(surah: Int) = editSelection { selection ->
        if (surah in selection.customQueue || surah !in 1..114) selection else selection.copy(customQueue = selection.customQueue + surah)
    }

    fun removeCustom(surah: Int) = editSelection { it.copy(customQueue = it.customQueue - surah) }

    fun setPerDay(value: Int) = editSelection { it.copy(perDay = value.coerceIn(MinPerDay, MaxPerDay)) }

    // -- The end ------------------------------------------------------------------------------

    /** The last button: the first action of the chosen goals ([OnboardingUi.firstAction]). */
    fun finish() {
        val c = choices.value
        finish(OnboardingPreview.firstAction(c.goals, uiPrefs.lastReadPosition.value).exit)
    }

    /**
     * The last button. In one coroutine: the known surahs, the plan, the screen settings (goals, measures, the Today tab, the cards), the
     * "passed" flag; then [OnboardingEvent.Finished]. A failure is reported and the screen stays; a repeated press is turned away while
     * writing and after success.
     *
     * [OnboardingExit.Reader] means "no plan": a person who chose Memorize but leaves through the reader (the old "just read" link) is
     * saved with the goal Read instead. With no goal chosen the exit decides (Reader: Read; Scroll: Understand; else Memorize).
     */
    fun finish(exit: OnboardingExit) {
        val c = choices.value
        val goals = effectiveGoals(c.goals, exit)
        val memorize = Goal.MEMORIZE in goals
        val today = ticker.day.value
        viewModelScope.launch {
            finishing.value = true
            val perDay = if (memorize && c.minutes != null) {
                paceFor(c.selection.queue, c.selection.known, c.minutes)
            } else {
                c.selection.perDay
            }
            val selection = c.selection.copy(perDay = perDay)
            val commit = OnboardingCommit(
                known = if (memorize) selection.known else emptyList(),
                plan = if (memorize) OnboardingPlanMath.planToSave(selection, today) else null,
                screen = ScreenCommit(
                    goals = goals,
                    pages = c.pages,
                    ayahs = c.ayahs,
                    minutes = c.minutes ?: GoalMeasure.MINUTES_DEFAULT,
                    todayVisible = c.todayVisible,
                ),
            )
            val result = finisher.finish(commit, today)
            finishing.value = false
            when (result) {
                FinishResult.Done -> {
                    logCompleted(c, goals, exit, memorize, perDay)
                    events.send(OnboardingEvent.Finished(exit))
                }
                is FinishResult.Failed -> {
                    AppTelemetry.logError(throwable = result.error, context = "onboarding_finish_failed")
                    events.send(OnboardingEvent.FinishFailed)
                }
                FinishResult.Busy -> Unit
            }
        }
    }

    private fun effectiveGoals(chosen: Set<Goal>, exit: OnboardingExit): Set<Goal> = when {
        chosen.isEmpty() -> when (exit) {
            OnboardingExit.Reader -> setOf(Goal.READ)
            OnboardingExit.Scroll -> setOf(Goal.MEANING)
            OnboardingExit.Lesson, OnboardingExit.Later -> setOf(Goal.MEMORIZE)
        }
        exit == OnboardingExit.Reader && Goal.MEMORIZE in chosen -> chosen - Goal.MEMORIZE + Goal.READ
        else -> chosen
    }

    /** What the last step writes besides the plan (see [OnboardingFinisher]); every line only sets a value, so a repeat is safe. */
    private fun writeScreen(screen: ScreenCommit) {
        val goals = screen.goals
        uiPrefs.setOnboardingGoals(
            buildSet {
                if (Goal.MEMORIZE in goals) add(OnboardingGoal.MEMORIZE)
                if (Goal.READ in goals || Goal.MEANING in goals) add(OnboardingGoal.READ)
            },
        )
        todayPrefs.saveGoals(goals)
        if (Goal.READ in goals) todayPrefs.setPages(screen.pages)
        if (Goal.MEANING in goals) todayPrefs.setAyahs(screen.ayahs)
        if (Goal.MEMORIZE in goals) todayPrefs.setMinutes(screen.minutes)
        todayPrefs.setTodayVisible(screen.todayVisible)
        todayPrefs.resetCards()
    }

    private fun logCompleted(c: Choices, goals: Set<Goal>, exit: OnboardingExit, memorize: Boolean, perDay: Int) {
        val primary = Goal.primary(goals)
        val params = mapOf(
            AnalyticsParams.GOAL to (primary?.key ?: "none"),
            AnalyticsParams.GOALS to Goal.analyticsValue(goals),
            AnalyticsParams.TODAY_TAB to if (c.todayVisible) AnalyticsValues.TAB_SHOWN else AnalyticsValues.TAB_HIDDEN,
            AnalyticsParams.PRESET to if (memorize) (c.selection.preset?.analyticsName ?: "none") else "none",
            AnalyticsParams.PACE to if (memorize) perDay.toString() else "0",
            AnalyticsParams.KNOWN to OnboardingPlanMath.knownBucket(if (memorize) c.selection.known.size else 0),
            AnalyticsParams.REMINDER to if (uiPrefs.reminderEnabled.value) "on" else "off",
            AnalyticsParams.ACTION to exit.analyticsName,
        )
        AppTelemetry.logEvent(name = AnalyticsEvents.ONBOARDING_COMPLETED, params = params)
    }

    private fun logStep(position: FlowPosition) {
        // The old event stays (the funnel built on it keeps working); the screen_view puts each step in the screens report.
        AppTelemetry.logEvent(AnalyticsEvents.ONBOARDING_STEP, mapOf(AnalyticsParams.STEP to position.analyticsName))
        AppTelemetry.logScreen(position.screenName)
    }

    private suspend fun estimateSeconds(range: AyahRange): Int? = try {
        hifz.estimateSeconds(range.surah, range.startAyah, range.endAyah, isNew = true)
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (error: Exception) {
        AppTelemetry.logError(throwable = error, context = "onboarding_estimate_failed")
        null
    }

    private suspend fun estimate(range: AyahRange): Int? = try {
        hifz.estimateMinutes(range.surah, range.startAyah, range.endAyah, isNew = true)
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (error: Exception) {
        AppTelemetry.logError(throwable = error, context = "onboarding_estimate_failed")
        null
    }

    // -- Saved state --------------------------------------------------------------------------

    private fun save(c: Choices) {
        handle[KEY_STEP] = c.position.step.name
        handle[KEY_KNOWN] = c.selection.known.toIntArray()
        handle[KEY_PRESET] = c.selection.preset?.name.orEmpty()
        handle[KEY_CUSTOM] = c.selection.customQueue.toIntArray()
        handle[KEY_PER_DAY] = c.selection.perDay
        handle[KEY_GOALS] = Goal.encode(c.goals)
        handle[KEY_PAGES] = c.pages
        handle[KEY_AYAHS] = c.ayahs
        if (c.minutes != null) handle[KEY_MINUTES] = c.minutes else handle.remove<Int>(KEY_MINUTES)
        handle[KEY_TODAY_VISIBLE] = c.todayVisible
    }

    private fun restore(): Choices {
        val default = PlanSelection()
        val goals = Goal.decode(handle.get<String>(KEY_GOALS))
        // A saved step that this path does not walk (a state of another build, the old "Preset") starts from the top.
        val step = OnboardingFlow.restoreStep(handle.get<String>(KEY_STEP), goals)
        val selection = PlanSelection(
            known = handle.get<IntArray>(KEY_KNOWN)?.toList() ?: default.known,
            preset = if (handle.contains(KEY_PRESET)) {
                handle.get<String>(KEY_PRESET)?.let { name -> PresetChoice.entries.firstOrNull { it.name == name } }
            } else {
                default.preset
            },
            customQueue = handle.get<IntArray>(KEY_CUSTOM)?.toList() ?: default.customQueue,
            perDay = (handle.get<Int>(KEY_PER_DAY) ?: default.perDay).coerceIn(MinPerDay, MaxPerDay),
        )
        return Choices(
            position = FlowPosition(step),
            selection = selection,
            goals = goals,
            pages = GoalMeasure.pages(handle.get<Int>(KEY_PAGES) ?: GoalMeasure.PAGES_DEFAULT),
            ayahs = GoalMeasure.ayahs(handle.get<Int>(KEY_AYAHS) ?: GoalMeasure.AYAHS_DEFAULT),
            minutes = handle.get<Int>(KEY_MINUTES)?.let(GoalMeasure::minutes),
            todayVisible = handle.get<Boolean>(KEY_TODAY_VISIBLE) ?: true,
        )
    }

    private companion object {
        const val StopTimeoutMillis = 5_000L
        const val EstimateDebounceMillis = 150L
        const val MinPerDay = 1
        const val MaxPerDay = WheelMaxPerDay

        const val KEY_STEP = "step"
        const val KEY_KNOWN = "known"
        const val KEY_PRESET = "preset"
        const val KEY_CUSTOM = "custom_queue"
        const val KEY_PER_DAY = "per_day"
        const val KEY_GOALS = "goals"
        const val KEY_PAGES = "pages"
        const val KEY_AYAHS = "ayahs"
        const val KEY_MINUTES = "minutes"
        const val KEY_TODAY_VISIBLE = "today_visible"
    }
}
