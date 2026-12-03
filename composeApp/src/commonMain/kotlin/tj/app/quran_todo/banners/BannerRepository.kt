package tj.app.quran_todo.banners

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.http.contentType
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import io.ktor.http.isSuccess
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import tj.app.quran_todo.ui.platform.KeyValueStore

/** Where `banners.json` lives (next to `calendar.json`). After the repo is renamed, change it here and keep a copy at the old address. */
const val BANNERS_FILE_URL = "https://azizconi.github.io/quran_todo_kmp/banners.json"

private val bannerJson = Json { ignoreUnknownKeys = true; isLenient = true; coerceInputValues = true }

/**
 * Keeps the last good `banners.json` (in [store]) and fetches a new one once a day, like `CalendarRepository`. The request is a
 * plain GET without parameters or headers of the person: who sees which banner is decided on the phone ([BannerRules]). No file
 * (never fetched, or never a good one) means no banners; nothing is bundled.
 */
class BannerRepository(
    private val client: HttpClient,
    private val store: KeyValueStore,
    private val nowMillis: () -> Long,
    private val images: BannerImageStore = MemoryBannerImageStore(),
    private val url: String = BANNERS_FILE_URL,
) {
    private val _file = MutableStateFlow(store.getString(KEY_FILE, null)?.let(::decode))

    /** The last good file, or null; a new one arrives here after [refresh]. */
    val files: StateFlow<BannerFile?> = _file.asStateFlow()

    private val _images = MutableStateFlow(readyImages(_file.value))

    /** Photo url → its file on this device: only the photos already downloaded ([BannerRules.pick] skips the others). */
    val imagesReady: StateFlow<Map<String, String>> = _images.asStateFlow()

    private fun readyImages(file: BannerFile?): Map<String, String> =
        file?.let(BannerRules::imageUrls).orEmpty().mapNotNull { url -> images.pathOf(BannerImageNames.of(url))?.let { url to it } }.toMap()

    /**
     * Downloads the photos of the current file that are not on the device yet (a plain GET each, an image of at most
     * [BannerRules.MAX_IMAGE_BYTES]), and deletes the photos of banners that left the file. Never throws.
     */
    suspend fun ensureImages() {
        val file = _file.value ?: return
        val urls = BannerRules.imageUrls(file)
        for (imageUrl in urls) {
            val name = BannerImageNames.of(imageUrl)
            if (images.pathOf(name) != null) continue
            try {
                val response = client.get(imageUrl)
                if (!response.status.isSuccess()) continue
                if (response.contentType()?.contentType?.equals("image", ignoreCase = true) == false) continue
                val bytes = response.body<ByteArray>()
                if (bytes.isEmpty() || bytes.size > BannerRules.MAX_IMAGE_BYTES) continue
                images.save(name, bytes)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
            }
        }
        runCatching { images.retainOnly(urls.map(BannerImageNames::of).toSet()) }
        _images.value = readyImages(file)
    }

    fun file(): BannerFile? = _file.value

    fun isDue(): Boolean {
        val last = store.getLong(KEY_FETCHED_AT, 0L)
        val now = nowMillis()
        return last <= 0L || last > now || now - last >= DAY_MS
    }

    /** Fetches the file when it is due. Never throws; false when nothing new was stored. */
    suspend fun refreshIfDue(): Boolean = if (isDue()) refresh() else false

    suspend fun refresh(): Boolean {
        return try {
            val response = client.get(url)
            if (!response.status.isSuccess()) return false
            val text = response.bodyAsText()
            val file = decode(text) ?: return false
            store.putString(KEY_FILE, text)
            store.putLong(KEY_FETCHED_AT, nowMillis())
            _file.value = file
            true
        } catch (e: CancellationException) {
            throw e
        } catch (_: Throwable) {
            false
        }
    }

    companion object {
        const val KEY_FILE = "banners_file"
        const val KEY_FETCHED_AT = "banners_fetched_at"
        private const val DAY_MS = 86_400_000L

        /** A file of a version this app reads, or null (broken JSON, another version). A kill switch is a good file too. */
        fun decode(text: String): BannerFile? =
            runCatching { bannerJson.decodeFromString<BannerFile>(text) }.getOrNull()
                ?.takeIf { it.version == BannerRules.SUPPORTED_VERSION }
    }
}

/** [BannerMemory] kept on the device: what was closed, how many days each banner was shown, which one was on screen last. */
class BannerState(private val store: KeyValueStore) {
    @Serializable
    private data class Saved(
        val dismissed: List<String> = emptyList(),
        val shownDays: Map<String, Int> = emptyMap(),
        val lastShownId: String? = null,
        val lastShownDay: Int? = null,
        val firstDay: Int? = null,
    )

    private var cache: Saved? = null
    private val _memory = MutableStateFlow(toMemory(saved()))

    /** [memory] as a flow: a dismissal or a new day on screen arrives here. */
    val memories: StateFlow<BannerMemory> = _memory.asStateFlow()

    fun memory(): BannerMemory = _memory.value

    /** Call when [id] is on screen on [epochDay]; a day is counted once. True when this is a new day of it. */
    fun markShown(id: String, epochDay: Int): Boolean {
        val s = saved()
        if (s.lastShownId == id && s.lastShownDay == epochDay) return false
        val days = (s.shownDays[id] ?: 0) + 1
        save(s.copy(shownDays = s.shownDays + (id to days), lastShownId = id, lastShownDay = epochDay))
        return true
    }

    /**
     * The first day the banners ran on this device, written on the first call: the "install day" of `minDaysSinceInstall`.
     * Someone who updates from a version without banners also waits these days first.
     */
    fun firstDay(today: Int): Int = saved().firstDay ?: today.also { save(saved().copy(firstDay = it)) }

    /** Closed with the cross, or its button was tapped: it never comes back. */
    fun dismiss(id: String) {
        val s = saved()
        if (id in s.dismissed) return
        save(s.copy(dismissed = s.dismissed + id))
    }

    private fun saved(): Saved = cache ?: (
        store.getString(KEY, null)?.let { runCatching { bannerJson.decodeFromString<Saved>(it) }.getOrNull() } ?: Saved()
        ).also { cache = it }

    private fun toMemory(s: Saved) = BannerMemory(s.dismissed.toSet(), s.shownDays, s.lastShownId, s.lastShownDay)

    private fun save(value: Saved) {
        cache = value
        _memory.value = toMemory(value)
        store.putString(KEY, bannerJson.encodeToString(Saved.serializer(), value))
    }

    companion object {
        const val KEY = "banners_state_v1"
    }
}
