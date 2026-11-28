import ComposeApp
import Observation
import SwiftUI

/// The shared Kotlin copy (every string of the UI layer) in the current language, as an `@Observable`.
///
/// ```swift
/// @Environment(Copy.self) private var copy
/// Text(copy.home.lessonTitle)          // HomeCopy
/// Text(copy.tabs.tabLesson)            // TabsCopy
/// Text(copy.today.title)               // TodayCopy (the Today tab, goals, edit mode)
/// ```
/// Reading `copy.home` reads `language` first, so a view that uses it is redrawn when the language changes. Each copy object is built
/// once per language and cached. Add an accessor here when a screen needs another `*Copy` (the list is `IosCopy`).
@MainActor
@Observable
final class Copy {
    private(set) var language: AppLanguage

    @ObservationIgnored private var cache: [String: Any] = [:]

    init(language: AppLanguage) { self.language = language }

    func set(language: AppLanguage) {
        guard language != self.language else { return }
        self.language = language
    }

    private func cached<T>(_ key: String, _ make: () -> T) -> T {
        let full = "\(language.name)/\(key)"
        if let hit = cache[full] as? T { return hit }
        let value = make()
        cache[full] = value
        return value
    }

    var home: HomeCopy { cached("home") { IosCopy.shared.homeCopy() } }
    var tabs: TabsCopy { cached("tabs") { IosCopy.shared.tabsCopy() } }
    var today: TodayCopy { cached("today") { IosCopy.shared.todayCopy() } }
    var plan: PlanCopy { cached("plan") { IosCopy.shared.planCopy() } }
    var progress: ProgressCopy { cached("progress") { IosCopy.shared.progressCopy() } }
    var onboarding: OnboardingCopy { cached("onboarding") { IosCopy.shared.onboardingCopy() } }
    /// Phase 5: the words of the empty, offline and error states, the bar of "Undo" and the loading line.
    var state: StateCopy { cached("state") { IosCopy.shared.stateCopy() } }
    /// Phase 5: the card "Share an ayah".
    var shareCard: ShareCardCopy { cached("shareCard") { IosCopy.shared.shareCardCopy() } }
    /// Phase 5: the welcome for people who updated.
    var updateWelcome: UpdateWelcomeCopy { cached("updateWelcome") { IosCopy.shared.updateWelcomeCopy() } }
    /// Phase 5: the line about the anonymous statistics (the switch is off by default).
    var consent: ConsentCopy { cached("consent") { IosCopy.shared.consentCopy() } }
    var whatsNew: WhatsNewCopy { cached("whatsNew") { IosCopy.shared.whatsNewCopy() } }
    var welcomeBack: WelcomeBackCopy { cached("welcomeBack") { IosCopy.shared.welcomeBackCopy() } }
    var mushaf: MushafCopy { cached("mushaf") { IosCopy.shared.mushafCopy() } }
    var quiz: QuizCopy { cached("quiz") { IosCopy.shared.quizCopy() } }
    var pause: PauseCopy { cached("pause") { IosCopy.shared.pauseCopy() } }
    var trust: TrustCopy { cached("trust") { IosCopy.shared.trustCopy() } }
    var lessonCard: LessonCardCopy { cached("lessonCard") { IosCopy.shared.lessonCardCopy() } }
    var listen: ListenCopy { cached("listen") { IosCopy.shared.listenCopy() } }
    var a11y: A11yCopy { cached("a11y") { IosCopy.shared.a11yCopy() } }
    var feed: FeedCopy { cached("feed") { IosCopy.shared.feedCopy() } }
    /// Stage 3: the views of «Aa», the scrubber, the player, the ayah sheet, «Листать» and the bookmarks.
    var reading: ReadingCopy { cached("reading") { IosCopy.shared.readingCopy() } }
    var khatm: KhatmCopy { cached("khatm") { IosCopy.shared.khatmCopy() } }
    var season: SeasonUiCopy { cached("season") { IosCopy.shared.seasonUiCopy() } }
    /// iOS text under "Transfer and backup" (the shared footnote talks about Android).
    var transferFootnote: String { cached("transferFootnote") { IosCopy.shared.transferFootnoteIos() } }
}
