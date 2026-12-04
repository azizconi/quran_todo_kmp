import ComposeApp
import SwiftUI

/// The root of the Quran tab. An iPhone (and a narrow window) keeps the list as it is. A wide window shows a list-detail:
/// landscape puts the surah list (360 pt) beside the opened surah; portrait shows the surah full screen and slides the list in from the
/// left (the «Суры» button, an edge swipe, ⌘[) over a dimmed scrim. A surah is chosen the usual way (`router.openReader` puts it in the
/// detail pane while `router.splitQuran` is on); the choice lives in the router, so rotation and window resizes keep it.
struct QuranTabRoot: View {
    let home: HomeModel
    @Environment(\.qhLayout) private var layout

    var body: some View {
        if layout.isWide { QuranSplitView(home: home) } else { QuranTabView(home: home) }
    }
}

private struct QuranSplitView: View {
    let home: HomeModel
    @Environment(Router.self) private var router
    @Environment(Copy.self) private var copy
    @Environment(\.qh) private var qh
    @Environment(\.qhLayout) private var layout
    @Environment(\.qhReduceMotion) private var reduced

    private static let listWidth: CGFloat = 360

    var body: some View {
        let landscape = layout == .landscape
        let overlayOpen = !landscape && router.showSurahList
        ZStack(alignment: .leading) {
            HStack(spacing: 0) {
                if landscape {
                    listColumn.frame(width: Self.listWidth)
                    Rectangle().fill(qh.colors.hairline).frame(width: 1).ignoresSafeArea()
                }
                detail(landscape: landscape)
                    .frame(maxWidth: .infinity, maxHeight: .infinity)
            }
            if overlayOpen {
                Color.black.opacity(0.32).ignoresSafeArea()
                    .onTapGesture { Track.tap("quran_list_scrim"); close() }
                    .transition(.opacity)
                    .accessibilityHidden(true)
                listColumn
                    .frame(width: Self.listWidth)
                    .background(qh.colors.bg.ignoresSafeArea())
                    .shadow(color: .black.opacity(0.25), radius: 18, x: 4)
                    .transition(.move(edge: .leading))
                    .gesture(DragGesture(minimumDistance: 24).onEnded { if $0.translation.width < -60 { close() } })
            }
        }
        .background(qh.colors.bg.ignoresSafeArea())
        .toolbar(.hidden, for: .navigationBar)
        .animation(reduced ? QhMotion.fade : QhMotion.snappy, value: overlayOpen)
        .task(id: home.ui.value.phase == .content) { selectFirst() }
        .onChange(of: layout) { _, now in if now == .landscape { router.showSurahList = false } }
        // ⌘[ opens the list in portrait (the detail has no back); the shell's shortcut handles the pushed screens.
        .background {
            Button("") { Track.tap("quran_list_shortcut"); router.showSurahList.toggle() }
                .keyboardShortcut("[", modifiers: .command).opacity(0).accessibilityHidden(true)
                .disabled(landscape || router.topRoute != nil)
        }
    }

    private func close() { router.showSurahList = false }

    private var listColumn: some View {
        NavigationStack { QuranTabView(home: home) }
    }

    private func detail(landscape: Bool) -> some View {
        NavigationStack {
            Group {
                if let route = router.quranDetail {
                    route.screen()
                } else {
                    Color.clear.overlay { ProgressView() }
                }
            }
            .overlay(alignment: .topLeading) {
                // The mushaf has no bar of ours: the list button floats over it (the reader has it in its own glass bar).
                if !landscape, case .mushaf = router.quranDetail {
                    Button { Track.tap("quran_list_open"); router.showSurahList = true } label: {
                        Label(copy.mushaf.tabSurahs, systemImage: "sidebar.leading").padding(.horizontal, QhSpacing.x3)
                            .frame(minHeight: QhSpacing.minTouch).qhGlass(in: Capsule(), interactive: true)
                    }
                    .buttonStyle(.plain).padding(.leading, QhSpacing.x3).padding(.top, QhSpacing.x2)
                }
            }
        }
        .environment(\.qhReaderPane, landscape ? .landscape : .portrait)
        // The edge swipe of portrait: from the left edge pulls the list in.
        .simultaneousGesture(
            DragGesture(minimumDistance: 24).onEnded { value in
                if !landscape, value.startLocation.x < 28, value.translation.width > 70 { Track.gesture("edge_swipe", "quran_list"); router.showSurahList = true }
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
