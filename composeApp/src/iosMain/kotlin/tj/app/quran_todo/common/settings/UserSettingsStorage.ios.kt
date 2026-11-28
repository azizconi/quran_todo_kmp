package tj.app.quran_todo.common.settings

import platform.Foundation.NSUserDefaults

private const val KEY_DAILY_GOAL = "daily_goal"
private const val KEY_FOCUS_MINUTES = "focus_minutes"
private const val KEY_REMINDERS = "reminders_enabled"
private const val KEY_LAST_SURAH = "last_surah"
private const val KEY_LAST_AYAH = "last_ayah"
private const val KEY_PLAYBACK_SPEED = "playback_speed"
private const val KEY_PLAYBACK_MODE = "playback_mode"
private const val KEY_REPEAT_COUNT = "repeat_count"
private const val KEY_LOOP_START_AYAH = "loop_start_ayah"
private const val KEY_LOOP_END_AYAH = "loop_end_ayah"
private const val KEY_TRANSLATION_MODE = "translation_mode"
private const val KEY_SHOW_AYAH_TRANSLATION = "show_ayah_translation"
private const val KEY_AUTOPLAY_ON_SURAH_OPEN = "autoplay_on_surah_open"
private const val KEY_AUTO_ADVANCE_AYAHS = "auto_advance_ayahs"
private const val KEY_HIGHLIGHT_PLAYING_AYAH = "highlight_playing_ayah"
private const val KEY_TRANSLATION_DELAY = "translation_delay"
private const val KEY_EXAM_MODE = "exam_mode"
private const val KEY_TARGET_AYAHS = "target_ayahs"
private const val KEY_TARGET_EPOCH_DAY = "target_epoch_day"
private const val KEY_READING_FONT_SIZE = "reading_font_size"
private const val KEY_WEAK_AYAHS = "weak_ayahs"
private const val KEY_RECITATION_METRICS_JSON = "recitation_metrics_json"
private const val KEY_REVIEW_STATE_JSON = "review_state_json"
private const val KEY_FEATURE_GUIDE_SEEN = "feature_guide_seen"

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

    actual fun isReminderEnabled(): Boolean? =
        if (defaults.objectForKey(KEY_REMINDERS) != null) defaults.boolForKey(KEY_REMINDERS) else null

    actual fun saveReminderEnabled(enabled: Boolean) {
        defaults.setBool(enabled, forKey = KEY_REMINDERS)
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

    actual fun getPlaybackMode(): String? =
        if (defaults.objectForKey(KEY_PLAYBACK_MODE) != null) defaults.stringForKey(KEY_PLAYBACK_MODE) else null

    actual fun savePlaybackMode(mode: String) {
        defaults.setObject(mode, forKey = KEY_PLAYBACK_MODE)
    }

    actual fun getRepeatCount(): Int? =
        if (defaults.objectForKey(KEY_REPEAT_COUNT) != null) defaults.integerForKey(KEY_REPEAT_COUNT).toInt() else null

    actual fun saveRepeatCount(count: Int) {
        defaults.setInteger(count.toLong(), forKey = KEY_REPEAT_COUNT)
    }

    actual fun getLoopStartAyahNumber(): Int? =
        if (defaults.objectForKey(KEY_LOOP_START_AYAH) != null) defaults.integerForKey(KEY_LOOP_START_AYAH).toInt() else null

    actual fun getLoopEndAyahNumber(): Int? =
        if (defaults.objectForKey(KEY_LOOP_END_AYAH) != null) defaults.integerForKey(KEY_LOOP_END_AYAH).toInt() else null

    actual fun saveLoopRange(startAyahNumber: Int?, endAyahNumber: Int?) {
        if (startAyahNumber == null) {
            defaults.removeObjectForKey(KEY_LOOP_START_AYAH)
        } else {
            defaults.setInteger(startAyahNumber.toLong(), forKey = KEY_LOOP_START_AYAH)
        }
        if (endAyahNumber == null) {
            defaults.removeObjectForKey(KEY_LOOP_END_AYAH)
        } else {
            defaults.setInteger(endAyahNumber.toLong(), forKey = KEY_LOOP_END_AYAH)
        }
    }

    actual fun isTranslationModeEnabled(): Boolean? =
        if (defaults.objectForKey(KEY_TRANSLATION_MODE) != null) defaults.boolForKey(KEY_TRANSLATION_MODE) else null

    actual fun saveTranslationModeEnabled(enabled: Boolean) {
        defaults.setBool(enabled, forKey = KEY_TRANSLATION_MODE)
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

    actual fun getTranslationDelayMs(): Long? =
        if (defaults.objectForKey(KEY_TRANSLATION_DELAY) != null) defaults.doubleForKey(KEY_TRANSLATION_DELAY).toLong() else null

    actual fun saveTranslationDelayMs(delayMs: Long) {
        defaults.setDouble(delayMs.toDouble(), forKey = KEY_TRANSLATION_DELAY)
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

    actual fun getRecitationMetricsJson(): String? =
        defaults.stringForKey(KEY_RECITATION_METRICS_JSON)

    actual fun saveRecitationMetricsJson(value: String) {
        defaults.setObject(value, forKey = KEY_RECITATION_METRICS_JSON)
    }

    actual fun getReviewStateJson(): String? =
        defaults.stringForKey(KEY_REVIEW_STATE_JSON)

    actual fun saveReviewStateJson(value: String) {
        defaults.setObject(value, forKey = KEY_REVIEW_STATE_JSON)
    }

    actual fun isFeatureGuideSeen(): Boolean? =
        if (defaults.objectForKey(KEY_FEATURE_GUIDE_SEEN) != null) {
            defaults.boolForKey(KEY_FEATURE_GUIDE_SEEN)
        } else {
            null
        }

    actual fun saveFeatureGuideSeen(seen: Boolean) {
        defaults.setBool(seen, forKey = KEY_FEATURE_GUIDE_SEEN)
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

    actual fun isPlayerGuideSeen(feature: String): Boolean? = defaults.boolForKey("player_guide_v2_$feature")

    actual fun savePlayerGuideSeen(seen: Boolean, feature: String) {
        defaults.setBool(seen, forKey = "player_guide_v2_$feature")
    }
}
