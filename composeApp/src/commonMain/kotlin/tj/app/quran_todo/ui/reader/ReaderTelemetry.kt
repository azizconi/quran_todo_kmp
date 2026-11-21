package tj.app.quran_todo.ui.reader

import tj.app.quran_todo.common.analytics.AnalyticsValues
import tj.app.quran_todo.common.analytics.ReadingTelemetry
import tj.app.quran_todo.common.audio.RepeatMode
import tj.app.quran_todo.ui.playback.SleepTimer

/** `setting_value` of the option `repeat_mode` of `audio_option_changed`: none, ayah or passage. */
internal fun RepeatMode.telemetryValue(): String = when (this) {
    RepeatMode.None -> AnalyticsValues.SETTING_NONE
    RepeatMode.Ayah -> AnalyticsValues.GOTO_AYAH
    RepeatMode.Passage -> AnalyticsValues.SETTING_PASSAGE
}

/** `setting_value` of the option `sleep_timer`: off, end_of_surah or the minutes as text. */
internal fun SleepTimer.telemetryValue(): String = when (this) {
    SleepTimer.Off -> ReadingTelemetry.sleepValue(minutes = null, endOfSurah = false)
    SleepTimer.EndOfSurah -> ReadingTelemetry.sleepValue(minutes = null, endOfSurah = true)
    is SleepTimer.Minutes -> ReadingTelemetry.sleepValue(minutes = minutes, endOfSurah = false)
}
