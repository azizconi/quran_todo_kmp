package tj.app.quran_todo.ui.features

/**
 * The short looping picture of a feature that its intro shows on top (the owner, 2026-12-03: the intro must show the feature, not tell
 * it). The scenes are drawn natively on both platforms with the update demos' kit (`DemoKit`): no words inside, real Arabic only, a
 * finger dot for the taps. [durationMs] is one loop, [posterT] the still frame under reduced motion.
 */
enum class FeatureDemo(val feature: FeatureId, val durationMs: Int, val posterT: Float) {
    /** Night, a crescent; the ayah lines light one by one and the rakat dots fill in pairs. */
    TARAWIH(FeatureId.TARAWIH, 4600, 0.62f),

    /** A mushaf page of hidden lines; a voice wave, and the lines open one by one as they are read. */
    MEMORY_MODE(FeatureId.MEMORY_MODE, 4600, 0.66f),

    /** Three bars (new, recent, review) fill one after another and get their checks. */
    LESSON(FeatureId.LESSON, 4400, 0.78f),

    /** An arc of days; the finger moves the pace and the finish marker slides along the arc. */
    PLAN(FeatureId.PLAN, 4400, 0.56f),

    /** Lines of text; a mic wave, and the lit line follows the reading down the page. */
    FOLLOW(FeatureId.FOLLOW, 4200, 0.50f),

    /** A list of reciters; the finger picks one, play, the word highlight walks with the sound. */
    RECITERS(FeatureId.RECITERS, 4400, 0.60f),

    /** An Arabic line whose letters take the tajweed colours one rule after another. */
    TAJWEED(FeatureId.TAJWEED, 4200, 0.70f),

    /** An ayah is tapped; a sheet of explanation rises under it. */
    TAFSIR(FeatureId.TAFSIR, 4200, 0.62f),

    /** A sheet whose bars rise; the share button is pressed. */
    REPORT(FeatureId.REPORT, 4200, 0.58f),

    /** One calligraphy word on a card that becomes the lock screen. */
    WALLPAPER(FeatureId.WALLPAPER, 4400, 0.70f),

    /** Ayah cards with their meaning; the finger swipes and the next one slides up. */
    MEANINGS(FeatureId.MEANINGS, 4200, 0.40f),

    /** Two similar lines, one word differs; the finger taps the right one and a check pops. */
    QUIZ(FeatureId.QUIZ, 4200, 0.74f),
    ;

    companion object {
        fun of(id: FeatureId): FeatureDemo? = entries.firstOrNull { it.feature == id }
    }
}
