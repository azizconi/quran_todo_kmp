import ComposeApp
import SwiftUI
import UIKit

/// The pages of the mushaf (S5.3): a horizontal pager of 604 pages that turns right to left, each page its own font fitted to the block,
/// tap an ayah to mark it, long press for its sheet, "Check yourself" on a page, the mini player at the bottom, the page follows the sound.
struct MushafScreen: View {
    let route: Route
    @State private var box = LazyModelBox<MushafModel>()
    @Environment(Copy.self) private var copy
    @Environment(\.qh) private var qh

    private var model: MushafModel {
        if let made = box.value { return made }
        let made = MushafModel(route: route)
        box.value = made
        return made
    }

    var body: some View {
        MushafContent(model: model)
            .qhReadingSurface()
            .background(qh.colors.readerBg.ignoresSafeArea())
            .toolbar(.hidden, for: .tabBar)
            .ownsMiniPlayer()
            .navigationBarTitleDisplayMode(.inline)
            .task(id: copy.language.name) { model.vm.onLanguage(next: copy.language) }
            .onDisappear { model.vm.flushReadingPosition() }
    }
}

struct MushafSheetKey: Identifiable {
    let ref: AyahRef
    var id: AyahRef { ref }
}

struct MushafContent: View {
    let model: MushafModel
    @Environment(\.qh) var qh
    @Environment(\.qhReduceMotion) var reduced
    @Environment(Copy.self) var copy
    @Environment(Router.self) var router
    @Environment(\.dynamicTypeSize) var typeSize
    @Environment(\.scenePhase) var scenePhase

    @State var current: Int?
    @State var selected: AyahRef?
    @State var flash: AyahRef?
    @State var chrome = true
    @State var sheet: AyahRef?
    @State var appearanceSheet = false
    @State var gradeOpen = false
    @State var lastManualTurn = Date.distantPast
    @State var gotoSheet = false
    @State var focusHint = false
    /// Zoom of the page in view, 1...4, kept while the screen is open; `pan` moves a zoomed page (clamped to its edges).
    @State var zoom: CGFloat = 1
    @State var zoomBase: CGFloat = 1
    @State var pan = CGSize.zero
    @State var panBase = CGSize.zero
    @State var pageSize = CGSize.zero
    /// "Follow my reading" over the pages: the ayah being read is highlighted the way the sounding ayah is, the page follows it.
    @State var readAlong = ReadAlong()

    let total = 604
    let initial: Int

    init(model: MushafModel) {
        self.model = model
        initial = Int(model.vm.initialPage)
        _current = State(initialValue: Int(model.vm.initialPage))
        _chrome = State(initialValue: !IosUi.shared.uiPrefs.mushafFocus.value.boolValue)
        _flash = State(initialValue: model.vm.initialFlash.map { AyahRef($0) })
    }

    var body: some View {
        let page = current ?? initial
        let reading: AyahRef? = readAlong.state == .listening ? AyahRef(readAlong.surah, readAlong.ayah) : nil
        let playing = model.playing.value.map { AyahRef($0) } ?? reading
        return reacted(base(page: page, playing: playing), page: page, playing: playing)
    }

    @ViewBuilder func base(page: Int, playing: AyahRef?) -> some View {
        let mini = model.miniPlayer.value
        let check = model.check.value
        ZStack(alignment: .bottom) {
            pager(page: page, playing: playing)
            VStack(spacing: QhSpacing.x2) {
                if check == nil, zoom > 1 || chrome {
                    HStack(spacing: QhSpacing.x2) {
                        if let selected, chrome { selectedChip(selected) }
                        MushafZoomControl(zoom: zoom, onOut: { stepZoom(-1) }, onIn: { stepZoom(1) }, onReset: { setZoom(1, animated: true) })
                    }
                    .transition(.opacity)
                }
                if readAlong.state != .idle, check == nil {
                    ListeningPanel(readAlong: readAlong, onNextSurah: readAlong.surah < 114 ? { nextSurahReadAlong() } : nil)
                        .transition(.move(edge: .bottom).combined(with: .opacity))
                } else if let check {
                    CheckPanel(model: model, check: check).transition(.move(edge: .bottom).combined(with: .opacity))
                } else if let mini, chrome {
                    MiniPlayerPill(player: mini, progress: CGFloat(truncating: model.progress.value),
                                   onToggle: { model.vm.togglePlayback() }, onStop: { model.vm.stopPlayback() })
                        .padding(.horizontal, 12)
                        .transition(.move(edge: .bottom).combined(with: .opacity))
                }
            }
            .padding(.bottom, readAlong.state != .idle ? 0 : 6)
            .animation(reduced ? nil : QhMotion.bounds, value: mini != nil && chrome)
            .animation(reduced ? nil : QhMotion.snappy, value: readAlong.state)
            .animation(reduced ? nil : QhMotion.snappy, value: check != nil)
        }
        .overlay(alignment: .top) {
            if focusHint && check == nil {
                Text(copy.mushaf.focusHint).qhText({ $0.label }, color: { $0.inkSecondary })
                    .padding(.horizontal, 14).padding(.vertical, 8)
                    .background(qh.colors.surface, in: Capsule())
                    .padding(.top, 6)
                    .allowsHitTesting(false)
                    .transition(.opacity)
            }
        }
        .toolbar { toolbar(page: page) }
        .toolbar(chrome && check == nil ? .visible : .hidden, for: .navigationBar)
        .navigationBarBackButtonHidden(check != nil)
        .toolbarBackground(qh.colors.readerBg, for: .navigationBar)
        .toolbarColorScheme(qh.isDark ? .dark : .light, for: .navigationBar)
        .navigationTitle("")
        .statusBarHidden(!chrome && check == nil)
        .animation(reduced ? nil : QhMotion.gentle, value: chrome)
        .animation(reduced ? nil : QhMotion.gentle, value: focusHint)
        .task(id: focusHint) {
            guard focusHint else { return }
            try? await Task.sleep(nanoseconds: 2_600_000_000)
            focusHint = false
        }
        .environment(\.layoutDirection, .leftToRight)
    }
}
