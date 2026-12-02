package tj.app.quran_todo.common.settings

import androidx.compose.runtime.staticCompositionLocalOf

data class AppSettings(
    val dailyGoal: Int,
    val focusMinutes: Int,
    val remindersEnabled: Boolean,
    val targetAyahs: Int,
    val targetEpochDay: Int,
    val examModeEnabled: Boolean,
    val readingFontSize: Int,
)

val LocalAppSettings = staticCompositionLocalOf {
    AppSettings(
        dailyGoal = 5,
        focusMinutes = 10,
        remindersEnabled = true,
        targetAyahs = 300,
        targetEpochDay = 0,
        examModeEnabled = false,
        readingFontSize = ReadingSizes.DEFAULT,
    )
}
val LocalAppSettingsSetter = staticCompositionLocalOf<(AppSettings) -> Unit> { {} }

/**
 * The ranges and defaults of the text sizes, one place for both platforms (UX26). The Arabic size is [MIN]..[MAX] (UserSettingsStorage,
 * [AppSettings.readingFontSize]); the translation size is the `UiPrefs.translationTextSize`. Stored values are kept and clamped;
 * the defaults apply only to a person who never set the size.
 */
object ReadingSizes {
    const val MIN = 22
    /** About 70: parity with Body at AX5 (53 pt) times 1.3 for Arabic (research UX26). */
    const val MAX = 70
    const val DEFAULT = 32
    const val TRANSLATION_MIN = 13
    /** At least twice the default (WCAG 1.4.4); on iOS the size also follows Dynamic Type (QhReadingScale). */
    const val TRANSLATION_MAX = 40
    const val TRANSLATION_DEFAULT = 18

    /** Where the readers' size in sp is capped when it must fit a narrow place (the player dock). */
    fun clampArabic(value: Int): Int = value.coerceIn(MIN, MAX)

    fun clampTranslation(value: Int): Int = value.coerceIn(TRANSLATION_MIN, TRANSLATION_MAX)
}
