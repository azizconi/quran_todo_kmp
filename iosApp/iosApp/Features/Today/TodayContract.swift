import ComposeApp
import Foundation

/// Everything the Today screen and "My goals" ask the shell to do (phase 2, package K, FROZEN: names and types do not change). It mirrors
/// `TodayActions.kt` of the Android app. The screens (I1) call only these closures, the Kotlin view models and the existing views; they
/// never touch `Router`. The shell (I2) builds one instance in `MainTabs` and maps each closure to a route, a cover or a tab.
struct TodayActions {
    /// "Continue reading": the reader (or the mushaf, by the reading mode) at the place of the `ContinueUi`; a fresh one starts at Al-Fatihah.
    /// `zoomID` is the id of the card (`QhZoomID.continueReading`) the reader zooms out of; nil: a plain push (reduced motion).
    var openReader: (_ place: ContinueUi, _ zoomID: String?) -> Void = { _, _ in }
    /// Today's lesson, as a full-screen cover over the home tab. `zoomSource` is the id of the lesson card the cover zooms out of.
    var openLesson: (_ zoomSource: String?) -> Void = { _ in }
    /// The pushed "Memorize" screen (`Route.memorize`).
    var openMemorize: () -> Void = {}
    /// "My plan" (`Route.plan`).
    var openPlan: () -> Void = {}
    /// "Progress" (`Route.progress`).
    var openProgress: () -> Void = {}
    /// "Browse the meanings": the feed from `surah:ayah`, or from where it stopped when both are 0.
    var openFeed: (_ surah: Int, _ ayah: Int) -> Void = { _, _ in }
    /// The ayah of the day: the ayah sheet (meaning and tafsir) at that ayah.
    var openDayAyah: (_ surah: Int, _ ayah: Int) -> Void = { _, _ in }
    /// The reading plan (`Route.khatm(pickTarget: false)`).
    var openKhatm: () -> Void = {}
    /// The reading plan with the sheet of a new end date open (the card of an overdue plan).
    var openKhatmPicker: () -> Void = {}
    /// The mushaf at `page` (the khatm card opens the page of today's portion).
    var openMushaf: (_ page: Int) -> Void = { _ in }
    /// "My notes".
    var openNotes: () -> Void = {}
    /// The action of the season card (Ramadan hub, nights, lesson, reader, summary); the shell maps it.
    var openSeason: (_ card: SeasonCard) -> Void = { _ in }
    /// The button of a banner: a `quranhifz://` link (the router) or an `https://` page (the browser).
    var openLink: (_ url: URL) -> Void = { _ in }
    /// "My surahs" (`Route.mySurahs`): the card "Learning N · Learned M".
    var openMySurahs: () -> Void = {}
    /// "Listen to the old" (the sheet of the old passages): the review card after the lesson.
    var openListenOld: () -> Void = {}
    /// "Hard ayahs" (the drill): the review card with difficult ayahs.
    var openHardDrill: () -> Void = {}
    /// "My goals and screen" (`Route.myGoals`); the strip, the empty state and the "My goals" links of the screen use it.
    var openMyGoals: () -> Void = {}
    /// The person switched the Today tab on or off (the screen already wrote it through `TodayViewModel.setTodayTabVisible`): the shell
    /// moves to the Quran tab when it was hidden.
    var todayTabVisibleChanged: (_ visible: Bool) -> Void = { _ in }

    /// Does nothing: previews.
    static let none = TodayActions()
}
