package tj.app.quran_todo.common.prayer

import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Reference values are adhan2 (0.0.5) outputs for 2026-03-01, checked for plausibility against published timetables. */
class PrayerTimesServiceTest {
    private val day = LocalDate(2026, 3, 1)

    private fun assertTime(expected: String, actual: LocalDateTime, label: String) {
        val (h, m) = expected.split(":").map { it.toInt() }
        val diff = abs((actual.hour * 60 + actual.minute) - (h * 60 + m))
        assertTrue(diff <= 2, "$label: expected $expected +-2 min, was ${actual.hour}:${actual.minute}")
    }

    private fun check(t: DayPrayerTimes, vararg expected: String) {
        val names = listOf("fajr", "sunrise", "dhuhr", "asr", "maghrib", "isha")
        listOf(t.fajr, t.sunrise, t.dhuhr, t.asr, t.maghrib, t.isha).forEachIndexed { i, v ->
            assertTime(expected[i], v, names[i])
            assertEquals(day, v.date)
        }
    }

    @Test
    fun dushanbeMwlHanafi() = check(
        PrayerTimesService.calculate(38.5598, 68.7870, day, TimeZone.of("Asia/Dushanbe"), PrayerCalculationMethod.MUSLIM_WORLD_LEAGUE, AsrMadhab.HANAFI),
        "05:29", "06:57", "12:38", "16:35", "18:18", "19:41",
    )

    @Test
    fun istanbulDiyanet() = check(
        PrayerTimesService.calculate(41.0082, 28.9784, day, TimeZone.of("Europe/Istanbul"), PrayerCalculationMethod.TURKEY),
        "06:07", "07:32", "13:21", "16:29", "19:02", "20:21",
    )

    @Test
    fun makkahUmmAlQura() = check(
        PrayerTimesService.calculate(21.4225, 39.8262, day, TimeZone.of("Asia/Riyadh"), PrayerCalculationMethod.UMM_AL_QURA),
        "05:25", "06:41", "12:33", "15:55", "18:25", "19:55",
    )

    @Test
    fun hanafiAsrIsLaterThanShafi() {
        val tz = TimeZone.of("Asia/Dushanbe")
        val shafi = PrayerTimesService.calculate(38.5598, 68.7870, day, tz, madhab = AsrMadhab.SHAFI)
        val hanafi = PrayerTimesService.calculate(38.5598, 68.7870, day, tz, madhab = AsrMadhab.HANAFI)
        assertTrue(hanafi.asr > shafi.asr)
    }

    @Test
    fun nextWalksThroughTheDayAndIntoTomorrow() {
        val tz = TimeZone.of("Asia/Riyadh")
        val method = PrayerCalculationMethod.UMM_AL_QURA
        val t = PrayerTimesService.calculate(21.4225, 39.8262, day, tz, method)
        val beforeFajr = Instant.fromEpochSeconds(t.instantOf(PrayerName.FAJR).epochSeconds - 60)
        assertEquals(PrayerName.FAJR, PrayerTimesService.next(beforeFajr, 21.4225, 39.8262, tz, method).first)
        assertEquals(PrayerName.SUNRISE, t.next(t.instantOf(PrayerName.FAJR))?.first)
        assertEquals(PrayerName.ISHA, t.next(t.instantOf(PrayerName.MAGHRIB))?.first)
        assertEquals(null, t.next(t.instantOf(PrayerName.ISHA)))
        val next = PrayerTimesService.next(t.instantOf(PrayerName.ISHA), 21.4225, 39.8262, tz, method)
        assertEquals(PrayerName.FAJR, next.first)
        val tomorrow = PrayerTimesService.calculate(21.4225, 39.8262, LocalDate(2026, 3, 2), tz, method)
        assertEquals(tomorrow.instantOf(PrayerName.FAJR), next.second)
    }

    @Test
    fun defaultsPerCountry() {
        assertEquals(PrayerPreset(PrayerCalculationMethod.TURKEY, AsrMadhab.SHAFI), PrayerTimesService.defaultFor("tr"))
        assertEquals(AsrMadhab.HANAFI, PrayerTimesService.defaultFor("TJ").madhab)
        assertEquals(PrayerCalculationMethod.UMM_AL_QURA, PrayerTimesService.defaultFor("SA").method)
        assertEquals(PrayerCalculationMethod.KARACHI, PrayerTimesService.defaultFor("PK").method)
        assertEquals(PrayerCalculationMethod.MUSLIM_WORLD_LEAGUE, PrayerTimesService.defaultFor(null).method)
    }
}
