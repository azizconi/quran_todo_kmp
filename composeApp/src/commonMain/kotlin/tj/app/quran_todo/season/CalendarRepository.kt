package tj.app.quran_todo.season

import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import io.ktor.http.isSuccess
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.Json
import tj.app.quran_todo.ui.platform.KeyValueStore

/** The ISO region code of the device settings (like "TJ"), or null. Nothing else about the device is read. */
fun interface RegionProvider {
    fun region(): String?
}

/** The one place that knows where the calendar file lives. After the repo is renamed, change it here (and keep a copy at the old address). */
const val CALENDAR_FILE_URL = "https://azizconi.github.io/quran_todo_kmp/calendar.json"

/**
 * Keeps the last good calendar file (in [store]) and fetches a new one when it is due: a week after the last fetch, a day in
 * Shaaban, Ramadan and Dhul Hijjah. The request is a plain GET without parameters or headers of the person; the region code
 * only picks the group inside the downloaded file, on the phone.
 */
class CalendarRepository(
    private val client: HttpClient,
    private val store: KeyValueStore,
    private val region: RegionProvider,
    private val nowMillis: () -> Long,
    /** The effective Hijri month of today (1..12), to know whether the file is checked daily. */
    private val currentHijriMonth: () -> Int,
    private val url: String = CALENDAR_FILE_URL,
) {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    private var cachedFile: CalendarFile? = null
    private var cachedLoaded = false

    /** The month starts for this device, or null (no file, a stale or broken file, or a region the file does not know). */
    fun overrides(): CalendarOverrides? {
        val file = loadCached() ?: return null
        if (!CalendarFileRules.isUsable(file, nowMillis())) return null
        return CalendarFileRules.overridesFor(file, region.region())
    }

    private fun loadCached(): CalendarFile? {
        if (!cachedLoaded) {
            cachedLoaded = true
            cachedFile = store.getString(KEY_FILE, null)?.let { runCatching { json.decodeFromString<CalendarFile>(it) }.getOrNull() }
        }
        return cachedFile
    }

    /** True when the last fetch is older than its interval (or there was none). */
    fun isDue(): Boolean {
        val last = store.getLong(KEY_FETCHED_AT, 0L)
        val now = nowMillis()
        if (last <= 0L || last > now) return true
        val month = currentHijriMonth()
        val interval = if (month in DAILY_MONTHS) DAY_MS else WEEK_MS
        return now - last >= interval
    }

    /** Fetches the file when it is due. Never throws; false when nothing new was stored. */
    suspend fun refreshIfDue(): Boolean = if (isDue()) refresh() else false

    suspend fun refresh(): Boolean {
        return try {
            val response = client.get(url)
            if (!response.status.isSuccess()) return false
            val text = response.bodyAsText()
            val file = json.decodeFromString<CalendarFile>(text)
            if (!CalendarFileRules.isUsable(file, nowMillis())) return false
            store.putString(KEY_FILE, text)
            store.putLong(KEY_FETCHED_AT, nowMillis())
            cachedFile = file
            cachedLoaded = true
            true
        } catch (e: CancellationException) {
            throw e
        } catch (_: Throwable) {
            false
        }
    }

    companion object {
        const val KEY_FILE = "season_calendar_file"
        const val KEY_FETCHED_AT = "season_calendar_fetched_at"
        private const val DAY_MS = 86_400_000L
        private const val WEEK_MS = 7 * DAY_MS

        /** Shaaban, Ramadan, Dhul Hijjah. */
        private val DAILY_MONTHS = setOf(8, 9, 12)
    }
}
