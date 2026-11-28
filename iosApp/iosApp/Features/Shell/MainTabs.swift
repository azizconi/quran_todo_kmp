import ComposeApp
import SwiftUI

/// The four tabs Quran / Lesson / Progress / Settings in a native `TabView`, each with its own `NavigationStack(path:)` driven by the `Router`.
/// Pushed screens come from `Route.screen()` (App/Router.swift). One `HomeModel` serves both home tabs and the mini player slot.
struct MainTabs: View {
    let whatsNewPending: Bool
    @Environment(Router.self) private var router
    @Environment(Copy.self) private var copy
    @Environment(AppEnvironment.self) private var env
    @Environment(\.qh) private var qh
    @Environment(\.scenePhase) private var scenePhase
    @State private var home = HomeModel()
    @Namespace private var zoomNamespace

    var body: some View {
        @Bindable var router = router
        // The Selection haptic plays only when the person taps a tab, not when a deep link or the router switches it.
        TabView(selection: Binding(get: { router.selectedTab }, set: { tab in
            if tab != router.selectedTab { QhHaptics.shared.perform(.segment) }
            router.selectedTab = tab
        })) {
            stack(.quran) { QuranTabView(home: home) }
                .tabItem { Label(copy.home.title, systemImage: "book") }
                .tag(AppTab.quran)
            stack(.lesson) { LessonTabView(home: home) }
                .tabItem { Label(copy.tabs.tabLesson, systemImage: "graduationcap") }
                .tag(AppTab.lesson)
            stack(.progress) { ProgressTabRoot().miniPlayerInset(home) }
                .tabItem { Label(copy.progress.title, systemImage: "chart.bar") }
                .tag(AppTab.progress)
            stack(.settings) { SettingsScreen().miniPlayerInset(home) }
                .tabItem { Label(copy.tabs.tabSettings, systemImage: "gearshape") }
                .tag(AppTab.settings)
        }
        .tint(qh.colors.primary)
        .miniPlayerAccessory(home)
        .whatsNewHost(pending: whatsNewPending, atHome: router.isAtHome)
        .similarSheetHost()
        .fullScreenCover(item: $router.wallpaper) { WallpaperScreen(request: $0) }
        // The lesson over any tab: closing it (router.closeLesson / pop at its root) returns where it was opened.
        .fullScreenCover(isPresented: $router.showLesson) {
            NavigationStack(path: $router.lessonSessionPath) {
                LessonScreen()
                    .navigationDestination(for: Route.self) { route in route.screen().toolbar(.hidden, for: .tabBar) }
            }
            .environment(\.qhZoomNamespace, zoomNamespace)
        }
        .fullScreenCover(item: $router.feed) { request in
            FeedScreen(
                request: request,
                onClose: { router.feed = nil },
                onOpenReader: { surah, ayah in
                    router.feed = nil
                    DispatchQueue.main.asyncAfter(deadline: .now() + 0.4) { router.openReader(surah, ayah: ayah, origin: "list") }
                }
            )
        }
        .fullScreenCover(isPresented: $router.showTarawih) {
            NavigationStack {
                TarawihScreen()
                    .toolbar {
                        ToolbarItem(placement: .cancellationAction) {
                            Button(VoiceCopy.of(copy.language).close) { router.showTarawih = false }
                        }
                    }
            }
        }
        .onChange(of: router.showLesson) { _, shown in if shown { log(Route.lesson.screenName) } }
        .onChange(of: router.pendingListen) { _, request in if request != nil { consumeListen() } }
        .onAppear {
            #if DEBUG
            if let url = UserDefaults.standard.string(forKey: "s5route").flatMap(URL.init(string:)) {
                DispatchQueue.main.asyncAfter(deadline: .now() + 1.2) { _ = router.open(url: url) }
            }
            #endif
            home.bindEvents(toaster: env.toaster, copy: copy)
            takeWidgetListen()
            consumeListen()
            ReadingWidgetWriter.refresh(language: copy.language)
            log(router.selectedTab.screenName)
        }
        .onChange(of: router.selectedTab) { _, tab in
            log(router.topRoute?.screenName ?? tab.screenName)
        }
        .onChange(of: router.topRoute) { _, route in if let route { log(route.screenName) } }
        .onChange(of: copy.language) { _, language in home.setLanguage(language); ReadingWidgetWriter.refresh(language: language) }
        .onChange(of: scenePhase) { _, phase in
            if phase == .active {
                IosUi.shared.ticker.refresh()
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
            router.pendingListen = request
        }
    }

    /// A "Listen" link of a widget: the Quran is given a moment to load on a cold start, then the surah starts on the mini player.
    private func consumeListen() {
        guard let request = router.pendingListen else { return }
        router.pendingListen = nil
        DispatchQueue.main.asyncAfter(deadline: .now() + 0.9) { home.listen(surah: request.surah, readAyah: request.ayah) }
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

    private func log(_ name: String) {
        AppTelemetry.shared.logScreen(screenName: name, params: [:])
    }
}
