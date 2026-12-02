package tj.app.quran_todo.season

import kotlinx.datetime.LocalDate
import tj.app.quran_todo.khatm.HijriConverter
import tj.app.quran_todo.khatm.HijriDate
import tj.app.quran_todo.khatm.RamadanCalendar
import tj.app.quran_todo.khatm.RamadanStatus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * A tabular calendar for the tests: months of 30 and 29 days from 1 Muharram 1448, anchored so that 1 Ramadan 1448 is 2027-02-08
 * (the date Umm al-Qura gives). Month 9 has 30 days, so 1 Shawwal 1448 is 2027-03-10.
 */
internal class FakeHijri : HijriConverter {
    private val ramadan1448 = LocalDate(2027, 2, 8).toEpochDays()
    private val muharram1448 = ramadan1448 - (30 + 29 + 30 + 29 + 30 + 29 + 30 + 29)

    override fun toHijri(epochDay: Int): HijriDate {
        var year = 1448
        var start = muharram1448
        while (epochDay < start) { year--; start -= YEAR_LENGTH }
        while (epochDay >= start + YEAR_LENGTH) { start += YEAR_LENGTH; year++ }
        var month = 1
        while (epochDay >= start + monthLength(month)) { start += monthLength(month); month++ }
        return HijriDate(year, month, epochDay - start + 1)
    }

    private fun monthLength(month: Int) = if (month % 2 == 1) 30 else 29

    private companion object {
        const val YEAR_LENGTH = 354
    }
}

internal fun day(y: Int, m: Int, d: Int): Int = LocalDate(y, m, d).toEpochDays()

class IslamicCalendarTest {
    private val base = FakeHijri()
    private val calendar = IslamicCalendar(base)
    private val ramadan1448 = day(2027, 2, 8)

    @Test
    fun ramadan1448StartsOn8February2027() {
        assertEquals(HijriDate(1448, 9, 1), calendar.hijriDate(ramadan1448))
        assertEquals(listOf<Season>(Season.Ramadan(1)), calendar.seasonsOn(ramadan1448).filterNot { it is Season.Friday })
        assertEquals(Season.Shaaban(daysToRamadan = 1), calendar.seasonsOn(ramadan1448 - 1).first())
        assertEquals(Season.Shaaban(daysToRamadan = 10), calendar.seasonsOn(ramadan1448 - 10).first())
    }

    @Test
    fun lastTenNightsFromThe21st() {
        assertTrue(calendar.seasonsOn(ramadan1448 + 19).none { it is Season.LastTenNights })
        assertEquals(Season.LastTenNights(21), calendar.seasonsOn(ramadan1448 + 20).first { it is Season.LastTenNights })
        assertEquals(Season.LastTenNights(30), calendar.seasonsOn(ramadan1448 + 29).first { it is Season.LastTenNights })
        assertIs<Season.LastTenNights>(calendar.primarySeason(ramadan1448 + 25))
        assertIs<Season.Ramadan>(calendar.primarySeason(ramadan1448 + 5))
    }

    @Test
    fun eidAlFitrIsTheFirstOfShawwal() {
        val eid = ramadan1448 + 30
        assertEquals(HijriDate(1448, 10, 1), calendar.hijriDate(eid))
        assertEquals(Season.EidFitr, calendar.primarySeason(eid))
        assertTrue(calendar.seasonsOn(eid).any { it == Season.Shawwal(1) })
        assertIs<Season.Shawwal>(calendar.primarySeason(eid + 5))
    }

    @Test
    fun tenthOfDhulHijjahIsTheFeastAndTheNinthIsArafah() {
        val tenth = (ramadan1448..ramadan1448 + 400).first { calendar.hijriDate(it).let { h -> h.month == 12 && h.day == 10 } }
        assertEquals(Season.EidAdha, calendar.primarySeason(tenth))
        assertEquals(Season.DhulHijjahTen(10), calendar.seasonsOn(tenth).first { it is Season.DhulHijjahTen })
        assertEquals(Season.Arafah, calendar.primarySeason(tenth - 1))
        assertEquals(Season.DhulHijjahTen(1), calendar.seasonsOn(tenth - 9).first { it is Season.DhulHijjahTen })
        assertTrue(calendar.seasonsOn(tenth + 1).none { it is Season.DhulHijjahTen })
    }

    @Test
    fun muharramFirstIsTheNewYearAndTenthIsAshura() {
        val newYear = (ramadan1448..ramadan1448 + 400).first { calendar.hijriDate(it) == HijriDate(1449, 1, 1) }
        assertEquals(Season.HijriNewYear(1), calendar.primarySeason(newYear))
        assertEquals(Season.HijriNewYear(4), calendar.primarySeason(newYear + 3))
        assertEquals(Season.Ashura, calendar.primarySeason(newYear + 9))
        assertNull(calendar.primarySeason(newYear + 10))
    }

    @Test
    fun fridayAndNightAreSeparateFlags() {
        val friday = day(2027, 2, 12)
        assertTrue(calendar.isFriday(friday))
        assertTrue(calendar.seasonsOn(friday).contains(Season.Friday))
        assertFalse(calendar.seasonsOn(friday + 1).contains(Season.Friday))
        assertFalse(calendar.seasonsOn(friday).contains(Season.Night))
        assertTrue(calendar.seasonsOn(friday, LocalTime(19, 0)).contains(Season.Night))
        assertFalse(calendar.seasonsOn(friday, LocalTime(12, 0)).contains(Season.Night))
        // Friday is never the primary season.
        assertEquals(Season.Ramadan(5), calendar.primarySeason(friday))
    }

    @Test
    fun userOffsetShiftsTheDateFromMinusTwoToPlusTwo() {
        for (offset in -2..2) {
            val shifted = IslamicCalendar(base, userOffsetDays = { offset })
            // +1 means the Hijri date is a day ahead, so Ramadan begins a day earlier on the civil calendar.
            assertEquals(HijriDate(1448, 9, 1), shifted.hijriDate(ramadan1448 - offset), "offset $offset")
            assertEquals(Season.Ramadan(1), shifted.seasonsOn(ramadan1448 - offset).first { it is Season.Ramadan }, "offset $offset")
        }
        // An absurd value is clamped.
        assertEquals(HijriDate(1448, 9, 1), IslamicCalendar(base, userOffsetDays = { 9 }).hijriDate(ramadan1448 - 2))
    }

    @Test
    fun overrideFileMovesTheMonthStarts() {
        // The country starts Ramadan a day later than Umm al-Qura.
        val file = CalendarOverrides(
            mapOf(CalendarOverrides.keyOf(1448, 8) to ramadan1448 - 29, CalendarOverrides.keyOf(1448, 9) to ramadan1448 + 1),
        )
        val later = IslamicCalendar(base, overrides = { file })
        assertEquals(HijriDate(1448, 8, 30), later.hijriDate(ramadan1448))
        assertEquals(HijriDate(1448, 9, 1), later.hijriDate(ramadan1448 + 1))
        assertIs<Season.Shaaban>(later.seasonsOn(ramadan1448).first())
        // Outside the file the plain calendar is used, and the user offset adds on top.
        assertEquals(base.toHijri(ramadan1448 + 100), later.hijriDate(ramadan1448 + 100))
        val plusOne = IslamicCalendar(base, overrides = { file }, userOffsetDays = { 1 })
        assertEquals(HijriDate(1448, 9, 1), plusOne.hijriDate(ramadan1448))
    }

    @Test
    fun ramadanOfferWindowBounds() {
        val eid = ramadan1448 + 30
        assertFalse(calendar.isRamadanOfferWindow(ramadan1448 - 8))
        assertTrue(calendar.isRamadanOfferWindow(ramadan1448 - 7))
        assertTrue(calendar.isRamadanOfferWindow(ramadan1448))
        assertTrue(calendar.isRamadanOfferWindow(eid - 1))
        assertTrue(calendar.isRamadanOfferWindow(eid))
        assertTrue(calendar.isRamadanOfferWindow(eid + 3))
        assertFalse(calendar.isRamadanOfferWindow(eid + 4))
    }

    @Test
    fun nextStartFindsTheComingSeason() {
        assertEquals(ramadan1448, calendar.nextStart(Season.Ramadan(1), ramadan1448 - 40))
        assertEquals(ramadan1448, calendar.nextStart(Season.Ramadan(7), ramadan1448))
        assertEquals(ramadan1448 + 30, calendar.nextStart(Season.EidFitr, ramadan1448 + 1))
        assertEquals(ramadan1448 + 20, calendar.nextStart(Season.LastTenNights(21), ramadan1448))
        val friday = day(2027, 2, 12)
        assertEquals(friday, calendar.nextStart(Season.Friday, day(2027, 2, 9)))
        assertNull(calendar.nextStart(Season.Night, ramadan1448))
    }

    @Test
    fun ramadanCalendarDelegatesAndKeepsItsApi() {
        val active = RamadanCalendar.status(ramadan1448 + 4, base)
        assertIs<RamadanStatus.Active>(active)
        assertEquals(5, active.dayOfMonth)
        assertEquals(ramadan1448, active.firstEpochDay)
        assertEquals(ramadan1448 + 29, active.lastEpochDay)
        val upcoming = RamadanCalendar.status(ramadan1448 - 3, base)
        assertIs<RamadanStatus.Upcoming>(upcoming)
        assertEquals(3, upcoming.daysUntil)
        assertEquals(RamadanStatus.Outside, RamadanCalendar.status(ramadan1448 - 8, base))
        // With the correction of the person the card follows the effective date.
        val shifted = IslamicCalendar(base, userOffsetDays = { 1 })
        assertIs<RamadanStatus.Active>(RamadanCalendar.status(ramadan1448 - 1, shifted))
    }
}
