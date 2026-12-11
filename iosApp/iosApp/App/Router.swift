import ComposeApp
import Observation
import SwiftUI

// MARK: - Tabs and routes

/// The three tabs of the app, mapped BY NAME to the Kotlin `TabId` (never by position: the order on the bar is the person's choice).
enum AppTab: String, CaseIterable, Hashable {
    case today, quran, settings

    var kotlin: TabId {
        switch self {
        case .today: return .today
        case .quran: return .quran
        case .settings: return .settings
        }
    }

    init(_ id: TabId) {
        switch id {
        case .today: self = .today
        case .settings: self = .settings
        default: self = .quran
        }
    }

    var screenName: String { kotlin.screenName }
}

/// Every destination that can sit on a tab's navigation stack (`Dest` of Kotlin, without Onboarding / Home / Progress / Catalog).
/// A `Hashable` Swift value so `NavigationStack(path:)` can hold it; `dest` gives the Kotlin `Dest` for the view-model factories.
enum Route: Hashable {
    case reader(surah: Int, ayah: Int?, origin: String, hifz: Bool, rangeStart: Int?, rangeEnd: Int?, withTranslation: Bool = false)
    case mushaf(page: Int, ayahKey: String?)
    case lesson
    /// «Заучивание»: the lesson world as a pushed screen (phase 2).
    case memorize
    /// The Progress screen as a route (pushed from «Заучивание»).
    case progress
    /// «Мои цели и экран» (the first row of Settings).
    case myGoals
    /// «Мои суры» (phase 4): the surahs being learned and the learned ones; `quranhifz://memorize/surahs`.
    case mySurahs
    case plan
    case quiz
    case tellApart(surah: Int, ayah: Int)
    case khatm(pickTarget: Bool)
    case ramadan
    case ramadanNights
    case ramadanSummary
    case khatmByPrayers
    case notes
    case settings
    case downloads
    case hardDrill
    case privacy
    case sources
    case tafsir(surah: Int, ayah: Int, tafsirId: String?)
    case textSize
    /// «Закладки» (stage 3): the bookmarked ayahs; `quranhifz://bookmarks`.
    case bookmarks
    /// A sub-screen of Settings (Goals aside): reading, text and look, reminders, data, about.
    case settingsPage(SettingsPage)

    /// The text reader on [surah] with the usual optional arguments. Use `Router.openReader` to honour the mode "Pages".
    static func reader(_ surah: Int, ayah: Int? = nil, origin: String = "list", hifz: Bool = false,
                       rangeStart: Int? = nil, rangeEnd: Int? = nil, withTranslation: Bool = false) -> Route {
        .reader(surah: surah, ayah: ayah, origin: origin, hifz: hifz, rangeStart: rangeStart, rangeEnd: rangeEnd,
                withTranslation: withTranslation)
    }

    /// Name for analytics (`AppTelemetry.logScreen`).
    var screenName: String {
        switch self {
        case .reader: return "reader"
        case .mushaf: return "mushaf"
        case .lesson: return "lesson"
        case .memorize: return "memorize"
        case .progress: return "progress"
        case .myGoals: return "my_goals"
        case .mySurahs: return "my_surahs"
        case .plan: return "plan"
        case .quiz: return "quiz"
        case .tellApart: return "tell_apart"
        case .khatm: return "khatm"
        case .ramadan: return "ramadan"
        case .ramadanNights: return "ramadan_nights"
        case .ramadanSummary: return "ramadan_summary"
        case .khatmByPrayers: return "khatm_by_prayers"
        case .notes: return "notes"
        case .settings: return "settings"
        case .downloads: return "downloads"
        case .hardDrill: return "hard_drill"
        case .privacy: return "privacy"
        case .sources: return "sources"
        case .tafsir: return "tafsir"
        case .textSize: return "text_size"
        case .bookmarks: return "bookmarks"
        case let .settingsPage(page): return "settings_\(page.rawValue)"
        }
    }

    /// The Kotlin destination, for `IosUi.shared.reader(route:)`, `mushaf(route:)`, `tafsir(route:)`.
    var dest: Dest {
        switch self {
        case let .reader(surah, ayah, origin, hifz, start, end, withTranslation):
            return DestReader(surah: Int32(surah), ayah: ayah.map { KotlinInt(int: Int32($0)) }, origin: origin, hifz: hifz,
                               rangeStart: start.map { KotlinInt(int: Int32($0)) }, rangeEnd: end.map { KotlinInt(int: Int32($0)) },
                              withTranslation: withTranslation)
        case let .mushaf(page, key): return DestMushaf(page: Int32(page), ayahKey: key, memory: nil)
        case .lesson: return DestLesson.shared
        case .memorize: return DestMemorize.shared
        case .progress: return DestProgress.shared
        case .myGoals: return DestMyGoals.shared
        case .mySurahs: return DestMySurahs.shared
        case .plan: return DestPlan.shared
        case .quiz: return DestQuiz.shared
        case let .tellApart(surah, ayah): return DestTellApart(surah: Int32(surah), ayah: Int32(ayah))
        case let .khatm(pick): return DestKhatm(pickTarget: pick)
        case .ramadan: return DestRamadan.shared
        case .ramadanNights: return DestRamadanNights.shared
        case .ramadanSummary: return DestRamadanSummary.shared
        case .khatmByPrayers: return DestKhatmByPrayers.shared
        case .notes: return DestNotes.shared
        case .settings: return DestSettings.shared
        case .downloads: return DestDownloads.shared
        case .hardDrill: return DestHardDrill.shared
        case .privacy: return DestPrivacy.shared
        case .sources: return DestSources.shared
        case let .tafsir(surah, ayah, id): return DestTafsir(surah: Int32(surah), ayah: Int32(ayah), tafsirId: id)
        case .textSize: return DestTextSize.shared
        case .bookmarks: return DestBookmarks.shared
        case .settingsPage: return DestSettings.shared
        }
    }

    /// The route of a Kotlin destination (what `ReaderRouting.route` returns); nil for Home / Onboarding / Progress / Catalog.
    init?(dest: Dest) {
        switch dest {
        case let d as DestReader:
            self = .reader(surah: Int(d.surah), ayah: d.ayah.map { Int(truncating: $0) }, origin: d.origin, hifz: d.hifz,
                           rangeStart: d.rangeStart.map { Int(truncating: $0) }, rangeEnd: d.rangeEnd.map { Int(truncating: $0) }, withTranslation: d.withTranslation)
        case let d as DestMushaf: self = .mushaf(page: Int(d.page), ayahKey: d.ayahKey)
        case is DestLesson: self = .lesson
        case is DestMemorize: self = .memorize
        case is DestProgress: self = .progress
        case is DestMyGoals: self = .myGoals
        case is DestMySurahs: self = .mySurahs
        case is DestPlan: self = .plan
        case is DestQuiz: self = .quiz
        case let d as DestTellApart: self = .tellApart(surah: Int(d.surah), ayah: Int(d.ayah))
        case let d as DestKhatm: self = .khatm(pickTarget: d.pickTarget)
        case is DestRamadan: self = .ramadan
        case is DestRamadanNights: self = .ramadanNights
        case is DestRamadanSummary: self = .ramadanSummary
        case is DestKhatmByPrayers: self = .khatmByPrayers
        case is DestNotes: self = .notes
        case is DestSettings: self = .settings
        case is DestDownloads: self = .downloads
        case is DestHardDrill: self = .hardDrill
        case is DestPrivacy: self = .privacy
        case is DestSources: self = .sources
        case let d as DestTafsir: self = .tafsir(surah: Int(d.surah), ayah: Int(d.ayah), tafsirId: d.tafsirId)
        case is DestTextSize: self = .textSize
        case is DestBookmarks: self = .bookmarks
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
        case .memorize: MemorizeScreen()
        case .progress: ProgressRoot()
        case .myGoals: MyGoalsRouteScreen()
        case .mySurahs: MySurahsScreen()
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
        case .notes: NotesScreen()
        case .hardDrill: DrillScreen()
        case .settings: SettingsScreen()
        case .downloads: DownloadsScreen()
        case .privacy: PrivacyScreen()
        case .sources: SourcesScreen()
        case .textSize: TextSizeScreen()
        case .bookmarks: BookmarksScreen()
        case let .settingsPage(page): SettingsPageScreen(page: page)
        }
    }

    /// The routes that hide the tab bar (the full-attention screens); every other pushed screen keeps it.
    var hidesTabBar: Bool {
        switch self {
        case .reader, .mushaf, .quiz, .tellApart, .hardDrill, .tafsir, .textSize: return true
        default: return false
        }
    }

    /// A reader or mushaf page: in a wide window the Quran tab shows it in its detail pane.
    var isSurahScreen: Bool {
        switch self {
        case .reader, .mushaf: return true
        default: return false
        }
    }

    /// The pages the settings list opens: in a landscape window they show beside the list.
    var isSettingsDetail: Bool {
        switch self {
        case .settingsPage, .myGoals: return true
        default: return false
        }
    }

    /// The surah a reader / mushaf route is on (nil for the mushaf without an ayah), to mark its row in the list.
    var surahNumber: Int? {
        switch self {
        case let .reader(surah, _, _, _, _, _, _): return surah
        case let .mushaf(m): return m.ayahKey.flatMap { $0.split(separator: ":").first.flatMap { Int($0) } }
        default: return nil
        }
    }

    /// The routes that live on the Settings tab's stack.
    var isSettingsRoute: Bool {
        switch self {
        case .settings, .downloads, .privacy, .sources, .notes, .textSize, .settingsPage: return true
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

/// The passage of «По памяти» from the lesson: `from`...`last` in mushaf order.
struct MemoryLaunch: Hashable {
    let from: AyahRef
    let last: AyahRef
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
    var selectedTab: AppTab = .today
    var todayPath: [Route] = []
    var quranPath: [Route] = []
    var settingsPath: [Route] = []
    /// The id of the card each route zooms out of (set by `openReader(zoomID:)`); survives the Pages-mode reroute to `.mushaf`.
    var zoomSources: [String: String] = [:]
    /// The card «Листать» zooms out of (the Quran tab card); nil: the plain cover.
    var feedZoomSource: String?
    /// The card the lesson cover zooms out of; nil: a plain cover.
    var lessonZoomSource: String?
    /// The lesson is a full-screen cover over any tab (closing returns where it was opened); its own pushes (plan, quiz, reader...) go here.
    var showLesson = false
    var lessonSessionPath: [Route] = []
    /// The translation feed over the app; nil surah continues where the person stopped.
    var feed: FeedRequest?
    /// "Read along" of the reader (UX26-F consumes it).
    var pendingReadAlong: ReadAlongRequest?
    /// «По памяти» of the lesson card: the pages open on the passage and start the voice session on exactly its range.
    var pendingMemory: MemoryLaunch?
    /// A link (reminder, widget) was opened in this launch: the "What's new" sheet waits for the next launch.
    var deepLinkedThisLaunch = false
    /// The screen "Wallpaper" over the app (the ayah sheet, `quranhifz://wallpaper/94/5`).
    var wallpaper: WallpaperRequest?
    /// "Taraweeh with me" over the app (`quranhifz://tarawih`, the Ramadan hub, the khatm screen).
    var showTarawih = false
    /// `quranhifz://paywall` (a banner): the Hifz+ paywall as a cover (MainTabs).
    var showPaywall = false
    /// "Listen" of a widget (`quranhifz://listen/94/5`): the Quran tab starts the surah on the mini player when it sees this.
    var pendingListen: ListenRequest?

    // -- Wide windows (iPad): list-detail ----------------------------------------------------------------------------
    /// The surah shown in the detail pane of the Quran tab (reader or mushaf route). Kept here, not in a view, so a rotation or a
    /// Split View resize never loses it.
    var quranDetail: Route?
    /// Portrait wide: the surah list is slid in over the detail.
    var showSurahList = false
    /// The page shown beside the settings list (landscape).
    var settingsDetail: Route?
    /// Set by the shell from the window: the Quran tab / the Settings tab show a list-detail, so a surah or a settings page is
    /// put in the detail pane instead of being pushed.
    @ObservationIgnored var splitQuran = false
    @ObservationIgnored var splitSettings = false

    /// The stack the person is on: the lesson's own while the cover is up, else the one of the selected tab.
    private var activePath: [Route] { showLesson ? lessonSessionPath : path(of: selectedTab) }
    var topRoute: Route? { activePath.last }
    /// Which tabs are on the bar and their order (the settings of the Today tab).
    var tabConfig: TabConfig { IosUi.shared.todayPrefs.settings.value.tabs }
    /// The first tab of the bar: where the app opens and where "home" links land.
    var homeTab: AppTab { AppTab(tabConfig.launchTab()) }
    private var coverIsUp: Bool { showLesson || feed != nil || showTarawih || showPaywall || wallpaper != nil }

    /// Swallows a second push in the same instant (`navigateOnce`: a double tap).
    @ObservationIgnored private var lastPush = Date.distantPast

    func path(of tab: AppTab) -> [Route] {
        switch tab {
        case .today: return todayPath
        case .quran: return quranPath
        case .settings: return settingsPath
        }
    }

    func setPath(_ path: [Route], of tab: AppTab) {
        reportSurahOpened(old: self.path(of: tab), new: path)
        // A stack that shrinks is a way back: the back button, the edge swipe, or `pop()`.
        if path.count < self.path(of: tab).count { Track.gesture("back", "nav") }
        switch tab {
        case .today: todayPath = path
        case .quran: quranPath = path
        case .settings: settingsPath = path.filter { $0 != .settings }
        }
    }

    /// The way the next reader/mushaf was asked for (`surah_opened.source`); set by the entrance, used once by `reportSurahOpened`.
    private var pendingSource: String?
    private var linkSource = "deep_link"

    /// `surah_opened`: a reader or a mushaf page came on top of a stack (pushed or replaced; going back to one does not count).
    private func reportSurahOpened(old: [Route], new: [Route]) {
        guard let top = new.last, new.count >= old.count, top != old.last else { return }
        let surah: Int
        let mode: String
        var origin = "goto"
        switch top {
        case let .reader(s, _, o, _, _, _, _): surah = s; mode = "list"; origin = o
        case let .mushaf(page, key):
            if let key, let first = key.split(separator: ":").first, let s = Int(first) { surah = s }
            else { surah = Int(MushafPages.shared.firstAyahOf(page: Int32(page)).surah) }
            mode = "mushaf"
        default: return
        }
        let source = pendingSource ?? Router.surahSource(origin: origin)
        pendingSource = nil
        Track.surahOpened(surah, source: source, readingMode: mode)
    }

    /// The origin words of the entrances (`openReader(origin:)`) as the words of `surah_opened.source`.
    static func surahSource(origin: String) -> String {
        switch origin {
        case "list", "map", "onboarding", "my_surahs": return "surah_list"
        case "search": return "search"
        case "hero", "next", "player": return "continue"
        case "follow", "reminder": return "notification"
        case "season", "nights": return "today"
        case "pages", "similar", "quiz": return "goto"
        case "bookmarks": return "bookmark"
        default: return origin
        }
    }

    func binding(for tab: AppTab) -> Binding<[Route]> {
        Binding(get: { self.path(of: tab) }, set: { self.setPath($0, of: tab) })
    }

    // -- The lesson cover ---------------------------------------------------------------------------------------------

    /// Opens the lesson over the current tab. [zoomSource] is the card it zooms out of (the Today card, the Quran strip).
    func openLesson(zoomSource: String? = nil) {
        guard !showLesson else { return }
        lessonZoomSource = zoomSource
        lessonSessionPath = []
        showLesson = true
    }

    /// Closes the lesson cover: back to the tab it was opened over.
    func closeLesson() {
        showLesson = false
        lessonSessionPath = []
        lessonZoomSource = nil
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
        if target == .quran, splitQuran, route.isSurahScreen { selectedTab = .quran; setQuranDetail(route, report: true); return }
        if target == .settings, splitSettings, route.isSettingsDetail { selectedTab = .settings; settingsDetail = route; return }
        selectedTab = target
        setPath(path(of: target) + [route], of: target)
    }

    /// Opens the reader the way every entrance of the app does: `ReaderRouting.route` sends it to the pages when the mode is "Pages".
    /// [readAlong] leaves a `pendingReadAlong` for the reader to start the voice.
    /// [zoomID] is the card the reader zooms out of; it is remembered for the routed screen, so it also holds when the mode "Pages" sends
    /// the reader to the mushaf.
    /// [withTranslation] is for entrances that show the translation of an ayah (its notification, the translation search): the text reader
    /// opens with the translation for this visit even in the mode "Pages", and the saved view is not changed.
    func openReader(_ surah: Int, ayah: Int? = nil, origin: String, in tab: AppTab? = nil, readAlong: Bool = false, zoomID: String? = nil,
                    withTranslation: Bool = false) {
        let request = DestReader(surah: Int32(surah), ayah: ayah.map { KotlinInt(int: Int32($0)) }, origin: origin, hifz: false,
                                  rangeStart: nil, rangeEnd: nil, withTranslation: withTranslation)
        let routed = ReaderRouting.shared.route(dest: request, layout: IosUi.shared.uiPrefs.readerLayout.value,
                                                lastRead: IosUi.shared.uiPrefs.lastReadPosition.value)
        if readAlong { pendingReadAlong = ReadAlongRequest(surah: surah, ayah: ayah ?? 1) }
        let route = Route(dest: routed) ?? .reader(surah, ayah: ayah, origin: origin, withTranslation: withTranslation)
        // Keyed by the stable key of the destination (not the whole route), so a route that was rebuilt still finds its card; the entry
        // goes when the same screen is opened without a card, and old ones only when no stack holds their screen any more.
        if let key = route.zoomKey {
            if let zoomID { zoomSources[key] = zoomID } else { zoomSources[key] = nil }
            if zoomSources.count > 24 {
                let live = Set((todayPath + quranPath + settingsPath + lessonSessionPath).compactMap { $0.zoomKey } + [key])
                zoomSources = zoomSources.filter { live.contains($0.key) }
            }
        }
        push(route, in: tab)
    }

    /// Puts a surah in the detail pane of the Quran tab (no push). [report] counts it as an opened surah.
    func setQuranDetail(_ route: Route, report: Bool) {
        if report { reportSurahOpened(old: quranDetail.map { [$0] } ?? [], new: [route]) }
        quranDetail = route
        showSurahList = false
    }

    /// The first surah of the detail pane: the reading place, or Al-Fatiha. Not counted as an opened surah.
    func selectQuranDetail(_ surah: Int, ayah: Int?) {
        let request = DestReader(surah: Int32(surah), ayah: ayah.map { KotlinInt(int: Int32($0)) }, origin: "list", hifz: false,
                                  rangeStart: nil, rangeEnd: nil, withTranslation: false)
        let routed = ReaderRouting.shared.route(dest: request, layout: IosUi.shared.uiPrefs.readerLayout.value,
                                                lastRead: IosUi.shared.uiPrefs.lastReadPosition.value)
        setQuranDetail(Route(dest: routed) ?? .reader(surah, ayah: ayah, origin: "list"), report: false)
    }

    /// The next surah from the end of one (the card «Следующая сура»): pushed without the push animation (the screen has already played
    /// its own hand-over), so Back returns to the surah before it.
    /// [withTranslation] keeps a visit that reads with the translation going on in the next surah.
    func continueReader(_ surah: Int, origin: String, withTranslation: Bool = false) {
        let request = DestReader(surah: Int32(surah), ayah: nil, origin: origin, hifz: false, rangeStart: nil, rangeEnd: nil,
                                 withTranslation: withTranslation)
        let routed = ReaderRouting.shared.route(dest: request, layout: IosUi.shared.uiPrefs.readerLayout.value,
                                                lastRead: IosUi.shared.uiPrefs.lastReadPosition.value)
        let route = Route(dest: routed) ?? .reader(surah, ayah: nil, origin: origin, withTranslation: withTranslation)
        var quiet = Transaction()
        quiet.disablesAnimations = true
        withTransaction(quiet) { push(route) }
    }

    /// «Листать» over the app at [surah]:[ayah] (both nil: continue from the one shared reading place). The reader, the ayah sheet
    /// («Листать отсюда») and the player call this; it is the same cover as `quranhifz://scroll/S/A`.
    func openScroll(surah: Int? = nil, ayah: Int? = nil) {
        // The card of the Quran tab is the only source: the other entrances (reader, link, player, Today) get the plain cover.
        feedZoomSource = (surah == nil && selectedTab == .quran && !QhMotion.reduced) ? QhQuranZoom.scroll : nil
        feed = FeedRequest(surah: surah, ayah: surah == nil ? nil : ayah)
    }

    /// The list «Закладки» (pushed on the selected tab; a second tap within 350 ms is swallowed by `push`).
    func openBookmarks(in tab: AppTab? = nil) { push(.bookmarks, in: tab) }

    /// The reader on a bookmark / a place the way the Quran tab opens it: the shared place, `ReaderRouting` decides text or pages.
    /// `withTranslation`: the row of the list shows the translation of the ayah, so the reader opens with it for this visit, in the
    /// mode "Pages" too (owner decision 2026-12-08); nothing is saved.
    func openReadingPlace(_ surah: Int, _ ayah: Int, origin: String = "bookmarks", withTranslation: Bool = false) {
        openReader(surah, ayah: ayah, origin: origin, withTranslation: withTranslation)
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
            if lessonSessionPath.isEmpty { Track.gesture("back", "nav"); closeLesson() } else { lessonSessionPath.removeLast() }
            return
        }
        var path = path(of: selectedTab)
        guard !path.isEmpty else { return }
        path.removeLast()
        setPath(path, of: selectedTab)
    }

    /// Lesson "To home": closes the lesson, drops everything above Home and selects the home tab (the first on the bar).
    func goHome() {
        closeLesson()
        todayPath = []
        quranPath = []
        selectedTab = homeTab
    }

    /// The Today tab was switched off: the app moves to the Quran tab (its stack is dropped with it).
    func todayTabHidden() {
        todayPath = []
        if selectedTab == .today { selectedTab = .quran }
    }

    /// The tabs changed (Today shown or hidden): a selection that left the bar falls back to the Quran.
    func settleTabs(_ order: [AppTab]) {
        if !order.contains(selectedTab) { selectedTab = .quran }
    }

    // -- After onboarding, deep links ---------------------------------------------------------------------------------

    /// Where the onboarding leaves to (`Finished(exit)`): the first lesson over Home, Home (the Quran tab), or Al-Fatihah in the reader.
    func finishedOnboarding(_ exit: OnboardingExit) {
        todayPath = []; quranPath = []; settingsPath = []
        selectedTab = homeTab
        switch exit {
        // The tabs are created right after this; a cover or path set before they exist is dropped, so it waits for the tabs.
        case .lesson:
            DispatchQueue.main.asyncAfter(deadline: .now() + 0.45) { self.openLesson() }
        case .reader:
            DispatchQueue.main.asyncAfter(deadline: .now() + 0.45) { self.openReader(1, origin: "onboarding", in: .quran) }
        // Phase 4 stub (package K): the scroll from Al-Fatihah 1:1; the real screens come with package IO.
        case .scroll:
            DispatchQueue.main.asyncAfter(deadline: .now() + 0.45) { self.openScroll(surah: 1, ayah: 1) }
        }
    }

    /// Drops every stack and every cover: a link starts from a clean app (IA-4).
    private func resetNavigation() {
        todayPath = []; quranPath = []; settingsPath = []
        showLesson = false; lessonSessionPath = []; lessonZoomSource = nil
        feed = nil; showTarawih = false; showPaywall = false; wallpaper = nil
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

    /// Every `quranhifz://` link (notifications, widgets): parsed by the shared `DeepLink` (the same one the
    /// Android activity asks), then mapped to a screen. Returns true when it was one of ours. A link first drops every stack and every cover.
    @discardableResult
    func open(url original: URL, source: String = "deep_link") -> Bool {
        guard original.scheme == "quranhifz" else { return false }
        // A widget tags its link with `?w=<kind>` (lesson, reading, ayah, listening): `widget_opened{kind}` like Android, then the tag is dropped.
        var url = original
        if var parts = URLComponents(url: original, resolvingAgainstBaseURL: false), let tag = parts.queryItems?.first(where: { $0.name == "w" }) {
            AppTelemetry.shared.logEvent(name: "widget_opened", params: ["kind": tag.value ?? "other"])
            parts.queryItems = parts.queryItems?.filter { $0.name != "w" }
            if parts.queryItems?.isEmpty == true { parts.queryItems = nil }
            url = parts.url ?? original
        }
        linkSource = source
        guard let target = DeepLink.shared.parse(url: url.absoluteString) else { return false }
        DeepLink.shared.noteOpened(target: target)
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
        // Where the link lands: Settings and the Quran as they are; every other link opens over the home tab (Today, or the Quran when
        // Today is hidden): `resolve` turns a hidden Today into the Quran.
        let home = AppTab(tabConfig.resolve(id: target.home))
        selectedTab = home
        switch target.kind {
        // the catalog of the features is gone on iOS: its old link opens the settings
        case .quran, .today, .settings, .features: break
        case .season: openStack([.ramadan], in: home)
        case .bookmarks: openStack([.bookmarks], in: home)
        case .memorize: openStack([.memorize], in: home)
        case .mySurahs: openStack([.mySurahs], in: home)
        case .progress: openStack([.progress], in: home)
        case .goals: openStack([.myGoals], in: .settings)
        case .lesson: openLesson()
        case .settingsText: openStack([.settingsPage(.look), .textSize], in: .settings)
        case .downloads: openStack([.settingsPage(.data), .downloads], in: .settings)
        case .about: openStack([.settingsPage(.about)], in: .settings)
        case .sources: openStack([.settingsPage(.about), .sources], in: .settings)
        case .notes: openStack([.settingsPage(.data), .notes], in: .settings)
        case .plan: openStack([.plan], in: home)
        case .khatm: openStack([.khatm(pickTarget: false)], in: home)
        case .quiz: openStack([.quiz], in: home)
        // The hub stays underneath, so back from a sub-screen lands on it.
        case .ramadan: openStack([.ramadan], in: home)
        case .ramadanNights: openStack([.ramadan, .ramadanNights], in: home)
        case .ramadanPrayers: openStack([.ramadan, .khatmByPrayers], in: home)
        case .ramadanSummary: openStack([.ramadan, .ramadanSummary], in: home)
        case .tarawih: showTarawih = true
        // Someone who already has Hifz+ (or a build without the store) just lands on the home tab.
        case .paywall: if HifzPlusStore.shared.isAvailable && !HifzPlusStore.shared.isPlus { showPaywall = true }
        case .drill: openStack([.progress, .hardDrill], in: home)
        case .analytics: openStack([.progress], in: home)
        case .feed: openScroll(surah: surah, ayah: ayah)
        case .wallpaper:
            // a bare link takes the place where the person stopped reading, else the first ayah
            let stopped = IosUi.shared.uiPrefs.lastReadPosition.value
            if let surah { wallpaper = WallpaperRequest(surah: surah, ayah: ayah ?? 1) }
            else { wallpaper = WallpaperRequest(surah: stopped.map { Int($0.surah) } ?? 1, ayah: stopped?.ayahInSurah.map { Int(truncating: $0) } ?? 1) }
        case .listen:
            // The widget's "Listen": the Quran tab at home, and the surah starts on the mini player (back from the reader lands here too).
            if let surah { pendingListen = ListenRequest(surah: surah, ayah: ayah ?? 1) }
            else if let stopped = IosUi.shared.uiPrefs.lastReadPosition.value {
                pendingListen = ListenRequest(surah: Int(stopped.surah), ayah: stopped.ayahInSurah.map { Int(truncating: $0) } ?? 1)
            }
        case .reader: if let surah { pendingSource = linkSource; openReader(surah, ayah: ayah, origin: "reminder", in: .quran, withTranslation: target.withTranslation) }
        case .follow: if let surah { pendingSource = linkSource; openReader(surah, ayah: ayah, origin: "follow", in: .quran, readAlong: true) }
        case .mushaf: if let page = target.page { pendingSource = linkSource; openStack([.mushaf(page: Int(truncating: page), ayahKey: nil)], in: .quran) }
        case .tafsir: if let surah, let ayah { openStack([.tafsir(surah: surah, ayah: ayah, tafsirId: nil)], in: .quran) }
        }
    }
}

// MARK: - What the Today screen asks of the shell

extension Router {
    /// The button of a banner (Today or the Quran tab): a `quranhifz://` link through the router, an `https://` page in the browser.
    func openBannerLink(_ url: URL) {
        if url.scheme == "quranhifz" { open(url: url, source: "banner") } else { UIApplication.shared.open(url) }
    }
}

extension Router {
    /// Everything the Today screen and «Мои цели» can ask for, mapped to routes, covers and tabs (phase 2, `TodayActions`).
    func todayActions() -> TodayActions {
        var a = TodayActions()
        a.openReader = { [self] place, zoomID in
            openReader(Int(place.surah), ayah: place.isFresh ? nil : Int(place.ayah), origin: "hero", zoomID: zoomID)
        }
        a.openLesson = { [self] zoomSource in openLesson(zoomSource: zoomSource) }
        a.openMemorize = { [self] in push(.memorize) }
        a.openPlan = { [self] in push(.plan) }
        a.openProgress = { [self] in push(.progress) }
        // Surah 0 continues from where the feed stopped.
        a.openFeed = { [self] surah, ayah in openScroll(surah: surah > 0 ? surah : nil, ayah: ayah > 0 ? ayah : nil) }
        a.openDayAyah = { [self] surah, ayah in push(.tafsir(surah: surah, ayah: ayah, tafsirId: nil)) }
        a.openKhatm = { [self] in push(.khatm(pickTarget: false)) }
        a.openKhatmPicker = { [self] in push(.khatm(pickTarget: true)) }
        a.openMushaf = { [self] page in push(.mushaf(page: page, ayahKey: nil)) }
        a.openNotes = { [self] in push(.notes) }
        a.openSeason = { [self] card in
            switch card.action {
            case .openRamadan: push(.ramadan)
            case .openNights: push(.ramadanNights)
            case .openSummary: push(.ramadanSummary)
            case .openLesson: openLesson()
            case .openReader: openReader(Int(card.surah), ayah: card.ayah > 0 ? Int(card.ayah) : nil, origin: "season")
            default: break
            }
        }
        a.openMyGoals = { [self] in push(.myGoals) }
        a.openLink = { [self] url in openBannerLink(url) }
        a.openMySurahs = { [self] in push(.mySurahs) }
        a.openHardDrill = { [self] in push(.hardDrill) }
        a.todayTabVisibleChanged = { [self] visible in if !visible { todayTabHidden() } }
        return a
    }
}
