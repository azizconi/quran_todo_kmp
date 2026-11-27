import ComposeApp
import Observation
import SwiftUI

// MARK: - Tabs and routes

/// The four tabs of the app (`MainTab` of Kotlin, same order).
enum AppTab: Int, CaseIterable, Hashable {
    case quran, lesson, progress, settings

    var kotlin: MainTab { MainTab.allCases[rawValue] }
    var screenName: String { kotlin.screenName }
}

/// Every destination that can sit on a tab's navigation stack (`Dest` of Kotlin, without Onboarding / Home / Progress / Catalog).
/// A `Hashable` Swift value so `NavigationStack(path:)` can hold it; `dest` gives the Kotlin `Dest` for the view-model factories.
enum Route: Hashable {
    case reader(surah: Int, ayah: Int?, origin: String, hifz: Bool, rangeStart: Int?, rangeEnd: Int?)
    case mushaf(page: Int, ayahKey: String?)
    case lesson
    case plan
    case quiz
    case tellApart(surah: Int, ayah: Int)
    case khatm(pickTarget: Bool)
    case ramadan
    case ramadanNights
    case ramadanSummary
    case khatmByPrayers
    case progressDetails
    case notes
    case settings
    case downloads
    case hardDrill
    case privacy
    case sources
    case tafsir(surah: Int, ayah: Int, tafsirId: String?)
    case features
    case textSize

    /// The text reader on [surah] with the usual optional arguments. Use `Router.openReader` to honour the mode "Pages".
    static func reader(_ surah: Int, ayah: Int? = nil, origin: String = "list", hifz: Bool = false,
                       rangeStart: Int? = nil, rangeEnd: Int? = nil) -> Route {
        .reader(surah: surah, ayah: ayah, origin: origin, hifz: hifz, rangeStart: rangeStart, rangeEnd: rangeEnd)
    }

    /// Name for analytics (`AppTelemetry.logScreen`).
    var screenName: String {
        switch self {
        case .reader: return "reader"
        case .mushaf: return "mushaf"
        case .lesson: return "lesson"
        case .plan: return "plan"
        case .quiz: return "quiz"
        case .tellApart: return "tell_apart"
        case .khatm: return "khatm"
        case .ramadan: return "ramadan"
        case .ramadanNights: return "ramadan_nights"
        case .ramadanSummary: return "ramadan_summary"
        case .khatmByPrayers: return "khatm_by_prayers"
        case .progressDetails: return "progress_details"
        case .notes: return "notes"
        case .settings: return "settings"
        case .downloads: return "downloads"
        case .hardDrill: return "hard_drill"
        case .privacy: return "privacy"
        case .sources: return "sources"
        case .tafsir: return "tafsir"
        case .features: return "features"
        case .textSize: return "text_size"
        }
    }

    /// The Kotlin destination, for `IosUi.shared.reader(route:)`, `mushaf(route:)`, `tafsir(route:)`.
    var dest: Dest {
        switch self {
        case let .reader(surah, ayah, origin, hifz, start, end):
            return DestReader(surah: Int32(surah), ayah: ayah.map { KotlinInt(int: Int32($0)) }, origin: origin, hifz: hifz,
                               rangeStart: start.map { KotlinInt(int: Int32($0)) }, rangeEnd: end.map { KotlinInt(int: Int32($0)) })
        case let .mushaf(page, key): return DestMushaf(page: Int32(page), ayahKey: key)
        case .lesson: return DestLesson.shared
        case .plan: return DestPlan.shared
        case .quiz: return DestQuiz.shared
        case let .tellApart(surah, ayah): return DestTellApart(surah: Int32(surah), ayah: Int32(ayah))
        case let .khatm(pick): return DestKhatm(pickTarget: pick)
        case .ramadan: return DestRamadan.shared
        case .ramadanNights: return DestRamadanNights.shared
        case .ramadanSummary: return DestRamadanSummary.shared
        case .khatmByPrayers: return DestKhatmByPrayers.shared
        case .progressDetails: return DestProgressDetails.shared
        case .notes: return DestNotes.shared
        case .settings: return DestSettings.shared
        case .downloads: return DestDownloads.shared
        case .hardDrill: return DestHardDrill.shared
        case .privacy: return DestPrivacy.shared
        case .sources: return DestSources.shared
        case let .tafsir(surah, ayah, id): return DestTafsir(surah: Int32(surah), ayah: Int32(ayah), tafsirId: id)
        case .features: return DestFeatures.shared
        case .textSize: return DestTextSize.shared
        }
    }

    /// The route of a Kotlin destination (what `ReaderRouting.route` returns); nil for Home / Onboarding / Progress / Catalog.
    init?(dest: Dest) {
        switch dest {
        case let d as DestReader:
            self = .reader(surah: Int(d.surah), ayah: d.ayah.map { Int(truncating: $0) }, origin: d.origin, hifz: d.hifz,
                           rangeStart: d.rangeStart.map { Int(truncating: $0) }, rangeEnd: d.rangeEnd.map { Int(truncating: $0) })
        case let d as DestMushaf: self = .mushaf(page: Int(d.page), ayahKey: d.ayahKey)
        case is DestLesson: self = .lesson
        case is DestPlan: self = .plan
        case is DestQuiz: self = .quiz
        case let d as DestTellApart: self = .tellApart(surah: Int(d.surah), ayah: Int(d.ayah))
        case let d as DestKhatm: self = .khatm(pickTarget: d.pickTarget)
        case is DestRamadan: self = .ramadan
        case is DestRamadanNights: self = .ramadanNights
        case is DestRamadanSummary: self = .ramadanSummary
        case is DestKhatmByPrayers: self = .khatmByPrayers
        case is DestProgressDetails: self = .progressDetails
        case is DestNotes: self = .notes
        case is DestSettings: self = .settings
        case is DestDownloads: self = .downloads
        case is DestHardDrill: self = .hardDrill
        case is DestPrivacy: self = .privacy
        case is DestSources: self = .sources
        case let d as DestTafsir: self = .tafsir(surah: Int(d.surah), ayah: Int(d.ayah), tafsirId: d.tafsirId)
        case is DestFeatures: self = .features
        case is DestTextSize: self = .textSize
        default: return nil
        }
    }
}

// MARK: - The one place that maps a route to a screen

/// THE routing table. To plug a screen in, replace its `ComingSoon` line with the real view; nothing else needs to change.
/// Screens that need a view model create it themselves through `VMHolder` (see docs/redesign/ios/BRIDGE.md).
extension Route {
    @ViewBuilder
    func screen() -> some View {
        switch self {
        case .lesson: LessonScreen()
        case .reader: ReaderScreen(route: self)
        case .mushaf: MushafScreen(route: self)
        case .tafsir: TafsirScreen(route: self)
        case .plan: PlanScreen()
        case .quiz: QuizScreen(mode: .mixed)
        case let .tellApart(surah, ayah): QuizScreen(mode: .tellApart(surah: surah, ayah: ayah))
        case let .khatm(pick): KhatmScreen(pickTarget: pick)
        case .ramadan: RamadanHubScreen()
        case .ramadanNights: RamadanNightsScreen()
        case .ramadanSummary: RamadanSummaryScreen()
        case .khatmByPrayers: KhatmByPrayersScreen()
        case .progressDetails: AnalyticsScreen()
        case .notes: NotesScreen()
        case .hardDrill: DrillScreen()
        case .settings: SettingsScreen()
        case .downloads: DownloadsScreen()
        case .privacy: PrivacyScreen()
        case .sources: SourcesScreen()
        // UX26-E: replace these two lines with the real screens (the catalog of the features, the text size)
        case .features: ComingSoon(route: self, stage: "UX26-E")
        case .textSize: ComingSoon(route: self, stage: "UX26-E")
        }
    }

    /// The routes that hide the tab bar (the full-attention screens); every other pushed screen keeps it.
    var hidesTabBar: Bool {
        switch self {
        case .reader, .mushaf, .quiz, .tellApart, .hardDrill, .tafsir: return true
        default: return false
        }
    }

    /// The routes that live on the Settings tab's stack.
    var isSettingsRoute: Bool {
        switch self {
        case .settings, .downloads, .privacy, .sources, .notes, .features, .textSize: return true
        default: return false
        }
    }
}

/// The translation feed over the app (`router.feed`): `surah == nil` means "continue where the person stopped".
struct FeedRequest: Identifiable, Hashable {
    let id = UUID()
    let surah: Int?
    let ayah: Int?
    /// Open the surah and ayah picker first («Выбрать суру» on the card of the Quran tab).
    var pick: Bool = false
}

/// The reader on [surah]:[ayah] was opened to read along with the voice; package F consumes it (and sets it back to nil).
struct ReadAlongRequest: Hashable {
    let surah: Int
    let ayah: Int
}

/// A request to start a surah from an ayah on the mini player (`HomeModel.listen`).
struct ListenRequest: Equatable {
    let id = UUID()
    var surah: Int
    var ayah: Int
}

// MARK: - Router

/// Navigation state of the app: the selected tab, one `[Route]` stack per tab, the covers (lesson, feed, tarawih, wallpaper), deep links and
/// the replace-in-stack rules. Inject with `.environment(router)`; read with `@Environment(Router.self)`.
@MainActor
@Observable
final class Router {
    var selectedTab: AppTab = .quran
    var lessonPath: [Route] = []
    var quranPath: [Route] = []
    var progressPath: [Route] = []
    var settingsPath: [Route] = []
    /// The lesson is a full-screen cover over any tab (closing returns where it was opened); its own pushes (plan, quiz, reader...) go here.
    var showLesson = false
    var lessonSessionPath: [Route] = []
    /// The translation feed over the app; nil surah continues where the person stopped.
    var feed: FeedRequest?
    /// "Read along" of the reader (UX26-F consumes it).
    var pendingReadAlong: ReadAlongRequest?
    /// A link (reminder, widget) was opened in this launch: the "What's new" sheet waits for the next launch.
    var deepLinkedThisLaunch = false
    /// The screen "Wallpaper" over the app (the ayah sheet, `quranhifz://wallpaper/94/5`).
    var wallpaper: WallpaperRequest?
    /// "Taraweeh with me" over the app (`quranhifz://tarawih`, the Ramadan hub, the khatm screen).
    var showTarawih = false
    /// "Listen" of a widget (`quranhifz://listen/94/5`): the Quran tab starts the surah on the mini player when it sees this.
    var pendingListen: ListenRequest?

    /// The stack the person is on: the lesson's own while the cover is up, else the one of the selected tab.
    private var activePath: [Route] { showLesson ? lessonSessionPath : path(of: selectedTab) }
    var topRoute: Route? { activePath.last }
    var isAtHome: Bool { !showLesson && path(of: selectedTab).isEmpty }
    private var coverIsUp: Bool { showLesson || feed != nil || showTarawih || wallpaper != nil }

    /// Swallows a second push in the same instant (`navigateOnce`: a double tap).
    @ObservationIgnored private var lastPush = Date.distantPast

    func path(of tab: AppTab) -> [Route] {
        switch tab {
        case .lesson: return lessonPath
        case .quran: return quranPath
        case .progress: return progressPath
        case .settings: return settingsPath
        }
    }

    func setPath(_ path: [Route], of tab: AppTab) {
        switch tab {
        case .lesson: lessonPath = path
        case .quran: quranPath = path
        case .progress: progressPath = path
        case .settings: settingsPath = path
        }
    }

    func binding(for tab: AppTab) -> Binding<[Route]> {
        Binding(get: { self.path(of: tab) }, set: { self.setPath($0, of: tab) })
    }

    // -- The lesson cover ---------------------------------------------------------------------------------------------

    /// Opens the lesson over the current tab.
    func openLesson() {
        guard !showLesson else { return }
        lessonSessionPath = []
        showLesson = true
    }

    /// Closes the lesson cover: back to the tab it was opened over.
    func closeLesson() {
        showLesson = false
        lessonSessionPath = []
    }

    // -- Pushing ------------------------------------------------------------------------------------------------------

    /// Pushes [route] on the selected tab (or [tab]). A second push within 350 ms is ignored (double tap).
    /// `.lesson` opens the cover; `.settings` selects the Settings tab and pops it to its root; the other settings routes go to the Settings stack.
    func push(_ route: Route, in tab: AppTab? = nil) {
        let now = Date()
        guard now.timeIntervalSince(lastPush) > 0.35 else { return }
        lastPush = now
        if route == .lesson { openLesson(); return }
        if route == .settings { selectedTab = .settings; settingsPath = []; return }
        if showLesson, tab == nil {
            lessonSessionPath.append(route)
            return
        }
        let target = tab ?? (route.isSettingsRoute ? .settings : selectedTab)
        selectedTab = target
        setPath(path(of: target) + [route], of: target)
    }

    /// Opens the reader the way every entrance of the app does: `ReaderRouting.route` sends it to the pages when the mode is "Pages".
    /// [readAlong] leaves a `pendingReadAlong` for the reader to start the voice.
    func openReader(_ surah: Int, ayah: Int? = nil, origin: String, in tab: AppTab? = nil, readAlong: Bool = false) {
        let request = DestReader(surah: Int32(surah), ayah: ayah.map { KotlinInt(int: Int32($0)) }, origin: origin, hifz: false,
                                  rangeStart: nil, rangeEnd: nil)
        let routed = ReaderRouting.shared.route(dest: request, layout: IosUi.shared.uiPrefs.readerLayout.value,
                                                lastRead: IosUi.shared.uiPrefs.lastReadPosition.value)
        if readAlong { pendingReadAlong = ReadAlongRequest(surah: surah, ayah: ayah ?? 1) }
        push(Route(dest: routed) ?? .reader(surah, ayah: ayah, origin: origin), in: tab)
    }

    /// Replaces the top of the stack (Reader / Mushaf do this for "Go to", Text <-> Pages, "Open as text"). On the lesson cover the root
    /// is the lesson itself, so an empty session stack gets the route pushed instead.
    func replaceTop(with route: Route) {
        if showLesson {
            if lessonSessionPath.isEmpty { lessonSessionPath.append(route) } else { lessonSessionPath[lessonSessionPath.count - 1] = route }
            return
        }
        var path = path(of: selectedTab)
        if path.isEmpty { path.append(route) } else { path[path.count - 1] = route }
        setPath(path, of: selectedTab)
    }

    func pop() {
        if showLesson {
            if lessonSessionPath.isEmpty { closeLesson() } else { lessonSessionPath.removeLast() }
            return
        }
        var path = path(of: selectedTab)
        guard !path.isEmpty else { return }
        path.removeLast()
        setPath(path, of: selectedTab)
    }

    /// Lesson "To home": closes the lesson, drops everything above Home and selects the Quran tab (home).
    func goHome() {
        closeLesson()
        lessonPath = []
        quranPath = []
        selectedTab = .quran
    }

    func popToRoot(of tab: AppTab) { setPath([], of: tab) }

    // -- After onboarding, deep links ---------------------------------------------------------------------------------

    /// Where the onboarding leaves to (`Finished(exit)`): the first lesson over Home, Home (the Quran tab), or Al-Fatihah in the reader.
    func finishedOnboarding(_ exit: OnboardingExit) {
        lessonPath = []; quranPath = []; progressPath = []; settingsPath = []
        switch exit {
        // The tabs are created right after this; a cover or path set before they exist is dropped, so it waits for the tabs.
        case .lesson:
            selectedTab = .quran
            DispatchQueue.main.asyncAfter(deadline: .now() + 0.45) { self.openLesson() }
        case .reader:
            selectedTab = .quran
            DispatchQueue.main.asyncAfter(deadline: .now() + 0.45) { self.openReader(1, origin: "onboarding", in: .quran) }
        default:
            selectedTab = .quran
        }
    }

    /// Drops every stack and every cover: a link starts from a clean app (IA-4).
    private func resetNavigation() {
        lessonPath = []; quranPath = []; progressPath = []; settingsPath = []
        showLesson = false; lessonSessionPath = []
        feed = nil; showTarawih = false; wallpaper = nil
        lastPush = .distantPast
    }

    /// Sets [routes] as the stack of [tab] and selects it. A path set during launch (before the stacks exist) is dropped, so it is set
    /// once more after the tabs had time to appear.
    private func openStack(_ routes: [Route], in tab: AppTab) {
        selectedTab = tab
        setPath(routes, of: tab)
        DispatchQueue.main.asyncAfter(deadline: .now() + 0.6) { [self] in
            if path(of: tab).isEmpty && !routes.isEmpty && selectedTab == tab { setPath(routes, of: tab) }
        }
    }

    /// Every `quranhifz://` link (notifications, widgets, the catalog of the features): parsed by the shared `DeepLink` (the same one the
    /// Android activity asks), then mapped to a screen. Returns true when it was one of ours. A link first drops every stack and every cover.
    @discardableResult
    func open(url: URL) -> Bool {
        guard url.scheme == "quranhifz" else { return false }
        guard let target = DeepLink.shared.parse(url: url.absoluteString) else { return false }
        deepLinkedThisLaunch = true
        let hadCover = coverIsUp
        resetNavigation()
        // A cover that was up needs a moment to go away before the next one (or a push under it) is shown.
        if hadCover { DispatchQueue.main.asyncAfter(deadline: .now() + 0.5) { self.route(to: target) } } else { route(to: target) }
        return true
    }

    private func route(to target: DeepLinkTarget) {
        let surah = target.surah.map { Int(truncating: $0) }
        let ayah = target.ayah.map { Int(truncating: $0) }
        selectedTab = AppTab(rawValue: Int(target.tab.ordinal)) ?? .quran
        switch target.kind {
        case .quran, .progress, .settings: break
        case .lesson: openLesson()
        case .settingsText: openStack([.settings, .textSize], in: .settings)
        case .features: openStack([.settings, .features], in: .settings)
        case .downloads: openStack([.settings, .downloads], in: .settings)
        case .about: openStack([.settings, .privacy], in: .settings)
        case .sources: openStack([.settings, .sources], in: .settings)
        case .notes: openStack([.settings, .notes], in: .settings)
        case .plan: openStack([.plan], in: .lesson)
        case .khatm: openStack([.khatm(pickTarget: false)], in: .lesson)
        case .quiz: openStack([.quiz], in: .lesson)
        // The hub stays underneath, so back from a sub-screen lands on it.
        case .ramadan: openStack([.ramadan], in: .lesson)
        case .ramadanNights: openStack([.ramadan, .ramadanNights], in: .lesson)
        case .ramadanPrayers: openStack([.ramadan, .khatmByPrayers], in: .lesson)
        case .ramadanSummary: openStack([.ramadan, .ramadanSummary], in: .lesson)
        case .season: break
        case .tarawih: showTarawih = true
        case .drill: openStack([.hardDrill], in: .progress)
        case .analytics: openStack([.progressDetails], in: .progress)
        case .feed: feed = FeedRequest(surah: surah, ayah: ayah)
        case .wallpaper: if let surah { wallpaper = WallpaperRequest(surah: surah, ayah: ayah ?? 1) }
        case .listen:
            // The widget's "Listen": the Quran tab at home, and the surah starts on the mini player (back from the reader lands here too).
            if let surah { pendingListen = ListenRequest(surah: surah, ayah: ayah ?? 1) }
        case .reader: if let surah { openReader(surah, ayah: ayah, origin: "reminder", in: .quran) }
        case .follow: if let surah { openReader(surah, ayah: ayah, origin: "follow", in: .quran, readAlong: true) }
        case .mushaf: if let page = target.page { openStack([.mushaf(page: Int(truncating: page), ayahKey: nil)], in: .quran) }
        case .tafsir: if let surah, let ayah { openStack([.tafsir(surah: surah, ayah: ayah, tafsirId: nil)], in: .quran) }
        }
    }
}
