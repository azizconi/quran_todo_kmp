package tj.app.quran_todo.common.prayer

import com.batoulapps.adhan2.CalculationMethod as AdhanMethod
import com.batoulapps.adhan2.Coordinates
import com.batoulapps.adhan2.HighLatitudeRule as AdhanRule
import com.batoulapps.adhan2.Madhab as AdhanMadhab
import com.batoulapps.adhan2.PrayerTimes as AdhanPrayerTimes
import com.batoulapps.adhan2.data.DateComponents
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import tj.app.quran_todo.common.prayer.PrayerCalculationMethod.*

/** The five prayers plus sunrise (not a prayer, but the end of the Fajr window). */
enum class PrayerName { FAJR, SUNRISE, DHUHR, ASR, MAGHRIB, ISHA }

/** Calculation methods offered by adhan2. (adhan2 has no Tehran/Jafari method, so it is not offered.) */
enum class PrayerCalculationMethod(internal val adhan: AdhanMethod) {
    MUSLIM_WORLD_LEAGUE(AdhanMethod.MUSLIM_WORLD_LEAGUE),
    EGYPTIAN(AdhanMethod.EGYPTIAN),
    KARACHI(AdhanMethod.KARACHI),
    UMM_AL_QURA(AdhanMethod.UMM_AL_QURA),
    DUBAI(AdhanMethod.DUBAI),
    QATAR(AdhanMethod.QATAR),
    KUWAIT(AdhanMethod.KUWAIT),
    MOONSIGHTING_COMMITTEE(AdhanMethod.MOON_SIGHTING_COMMITTEE),
    NORTH_AMERICA(AdhanMethod.NORTH_AMERICA),

    /** Diyanet (Turkey). */
    TURKEY(AdhanMethod.TURKEY),

    /** Singapore; also the closest match to Kemenag (Indonesia). */
    SINGAPORE(AdhanMethod.SINGAPORE),
}

enum class AsrMadhab { SHAFI, HANAFI }

/** Rule for Fajr/Isha at high latitudes. [AUTO] lets adhan2 pick: seventh of the night above 48 degrees, else middle of the night. */
enum class HighLatitudeRule { AUTO, MIDDLE_OF_THE_NIGHT, SEVENTH_OF_THE_NIGHT, TWILIGHT_ANGLE }

/** A method together with the madhab for Asr. */
data class PrayerPreset(val method: PrayerCalculationMethod, val madhab: AsrMadhab)

/** Prayer times of one day, local to the requested time zone. */
class DayPrayerTimes internal constructor(
    val date: LocalDate,
    val timeZone: TimeZone,
    private val instants: Map<PrayerName, Instant>,
) {
    val fajr: LocalDateTime get() = localOf(PrayerName.FAJR)
    val sunrise: LocalDateTime get() = localOf(PrayerName.SUNRISE)
    val dhuhr: LocalDateTime get() = localOf(PrayerName.DHUHR)
    val asr: LocalDateTime get() = localOf(PrayerName.ASR)
    val maghrib: LocalDateTime get() = localOf(PrayerName.MAGHRIB)
    val isha: LocalDateTime get() = localOf(PrayerName.ISHA)

    fun instantOf(prayer: PrayerName): Instant = instants.getValue(prayer)

    fun localOf(prayer: PrayerName): LocalDateTime = instantOf(prayer).toLocalDateTime(timeZone)

    /** The first of the day's times (sunrise included) that comes strictly after [after], or null if none is left. */
    fun next(after: Instant): Pair<PrayerName, Instant>? =
        PrayerName.entries.map { it to instants.getValue(it) }.firstOrNull { it.second > after }
}

/** Offline prayer times over adhan2 (MIT). No network, no platform code. */
object PrayerTimesService {

    fun calculate(
        latitude: Double,
        longitude: Double,
        date: LocalDate,
        timeZone: TimeZone,
        method: PrayerCalculationMethod = PrayerCalculationMethod.MUSLIM_WORLD_LEAGUE,
        madhab: AsrMadhab = AsrMadhab.SHAFI,
        highLatitudeRule: HighLatitudeRule = HighLatitudeRule.AUTO,
    ): DayPrayerTimes {
        val coordinates = Coordinates(latitude, longitude)
        val rule = when (highLatitudeRule) {
            HighLatitudeRule.AUTO -> AdhanRule.recommendedFor(coordinates)
            HighLatitudeRule.MIDDLE_OF_THE_NIGHT -> AdhanRule.MIDDLE_OF_THE_NIGHT
            HighLatitudeRule.SEVENTH_OF_THE_NIGHT -> AdhanRule.SEVENTH_OF_THE_NIGHT
            HighLatitudeRule.TWILIGHT_ANGLE -> AdhanRule.TWILIGHT_ANGLE
        }
        val params = method.adhan.parameters.copy(
            madhab = if (madhab == AsrMadhab.HANAFI) AdhanMadhab.HANAFI else AdhanMadhab.SHAFI,
            highLatitudeRule = rule,
        )
        val times = AdhanPrayerTimes(coordinates, DateComponents(date.year, date.monthNumber, date.dayOfMonth), params)
        val instants = mapOf(
            PrayerName.FAJR to times.fajr,
            PrayerName.SUNRISE to times.sunrise,
            PrayerName.DHUHR to times.dhuhr,
            PrayerName.ASR to times.asr,
            PrayerName.MAGHRIB to times.maghrib,
            PrayerName.ISHA to times.isha,
        )
        return DayPrayerTimes(date, timeZone, instants)
    }

    /**
     * The next time (prayers and sunrise) after [after]: today's, else tomorrow's. Yesterday is looked at too, because at
     * high latitudes Isha can fall after local midnight. Pass the same options as for [calculate].
     */
    fun next(
        after: Instant,
        latitude: Double,
        longitude: Double,
        timeZone: TimeZone,
        method: PrayerCalculationMethod = PrayerCalculationMethod.MUSLIM_WORLD_LEAGUE,
        madhab: AsrMadhab = AsrMadhab.SHAFI,
        highLatitudeRule: HighLatitudeRule = HighLatitudeRule.AUTO,
    ): Pair<PrayerName, Instant> {
        val today = after.toLocalDateTime(timeZone).date
        for (offset in -1..1) {
            val date = LocalDate.fromEpochDays(today.toEpochDays() + offset)
            calculate(latitude, longitude, date, timeZone, method, madhab, highLatitudeRule).next(after)?.let { return it }
        }
        error("No prayer found within a day of $after")
    }

    /**
     * Default method and Asr madhab per ISO 3166 country code (any case; null means unknown). Choices:
     * - TR: Diyanet (TURKEY), standard Asr, as Diyanet does.
     * - TJ, UZ, KZ, KG, TM, AF, RU: Muslim World League with Hanafi Asr (Hanafi regions; MWL angles 18/17 are the usual choice there).
     * - SA, BH, OM, YE: Umm al-Qura. AE: Dubai. QA: Qatar. KW: Kuwait. All standard Asr.
     * - EG, SD, LY, SY, IQ, LB, JO, PS: Egyptian General Authority angles, standard Asr.
     * - PK, IN, BD: Karachi with Hanafi Asr.
     * - ID, MY, SG, BN: Singapore (close to Kemenag/JAKIM angles), standard Asr.
     * - US, CA: ISNA (NORTH_AMERICA), standard Asr.
     * - everywhere else: Muslim World League, standard Asr.
     * The user can always override both in settings.
     */
    fun defaultFor(countryCode: String?): PrayerPreset {
        return when (countryCode?.uppercase()) {
            "TR" -> PrayerPreset(TURKEY, AsrMadhab.SHAFI)
            "TJ", "UZ", "KZ", "KG", "TM", "AF", "RU" -> PrayerPreset(MUSLIM_WORLD_LEAGUE, AsrMadhab.HANAFI)
            "SA", "BH", "OM", "YE" -> PrayerPreset(UMM_AL_QURA, AsrMadhab.SHAFI)
            "AE" -> PrayerPreset(DUBAI, AsrMadhab.SHAFI)
            "QA" -> PrayerPreset(QATAR, AsrMadhab.SHAFI)
            "KW" -> PrayerPreset(KUWAIT, AsrMadhab.SHAFI)
            "EG", "SD", "LY", "SY", "IQ", "LB", "JO", "PS" -> PrayerPreset(EGYPTIAN, AsrMadhab.SHAFI)
            "PK", "IN", "BD" -> PrayerPreset(KARACHI, AsrMadhab.HANAFI)
            "ID", "MY", "SG", "BN" -> PrayerPreset(SINGAPORE, AsrMadhab.SHAFI)
            "US", "CA" -> PrayerPreset(NORTH_AMERICA, AsrMadhab.SHAFI)
            else -> PrayerPreset(MUSLIM_WORLD_LEAGUE, AsrMadhab.SHAFI)
        }
    }
}
