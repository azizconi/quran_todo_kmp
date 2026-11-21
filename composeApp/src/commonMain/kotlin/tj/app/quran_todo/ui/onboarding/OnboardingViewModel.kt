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
import tj.app.quran_todo.presentation.home.HomeViewModel
import tj.app.quran_todo.ui.home.HomeRows
import tj.app.quran_todo.ui.home.QuranIndex
import tj.app.quran_todo.ui.home.RowsInput
import tj.app.quran_todo.ui.home.SurahRowUi
import tj.app.quran_todo.ui.state.OnboardingGoal
import tj.app.quran_todo.ui.state.ReaderLayout
import tj.app.quran_todo.ui.state.UiPrefs
import tj.app.quran_todo.ui.state.analyticsName

/** What the last button of the onboarding opens. */
enum class OnboardingExit(val analyticsName: String) {
    /** Home with the first lesson over it. */
    Lesson("lesson"),

    /** Home. */
    Later("later"),

    /** Home with Al-Fatihah in the reader over it ("Just read and listen for now" link). */
    Reader("reader"),
}

/** The way of reading that is preselected on the reading-mode step: the text reader, the app's default (`UiPrefs.readerLayout`). */
val DefaultReaderLayout: ReaderLayout = ReaderLayout.LIST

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
    /** The way of reading chosen on the "How do you want to read?" step (the text reader until the person picks the book). */
    val readerLayout: ReaderLayout = DefaultReaderLayout,
    /** True when this platform walks the reading-mode step (Android); the progress bar counts it. */
    val readingModeStep: Boolean = false,
) {
    val segmentCount: Int get() = OnboardingFlow.pathFor(readingModeStep).size
    val segmentIndex: Int get() = OnboardingFlow.segmentIndex(position, readingModeStep)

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
    /**
     * Whether this platform walks the "How do you want to read?" step: Android passes true, iOS keeps the default (false), so its
     * path, its writes and its events stay as they were.
     */
    private val readingModeStep: Boolean = false,
) : ViewModel() {

    private data class Choices(
        val position: FlowPosition,
        val selection: PlanSelection,
        val readerLayout: ReaderLayout = DefaultReaderLayout,
    )

    private val choices = MutableStateFlow(restore())
    private val finishing = MutableStateFlow(false)
    private val language = MutableStateFlow(LanguageStorage.getSavedLanguage() ?: LanguageStorage.getDeviceLanguage())
    private val events = Channel<OnboardingEvent>(Channel.BUFFERED)
    private val finisher = OnboardingFinisher(hifz) { uiPrefs.setOnboardingCompleted() }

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

    private data class Core(val choices: Choices, val finishing: Boolean, val today: Int)

    private val core: Flow<Core> = combine(choices, finishing, ticker.day, ::Core)

    val ui: StateFlow<OnboardingUi> = combine(core, catalog, lessonMinutes) { core, catalog, minutes ->
        val c = core.choices
        val selection = c.selection
        OnboardingUi(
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
            readerLayout = c.readerLayout,
            readingModeStep = readingModeStep,
        )
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(StopTimeoutMillis), OnboardingUi(position = choices.value.position, readerLayout = choices.value.readerLayout, readingModeStep = readingModeStep))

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

    /** "Next". */
    fun next() {
        OnboardingFlow.next(choices.value.position, readingModeStep)?.let(::moveTo)
    }

    /** "Back" (the arrow and the system gesture). False on the first step: back then leaves the app. */
    fun back(): Boolean {
        val previous = OnboardingFlow.back(choices.value.position, readingModeStep) ?: return false
        moveTo(previous)
        return true
    }

    private fun saveGoal(goal: GoalChoice) {
        when (goal) {
            GoalChoice.Memorize -> uiPrefs.setOnboardingGoals(setOf(OnboardingGoal.MEMORIZE))
            GoalChoice.Read -> uiPrefs.setOnboardingGoals(setOf(OnboardingGoal.READ, OnboardingGoal.LISTEN))
        }
    }

    // -- Choices ------------------------------------------------------------------------------

    /** A card of the reading-mode step. Kept here and in the saved state; written to `UiPrefs` by [finish], with the rest. */
    fun chooseReaderLayout(layout: ReaderLayout) = update { it.copy(readerLayout = layout) }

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

    /**
     * The last button. In one coroutine: the known surahs, the plan, the "passed" flag; then [OnboardingEvent.Finished]. A failure is
     * reported and the screen stays; a repeated press is turned away while writing and after success.
     */
    fun finish(exit: OnboardingExit) {
        val c = choices.value
        val memorize = exit != OnboardingExit.Reader
        val today = ticker.day.value
        val commit = OnboardingCommit(
            known = if (memorize) c.selection.known else emptyList(),
            plan = if (memorize) OnboardingPlanMath.planToSave(c.selection, today) else null,
        )
        viewModelScope.launch {
            finishing.value = true
            saveGoal(if (memorize) GoalChoice.Memorize else GoalChoice.Read)
            // The chosen way of reading is written with the rest, before the exit: the "just read" exit opens it. Without the step
            // (iOS) nothing is written.
            if (readingModeStep) uiPrefs.setReaderLayout(c.readerLayout, AnalyticsValues.SOURCE_ONBOARDING)
            val result = finisher.finish(commit, today)
            finishing.value = false
            when (result) {
                FinishResult.Done -> {
                    logCompleted(c, exit, memorize)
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

    private fun logCompleted(c: Choices, exit: OnboardingExit, memorize: Boolean) {
        val goal = if (memorize) GoalChoice.Memorize else GoalChoice.Read
        val params = mapOf(
            "goal" to goal.analyticsName,
            "preset" to if (memorize) (c.selection.preset?.analyticsName ?: "none") else "none",
            "pace" to if (memorize) OnboardingPlanMath.effectivePerDay(c.selection, ticker.day.value).toString() else "0",
            "known" to OnboardingPlanMath.knownBucket(if (memorize) c.selection.known.size else 0),
            "reminder" to if (uiPrefs.reminderEnabled.value) "on" else "off",
            "action" to exit.analyticsName,
        )
        AppTelemetry.logEvent(
            name = AnalyticsEvents.ONBOARDING_COMPLETED,
            params = if (readingModeStep) params + (AnalyticsParams.READER to c.readerLayout.analyticsName) else params,
        )
    }

    private fun logStep(position: FlowPosition) {
        // The old event stays (the funnel built on it keeps working); the screen_view puts each step in the screens report.
        AppTelemetry.logEvent(AnalyticsEvents.ONBOARDING_STEP, mapOf(AnalyticsParams.STEP to position.analyticsName))
        AppTelemetry.logScreen(position.screenName)
        if (position.step == OnboardingStep.ReadingMode) {
            AppTelemetry.logEvent(AnalyticsEvents.READING_MODE_SHOWN, mapOf(AnalyticsParams.MODE to DefaultReaderLayout.analyticsName))
        }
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
        handle[KEY_READER] = c.readerLayout.name
    }

    private fun restore(): Choices {
        val default = PlanSelection()
        // A saved step that this path does not walk (a state of another build, or the reading-mode step on iOS) starts from the top.
        val step = OnboardingFlow.restoreStep(handle.get<String>(KEY_STEP), readingModeStep)
        val readerLayout = handle.get<String>(KEY_READER)
            ?.let { name -> ReaderLayout.entries.firstOrNull { it.name == name } }
            ?: DefaultReaderLayout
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
        return Choices(position = FlowPosition(step), selection = selection, readerLayout = readerLayout)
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
        const val KEY_READER = "reader_layout"
    }
}
