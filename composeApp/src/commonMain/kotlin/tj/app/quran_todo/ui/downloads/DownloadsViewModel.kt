package tj.app.quran_todo.ui.downloads

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import tj.app.quran_todo.ui.platform.IO
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.sample
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import tj.app.quran_todo.common.audio.Reciter
import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.common.i18n.LanguageStorage
import tj.app.quran_todo.data.bundled.QuranFacts
import tj.app.quran_todo.data.database.dao.HifzDao
import tj.app.quran_todo.data.database.entity.quran.SurahEntity
import tj.app.quran_todo.data.translation.BundledTranslations
import tj.app.quran_todo.data.translation.TranslationCatalog
import tj.app.quran_todo.data.translation.TranslationChoice
import tj.app.quran_todo.data.translation.TranslationVersions
import tj.app.quran_todo.domain.repository.QuranReferenceRepository
import tj.app.quran_todo.domain.repository.QuranRemoteRepository
import tj.app.quran_todo.ui.i18n.translationCopy
import tj.app.quran_todo.ui.translation.TranslationRowState
import tj.app.quran_todo.hifz.HifzRepository
import tj.app.quran_todo.hifz.model.SurahHifzStatus
import tj.app.quran_todo.hifz.schedule.TextMetrics
import tj.app.quran_todo.ui.state.HomeViewModel
import tj.app.quran_todo.ui.common.JuzIndex
import tj.app.quran_todo.ui.home.HomeRows
import tj.app.quran_todo.ui.home.HomeStateBuilder
import tj.app.quran_todo.ui.home.QuranIndex
import tj.app.quran_todo.ui.home.RowsInput
import tj.app.quran_todo.ui.home.SurahRowUi
import tj.app.quran_todo.ui.home.SurahSearch
import tj.app.quran_todo.ui.i18n.downloadsCopy
import tj.app.quran_todo.ui.i18n.pagesCopy
import tj.app.quran_todo.common.mushaf.MushafPages
import tj.app.quran_todo.ui.state.UiPrefs
import tj.app.quran_todo.ui.undo.UndoState

/**
 * State and actions of "Downloads and storage". The files on disk are the truth about what is downloaded ([DownloadStorage] is read
 * again whenever it changes); the queue file says what is asked for ([DownloadQueue]); the work does the fetching in the background
 * ([DownloadsManager]), so nothing here has to stay alive for a download to go on.
 *
 * The shared [HomeViewModel] (names of surahs) and [HifzRepository] (the plan) are injected through the constructor, never through
 * `koinViewModel` (see docs/redesign/API.md).
 */
@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
class DownloadsViewModel(
    private val manager: DownloadsService,
    private val hifz: HifzRepository,
    private val home: HomeViewModel,
    private val uiPrefs: UiPrefs,
    private val quran: QuranRemoteRepository,
    private val hifzDao: HifzDao,
    private val references: QuranReferenceRepository,
    private val cache: ListeningCache,
    private val space: StorageSpace,
) : ViewModel() {
    private val language = MutableStateFlow(LanguageStorage.getSavedLanguage() ?: LanguageStorage.getDeviceLanguage())
    private val eventChannel = Channel<DownloadsEvent>(Channel.BUFFERED)

    /** One-shot events. */
    val events: Flow<DownloadsEvent> = eventChannel.receiveAsFlow()

    private val completedFlow = MutableSharedFlow<String>(extraBufferCapacity = 16)

    /**
     * The id of a row whose download has just finished in this session (movement no. 30: the ring turns into a check, "Success" is felt
     * once). Only the transition from "downloading" to "complete" is reported: nothing for what was complete when the screen opened.
     */
    val completed: SharedFlow<String> = completedFlow.asSharedFlow()

    private val completionTracker = DownloadCompletionTracker()

    /**
     * The deferred deletion (decision 9): [deleteWithUndo] hides the row and the files go when the window of "Undo" ends; a process that
     * is killed in the window deletes them at the next start.
     */
    private val deletion = DownloadDeletion(
        scope = viewModelScope,
        store = manager.prefs.pendingDeletes,
        executor = { job -> if (job.pages) manager.deletePages(job.pageNumbers) else manager.delete(job.keys) },
        io = Dispatchers.IO,
    )

    /** What the bar of "Undo" shows after [deleteWithUndo]. */
    val deleteUndo: StateFlow<UndoState<DownloadDeleteJob>> = deletion.state

    fun setLanguage(next: AppLanguage) {
        language.value = next
    }

    // -- Sources -------------------------------------------------------------------------------

    /** The length of every ayah of the bundled text, for the size estimates; null until it is read (or when it cannot be). */
    private val metrics: StateFlow<TextMetrics?> = flow { emit(loadMetrics()) }
        .flowOn(Dispatchers.IO)
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private suspend fun loadMetrics(): TextMetrics? = try {
        quran.ensureQuranInstalled()
        val rows = hifzDao.getMetricRows()
        if (rows.size == QuranFacts.AYAH_COUNT) TextMetrics.fromRows(rows) else null
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: Exception) {
        null
    }

    @kotlin.concurrent.Volatile
    private var cachedIndex: Pair<List<SurahEntity>, QuranIndex>? = null

    /** Only the names and the ayah counts are needed: the 114 surah rows, not the whole Quran. */
    private fun indexFor(rows: List<SurahEntity>): QuranIndex {
        cachedIndex?.takeIf { it.first === rows }?.let { return it.second }
        return QuranIndex.fromSurahRows(rows).also { cachedIndex = rows to it }
    }

    /** The 114 rows with the names of surahs in the language of the app. */
    private val catalog: Flow<List<SurahRowUi>> = combine(
        home.uiState
            .map { Triple(it.surahList, it.chapterNames, it.surahRows) }
            .distinctUntilChanged { a, b -> a.first === b.first && a.second === b.second && a.third === b.third },
        language,
    ) { (surahList, chapterNames, complete), language ->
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
    }

    /** The surahs of "My plan" (see [DownloadSelection.planSurahs]); empty without a plan. */
    private val planSurahs: Flow<List<Int>> = combine(
        hifz.plan().catch { emit(null) },
        hifz.coverageStatuses().catch { emit(emptyMap<Int, SurahHifzStatus>()) },
        DownloadSelection::planSurahs,
    ).distinctUntilChanged()

    /**
     * The files that are downloaded, read again (off the main thread) when the set changes; at most about three times a second: the
     * audio by its cache key, and next to it the pinned pages of the mushaf by [PageKeys] (task F3a).
     */
    private val files: Flow<Map<String, Long>> = combine(
        // The pinned pages are those of the chosen font of the mushaf: another font is another set.
        combine(manager.storage.revision, manager.pages.revision, uiPrefs.mushafEdition) { audio, pages, edition -> Triple(audio, pages, edition) }
            .sample(FILES_SAMPLE_MS)
            .onStart { emit(Triple(-1L, -1L, uiPrefs.mushafEdition.value)) }
            .mapLatest { filesNow() }
            .flowOn(Dispatchers.IO),
        deletion.hiddenKeys,
    ) { all, hidden -> if (hidden.isEmpty()) all else all - hidden }

    /** Every downloaded file now: the audio by its cache key and the pinned pages by [PageKeys]. */
    private fun filesNow(): Map<String, Long> =
        manager.storage.snapshot() + manager.pages.pinnedSnapshot().mapKeys { (page, _) -> PageKeys.of(page) }

    /** [filesNow] without the files whose deletion waits for the end of the window of "Undo": for the screen they are already gone. */
    private fun visibleFilesNow(): Map<String, Long> = filesNow() - deletion.hiddenKeys.value

    /** The editions that are stored whole (6236 ayahs in the database), read again when one is downloaded or deleted. */
    private val downloadedTranslations: Flow<Set<String>> = references.translationChanges
        .mapLatest { runCatching { references.downloadedTranslations() }.getOrDefault(emptySet()) }
        .flowOn(Dispatchers.IO)

    /** The stored editions and the choice of the person: the section "Translations" is drawn from both. */
    private val translationState: Flow<Set<String>> =
        combine(downloadedTranslations, TranslationChoice.store.revision) { downloaded, _ -> downloaded }

    /** The work is "waiting" only when it has been for a moment: a work that is about to start is not "waiting for Wi-Fi". */
    private val phase: Flow<WorkPhase> = manager.phase
        .debounce { if (it == WorkPhase.WAITING) PHASE_SETTLE_MS else 0L }
        .onStart { emit(WorkPhase.NONE) }
        .distinctUntilChanged()

    private val cacheBytes = MutableStateFlow(0L)


    // -- The model of the rows -----------------------------------------------------------------

    private class RowDef(
        val id: String,
        val kind: DownloadKind,
        val number: Int,
        val name: String,
        val arabic: String,
        val segments: List<Segment>,
        val firstSurah: Int,
        val lastSurah: Int,
        val keys: List<String>,
        val estimate: Long?,
        /** The pages of a pages row ([DownloadKind.PAGES]); empty for the others. */
        val pages: List<Int> = emptyList(),
    )

    private class Defs(
        val reciter: Reciter,
        val plan: RowDef?,
        val planRows: List<RowDef>,
        val pagesAll: RowDef,
        val pagesJuz: List<RowDef>,
        val juz: List<RowDef>,
        val surahs: List<RowDef>,
        val searchIndex: SurahSearch.Index?,
    ) {
        val all: Map<String, RowDef> = buildMap {
            plan?.let { put(it.id, it) }
            (juz + surahs + pagesJuz + pagesAll).forEach { put(it.id, it) }
        }
    }

    @kotlin.concurrent.Volatile
    private var latest: Defs? = null

    /** What does not depend on the files: the rows, their ayahs and sizes. Rebuilt when the reciter, the names, the plan or the text change. */
    private val defs: Flow<Defs> = combine(catalog, planSurahs, uiPrefs.reciter, metrics) { rows, planSurahs, reciter, metrics ->
        buildDefs(rows, planSurahs, reciter, metrics)
    }.flowOn(Dispatchers.Default)

    private fun buildDefs(rows: List<SurahRowUi>, planSurahs: List<Int>, reciter: Reciter, metrics: TextMetrics?): Defs {
        fun def(
            kind: DownloadKind,
            number: Int,
            name: String,
            arabic: String,
            segments: List<Segment>,
            firstSurah: Int,
            lastSurah: Int,
        ) = RowDef(
            id = DownloadRequest.idOf(kind, number.takeIf { kind != DownloadKind.PLAN }, reciter.id),
            kind = kind,
            number = number,
            name = name,
            arabic = arabic,
            segments = segments,
            firstSurah = firstSurah,
            lastSurah = lastSurah,
            keys = DownloadSelection.keys(segments, reciter),
            estimate = metrics?.let { DownloadSize.segmentsBytes(it, segments, reciter) },
        )

        val surahDefs = rows.map { row ->
            def(DownloadKind.SURAH, row.number, row.name, row.arabicName, DownloadSelection.surah(row.number), row.number, row.number)
        }
        val bySurah = surahDefs.associateBy { it.number }
        val juzDefs = (1..JuzIndex.COUNT).map { juz ->
            val range = JuzIndex.range(juz)
            def(DownloadKind.JUZ, juz, "", JuzIndex.arabicName(juz), DownloadSelection.juz(juz), range.startSurah, range.endSurah)
        }
        val planRows = planSurahs.mapNotNull { bySurah[it] }
        val plan = planRows.takeIf { it.isNotEmpty() }?.let {
            def(DownloadKind.PLAN, 0, "", "", DownloadSelection.surahs(it.map { row -> row.number }), it.minOf { row -> row.number }, it.maxOf { row -> row.number })
        }
        // "Mushaf pages" (task F3a): all 604 and the pages of each juz; the size is one estimate for every page ([PagesSize]).
        fun pagesDef(juz: Int?): RowDef {
            val pages = if (juz == null) (1..MushafPages.COUNT).toList() else MushafPages.pagesOfJuz(juz).toList()
            return RowDef(
                id = DownloadRequest.pagesId(juz),
                kind = DownloadKind.PAGES,
                number = juz ?: 0,
                name = "",
                arabic = juz?.let(JuzIndex::arabicName).orEmpty(),
                segments = emptyList(),
                firstSurah = 0,
                lastSurah = 0,
                keys = pages.map(PageKeys::of),
                estimate = PagesSize.estimateBytes(pages, uiPrefs.mushafEdition.value),
                pages = pages,
            )
        }
        return Defs(
            reciter = reciter,
            plan = plan,
            planRows = planRows,
            pagesAll = pagesDef(null),
            pagesJuz = (1..JuzIndex.COUNT).map { pagesDef(it) },
            juz = juzDefs,
            surahs = surahDefs,
            searchIndex = if (rows.isEmpty()) null else HomeStateBuilder.searchIndex(rows),
        ).also { latest = it }
    }

    private class Status(val files: Map<String, Long>, val queue: QueueState, val phase: WorkPhase, val translations: Set<String>)

    private class Options(val wifiOnly: Boolean, val withTranslation: Boolean)

    private val status: Flow<Status> = combine(files, manager.queue.state, phase, translationState, ::Status)

    private val options: Flow<Options> = combine(manager.prefs.wifiOnly, manager.prefs.withTranslation, ::Options)

    val ui: StateFlow<DownloadsUi> = combine(defs, status, options, cacheBytes, metrics) { defs, status, options, cache, metrics ->
        build(defs, status, options, cache, metrics)
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DownloadsUi())

    init {
        refreshCache()
        viewModelScope.launch(Dispatchers.IO) { references.checkTranslationUpdates() }
        // The files of a deletion that was cut short by the end of the process (or of another instance of this screen).
        viewModelScope.launch { deletion.runLeftovers() }
        viewModelScope.launch {
            ui.filter { it.loaded }.collect { ui ->
                val rows = buildList {
                    ui.planAll?.let(::add)
                    addAll(ui.planRows)
                    ui.pagesAll?.let(::add)
                    addAll(ui.pagesJuz)
                    addAll(ui.juz)
                    addAll(ui.surahs)
                }
                val active = rows.filter { it.queue is RowQueue.Active || it.queue is RowQueue.Paused || it.queue is RowQueue.Waiting }.mapTo(HashSet()) { it.id }
                val complete = rows.filter { it.state is RowState.Complete }.mapTo(HashSet()) { it.id }
                completionTracker.update(active, complete).forEach { completedFlow.tryEmit(it) }
            }
        }
    }

    override fun onCleared() {
        // The scope is cancelled: a waiting deletion cannot run out its window any more, so it is done now.
        deletion.finishNow()
        super.onCleared()
    }

    private fun build(defs: Defs, status: Status, options: Options, cacheBytes: Long, metrics: TextMetrics?): DownloadsUi {
        val queue = status.queue
        val active = queue.active

        fun rowOf(def: RowDef): RowUi {
            val state = rowState(def.keys, status.files)
            val doneNow = when (state) {
                is RowState.Partial -> state.done
                is RowState.Complete -> state.total
                RowState.NotDownloaded -> 0
            }
            val inQueue = queue.contains(def.id)
            val rowQueue = when {
                !inQueue -> RowQueue.None
                queue.failures.any { it.requestId == def.id } -> RowQueue.Failed
                active?.id == def.id && queue.paused -> RowQueue.Paused(doneNow, def.keys.size)
                active?.id == def.id -> RowQueue.Active(doneNow, def.keys.size)
                else -> RowQueue.Waiting
            }
            val pagesText = if (def.kind == DownloadKind.PAGES) pagesCopy(language.value) else null
            return RowUi(
                id = def.id,
                kind = def.kind,
                number = def.number,
                // The title of a pages row is made here, in the language of the app; the others are named by the screen.
                name = when {
                    pagesText == null -> def.name
                    def.number == 0 -> pagesText.downloadsAllTitle
                    else -> pagesText.juzRowTitle(def.number)
                },
                arabicName = def.arabic,
                firstSurah = def.firstSurah,
                lastSurah = def.lastSurah,
                surahCount = if (def.kind == DownloadKind.PLAN) def.segments.size else def.lastSurah - def.firstSurah + 1,
                ayahCount = if (def.kind == DownloadKind.PAGES) 0 else def.keys.size,
                pageCount = def.pages.size,
                estimateBytes = def.estimate,
                state = state,
                queue = rowQueue,
                ring = when (rowQueue) {
                    is RowQueue.Active -> ringOf(rowQueue.done, rowQueue.total)
                    is RowQueue.Paused -> ringOf(rowQueue.done, rowQueue.total)
                    else -> null
                },
            )
        }

        val queueUi = if (queue.requests.isEmpty()) {
            null
        } else {
            val files = status.files
            val keys = active?.keys().orEmpty()
            val pending = queue.requests.filter { request -> queue.failures.none { it.requestId == request.id } }
            QueueUi(
                title = active?.title.orEmpty(),
                done = keys.count { it in files },
                total = keys.size,
                waiting = queue.waiting,
                remainingBytes = metrics?.let {
                    DownloadSize.remainingBytes(pending, files, it) + PagesSize.remainingBytes(pending, files, uiPrefs.mushafEdition.value) + translationBytes(pending)
                },
                paused = queue.paused,
                phase = status.phase,
                failedAyahs = queue.failedAyahs,
                failedTranslations = queue.failedTranslations,
                failedPages = queue.failedPages,
                hasActive = active != null,
            )
        }

        return DownloadsUi(
            loaded = defs.surahs.isNotEmpty(),
            reciter = defs.reciter,
            wifiOnly = options.wifiOnly,
            withTranslation = options.withTranslation,
            chosenBundled = BundledTranslations.shared.has(TranslationChoice.store.editionFor(language.value).key),
            queue = queueUi,
            storage = StorageUi(
                downloadsBytes = status.files.values.sum(),
                cacheBytes = cacheBytes,
                freeBytes = space.freeBytes(),
            ),
            planAll = defs.plan?.let(::rowOf),
            planRows = defs.planRows.map(::rowOf),
            pagesAll = rowOf(defs.pagesAll),
            pagesJuz = defs.pagesJuz.map(::rowOf),
            juz = defs.juz.map(::rowOf),
            surahs = defs.surahs.map(::rowOf),
            translations = translationRows(status),
            searchIndex = defs.searchIndex,
        )
    }

    private fun ringOf(done: Int, total: Int): Float = if (total <= 0) 0f else (done.toFloat() / total).coerceIn(0f, 1f)

    /** The bytes still to come of the translations in [pending]. */
    private fun translationBytes(pending: List<DownloadRequest>): Long = pending
        .filter { it.kind == DownloadKind.TRANSLATION }
        .sumOf { request -> TranslationCatalog.byKey(request.edition)?.wireBytes ?: 0L }

    /** The chosen edition first, then the other editions that are on the phone whole (they can be deleted here). */
    private fun translationRows(status: Status): List<TranslationRowUi> {
        val language = language.value
        val chosen = TranslationChoice.store.editionFor(language)
        val queue = status.queue
        val active = queue.active
        val bundled = BundledTranslations.shared
        val others = TranslationCatalog.all.filter { it.key in status.translations && it.key != chosen.key }.filter {
            TranslationRowState.listed(bundled.has(it.key), chosen = false, complete = true, updateAvailable = TranslationVersions.shared.updateAvailable(it))
        }
        return (listOf(chosen) + others).map { edition ->
            val id = DownloadRequest.translationId(edition.key)
            val rowQueue = when {
                !queue.contains(id) -> RowQueue.None
                queue.failures.any { it.requestId == id } -> RowQueue.Failed
                active?.id == id && queue.paused -> RowQueue.Paused(0, 0)
                active?.id == id -> RowQueue.Active(0, 0)
                else -> RowQueue.Waiting
            }
            TranslationRowUi(
                key = edition.key,
                name = edition.name.of(language),
                author = edition.author.of(language),
                wireBytes = edition.wireBytes,
                complete = edition.key in status.translations,
                updateAvailable = edition.key in status.translations && TranslationVersions.shared.updateAvailable(edition),
                chosen = edition.key == chosen.key,
                queue = rowQueue,
                bundled = bundled.has(edition.key),
            )
        }
    }

    // -- Actions -------------------------------------------------------------------------------

    /** The person tapped "Download" on a row (or "Retry" on a failed one). */
    fun download(rowId: String) {
        val defs = latest ?: return
        val def = defs.all[rowId] ?: return
        val state = rowState(def.keys, visibleFilesNow())
        if (state is RowState.Complete) return
        val have = (state as? RowState.Partial)?.bytes ?: 0L
        val missing = ((def.estimate ?: 0L) - have).coerceAtLeast(0L)
        if (missing > 0 && space.freeBytes() < missing + SPACE_RESERVE_BYTES) {
            eventChannel.trySend(DownloadsEvent.NotEnoughSpace)
            return
        }
        val title = titleOf(def)
        val request = DownloadRequest(
            id = def.id,
            kind = def.kind,
            title = title,
            reciterId = defs.reciter.id,
            // The pages of the mushaf have no translation and no reciter.
            language = language.value.name.takeIf { manager.prefs.withTranslation.value && def.kind != DownloadKind.PAGES },
            segments = def.segments,
            pages = def.pages,
        )
        manager.enqueue(request, def.estimate ?: 0L)
    }

    /** The title of the row in the language of the app (the name of the request and of the line of the bar of "Undo"). */
    private fun titleOf(def: RowDef): String {
        val copy = downloadsCopy(language.value)
        val pagesText = pagesCopy(language.value)
        return when (def.kind) {
            DownloadKind.SURAH -> def.name
            DownloadKind.JUZ -> copy.juzTitleLabel(def.number)
            DownloadKind.PLAN -> copy.sectionPlan
            DownloadKind.PAGES -> if (def.number == 0) pagesText.downloadsAllTitle else pagesText.juzRowTitle(def.number)
            // Translations are not rows of this list: they have their own section.
            DownloadKind.TRANSLATION -> def.name
        }
    }

    /** The person tapped "Download whole" on a translation (or "Retry" on a failed one). */
    fun downloadTranslation(key: String) {
        val edition = TranslationCatalog.byKey(key) ?: return
        val copy = translationCopy(language.value)
        manager.enqueueTranslation(edition, copy.row(edition.name.of(language.value)))
    }

    /** Removes a stored translation from the phone. */
    fun deleteTranslation(key: String) {
        val edition = TranslationCatalog.byKey(key) ?: return
        viewModelScope.launch {
            withContext(Dispatchers.IO) { references.deleteTranslation(edition) }
            eventChannel.trySend(DownloadsEvent.Deleted)
        }
    }

    /** True once: the first time the screen starts a download, it may ask for the permission to show the notification. */
    fun takeNotificationPermissionTurn(): Boolean {
        if (manager.prefs.notificationPermissionAsked) return false
        manager.prefs.notificationPermissionAsked = true
        return true
    }

    fun pauseAll() = manager.pauseAll()

    fun resume() = manager.resume()

    fun cancelAll() = manager.cancelAll()

    fun cancel(rowId: String) = manager.cancel(rowId)

    fun retry() = manager.retry()

    fun setWifiOnly(value: Boolean) {
        manager.prefs.setWifiOnly(value)
        manager.onNetworkChoiceChanged()
    }

    fun setWithTranslation(value: Boolean) = manager.prefs.setWithTranslation(value)

    /** Deletes the downloaded files of one row. */
    fun delete(rowId: String) {
        val def = latest?.all?.get(rowId) ?: return
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                if (def.kind == DownloadKind.PAGES) manager.deletePages(def.pages) else manager.delete(def.keys)
            }
            eventChannel.trySend(DownloadsEvent.Deleted)
        }
    }

    /**
     * Deletes the downloaded files of one row with "Undo" (decision 8, 9): the row is gone from the screen at once and [deleteUndo]
     * says what the bar shows; the files are removed when the window ends, at the next deletion, when the screen goes away, or (if the
     * process is killed) at the next start. No confirmation: the bar is the way back.
     */
    fun deleteWithUndo(rowId: String) {
        val def = latest?.all?.get(rowId) ?: return
        deletion.delete(
            DownloadDeleteJob(
                rowId = rowId,
                name = titleOf(def),
                pages = def.kind == DownloadKind.PAGES,
                keys = if (def.kind == DownloadKind.PAGES) emptyList() else def.keys,
                pageNumbers = def.pages,
            ),
        )
    }

    /** "Undo" on the bar: the files stay and the row is shown again. */
    fun undoDelete() {
        deletion.undo()
    }

    /** The next action of the screen: the deletion that waits is done now (a bar that stays until then is closed by the screen). */
    fun commitDelete() = deletion.commitNow()

    /** True while a screen reader is on: the bar stays until the next action instead of 10 seconds. */
    fun setScreenReaderOn(on: Boolean) {
        deletion.windowMs = tj.app.quran_todo.ui.undo.windowFor(on)
    }

    /** "Delete all downloads": asked for audio is not wanted any more, so the queue goes too. */
    fun deleteAll() {
        manager.cancelAll()
        viewModelScope.launch {
            withContext(Dispatchers.IO) { manager.deleteAll() }
            eventChannel.trySend(DownloadsEvent.Deleted)
        }
    }

    /** "Clear" the listening cache (the downloads are not touched). */
    fun clearCache() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                cache.clear()
                manager.pages.clearCache()
            }
            cacheBytes.value = 0L
            eventChannel.trySend(DownloadsEvent.CacheCleared)
        }
    }

    /** Reads the size of the cache again (the cache grows while the person listens). */
    fun refreshCache() {
        viewModelScope.launch {
            // The listening cache and the cache of the pages the person has read: both go with "Clear".
            cacheBytes.value = withContext(Dispatchers.IO) { cache.totalBytes() + manager.pages.cacheBytes() }
        }
    }

    private companion object {
        const val FILES_SAMPLE_MS = 300L
        const val PHASE_SETTLE_MS = 1_500L

        /** A download does not start when it would leave less than this free on the phone. */
        const val SPACE_RESERVE_BYTES = 64L * 1024 * 1024
    }
}
