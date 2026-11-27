package tj.app.quran_todo.season

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.datetime.LocalDate

/**
 * The day the season and khatm screens use instead of the real one, for checking Ramadan or Dhul Hijjah on a simulator. Only a debug
 * build sets it (iOS: launch argument `-QHDebugDate 2027-02-08`, read by `InitKoinIos`); Android keeps its own `DebugToday`.
 */
object DebugDay {
    val override: MutableStateFlow<Int?> = MutableStateFlow(null)

    /** Sets the override from "yyyy-MM-dd"; blank, "clear" or a bad value clears it. */
    fun setFromText(text: String?) {
        val value = text?.trim().orEmpty()
        override.value = if (value.isEmpty() || value.equals("clear", ignoreCase = true)) {
            null
        } else {
            runCatching { LocalDate.parse(value).toEpochDays() }.getOrNull()
        }
    }
}
