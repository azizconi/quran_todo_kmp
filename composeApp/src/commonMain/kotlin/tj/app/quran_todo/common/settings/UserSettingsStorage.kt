package tj.app.quran_todo.common.settings

expect object UserSettingsStorage {
    fun getDailyGoal(): Int?
    fun saveDailyGoal(goal: Int)
    fun getFocusMinutes(): Int?
    fun saveFocusMinutes(minutes: Int)
    fun isReminderEnabled(): Boolean?
    fun saveReminderEnabled(enabled: Boolean)
    fun getLastPlaybackSurah(): Int?
    fun getLastPlaybackAyahNumber(): Int?
    fun saveLastPlaybackPosition(surahNumber: Int, ayahNumber: Int)
    fun getPlaybackSpeed(): Float?
    fun savePlaybackSpeed(speed: Float)
    fun getPlaybackMode(): String?
    fun savePlaybackMode(mode: String)
    fun getRepeatCount(): Int?
    fun saveRepeatCount(count: Int)
    fun getLoopStartAyahNumber(): Int?
    fun getLoopEndAyahNumber(): Int?
    fun saveLoopRange(startAyahNumber: Int?, endAyahNumber: Int?)
    fun isTranslationModeEnabled(): Boolean?
    fun saveTranslationModeEnabled(enabled: Boolean)
    fun isShowAyahTranslationEnabled(): Boolean?
    fun saveShowAyahTranslation(enabled: Boolean)
    fun isAutoplayOnSurahOpenEnabled(): Boolean?
    fun saveAutoplayOnSurahOpen(enabled: Boolean)
    fun isAutoAdvanceAyahsEnabled(): Boolean?
    fun saveAutoAdvanceAyahs(enabled: Boolean)
    fun isHighlightPlayingAyahEnabled(): Boolean?
    fun saveHighlightPlayingAyah(enabled: Boolean)
    fun getTranslationDelayMs(): Long?
    fun saveTranslationDelayMs(delayMs: Long)
    fun isExamModeEnabled(): Boolean?
    fun saveExamModeEnabled(enabled: Boolean)
    fun getTargetAyahs(): Int?
    fun saveTargetAyahs(value: Int)
    fun getTargetEpochDay(): Int?
    fun saveTargetEpochDay(epochDay: Int)
    fun getReadingFontSize(): Int?
    fun saveReadingFontSize(value: Int)
    fun getWeakAyahKeys(): Set<String>?
    fun saveWeakAyahKeys(keys: Set<String>)
    fun getRecitationMetricsJson(): String?
    fun saveRecitationMetricsJson(value: String)
    fun getReviewStateJson(): String?
    fun saveReviewStateJson(value: String)
    fun isFeatureGuideSeen(): Boolean?
    fun saveFeatureGuideSeen(seen: Boolean)
    fun getReaderPracticeJson(): String?
    fun saveReaderPracticeJson(value: String)
    /** The chosen translation per language of the interface (F4a): JSON `{"ru":"ru.abuadel"}`. */
    fun getTranslationChoiceJson(): String?
    fun saveTranslationChoiceJson(value: String)
    /** The version of every translation stored whole (F4a): JSON `{"qe:tajik_arifi":"1.0.2"}`. */
    fun getTranslationVersionsJson(): String?
    fun saveTranslationVersionsJson(value: String)
    /** True once the one-time step of the update that bundles translations has run (`TranslationMigration`). */
    fun isTranslationMigrationDone(): Boolean
    fun saveTranslationMigrationDone(done: Boolean)
    /** True once the second step (old default editions replaced by the bundled ones, phase 5) has run (`TranslationMigrationV2`). */
    fun isTranslationMigrationV2Done(): Boolean
    fun saveTranslationMigrationV2Done(done: Boolean)
    /** The edition each language had before the second step: JSON `{"tg":"tg"}` (language code to edition key). */
    fun getTranslationPreviousV2Json(): String?
    fun saveTranslationPreviousV2Json(value: String)
    fun isPlayerGuideSeen(feature: String = "all"): Boolean?
    fun savePlayerGuideSeen(seen: Boolean, feature: String = "all")
}
