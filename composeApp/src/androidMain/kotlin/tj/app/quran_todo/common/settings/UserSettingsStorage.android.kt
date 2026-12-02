package tj.app.quran_todo.common.settings

import android.content.Context
import tj.app.quran_todo.common.platform.AndroidContextHolder

private const val PREFS_NAME = "quran_todo_prefs"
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
    private fun prefs() =
        AndroidContextHolder.context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    actual fun getDailyGoal(): Int? =
        if (prefs().contains(KEY_DAILY_GOAL)) prefs().getInt(KEY_DAILY_GOAL, 0) else null

    actual fun saveDailyGoal(goal: Int) {
        prefs().edit().putInt(KEY_DAILY_GOAL, goal).apply()
    }

    actual fun getFocusMinutes(): Int? =
        if (prefs().contains(KEY_FOCUS_MINUTES)) prefs().getInt(KEY_FOCUS_MINUTES, 0) else null

    actual fun saveFocusMinutes(minutes: Int) {
        prefs().edit().putInt(KEY_FOCUS_MINUTES, minutes).apply()
    }

    actual fun isReminderEnabled(): Boolean? =
        if (prefs().contains(KEY_REMINDERS)) prefs().getBoolean(KEY_REMINDERS, true) else null

    actual fun saveReminderEnabled(enabled: Boolean) {
        prefs().edit().putBoolean(KEY_REMINDERS, enabled).apply()
    }

    actual fun getLastPlaybackSurah(): Int? =
        if (prefs().contains(KEY_LAST_SURAH)) prefs().getInt(KEY_LAST_SURAH, 0) else null

    actual fun getLastPlaybackAyahNumber(): Int? =
        if (prefs().contains(KEY_LAST_AYAH)) prefs().getInt(KEY_LAST_AYAH, 0) else null

    actual fun saveLastPlaybackPosition(surahNumber: Int, ayahNumber: Int) {
        prefs().edit()
            .putInt(KEY_LAST_SURAH, surahNumber)
            .putInt(KEY_LAST_AYAH, ayahNumber)
            .apply()
    }

    actual fun getPlaybackSpeed(): Float? =
        if (prefs().contains(KEY_PLAYBACK_SPEED)) prefs().getFloat(KEY_PLAYBACK_SPEED, 1f) else null

    actual fun savePlaybackSpeed(speed: Float) {
        prefs().edit().putFloat(KEY_PLAYBACK_SPEED, speed).apply()
    }

    actual fun getPlaybackMode(): String? =
        if (prefs().contains(KEY_PLAYBACK_MODE)) prefs().getString(KEY_PLAYBACK_MODE, null) else null

    actual fun savePlaybackMode(mode: String) {
        prefs().edit().putString(KEY_PLAYBACK_MODE, mode).apply()
    }

    actual fun getRepeatCount(): Int? =
        if (prefs().contains(KEY_REPEAT_COUNT)) prefs().getInt(KEY_REPEAT_COUNT, 1) else null

    actual fun saveRepeatCount(count: Int) {
        prefs().edit().putInt(KEY_REPEAT_COUNT, count).apply()
    }

    actual fun getLoopStartAyahNumber(): Int? =
        if (prefs().contains(KEY_LOOP_START_AYAH)) prefs().getInt(KEY_LOOP_START_AYAH, 0) else null

    actual fun getLoopEndAyahNumber(): Int? =
        if (prefs().contains(KEY_LOOP_END_AYAH)) prefs().getInt(KEY_LOOP_END_AYAH, 0) else null

    actual fun saveLoopRange(startAyahNumber: Int?, endAyahNumber: Int?) {
        val editor = prefs().edit()
        if (startAyahNumber == null) {
            editor.remove(KEY_LOOP_START_AYAH)
        } else {
            editor.putInt(KEY_LOOP_START_AYAH, startAyahNumber)
        }
        if (endAyahNumber == null) {
            editor.remove(KEY_LOOP_END_AYAH)
        } else {
            editor.putInt(KEY_LOOP_END_AYAH, endAyahNumber)
        }
        editor.apply()
    }

    actual fun isTranslationModeEnabled(): Boolean? =
        if (prefs().contains(KEY_TRANSLATION_MODE)) prefs().getBoolean(KEY_TRANSLATION_MODE, false) else null

    actual fun saveTranslationModeEnabled(enabled: Boolean) {
        prefs().edit().putBoolean(KEY_TRANSLATION_MODE, enabled).apply()
    }

    actual fun isShowAyahTranslationEnabled(): Boolean? =
        if (prefs().contains(KEY_SHOW_AYAH_TRANSLATION)) {
            prefs().getBoolean(KEY_SHOW_AYAH_TRANSLATION, false)
        } else {
            null
        }

    actual fun saveShowAyahTranslation(enabled: Boolean) {
        prefs().edit().putBoolean(KEY_SHOW_AYAH_TRANSLATION, enabled).apply()
    }

    actual fun isAutoplayOnSurahOpenEnabled(): Boolean? =
        if (prefs().contains(KEY_AUTOPLAY_ON_SURAH_OPEN)) {
            prefs().getBoolean(KEY_AUTOPLAY_ON_SURAH_OPEN, false)
        } else {
            null
        }

    actual fun saveAutoplayOnSurahOpen(enabled: Boolean) {
        prefs().edit().putBoolean(KEY_AUTOPLAY_ON_SURAH_OPEN, enabled).apply()
    }

    actual fun isAutoAdvanceAyahsEnabled(): Boolean? =
        if (prefs().contains(KEY_AUTO_ADVANCE_AYAHS)) {
            prefs().getBoolean(KEY_AUTO_ADVANCE_AYAHS, true)
        } else {
            null
        }

    actual fun saveAutoAdvanceAyahs(enabled: Boolean) {
        prefs().edit().putBoolean(KEY_AUTO_ADVANCE_AYAHS, enabled).apply()
    }

    actual fun isHighlightPlayingAyahEnabled(): Boolean? =
        if (prefs().contains(KEY_HIGHLIGHT_PLAYING_AYAH)) {
            prefs().getBoolean(KEY_HIGHLIGHT_PLAYING_AYAH, true)
        } else {
            null
        }

    actual fun saveHighlightPlayingAyah(enabled: Boolean) {
        prefs().edit().putBoolean(KEY_HIGHLIGHT_PLAYING_AYAH, enabled).apply()
    }

    actual fun getTranslationDelayMs(): Long? =
        if (prefs().contains(KEY_TRANSLATION_DELAY)) prefs().getLong(KEY_TRANSLATION_DELAY, 3000L) else null

    actual fun saveTranslationDelayMs(delayMs: Long) {
        prefs().edit().putLong(KEY_TRANSLATION_DELAY, delayMs).apply()
    }

    actual fun isExamModeEnabled(): Boolean? =
        if (prefs().contains(KEY_EXAM_MODE)) prefs().getBoolean(KEY_EXAM_MODE, false) else null

    actual fun saveExamModeEnabled(enabled: Boolean) {
        prefs().edit().putBoolean(KEY_EXAM_MODE, enabled).apply()
    }

    actual fun getTargetAyahs(): Int? =
        if (prefs().contains(KEY_TARGET_AYAHS)) prefs().getInt(KEY_TARGET_AYAHS, 0) else null

    actual fun saveTargetAyahs(value: Int) {
        prefs().edit().putInt(KEY_TARGET_AYAHS, value).apply()
    }

    actual fun getTargetEpochDay(): Int? =
        if (prefs().contains(KEY_TARGET_EPOCH_DAY)) prefs().getInt(KEY_TARGET_EPOCH_DAY, 0) else null

    actual fun saveTargetEpochDay(epochDay: Int) {
        prefs().edit().putInt(KEY_TARGET_EPOCH_DAY, epochDay).apply()
    }

    actual fun getReadingFontSize(): Int? =
        if (prefs().contains(KEY_READING_FONT_SIZE)) {
            prefs().getInt(KEY_READING_FONT_SIZE, 24)
        } else {
            null
        }

    actual fun saveReadingFontSize(value: Int) {
        prefs().edit().putInt(KEY_READING_FONT_SIZE, value).apply()
    }

    actual fun getWeakAyahKeys(): Set<String>? =
        if (prefs().contains(KEY_WEAK_AYAHS)) prefs().getStringSet(KEY_WEAK_AYAHS, emptySet()) else null

    actual fun saveWeakAyahKeys(keys: Set<String>) {
        prefs().edit().putStringSet(KEY_WEAK_AYAHS, keys).apply()
    }

    actual fun getRecitationMetricsJson(): String? =
        if (prefs().contains(KEY_RECITATION_METRICS_JSON)) {
            prefs().getString(KEY_RECITATION_METRICS_JSON, null)
        } else {
            null
        }

    actual fun saveRecitationMetricsJson(value: String) {
        prefs().edit().putString(KEY_RECITATION_METRICS_JSON, value).apply()
    }

    actual fun getReviewStateJson(): String? =
        if (prefs().contains(KEY_REVIEW_STATE_JSON)) {
            prefs().getString(KEY_REVIEW_STATE_JSON, null)
        } else {
            null
        }

    actual fun saveReviewStateJson(value: String) {
        prefs().edit().putString(KEY_REVIEW_STATE_JSON, value).apply()
    }

    actual fun isFeatureGuideSeen(): Boolean? =
        if (prefs().contains(KEY_FEATURE_GUIDE_SEEN)) {
            prefs().getBoolean(KEY_FEATURE_GUIDE_SEEN, false)
        } else {
            null
        }

    actual fun saveFeatureGuideSeen(seen: Boolean) {
        prefs().edit().putBoolean(KEY_FEATURE_GUIDE_SEEN, seen).apply()
    }
    actual fun getReaderPracticeJson(): String? = prefs().getString("reader_practice_v1", null)

    actual fun saveReaderPracticeJson(value: String) {
        prefs().edit().putString("reader_practice_v1", value).apply()
    }

    actual fun getTranslationChoiceJson(): String? = prefs().getString("translation_choice_v1", null)

    actual fun saveTranslationChoiceJson(value: String) {
        prefs().edit().putString("translation_choice_v1", value).apply()
    }

    actual fun getTranslationVersionsJson(): String? = prefs().getString("translation_versions_v1", null)

    actual fun saveTranslationVersionsJson(value: String) {
        prefs().edit().putString("translation_versions_v1", value).apply()
    }

    actual fun isTranslationMigrationDone(): Boolean = prefs().getBoolean("translation_bundled_migration_v1", false)

    actual fun saveTranslationMigrationDone(done: Boolean) {
        prefs().edit().putBoolean("translation_bundled_migration_v1", done).commit()
    }

    actual fun isTranslationMigrationV2Done(): Boolean = prefs().getBoolean("translation_migration_v2", false)

    actual fun saveTranslationMigrationV2Done(done: Boolean) {
        prefs().edit().putBoolean("translation_migration_v2", done).commit()
    }

    actual fun getTranslationPreviousV2Json(): String? = prefs().getString("translation_previous_v2", null)

    actual fun saveTranslationPreviousV2Json(value: String) {
        prefs().edit().putString("translation_previous_v2", value).commit()
    }

    actual fun isPlayerGuideSeen(feature: String): Boolean? = prefs().getBoolean("player_guide_v2_$feature", false)

    actual fun savePlayerGuideSeen(seen: Boolean, feature: String) {
        prefs().edit().putBoolean("player_guide_v2_$feature", seen).apply()
    }
}
