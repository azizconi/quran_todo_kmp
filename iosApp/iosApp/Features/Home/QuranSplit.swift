import ComposeApp
import SwiftUI

/// Picks the root of a tab by the window: [wide] when [isWide] says so, else [narrow] (the phone layout in its `NavigationStack`).
/// A list-detail root is a `NavigationSplitView` of its own, never nested in the tab's stack: a stack inside a stack loses the bars of
/// the inner screens (the mushaf had no toolbar, the surah list no title and no search).
struct WideSwitch<Wide: View, Narrow: View>: View {
    let isWide: (QhLayout) -> Bool
    @ViewBuilder let wide: () -> Wide
    @ViewBuilder let narrow: () -> Narrow
    @Environment(\.qhLayout) private var layout

    var body: some View {
        if isWide(layout) { wide() } else { narrow() }
    }
}

/// The Quran tab on a wide window: the surah list in the sidebar, the opened surah in the detail. Landscape shows both (the system
/// balanced style); portrait shows the surah alone and brings the list in beside it (the sidebar button of the
/// bar, an edge swipe, «Суры» in the reader, ⌘[). A surah is chosen the usual way (`router.openReader` puts it in the detail while
/// `router.splitQuran` is on); the choice lives in the router, so rotation and window resizes keep it. Other screens opened from the
/// surah push in the detail column (the tab's path).
struct QuranSplitView: View {
    let home: HomeModel
    @Environment(Router.self) private var router
    @Environment(\.qh) private var qh
    @Environment(\.qhLayout) private var layout
    /// Landscape: the person may fold the list away with the sidebar button.
    @State private var landscapeListHidden = false

    var body: some View {
        let landscape = layout == .landscape
        NavigationSplitView(columnVisibility: visibility(landscape: landscape)) {
            QuranTabView(home: home)
                .navigationSplitViewColumnWidth(min: 320, ideal: 360, max: 400)
        } detail: {
            NavigationStack(path: router.binding(for: .quran)) {
                Group {
                    if let route = router.quranDetail {
                        route.screen()
                    } else {
                        Color.clear.overlay { ProgressView() }
                    }
                }
                .navigationDestination(for: Route.self) { route in
                    route.screen().toolbar(route.hidesTabBar ? .hidden : .automatic, for: .tabBar)
                }
            }
            .environment(\.qhReaderPane, landscape ? .landscape : .portrait)
        }
        // Balanced: the list stands beside the surah, never over it (portrait starts with the list folded away).
        .navigationSplitViewStyle(.balanced)
        .background(qh.colors.bg.ignoresSafeArea())
        .task(id: home.ui.value.phase == .content) { selectFirst() }
        .onChange(of: layout) { _, now in if now == .landscape { router.showSurahList = false } }
        // ⌘[ opens the list in portrait (the detail has no back); the shell's shortcut handles the pushed screens.
        .background {
            Button("") { Track.tap("quran_list_shortcut"); router.showSurahList.toggle() }
                .keyboardShortcut("[", modifiers: .command).opacity(0).accessibilityHidden(true)
                .disabled(landscape || router.topRoute != nil)
        }
    }

    private func visibility(landscape: Bool) -> Binding<NavigationSplitViewVisibility> {
        Binding(
            get: {
                if landscape { return landscapeListHidden ? .detailOnly : .all }
                return router.showSurahList ? .all : .detailOnly
            },
            set: { now in
                if landscape { landscapeListHidden = now == .detailOnly } else { router.showSurahList = now != .detailOnly }
            }
        )
    }

    /// The reading place (or Al-Fatiha) opens by itself the first time.
    private func selectFirst() {
        guard router.quranDetail == nil else { return }
        let ui = home.ui.value
        guard ui.phase == .content else { return }
        if let item = ui.continueItem, !item.isFresh {
            router.selectQuranDetail(Int(item.surah), ayah: Int(item.ayah))
        } else {
            router.selectQuranDetail(1, ayah: nil)
        }
    }
}
