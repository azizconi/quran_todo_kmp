package tj.app.quran_todo.season

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class TarawihNightsTest {
    private val calendar = IslamicCalendar(FakeHijri())

    /** 1 Ramadan 1448 in [FakeHijri]; the month has 30 days. */
    private val ramadan1 = day(2027, 2, 8)

    @Test
    fun aNightLastsFromNoonToNoon() {
        val d = day(2027, 2, 20)
        assertEquals(d - 1, TarawihNights.eveningOf(d, 0))
        assertEquals(d - 1, TarawihNights.eveningOf(d, 30), "00:30: still the prayer of the evening before")
        assertEquals(d - 1, TarawihNights.eveningOf(d, 11 * 60 + 59))
        assertEquals(d, TarawihNights.eveningOf(d, 12 * 60))
        assertEquals(d, TarawihNights.eveningOf(d, 21 * 60))
    }

    @Test
    fun theNightComesBeforeItsDay() {
        assertEquals(1, TarawihNights.night(calendar, ramadan1 - 1), "night 1 is the evening before 1 Ramadan")
        assertEquals(14, TarawihNights.night(calendar, ramadan1 + 12))
        assertEquals(30, TarawihNights.night(calendar, ramadan1 + 28))
        assertNull(TarawihNights.night(calendar, ramadan1 + 29), "the evening of the last day is the night of Eid")
        assertNull(TarawihNights.night(calendar, ramadan1 - 2))
    }

    @Test
    fun nightNowCountsAfterMidnightToTheEveningBefore() {
        // Day 14 of Ramadan: from noon it is night 15; at 00:40 of day 15 it is still night 15.
        val day14 = ramadan1 + 13
        assertEquals(14, TarawihNights.nightNow(calendar, day14, 10 * 60))
        assertEquals(15, TarawihNights.nightNow(calendar, day14, 20 * 60))
        assertEquals(15, TarawihNights.nightNow(calendar, day14 + 1, 40))
        assertEquals(1, TarawihNights.nightNow(calendar, ramadan1 - 1, 19 * 60))
        assertNull(TarawihNights.nightNow(calendar, ramadan1 - 1, 9 * 60))
    }

    @Test
    fun nightFromNextDayReadsOnlyRamadan() {
        assertEquals(7, TarawihNights.nightFromNextDay(listOf(Season.Friday, Season.Ramadan(7))))
        assertNull(TarawihNights.nightFromNextDay(listOf(Season.Shaaban(1))))
        assertNull(TarawihNights.nightFromNextDay(emptyList()))
    }

    @Test
    fun plannedEndIsNeverAOneAyahNight() {
        // The last night ended inside juz 14 (16:50): tonight goes on to the end of tonight's juz (15) when it is night 15...
        assertEquals(18 to 74, TarawihNights.plannedEnd(16, 51, night = 15))
        // ...and to the end of the juz it is in when tonight's juz is already behind, or outside Ramadan.
        assertEquals(16 to 128, TarawihNights.plannedEnd(16, 51, night = 3))
        assertEquals(16 to 128, TarawihNights.plannedEnd(16, 51, night = null))
        // A night that starts on a juz boundary covers that juz.
        assertEquals(2 to 141, TarawihNights.plannedEnd(1, 1, night = 1))
        assertEquals(114 to 6, TarawihNights.plannedEnd(114, 6, night = null))
    }

    @Test
    fun plannedStartIsTheJuzOfTheNight() {
        assertEquals(1 to 1, TarawihNights.plannedStart(1))
        assertEquals(15 to 1, TarawihNights.plannedStart(14))
        assertEquals(78 to 1, TarawihNights.plannedStart(30))
        assertEquals(78 to 1, TarawihNights.plannedStart(31))
    }
}
