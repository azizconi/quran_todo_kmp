import ComposeApp
import SwiftUI

/// «Текст и шрифт» (TEXT_FONT_REDESIGN): the page is the hero, the controls are one short panel below it. A live preview of 1:2 of
/// Al-Fatiha (the chosen face and sizes, the translation in the person's edition from the bundled QuranEnc files, offline) fills all
/// the free height; the bottom panel has two tabs. «Размер»: one name and one 9-step scale (`TextPresets.ladder`, the same as the
/// first-run page) that sets the Arabic, the translation and the menus together, and a collapsed «По отдельности» with three steppers
/// in percent. «Шрифт»: seven tiles at once and one line about the chosen face. One «Сбросить» in the bar, with an undo toast.
/// Also reached from «Aa» in the reader (`Route.textSize`).
struct TextSizeScreen: View {
    @Environment(\.qh) private var qh
    @Environment(Copy.self) private var copy
    @Environment(\.dynamicTypeSize) private var dynamicType
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @State private var model = SettingsModel()
    @State private var translation: String?
    @State private var tab: Tab = .size
    @State private var separatelyOpen = false
    @State private var undo: Snapshot?
    @State private var undoTask: Task<Void, Never>?
    private var reading: ReadingPrefs { ReadingPrefs.shared }

    enum Tab: Hashable { case size, font }

    /// The four values «Сбросить» changes, kept for «Вернуть».
    struct Snapshot { let uiStep: Int; let arabic: Int; let translation: Int; let style: ReadingFontStyle }

    private var uiStep: Int { Int(truncating: model.uiTextStep.value) }
    private var spring: Animation? { reduceMotion ? nil : .spring(duration: 0.35, bounce: 0.15) }

    var body: some View {
        let f = copy.s7Settings.form
        let edition = TranslationChoiceModel.shared.edition(for: copy.language)
        GeometryReader { geo in
            VStack(spacing: 0) {
                previewArea(f)
                undoToast(f)
                panel(f, maxHeight: dynamicType.isAccessibilitySize ? geo.size.height * 0.6 : nil)
            }
        }
        .background(qh.colors.bgGrouped)
        .navigationTitle(f.textAndFont)
        .navigationBarTitleDisplayMode(.inline)
        .toolbar(.hidden, for: .tabBar)
        .toolbar {
            ToolbarItem(placement: .topBarTrailing) {
                Button(f.reset) { reset(f) }
                    .disabled(isDefault)
                    .tint(isDefault ? qh.colors.inkTertiary : qh.colors.primary)
            }
        }
        .task(id: edition.key) {
            translation = try? await ReadingPreviewSource.shared.translation(language: copy.language)
        }
        .onDisappear { undoTask?.cancel() }
    }

    // MARK: Reset

    private var isDefault: Bool {
        let n = TextPresets.shared.NORMAL
        return uiStep == Int(n.uiStep) && reading.size == Int(n.arabic) && reading.translationSize == Int(n.translation)
            && reading.style == ReadingFontStyle.madinahMushaf
    }

    private func reset(_ f: SettingsFormCopy) {
        Track.tap("text_size_reset")
        QhHaptics.shared.perform(.segment)
        let before = Snapshot(uiStep: uiStep, arabic: reading.size, translation: reading.translationSize, style: reading.style)
        withAnimation(spring) {
            model.apply(preset: TextPresets.shared.NORMAL)
            reading.setStyle(ReadingFontStyle.madinahMushaf)
        }
        withAnimation(spring) { undo = before }
        undoTask?.cancel()
        undoTask = Task {
            try? await Task.sleep(for: .seconds(5))
            if !Task.isCancelled { withAnimation(spring) { undo = nil } }
        }
    }

    private func undoReset() {
        guard let s = undo else { return }
        Track.tap("text_size_undo")
        withAnimation(spring) {
            model.setUiTextStep(s.uiStep)
            reading.setSize(s.arabic)
            reading.setTranslationSize(s.translation)
            reading.setStyle(s.style)
            undo = nil
        }
        undoTask?.cancel()
    }

    // MARK: Preview

    /// The page: fills the free height, scrolls inside itself when the text is taller, and fades at the bottom edge.
    private func previewArea(_ f: SettingsFormCopy) -> some View {
        ScrollView {
            ReadingPreview(uiSample: "", arabic: ReadingPreviewSource.shared.ARABIC, face: reading.face,
                           arabicSize: CGFloat(reading.size), translation: translation, translationSize: CGFloat(reading.translationSize))
                .animation(spring, value: reading.size)
                .animation(spring, value: reading.translationSize)
                .animation(.easeInOut(duration: reduceMotion ? 0 : 0.2), value: reading.style)
                .padding(.bottom, 28)
        }
        .scrollBounceBehavior(.basedOnSize)
        .mask(
            VStack(spacing: 0) {
                Color.black
                LinearGradient(colors: [.black, .clear], startPoint: .top, endPoint: .bottom).frame(height: 28)
            }
        )
        // The paper goes down to the panel even when the text is short (no empty band of the screen colour under it).
        .background(PaperFill().qhReadingSurface())
        .padding(.horizontal, QhSpacing.x4)
        .padding(.top, QhSpacing.x2)
        .frame(maxHeight: .infinity)
        .qhReadableWidth(QhAdaptive.reading)
    }

    /// «Сброшено · Вернуть» for 5 s after a reset; the whole capsule is the undo button.
    @ViewBuilder private func undoToast(_ f: SettingsFormCopy) -> some View {
        if undo != nil {
            Button { undoReset() } label: {
                HStack(spacing: QhSpacing.x3) {
                    Text(f.resetDone).qhText({ $0.body }, color: { $0.onPrimary })
                    Text("·").foregroundStyle(qh.colors.onPrimary.opacity(0.6)).accessibilityHidden(true)
                    Text(f.undo).qhText({ $0.body }, color: { $0.onPrimary }).fontWeight(.semibold).underline()
                }
                .frame(minHeight: 44)
                .padding(.horizontal, QhSpacing.x5)
                .background(qh.colors.primary, in: Capsule())
                .contentShape(Capsule())
            }
            .buttonStyle(.plain)
            .accessibilityLabel("\(f.resetDone). \(f.undo)")
            .padding(.vertical, QhSpacing.x2)
            .transition(.move(edge: .bottom).combined(with: .opacity))
        }
    }

    // MARK: Panel

    @ViewBuilder private func panel(_ f: SettingsFormCopy, maxHeight: CGFloat?) -> some View {
        let content = VStack(spacing: QhSpacing.x4) {
            Picker("", selection: tabBinding) {
                Text(f.sizeTab).tag(Tab.size)
                Text(f.fontTitle).tag(Tab.font)
            }
            .pickerStyle(.segmented).labelsHidden()
            if tab == .size { sizeTab(f) } else { fontTab(f) }
        }
        .padding(.top, QhSpacing.x4).padding(.horizontal, QhSpacing.x5).padding(.bottom, QhSpacing.x2)
        // Past AX2 the controls stop growing: the panel would push the page off the screen and labels break word by word.
        .dynamicTypeSize(...DynamicTypeSize.accessibility2)
        .animation(spring, value: tab)
        .animation(spring, value: separatelyOpen)

        Group {
            if let maxHeight {
                ScrollView { content }.frame(maxHeight: maxHeight)
            } else {
                content
            }
        }
        .frame(maxWidth: .infinity)
        .background(
            UnevenRoundedRectangle(topLeadingRadius: 28, topTrailingRadius: 28, style: .continuous)
                .fill(qh.colors.surface)
                .overlay(UnevenRoundedRectangle(topLeadingRadius: 28, topTrailingRadius: 28, style: .continuous)
                    .stroke(qh.colors.isDark ? qh.colors.hairline : .clear, lineWidth: 1))
                .shadow(color: qh.colors.isDark ? .clear : .black.opacity(0.10), radius: 14, y: -3)
                .ignoresSafeArea(edges: .bottom)
        )
    }

    private var tabBinding: Binding<Tab> {
        Binding(get: { tab }, set: { next in
            guard next != tab else { return }
            Track.tap("text_size_tab")
            QhHaptics.shared.perform(.segment)
            tab = next
        })
    }

    // MARK: Size tab

    private func sizeTab(_ f: SettingsFormCopy) -> some View {
        let ladder = TextPresets.shared.ladder
        let exact = ladder.firstIndex { Int($0.uiStep) == uiStep && Int($0.arabic) == reading.size && Int($0.translation) == reading.translationSize }
        let nearest = exact ?? Int(TextPresets.shared.ladderIndex(uiStep: Int32(uiStep), arabic: Int32(reading.size),
                                                                  translation: Int32(reading.translationSize)))
        let name = exact.map { f.ladderName(index: Int32($0)) } ?? f.customSize
        return VStack(spacing: QhSpacing.x3) {
            Text(name).qhText({ $0.title2.sized(20) }).contentTransition(.opacity)
            HStack(spacing: QhSpacing.x2) {
                aButton(size: .footnote, label: f.smaller, enabled: nearest > 0) { step(to: nearest - 1, of: ladder) }
                SizeScale(count: ladder.count, index: nearest, custom: exact == nil, name: name,
                          set: { step(to: $0, of: ladder) })
                aButton(size: .title2, label: f.larger, enabled: nearest < ladder.count - 1) { step(to: nearest + 1, of: ladder) }
            }
            Button {
                Track.tap("text_size_fine_open")
                separatelyOpen.toggle()
            } label: {
                HStack(spacing: QhSpacing.x1) {
                    Text(f.separately).qhText({ $0.body }, color: { $0.primary }).lineLimit(1).minimumScaleFactor(0.6)
                    Image(systemName: "chevron.down").qhIcon(13, weight: .semibold).foregroundStyle(qh.colors.primary)
                        .rotationEffect(.degrees(separatelyOpen ? 180 : 0))
                }
                .frame(minHeight: 44)
            }
            .buttonStyle(.borderless)
            if separatelyOpen { fineRows(f) }
        }
    }

    private func step(to index: Int, of ladder: [TextPreset]) {
        guard ladder.indices.contains(index) else { return }
        let p = ladder[index]
        if Int(p.uiStep) == uiStep && Int(p.arabic) == reading.size && Int(p.translation) == reading.translationSize { return }
        Track.tap("text_size_step")
        QhHaptics.shared.perform(index == 0 || index == ladder.count - 1 ? .tick : .step)
        withAnimation(spring) { model.apply(preset: p) }
    }

    private func aButton(size: Font.TextStyle, label: String, enabled: Bool, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            Text("A").font(.system(size)).fontWeight(.semibold)
                .foregroundStyle(enabled ? qh.colors.ink : qh.colors.inkTertiary)
                .frame(width: 44, height: 44)
                .background(Circle().fill(qh.colors.surfaceMuted))
        }
        .buttonStyle(.borderless)
        .disabled(!enabled)
        .accessibilityLabel(label)
    }

    // MARK: Separately

    private func fineRows(_ f: SettingsFormCopy) -> some View {
        let max = Int(UiPrefsKt.UI_TEXT_STEP_MAX)
        return VStack(spacing: 0) {
            fineRow(label: f.arabicTitle, percent: reading.size * 100 / 32,
                    canDown: reading.size > ReadingPrefs.minSize, canUp: reading.size < ReadingPrefs.maxSize,
                    smaller: f.smaller, larger: f.larger,
                    down: { reading.setSize(reading.size - 2) }, up: { reading.setSize(reading.size + 2) })
            fineRow(label: f.translationTitle, percent: reading.translationSize * 100 / 18,
                    canDown: reading.translationSize > ReadingPrefs.minTranslationSize,
                    canUp: reading.translationSize < ReadingPrefs.maxTranslationSize,
                    smaller: f.smaller, larger: f.larger,
                    down: { reading.setTranslationSize(reading.translationSize - 1) },
                    up: { reading.setTranslationSize(reading.translationSize + 1) })
            fineRow(label: f.menusTitle, percent: 100 + uiStep * 10, canDown: uiStep > 0, canUp: uiStep < max,
                    smaller: f.smaller, larger: f.larger,
                    down: { model.setUiTextStep(uiStep - 1) }, up: { model.setUiTextStep(uiStep + 1) })
        }
        .padding(.horizontal, QhSpacing.x4)
        .background(qh.colors.surfaceMuted, in: RoundedRectangle(cornerRadius: 16, style: .continuous))
        .transition(.opacity.combined(with: .move(edge: .top)))
    }

    private func fineRow(label: String, percent: Int, canDown: Bool, canUp: Bool, smaller: String, larger: String,
                         down: @escaping () -> Void, up: @escaping () -> Void) -> some View {
        HStack(spacing: QhSpacing.x2) {
            Text(label).qhText({ $0.body }).frame(maxWidth: .infinity, alignment: .leading)
            HStack(spacing: 0) {
                pill("minus", label: "\(label) \(smaller)", enabled: canDown, action: down)
                Text("\(percent)%").qhText({ $0.body }).qhTabular().frame(minWidth: 56)
                    .contentTransition(.numericText(value: Double(percent)))
                    .accessibilityHidden(true)
                pill("plus", label: "\(label) \(larger)", enabled: canUp, action: up)
            }
            .background(qh.colors.surface, in: Capsule())
        }
        .frame(minHeight: 52)
        .accessibilityElement(children: .contain)
    }

    private func pill(_ symbol: String, label: String, enabled: Bool, action: @escaping () -> Void) -> some View {
        Button {
            Track.tap(symbol == "plus" ? "text_size_larger" : "text_size_smaller")
            QhHaptics.shared.perform(.step)
            withAnimation(spring) { action() }
        } label: {
            Image(systemName: symbol).qhIcon(15, weight: .semibold)
                .foregroundStyle(enabled ? qh.colors.ink : qh.colors.inkTertiary)
                .frame(width: 44, height: 36)
                .contentShape(Rectangle())
        }
        .buttonStyle(.borderless)
        .disabled(!enabled)
        .accessibilityLabel(label)
    }

    // MARK: Font tab

    private func fontTab(_ f: SettingsFormCopy) -> some View {
        let columns = Array(repeating: GridItem(.flexible(), spacing: QhSpacing.x2), count: dynamicType.isAccessibilitySize ? 2 : 4)
        let current = reading.styleStorage
        return VStack(spacing: QhSpacing.x3) {
            LazyVGrid(columns: columns, spacing: QhSpacing.x2) {
                ForEach(ReadingFontChoice.all) { choice in
                    let style = ReadingFontStyle.companion.fromStorage(value: choice.storage)
                    fontTile(choice, name: f.fontName(style: style), selected: choice.storage == current)
                }
            }
            Text(f.fontHint(style: reading.style)).qhText({ $0.body.sized(14) }, color: { $0.inkSecondary })
                .multilineTextAlignment(.center).frame(maxWidth: .infinity).frame(minHeight: 36, alignment: .top)
        }
    }

    private func fontTile(_ choice: ReadingFontChoice, name: String, selected: Bool) -> some View {
        Button {
            Track.tap("settings_set_style")
            QhHaptics.shared.perform(.segment)
            withAnimation(.easeInOut(duration: reduceMotion ? 0 : 0.2)) { reading.setStyle(storage: choice.storage) }
        } label: {
            VStack(spacing: QhSpacing.x1) {
                Text("بِسْمِ").font(choice.font(size: 26)).foregroundStyle(qh.colors.ink)
                    .environment(\.layoutDirection, .rightToLeft).frame(maxHeight: .infinity)
                    .minimumScaleFactor(0.6).lineLimit(1)
                Text(name).font(.system(size: 12, weight: .semibold)).lineLimit(1).minimumScaleFactor(0.7)
                    .foregroundStyle(selected ? qh.colors.primary : qh.colors.inkSecondary)
            }
            .dynamicTypeSize(.large)  // a tile is a fixed sample of the face, not text to enlarge
            .padding(.vertical, QhSpacing.x2).padding(.horizontal, 2)
            .frame(maxWidth: .infinity).frame(height: 86)
            .background(selected ? qh.colors.primaryContainer : qh.colors.surfaceMuted,
                        in: RoundedRectangle(cornerRadius: 16, style: .continuous))
            .overlay(RoundedRectangle(cornerRadius: 16, style: .continuous).strokeBorder(selected ? qh.colors.primary : .clear, lineWidth: 2))
        }
        .buttonStyle(.borderless)
        .accessibilityLabel(name)
        .accessibilityAddTraits(selected ? [.isButton, .isSelected] : .isButton)
    }
}

// MARK: - Size scale

/// The 9-step scale: a 4 pt track filled up to the step, nine dots (each a 44 pt target) and a 28 pt thumb with a ring. A drag along the
/// track snaps to steps, a tap on a dot jumps. One accessibility element (adjustable), its value is the name of the step.
private struct SizeScale: View {
    @Environment(\.qh) private var qh
    let count: Int
    let index: Int
    let custom: Bool
    let name: String
    let set: (Int) -> Void

    private let inset: CGFloat = 22

    var body: some View {
        GeometryReader { geo in
            let gap = (geo.size.width - inset * 2) / CGFloat(count - 1)
            let x = { (i: Int) in inset + CGFloat(i) * gap }
            ZStack(alignment: .leading) {
                Capsule().fill(qh.colors.surfaceStrong).frame(height: 4).padding(.horizontal, inset)
                Capsule().fill(qh.colors.primary).frame(width: custom ? 0 : x(index) - inset, height: 4).padding(.leading, inset)
                ForEach(0..<count, id: \.self) { i in
                    Circle().fill(i <= index && !custom ? qh.colors.primary : qh.colors.inkTertiary)
                        .frame(width: 8, height: 8).position(x: x(i), y: geo.size.height / 2)
                }
                Circle().fill(custom ? qh.colors.surfaceMuted : Color.white).frame(width: 28, height: 28)
                    .overlay(Circle().strokeBorder(custom ? qh.colors.inkTertiary : qh.colors.primary, lineWidth: 6))
                    .shadow(color: .black.opacity(0.15), radius: 3, y: 1)
                    .position(x: x(index), y: geo.size.height / 2)
            }
            .contentShape(Rectangle())
            .gesture(DragGesture(minimumDistance: 0).onChanged { value in
                set(min(max(Int(((value.location.x - inset) / gap).rounded()), 0), count - 1))
            })
        }
        .frame(height: 44)
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(name)
        .accessibilityValue(name)
        .accessibilityAdjustableAction { direction in
            switch direction {
            case .increment: set(min(index + 1, count - 1))
            case .decrement: set(max(index - 1, 0))
            @unknown default: break
            }
        }
    }
}

/// The reader paper behind the preview card; reads `\.qh` after `qhReadingSurface()` so it is the same paper as the card.
private struct PaperFill: View {
    @Environment(\.qh) private var qh
    var body: some View { RoundedRectangle(cornerRadius: 20, style: .continuous).fill(qh.colors.readerBg) }
}
