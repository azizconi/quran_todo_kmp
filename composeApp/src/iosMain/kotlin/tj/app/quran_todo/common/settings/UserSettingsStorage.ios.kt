package tj.app.quran_todo.common.settings

import platform.Foundation.NSUserDefaults

private const val KEY_DAILY_GOAL = "daily_goal"
private const val KEY_FOCUS_MINUTES = "focus_minutes"
private const val KEY_LAST_SURAH = "last_surah"
private const val KEY_LAST_AYAH = "last_ayah"
private const val KEY_PLAYBACK_SPEED = "playback_speed"
private const val KEY_REPEAT_COUNT = "repeat_count"
private const val KEY_SHOW_AYAH_TRANSLATION = "show_ayah_translation"
private const val KEY_AUTOPLAY_ON_SURAH_OPEN = "autoplay_on_surah_open"
private const val KEY_AUTO_ADVANCE_AYAHS = "auto_advance_ayahs"
private const val KEY_HIGHLIGHT_PLAYING_AYAH = "highlight_playing_ayah"
private const val KEY_EXAM_MODE = "exam_mode"
private const val KEY_TARGET_AYAHS = "target_ayahs"
private const val KEY_TARGET_EPOCH_DAY = "target_epoch_day"
private const val KEY_READING_FONT_SIZE = "reading_font_size"
private const val KEY_WEAK_AYAHS = "weak_ayahs"
private const val KEY_REVIEW_STATE_JSON = "review_state_json"

actual object UserSettingsStorage {
    private val defaults = NSUserDefaults.standardUserDefaults

    actual fun getDailyGoal(): Int? =
        if (defaults.objectForKey(KEY_DAILY_GOAL) != null) defaults.integerForKey(KEY_DAILY_GOAL).toInt() else null

    actual fun saveDailyGoal(goal: Int) {
        defaults.setInteger(goal.toLong(), forKey = KEY_DAILY_GOAL)
    }

    actual fun getFocusMinutes(): Int? =
        if (defaults.objectForKey(KEY_FOCUS_MINUTES) != null) defaults.integerForKey(KEY_FOCUS_MINUTES).toInt() else null

    actual fun saveFocusMinutes(minutes: Int) {
        defaults.setInteger(minutes.toLong(), forKey = KEY_FOCUS_MINUTES)
    }


    actual fun getLastPlaybackSurah(): Int? =
        if (defaults.objectForKey(KEY_LAST_SURAH) != null) defaults.integerForKey(KEY_LAST_SURAH).toInt() else null

    actual fun getLastPlaybackAyahNumber(): Int? =
        if (defaults.objectForKey(KEY_LAST_AYAH) != null) defaults.integerForKey(KEY_LAST_AYAH).toInt() else null

    actual fun saveLastPlaybackPosition(surahNumber: Int, ayahNumber: Int) {
        defaults.setInteger(surahNumber.toLong(), forKey = KEY_LAST_SURAH)
        defaults.setInteger(ayahNumber.toLong(), forKey = KEY_LAST_AYAH)
    }

    actual fun getPlaybackSpeed(): Float? =
        if (defaults.objectForKey(KEY_PLAYBACK_SPEED) != null) {
            defaults.doubleForKey(KEY_PLAYBACK_SPEED).toFloat()
        } else {
            null
        }

    actual fun savePlaybackSpeed(speed: Float) {
        defaults.setDouble(speed.toDouble(), forKey = KEY_PLAYBACK_SPEED)
    }


    actual fun getRepeatCount(): Int? =
        if (defaults.objectForKey(KEY_REPEAT_COUNT) != null) defaults.integerForKey(KEY_REPEAT_COUNT).toInt() else null

    actual fun saveRepeatCount(count: Int) {
        defaults.setInteger(count.toLong(), forKey = KEY_REPEAT_COUNT)
    }



    actual fun isShowAyahTranslationEnabled(): Boolean? =
        if (defaults.objectForKey(KEY_SHOW_AYAH_TRANSLATION) != null) {
            defaults.boolForKey(KEY_SHOW_AYAH_TRANSLATION)
        } else {
            null
        }

    actual fun saveShowAyahTranslation(enabled: Boolean) {
        defaults.setBool(enabled, forKey = KEY_SHOW_AYAH_TRANSLATION)
    }

    actual fun isAutoplayOnSurahOpenEnabled(): Boolean? =
        if (defaults.objectForKey(KEY_AUTOPLAY_ON_SURAH_OPEN) != null) {
            defaults.boolForKey(KEY_AUTOPLAY_ON_SURAH_OPEN)
        } else {
            null
        }

    actual fun saveAutoplayOnSurahOpen(enabled: Boolean) {
        defaults.setBool(enabled, forKey = KEY_AUTOPLAY_ON_SURAH_OPEN)
    }

    actual fun isAutoAdvanceAyahsEnabled(): Boolean? =
        if (defaults.objectForKey(KEY_AUTO_ADVANCE_AYAHS) != null) {
            defaults.boolForKey(KEY_AUTO_ADVANCE_AYAHS)
        } else {
            null
        }

    actual fun saveAutoAdvanceAyahs(enabled: Boolean) {
        defaults.setBool(enabled, forKey = KEY_AUTO_ADVANCE_AYAHS)
    }

    actual fun isHighlightPlayingAyahEnabled(): Boolean? =
        if (defaults.objectForKey(KEY_HIGHLIGHT_PLAYING_AYAH) != null) {
            defaults.boolForKey(KEY_HIGHLIGHT_PLAYING_AYAH)
        } else {
            null
        }

    actual fun saveHighlightPlayingAyah(enabled: Boolean) {
        defaults.setBool(enabled, forKey = KEY_HIGHLIGHT_PLAYING_AYAH)
    }


    actual fun isExamModeEnabled(): Boolean? =
        if (defaults.objectForKey(KEY_EXAM_MODE) != null) defaults.boolForKey(KEY_EXAM_MODE) else null

    actual fun saveExamModeEnabled(enabled: Boolean) {
        defaults.setBool(enabled, forKey = KEY_EXAM_MODE)
    }

    actual fun getTargetAyahs(): Int? =
        if (defaults.objectForKey(KEY_TARGET_AYAHS) != null) defaults.integerForKey(KEY_TARGET_AYAHS).toInt() else null

    actual fun saveTargetAyahs(value: Int) {
        defaults.setInteger(value.toLong(), forKey = KEY_TARGET_AYAHS)
    }

    actual fun getTargetEpochDay(): Int? =
        if (defaults.objectForKey(KEY_TARGET_EPOCH_DAY) != null) defaults.integerForKey(KEY_TARGET_EPOCH_DAY).toInt() else null

    actual fun saveTargetEpochDay(epochDay: Int) {
        defaults.setInteger(epochDay.toLong(), forKey = KEY_TARGET_EPOCH_DAY)
    }

    actual fun getReadingFontSize(): Int? =
        if (defaults.objectForKey(KEY_READING_FONT_SIZE) != null) {
            defaults.integerForKey(KEY_READING_FONT_SIZE).toInt()
        } else {
            null
        }

    actual fun saveReadingFontSize(value: Int) {
        defaults.setInteger(value.toLong(), forKey = KEY_READING_FONT_SIZE)
    }

    actual fun getWeakAyahKeys(): Set<String>? {
        val list = defaults.arrayForKey(KEY_WEAK_AYAHS) as? List<*> ?: return null
        return list.mapNotNull { it as? String }.toSet()
    }

    actual fun saveWeakAyahKeys(keys: Set<String>) {
        defaults.setObject(keys.toList(), forKey = KEY_WEAK_AYAHS)
    }


    actual fun getReviewStateJson(): String? =
        defaults.stringForKey(KEY_REVIEW_STATE_JSON)

    actual fun saveReviewStateJson(value: String) {
        defaults.setObject(value, forKey = KEY_REVIEW_STATE_JSON)
    }

    actual fun getReaderPracticeJson(): String? = defaults.stringForKey("reader_practice_v1")

    actual fun saveReaderPracticeJson(value: String) {
        defaults.setObject(value, forKey = "reader_practice_v1")
    }

    actual fun getTranslationChoiceJson(): String? = defaults.stringForKey("translation_choice_v1")

    actual fun saveTranslationChoiceJson(value: String) {
        defaults.setObject(value, forKey = "translation_choice_v1")
    }

    actual fun getTranslationVersionsJson(): String? = defaults.stringForKey("translation_versions_v1")

    actual fun saveTranslationVersionsJson(value: String) {
        defaults.setObject(value, forKey = "translation_versions_v1")
    }

    actual fun isTranslationMigrationDone(): Boolean = defaults.boolForKey("translation_bundled_migration_v1")

    actual fun saveTranslationMigrationDone(done: Boolean) {
        defaults.setBool(done, forKey = "translation_bundled_migration_v1")
    }

    actual fun isTranslationMigrationV2Done(): Boolean = defaults.boolForKey("translation_migration_v2")

    actual fun saveTranslationMigrationV2Done(done: Boolean) {
        defaults.setBool(done, forKey = "translation_migration_v2")
    }

    actual fun getTranslationPreviousV2Json(): String? = defaults.stringForKey("translation_previous_v2")

    actual fun saveTranslationPreviousV2Json(value: String) {
        defaults.setObject(value, forKey = "translation_previous_v2")
    }

}
