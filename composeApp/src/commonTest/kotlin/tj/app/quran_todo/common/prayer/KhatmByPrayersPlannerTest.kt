package tj.app.quran_todo.common.prayer

import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class KhatmByPrayersPlannerTest {
    private val start = LocalDate(2026, 2, 18)

    private fun end(days: Int) = LocalDate.fromEpochDays(start.toEpochDays() + days - 1)

    private fun assertCovers(slots: List<KhatmSlot>, from: Int, to: Int) {
        var expected = from
        for (s in slots) {
            assertEquals(expected, s.startPage, "gap or overlap before $s")
            assertTrue(s.endPage >= s.startPage)
            expected = s.endPage + 1
        }
        assertEquals(to + 1, expected)
    }

    @Test
    fun thirtyDaysCover604PagesExactlyOnce() {
        val slots = KhatmByPrayersPlanner.plan(start, end(30))
        assertEquals(150, slots.size)
        assertCovers(slots, 1, 604)
        // 604 / 150 = 4 remainder 4: the first four slots hold 5 pages, the rest 4.
        assertEquals(listOf(5, 5, 5, 5, 4, 4), slots.take(6).map { it.pageCount })
        assertEquals(604, slots.last().endPage)
    }

    @Test
    fun twentyNineDaysCover604PagesExactlyOnce() {
        val slots = KhatmByPrayersPlanner.plan(start, end(29))
        assertEquals(145, slots.size)
        assertCovers(slots, 1, 604)
        // 604 / 145 = 4 remainder 24.
        assertEquals(24, slots.count { it.pageCount == 5 })
        assertTrue(slots.take(24).all { it.pageCount == 5 })
        assertTrue(slots.drop(24).all { it.pageCount == 4 })
    }

    @Test
    fun remainderGoesToEarlierSlots() {
        val three = KhatmByPrayersPlanner.plan(
            start, start, totalPages = 10,
            prayers = listOf(PrayerName.FAJR, PrayerName.DHUHR, PrayerName.ASR),
        )
        assertEquals(listOf(4, 3, 3), three.map { it.pageCount })
        val fourteen = KhatmByPrayersPlanner.plan(start, start, totalPages = 14)
        assertEquals(listOf(3, 3, 3, 3, 2), fourteen.map { it.pageCount })
    }

    @Test
    fun chosenPrayersOnlyAndInDayOrder() {
        val slots = KhatmByPrayersPlanner.plan(start, end(2), prayers = setOf(PrayerName.ISHA, PrayerName.FAJR))
        assertEquals(listOf(PrayerName.FAJR, PrayerName.ISHA, PrayerName.FAJR, PrayerName.ISHA), slots.map { it.prayer })
        assertCovers(slots, 1, 604)
    }

    @Test
    fun midDayStartSkipsEarlierPrayers() {
        val slots = KhatmByPrayersPlanner.plan(start, end(30), firstPrayerOnStartDate = PrayerName.ASR)
        assertEquals(PrayerName.ASR, slots.first().prayer)
        assertEquals(start, slots.first().date)
        assertEquals(150 - 2, slots.size)
        assertCovers(slots, 1, 604)
    }

    @Test
    fun alreadyReadPagesAreNotPlannedAgain() {
        val slots = KhatmByPrayersPlanner.plan(start, end(10), pagesRead = 100)
        assertEquals(101, slots.first().startPage)
        assertCovers(slots, 101, 604)
    }

    @Test
    fun nothingLeftOrNoSlotsGivesEmptyPlan() {
        assertTrue(KhatmByPrayersPlanner.plan(start, end(5), pagesRead = 604).isEmpty())
        assertTrue(KhatmByPrayersPlanner.plan(end(5), start).isEmpty())
    }

    @Test
    fun fewPagesLeftLeaveNoEmptySlots() {
        val slots = KhatmByPrayersPlanner.plan(start, end(30), pagesRead = 601)
        assertEquals(3, slots.size)
        assertTrue(slots.all { it.pageCount == 1 })
        assertCovers(slots, 602, 604)
    }

    @Test
    fun progressBehindAheadAndOnTrack() {
        val slots = KhatmByPrayersPlanner.plan(start, end(30))
        // Day 1 Dhuhr has passed: Fajr and Dhuhr are due, pages 1..10.
        val onTrack = KhatmByPrayersPlanner.progress(slots, 0, start, PrayerName.DHUHR, pagesRead = 10)
        assertEquals(10, onTrack.expectedPagesRead)
        assertEquals(0, onTrack.pagesBehind)
        assertEquals(PrayerName.ASR, onTrack.nextSlot?.prayer)
        assertEquals(3, KhatmByPrayersPlanner.progress(slots, 0, start, PrayerName.DHUHR, pagesRead = 7).pagesBehind)
        assertEquals(-4, KhatmByPrayersPlanner.progress(slots, 0, start, PrayerName.DHUHR, pagesRead = 14).pagesBehind)
    }

    @Test
    fun progressBeforeFirstPrayerAndAfterPlanEnd() {
        val slots = KhatmByPrayersPlanner.plan(start, end(3), pagesRead = 50)
        val before = KhatmByPrayersPlanner.progress(slots, 50, start, null, pagesRead = 50)
        assertEquals(50, before.expectedPagesRead)
        assertEquals(slots.first(), before.nextSlot)
        val after = KhatmByPrayersPlanner.progress(slots, 50, end(4), null, pagesRead = 600)
        assertNull(after.nextSlot)
        assertEquals(604, after.expectedPagesRead)
        assertEquals(4, after.pagesBehind)
    }
}
