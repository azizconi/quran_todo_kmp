package tj.app.quran_todo.ui.lesson

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import tj.app.quran_todo.common.analytics.AnalyticsEvents
import tj.app.quran_todo.common.analytics.AnalyticsParams
import tj.app.quran_todo.common.analytics.AppTelemetry
import tj.app.quran_todo.common.analytics.UsageKind
import tj.app.quran_todo.common.analytics.UsageLedger
import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.data.database.entity.quran.AyahEntity
import tj.app.quran_todo.data.database.entity.quran.SurahWithAyahs
import tj.app.quran_todo.domain.model.ChapterNameModel
import tj.app.quran_todo.hifz.EpochDayTicker
import tj.app.quran_todo.hifz.HifzRepository
import tj.app.quran_todo.hifz.model.AyahRange
import tj.app.quran_todo.hifz.model.NewPassageResult
import tj.app.quran_todo.hifz.model.ReviewGrade
import tj.app.quran_todo.hifz.schedule.LessonNewState
import tj.app.quran_todo.hifz.schedule.LessonPlan
import tj.app.quran_todo.hifz.schedule.LighterWeek
import tj.app.quran_todo.hifz.schedule.PlanForecast
import tj.app.quran_todo.hifz.schedule.ReturnInfo
import tj.app.quran_todo.hifz.schedule.WelcomeBack
import tj.app.quran_todo.ui.state.HomeViewModel
import tj.app.quran_todo.ui.state.SurahViewModel
import tj.app.quran_todo.ui.common.SurahNames
import tj.app.quran_todo.ui.i18n.summaryExtrasCopy
import tj.app.quran_todo.ui.hifz.AyahMark
import tj.app.quran_todo.ui.hifz.HifzSession
import tj.app.quran_todo.ui.hifz.HifzSessions
import tj.app.quran_todo.ui.hifz.HintLadder
import tj.app.quran_todo.ui.hifz.HintStep
import tj.app.quran_todo.ui.hifz.RecallAudio
import tj.app.quran_todo.ui.hifz.RecallAudioState
import tj.app.quran_todo.ui.playback.PlaybackController
import tj.app.quran_todo.ui.state.HifzHintMode
import tj.app.quran_todo.ui.state.LessonClock
import tj.app.quran_todo.ui.state.UiPrefs

/** What the lesson screen shows. */
@Immutable
sealed interface LessonUi {
    /** The lesson is being read from the database. */
    data object Loading : LessonUi

    /** No plan and nothing to repeat. */
    data object NoPlan : LessonUi

    /** A plan, but nothing is due today (a finished plan, or all of it was moved to later). */
    data class NothingToday(val plan: LessonPlan) : LessonUi

    /** A card to work on. [surah] and [ayahs] are the text of the card's passage; null/empty while the Quran loads. */
    data class Working(
        val plan: LessonPlan,
        val card: LessonCard,
        val progress: CardProgress,
        val surah: SurahWithAyahs?,
        val ayahs: List<AyahEntity>,
        /** The day goes review first (after a break, or while review is behind): [steps] are in that order. */
        val reviewFirst: Boolean = false,
        /** The steps of the day in the order they are done, with how many cards of each are done. */
        val steps: List<LessonStep> = emptyList(),
        /**
         * The last ayahs of the previous new passage (at most [LinkAyahs.MAX]), in the same surah: "Listen" and "Read" of a new passage show
         * them first, dimmed. Not graded, not part of the progress; empty for any other card.
         */
        val linkAyahs: List<AyahEntity> = emptyList(),
        /** The parts of a new passage (2-3 ayahs each); empty for a repetition. A passage of up to 3 ayahs is one part. */
        val chunks: List<NewChunk> = emptyList(),
        /** The part the person is on (0-based); the same as `progress.chunk`, kept inside the range of [chunks]. */
        val chunkIndex: Int = 0,
        /**
         * The ayah the Recall of the part starts from (not graded): the last ayah of the previous part, or, in the first part of a passage
         * that continues yesterday's, the last ayah of yesterday's. Null in every other phase and card.
         */
        val linkAyah: AyahEntity? = null,
        /**
         * How many times "Read" of a part is repeated now: the setting "Repeats per part" (3, 5 or 10), or [NewSteps.REDO_READS] while the
         * part is read again after "With a mistake" (`progress.redo > 0`). The screens draw "Repeat 2 of N" and the dots from this, not
         * from [NewSteps.READ_REPEATS].
         */
        val readRepeats: Int = NewSteps.READ_REPEATS,
    ) : LessonUi {
        /** The part the person is on; null for a repetition. */
        val chunk: NewChunk? get() = chunks.getOrNull(chunkIndex)

        /** The Quran text of the card is there. Without it a recall cannot start and nothing is graded. */
        val textLoaded: Boolean get() = surah != null && ayahs.isNotEmpty()

        /** The part is being read again after "With a mistake" (`Read` with 2 repeats, then the Recall of the same part again). */
        val isRedo: Boolean get() = card is LessonCard.New && progress.redo > 0

        /**
         * The Recall of a part is finished and some ayah was answered "With a mistake": the next step is to read the part again
         * ([LessonViewModel.nextChunk] does it), not to go on to the next part. The button should say so ([LessonListenCopy.redoButton]).
         */
        val partRedoPending: Boolean
            get() = card is LessonCard.New && !recallIsGraded && progress.phase == CardPhase.Recall &&
                progress.recall?.let { it.finished && it.hardAyahs.isNotEmpty() } == true && progress.redo < NewSteps.MAX_REDO_ROUNDS

        /** The passage has more than one part, so it ends with "Whole" (graded). */
        val hasWhole: Boolean get() = card is LessonCard.New && NewChunks.hasWhole(chunks)

        /**
         * The Recall that is on screen is the one that is graded: a repetition, the only part of a short passage, or "Whole". The Recall
         * of a part of a longer passage is not (the person goes on to [LessonViewModel.nextChunk]).
         */
        val recallIsGraded: Boolean
            get() = textLoaded && (card is LessonCard.Review || NewSteps.isGraded(progress.step, chunks.size))
    }

    /**
     * Everything is done. [closedNow] says the last card was finished in this visit (the celebration plays). [summary] is the end of
     * the lesson: title, numbers, the next repetitions, the "Read the meaning" target and the prayer line.
     */
    data class Summary(
        val plan: LessonPlan,
        val closedNow: Boolean,
        val steps: List<LessonStep> = emptyList(),
        val summary: LessonSummaryUi? = null,
    ) : LessonUi
}

/** What "Welcome back" shows (task U17). [bestStreak] is 0 when there is nothing worth showing. */
@Immutable
data class WelcomeBackUi(
    val missedDays: Int,
    val repetitions: Int,
    val minutes: Int,
    val hasNew: Boolean,
    val bestStreak: Int,
)

/** One-off things the screen reacts to with a toast. */
sealed interface LessonEvent {
    data object SaveFailed : LessonEvent

    /** The recitation could not be played (not downloaded and no connection): a calm line, the lesson goes on by the text. */
    data object AudioUnavailable : LessonEvent
}

/**
 * State and commands of the lesson screen. The lesson itself comes from the [HifzRepository] for the day of the
 * [EpochDayTicker]; every card is written the moment it is graded (`completeNew`, `review`), so leaving in the middle
 * loses nothing and coming back goes on with the first card that is not done. Only the position INSIDE the current
 * card (the phase, the answers so far) is kept here, and as text by the screen for a process death.
 *
 * The shared view models (Koin singletons) are injected, never obtained through `koinViewModel`.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class LessonViewModel(
    private val hifz: HifzRepository,
    private val ticker: EpochDayTicker,
    private val text: LessonText,
    private val uiPrefs: UiPrefs,
    private val playback: PlaybackController,
    /** The on-device counters of what the app is used for: a lesson step counts as memorising. */
    private val ledger: UsageLedger? = null,
) : ViewModel() {
    /** The constructor of the app: the text comes from the two shared view models. */
    constructor(
        hifz: HifzRepository,
        ticker: EpochDayTicker,
        home: HomeViewModel,
        surahViewModel: SurahViewModel,
        uiPrefs: UiPrefs,
        playback: PlaybackController,
        ledger: UsageLedger? = null,
    ) : this(hifz, ticker, SharedLessonText(home, surahViewModel), uiPrefs, playback, ledger)

    // -- Data -------------------------------------------------------------------------------------------

    private val rawLesson: Flow<LessonPlan> = hifz.lesson(ticker.day)

    /** The lesson of today as the person has it: shortened when "Short lesson" was chosen for today ([ShortLesson]). */
    private val lesson: StateFlow<LessonPlan?> = combine(rawLesson, uiPrefs.shortLessonDay) { plan, shortDay ->
        ShortLesson.applyFor(plan, shortDay) as LessonPlan?
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** "Short lesson" is on for today: Recent is skipped, it stays due. */
    fun setShortLesson(on: Boolean) = uiPrefs.setShortLessonDay(if (on) ticker.day.value else null)

    /** The forecast of the plan, for the summary. */
    val forecast: StateFlow<PlanForecast?> = hifz.forecast(ticker.day)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** How many ayahs are marked difficult right now: the summary offers the drill of them (task F2a) when there are any. */
    val hardCount: StateFlow<Int> = hifz.hardAyahs()
        .map { hard -> hard.values.sumOf { it.size } }
        .distinctUntilChanged()
        .catch { emit(0) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    /** Days in a row with a record in the log, for the summary. */
    val streak: StateFlow<Int> = hifz.streak(ticker.day)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    // -- The first lessons -----------------------------------------------------------------------------------

    /** How many lessons (days with a graded card) are in the log. */
    val completedLessons: StateFlow<Int> = ticker.day
        .flatMapLatest { day -> hifz.reviewLog(0, day) }
        .map { log -> LessonTelemetry.lessonDays(log) }
        .distinctUntilChanged()
        .catch { emit(0) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    /**
     * True only once the log is read and holds no lesson yet: the step hints ("Listen and repeat…") are for the first lesson only. False
     * while loading, so a returning person never sees them flash.
     */
    val isFirstLesson: StateFlow<Boolean> = ticker.day
        .flatMapLatest { day -> hifz.reviewLog(0, day) }
        .map { log -> LessonTelemetry.lessonDays(log) == 0 }
        .distinctUntilChanged()
        .catch { emit(false) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    /**
     * "Similar to ... - compare" is shown only after the first [FirstLessonsWithoutCompare] completed lessons: a beginner has enough to
     * do with the passage itself. False while the number is not known yet.
     */
    val showSimilarCompare: StateFlow<Boolean> = completedLessons
        .map { it >= FirstLessonsWithoutCompare }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    // -- Welcome back (task U17) ------------------------------------------------------------------------

    /** The last day of a lighter week while it holds today; null otherwise (the quiet line "Lighter week: until ..."). */
    val lighterWeekUntil: StateFlow<Int?> = combine(hifz.lighterUntil(), ticker.day) { until, day ->
        until?.takeIf { LighterWeek.isActive(it, day) }
    }
        .catch { emit(null) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val returnInfo: Flow<ReturnInfo?> = hifz.returnInfo(ticker.day).map<ReturnInfo, ReturnInfo?> { it }.catch { emit(null) }

    private var welcomeShownLogged = false

    /**
     * The screen that opens the lesson after missed days, or null when it must not show: no plan, a pause, a finished plan, nothing to
     * do, a lesson already started, fewer than [WelcomeBack.MIN_MISSED_DAYS] missed days or an answer already given for this return.
     */
    val welcomeBack: StateFlow<WelcomeBackUi?> = combine(lesson, returnInfo, uiPrefs.welcomeBackAnswered) { plan, info, answered ->
        if (plan == null || info == null) return@combine null
        val untouched = plan.recent.none { it.done } && plan.old.none { it.done } && plan.newBlock?.state != LessonNewState.DONE
        if (!plan.hasPlan || plan.paused != null || plan.planFinished || plan.isEmpty || plan.isComplete || !untouched) {
            return@combine null
        }
        if (!WelcomeBack.shouldShow(info, answered)) return@combine null
        WelcomeBackUi(
            missedDays = info.missedDays,
            repetitions = plan.recent.size + plan.old.size,
            minutes = plan.totalMinutes,
            hasNew = plan.newBlock?.state == LessonNewState.PENDING,
            bestStreak = info.bestStreak,
        )
    }
        .distinctUntilChanged()
        .onEach { ui ->
            if (ui != null && !welcomeShownLogged) {
                welcomeShownLogged = true
                AppTelemetry.logEvent(AnalyticsEvents.WELCOME_BACK_SHOWN, mapOf(AnalyticsParams.MISSED_DAYS to ui.missedDays.toString()))
            }
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** "Catch up over a few days": the lesson goes on as it is built. */
    fun chooseCatchUp() {
        AppTelemetry.logEvent(AnalyticsEvents.WELCOME_BACK_CHOICE, mapOf(AnalyticsParams.CHOICE to "catch_up"))
        uiPrefs.setWelcomeBackAnswered(ticker.day.value)
    }

    /** "A lighter week": half the new amount for 7 days from today; the lesson of today is rebuilt by the repository flow. */
    fun chooseLighter() {
        AppTelemetry.logEvent(AnalyticsEvents.WELCOME_BACK_CHOICE, mapOf(AnalyticsParams.CHOICE to "lighter"))
        val today = ticker.day.value
        viewModelScope.launch {
            try {
                hifz.setLighterWeek(today)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                AppTelemetry.logError(e, context = "lighter_week_failed")
                events.trySend(LessonEvent.SaveFailed)
            }
            uiPrefs.setWelcomeBackAnswered(today)
        }
    }

    /**
     * The passages with a "listened" record today ("Listen to the old", task F1b). Only the card of an old passage reads it, to say
     * "Listened"; the lesson itself (what is done, what is left) never does.
     */
    val listenedToday: StateFlow<Set<Long>> = ticker.day
        .flatMapLatest { day -> hifz.listenLog(day, day) }
        .map { log -> log.mapNotNullTo(HashSet<Long>()) { it.passageId } as Set<Long> }
        .catch { emit(emptySet()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    private val quran: StateFlow<List<SurahWithAyahs>> = text.completeQuran
        .stateIn(viewModelScope, SharingStarted.Eagerly, text.completeQuranNow())

    val chapterNames: StateFlow<Map<Int, ChapterNameModel>> = text.chapterNames

    private val russianNames: StateFlow<Map<Int, String>> = text.surahNames
        .stateIn(viewModelScope, SharingStarted.Eagerly, text.surahNamesNow())

    private var language: AppLanguage = AppLanguage.RU

    fun onLanguage(language: AppLanguage) {
        this.language = language
        text.loadChapterNames(language)
    }

    // -- Repeats per part -------------------------------------------------------------------------------------

    /** "Repeats per part" of "Read": 3, 5 or 10 (default 3). Drawn in "My plan"; read by the next step of the lesson. */
    val readRepeats: StateFlow<Int> = uiPrefs.lessonReadRepeats

    fun setReadRepeats(value: Int) = uiPrefs.setLessonReadRepeats(value)

    // -- Translation (Listen and Read) --------------------------------------------------------------------

    /** The "Translation" chip of Listen and Read; its own choice, not the reader's setting. */
    val translationOn: StateFlow<Boolean> = uiPrefs.lessonTranslation

    fun setTranslationOn(on: Boolean) = uiPrefs.setLessonTranslation(on)

    /** Translations by global ayah number, from the same source and edition as the reader ([SurahViewModel]). */
    val translations: StateFlow<Map<Int, String>> = text.translations

    /** QuranEnc footnotes of [translations] by global ayah number (task F4b). */
    val footnotes: StateFlow<Map<Int, String>> = text.footnotes

    /** "Translation not loaded · Retry": the chip is on and the translation of [surah] could not be loaded. */
    val translationFailedSurah: StateFlow<Int?> = text.translationFailedSurah

    /** Loads the translation of the card's surah (the reader's rule: once per surah and edition); [force] is the "Retry". */
    fun ensureTranslations(work: LessonUi.Working, language: AppLanguage, force: Boolean = false) {
        val surah = work.surah ?: return
        text.loadTranslations(work.card.range.surah, language, surah.ayahs.size, force)
    }

    /** The name of a surah by the one rule of the Android UI ([SurahNames]). */
    fun surahTitle(number: Int, language: AppLanguage, names: Map<Int, ChapterNameModel>): String {
        val info = quran.value.firstOrNull { it.surah.number == number }?.surah
        return SurahNames.displayName(
            language = language,
            russianName = russianNames.value[number],
            transliteration = names[number]?.transliteration,
            fallback = info?.englishName?.takeIf { it.isNotBlank() } ?: "№ $number",
        )
    }

    fun surahArabicName(number: Int, names: Map<Int, ChapterNameModel>): String =
        names[number]?.arabic ?: quran.value.firstOrNull { it.surah.number == number }?.surah?.name.orEmpty()

    // -- Position inside the card -----------------------------------------------------------------------

    // The position is kept in the preferences too: leaving the lesson and coming back (or the process dying) goes on at the same part.
    // The key of the card holds the day and the range, so a position of another card or day is simply not used.
    private val progress = MutableStateFlow<CardProgress?>(CardProgress.decode(uiPrefs.lessonCardProgress()))
    private val saving = MutableStateFlow(false)

    private fun setProgress(value: CardProgress?) {
        progress.value = value
        uiPrefs.setLessonCardProgress(value?.encode())
    }

    /** The position inside the current card, as text for `rememberSaveable`; empty when there is none. */
    val progressText: Flow<String> = progress.map { it?.encode().orEmpty() }.distinctUntilChanged()

    /** The result of the current card is being written. */
    val isSaving: StateFlow<Boolean> = saving

    /** Puts back a position the screen saved as text (a process death); used only before anything else was done. */
    fun restore(text: String) {
        if (progress.value == null) setProgress(CardProgress.decode(text))
    }

    private val celebrating = MutableStateFlow(false)

    // -- The order of the day (UX26-D) --------------------------------------------------------------------

    /** A block the person jumped to from the title menu; it comes first while it has a card that is not done. */
    private val focus = MutableStateFlow<LessonBlock?>(null)

    /** Jumps to [block] ("the blocks and the steps" of the title menu). The audio of the card left is stopped. */
    fun focusBlock(block: LessonBlock) {
        stopAudio()
        focus.value = block
    }

    /** The last ayahs of the previous new passage that precede today's, as a range; null when there are none. */
    private val linkRange: StateFlow<AyahRange?> = lesson
        .map { plan -> plan?.newBlock?.takeIf { it.state == LessonNewState.PENDING } }
        .distinctUntilChanged()
        .flatMapLatest { block ->
            if (block == null) flowOf<AyahRange?>(null)
            else hifz.surahCoverage(block.surah).map { coverage -> LinkAyahs.range(block.surah, block.startAyah, coverage.passages) }
        }
        .catch { emit(null) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** What the order of the day depends on, besides the plan. */
    /** What the end of the lesson is built from, besides the plan: the streak, the real time of the lesson and the names of surahs. */
    private class SummaryInputs(val streak: Int, val lessonSeconds: Int?, val names: Map<Int, ChapterNameModel>)

    private class DayContext(val reviewFirst: Boolean, val focus: LessonBlock?, val link: AyahRange?, val summary: SummaryInputs?)

    private var lastContext = DayContext(reviewFirst = false, focus = null, link = null, summary = null)

    private val summaryInputs: Flow<SummaryInputs> = combine(streak, uiPrefs.lessonDurations, chapterNames) { days, durations, names ->
        SummaryInputs(days, durations.lastOrNull(), names)
    }

    private val dayContext: Flow<DayContext> = combine(lesson, returnInfo, focus, linkRange, summaryInputs) { plan, info, focus, link, summary ->
        DayContext(plan != null && LessonOrder.reviewFirst(plan, info), focus, link, summary)
    }.onEach { lastContext = it }

    /** The card the person works on now, by the order of the day. */
    private fun currentCard(plan: LessonPlan): LessonCard? = lastContext.let { LessonCards.current(plan, it.reviewFirst, it.focus) }

    /** What the screen shows. */
    val ui: StateFlow<LessonUi> = combine(
        lesson, progress, quran, combine(celebrating, uiPrefs.lessonReadRepeats) { closed, repeats -> closed to repeats }, dayContext,
    ) { plan, saved, quran, (closedNow, repeats), context ->
        buildUi(plan, saved, quran, closedNow, context, repeats)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, LessonUi.Loading)

    private fun buildUi(
        plan: LessonPlan?,
        saved: CardProgress?,
        quran: List<SurahWithAyahs>,
        closedNow: Boolean,
        context: DayContext,
        readRepeatsSetting: Int = NewSteps.READ_REPEATS,
    ): LessonUi {
        plan ?: return LessonUi.Loading
        if (plan.isEmpty) return if (plan.hasPlan) LessonUi.NothingToday(plan) else LessonUi.NoPlan
        val steps = LessonCards.steps(plan, context.reviewFirst)
        val card = LessonCards.current(plan, context.reviewFirst, context.focus)
            ?: return LessonUi.Summary(plan, closedNow, steps, summaryOf(plan, context))
        val surah = quran.firstOrNull { it.surah.number == card.range.surah }
        val ayahs = surah?.ayahs.orEmpty()
            .filter { it.numberInSurah in card.range.startAyah..card.range.endAyah }
            .sortedBy { it.numberInSurah }
        val isNew = card is LessonCard.New
        val chunks = if (isNew) NewChunks.of(ayahs.map { it.numberInSurah }) { number -> ayahs.firstOrNull { it.numberInSurah == number }?.text?.length ?: 0 } else emptyList()
        val own = CardProgressFit.of(saved?.takeIf { it.key == card.key } ?: CardProgress.first(card), isNew, chunks, card.range)
        val link = context.link?.takeIf { isNew && it.surah == card.range.surah }
        val linkAyahs = link?.let { range ->
            surah?.ayahs.orEmpty().filter { it.numberInSurah in range.startAyah..range.endAyah }.sortedBy { it.numberInSurah }
        }.orEmpty()
        val chunkIndex = own.chunk
        val linkAyah = when {
            !isNew || own.phase != CardPhase.Recall -> null
            chunkIndex > 0 -> chunks.getOrNull(chunkIndex - 1)?.let { previous -> ayahs.firstOrNull { it.numberInSurah == previous.endAyah } }
            else -> linkAyahs.lastOrNull()
        }
        return LessonUi.Working(
            plan, card, own, surah, ayahs, context.reviewFirst, steps,
            linkAyahs = if (chunkIndex == 0) linkAyahs else emptyList(),
            chunks = chunks, chunkIndex = chunkIndex, linkAyah = linkAyah,
            readRepeats = if (own.redo > 0) NewSteps.REDO_READS else readRepeatsSetting,
        )
    }

    private fun summaryOf(plan: LessonPlan, context: DayContext): LessonSummaryUi {
        val inputs = context.summary
        val names = inputs?.names.orEmpty()
        return LessonSummaryBuilder.build(
            plan = plan,
            streakDays = inputs?.streak ?: 0,
            lessonSeconds = inputs?.lessonSeconds,
            copy = summaryExtrasCopy(language),
            nameOf = { surahTitle(it, language, names) },
        )
    }

    // -- The first action (the exit question) ---------------------------------------------------------------

    private val acted = MutableStateFlow(false)

    /**
     * True after the first action of the lesson: a listening, a hint, an answer or a result. Until then the cross closes the lesson without
     * a question; after it the screen asks "Leave the lesson? Your progress is saved" with "Leave" and "Stay".
     */
    val needsExitConfirm: StateFlow<Boolean> = acted

    private fun markActed() {
        if (!acted.value) acted.value = true
    }

    // -- Phases -----------------------------------------------------------------------------------------

    /** The ayahs the sound and the recall of the card work on now: the part of a new passage, the whole card of a repetition. */
    private fun rangeOf(work: LessonUi.Working, step: NewStep = work.progress.step): AyahRange {
        val range = work.card.range
        if (work.card !is LessonCard.New || step.phase == CardPhase.Whole) return range
        val chunk = work.chunks.getOrNull(step.chunk) ?: return range
        return AyahRange(range.surah, chunk.startAyah, chunk.endAyah)
    }

    /**
     * "Next": goes on to the next step of the card. A new passage goes Listen, Read (3, 5 or 10 repeats), Recall of a part; from a
     * finished Recall of a part it goes to the next part ([nextChunk]), to "Whole", or, after "With a mistake", back to reading the part.
     * A repetition goes from its Intro to Recall. Recall of a card that is graded (a repetition, the only part, "Whole") is finished by
     * [finishRecall], not by this.
     */
    fun next(work: LessonUi.Working) {
        val progress = work.progress
        if (work.card is LessonCard.Review) {
            if (progress.phase == CardPhase.Intro) goTo(work, CardPhase.Recall)
            return
        }
        when (progress.phase) {
            CardPhase.Listen, CardPhase.Read -> advance(work)
            CardPhase.Recall -> if (!work.recallIsGraded && progress.recall?.finished == true) nextChunk(work)
            CardPhase.Whole, CardPhase.Intro -> Unit
        }
    }

    /** The step after Listen or Read: the next repeat, the Recall, and in a part that is read again after a mistake only [NewSteps.REDO_READS] repeats. */
    private fun advance(work: LessonUi.Working) {
        val progress = work.progress
        val step = if (progress.phase == CardPhase.Read && progress.redo > 0) {
            if (progress.repeat < NewSteps.REDO_READS) NewStep(CardPhase.Read, progress.chunk, progress.repeat + 1) else NewStep(CardPhase.Recall, progress.chunk)
        } else {
            NewSteps.next(progress.step, work.chunks.size.coerceAtLeast(1), uiPrefs.lessonReadRepeats.value)
        }
        step?.let { moveTo(work, it) }
    }

    /**
     * After the Recall of a part. With no ayah answered "With a mistake" (or after [NewSteps.MAX_REDO_ROUNDS] rounds): the Listen of the
     * next part, or "Whole" after the last one. With a mistake: the part is read again [NewSteps.REDO_READS] times with the text and then
     * recalled again; the ayahs of the mistake are kept for the difficult ayahs of the passage. Ignored while the Recall is not finished,
     * for a Recall that is graded and for any other phase.
     */
    fun nextChunk(work: LessonUi.Working) {
        val progress = work.progress
        if (work.card !is LessonCard.New || progress.phase != CardPhase.Recall || work.recallIsGraded) return
        val session = progress.recall ?: return
        if (!session.finished) return
        val partHard = progress.partHard + session.hardAyahs
        maybeFirstValue()
        if (session.hardAyahs.isNotEmpty() && progress.redo < NewSteps.MAX_REDO_ROUNDS) {
            moveTo(work, NewStep(CardPhase.Read, progress.chunk, 1), redo = progress.redo + 1, partHard = partHard)
            return
        }
        NewSteps.next(progress.step, work.chunks.size.coerceAtLeast(1))?.let { moveTo(work, it, redo = 0, partHard = partHard) }
    }

    /** Jumps to a phase of the card, in the part the person is on (the step chips; "Whole" of a new passage). */
    fun goTo(work: LessonUi.Working, phase: CardPhase) {
        moveTo(work, NewStep(phase, if (phase == CardPhase.Whole) 0 else work.progress.chunk))
    }

    /** Jumps to the start (Listen) of part [chunk] of a new passage. */
    fun goToChunk(work: LessonUi.Working, chunk: Int) {
        if (work.card !is LessonCard.New || chunk !in work.chunks.indices) return
        moveTo(work, NewStep(CardPhase.Listen, chunk))
    }

    /**
     * Moves to [step]. [redo] is the number of re-reads of the part after a mistake (kept while the person stays in the same part, 0 in
     * Listen, in another part and in Whole), [partHard] the ayahs with a mistake of the parts before (kept by default). A Recall or a Whole
     * cannot start while the text of the card is not loaded (there are no ayahs to answer): the step is ignored.
     */
    private fun moveTo(work: LessonUi.Working, step: NewStep, redo: Int? = null, partHard: Set<Int>? = null) {
        val old = work.progress
        val session = when (step.phase) {
            CardPhase.Recall, CardPhase.Whole ->
                // Coming back to the Recall that is already going on keeps its answers.
                old.recall?.takeIf { old.phase == step.phase && (step.phase == CardPhase.Whole || old.chunk == step.chunk) }
                    ?: newSession(work, step)
            else -> null
        }
        if ((step.phase == CardPhase.Recall || step.phase == CardPhase.Whole) && session == null) return
        stopAudio()
        markActed()
        if (LessonTelemetry.countsAsMemorising(work.card, step)) ledger?.add(UsageKind.MEMORISING, 1)
        if (work.card is LessonCard.New) LessonTelemetry.partStep(step)?.let { AppTelemetry.logEvent(AnalyticsEvents.LESSON_PART_STEP, it) }
        val keptRedo = when {
            redo != null -> redo
            step.phase == CardPhase.Listen || step.phase == CardPhase.Whole || step.chunk != old.chunk -> 0
            else -> old.redo
        }
        setProgress(CardProgress.at(work.card.key, step, session, partHard ?: old.partHard, keptRedo))
    }

    private fun newSession(work: LessonUi.Working, step: NewStep): HifzSession? {
        val range = rangeOf(work, step)
        return HifzSessions.range(range.surah, work.ayahs, range.startAyah, range.endAyah)
    }

    /** Starts the Recall that is on screen (a part, "Whole" or a repetition) again from its first ayah. */
    fun restartRecall(work: LessonUi.Working) {
        stopAudio()
        val old = work.progress
        val phase = if (old.phase == CardPhase.Whole) CardPhase.Whole else CardPhase.Recall
        val step = NewStep(phase, if (phase == CardPhase.Whole) 0 else old.chunk)
        val session = newSession(work, step) ?: return
        setProgress(CardProgress.at(work.card.key, step, session, old.partHard, old.redo))
    }

    /** How much of a hidden ayah stays readable (the five levels of the hint). Drill and quiz use it; the lesson has its own [hintStep]. */
    val hintMode: StateFlow<HifzHintMode> = uiPrefs.hifzHintMode

    fun setHintMode(mode: HifzHintMode) = uiPrefs.setHifzHintMode(mode)

    /** A tap on the hidden word [word] of the ayah at session position [position]: it opens and counts as one peek. */
    fun peekWord(key: String, position: Int, word: Int) = updateRecall(key, stopsAudio = false) { it.peekWord(position, word) }

    /** Holding the whole ayah at [position] to peek: counts as two peeks. */
    fun peekAyah(key: String, position: Int) = updateRecall(key, stopsAudio = false) { it.peekAyah(position) }

    /** "Hide more" of the progressive hint on the ayah at [position], which has [wordCount] words. */
    fun hideMore(key: String, position: Int, wordCount: Int) = updateRecall(key, stopsAudio = false) { it.hideMore(position, wordCount) }

    /** Answers the ayah at [position] before the reveal (the progressive hint offers the answers while the ayah is partly shown). */
    fun markEarly(key: String, mark: AyahMark, position: Int) = updateRecall(key, stopsAudio = true) { session ->
        if (session.finished || session.index != position) session else session.markWithoutReveal(mark)
    }

    fun reveal(key: String) = updateRecall(key, stopsAudio = false) { it.reveal() }

    /** Answers the ayah at session position [position]; ignored when the session has moved on. */
    fun mark(key: String, mark: AyahMark, position: Int) = updateRecall(key, stopsAudio = true) { session ->
        if (session.finished || session.index != position || !session.revealed) session else session.mark(mark)
    }

    /**
     * "Hint": opens the next step of the [HintLadder] on the ayah [ayah] (number in the surah) that is in focus and returns the step that
     * was opened, or null when nothing changed (another ayah, the ladder is at its end). Every step counts as a peek; the last one
     * shows the ayah. For [HintStep.AUDIO] the screen plays the ayah once with [toggleListenAyah].
     */
    fun hintStep(key: String, ayah: Int): HintStep? {
        val current = progress.value ?: return null
        if (current.key != key || (current.phase != CardPhase.Recall && current.phase != CardPhase.Whole)) return null
        val session = current.recall?.takeIf { !it.finished } ?: return null
        val position = session.positionOf(ayah) ?: return null
        val next = session.hintStep(position)
        if (next == session) return null
        markActed()
        setProgress(current.copy(recall = next))
        return HintLadder.stepAt(next.items[position].hint)
    }

    /**
     * The two answers to the ayah [ayah] in focus: "I remember" ([remembered] true) or "With a mistake". The next ayah comes up hidden;
     * after the last one the Recall is finished. Works with the ayah hidden or shown.
     */
    fun markAyah(key: String, ayah: Int, remembered: Boolean) = updateRecall(key, stopsAudio = true) { session ->
        val position = session.positionOf(ayah)
        if (session.finished || position == null || position != session.index) {
            session
        } else {
            session.markWithoutReveal(if (remembered) AyahMark.REMEMBERED else AyahMark.HARD)
        }
    }

    private fun updateRecall(key: String, stopsAudio: Boolean, change: (HifzSession) -> HifzSession) {
        val current = progress.value ?: return
        if (current.key != key || (current.phase != CardPhase.Recall && current.phase != CardPhase.Whole)) return
        val session = current.recall ?: return
        if (session.finished) return
        val next = change(session)
        if (next == session) return
        markActed()
        if (stopsAudio) stopAudio()
        setProgress(current.copy(recall = next))
    }

    // -- Writing ----------------------------------------------------------------------------------------

    private val events = Channel<LessonEvent>(Channel.BUFFERED)
    val eventFlow: Flow<LessonEvent> = events.receiveAsFlow()

    /**
     * Grades the card: [grade] for the passage and [hard] (numbers in the surah) as its difficult ayahs. A new passage
     * is stored by `completeNew`, a repetition goes to `review`. The lesson recomputes by itself and moves on to the
     * next card; the position inside this card is dropped with the card. The ayahs that were answered "With a mistake" in the Recall of
     * the parts of a new passage are added to [hard].
     */
    fun submit(card: LessonCard, grade: ReviewGrade, hard: Set<Int>) = submit(card, grade, hard, markHard = false)

    /** Like the three-argument [submit]; [markHard] also puts the one-tap "Hard" mark on the passage (it comes first next time). */
    fun submit(card: LessonCard, grade: ReviewGrade, hard: Set<Int>, markHard: Boolean) =
        write(card, grade, hard + partHardOf(card), markHard)

    /** The ayahs with a mistake in the Recall of the earlier parts of [card] (new passage only). */
    private fun partHardOf(card: LessonCard): Set<Int> =
        if (card is LessonCard.New) progress.value?.takeIf { it.key == card.key }?.partHard.orEmpty() else emptySet()

    private fun write(card: LessonCard, grade: ReviewGrade, hard: Set<Int>, markHard: Boolean) {
        if (saving.value) return
        saving.value = true
        markActed()
        viewModelScope.launch {
            try {
                // The day of the plan the card was built for: a lesson that runs past midnight still writes the day it was started on.
                val today = card.day.takeIf { it > 0 } ?: ticker.day.value
                val passageId: Long? = when (card) {
                    is LessonCard.New ->
                        (hifz.completeNew(card.item.surah, card.item.startAyah, card.item.endAyah, grade, hard, today) as? NewPassageResult.Created)?.passageId
                    is LessonCard.Review -> {
                        hifz.review(card.item.passageId, grade, hard, today)
                        card.item.passageId
                    }
                }
                // "Hard" is one more write after the grade (a remembered grade takes the mark off, so the mark must come second).
                if (markHard && passageId != null) hifz.markHardFirst(passageId)
                stopAudio()
                maybeFirstValue()
                // Hold the controls until the lesson has moved to the next card (the database flow is asynchronous).
                withTimeoutOrNull(NextCardTimeoutMillis) {
                    lesson.filterNotNull().first { plan -> currentCard(plan)?.key != card.key }
                }
                // The card is written: its position is no longer needed, and a saved one must never apply to what comes next.
                if (progress.value?.key == card.key) setProgress(null)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                AppTelemetry.logError(e, context = "lesson_save_failed")
                events.trySend(LessonEvent.SaveFailed)
            } finally {
                saving.value = false
            }
        }
    }

    /**
     * Finishes the graded Recall that is on screen (a repetition, the only part of a short passage, or "Whole"): the grade of the passage
     * comes from the answers to its ayahs ([PassageResults.of]); [rating] is "Change" ("I remember it all" / "It was hard"); [markHard] is
     * the one-tap "Hard" mark of the passage, which puts it first in its block next time. "I remember it all" takes the mark and the
     * difficult ayahs away, whatever the switch said. Ignored while some ayah is not answered or while the text is not loaded.
     */
    fun finishRecall(work: LessonUi.Working, rating: PassageRating? = null, markHard: Boolean = false) {
        if (!work.textLoaded) return
        val session = work.progress.recall ?: return
        val result = PassageResults.of(session, rating) ?: return
        val remembered = rating == PassageRating.ALL_REMEMBERED
        val hard = if (remembered) result.hard else result.hard + partHardOf(work.card)
        write(work.card, result.grade, hard, markHard && !remembered)
    }

    /** `first_value_reached` with source `lesson`: one flag for every way ([tj.app.quran_todo.common.analytics.FirstValue]). */
    private fun maybeFirstValue() {
        ledger?.firstValue?.lessonCompleted()
    }

    // -- Telemetry --------------------------------------------------------------------------------------

    private var baselineSeen = false
    private var startedLogged = false
    private var previousComplete = false
    private var previousBlocks: Set<LessonBlock> = emptySet()

    private var abandonedLogged = false

    /**
     * `lesson_abandoned{step, phase}`: the lesson is left without being finished. The one guarded place; it is reached by
     * [onLeaveConfirmed] ("Leave" of the exit sheet) and by [onCleared], which runs when the lesson's screen is popped off the back
     * stack, however it was left (top bar, system back, the exit sheet). A rotation keeps this view model and a process death
     * creates a new one, so neither gets here. The flag makes it one event per lesson visit. Nothing is logged for a finished lesson
     * (the summary has no step), for the "Welcome back" screen (it has its own events) or for a state with no card.
     */
    private fun logAbandoned() {
        if (abandonedLogged) return
        if (welcomeBack.value != null) return
        val exit = LessonTelemetry.abandoned(ui.value) ?: return
        abandonedLogged = true
        AppTelemetry.logEvent(
            AnalyticsEvents.LESSON_ABANDONED,
            mapOf(AnalyticsParams.STEP to exit.step, AnalyticsParams.PHASE to exit.phase),
        )
    }

    /** "Leave" of the exit sheet. The navigation that follows pops the screen, and [onCleared] would log the same exit: the flag keeps it single. */
    fun onLeaveConfirmed() = logAbandoned()

    // -- Real lesson time (task U3) ---------------------------------------------------------------------

    private val stopwatch = LessonStopwatch { kotlinx.datetime.Clock.System.now().toEpochMilliseconds() }.also {
        uiPrefs.lessonClock().let { saved -> it.restore(saved.day, saved.accumulatedMs) }
    }

    /** The lesson of the day may be counted: not while it is known to be over (or to have nothing to do). */
    private var countingAllowed = true

    /** The last durations of completed lessons (seconds), for the line on the summary. */
    val lessonDurations: StateFlow<List<Int>> = uiPrefs.lessonDurations

    /** The lesson screen is in the foreground: the clock runs. */
    fun onForeground() {
        if (!countingAllowed) return
        stopwatch.resume(ticker.day.value)
    }

    /** The screen went to the background or was left: the clock stops and what it counted is kept for the same day. */
    fun onBackground() {
        stopwatch.pause()
        saveClock()
    }

    private fun saveClock() {
        uiPrefs.setLessonClock(LessonClock(stopwatch.day, stopwatch.accumulatedMs))
    }

    private fun discardClock() {
        countingAllowed = false
        stopwatch.clear()
        saveClock()
    }

    init {
        viewModelScope.launch {
            lesson.filterNotNull().collect(::observe)
        }
    }

    /**
     * Events without text: `lesson_started` (the first card is shown and nothing was done today),
     * `lesson_block_done` for each block closed in this visit and `lesson_completed` when the whole lesson is.
     */
    private fun observe(plan: LessonPlan) {
        val blocks = LessonCards.completeBlocks(plan)
        if (!baselineSeen) {
            baselineSeen = true
            previousComplete = plan.isComplete
            previousBlocks = blocks
            // Opened on a finished lesson (or an empty one): there is nothing to measure.
            if (plan.isComplete || plan.isEmpty) discardClock()
            val nothingDone = plan.recent.none { it.done } && plan.old.none { it.done } &&
                plan.newBlock?.state != LessonNewState.DONE
            if (!plan.isEmpty && !plan.isComplete && nothingDone && !startedLogged) {
                startedLogged = true
                AppTelemetry.logEvent(AnalyticsEvents.LESSON_STARTED)
            }
            return
        }
        (blocks - previousBlocks).forEach { block ->
            AppTelemetry.logEvent(AnalyticsEvents.LESSON_BLOCK_DONE, mapOf(AnalyticsParams.BLOCK to block.name.lowercase()))
        }
        if (!previousComplete && plan.isComplete) {
            celebrating.value = true
            val elapsedMs = stopwatch.elapsedMs()
            discardClock()
            val seconds = (elapsedMs / 1000L).toInt()
            uiPrefs.addLessonDuration(seconds)
            AppTelemetry.logEvent(
                AnalyticsEvents.LESSON_COMPLETED,
                mapOf(
                    AnalyticsParams.MINUTES_BUCKET to LessonCards.minutesBucket(plan.totalMinutes),
                    AnalyticsParams.MINUTES to LessonDurations.minutesOf(elapsedMs).toString(),
                ),
            )
            // The count of lesson days grew by this lesson: the user property follows (the log is read in the background).
            viewModelScope.launch { LessonTelemetry.publishLessonsDone(hifz, ticker.day.value) }
        }
        previousComplete = plan.isComplete
        previousBlocks = blocks
    }

    // -- Listening --------------------------------------------------------------------------------------

    private val audioHolder = MutableStateFlow<RecallAudio?>(null)
    private var audioSurah = 0

    /** What the lesson's own sound is doing (the ayah being heard and whether it plays). */
    val audioState: StateFlow<RecallAudioState> = audioHolder
        .flatMapLatest { it?.state ?: flowOf(RecallAudioState.Idle) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), RecallAudioState.Idle)

    /** The sound of the ayah being recalled plays (or is being prepared): the state of its headphones button. */
    val listeningCurrent: StateFlow<Boolean> = combine(progress, audioState) { position, sound ->
        val current = position?.recall?.current
        current != null && sound.playing && sound.ayah == current.inSurah
    }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    // How far the Listen sequence has got: the session's place in the explicit script, kept with the plan it was built from.
    private val listenRun = MutableStateFlow<ListenRun?>(null)
    private val _listenProgress = MutableStateFlow<ListenProgress?>(null)

    /** Where the Listen sequence is ("Ayah 2 of 6 · repeat 1 of 3"), or null when it is not running; [ListenProgress.done] at its end. */
    val listenProgress: StateFlow<ListenProgress?> = _listenProgress

    init {
        // The sound failed (the surah is not downloaded and there is no network): one calm line per failure, the lesson reads on.
        viewModelScope.launch {
            audioHolder
                .flatMapLatest { it?.state?.map { sound -> sound.hasError } ?: flowOf(false) }
                .distinctUntilChanged()
                .collect { failed -> if (failed) events.trySend(LessonEvent.AudioUnavailable) }
        }
        viewModelScope.launch {
            combine(listenRun, playback.nowPlaying, playback.state) { run, now, state -> Triple(run, now?.surahNumber, state) }
                .collect { (run, surah, state) ->
                    _listenProgress.value = ListenProgress.next(_listenProgress.value, run, surah, state)
                }
        }
    }

    private fun setListenRun(run: ListenRun?) {
        _listenProgress.value = null
        listenRun.value = run
    }

    private fun listenRunOf(range: AyahRange) = ListenRun(
        surah = range.surah,
        ayahCount = range.endAyah - range.startAyah + 1,
        ayahRepeats = uiPrefs.lessonAyahRepeats.value,
        // "Listen" of a part plays its ayahs one after another, no passes over the part (phase 6).
        passageRepeats = 0,
    )

    /**
     * The Listen sequence played to its end: the card goes on to "Read". Once: [goTo] forgets the run, so coming back to "Listen"
     * later does not jump again.
     */
    fun onListenFinished(work: LessonUi.Working) {
        if (work.progress.phase != CardPhase.Listen || _listenProgress.value?.done != true) return
        goTo(work, CardPhase.Read)
    }

    private fun audioFor(surah: Int): RecallAudio {
        val current = audioHolder.value
        if (current != null && audioSurah == surah) return current
        current?.stopAll()
        audioSurah = surah
        return RecallAudio(playback, surah, viewModelScope).also { audioHolder.value = it }
    }

    /** "Listen" phase: plays or pauses the part of the passage that is on screen (every ayah N times, with the echo pause). */
    fun toggleListen(work: LessonUi.Working) {
        val surah = work.surah ?: return
        val range = rangeOf(work)
        markActed()
        val sequence = ListenPlan.sequence(range.startAyah, range.endAyah, uiPrefs.lessonAyahRepeats.value, passageRepeats = 0)
        val audio = audioFor(range.surah)
        // Pausing or resuming keeps the run; a start begins a new one.
        if (!audio.state.value.active) setListenRun(listenRunOf(range))
        audio.toggleSequence(surah, sequence, echo = uiPrefs.lessonEcho.value)
    }

    /** "Listen first" of a repetition: the passage once. */
    fun toggleListenOnce(work: LessonUi.Working) {
        val surah = work.surah ?: return
        val range = work.card.range
        markActed()
        setListenRun(null)
        audioFor(range.surah).toggleSequence(surah, ListenPlan.once(range.startAyah, range.endAyah))
    }

    /** One ayah: a tap in the "Read" phase, the headphones in "Recall". */
    fun toggleListenAyah(work: LessonUi.Working, inSurah: Int) {
        val surah = work.surah ?: return
        markActed()
        setListenRun(null)
        audioFor(work.card.range.surah).toggleAyah(surah, inSurah)
    }

    /** Starts the Listen sound again from the beginning. */
    fun replayListen(work: LessonUi.Working) {
        val surah = work.surah ?: return
        val range = rangeOf(work)
        markActed()
        val sequence = ListenPlan.sequence(range.startAyah, range.endAyah, uiPrefs.lessonAyahRepeats.value, passageRepeats = 0)
        setListenRun(listenRunOf(range))
        audioFor(range.surah).restartSequence(surah, sequence, echo = uiPrefs.lessonEcho.value)
    }

    /** Silences the lesson's own sound (a phase or a card is over). */
    fun stopAudio() {
        setListenRun(null)
        audioHolder.value?.stopAll()
    }

    override fun onCleared() {
        logAbandoned()
        stopAudio()
        super.onCleared()
    }

    private companion object {
        /** The most the controls wait for the lesson to show the next card after a result was written. */
        const val NextCardTimeoutMillis = 2_500L

        /** "Similar to ... - compare" appears after this many completed lessons. */
        const val FirstLessonsWithoutCompare = 3
    }
}
