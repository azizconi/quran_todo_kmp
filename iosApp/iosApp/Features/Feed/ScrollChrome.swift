import ComposeApp
import Observation
import SwiftUI

// The glass chrome of «Листать»: the pill with the place at the top, the scale of the surah at the right, the bar with three named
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

/// The top row: back to the Quran «‹», the glass pill «Аль-Бакара · 255 ▾» (it opens the picker of the surah and the ayah), and «⋯».
struct ScrollTopBar<MenuContent: View>: View {
    @Environment(\.qh) private var qh
    @Environment(\.qhReduceMotion) private var reduced
    let surahName: String
    let ayah: Int
    let closeLabel: String
    let menuLabel: String
    let pickHint: String
    let onClose: () -> Void
    let onPick: () -> Void
    let menu: MenuContent

    init(surahName: String, ayah: Int, closeLabel: String, menuLabel: String, pickHint: String,
         onClose: @escaping () -> Void, onPick: @escaping () -> Void, @ViewBuilder menu: () -> MenuContent) {
        self.surahName = surahName; self.ayah = ayah; self.closeLabel = closeLabel; self.menuLabel = menuLabel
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
                        Text("\(ayah)")
                            .qhText({ $0.callout.weight("SemiBold") })
                            .qhTabular()
                            .contentTransition(reduced ? .opacity : .numericText(value: Double(ayah)))
                            .animation(reduced ? QhMotion.fade : QhMotion.arrive(0.45), value: ayah)
                            .fixedSize()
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

/// The thin scale of the surah at the right edge: the part read so far is filled. A tap shows «Аят 255 из 286 · джуз 3».
struct ScrollScale: View {
    @Environment(\.qh) private var qh
    @Environment(\.qhReduceMotion) private var reduced
    let fraction: CGFloat
    let tip: String
    @State private var showTip = false
    @State private var hideTask: Task<Void, Never>?

    private let height: CGFloat = 220

    var body: some View {
        let f = min(max(fraction, 0), 1)
        ZStack(alignment: .topTrailing) {
            // The track and what is read of it.
            Capsule().fill(qh.colors.hairline).frame(width: 3, height: height)
                .frame(width: 28, height: height, alignment: .trailing)
            Capsule().fill(qh.colors.primary).frame(width: 3, height: max(height * f, 3))
                .frame(width: 28, height: height, alignment: .topTrailing)
                .animation(reduced ? QhMotion.fade : QhMotion.arrive(0.5), value: f)
            Circle().fill(qh.colors.primary).frame(width: 9, height: 9)
                .frame(width: 28, height: 9, alignment: .trailing)
                .offset(y: height * f - 4.5)
                .animation(reduced ? QhMotion.fade : QhMotion.arrive(0.5), value: f)
            if showTip {
                Text(tip)
                    .qhText({ $0.label.weight("SemiBold") })
                    .fixedSize()
                    .padding(.horizontal, QhSpacing.x3).padding(.vertical, QhSpacing.x2)
                    .qhGlass(in: Capsule())
                    .offset(x: -34, y: min(max(height * f - 16, 0), height - 32))
                    .transition(reduced ? .opacity : .scale(scale: 0.9, anchor: .trailing).combined(with: .opacity))
            }
        }
        .frame(width: 28, height: height, alignment: .topTrailing)
        .padding(.vertical, QhSpacing.x4)
        .padding(.leading, QhSpacing.x4)
        .contentShape(Rectangle())
        .onTapGesture { reveal() }
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(tip)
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

/// The bar of three named buttons: «Слушать», «Сохранить», «Поделиться». Two by two at the largest text sizes, so no name is cut.
struct ScrollBottomBar: View {
    @Environment(\.qh) private var qh
    @Environment(\.qhReduceMotion) private var reduced
    @Environment(\.dynamicTypeSize) private var typeSize
    let listening: Bool
    let bookmarked: Bool
    let listenLabel: String
    let saveLabel: String
    let shareLabel: String
    let enabled: Bool
    let onListen: () -> Void
    let onSave: () -> Void
    let onShare: () -> Void

    var body: some View {
        // One row at every size: the bar stops growing at the first accessibility size (a bar that grows further eats the ayah and
        // breaks the words), and a long press on a button shows its name large (the large content viewer of the system).
        QhBottomBar {
            HStack(spacing: 0) { listen; save; share }
        }
        .dynamicTypeSize(...DynamicTypeSize.accessibility1)
    }

    private var listen: some View {
        item(symbol: listening ? "pause.fill" : "headphones", label: listenLabel, active: listening, action: onListen)
    }

    private var save: some View {
        item(symbol: bookmarked ? "bookmark.fill" : "bookmark", label: saveLabel, active: bookmarked, bounce: bookmarked, action: onSave)
    }

    private var share: some View {
        item(symbol: "square.and.arrow.up", label: shareLabel, active: false, action: onShare)
    }

    private func item(symbol: String, label: String, active: Bool, bounce: Bool = false, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            VStack(spacing: 2) {
                Image(systemName: symbol).qhIcon(20, weight: .regular, relativeTo: .body)
                    .contentTransition(reduced ? .identity : .symbolEffect(.replace))
                    .symbolEffect(.bounce, value: reduced ? false : bounce)
                Text(label).qhText({ $0.label }, color: { _ in active ? qh.colors.primary : qh.colors.ink })
                    .multilineTextAlignment(.center).lineLimit(1).minimumScaleFactor(0.7)
            }
            .foregroundStyle(active ? qh.colors.primary : qh.colors.ink)
            .frame(maxWidth: .infinity, minHeight: QhSpacing.minTouch + 8)
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .disabled(!enabled)
        .accessibilityLabel(label)
        .accessibilityShowsLargeContentViewer { Image(systemName: symbol); Text(label) }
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
