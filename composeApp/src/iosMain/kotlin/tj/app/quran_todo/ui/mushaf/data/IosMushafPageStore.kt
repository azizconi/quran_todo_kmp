package tj.app.quran_todo.ui.mushaf.data

import kotlinx.cinterop.ByteVar
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.get
import kotlinx.cinterop.reinterpret
import platform.Foundation.NSFileHandle
import platform.Foundation.fileHandleForReadingAtPath
import tj.app.quran_todo.ios.AppFolders
import tj.app.quran_todo.ios.File
import tj.app.quran_todo.ios.nowMillis
import tj.app.quran_todo.ios.synchronized
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import tj.app.quran_todo.common.audio.CacheEntry
import tj.app.quran_todo.common.audio.DownloadStorage
import tj.app.quran_todo.common.mushaf.MushafEdition
import tj.app.quran_todo.common.mushaf.MushafLayoutFormat
import tj.app.quran_todo.common.mushaf.MushafPage
import tj.app.quran_todo.common.mushaf.MushafPages
import tj.app.quran_todo.common.audio.selectEvictions
import tj.app.quran_todo.data.translation.FailureThrottle

/** The font file of a loaded page. */
internal val LoadedPage.font: File get() = File(fontPath)

/**
 * The pages of the mushaf that the downloads keep, as the download work sees them: which pages are pinned, how to pin one, and the
 * cleaning of what an interrupted run left. A fake in the tests of the runner; [MushafPageStore] is the real one.
 */
internal interface PagesSource {
    /** The page is pinned (both files are in the pinned folder). */
    fun has(page: Int): Boolean

    /** Pins [page]: from the cache when it is there, otherwise fetched. True when it is pinned afterwards. */
    suspend fun pin(page: Int): Boolean

    /** Removes the unfinished files of an interrupted run. */
    fun deleteUnfinished()

    /** No pages: the downloads of audio only (and the tests of them). */
    object None : PagesSource {
        override fun has(page: Int): Boolean = false

        override suspend fun pin(page: Int): Boolean = false

        override fun deleteUnfinished() = Unit
    }
}

/**
 * Where a page of the mushaf comes from, in this order (the same order as the word timings, see `WordTimingsStore`):
 *  1. memory: the last [memoryPages] layouts that were read;
 *  2. the pinned copy: pages that "Downloads and storage" fetched (next to the downloaded audio in `downloads/`, never evicted, deleted
 *     only with the downloads);
 *  3. the cache: pages that reading fetched (`mushaf_cache/`, [cacheLimitBytes], the least recently used file goes first);
 *  4. the network ([MushafLayoutSource]): one request for the layout and one for the font, written to the cache.
 *
 * A page is two files, `mushaf_p{page}.json` (the compact copy of [MushafLayoutFormat]) and `mushaf_f{page}.ttf` (the font), with
 * the prefixes of the chosen [MushafEdition] ([edition], read at every call: the person may change it while reading); they are
 * written as `*.part` and renamed, so a file that is there is whole. The fonts are not kept in memory (a `FontFamily` is cheap for the
 * screen to make from the file; the screen keeps the last few).
 *
 * Nothing here shows an error: [load] is null for a page that is neither on the phone nor reachable, and the screen shows its quiet
 * "Page not loaded" placeholder. A request that failed is not repeated for [FailureThrottle.DEFAULT_WINDOW_MS] (30 s) unless the person
 * taps "Retry" (`force`); the downloads ([pin]) are not held back by that, they have their own backoff.
 */
@OptIn(ExperimentalForeignApi::class)
internal class MushafPageStore(
    private val pinned: File,
    private val cache: File,
    private val source: MushafLayoutSource,
    /** The font the pages are drawn in now (the preference of the mushaf); the tests keep V1. */
    private val edition: () -> MushafEdition = { MushafEdition.V1 },
    private val throttle: FailureThrottle = FailureThrottle(),
    private val memoryPages: Int = MEMORY_PAGES,
    private val cacheLimitBytes: Long = CACHE_LIMIT_BYTES,
    private val now: () -> Long = ::nowMillis,
) : MushafPageProvider, PagesSource {
    // The most recently used page is the last entry; the layouts of one edition only ([memoryPrefix]).
    private val memory = LinkedHashMap<Int, MushafPage>()
    private var memoryPrefix = MushafEdition.V1.layoutPrefix

    private val _revision = MutableStateFlow(0L)

    /** Grows with every page that is pinned or deleted from the pinned copies, so a screen can read [pinnedSnapshot] again. */
    override val revision: StateFlow<Long> = _revision.asStateFlow()

    init {
        pinned.mkdirs()
        cache.mkdirs()
    }

    fun layoutName(page: Int, e: MushafEdition = edition()): String = "${e.layoutPrefix}$page.json"

    fun fontName(page: Int, e: MushafEdition = edition()): String = "${e.fontPrefix}$page.ttf"

    /** Memory holds the layouts of one edition: another one empties it. Called inside `synchronized(memory)`. */
    private fun memoryFor(e: MushafEdition): Boolean {
        if (e.layoutPrefix != memoryPrefix) {
            memory.clear()
            memoryPrefix = e.layoutPrefix
        }
        return true
    }

    private fun recall(page: Int, e: MushafEdition): MushafPage? = synchronized(memory) {
        memoryFor(e)
        val found = memory.remove(page) ?: return@synchronized null
        memory[page] = found
        found
    }

    private fun remember(page: Int, value: MushafPage, e: MushafEdition) = synchronized(memory) {
        // A page of the edition that was left while it was on the way is not kept.
        if (e.layoutPrefix != memoryPrefix) return@synchronized
        memory.remove(page)
        memory[page] = value
        while (memory.size > memoryPages) memory.remove(memory.keys.first())
    }

    // -- On the device ---------------------------------------------------------------------------------------

    /** The layout of [page] from memory, the pinned copies or the cache; never the network. */
    fun localPage(page: Int, e: MushafEdition = edition()): MushafPage? {
        recall(page, e)?.let { return it }
        for (directory in listOf(pinned, cache)) {
            val file = File(directory, layoutName(page, e))
            if (!file.isFile()) continue
            val decoded = readLayout(file, page)
            if (decoded != null) {
                if (directory == cache) file.setLastModified(now())
                remember(page, decoded, e)
                return decoded
            }
            // Damaged or of another version: gone, it is fetched again.
            file.delete()
        }
        return null
    }

    /** The font file of [page] from the pinned copies or the cache; never the network. */
    fun localFont(page: Int, e: MushafEdition = edition()): File? {
        for (directory in listOf(pinned, cache)) {
            val file = File(directory, fontName(page, e))
            if (!file.isFile()) continue
            if (isFont(file)) {
                if (directory == cache) file.setLastModified(now())
                return file
            }
            file.delete()
        }
        return null
    }

    /** Both files of [page] are on the phone (in memory counts for the layout). */
    fun isLocal(page: Int, e: MushafEdition = edition()): Boolean = localPage(page, e) != null && localFont(page, e) != null

    // -- Reading ---------------------------------------------------------------------------------------------

    /** The layout of [page]: from the device, else from the network (cached). Null when neither works. */
    suspend fun page(page: Int, force: Boolean = false, e: MushafEdition = edition()): MushafPage? = withContext(Dispatchers.Default) {
        localPage(page, e)?.let { return@withContext it }
        val key = "layout-${e.layoutPrefix}$page"
        if (force) throttle.clear(key) else if (throttle.isBlocked(key)) return@withContext null
        mutexFor(key).withLock {
            localPage(page, e)?.let { return@withLock it }
            val fetched = fetchLayout(page, e)
            if (fetched == null) {
                throttle.markFailed(key)
                null
            } else {
                throttle.clear(key)
                writeLayout(cache, fetched, e)
                File(cache, layoutName(page, e)).setLastModified(now())
                remember(page, fetched, e)
                evictFromCache(keep = setOf(layoutName(page, e)))
                fetched
            }
        }
    }

    /** The font file of [page]: from the device, else from the network (cached). Null when neither works. */
    suspend fun font(page: Int, force: Boolean = false, e: MushafEdition = edition()): File? = withContext(Dispatchers.Default) {
        localFont(page, e)?.let { return@withContext it }
        val key = "font-${e.fontPrefix}$page"
        if (force) throttle.clear(key) else if (throttle.isBlocked(key)) return@withContext null
        mutexFor(key).withLock {
            localFont(page, e)?.let { return@withLock it }
            val target = File(cache, fontName(page, e))
            if (fetchFont(page, e, target)) {
                throttle.clear(key)
                // "Used" is the modification time, as in the cache of the audio.
                target.setLastModified(now())
                evictFromCache(keep = setOf(target.name))
                target
            } else {
                throttle.markFailed(key)
                null
            }
        }
    }

    /** The page and its font, fetched together; null unless both are there. */
    override suspend fun load(page: Int, force: Boolean): LoadedPage? = coroutineScope {
        // One edition for both files, even when the person changes it while they are on the way.
        val e = edition()
        val layout = async { page(page, force, e) }
        val font = async { font(page, force, e) }
        val loadedLayout = layout.await()
        val loadedFont = font.await()
        if (loadedLayout != null && loadedFont != null) LoadedPage(loadedLayout, loadedFont.path, e) else null
    }

    override suspend fun sample(edition: MushafEdition): LoadedPage? = coroutineScope {
        val layout = async { page(tj.app.quran_todo.common.mushaf.MushafFontChoice.SAMPLE_PAGE, e = edition) }
        val font = async { font(tj.app.quran_todo.common.mushaf.MushafFontChoice.SAMPLE_PAGE, e = edition) }
        val loadedLayout = layout.await()
        val loadedFont = font.await()
        if (loadedLayout != null && loadedFont != null) LoadedPage(loadedLayout, loadedFont.path, edition) else null
    }

    /** Fetches [pages] that are not on the device yet, one after the other (a quiet look ahead; a failure is ignored). */
    override suspend fun prefetch(pages: Collection<Int>) {
        for (page in pages) {
            if (page !in 1..MushafPages.COUNT || withContext(Dispatchers.Default) { isLocal(page) }) continue
            load(page)
        }
    }

    // -- Pinned copies (the downloads) --------------------------------------------------------------------------

    /** The page is pinned: both files are in the pinned folder (checked by size, the way [pinnedSnapshot] counts). */
    fun isPinned(page: Int, e: MushafEdition = edition()): Boolean = pinnedBytes(page, e) > 0

    override fun has(page: Int): Boolean = isPinned(page)

    private fun pinnedBytes(page: Int, e: MushafEdition): Long {
        val layout = File(pinned, layoutName(page, e))
        val font = File(pinned, fontName(page, e))
        return if (layout.length() >= MIN_LAYOUT_BYTES && font.length() >= MIN_FONT_BYTES) layout.length() + font.length() else 0L
    }

    /**
     * Makes sure both files of [page] are in the pinned folder: copied from the cache when they are there, otherwise fetched there. True
     * when the page is pinned afterwards. A failure is not remembered: the download work retries with its own backoff.
     */
    override suspend fun pin(page: Int): Boolean = withContext(Dispatchers.Default) {
        val e = edition()
        if (isPinned(page, e)) return@withContext true
        mutexFor("pin-${e.fontPrefix}$page").withLock {
            try {
                pinLayout(page, e) && pinFont(page, e)
            } finally {
                changed()
            }
        }
    }

    private suspend fun pinLayout(page: Int, e: MushafEdition): Boolean {
        val target = File(pinned, layoutName(page, e))
        if (target.length() >= MIN_LAYOUT_BYTES && readLayout(target, page) != null) return true
        val cached = File(cache, layoutName(page, e))
        if (cached.isFile() && readLayout(cached, page) != null) return copy(cached, target)
        val fetched = fetchLayout(page, e) ?: return false
        writeLayout(pinned, fetched, e)
        remember(page, fetched, e)
        return true
    }

    private suspend fun pinFont(page: Int, e: MushafEdition): Boolean {
        val target = File(pinned, fontName(page, e))
        if (isFont(target)) return true
        val cached = File(cache, fontName(page, e))
        if (isFont(cached)) return copy(cached, target)
        return fetchFont(page, e, target)
    }

    /** The pinned pages: page to the bytes of its two files. Only pages that are whole are in it. */
    override fun pinnedSnapshot(): Map<Int, Long> {
        val e = edition()
        val files = pinned.listFiles { file -> file.isFile() && (file.name.startsWith(e.layoutPrefix) || file.name.startsWith(e.fontPrefix)) }
            ?: return emptyMap()
        val layouts = HashMap<Int, Long>()
        val fonts = HashMap<Int, Long>()
        for (file in files) {
            val name = file.name
            when {
                name.startsWith(e.layoutPrefix) && name.endsWith(".json") ->
                    name.removePrefix(e.layoutPrefix).removeSuffix(".json").toIntOrNull()?.let { layouts[it] = file.length() }
                name.startsWith(e.fontPrefix) && name.endsWith(".ttf") ->
                    name.removePrefix(e.fontPrefix).removeSuffix(".ttf").toIntOrNull()?.let { fonts[it] = file.length() }
            }
        }
        val whole = HashMap<Int, Long>()
        for ((page, layoutBytes) in layouts) {
            val fontBytes = fonts[page] ?: continue
            if (layoutBytes >= MIN_LAYOUT_BYTES && fontBytes >= MIN_FONT_BYTES) whole[page] = layoutBytes + fontBytes
        }
        return whole
    }

    /**
     * Deletes the pinned copies of [pages] in [editions] (the chosen one by default: the downloads show its pages); returns the bytes
     * that were freed. A layout that another kept edition shares (V2 and the tajweed font) goes with it only when both go.
     */
    fun deletePinned(pages: Collection<Int>, editions: Collection<MushafEdition> = listOf(edition())): Long {
        var freed = 0L
        val kept = MushafEdition.entries.filter { it !in editions }
        for (page in pages) {
            val fonts = editions.map { fontName(page, it) }
            // The layout stays while a kept edition that shares it still has the font of this page.
            val layouts = editions.map { layoutName(page, it) }.distinct().filter { name ->
                kept.none { layoutName(page, it) == name && File(pinned, fontName(page, it)).exists() }
            }
            for (name in fonts + layouts) {
                val file = File(pinned, name)
                val size = file.length()
                if (file.delete()) freed += size
                File(pinned, name + PART_SUFFIX).delete()
            }
        }
        changed()
        return freed
    }

    /** Deletes every pinned page of every edition; returns the bytes that were freed. */
    fun deleteAllPinned(): Long = deletePinned(partialPages(), MushafEdition.entries)

    /** The pages that have any file of any edition in the pinned folder (whole, one of two, or unfinished). */
    private fun partialPages(): Set<Int> {
        val prefixes = MushafEdition.entries.flatMap { listOf(it.layoutPrefix, it.fontPrefix) }.distinct()
        val files = pinned.listFiles { file -> file.isFile() && file.name.startsWith("mushaf") } ?: return emptySet()
        return files.mapNotNull { file ->
            val prefix = prefixes.firstOrNull { file.name.startsWith(it) } ?: return@mapNotNull null
            file.name.removePrefix(prefix).takeWhile { it.isDigit() }.toIntOrNull()
        }.toSet()
    }

    /** Removes the unfinished files of interrupted downloads (the process died or the work was stopped). */
    override fun deleteUnfinished() {
        pinned.listFiles { file -> file.isFile() && file.name.startsWith("mushaf") && file.name.endsWith(PART_SUFFIX) }
            ?.forEach { it.delete() }
    }

    /** The pinned folder changed outside of this store (the downloads were deleted): a screen reads the snapshot again. */
    fun changed() {
        _revision.value = _revision.value + 1
        synchronized(memory) {
            // The pinned pages may be gone: what is left in memory is only what the cache can give back.
            memory.keys.toList().forEach { page ->
                if (!File(pinned, layoutName(page)).isFile() && !File(cache, layoutName(page)).isFile()) memory.remove(page)
            }
        }
    }

    // -- Cache -----------------------------------------------------------------------------------------------

    /** Bytes the cached pages take on disk. */
    override fun cacheBytes(): Long = cacheFiles().sumOf { it.length() }

    /** Deletes every cached page; returns the bytes that were freed (the pinned ones stay). */
    override fun clearCache(): Long {
        var freed = 0L
        cache.listFiles()?.forEach { file ->
            val size = file.length()
            if (file.isFile() && file.delete()) freed += size
        }
        synchronized(memory) {
            memory.keys.toList().forEach { page -> if (!File(pinned, layoutName(page)).isFile()) memory.remove(page) }
        }
        return freed
    }

    private fun cacheFiles(): List<File> =
        cache.listFiles { file -> file.isFile() && file.name.startsWith("mushaf") && !file.name.endsWith(PART_SUFFIX) }?.toList().orEmpty()

    private fun evictFromCache(keep: Set<String>) {
        val files = cacheFiles()
        val entries = files.map { CacheEntry(it.name, it.length(), it.lastModified()) }
        val doomed = selectEvictions(entries, cacheLimitBytes, cacheLimitBytes / 100 * 90, keep).map { it.name }.toSet()
        files.filter { it.name in doomed }.forEach { it.delete() }
    }

    // -- Files -----------------------------------------------------------------------------------------------

    // A quick swipe through many pages must not open dozens of connections at once.
    private val network = Semaphore(NETWORK_PARALLELISM)

    private suspend fun fetchLayout(page: Int, e: MushafEdition): MushafPage? = try {
        network.withPermit { source.layout(page, e)?.takeIf { it.number == page } }
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: Exception) {
        null
    }

    /** Fetches the font into [target] through a `.part` file; true when a whole font is there afterwards. */
    private suspend fun fetchFont(page: Int, e: MushafEdition, target: File): Boolean {
        target.parentFile?.mkdirs()
        val part = File(target.parentFile, target.name + PART_SUFFIX)
        part.delete()
        return try {
            if (!network.withPermit { source.font(page, e, part) } || !isFont(part)) return false
            target.delete()
            part.renameTo(target)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            false
        } finally {
            part.delete()
        }
    }

    private fun writeLayout(directory: File, page: MushafPage, e: MushafEdition) {
        directory.mkdirs()
        val target = File(directory, layoutName(page.number, e))
        val part = File(directory, target.name + PART_SUFFIX)
        part.writeText(MushafLayoutFormat.encode(page))
        target.delete()
        if (!part.renameTo(target)) part.delete()
    }

    private fun readLayout(file: File, page: Int): MushafPage? = try {
        MushafLayoutFormat.decode(file.readText(), page)
    } catch (_: Exception) {
        null
    }

    private fun copy(from: File, to: File): Boolean {
        val part = File(to.parentFile, to.name + PART_SUFFIX)
        return try {
            from.copyTo(part, overwrite = true)
            to.delete()
            part.renameTo(to)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            false
        } finally {
            part.delete()
        }
    }

    /** A file that starts the way a TrueType/OpenType font does and is big enough to hold glyphs (an error page is neither). */
    private fun isFont(file: File): Boolean {
        if (!file.isFile() || file.length() < MIN_FONT_BYTES) return false
        return try {
            val handle = NSFileHandle.fileHandleForReadingAtPath(file.path) ?: return false
            val data = handle.readDataUpToLength(4u, error = null) ?: return false
            handle.closeAndReturnError(null)
            if (data.length.toInt() < 4) return false
            val bytes = data.bytes?.reinterpret<ByteVar>() ?: return false
            val head = ByteArray(4) { bytes[it] }
            val tag = head.decodeToString()
            tag == "true" || tag == "OTTO" || tag == "ttcf" ||
                (head[0] == 0.toByte() && head[1] == 1.toByte() && head[2] == 0.toByte() && head[3] == 0.toByte())
        } catch (_: Exception) {
            false
        }
    }

    companion object {
        /** Decoded layouts kept in memory (a page is a few kilobytes decoded). */
        const val MEMORY_PAGES = 10

        /** Requests of this store on the way at once. */
        const val NETWORK_PARALLELISM = 4

        /** The cache of pages that reading fetched: about 300 pages with their fonts; the pinned pages are not part of it. */
        const val CACHE_LIMIT_BYTES = 48L * 1024 * 1024

        /** Anything smaller than this is an error page or an empty answer, not a layout / a font. */
        const val MIN_LAYOUT_BYTES = 300L
        const val MIN_FONT_BYTES = 4_096L

        private const val PART_SUFFIX = ".part"

        /** The store the app uses: pinned pages beside the downloads, the cache in its own folder. */
        val shared: MushafPageStore by lazy {
            // Fonts must be in a place that is there at the next start: pages that reading fetched go to Caches (the system may clear
            // them, the page is fetched again), the pinned ones are in the folder of the downloads.
            val cache = File(AppFolders.caches, "mushaf_cache")
            val prefs = tj.app.quran_todo.ui.platform.iosPrefs(tj.app.quran_todo.ui.state.UiPrefs.PREFS_NAME)
            MushafPageStore(
                pinned = DownloadStorage.shared.directory,
                cache = cache,
                source = QuranComMushafSource(scratch = cache),
                edition = { tj.app.quran_todo.ui.state.UiPrefs.mushafEditionOf(prefs) },
            )
        }

        private val mutexMapGuard = Mutex()
        private val keyMutexes = mutableMapOf<String, Mutex>()

        private suspend fun mutexFor(key: String): Mutex = mutexMapGuard.withLock { keyMutexes.getOrPut(key) { Mutex() } }
    }
}
