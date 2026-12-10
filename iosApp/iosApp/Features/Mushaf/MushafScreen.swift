import ComposeApp
import SwiftUI
import UIKit

/// The pages of the mushaf (S5.3): a horizontal pager of 604 pages that turns right to left, each page its own font fitted to the block,
/// tap an ayah to open its sheet, "Check yourself" on a page, the mini player at the bottom, the page follows the sound.
struct MushafScreen: View {
    let route: Route
    @State private var box = LazyModelBox<MushafModel>()
    @Environment(Copy.self) private var copy
    @Environment(\.qh) private var qh
    @Environment(\.qhReaderPane) private var pane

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
            // In the Quran tab's detail pane of a wide window the tab bar stays (it is the way to the other tabs).
            .toolbar(pane == .none ? .hidden : .automatic, for: .tabBar)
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
    /// In the Quran tab's detail pane the side safe area is the sidebar: the pages keep out of it (full screen they run edge to edge).
    @Environment(\.qhReaderPane) var pane
    var bleedEdges: Edge.Set { pane == .none ? .all : .vertical }
    @Environment(\.qhReduceMotion) var reduced
    @Environment(Copy.self) var copy
    @Environment(Router.self) var router
    @Environment(\.dynamicTypeSize) var typeSize
    @Environment(\.scenePhase) var scenePhase
    /// A regular-width window (iPad): the menu «Вид» and the modes with a pane.
    @Environment(\.qhWide) var wide

    /// The mode of each orientation (raw names SPREAD, SINGLE, MEANINGS, LARGE, MEMORIZE).
    @AppStorage(MushafViewModePrefs.landscapeKey) var landscapeRaw = MushafViewModePrefs.landscapeDefault
    @AppStorage(MushafViewModePrefs.portraitKey) var portraitRaw = MushafViewModePrefs.portraitDefault
    /// The share of the height the pane takes in portrait (25 to 70 %), moved by the divider.
    @State var splitFraction: CGFloat = 0.45
    @State var splitDragStart: CGFloat?
    /// The mode in view (kept for the actions, which are not given the window).
    @State var viewMode: MushafViewMode?

    @State var current: Int?
    @State var selected: AyahRef?
    @State var flash: AyahRef?
    @State var chrome = true
    @State var sheet: AyahRef?
    @State var appearanceSheet = false
    /// The first-open choice of the printed font (only for someone who never chose).
    @State var fontPickerSheet = false
    @State var lastManualTurn = Date.distantPast
    @State var gotoSheet = false
    @State var focusHint = false
    /// Height of whatever sits at the bottom (mini player, check, «Слушаю», «По памяти», zoom): the page keeps its last line above it.
    @State var panelHeight: CGFloat = 0
    /// The floating listening control is open as the bottom panel (else the round button).
    @State var listenExpanded = false
    /// Where the ayah being read is on the page in view (screen points), so the round button can step off it.
    @State var readingSpot = ReadingSpot()
    /// Zoom of the page in view (1...4), as its scroll view last settled it; `zoomBridge` reaches that scroll view.
    @State var zoom: CGFloat = 1
    @State var zoomBridge = MushafZoomBridge()
    /// The pager shows two pages at a time (kept for the actions, which are not given the window size).
    @State var spreadOn = false
    /// The option «Масштаб» of the «...» menu: the control, the pinch and the double tap exist only with it on.
    @State var zoomOn = IosUi.shared.uiPrefs.mushafZoomOn.value.boolValue
    /// "Follow my reading" over the pages: the ayah being read is highlighted the way the sounding ayah is, the page follows it.
    @State var readAlong = ReadAlong()
    /// «По памяти»: the ayahs of the page are hidden and open as they are read aloud.
    @State var memory = MemoryRecital()
    /// The one ayah with a mistake that «Послушать» plays: the sound stops when it moves on to the next one.
    @State var listenOne: AyahRef?

    let total = 604
    /// «По памяти» is listening and folded into the round button (the panel opens with a tap; it opens by itself for a hint).
    var memoryBubble: Bool { memory.state == .listening && !listenExpanded && !memory.hintReady && model.check.value == nil }
    /// Any voice session that listens shows the one floating mic instead of its panel («Текст виден»: the slim pill when it is opened).
    var pillListening: Bool { (readAlong.state == .listening && !memory.isOn && model.check.value == nil) || memoryBubble }
    let initial: Int

    init(model: MushafModel) {
        self.model = model
        initial = Int(model.vm.initialPage)
        _current = State(initialValue: Int(model.vm.initialPage))
        _chrome = State(initialValue: !IosUi.shared.uiPrefs.mushafFocus.value.boolValue)
        _flash = State(initialValue: model.vm.initialFlash.map { AyahRef($0) })
    }

    /// The sounding ayah, or the one being read aloud.
    var playingRef: AyahRef? {
        let reading: AyahRef? = readAlong.state == .listening && !readAlong.locating ? AyahRef(readAlong.surah, readAlong.ayah) : nil
        return model.playing.value.map { AyahRef($0) } ?? reading
    }

    /// The one floating mic of the voice session that is on: the same control and the same place for «Текст виден» and «По памяти».
    @ViewBuilder var voiceBubble: some View {
        let rv = copy.readerVoice
        let voice = VoiceCopy.of(copy.language)
        if memory.isOn {
            FloatingListening(
                level: { memory.level },
                title: { memory.listeningTitle(rv) },
                hint: { nil }, stop: { memory.stop() }, opensPill: false, spot: readingSpot, expanded: $listenExpanded)
        } else {
            FloatingListening(
                level: { readAlong.level },
                title: { readAlong.locating ? voice.locating : rv.listening(ayah: Int32(readAlong.ayah)) },
                hint: { readAlong.hint(rv) }, stop: { readAlong.stop() }, spot: readingSpot, expanded: $listenExpanded)
        }
    }

    /// The page the bar, the progress, the bookmarks and the audio talk about. One page: the page in view. A spread: the right page, unless the
    /// picked or sounding ayah (or the one «По памяти» reads) is on the left one.
    func pageInView(spread: Bool) -> Int {
        let page = current ?? initial
        guard spread else { return page }
        let right = ((page - 1) / 2) * 2 + 1
        let left = right + 1
        func onLeft(_ ref: AyahRef?) -> Bool {
            guard let ref else { return false }
            return Int(MushafPages.shared.pageOf(surah: Int32(ref.surah), ayah: Int32(ref.ayah))) == left
        }
        if onLeft(selected) || onLeft(playingRef) { return left }
        if memory.isOn, memory.currentPage == left { return left }
        return right
    }

    var body: some View {
        GeometryReader { outer in
            // Two pages side by side on a wide window held landscape (iPad; Split View halves are narrower than the minimum); on an iPad
            // the menu «Вид» chooses (the spread only where it fits).
            let arr = arrangement(outer)
            let spread = arr.spread
            let page = pageInView(spread: spread)
            let playing = playingRef
            reacted(base(page: page, playing: playing, spread: spread, arr: arr), page: page, playing: playing, spread: spread)
                .onChange(of: arr.mode, initial: true) { _, now in
                    viewMode = now
                    if zoom != 1 { zoom = 1 }
                }
                .background { if wide { keyboardPaging(page: page, spread: spread) } }
        }
    }

    @ViewBuilder func base(page: Int, playing: AyahRef?, spread: Bool, arr: MushafArrangement) -> some View {
        let mini = model.player.mini.value
        let check = model.check.value
        ZStack(alignment: .bottom) {
            modeContent(arr, page: page, playing: playing)
            VStack(spacing: QhSpacing.x2) {
                // M5: the groups of colour of the page in view (nothing unless the mode is Colour and the page has a group).
                if check == nil, chrome, !memory.isOn, readAlong.state == .idle { SimilarColorStrip(page: page) }
                if check == nil, zoomOn, !spread, arr.mode != .large, !arr.pane, chrome {
                    MushafZoomControl(zoom: zoom, onOut: { Track.tap("mushaf_out"); stepZoom(-1) }, onIn: { Track.tap("mushaf_in"); stepZoom(1) }, onReset: { Track.tap("mushaf_reset"); setZoom(1, animated: true) },
                                      onClose: { Track.tap("mushaf_close"); withQhAnimation(QhMotion.gentle) { setZoomOn(false) } })
                        .transition(.opacity)
                }
                if memory.isOn, check == nil, arr.mode == .memorize {
                    // «Заучивание»: the panel lives in the pane.
                    EmptyView()
                } else if memory.isOn, check == nil, !memoryBubble {
                    MemoryPanel(recital: memory, onContinue: { continueMemory() }, onListen: { listenMistake($0) }, onRepeat: { repeatHard($0) },
                                onCollapse: { withQhAnimation(QhMotion.snappy) { listenExpanded = false } })
                        .transition(.move(edge: .bottom).combined(with: .opacity))
                } else if readAlong.state != .idle, check == nil, !pillListening {
                    ListeningPanel(readAlong: readAlong, onNextSurah: readAlong.surah < 114 ? { nextSurahReadAlong() } : nil)
                        .transition(.move(edge: .bottom).combined(with: .opacity))
                } else if let check {
                    CheckPanel(model: model, check: check).transition(.move(edge: .bottom).combined(with: .opacity))
                } else if let mini, chrome {
                    MiniPlayerPill(player: mini,
                                   onToggle: { Track.tap("mushaf_toggle"); model.player.vm.toggle() }, onStop: { Track.tap("mushaf_stop"); model.player.vm.stop() })
                        .padding(.horizontal, 12)
                        .frame(maxWidth: QhAdaptive.panel)
                        .frame(maxWidth: .infinity)
                        .transition(.move(edge: .bottom).combined(with: .opacity))
                }
            }
            .padding(.bottom, readAlong.state != .idle || memory.isOn ? 0 : 6)
            .onGeometryChange(for: CGFloat.self) { $0.size.height } action: { h in
                withQhAnimation(QhMotion.bounds) { panelHeight = h }
            }
            .animation(reduced ? nil : QhMotion.bounds, value: mini != nil && chrome)
            .animation(reduced ? nil : QhMotion.snappy, value: readAlong.state)
            .animation(reduced ? nil : QhMotion.snappy, value: memory.isOn)
            .animation(reduced ? nil : QhMotion.snappy, value: check != nil)
        }
        .overlay {
            // While it listens: a floating round button over the page (dragged anywhere, moves off the ayah being read); opened, it is
            // a slim panel in the free room under the last line, so the page keeps its size either way.
            if pillListening {
                voiceBubble
                    .transition(.scale(scale: 0.6).combined(with: .opacity))
            }
        }
        .animation(reduced ? nil : QhMotion.snappy, value: pillListening)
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
        .toolbar { toolbar(page: page, arr: arr) }
        .toolbar(chrome && check == nil ? .visible : .hidden, for: .navigationBar)
        .navigationBarBackButtonHidden(check != nil)
        .toolbarBackground(qh.colors.readerBg, for: .navigationBar)
        .toolbarColorScheme(qh.isDark ? .dark : .light, for: .navigationBar)
        .navigationTitle("")
        .statusBarHidden(!chrome && check == nil)
        .animation(reduced ? nil : QhMotion.gentle, value: chrome)
        .animation(reduced ? nil : QhMotion.gentle, value: focusHint)
        #if DEBUG
        // QA (taps are not scriptable): `-qhAutoMemory YES` starts «По памяти» from 1:1 to the end of the surah by itself.
        .task {
            guard UserDefaults.standard.bool(forKey: "qhAutoMemory") else { return }
            try? await Task.sleep(nanoseconds: 3_000_000_000)
            // `-qhAutoMemoryLast 1:4` ends the passage at that ayah instead (a short reel).
            let parts = (UserDefaults.standard.string(forKey: "qhAutoMemoryLast") ?? "").split(separator: ":").compactMap { Int($0) }
            if parts.count == 2 {
                startMemory(from: AyahRef(1, 1), last: AyahRef(parts[0], parts[1]))
            } else {
                startMemory(page: 1, from: AyahRef(1, 1), end: .surah)
            }
        }
        #endif
        .task(id: focusHint) {
            guard focusHint else { return }
            try? await Task.sleep(nanoseconds: 2_600_000_000)
            focusHint = false
        }
        .environment(\.layoutDirection, .leftToRight)
    }
}
