package tj.app.quran_todo.ui.update

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import tj.app.quran_todo.common.analytics.AnalyticsEvents
import tj.app.quran_todo.common.analytics.AnalyticsParams
import tj.app.quran_todo.common.analytics.AnalyticsValues
import tj.app.quran_todo.common.analytics.AppTelemetry
import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.common.i18n.code
import tj.app.quran_todo.data.translation.NoTranslationUpgrade
import tj.app.quran_todo.data.translation.TranslationUpgradeOffer
import tj.app.quran_todo.data.translation.TranslationUpgradeSource
import tj.app.quran_todo.ui.onboarding.FinishResult
import tj.app.quran_todo.ui.onboarding.OnboardingPreview
import tj.app.quran_todo.ui.onboarding.ScreenPreviewUi
import tj.app.quran_todo.ui.state.LastReadPosition
import tj.app.quran_todo.ui.state.OnboardingGoal
import tj.app.quran_todo.ui.state.UiPrefs
import tj.app.quran_todo.ui.today.Goal
import tj.app.quran_todo.ui.today.GoalMeasure
import tj.app.quran_todo.ui.today.GoalsResolver
import tj.app.quran_todo.ui.today.TabConfig
import tj.app.quran_todo.ui.today.TodayCardId
import tj.app.quran_todo.ui.today.TodayLayout
import tj.app.quran_todo.ui.today.TodayPrefs

/** Everything the welcome draws. The values are those of the person's edits laid over what was filled in from the older version. */
@Immutable
data class UpdateWelcomeUi(
    /** False until the plan and the reading plan are known (the goals are derived from them). */
    val loaded: Boolean = false,
    val step: UpdateStep = UpdateStep.Changes,
    val goals: Set<Goal> = emptySet(),
    val pages: Int = GoalMeasure.PAGES_DEFAULT,
    val ayahs: Int = GoalMeasure.AYAHS_DEFAULT,
    val minutes: Int = GoalMeasure.MINUTES_DEFAULT,
    val todayVisible: Boolean = true,
    /**
     * Today is the first tab (false: the Quran is first). People who update come to read, so this starts false unless they stored a choice.
     * Without Today on the bar the Quran is the main tab whatever this says.
     */
    val todayFirst: Boolean = false,
    /** What the last step draws (the rings, the first cards, the bar); built by [OnboardingPreview.of]. */
    val preview: ScreenPreviewUi = ScreenPreviewUi(),
    /** The migration changed the translation of the language: the line of the last step; null when there is nothing to say. */
    val translation: TranslationUpgradeOffer? = null,
    val keepPreviousTranslation: Boolean = false,
    /** The switch of the anonymous statistics: off until the person turns it on. */
    val analytics: Boolean = false,
    /** Memorize is off but a plan exists: the note "the cards go, the plan stays". */
    val showKeepPlanNote: Boolean = false,
    val finishing: Boolean = false,
    /** The person has a reading place: the first card of Today then continues from it; without one it says "Start with Al-Fatihah". */
    val readingStarted: Boolean = false,
) {
    val stepCount: Int get() = UpdateWelcomeFlow.count
    val stepIndex: Int get() = UpdateWelcomeFlow.index(step)

    /** "Next" works (on the goals step at least one goal must be on). */
    val canContinue: Boolean get() = step != UpdateStep.Goals || goals.isNotEmpty()
}

/**
 * State of the welcome for people who updated (phase 5, A). Starting values are what [GoalsResolver] derives from the older version
 * (the onboarding goals, a plan, a reading plan) and what [TodayPrefs] holds; the person edits them over four steps. Nothing is
 * written until [finish]; [skip] ("Keep as it is", and closing the welcome) writes only the two flags that say the welcome was
 * seen. [finish] writes in one pass, may be called twice, and **never touches the plan of memorization**: turning "Memorize" off only
 * removes its cards from the Today screen.
 */
class UpdateWelcomeViewModel(
    private val uiPrefs: UiPrefs,
    private val todayPrefs: TodayPrefs,
    /** A plan of memorization exists (the repository's `plan()` mapped to a flag). */
    hasPlan: Flow<Boolean>,
    /** A reading plan (a khatm) exists. */
    hasKhatm: Flow<Boolean>,
    lastRead: Flow<LastReadPosition?> = uiPrefs.lastReadPosition,
    private val translation: TranslationUpgradeSource = NoTranslationUpgrade,
    /**
     * The lesson's own estimate of the day in minutes (null: no lesson). Until the person saves minutes, Today shows this number, so the
     * welcome shows it too; "Keep as it is" then leaves on Today exactly what the pictures said.
     */
    lessonMinutes: Flow<Int?> = flowOf(null),
    /** False while the import of the older progress still runs: the plan may not be visible yet, so the goals are not shown or decided. */
    ready: Flow<Boolean> = flowOf(true),
) : ViewModel() {

    /** The person's edits; null means "as it was filled in". */
    private data class Edits(
        val step: UpdateStep = UpdateStep.Changes,
        val goals: Set<Goal>? = null,
        val pages: Int? = null,
        val ayahs: Int? = null,
        val minutes: Int? = null,
        val todayVisible: Boolean? = null,
        val todayFirst: Boolean? = null,
        val keepPrevious: Boolean = false,
        val analytics: Boolean? = null,
        val finishing: Boolean = false,
    )

    /** What was filled in: the goals as the Today screen derives them, and the measures and tabs as saved. */
    private class Base(val goals: Set<Goal>, val pages: Int, val ayahs: Int, val minutes: Int, val todayVisible: Boolean, val todayFirst: Boolean, val todayFirstStored: Boolean, val hasPlan: Boolean, val storedCards: List<TodayCardId>?, val minutesSaved: Boolean)

    private val edits = MutableStateFlow(Edits())
    private val offer = MutableStateFlow<TranslationUpgradeOffer?>(null)
    private var logged = false
    private var running = false
    private var finished = false

    private val base: Flow<Base> = combine(todayPrefs.settings, uiPrefs.onboardingGoals, hasPlan, hasKhatm, lessonMinutes.onStart { emit(null) }) { settings, onboarding, plan, khatm, estimate ->
        val state = GoalsResolver.state(settings, onboarding, plan, khatm)
        // The same rule as the Today screen: the saved minutes, or the lesson's own estimate until they were saved.
        val minutes = if (settings.minutesSaved) state.minutes else GoalMeasure.minutes(estimate?.takeIf { it > 0 } ?: state.minutes)
        Base(state.enabled, state.pages, state.ayahs, minutes, settings.todayVisible, UpdateWelcomeGate.startsTodayFirst(settings.todayFirstStored, settings.todayFirst), settings.todayFirstStored, plan, settings.storedCards, settings.minutesSaved)
    }

    val ui: StateFlow<UpdateWelcomeUi> = combine(base, edits, offer, lastRead, ready) { base, e, offer, lastRead, ready ->
        val goals = e.goals ?: base.goals
        val pages = e.pages ?: base.pages
        val ayahs = e.ayahs ?: base.ayahs
        val minutes = e.minutes ?: base.minutes
        val todayVisible = e.todayVisible ?: base.todayVisible
        val todayFirst = e.todayFirst ?: base.todayFirst
        UpdateWelcomeUi(
            loaded = ready,
            step = e.step,
            goals = goals,
            pages = pages,
            ayahs = ayahs,
            minutes = minutes,
            todayVisible = todayVisible,
            todayFirst = todayFirst,
            preview = OnboardingPreview.of(goals, pages, ayahs, minutes, todayVisible, lastRead).let {
                it.copy(tabs = TabConfig(todayVisible = todayVisible, todayFirst = todayFirst))
            },
            translation = offer,
            keepPreviousTranslation = e.keepPrevious && offer?.canKeepPrevious == true,
            analytics = e.analytics ?: uiPrefs.analyticsEnabled.value,
            showKeepPlanNote = base.hasPlan && Goal.MEMORIZE !in goals,
            finishing = e.finishing,
            readingStarted = lastRead != null,
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, UpdateWelcomeUi())

    init {
        viewModelScope.launch {
            offer.value = try {
                translation.offer()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                null
            }
        }
    }

    /** The welcome is on the screen: counted once. */
    fun shown() {
        if (logged) return
        logged = true
        AppTelemetry.logEvent(AnalyticsEvents.UPDATE_WELCOME_SHOWN)
        AppTelemetry.logScreen(edits.value.step.screenName)
    }

    // -- Moving ---------------------------------------------------------------------------------------------------------

    /** "Next". On the goals step it does nothing while no goal is on. */
    fun next() {
        val current = ui.value
        if (!current.canContinue) return
        val target = UpdateWelcomeFlow.next(edits.value.step) ?: return
        moveTo(target)
    }

    /** "Back". False on the first step (the system back then closes the welcome the same way as [skip]). */
    fun back(): Boolean {
        val target = UpdateWelcomeFlow.back(edits.value.step) ?: return false
        moveTo(target)
        return true
    }

    private fun moveTo(step: UpdateStep) {
        edits.update { it.copy(step = step) }
        AppTelemetry.logScreen(step.screenName)
    }

    // -- Edits ----------------------------------------------------------------------------------------------------------

    fun toggleGoal(goal: Goal) {
        val current = ui.value.goals
        edits.update { it.copy(goals = if (goal in current) current - goal else current + goal) }
    }

    fun setPages(value: Int) = edits.update { it.copy(pages = GoalMeasure.pages(value)) }

    fun setAyahs(value: Int) = edits.update { it.copy(ayahs = GoalMeasure.ayahs(value)) }

    fun setMinutes(value: Int) = edits.update { it.copy(minutes = GoalMeasure.minutes(value)) }

    /** Today (true) or the Quran (false) is the first tab. */
    fun setTodayFirst(value: Boolean) = edits.update { it.copy(todayFirst = value) }

    /** "Show Today". */
    fun setTodayVisible(value: Boolean) = edits.update { it.copy(todayVisible = value) }

    /** "Keep the previous translation" on the last step (only when the offer allows it). */
    fun keepPreviousTranslation(keep: Boolean) = edits.update { it.copy(keepPrevious = keep) }

    /** The switch of the anonymous statistics on the last step. */
    fun setAnalytics(on: Boolean) = edits.update { it.copy(analytics = on) }

    // -- Leaving --------------------------------------------------------------------------------------------------------

    /**
     * "Keep as it is" on any step, or the welcome was closed: nothing is changed; only the flags that say the welcome (and the older
     * "What's new" sheet it replaces) was seen are written, so it never comes again.
     */
    fun skip() {
        val step = edits.value.step
        AppTelemetry.logEvent(AnalyticsEvents.UPDATE_WELCOME_STEP_SKIPPED, mapOf(AnalyticsParams.STEP to step.analyticsName))
        todayPrefs.defaultQuranFirst()
        markSeen()
        finished = true
    }

    /**
     * The last button: writes the goals, the measures of the chosen goals, the tabs and the cards of the Today screen, applies the
     * choice about the translation and the statistics, and marks the welcome as seen. One pass; a second call returns [FinishResult.Done]
     * without writing. A failure leaves everything as it was (the flags are written last) and the button works again.
     */
    suspend fun finish(): FinishResult {
        if (finished) return FinishResult.Done
        if (running) return FinishResult.Busy
        running = true
        edits.update { it.copy(finishing = true) }
        return try {
            val base = base.first()
            val e = edits.value
            val goals = e.goals ?: base.goals
            val changed = write(base, e, goals)
            markSeen()
            finished = true
            AppTelemetry.logEvent(
                AnalyticsEvents.UPDATE_WELCOME_COMPLETED,
                mapOf(
                    AnalyticsParams.CHANGED to if (changed) AnalyticsValues.YES else AnalyticsValues.NO,
                    AnalyticsParams.GOALS to Goal.analyticsValue(goals),
                    AnalyticsParams.TODAY_TAB to if (e.todayVisible ?: base.todayVisible) AnalyticsValues.TAB_SHOWN else AnalyticsValues.TAB_HIDDEN,
                ),
            )
            FinishResult.Done
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            FinishResult.Failed(error)
        } finally {
            running = false
            edits.update { it.copy(finishing = false) }
        }
    }

    /** Writes the choices; true when anything differs from what was filled in. */
    private suspend fun write(base: Base, e: Edits, goals: Set<Goal>): Boolean {
        val pages = e.pages ?: base.pages
        val ayahs = e.ayahs ?: base.ayahs
        val minutes = e.minutes ?: base.minutes
        val todayVisible = e.todayVisible ?: base.todayVisible
        val todayFirst = e.todayFirst ?: base.todayFirst
        val goalsChanged = goals != base.goals
        var changed = goalsChanged

        // The goals are saved (from now on they are the person's own, not derived). The plan is never touched here.
        todayPrefs.saveGoals(goals)
        if (goalsChanged) {
            uiPrefs.setOnboardingGoals(
                buildSet {
                    if (Goal.MEMORIZE in goals) add(OnboardingGoal.MEMORIZE)
                    if (Goal.READ in goals || Goal.MEANING in goals) add(OnboardingGoal.READ)
                },
            )
        }
        if (Goal.READ in goals && pages != base.pages) { todayPrefs.setPages(pages); changed = true }
        if (Goal.MEANING in goals && ayahs != base.ayahs) { todayPrefs.setAyahs(ayahs); changed = true }
        // The minutes are saved only when the person set them (or had saved them before): until then the lesson's own estimate counts.
        if (Goal.MEMORIZE in goals && (minutes != base.minutes || base.minutesSaved)) {
            if (minutes != base.minutes) changed = true
            todayPrefs.setMinutes(minutes)
        }
        if (todayVisible != base.todayVisible) { todayPrefs.setTodayVisible(todayVisible); changed = true }
        // Nothing stored yet: the Quran-first default is written either way, so the tab never flips back to Today by itself.
        if (todayFirst != base.todayFirst || !base.todayFirstStored) { todayPrefs.setTodayFirst(todayFirst); if (todayFirst != base.todayFirst) changed = true }
        cardsAfter(base.goals, goals, base.storedCards)?.let(todayPrefs::saveCards)

        val current = offer.value
        if (e.keepPrevious && current != null && current.canKeepPrevious) {
            translation.keepPrevious(current)
            changed = true
        }
        val analytics = e.analytics
        if (analytics != null && analytics != uiPrefs.analyticsEnabled.value) {
            uiPrefs.setAnalyticsEnabled(analytics)
            changed = true
        }
        return changed
    }

    private fun markSeen() {
        uiPrefs.setUpdateWelcomeShown()
        uiPrefs.setWhatsNewShown()
    }

    companion object {
        /**
         * The cards of the Today screen after the goals went from [before] to [after] (decision 20). Unchanged goals leave the cards as
         * they are (null). Changed goals give [TodayLayout.default] for the new goals; cards the person added from the "+" sheet (those
         * that no default includes) and that the new goals allow are kept after them. A person who never arranged the cards ([stored]
         * null and nothing to keep) keeps following the goals, so nothing is written (null).
         */
        fun cardsAfter(before: Set<Goal>, after: Set<Goal>, stored: List<TodayCardId>?): List<TodayCardId>? {
            if (before == after || stored == null) return null
            // The old full default is "not edited" too: it keeps following the goals, so nothing is written.
            if (TodayLayout.isLegacyDefault(stored, before)) return null
            val default = TodayLayout.default(after)
            val inSomeDefault = TodayLayout.default(Goal.entries.toSet()).toSet() + TodayLayout.legacyDefault(Goal.entries.toSet())
            val pinned = stored.filter { it !in inSomeDefault && TodayLayout.allowed(it, after) }
            return default + pinned.filter { it !in default }
        }
    }
}
