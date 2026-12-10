import ComposeApp
import SwiftUI

/// The tabs Today / Quran / Settings in a native `TabView` built from `TabConfig.order()` (Today can be hidden or second), each with its
/// own `NavigationStack(path:)` driven by the `Router`. Pushed screens come from `Route.screen()` (App/Router.swift). One `HomeModel` serves
/// the Quran tab, the Memorize screen (through the environment) and the mini player slot.
struct MainTabs: View {
    @Environment(Router.self) private var router
    @Environment(Copy.self) private var copy
    @Environment(AppEnvironment.self) private var env
    @Environment(\.qh) private var qh
    @Environment(\.scenePhase) private var scenePhase
    @LazyModel private var home = HomeModel()
    @State private var prefs = FlowState(IosUi.shared.todayPrefs.settings)
    @State private var tabs: [AppTab] = MainTabs.order(of: IosUi.shared.todayPrefs.settings.value)
    @State private var launched = false
    #if DEBUG
    @State private var debugTour = false
    #endif
    @Namespace private var zoomNamespace

    private static func order(of settings: TodaySettings) -> [AppTab] {
        settings.tabs.order().map { AppTab($0) }
    }

    /// The bar the settings ask for right now (the `tabs` state follows it with an animation).
    private var wantedTabs: [AppTab] { MainTabs.order(of: prefs.value) }

    var body: some View {
        @Bindable var router = router
        // The Selection haptic plays only when the person taps a tab, not when a deep link or the router switches it.
        TabView(selection: Binding(get: { router.selectedTab }, set: { tab in
            if tab != router.selectedTab { QhHaptics.shared.perform(.segment); Track.tap("tab_" + tab.screenName) }
            router.selectedTab = tab
        })) {
            ForEach(tabs, id: \.self) { tab in
                root(of: tab)
                    .tabItem { Label(title(of: tab), systemImage: icon(of: tab)) }
                    .tag(tab)
            }
        }
        .environment(home)
        .background { WideShellSync() }
        .qhLayoutProvider()
        .tint(qh.colors.primary)
        .miniPlayerAccessory(home)
        .similarSheetHost()
        .similarStudyHost()
        .fullScreenCover(item: $router.wallpaper) { WallpaperScreen(request: $0).trackCover(AnalyticsScreens.shared.WALLPAPER) }
        // The lesson over any tab: closing it (router.closeLesson / pop at its root) returns where it was opened.
        .fullScreenCover(isPresented: $router.showLesson) {
            NavigationStack(path: $router.lessonSessionPath) {
                LessonScreen()
                    .navigationDestination(for: Route.self) { route in route.screen().toolbar(.hidden, for: .tabBar) }
            }
            .environment(\.qhZoomNamespace, zoomNamespace)
            // A cover does not see the shell's layout (it is presented outside it): it reads its own, so the lesson goes two-pane.
            .qhLayoutProvider()
            .qhZoomCover(sourceID: router.lessonZoomSource)
            .onChange(of: router.lessonSessionPath.count) { old, new in if new < old { Track.gesture("back", "nav") } }
        }
        .fullScreenCover(item: $router.feed) { request in
            FeedScreen(
                request: request,
                onClose: { Track.tap("shell_close"); router.feed = nil },
                onOpenReader: { surah, ayah in Track.tap("shell_open_reader");
                    router.feed = nil
                    // The page of «Листать» shows the translation, so the reader opens with it (same rule as `FeedViewModel.openInReader`).
                    DispatchQueue.main.asyncAfter(deadline: .now() + 0.4) { router.openReader(surah, ayah: ayah, origin: "list", withTranslation: true) }
                }
            )
            .environment(\.qhZoomNamespace, zoomNamespace)
            .trackCover(AnalyticsScreens.shared.FEED)
        }
        .fullScreenCover(isPresented: $router.showTarawih) {
            NavigationStack {
                TarawihScreen()
                    .toolbar {
                        ToolbarItem(placement: .cancellationAction) {
                            Button(VoiceCopy.of(copy.language).close) { Track.tap("tarawih_close"); router.showTarawih = false }
                        }
                    }
            }
            // The app's toast host sits under this cover: «Night saved» and «The imam wasn't heard» need their own.
            .qhToastHost(env.toaster)
            .trackCover(AnalyticsScreens.shared.TARAWIH)
        }
        .fullScreenCover(isPresented: $router.showPaywall) { PaywallView() }
        #if DEBUG
        // `-plusTour YES` at launch opens the Hifz+ showcase (checks without the banner carousel).
        .fullScreenCover(isPresented: $debugTour) { HifzPlusTour { debugTour = false } }
        #endif
        .onChange(of: router.showLesson) { _, _ in log(currentScreen) }
        .onChange(of: router.pendingListen) { _, request in if request != nil { consumeListen() } }
        .onAppear {
            IosAyahNotif.shared.recordOpenDay()
            #if DEBUG
            if UserDefaults.standard.bool(forKey: "plusTour") { debugTour = true }
            DispatchQueue.main.asyncAfter(deadline: .now() + 0.5) { TouchShow.attachIfAsked() }
            if let url = UserDefaults.standard.string(forKey: "s5route").flatMap(URL.init(string:)) {
                DispatchQueue.main.asyncAfter(deadline: .now() + 1.2) { _ = router.open(url: url) }
            }
            #endif
            home.bindEvents(toaster: env.toaster, copy: copy)
            takeWidgetListen()
            consumeListen()
            ReadingWidgetWriter.refresh(language: copy.language)
            if !launched {
                launched = true
                // The app opens on the first tab of the bar, unless a link already chose the place.
                if !router.deepLinkedThisLaunch { router.selectedTab = router.homeTab }
                router.settleTabs(tabs)
            }
            log(currentScreen)
        }
        .onChange(of: wantedTabs) { _, order in
            guard order != tabs else { return }
            withQhAnimation(QhMotion.snappy) { tabs = order }
            QhHaptics.shared.perform(.tick)
            router.settleTabs(order)
        }
        .onChange(of: router.selectedTab) { _, _ in log(currentScreen) }
        // Also when a pushed screen is popped (`topRoute` is the one below, or nil at the root): the time goes to it again.
        .onChange(of: router.topRoute) { _, _ in log(currentScreen) }
        .onChange(of: copy.language) { _, language in home.setLanguage(language); ReadingWidgetWriter.refresh(language: language) }
        .onChange(of: scenePhase) { _, phase in
            if phase == .active {
                IosUi.shared.ticker.refresh()
                IosAyahNotif.shared.recordOpenDay() // the ayah-notification offer needs 3 open days
                home.onResume()
                takeWidgetListen()
                ReadingWidgetWriter.refresh(language: copy.language)
            } else if phase == .background {
                ReadingWidgetWriter.refresh(language: copy.language)
            }
        }
    }

    /// The "Listen" button of a widget left a note in the App Group: the surah starts on the mini player.
    private func takeWidgetListen() {
        if let request = ListenHandoff.take() {
            AppTelemetry.shared.logEvent(name: "widget_opened", params: ["kind": "listen"])
            router.pendingListen = request
        }
    }

    /// A "Listen" link of a widget: the Quran is given a moment to load on a cold start, then the surah starts on the mini player.
    private func consumeListen() {
        guard let request = router.pendingListen else { return }
        router.pendingListen = nil
        DispatchQueue.main.asyncAfter(deadline: .now() + 0.9) { home.listen(surah: request.surah, readAyah: request.ayah) }
    }

    @ViewBuilder private func root(of tab: AppTab) -> some View {
        switch tab {
        case .today: stack(.today) { TodayScreen(actions: router.todayActions()).qhNavigationStyle().miniPlayerInset(home) }
        // Wide windows: a list-detail of its own (not nested in the tab's stack); phones and narrow windows: the stack as before.
        case .quran:
            WideSwitch(isWide: { $0.isWide }) { QuranSplitView(home: home) } narrow: { stack(.quran) { QuranTabView(home: home) } }
        case .settings:
            WideSwitch(isWide: { $0 == .landscape }) { SettingsSplitView() } narrow: { stack(.settings) { SettingsScreen().miniPlayerInset(home) } }
        }
    }

    private func title(of tab: AppTab) -> String {
        switch tab {
        case .today: return copy.today.title
        case .quran: return copy.home.title
        case .settings: return copy.tabs.tabSettings
        }
    }

    private func icon(of tab: AppTab) -> String {
        switch tab {
        case .today: return "calendar"
        case .quran: return "book"
        case .settings: return "gearshape"
        }
    }

    private func stack<Root: View>(_ tab: AppTab, @ViewBuilder root: () -> Root) -> some View {
        NavigationStack(path: router.binding(for: tab)) {
            root()
                .navigationDestination(for: Route.self) { route in
                    route.screen()
                        .toolbar(route.hidesTabBar ? .hidden : .automatic, for: .tabBar)
                        .qhZoomDestination(route, from: tab)
                }
        }
        .environment(\.qhZoomNamespace, zoomNamespace)
    }

    /// The screen the person is on: the lesson cover (or its pushed screen), a pushed screen, else the selected tab.
    private var currentScreen: String {
        if let route = router.topRoute { return route.screenName }
        return router.showLesson ? Route.lesson.screenName : router.selectedTab.screenName
    }

    private func log(_ name: String) { Track.reportScreen(name) }
}


/// Tells the router whether the Quran and Settings tabs are list-detail right now (it puts a surah or a settings page in the detail pane
/// instead of pushing it), and binds ⌘[ (back) for the pushed screens and the lesson. Lives under `qhLayoutProvider`.
private struct WideShellSync: View {
    @Environment(Router.self) private var router
    @Environment(\.qhLayout) private var layout

    var body: some View {
        Button("") { goBack() }
            .keyboardShortcut("[", modifiers: .command)
            .opacity(0).accessibilityHidden(true).allowsHitTesting(false)
            .disabled(router.topRoute == nil && !router.showLesson)
            .onChange(of: layout, initial: true) { _, now in
                router.splitQuran = now.isWide
                router.splitSettings = now == .landscape
            }
    }

    private func goBack() {
        Track.tap("shell_back_shortcut")
        router.pop()
    }
}
