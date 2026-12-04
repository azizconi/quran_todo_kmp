import ComposeApp
import SwiftUI

/// The view modes of the mushaf on a wide window (iPad): the pages alone, or with a pane of meanings or «По памяти» beside / under them.
extension MushafContent {
    /// What this window asks of the pages: the stored mode of this orientation, or nothing on a phone and in a narrow window.
    func arrangement(_ outer: GeometryProxy) -> MushafArrangement {
        let size = outer.size
        let landscape = size.width > size.height
        let spreadFits = size.width >= QhAdaptive.spreadMinWidth && landscape
        let isWide = wide && size.width >= 600
        let mode: MushafViewMode? = isWide
            ? MushafViewModePrefs.resolve(raw: landscape ? landscapeRaw : portraitRaw, spreadFits: spreadFits) : nil
        return MushafArrangement(mode: mode, landscape: landscape, size: size, safeTop: outer.safeAreaInsets.top,
                                 safeBottom: outer.safeAreaInsets.bottom, spreadFits: spreadFits)
    }

    /// A pick of the «Вид» menu: kept for the orientation in view only.
    func chooseMode(_ mode: MushafViewMode, landscape: Bool) {
        Track.tap("mushaf_mode_\(mode.rawValue.lowercased())")
        QhHaptics.shared.perform(.segment)
        withQhAnimation(QhMotion.gentle) {
            if landscape { landscapeRaw = mode.rawValue } else { portraitRaw = mode.rawValue }
        }
    }

    /// The menu «Вид» of the bar (wide windows only).
    func modeMenu(_ arr: MushafArrangement) -> some View {
        let t = MushafModeCopy.of(copy.language)
        return Menu {
            ForEach(MushafViewModePrefs.available(spreadFits: arr.spreadFits)) { mode in
                Button { chooseMode(mode, landscape: arr.landscape) } label: {
                    Label(t.name(mode), systemImage: mode == arr.mode ? "checkmark" : mode.icon)
                }
                .accessibilityAddTraits(mode == arr.mode ? .isSelected : [])
            }
        } label: {
            Image(systemName: arr.mode?.icon ?? "rectangle.split.2x1").qhIcon(17, weight: .medium).foregroundStyle(qh.colors.ink)
                .frame(width: 40, height: 44)
        }
        .accessibilityLabel(t.view)
    }

    // MARK: Layout

    /// The pages (and the pane) of the mode.
    @ViewBuilder func modeContent(_ arr: MushafArrangement, page: Int, playing: AyahRef?) -> some View {
        if arr.pane, let mode = arr.mode {
            let width = arr.size.width
            let height = arr.size.height + arr.safeTop + arr.safeBottom
            let top = max(arr.safeTop, 70) + 6
            let bottom = max(arr.safeBottom, 12) + panelHeight
            if arr.landscape {
                HStack(spacing: 0) {
                    pager(page: page, playing: playing, spread: false, mode: mode).frame(width: width * 0.6)
                    Rectangle().fill(qh.colors.hairline).frame(width: 0.5)
                    pane(mode, page: page, playing: playing).padding(.top, top).padding(.bottom, bottom).frame(maxWidth: .infinity)
                }
                .ignoresSafeArea(edges: bleedEdges)
            } else {
                let fraction = min(max(splitFraction, 0.25), 0.7)
                VStack(spacing: 0) {
                    pager(page: page, playing: playing, spread: false, mode: mode, panelBelow: true)
                        .frame(height: height * (1 - fraction))
                    splitHandle(total: height)
                    pane(mode, page: page, playing: playing).padding(.bottom, bottom).frame(maxHeight: .infinity)
                }
                .ignoresSafeArea(edges: bleedEdges)
            }
        } else {
            pager(page: page, playing: playing, spread: arr.spread, mode: arr.mode)
        }
    }

    /// The draggable divider of the portrait split (default 45 % for the pane, 25 to 70 %); the pane can also be moved by VoiceOver.
    private func splitHandle(total: CGFloat) -> some View {
        let t = MushafModeCopy.of(copy.language)
        return Capsule().fill(qh.colors.inkTertiary.opacity(0.55)).frame(width: 44, height: 5)
            .frame(maxWidth: .infinity).frame(height: 44)
            .background(qh.colors.readerBg)
            .overlay(alignment: .top) { Rectangle().fill(qh.colors.hairline).frame(height: 0.5) }
            .contentShape(Rectangle())
            .gesture(DragGesture(minimumDistance: 0, coordinateSpace: .global)
                .onChanged { drag in
                    let start = splitDragStart ?? splitFraction
                    splitDragStart = start
                    splitFraction = min(max(start - drag.translation.height / max(total, 1), 0.25), 0.7)
                }
                .onEnded { _ in splitDragStart = nil })
            .accessibilityElement()
            .accessibilityLabel(t.paneDivider)
            .accessibilityValue("\(Int((splitFraction * 100).rounded())) %")
            .accessibilityAdjustableAction { direction in
                switch direction {
                case .increment: splitFraction = min(splitFraction + 0.05, 0.7)
                case .decrement: splitFraction = max(splitFraction - 0.05, 0.25)
                @unknown default: break
                }
            }
    }

    @ViewBuilder private func pane(_ mode: MushafViewMode, page: Int, playing: AyahRef?) -> some View {
        Group {
            switch mode {
            case .memorize:
                memoryPane(page: page)
            default:
                MushafMeaningsPane(model: model, page: page, selected: selected, playing: playing) { ref in
                    QhHaptics.shared.perform(.step)
                    withQhAnimation(QhMotion.gentle) { selected = ref }
                }
            }
        }
        .background(qh.colors.readerBg)
    }

    /// «Заучивание»: the existing «По памяти» (its start, its panel, its result) in the pane. The gate is the one of the menu: only where
    /// Hifz+ exists the voice is offered; elsewhere the check by taps.
    private func memoryPane(page: Int) -> some View {
        let rv = copy.readerVoice
        return ScrollView {
            VStack(alignment: .leading, spacing: QhSpacing.x3) {
                if memory.isOn, model.check.value == nil {
                    MemoryPanel(recital: memory, onContinue: { continueMemory() }, onListen: { listenMistake($0) }, onRepeat: { repeatHard($0) })
                } else if memory.isOffered {
                    Text(rv.memoryMode).qhText({ $0.title2 }).accessibilityAddTraits(.isHeader)
                    QhButton(rv.memoryEndPage, icon: "eye.slash", fullWidth: true) {
                        Track.tap("mushaf_pane_memory_page"); startMemory(page: page, from: selected, end: .page)
                    }
                    QhButton(rv.memoryEndSurah, variant: .tonal, fullWidth: true) {
                        Track.tap("mushaf_pane_memory_surah"); startMemory(page: page, from: selected, end: .surah)
                    }
                    QhButton(rv.memoryEndJuz, variant: .tonal, fullWidth: true) {
                        Track.tap("mushaf_pane_memory_juz"); startMemory(page: page, from: selected, end: .juz)
                    }
                    QhButton(rv.memoryNoVoice, variant: .tonal, icon: "hand.tap", fullWidth: true) {
                        Track.tap("mushaf_pane_memory_no_voice"); startCheck(from: selected)
                    }
                } else {
                    Text(rv.checkYourself).qhText({ $0.title2 }).accessibilityAddTraits(.isHeader)
                    QhButton(rv.checkYourself, icon: "eye", fullWidth: true) { Track.tap("mushaf_pane_check"); startCheck(from: nil) }
                }
            }
            .padding(.horizontal, QhSpacing.x4).padding(.vertical, QhSpacing.x3)
            .qhReadableWidth(QhAdaptive.reading)
        }
    }

    // MARK: Keyboard

    /// ← and → turn the page (the book turns to the left), space plays and pauses: for an iPad with a keyboard.
    func keyboardPaging(page: Int, spread: Bool) -> some View {
        let step = spread ? 2 : 1
        return ZStack {
            Button("") { turnPage(page, by: step) }.keyboardShortcut(.leftArrow, modifiers: [])
            Button("") { turnPage(page, by: -step) }.keyboardShortcut(.rightArrow, modifiers: [])
            Button("") { Track.tap("mushaf_key_play"); listen(page: page) }.keyboardShortcut(.space, modifiers: [])
        }
        .opacity(0).frame(width: 0, height: 0).allowsHitTesting(false).accessibilityHidden(true)
    }

    private func turnPage(_ page: Int, by delta: Int) {
        guard model.check.value == nil else { return }
        let target = min(max(page + delta, 1), total)
        guard target != page else { return }
        lastManualTurn = Date()
        withQhAnimation(.smooth(duration: 0.3)) { current = target }
    }
}
