package tj.app.quran_todo.ui.today

import androidx.compose.runtime.Immutable
import tj.app.quran_todo.season.SeasonCard
import tj.app.quran_todo.ui.home.ContinueUi

/**
 * Everything the Today screen and "My goals" ask the shell to do (package K, FROZEN: the names and types do not change). The screens
 * (A1) call only these lambdas, the view models and the existing views; they never touch the `NavController`. The shell (A2) builds one
 * instance in `MainTabs` and maps each lambda to a destination or a tab.
 */
@Immutable
data class TodayActions(
    /** "Continue reading": opens the reader (or the mushaf, by the reading mode) at the place of [ContinueUi]; a fresh one starts at Al-Fatihah. */
    val openReader: (ContinueUi) -> Unit = {},
    /** Today's lesson, over the home tab (the lesson screen grows out of the lesson card: `SharedKeys.LessonCard`). */
    val openLesson: () -> Unit = {},
    /** The pushed "Memorize" screen (`Dest.Memorize`). */
    val openMemorize: () -> Unit = {},
    /** "My plan" (`Dest.Plan`). */
    val openPlan: () -> Unit = {},
    /** "Progress" (`Dest.Progress`). */
    val openProgress: () -> Unit = {},
    /** "Browse the meanings": the feed from [surah]:[ayah], or from where it stopped when both are 0. */
    val openFeed: (surah: Int, ayah: Int) -> Unit = { _, _ -> },
    /** The sheet of the ayah of the day with its meaning and tafsir; the shell opens the reader or the tafsir at that ayah. */
    val openDayAyah: (surah: Int, ayah: Int) -> Unit = { _, _ -> },
    /** The reading plan (`Dest.Khatm`). */
    val openKhatm: () -> Unit = {},
    /** The reading plan with the sheet of a new end date open (the card of an overdue plan). */
    val openKhatmPicker: () -> Unit = {},
    /** The mushaf at [page] (the khatm card opens the page of today's portion). */
    val openMushaf: (page: Int) -> Unit = {},
    /** "My notes" (`Dest.Notes`). */
    val openNotes: () -> Unit = {},
    /** The action of the season card ([SeasonCard.action]: Ramadan hub, nights, lesson, reader, summary); the shell maps it. */
    val openSeason: (SeasonCard) -> Unit = {},
    /** "My surahs" (`Dest.MySurahs`): the card "Learning N · Learned M". */
    val openMySurahs: () -> Unit = {},
    /** "Listen to the old" (`ListenOldSheet`): the review card after the lesson. */
    val openListenOld: () -> Unit = {},
    /** "Hard ayahs" (`Dest.HardDrill`): the review card with difficult ayahs. */
    val openHardDrill: () -> Unit = {},
    /** "My goals and screen" (`Dest.MyGoals`): the strip, the empty state and the "My goals" links of the screen use it. */
    val openMyGoals: () -> Unit = {},
    /**
     * The person switched the Today tab on or off (the screen already wrote it through `TodayViewModel.setTodayTabVisible`): the shell
     * moves to the Quran tab when it was hidden.
     */
    val todayTabVisibleChanged: (visible: Boolean) -> Unit = {},
) {
    companion object {
        /** Does nothing: previews and tests. */
        val None = TodayActions()
    }
}
