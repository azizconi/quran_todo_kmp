package tj.app.quran_todo.common.analytics

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import tj.app.quran_todo.ui.platform.MemoryKeyValueStore

class UsageSummaryTest {
    private var day = 20_000
    private var consent = true
    private val store = MemoryKeyValueStore()
    private val sent = mutableListOf<Pair<String, String?>>()
    private var contextCalls = 0
    private val ledger = UsageLedger(store, today = { day })
    private val summary = UsageSummary(
        ledger = ledger,
        store = store,
        consent = { consent },
        today = { day },
        send = { name, value -> sent += name to value },
    )

    private val context = UsageContext(
        goals = AnalyticsValues.GOALS_READ_MEANING,
        firstTab = AnalyticsValues.SOURCE_TODAY,
        todayVisible = true,
        translationTextSizeSp = 18,
        translationOrigin = AnalyticsValues.ORIGIN_CHOSEN,
    )

    private fun run(): Boolean = summary.runIfDue {
        contextCalls++
        context
    }

    private fun sentMap() = sent.toMap()

    @Test
    fun withoutConsentNothingIsSentComputedOrRemembered() {
        consent = false
        ledger.add(UsageKind.READING, 100)

        assertFalse(run())
        assertTrue(sent.isEmpty())
        assertEquals(0, contextCalls)
        assertFalse(store.contains(UsageSummary.KEY_LAST_DAY))
    }

    @Test
    fun agreeingLaterMakesItDueAtOnce() {
        consent = false
        assertFalse(run())
        consent = true
        assertTrue(run())
        assertTrue(sent.isNotEmpty())
    }

    @Test
    fun sendsEveryPropertyOnceWithClosedValues() {
        ledger.add(UsageKind.MEMORISING, 10)
        ledger.add(UsageKind.LISTENING, 600)
        assertTrue(run())

        val values = sentMap()
        assertEquals(
            setOf(
                "primary_use", "goals", "first_tab", "today_visible", "text_size", "translation_origin", "audio_user",
                "reading_7d", "listening_7d", "meaning_7d", "memorising_7d", "active_days_28d",
            ),
            values.keys,
        )
        assertEquals(sent.size, values.size)
        assertEquals("memorising", values["primary_use"])
        assertEquals("read_meaning", values["goals"])
        assertEquals("today", values["first_tab"])
        assertEquals("yes", values["today_visible"])
        assertEquals("default", values["text_size"])
        assertEquals("chosen", values["translation_origin"])
        assertEquals("yes", values["audio_user"])
        assertEquals("0", values["reading_7d"])
        assertEquals("10-29", values["listening_7d"])
        assertEquals("0", values["meaning_7d"])
        assertEquals("10-49", values["memorising_7d"])
        assertEquals("1-3", values["active_days_28d"])
        // Every name is a registered user property, so the catalog test and the GA4 list stay true.
        assertTrue(values.keys.all { it in AnalyticsUserProps.all })
        // Nothing but short closed words and buckets.
        assertTrue(values.values.all { it != null && it.length <= MaxUserPropertyValueLength })
    }

    @Test
    fun noAudioMeansNoAudioUser() {
        ledger.add(UsageKind.READING, 50)
        assertTrue(run())
        assertEquals("no", sentMap()["audio_user"])
        assertEquals("reading", sentMap()["primary_use"])
    }

    @Test
    fun unknownTranslationOriginIsSentAsNull() {
        val unknown = UsageSummary(ledger, store, { true }, { day }) { name, value -> sent += name to value }
        assertTrue(unknown.runIfDue { context.copy(translationOrigin = null) })
        assertEquals(null, sentMap()["translation_origin"])
    }

    @Test
    fun onceInSevenDays() {
        assertTrue(run())
        sent.clear()

        // The next 6 days: nothing. The 7th day after: due again.
        for (offset in 1..6) {
            day = 20_000 + offset
            assertFalse(run(), "day +$offset")
        }
        assertTrue(sent.isEmpty())
        day = 20_000 + 7
        assertTrue(run())
        assertFalse(sent.isEmpty())
    }

    @Test
    fun theSameDayTwiceIsOneSummary() {
        assertTrue(run())
        val first = sent.size
        assertFalse(run())
        assertEquals(first, sent.size)
    }

    @Test
    fun aClockSetBackDoesNotBlockTheSummaryForMonths() {
        assertTrue(run())
        sent.clear()
        day = 20_000 - 100
        assertTrue(run())
    }

    @Test
    fun theWeekIsCountedFromTheLedgerNotTheMonth() {
        day = 20_000 - 10
        ledger.add(UsageKind.READING, 500)
        day = 20_000
        ledger.add(UsageKind.READING, 5)
        assertTrue(run())
        assertEquals("1-9", sentMap()["reading_7d"])
        assertEquals("1-3", sentMap()["active_days_28d"])
    }

    @Test
    fun bucketsHaveTheirBoundaries() {
        assertEquals(listOf("0", "1-9", "1-9", "10-49", "10-49", "50-199", "50-199", "200+"), listOf(0L, 1, 9, 10, 49, 50, 199, 200).map(AnalyticsBuckets::count7d))
        assertEquals(listOf("0", "0", "1-9", "1-9", "10-29", "10-29", "30-119", "30-119", "120+"), listOf(0L, 59, 60, 599, 600, 1799, 1800, 7199, 7200).map(AnalyticsBuckets::minutes7d))
        assertEquals(listOf("0", "1-3", "1-3", "4-9", "4-9", "10-19", "10-19", "20+"), listOf(0, 1, 3, 4, 9, 10, 19, 20).map(AnalyticsBuckets::activeDays))
        assertEquals(listOf("small", "small", "default", "default", "large", "large", "xlarge"), listOf(13, 16, 17, 20, 21, 28, 29).map(AnalyticsBuckets::textSize))
    }
}
