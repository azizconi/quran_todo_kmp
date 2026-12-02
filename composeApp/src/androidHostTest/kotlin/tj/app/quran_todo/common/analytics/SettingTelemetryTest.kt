package tj.app.quran_todo.common.analytics

import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import tj.app.quran_todo.common.settings.SurahReaderPreferences
import tj.app.quran_todo.ui.state.HifzHintMode
import tj.app.quran_todo.ui.state.analyticsName

/** `setting_changed` is written once per real change and never inside a restore (`SettingTelemetry.quietly`). */
class SettingTelemetryTest {
    private val sent = mutableListOf<Pair<String, Map<String, String>>>()
    private val original = SettingTelemetry.sink

    @BeforeTest
    fun capture() {
        sent.clear()
        SettingTelemetry.sink = { name, params -> sent += name to params }
    }

    @AfterTest
    fun restore() {
        SettingTelemetry.sink = original
    }

    @Test
    fun aChangeIsWrittenWithKeyAndValue() {
        SettingTelemetry.logIfChanged(AnalyticsValues.SETTING_KEY_HAPTICS, previous = true, next = false)
        assertEquals(
            listOf("setting_changed" to mapOf("key" to "haptics", "setting_value" to "off")),
            sent,
        )
    }

    @Test
    fun theSameValueIsNotWritten() {
        SettingTelemetry.logIfChanged(AnalyticsValues.SETTING_KEY_TAJWEED, previous = true, next = true)
        SettingTelemetry.logIfChanged(AnalyticsValues.SETTING_KEY_LESSON_AYAH_REPEATS, 3, 3) { it.toString() }
        assertTrue(sent.isEmpty())
    }

    @Test
    fun numbersGoAsSmallText() {
        SettingTelemetry.logIfChanged(AnalyticsValues.SETTING_KEY_LESSON_PASSAGE_REPEATS, 2, 4) { it.toString() }
        assertEquals("4", sent.single().second["setting_value"])
    }

    @Test
    fun aRestoreWritesNothingAndNestingStaysQuiet() {
        SettingTelemetry.quietly {
            SettingTelemetry.logIfChanged(AnalyticsValues.SETTING_KEY_KEEP_SCREEN_ON, true, false)
            SettingTelemetry.quietly { SettingTelemetry.log(AnalyticsValues.SETTING_KEY_REMINDER_OFF, AnalyticsValues.OFF) }
            // Still inside the outer block after the inner one ended.
            SettingTelemetry.log(AnalyticsValues.SETTING_KEY_REMINDER_OFF, AnalyticsValues.OFF)
        }
        assertTrue(sent.isEmpty())
        // After the block the telemetry is awake again, also when the block threw.
        runCatching { SettingTelemetry.quietly { error("boom") } }
        SettingTelemetry.log(AnalyticsValues.SETTING_KEY_REMINDER_OFF, AnalyticsValues.OFF)
        assertEquals(1, sent.size)
    }

    @Test
    fun readerPreferencesWriteOnlyTheSettingsThatChanged() {
        val before = SurahReaderPreferences()
        SettingTelemetry.logReaderPreferences(before, before.copy(showTranslation = true, playbackSpeed = 1.5f, repeatCount = 3))
        // The speed and the repeats are audio options with their own event.
        assertEquals(listOf("translation" to "on"), sent.map { it.second.getValue("key") to it.second.getValue("setting_value") })

        sent.clear()
        SettingTelemetry.logReaderPreferences(before, before.copy(highlightPlayingAyah = false, autoplayOnOpen = true))
        assertEquals(
            listOf("highlight_ayah" to "off", "autoplay" to "on"),
            sent.map { it.second.getValue("key") to it.second.getValue("setting_value") },
        )
    }

    @Test
    fun hintModeNamesAreWordsOfTheCatalogAndRetiredLevelsReadAsFirstLetters() {
        assertEquals("none", HifzHintMode.NONE.analyticsName)
        assertEquals("first_word", HifzHintMode.FIRST_WORD.analyticsName)
        assertEquals("first_letters", HifzHintMode.FIRST_LETTERS.analyticsName)
        assertEquals("first_letters", HifzHintMode.EVERY_OTHER.analyticsName)
        assertEquals("first_letters", HifzHintMode.PROGRESSIVE.analyticsName)
        assertTrue(HifzHintMode.entries.all { it.analyticsName in AnalyticsValues.all })
    }
}
