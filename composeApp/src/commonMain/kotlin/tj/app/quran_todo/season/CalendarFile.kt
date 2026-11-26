package tj.app.quran_todo.season

import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.serialization.Serializable

/**
 * The calendar file that the GitHub workflow publishes (`scripts/hijri_calendar.py`), for example:
 * `{"version":1,"generatedAt":"2026-11-26T03:00:00Z","groups":{"SA":{"1448-09":"2027-02-08"}},"countries":{"SA":"SA"}}`.
 * [groups] map a group name to the first civil day of each Hijri month ("year-month" -> ISO date); [countries] map a region code
 * to a group. A region that is in no group keeps plain Umm al-Qura.
 */
@Serializable
data class CalendarFile(
    val version: Int = 1,
    val generatedAt: String = "",
    val groups: Map<String, Map<String, String>> = emptyMap(),
    val countries: Map<String, String> = emptyMap(),
)

/** Checking a [CalendarFile] and turning it into [CalendarOverrides]. Pure. */
object CalendarFileRules {
    /** A file older than this is ignored (the phone falls back to the computed calendar). */
    const val MAX_AGE_DAYS = 60
    const val SUPPORTED_VERSION = 1
    private const val DAY_MS = 86_400_000L
    private val KEY = Regex("""^(\d{3,4})-(\d{2})$""")

    /** True when [file] may be used at [nowMillis]: right version, fresh, and every group is plausible. */
    fun isUsable(file: CalendarFile, nowMillis: Long): Boolean {
        if (file.version != SUPPORTED_VERSION) return false
        val generated = runCatching { Instant.parse(file.generatedAt).toEpochMilliseconds() }.getOrNull() ?: return false
        if (generated < nowMillis - MAX_AGE_DAYS * DAY_MS) return false
        // A clock that is wrong by more than a day, or a file from the future, is not trusted.
        if (generated > nowMillis + DAY_MS) return false
        if (file.groups.isEmpty()) return false
        return file.groups.values.all { groupIsPlausible(it) }
    }

    private fun parseGroup(group: Map<String, String>): Map<Int, Int>? {
        val result = HashMap<Int, Int>()
        for ((key, value) in group) {
            val m = KEY.matchEntire(key) ?: return null
            val year = m.groupValues[1].toInt()
            val month = m.groupValues[2].toInt()
            if (month !in 1..12) return null
            val day = runCatching { LocalDate.parse(value).toEpochDays() }.getOrNull() ?: return null
            result[CalendarOverrides.keyOf(year, month)] = day
        }
        return result
    }

    private fun groupIsPlausible(group: Map<String, String>): Boolean {
        val starts = parseGroup(group) ?: return false
        if (starts.isEmpty()) return false
        val keys = starts.keys.sorted()
        for (i in 1 until keys.size) {
            if (keys[i] == keys[i - 1] + 1) {
                val length = starts.getValue(keys[i]) - starts.getValue(keys[i - 1])
                if (length != 29 && length != 30) return false
            } else if (starts.getValue(keys[i]) <= starts.getValue(keys[i - 1])) {
                return false
            }
        }
        return true
    }

    /** The month starts for the device [region] code (like "TJ"), or null when the region is not in the file. */
    fun overridesFor(file: CalendarFile, region: String?): CalendarOverrides? {
        val code = region?.trim()?.uppercase().orEmpty()
        if (code.isEmpty()) return null
        val groupName = file.countries[code] ?: return null
        val group = file.groups[groupName] ?: return null
        val starts = parseGroup(group) ?: return null
        return if (starts.isEmpty()) null else CalendarOverrides(starts)
    }
}
