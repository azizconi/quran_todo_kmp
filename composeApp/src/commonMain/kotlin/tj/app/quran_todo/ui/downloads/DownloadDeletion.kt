package tj.app.quran_todo.ui.downloads

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import tj.app.quran_todo.ui.undo.PendingUndo
import tj.app.quran_todo.ui.undo.UNDO_WINDOW_MS
import tj.app.quran_todo.ui.undo.UndoState
import kotlin.coroutines.CoroutineContext
import kotlin.coroutines.EmptyCoroutineContext

/**
 * One deletion of downloaded files that waits for the end of the window of "Undo": the files of [rowId] ([keys] of audio, or the
 * [pageNumbers] of the mushaf when [pages] is set). [name] is for the line of the bar.
 */
class DownloadDeleteJob(
    val rowId: String,
    val name: String,
    val pages: Boolean,
    val keys: List<String>,
    val pageNumbers: List<Int>,
)

/** Where the list of deletions that have not been done yet is kept between launches (a string in the preferences). */
interface PendingDeletesStore {
    fun read(): String?
    fun write(text: String?)
}

/**
 * The deferred deletion of downloads (phase 5, decision 9). Deleting a download hides the row at once ([hiddenKeys]) and starts the
 * window of "Undo"; the files are removed from the disk only when the window ends ([executor]). The job is written to [store]
 * before anything else, so a process that is killed in the window leaves it there and [runLeftovers] deletes the files at the next
 * start. "Undo" forgets the job and shows the row again; nothing was touched on the disk.
 */
class DownloadDeletion(
    scope: CoroutineScope,
    private val store: PendingDeletesStore,
    /** Deletes the files of a job from the disk (blocking). */
    private val executor: (DownloadDeleteJob) -> Unit,
    /** Where [executor] runs (the IO dispatcher in the app). */
    private val io: CoroutineContext = EmptyCoroutineContext,
    windowMs: Long? = UNDO_WINDOW_MS,
    clock: () -> Long = { 0L },
) {
    private val _hidden = MutableStateFlow<Set<String>>(emptySet())

    /** The keys of the files that are deleted as far as the screen is concerned (they are on the disk until the window ends). */
    val hiddenKeys: StateFlow<Set<String>> = _hidden.asStateFlow()

    private val pending = PendingUndo<DownloadDeleteJob>(
        scope = scope,
        onCommit = { job -> commit(job) },
        onRestore = { job -> restore(job) },
        windowMs = windowMs,
        clock = clock,
    )

    /** What the bar of "Undo" shows. */
    val state: StateFlow<UndoState<DownloadDeleteJob>> get() = pending.state

    /** The time the bar stays: null while a screen reader is on (until the next action). */
    var windowMs: Long?
        get() = pending.windowMs
        set(value) {
            pending.windowMs = value
        }

    /** The person deleted a download: hide it, remember the job on disk, open the window. */
    fun delete(job: DownloadDeleteJob) {
        // A deletion that is still waiting is committed first (one bar), then this one is written down.
        pending.commitNow()
        write(read() + job)
        _hidden.update { it + jobKeys(job) }
        pending.offer(job)
    }

    /** "Undo". Returns the row id that came back, or null when nothing was waiting. */
    fun undo(): String? = pending.undo()?.rowId

    /** The next action or leaving the screen: the waiting deletion is done now. */
    fun commitNow() = pending.commitNow()

    /**
     * At the start of the app (or of the screen): every job that was written down and is not the one waiting now was cut short by the
     * end of the process; its files are deleted now.
     */
    suspend fun runLeftovers() {
        val waiting = (pending.state.value as? UndoState.Pending<DownloadDeleteJob>)?.item?.rowId
        val leftovers = read().filter { it.rowId != waiting }
        if (leftovers.isEmpty()) return
        for (job in leftovers) {
            runCatching { withContext(io) { executor(job) } }
            write(read().filter { it.rowId != job.rowId })
        }
    }

    /**
     * Deletes every job that was written down, here and now, on the calling thread. For the end of the life of the screen model, when
     * its scope is already cancelled and the window cannot run out any more: the files go instead of waiting for the next start.
     */
    fun finishNow() {
        for (job in read()) runCatching { executor(job) }
        write(emptyList())
        _hidden.value = emptySet()
    }

    private suspend fun commit(job: DownloadDeleteJob) {
        try {
            withContext(io) { executor(job) }
        } finally {
            write(read().filter { it.rowId != job.rowId })
            _hidden.update { it - jobKeys(job).toSet() }
        }
    }

    private fun restore(job: DownloadDeleteJob) {
        write(read().filter { it.rowId != job.rowId })
        _hidden.update { it - jobKeys(job).toSet() }
    }

    private fun jobKeys(job: DownloadDeleteJob): List<String> =
        if (job.pages) job.pageNumbers.map(PageKeys::of) else job.keys

    // -- the persisted list --------------------------------------------------------------------------------------------

    private fun read(): List<DownloadDeleteJob> =
        store.read().orEmpty().lineSequence().mapNotNull(::decode).toList()

    private fun write(jobs: List<DownloadDeleteJob>) {
        store.write(if (jobs.isEmpty()) null else jobs.joinToString("\n", transform = ::encode))
    }

    private companion object {
        // One job per line: id TAB kind (A audio, P pages) TAB name TAB numbers or keys separated by commas. A name with a tab or a
        // line break is cleaned before it is written.
        fun encode(job: DownloadDeleteJob): String {
            val items = if (job.pages) job.pageNumbers.joinToString(",") else job.keys.joinToString(",")
            return listOf(job.rowId, if (job.pages) "P" else "A", job.name.replace('\t', ' ').replace('\n', ' '), items).joinToString("\t")
        }

        fun decode(line: String): DownloadDeleteJob? {
            val parts = line.split('\t')
            if (parts.size != 4 || parts[0].isEmpty()) return null
            val items = parts[3].split(',').filter { it.isNotEmpty() }
            return when (parts[1]) {
                "P" -> DownloadDeleteJob(parts[0], parts[2], pages = true, keys = emptyList(), pageNumbers = items.mapNotNull { it.toIntOrNull() })
                "A" -> DownloadDeleteJob(parts[0], parts[2], pages = false, keys = items, pageNumbers = emptyList())
                else -> null
            }
        }
    }
}

/**
 * Finds the rows that were being downloaded and are now complete ("the ring turns into a check", movement no. 30). Each snapshot of
 * the rows says which are active and which are complete; a row is reported once, in the snapshot where it is complete and no longer
 * active, and only when the tracker saw it active before. So nothing is reported for what was complete when the screen opened, and
 * nothing for a row that was complete before without a download in this session.
 */
class DownloadCompletionTracker {
    private var wasActive: Set<String> = emptySet()

    /** [active] and [complete] are the row ids of this snapshot; returns the ids that finished since the previous one. */
    fun update(active: Set<String>, complete: Set<String>): List<String> {
        val finished = wasActive.filter { it in complete && it !in active }
        wasActive = active
        return finished
    }
}
