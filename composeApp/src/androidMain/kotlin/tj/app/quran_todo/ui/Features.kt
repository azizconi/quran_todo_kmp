package tj.app.quran_todo.ui

/**
 * Switches for parts of the Android interface that are hidden, not deleted. They are `const val`, so R8 drops the code behind
 * a `false` flag. Room tables, the backup format and the saved values stay as they are: turning a flag on brings the feature back.
 * Used by the Android interface only (androidMain); iOS has its own screens.
 */
object Features {
    /**
     * The reading plan (khatm) and Ramadan ("Juz of the night"). Off: no khatm or Ramadan card and no quiet "Reading plan" row on the
     * Lesson tab, nothing leads to `Dest.Khatm`. The route, the logic and the data stay.
     */
    const val READING_PLAN = true

    /**
     * The choice of the ayah card style (classic / compact). Off: the choice is not shown. The Android interface has no such row today
     * (it lives in the legacy common settings screen that only iOS uses), so this flag guards the row if it comes back; the saved value
     * stays in `ThemeStorage` and in the backup.
     */
    const val AYAH_CARD_STYLE = false

    /**
     * The drill of the hard ayahs (`Dest.HardDrill`) from the lesson summary ("Hard places · N"). Off: the summary offers "Check
     * yourself" and "To home" only. The one entrance that stays is the "Hard places" block of the progress screen. The route, the logic
     * and the data stay.
     */
    const val HARD_DRILL_FROM_LESSON = false
}
