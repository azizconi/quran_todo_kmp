package tj.app.quran_todo.common.analytics

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import tj.app.quran_todo.ui.platform.MemoryKeyValueStore

class UsageLedgerTest {
    private var day = 20_000
    private val store = MemoryKeyValueStore()
    private fun ledger() = UsageLedger(store, today = { day })

    @Test
    fun emptyLedgerHasNothing() {
        val totals = ledger().totals(28)
        assertEquals(UsageTotals(), totals)
        assertTrue(totals.isEmpty)
    }

    @Test
    fun addsPerKindAndCountsActiveDays() {
        val ledger = ledger()
        ledger.add(UsageKind.READING, 10)
        ledger.add(UsageKind.READING, 5)
        ledger.add(UsageKind.LISTENING, 90)
        day++
        ledger.add(UsageKind.MEANING, 1)
        ledger.add(UsageKind.MEMORISING, 3)

        val totals = ledger.totals(28)
        assertEquals(15, totals.reading)
        assertEquals(90, totals.listeningSeconds)
        assertEquals(1, totals.meaning)
        assertEquals(3, totals.memorising)
        assertEquals(2, totals.activeDays)
        assertEquals(15, totals[UsageKind.READING])
    }

    @Test
    fun zeroAndNegativeAmountsAreIgnored() {
        val ledger = ledger()
        ledger.add(UsageKind.READING, 0)
        ledger.add(UsageKind.READING, -4)
        assertTrue(ledger.totals(28).isEmpty)
        assertFalse(store.contains(UsageLedger.KEY))
    }

    @Test
    fun windowsAreInclusiveOfTodayAndCountBackwards() {
        val ledger = ledger()
        // Seven days ago (day - 7) is outside a 7-day window, six days ago (day - 6) is inside.
        val start = day
        day = start - 7
        ledger.add(UsageKind.READING, 100)
        day = start - 6
        ledger.add(UsageKind.READING, 10)
        day = start
        ledger.add(UsageKind.READING, 1)

        assertEquals(11, ledger.totals(7).reading)
        assertEquals(111, ledger.totals(8).reading)
        assertEquals(111, ledger.totals(28).reading)
    }

    @Test
    fun daysOlderThan28AreDroppedOnTheNextWrite() {
        val ledger = ledger()
        val start = day
        day = start - 28
        ledger.add(UsageKind.READING, 7)
        day = start - 27
        ledger.add(UsageKind.READING, 3)
        day = start
        ledger.add(UsageKind.LISTENING, 1)

        // The row 28 days ago is outside the kept 28 days; 27 days ago is the oldest one kept.
        val totals = ledger.totals(60)
        assertEquals(3, totals.reading)
        assertEquals(2, totals.activeDays)
        assertFalse(UsageLedger.encode(UsageLedger.parse(store.getString(UsageLedger.KEY, null))).contains("${start - 28},"))
    }

    @Test
    fun survivesARestart() {
        val first = ledger()
        first.add(UsageKind.LISTENING, 120)
        first.add(UsageKind.MEMORISING, 4)

        val second = ledger()
        assertEquals(120, second.totals(28).listeningSeconds)
        assertEquals(4, second.totals(28).memorising)
    }

    @Test
    fun storesOnlyNumbers() {
        val ledger = ledger()
        ledger.add(UsageKind.READING, 2)
        val stored = store.getString(UsageLedger.KEY, null).orEmpty()
        assertEquals("$day,2,0,0,0", stored)
        assertTrue(stored.all { it.isDigit() || it == ',' || it == ';' })
    }

    @Test
    fun brokenStoredTextReadsAsEmptyAndKeepsGoodRows() {
        store.putString(UsageLedger.KEY, "garbage;20000,1,2,3;19998,x,0,0,0;19997,-5,0,0,0;19999,4,0,0,0")
        val totals = ledger().totals(28)
        assertEquals(4, totals.reading)
        assertEquals(1, totals.activeDays)
        store.putString(UsageLedger.KEY, ";;;")
        assertTrue(ledger().totals(28).isEmpty)
    }

    @Test
    fun aClockSetFarIntoTheFutureDoesNotKeepOldRowsForever() {
        val ledger = ledger()
        day = 20_000
        ledger.add(UsageKind.READING, 1)
        day = 20_000 + 100
        ledger.add(UsageKind.READING, 1)
        assertEquals(1, ledger.totals(28).reading)
    }

    @Test
    fun clearForgetsEverything() {
        val ledger = ledger()
        ledger.add(UsageKind.READING, 5)
        ledger.clear()
        assertTrue(ledger.totals(28).isEmpty)
        assertFalse(store.contains(UsageLedger.KEY))
    }

    @Test
    fun listeningMeterCreditsWholeSecondsOnlyWhilePlaying() {
        var now = 0L
        val ledger = ledger()
        val meter = ListeningMeter(ledger, nowMs = { now })

        meter.tick()
        assertEquals(0, ledger.totals(1).listeningSeconds)

        meter.setPlaying(true)
        now = 10_400
        meter.tick()
        assertEquals(10, ledger.totals(1).listeningSeconds)
        // The 400 ms left over are not lost.
        now = 11_000
        meter.setPlaying(false)
        assertEquals(11, ledger.totals(1).listeningSeconds)
        now = 60_000
        meter.tick()
        assertEquals(11, ledger.totals(1).listeningSeconds)
    }

    @Test
    fun listeningMeterCapsOneCredit() {
        var now = 0L
        val ledger = ledger()
        val meter = ListeningMeter(ledger, nowMs = { now })
        meter.setPlaying(true)
        now = 6 * 3_600_000L
        meter.tick()
        assertEquals(600, ledger.totals(1).listeningSeconds)
    }
}
