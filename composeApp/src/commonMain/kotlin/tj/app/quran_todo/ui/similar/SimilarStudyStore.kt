package tj.app.quran_todo.ui.similar

import androidx.compose.runtime.Immutable
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import tj.app.quran_todo.common.analytics.AnalyticsEvents
import tj.app.quran_todo.common.analytics.AnalyticsParams
import tj.app.quran_todo.common.analytics.AnalyticsValues
import tj.app.quran_todo.common.analytics.AppTelemetry
import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.common.mushaf.AyahKey
import tj.app.quran_todo.common.settings.SurahReaderPreferences
import tj.app.quran_todo.common.similar.ScopeMode
import tj.app.quran_todo.common.similar.SimilarIndex
import tj.app.quran_todo.common.similar.SimilarStudy
import tj.app.quran_todo.common.similar.SimilarStudyBuilder
import tj.app.quran_todo.common.similar.StudyForm
import tj.app.quran_todo.common.similar.StudyKind
import tj.app.quran_todo.common.similar.StudyScope
import tj.app.quran_todo.common.similar.StudyScopeKind
import tj.app.quran_todo.common.similar.StudyToken
import tj.app.quran_todo.ui.common.JuzIndex
import tj.app.quran_todo.ui.common.JuzNames
import tj.app.quran_todo.ui.playback.ListenItem
import tj.app.quran_todo.ui.playback.PlaybackController

/** Where the screen was opened from (analytics `source`). */
enum class StudySource(val analyticsValue: String) {
    JuzSheet(AnalyticsValues.SIMILAR_SOURCE_JUZ_SHEET),
    SurahSheet(AnalyticsValues.SIMILAR_SOURCE_SURAH_SHEET),
    ReaderMenu(AnalyticsValues.SIMILAR_SOURCE_READER_MENU),
}

/** A place with the name of its surah in the language of the app ("Аз-Зильзаль", [ref] has the numbers). */
@Immutable
data class StudyPlaceUi(val ref: AyahKey, val surahName: String)

/** A place of a group as the screen draws it; [playing]: the listening queue is on this place now. */
@Immutable
data class StudyMemberUi(
    val ref: AyahKey,
    val surahName: String,
    val learned: Boolean,
    val inScope: Boolean,
    val tokens: List<StudyToken>,
    val playing: Boolean,
)

/**
 * A group card. [members] are all the places (scope first); the card shows [shownCount] of them (3, or all when [expanded]) and the button
 * "N more places" ([hiddenCount], 0 = no button; when [expanded] the button is "Collapse"). [focusForCompare] opens
 * `Dest.TellApart(surah, ayah)`; null: show the hint to learn one more place. [playing]: the queue of this group plays, at [playingIndex] of [members].
 */
@Immutable
data class StudyGroupUi(
    val id: Int,
    val kind: StudyKind,
    val confusability: Int,
    val easy: Boolean,
    val totalInQuran: Int,
    val placesInScope: Int,
    val learnedCount: Int,
    val focusForCompare: AyahKey?,
    val expanded: Boolean,
    val members: List<StudyMemberUi>,
    val shownCount: Int,
    val hiddenCount: Int,
    val playing: Boolean,
    val playingIndex: Int,
) {
    val canCompare: Boolean get() = focusForCompare != null
}

/** An exception of a rule with the names of its places. */
@Immutable
data class StudyExceptionUi(val form: StudyForm, val places: List<StudyPlaceUi>, val moreOutside: Int)

/** "Usually so, except...": [usual] is written in [usualPlace]. */
@Immutable
data class StudyRuleUi(
    val id: Int,
    val usual: StudyForm,
    val usualPlace: StudyPlaceUi,
    val usualTotal: Int,
    val usualInScope: Int,
    val exceptions: List<StudyExceptionUi>,
)

/** The listening queue of the screen is at place [memberIndex] of group [groupId]. */
@Immutable
data class StudyPlaying(val groupId: Int, val memberIndex: Int)

/**
 * What the screen shows. The title is made of [scope] and [scopeName] (a surah: its name in the language of the app; a juz: the traditional
 * name written for [language], [arabicName] is the same in Arabic). [insideCount] / [withQuranCount]: the numbers of the segments; [mode] the chosen one
 * (the first time: "inside", or "with the whole Quran" when the scope has no group inside); [groupCount] / [ayahCount] describe [groups] of that mode.
 */
@Immutable
data class SimilarStudyUi(
    val scope: StudyScope,
    val scopeName: String,
    val arabicName: String,
    val mode: ScopeMode,
    val insideCount: Int,
    val withQuranCount: Int,
    val groupCount: Int,
    val ayahCount: Int,
    val groups: List<StudyGroupUi>,
    val rules: List<StudyRuleUi>,
    val playing: StudyPlaying?,
)

/**
 * The screen "Similar places in a juz / surah" (M4), one Koin single next to [SimilarStore] (and `IosUi.similarStudy`). The screen itself
 * (a sheet or a pushed screen, per platform) only calls [openStudy] / [closeStudy] and draws [study]; nothing else is kept in the UI.
 *
 * Open: `openStudy(StudyScope.juz(30), StudySource.JuzSheet, language)`; read [study] (null = closed, or the Quran is still loading);
 * [setMode], [toggleExpanded], [playGroup] / [stopPlaying] (a listening queue with one passage per place; it follows [playing]);
 * [compareTapped] and [ayahOpened] only log: the navigation (`Dest.TellApart(focus.surah, focus.ayah)`, the reader) is the UI's.
 * The entry rows ask [studyCount] (0: hide the row; call it again when [indexReady] turns true).
 */
class SimilarStudyStore(
    private val similar: SimilarStore,
    private val playback: PlaybackController,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
) {
    private class Request(val scope: StudyScope, val mode: ScopeMode?, val expanded: Set<Int>, val language: AppLanguage)

    private class Built(
        val scope: StudyScope,
        val language: AppLanguage,
        val insideCount: Int,
        val withQuranCount: Int,
        val study: SimilarStudy,
        val names: Map<Int, String>,
    )

    private val request = MutableStateFlow<Request?>(null)
    private var builderOf: Pair<SimilarIndex, SimilarStudyBuilder>? = null

    private fun builder(index: SimilarIndex): SimilarStudyBuilder {
        builderOf?.let { if (it.first === index) return it.second }
        return SimilarStudyBuilder(index).also { builderOf = index to it }
    }

    /** The index is read: [studyCount] gives real numbers from now on. */
    val indexReady: StateFlow<Boolean> = similar.index.map { it != null }.stateIn(scope, SharingStarted.Eagerly, similar.index.value != null)

    /** How many groups with two or more places [scope] has inside itself: the number of the entry row, 0 while the index is read (hide the row). */
    fun studyCount(scope: StudyScope): Int = similar.index.value?.let { builder(it).count(scope) } ?: 0

    fun studyCountJuz(juz: Int): Int = studyCount(StudyScope.juz(juz))

    fun studyCountSurah(surah: Int): Int = studyCount(StudyScope.surah(surah))

    // -- The work: scope and mode in, groups out --------------------------------------------------------------------------------

    private val built: StateFlow<Built?> = combine(
        request.map { r -> r?.let { Triple(it.scope, it.mode, it.language) } }.distinctUntilChanged(),
        similar.index,
        similar.covered,
        similar.quran,
        similar.chapterNames,
    ) { key, index, covered, quran, names ->
        if (key == null || index == null || quran.isEmpty()) return@combine null
        val (studyScope, chosen, language) = key
        val builder = builder(index)
        val inside = builder.count(studyScope)
        val withQuran = builder.countWithQuran(studyScope)
        val mode = chosen ?: if (inside > 0) ScopeMode.Inside else ScopeMode.WithQuran
        val study = builder.build(
            scope = studyScope,
            mode = mode,
            learned = { ref -> covered[ref.surah]?.contains(ref.ayah) == true },
            text = { ref -> similar.text(ref) },
        )
        val surahs = buildSet {
            study.groups.forEach { g -> g.members.forEach { add(it.ref.surah) } }
            study.rules.forEach { r ->
                add(r.usual.example.surah)
                r.exceptions.forEach { e -> e.form.example.let { add(it.surah) }; e.placesInScope.forEach { add(it.surah) } }
            }
        }
        Built(studyScope, language, inside, withQuran, study, surahs.associateWith { similar.surahTitle(it, language, names) })
    }.stateIn(scope, SharingStarted.Eagerly, null)

    // -- The listening queue ------------------------------------------------------------------------------------------------------

    /** Where the queue of this screen is, or null when it is not playing (another queue, or none). */
    val playing: StateFlow<StudyPlaying?> = playback.listenQueue.map { queue ->
        val item = queue?.current
        if (queue == null || queue.finished || item == null || !isStudyItem(item)) null
        else StudyPlaying(groupOf(item), indexOf(item))
    }.distinctUntilChanged().stateIn(scope, SharingStarted.Eagerly, null)

    init {
        // The queue ends by itself after its last place: the mini player and the notification go away.
        scope.launch {
            playback.listenQueue.collect { queue ->
                if (queue != null && queue.finished && queue.items.firstOrNull()?.let { isStudyItem(it) } == true) playback.endListenQueue()
            }
        }
    }

    // -- What the screen shows --------------------------------------------------------------------------------------------------

    /** What the screen shows; null while it is closed or while the Quran and the index are read. */
    val study: StateFlow<SimilarStudyUi?> = combine(request, built, playing) { req, work, playingNow ->
        if (req == null || work == null || work.scope != req.scope || work.language != req.language) return@combine null
        toUi(req, work, playingNow)
    }.stateIn(scope, SharingStarted.WhileSubscribed(5_000), null)

    private fun toUi(req: Request, work: Built, playingNow: StudyPlaying?): SimilarStudyUi {
        val study = work.study
        fun place(ref: AyahKey) = StudyPlaceUi(ref, work.names[ref.surah] ?: "№ ${ref.surah}")
        val groups = study.groups.map { group ->
            val expanded = group.id in req.expanded
            val here = playingNow?.takeIf { it.groupId == group.id }
            val shown = if (expanded) group.members.size else minOf(COLLAPSED_PLACES, group.members.size)
            StudyGroupUi(
                id = group.id,
                kind = group.kind,
                confusability = group.confusability,
                easy = group.easy,
                totalInQuran = group.totalInQuran,
                placesInScope = group.placesInScope,
                learnedCount = group.learnedCount,
                focusForCompare = group.focusForCompare,
                expanded = expanded,
                members = group.members.mapIndexed { i, m ->
                    StudyMemberUi(m.ref, work.names[m.ref.surah] ?: "№ ${m.ref.surah}", m.learned, m.inScope, m.tokens, playing = here?.memberIndex == i)
                },
                shownCount = shown,
                hiddenCount = group.members.size - minOf(COLLAPSED_PLACES, group.members.size),
                playing = here != null,
                playingIndex = here?.memberIndex ?: -1,
            )
        }
        val rules = study.rules.map { rule ->
            StudyRuleUi(
                id = rule.id,
                usual = rule.usual,
                usualPlace = place(rule.usual.example),
                usualTotal = rule.usualTotal,
                usualInScope = rule.usualInScope,
                exceptions = rule.exceptions.map { e -> StudyExceptionUi(e.form, e.placesInScope.map(::place), e.moreOutside) },
            )
        }
        val studyScope = study.scope
        val scopeName = when (studyScope.kind) {
            StudyScopeKind.Surah -> similar.surahTitle(studyScope.number, work.language, similar.chapterNames.value)
            StudyScopeKind.Juz -> JuzNames.of(studyScope.number, work.language)
        }
        return SimilarStudyUi(
            scope = studyScope,
            scopeName = scopeName,
            arabicName = if (studyScope.kind == StudyScopeKind.Juz) JuzIndex.arabicName(studyScope.number) else "",
            mode = study.mode,
            insideCount = work.insideCount,
            withQuranCount = work.withQuranCount,
            groupCount = study.groupCount,
            ayahCount = study.ayahCount,
            groups = groups,
            rules = rules,
            playing = playingNow,
        )
    }

    // -- Actions ----------------------------------------------------------------------------------------------------------------

    /** Opens the screen for [studyScope]; [language] names the surahs. Logs `similar_study_opened`. */
    fun openStudy(studyScope: StudyScope, source: StudySource, language: AppLanguage) {
        similar.loadNames(language)
        request.value = Request(studyScope, mode = null, expanded = emptySet(), language = language)
        val number = studyScope.number.toString()
        AppTelemetry.logEvent(
            AnalyticsEvents.SIMILAR_STUDY_OPENED,
            buildMap {
                put(AnalyticsParams.KIND, if (studyScope.kind == StudyScopeKind.Juz) AnalyticsValues.GOTO_JUZ else AnalyticsValues.GOTO_SURAH)
                put(if (studyScope.kind == StudyScopeKind.Juz) AnalyticsParams.JUZ else AnalyticsParams.SURAH, number)
                put(AnalyticsParams.SOURCE, source.analyticsValue)
            },
        )
    }

    /** [openStudy] for a juz (1..30), for Swift. */
    fun openJuz(juz: Int, source: StudySource, language: AppLanguage) = openStudy(StudyScope.juz(juz), source, language)

    /** [openStudy] for a surah (1..114), for Swift. */
    fun openSurah(surah: Int, source: StudySource, language: AppLanguage) = openStudy(StudyScope.surah(surah), source, language)

    /** The language of the app changed while the screen is open. */
    fun setLanguage(language: AppLanguage) {
        val current = request.value ?: return
        if (current.language == language) return
        similar.loadNames(language)
        request.value = Request(current.scope, current.mode, current.expanded, language)
    }

    /** Closes the screen; the queue of the screen stops. */
    fun closeStudy() {
        stopPlaying(log = false)
        request.value = null
    }

    /** Segment "in the juz / surah" or "with the whole Quran". Logs `similar_study_mode`. */
    fun setMode(mode: ScopeMode) {
        val current = request.value ?: return
        if ((current.mode ?: built.value?.study?.mode) == mode) return
        stopPlaying(log = false)
        request.value = Request(current.scope, mode, emptySet(), current.language)
        AppTelemetry.logEvent(
            AnalyticsEvents.SIMILAR_STUDY_MODE,
            mapOf(AnalyticsParams.MODE to if (mode == ScopeMode.Inside) AnalyticsValues.SIMILAR_MODE_INSIDE else AnalyticsValues.SIMILAR_MODE_WITH_QURAN),
        )
    }

    /** "N more places" / "Collapse". Logs `similar_study_expand`. */
    fun toggleExpanded(groupId: Int) {
        val current = request.value ?: return
        val open = groupId !in current.expanded
        request.value = Request(current.scope, current.mode, if (open) current.expanded + groupId else current.expanded - groupId, current.language)
        AppTelemetry.logEvent(
            AnalyticsEvents.SIMILAR_STUDY_EXPAND,
            mapOf(AnalyticsParams.ACTION to if (open) AnalyticsValues.SIMILAR_ACTION_EXPAND else AnalyticsValues.SIMILAR_ACTION_COLLAPSE),
        )
    }

    /** "Listen": the places of group [groupId] one after another (one passage per place, in the order of the card). Logs `similar_study_play`. */
    fun playGroup(groupId: Int) {
        val group = built.value?.study?.groups?.firstOrNull { it.id == groupId } ?: return
        val quran = similar.quran.value
        if (quran.isEmpty()) return
        val items = group.members.mapIndexed { i, m ->
            ListenItem(passageId = passageId(groupId, i), surah = m.ref.surah, startAyah = m.ref.ayah, endAyah = m.ref.ayah)
        }
        playback.startListenQueue(
            items = items,
            loadSurah = { number -> quran.firstOrNull { it.surah.number == number } },
            prefs = SurahReaderPreferences.load(),
            echo = false,
        )
        AppTelemetry.logEvent(
            AnalyticsEvents.SIMILAR_STUDY_PLAY,
            mapOf(AnalyticsParams.ACTION to AnalyticsValues.SIMILAR_ACTION_PLAY, AnalyticsParams.KIND to kindValue(group.kind)),
        )
    }

    /** "Listen" when the group is not playing, "Stop" when it is. */
    fun toggleGroup(groupId: Int) {
        if (playing.value?.groupId == groupId) stopPlaying() else playGroup(groupId)
    }

    /** "Stop": ends the queue of this screen (another queue is left alone). Logs `similar_study_play` with action `stop`. */
    fun stopPlaying() = stopPlaying(log = true)

    private fun stopPlaying(log: Boolean) {
        val now = playing.value ?: return
        playback.endListenQueue()
        if (log) {
            val kind = built.value?.study?.groups?.firstOrNull { it.id == now.groupId }?.kind
            AppTelemetry.logEvent(
                AnalyticsEvents.SIMILAR_STUDY_PLAY,
                buildMap {
                    put(AnalyticsParams.ACTION, AnalyticsValues.SIMILAR_ACTION_STOP)
                    if (kind != null) put(AnalyticsParams.KIND, kindValue(kind))
                },
            )
        }
    }

    /** "Compare" was tapped on group [groupId]: only logs (`similar_study_compare`); the UI opens `Dest.TellApart` with the focus of the group. */
    fun compareTapped(groupId: Int) {
        val kind = built.value?.study?.groups?.firstOrNull { it.id == groupId }?.kind
        AppTelemetry.logEvent(AnalyticsEvents.SIMILAR_STUDY_COMPARE, buildMap { if (kind != null) put(AnalyticsParams.KIND, kindValue(kind)) })
    }

    /** A place was tapped and the reader opens ([fromRule]: it is a place of "Usually so, except...", else a place of a group). Only logs. */
    fun ayahOpened(fromRule: Boolean) {
        AppTelemetry.logEvent(
            AnalyticsEvents.SIMILAR_STUDY_OPEN_AYAH,
            mapOf(AnalyticsParams.SOURCE to if (fromRule) AnalyticsValues.SIMILAR_OPEN_FROM_RULE else AnalyticsValues.SIMILAR_OPEN_FROM_GROUP),
        )
    }

    private fun kindValue(kind: StudyKind): String = when (kind) {
        StudyKind.Words -> AnalyticsValues.SIMILAR_KIND_WORDS
        StudyKind.Continuation -> AnalyticsValues.SIMILAR_KIND_CONTINUATION
        StudyKind.Beginning -> AnalyticsValues.SIMILAR_KIND_BEGINNING
        StudyKind.Repeat -> AnalyticsValues.SIMILAR_KIND_REPEAT
        StudyKind.WholeAyah -> AnalyticsValues.SIMILAR_KIND_WHOLE_AYAH
    }

    companion object {
        /** A group card shows this many places before "N more places". */
        const val COLLAPSED_PLACES = 3

        // The passages of this screen carry a negative id (they are no stored passages: nothing is marked from them, like "Juz of the night");
        // the id says which group and which place of it plays. Far from the -1..-30 of the juz of the night.
        private const val ID_BASE = 1_000_000_000L
        private const val PLACES_PER_GROUP = 1_000L

        internal fun passageId(groupId: Int, index: Int): Long = -(ID_BASE + groupId * PLACES_PER_GROUP + index)

        internal fun isStudyItem(item: ListenItem): Boolean = item.passageId <= -ID_BASE

        private fun code(item: ListenItem): Long = -item.passageId - ID_BASE

        internal fun groupOf(item: ListenItem): Int = (code(item) / PLACES_PER_GROUP).toInt()

        internal fun indexOf(item: ListenItem): Int = (code(item) % PLACES_PER_GROUP).toInt()
    }
}
