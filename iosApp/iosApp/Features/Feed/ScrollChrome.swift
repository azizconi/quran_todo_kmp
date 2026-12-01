import ComposeApp
import Observation
import SwiftUI

// The glass chrome of «Листать»: the pill with the place at the top, the scale of the surah at the right, three round icon
// buttons at the bottom, and the preview of the «Поделиться» card. A tap on the page hides all of it (a clean screen to read).

/// A round glass button of the top row (back «‹», «⋯»).
struct ScrollRoundGlass<Content: View>: View {
    let content: Content
    init(@ViewBuilder content: () -> Content) { self.content = content() }

    var body: some View {
        content
            .frame(width: QhSpacing.minTouch, height: QhSpacing.minTouch)
            .qhGlass(in: Circle(), interactive: true)
            .contentShape(Circle())
    }
}

/// The top row: back to the Quran «‹», the glass pill «Аль-Бакара · 2:255 ▾» (name, surah number, ayah) (it opens the picker of the surah and the ayah), and «⋯».
struct ScrollTopBar<MenuContent: View>: View {
    @Environment(\.qh) private var qh
    @Environment(\.qhReduceMotion) private var reduced
    let surahName: String
    let surah: Int
    let ayah: Int
    let closeLabel: String
    let menuLabel: String
    let pickHint: String
    let onClose: () -> Void
    let onPick: () -> Void
    let menu: MenuContent

    init(surahName: String, surah: Int, ayah: Int, closeLabel: String, menuLabel: String, pickHint: String,
         onClose: @escaping () -> Void, onPick: @escaping () -> Void, @ViewBuilder menu: () -> MenuContent) {
        self.surahName = surahName; self.surah = surah; self.ayah = ayah; self.closeLabel = closeLabel; self.menuLabel = menuLabel
        self.pickHint = pickHint; self.onClose = onClose; self.onPick = onPick; self.menu = menu()
    }

    var body: some View {
        HStack(spacing: QhSpacing.x2) {
            Button(action: onClose) {
                ScrollRoundGlass { Image(systemName: "chevron.backward").qhIcon(17, weight: .semibold).foregroundStyle(qh.colors.ink) }
            }
            .buttonStyle(.plain)
            .accessibilityLabel(closeLabel)
            Spacer(minLength: 0)
            Button(action: onPick) {
                HStack(spacing: 6) {
                    // Mockup MotionScroll (scRoll): only the number rolls; the name of the surah stays (it cross-fades when the surah changes).
                    HStack(spacing: 4) {
                        Text(surahName)
                            .qhText({ $0.callout.weight("SemiBold") })
                            .contentTransition(.opacity)
                            .animation(reduced ? QhMotion.fade : QhMotion.standard(QhMotion.short), value: surahName)
                            .lineLimit(1).minimumScaleFactor(0.7)
                        Text("\u{00B7}").qhText({ $0.callout.weight("SemiBold") }).accessibilityHidden(true)
                        HStack(spacing: 0) {
                        Text("\(surah):").qhText({ $0.callout.weight("SemiBold") }).qhTabular().fixedSize()
                        Text("\(ayah)")
                            .qhText({ $0.callout.weight("SemiBold") })
                            .qhTabular()
                            .contentTransition(reduced ? .opacity : .numericText(value: Double(ayah)))
                            .animation(reduced ? QhMotion.fade : QhMotion.arrive(0.45), value: ayah)
                            .fixedSize()
                        }
                    }
                    .accessibilityHidden(true)
                    Image(systemName: "chevron.down").qhIcon(11, weight: .bold, relativeTo: .caption).foregroundStyle(qh.colors.inkSecondary)
                }
                .padding(.horizontal, QhSpacing.x4)
                .frame(minHeight: QhSpacing.minTouch)
                .qhGlass(in: Capsule(), interactive: true)
                .contentShape(Capsule())
            }
            .buttonStyle(.plain)
            .accessibilityLabel("\(surahName), \(ayah)")
            .accessibilityHint(pickHint)
            .accessibilityAddTraits(.isButton)
            Spacer(minLength: 0)
            Menu {
                menu
            } label: {
                ScrollRoundGlass { Image(systemName: "ellipsis").qhIcon(17, weight: .semibold).foregroundStyle(qh.colors.ink) }
            }
            .accessibilityLabel(menuLabel)
        }
        .padding(.horizontal, QhSpacing.x4)
        // The top bar stops growing at the first accessibility size, as the bottom bar does: the name of the surah must stay readable.
        .dynamicTypeSize(...DynamicTypeSize.accessibility1)
    }
}

/// The scale of the surah at the right edge, a scrubber: the part read so far is filled. Press it and drag to go to any ayah of the
/// surah; a bubble «2:255» follows the finger, a light tick marks every ayah crossed, and the pager jumps on release. Only a drag that
/// starts here scrubs (the scale is not inside the pager), so the swipe of the pages is untouched. A tap shows «Аят 255 из 286 · джуз 3».
/// For VoiceOver it is adjustable: one ayah up or down.
struct ScrollScale: View {
    @Environment(\.qh) private var qh
    @Environment(\.qhReduceMotion) private var reduced
    let surah: Int
    let ayah: Int
    let total: Int
    let tip: String
    let onStart: () -> Void
    let onTick: () -> Void
    let onEnd: (Int) -> Void
    @State private var showTip = false
    @State private var hideTask: Task<Void, Never>?
    @State private var scrub: Int?

    static let touchWidth: CGFloat = 24

    private func fraction(_ a: Int) -> CGFloat { total <= 1 ? 0 : CGFloat(min(max(a, 1), total) - 1) / CGFloat(total - 1) }

    private func ayahAt(_ y: CGFloat, _ height: CGFloat) -> Int {
        guard total > 1, height > 0 else { return 1 }
        let f = min(max(y / height, 0), 1)
        return Int((f * CGFloat(total - 1)).rounded()) + 1
    }

    var body: some View {
        GeometryReader { geo in
            let h = geo.size.height
            let shown = scrub ?? ayah
            let f = fraction(shown)
            let held = scrub != nil
            let anim: Animation? = (reduced || held) ? nil : QhMotion.arrive(0.5)
            ZStack(alignment: .topTrailing) {
                // The track and what is read of it.
                Capsule().fill(qh.colors.hairline).frame(width: 3, height: h)
                    .frame(width: Self.touchWidth, height: h, alignment: .trailing)
                Capsule().fill(qh.colors.primary).frame(width: 3, height: max(h * f, 3))
                    .frame(width: Self.touchWidth, height: h, alignment: .topTrailing)
                    .animation(anim, value: f)
                Circle().fill(qh.colors.primary).frame(width: held ? 14 : 9, height: held ? 14 : 9)
                    .frame(width: Self.touchWidth, height: 14, alignment: .trailing)
                    .offset(y: min(max(h * f - 7, 0), max(h - 14, 0)))
                    .animation(anim, value: f)
                if held {
                    Text("\(surah):\(shown)")
                        .qhText({ $0.title2.weight("SemiBold") })
                        .qhTabular()
                        .fixedSize()
                        .padding(.horizontal, QhSpacing.x4).padding(.vertical, QhSpacing.x2)
                        .qhGlass(in: Capsule())
                        .offset(x: -(Self.touchWidth + 8), y: min(max(h * f - 20, 0), max(h - 40, 0)))
                        .transition(.opacity)
                } else if showTip {
                    Text(tip)
                        .qhText({ $0.label.weight("SemiBold") })
                        .fixedSize()
                        .padding(.horizontal, QhSpacing.x3).padding(.vertical, QhSpacing.x2)
                        .qhGlass(in: Capsule())
                        .offset(x: -(Self.touchWidth + 8), y: min(max(h * f - 16, 0), max(h - 32, 0)))
                        .transition(reduced ? .opacity : .scale(scale: 0.9, anchor: .trailing).combined(with: .opacity))
                }
            }
            .frame(width: Self.touchWidth, height: h, alignment: .topTrailing)
            .contentShape(Rectangle())
            .onTapGesture { reveal() }
            .gesture(
                DragGesture(minimumDistance: 4)
                    .onChanged { v in
                        if scrub == nil {
                            hideTask?.cancel()
                            showTip = false
                            onStart()
                        }
                        let next = ayahAt(v.location.y, h)
                        if next != scrub {
                            scrub = next
                            onTick()
                        }
                    }
                    .onEnded { _ in
                        if let target = scrub { onEnd(target) }
                        scrub = nil
                    }
            )
        }
        .frame(width: Self.touchWidth)
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(tip)
        .accessibilityValue("\(ayah)")
        .accessibilityAdjustableAction { direction in
            switch direction {
            case .increment: if ayah < total { onEnd(ayah + 1) }
            case .decrement: if ayah > 1 { onEnd(ayah - 1) }
            @unknown default: break
            }
        }
    }

    private func reveal() {
        hideTask?.cancel()
        withQhAnimation(QhMotion.snappy) { showTip = true }
        hideTask = Task {
            try? await Task.sleep(nanoseconds: 2_400_000_000)
            guard !Task.isCancelled else { return }
            withQhAnimation(QhMotion.snappy) { showTip = false }
        }
    }
}

/// The three actions in a column on the right edge, centred (as in TikTok): round glass buttons of 44 pt, icons only (owner 2026-12-01: the
/// icons say it); «Слушать», «Сохранить», «Поделиться» stay for VoiceOver. The text of the page keeps `ScrollLayout.sideInset` free.
struct ScrollActionColumn: View {
    @Environment(\.qh) private var qh
    @Environment(\.qhReduceMotion) private var reduced
    let listening: Bool
    let bookmarked: Bool
    let listenLabel: String
    let saveLabel: String
    let shareLabel: String
    let enabled: Bool
    let onListen: () -> Void
    let onSave: () -> Void
    let onShare: () -> Void

    static let size: CGFloat = 44

    var body: some View {
        VStack(spacing: QhSpacing.x3) {
            item(symbol: listening ? "pause.fill" : "headphones", label: listenLabel, active: listening, action: onListen)
            item(symbol: bookmarked ? "bookmark.fill" : "bookmark", label: saveLabel, active: bookmarked, bounce: bookmarked, action: onSave)
            item(symbol: "square.and.arrow.up", label: shareLabel, active: false, action: onShare)
        }
        .dynamicTypeSize(...DynamicTypeSize.xLarge)
    }

    private func item(symbol: String, label: String, active: Bool, bounce: Bool = false, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            Image(systemName: symbol).qhIcon(20, weight: .medium)
                .contentTransition(reduced ? .identity : .symbolEffect(.replace))
                .symbolEffect(.bounce, value: reduced ? false : bounce)
                .foregroundStyle(!enabled ? qh.colors.inkTertiary : active ? qh.colors.primary : qh.colors.ink)
                .frame(width: Self.size, height: Self.size)
                .qhGlass(in: Circle(), interactive: true)
                .contentShape(Circle())
        }
        .buttonStyle(.plain)
        .disabled(!enabled)
        .accessibilityLabel(label)
        .accessibilityAddTraits(active ? .isSelected : [])
    }
}

// MARK: - The preview of the «Поделиться» card

/// The Kotlin `AyahSheetViewModel` of one ayah, only to build the text and the link of «Поделиться» (kept while the preview is shown).
@MainActor
@Observable
final class ScrollShareModel {
    @ObservationIgnored private let holder: VMHolder<AyahSheetViewModel>
    let ui: FlowState<AyahSheetUi>
    var vm: AyahSheetViewModel { holder.vm }

    init(surah: Int, ayah: Int) {
        let holder = VMHolder { IosUi.shared.ayahSheet(surah: Int32(surah), ayah: Int32(ayah)) }
        self.holder = holder
        ui = FlowState(holder.vm.ui)
    }
}

struct ScrollShareTarget: Identifiable, Equatable {
    let id = UUID()
    let surah: Int
    let ayah: Int
}

/// «Поделиться» for the ayah on the page (the long press and the bar button): the card as it is shared, then the picture (the wallpaper
/// screen), the text and the link. The translation is shown whole and as stored, with its source.
struct ScrollShareSheet: View {
    @Environment(\.qh) private var qh
    @Environment(\.dismiss) private var dismiss
    @Environment(Copy.self) private var copy
    let target: ScrollShareTarget
    let onPicture: () -> Void
    @State private var model: ScrollShareModel

    init(target: ScrollShareTarget, onPicture: @escaping () -> Void) {
        self.target = target
        self.onPicture = onPicture
        _model = State(initialValue: ScrollShareModel(surah: target.surah, ayah: target.ayah))
    }

    var body: some View {
        let ui = model.ui.value
        let r = copy.reading
        NavigationStack {
            ScrollView {
                VStack(spacing: QhSpacing.x4) {
                    VStack(spacing: QhSpacing.x3) {
                        if !ui.arabic.isEmpty {
                            Text(ui.arabic).qhArabic(qh.type.quranBody(ReadingPrefs.shared.face, size: 26), color: qh.colors.ink)
                                .multilineTextAlignment(.center).frame(maxWidth: .infinity)
                        }
                        if let translation = ui.translation {
                            Text(ScrollAyahPage.marked(translation, size: 17)).qhText({ $0.body }).multilineTextAlignment(.center)
                        }
                        Text("\(ui.surahName) \u{00B7} \(target.surah):\(target.ayah)")
                            .qhText({ $0.label }, color: { $0.inkTertiary })
                        if let source = ui.translationSource {
                            Text(source).qhText({ $0.label }, color: { $0.inkTertiary }).multilineTextAlignment(.center)
                        }
                    }
                    .padding(QhSpacing.cardLarge)
                    .frame(maxWidth: .infinity)
                    .background(qh.colors.readerBg, in: qh.shapes.mdShape)
                    if ui.loaded {
                        VStack(spacing: QhSpacing.x2) {
                            QhButton(r.shareImage, variant: .tonal, size: .m, icon: "photo", fullWidth: true) {
                                dismiss()
                                DispatchQueue.main.asyncAfter(deadline: .now() + 0.4) { onPicture() }
                            }
                            ShareLink(item: model.vm.shareText(language: copy.language)) {
                                shareRow("text.alignleft", r.shareText)
                            }
                            .simultaneousGesture(TapGesture().onEnded { model.vm.log(action: "share_text", from: "scroll") })
                            ShareLink(item: model.vm.shareLink()) {
                                shareRow("link", r.shareLink)
                            }
                            .simultaneousGesture(TapGesture().onEnded { model.vm.log(action: "share_link", from: "scroll") })
                        }
                    }
                }
                .padding(.horizontal, QhSpacing.screen).padding(.vertical, QhSpacing.x4)
            }
            .navigationTitle(r.share)
            .navigationBarTitleDisplayMode(.inline)
            .toolbar { ToolbarItem(placement: .topBarTrailing) { closeButton } }
        }
        .presentationDetents([.medium, .large])
        .presentationDragIndicator(.visible)
    }

    private func shareRow(_ symbol: String, _ title: String) -> some View {
        HStack(spacing: QhSpacing.x2) {
            Image(systemName: symbol).qhIcon(16, weight: .semibold)
            Text(title).qhText({ $0.callout.weight("SemiBold") }, color: { $0.primary })
        }
        .foregroundStyle(qh.colors.primary)
        .frame(maxWidth: .infinity, minHeight: QhSpacing.minTouch)
        .background(qh.colors.surfaceMuted, in: Capsule())
    }

    @ViewBuilder private var closeButton: some View {
        if #available(iOS 26.0, *) {
            Button(role: .close) { dismiss() }
        } else {
            Button { dismiss() } label: { Label(copy.a11y.sheetClose, systemImage: "xmark").labelStyle(.iconOnly) }
        }
    }
}
