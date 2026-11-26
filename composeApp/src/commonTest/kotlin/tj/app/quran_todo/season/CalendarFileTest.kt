package tj.app.quran_todo.season

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.Instant
import tj.app.quran_todo.ui.platform.MemoryKeyValueStore
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CalendarFileTest {
    private val now = Instant.parse("2026-12-01T00:00:00Z").toEpochMilliseconds()

    private fun fileJson(
        generatedAt: String = "2026-11-30T03:00:00Z",
        sa: String = "\"1448-08\":\"2027-01-10\",\"1448-09\":\"2027-02-09\",\"1448-10\":\"2027-03-10\"",
        version: Int = 1,
    ) = "{\"version\":$version,\"generatedAt\":\"$generatedAt\",\"groups\":{\"SA\":{$sa}},\"countries\":{\"SA\":\"SA\",\"AE\":\"SA\"}}"

    private fun repo(
        store: MemoryKeyValueStore = MemoryKeyValueStore(),
        region: String? = "SA",
        engine: MockEngine = MockEngine { respond("{}", HttpStatusCode.NotFound) },
        month: Int = 3,
    ) = CalendarRepository(HttpClient(engine), store, { region }, { now }, { month })

    private fun storeWith(text: String) = MemoryKeyValueStore().apply { putString(CalendarRepository.KEY_FILE, text) }

    @Test
    fun goodFileGivesTheMonthStartsOfTheRegion() {
        val store = storeWith(fileJson())
        val overrides = assertNotNull(repo(store).overrides())
        assertEquals(day(2027, 2, 9), overrides.monthStarts[CalendarOverrides.keyOf(1448, 9)])
        assertNull(repo(store, region = "TJ").overrides())
        assertNull(repo(store, region = null).overrides())
        assertNotNull(repo(store, region = "ae").overrides())
    }

    @Test
    fun staleFileIsIgnored() {
        assertNull(repo(storeWith(fileJson(generatedAt = "2026-09-01T00:00:00Z"))).overrides())
        // A file a day short of 60 days old is still fine.
        assertNotNull(repo(storeWith(fileJson(generatedAt = "2026-10-03T00:00:00Z"))).overrides())
    }

    @Test
    fun brokenFilesAreIgnored() {
        val bad = listOf(
            "not json",
            fileJson(version = 2),
            fileJson(generatedAt = "yesterday"),
            fileJson(sa = "\"1448-08\":\"2027-01-09\",\"1448-09\":\"2027-02-20\""), // a 42-day month
            fileJson(sa = "\"1448-09\":\"2027-13-40\""),
            fileJson(sa = "\"1448-14\":\"2027-02-09\""),
            fileJson(sa = ""),
            "{\"version\":1,\"generatedAt\":\"2026-11-30T00:00:00Z\",\"groups\":{},\"countries\":{}}",
        )
        for (text in bad) assertNull(repo(storeWith(text)).overrides(), text)
        assertFalse(CalendarFileRules.isUsable(CalendarFile(), now))
    }

    @Test
    fun refreshStoresAGoodFileAndKeepsTheOldOneOnFailure() = runTest {
        val store = MemoryKeyValueStore()
        val good = repo(store, engine = MockEngine { respond(fileJson(), HttpStatusCode.OK) })
        assertTrue(good.refresh())
        assertNotNull(good.overrides())
        assertEquals(now, store.getLong(CalendarRepository.KEY_FETCHED_AT, 0))

        assertFalse(repo(store, engine = MockEngine { respond("oops", HttpStatusCode.InternalServerError) }).refresh())
        assertFalse(repo(store, engine = MockEngine { respond("<html>", HttpStatusCode.OK) }).refresh())
        val stale = fileJson(generatedAt = "2026-01-01T00:00:00Z")
        assertFalse(repo(store, engine = MockEngine { respond(stale, HttpStatusCode.OK) }).refresh())
        assertNotNull(repo(store).overrides(), "the last good file stays")
    }

    @Test
    fun refreshIsWeeklyAndDailyInShaabanRamadanAndDhulHijjah() {
        val store = MemoryKeyValueStore()
        assertTrue(repo(store).isDue(), "never fetched")
        store.putLong(CalendarRepository.KEY_FETCHED_AT, now - 2 * 86_400_000L)
        assertFalse(repo(store, month = 3).isDue())
        assertTrue(repo(store, month = 9).isDue())
        assertTrue(repo(store, month = 8).isDue())
        assertTrue(repo(store, month = 12).isDue())
        store.putLong(CalendarRepository.KEY_FETCHED_AT, now - 8 * 86_400_000L)
        assertTrue(repo(store, month = 3).isDue())
        store.putLong(CalendarRepository.KEY_FETCHED_AT, now + 86_400_000L)
        assertTrue(repo(store).isDue(), "a fetch time in the future is a clock change")
    }
}
