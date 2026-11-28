package tj.app.quran_todo.ui.motion

/**
 * The only source of shared element keys. `origin` comes from [tj.app.quran_todo.ui.navigation.Origin]
 * so the same surah shown in two places of one screen never produces duplicate keys.
 */
object SharedKeys {
    fun surahContainer(origin: String, surah: Int) = "surah-container-$origin-$surah"
    fun surahTitle(origin: String, surah: Int) = "surah-title-$origin-$surah"
    fun surahArabic(origin: String, surah: Int) = "surah-arabic-$origin-$surah"
    fun surahBadge(origin: String, surah: Int) = "surah-badge-$origin-$surah"

    const val PlayerDock = "player-dock"
    const val PlayButton = "player-play"
    const val ProgressRing = "progress-ring"
    const val SettingsIcon = "settings-icon"

    /** The "Today's lesson" card on Home and the frame of the lesson screen. */
    const val LessonCard = "lesson-card"

    /**
     * The "Continue" card (Today, phase 2 of plan 3) and the reader it opens: the card is the shared bounds, the reader screen its
     * destination. Used with `sharedBoundsKey(SharedKeys.ContinueReading)`; no screen uses it yet.
     */
    const val ContinueReading = "continue-reading"

    /** The goal strip of the Today tab (a ring grows into "My goals"). */
    const val GoalStrip = "goal-strip"

    /** A card of the Today tab by its `TodayCardId.key`: for the cards that open a full screen other than the reader and the lesson. */
    fun todayCard(key: String) = "today-card-$key"
}
