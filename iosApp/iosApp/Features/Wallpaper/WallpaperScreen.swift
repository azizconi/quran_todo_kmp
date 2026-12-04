import ComposeApp
import CoreTransferable
import SwiftUI
import UniformTypeIdentifiers

/// "Wallpaper": a big 9:16 preview of an ayah on a phone screen, the six styles under it, the row that picks the ayah, and two buttons.
/// Dark and Paper are free; the other four can be previewed by anyone, saved and shared with Hifz+ (a tap on a locked style opens the
/// paywall). The picture is 1290 x 2796 pixels, without a logo, with the top third left empty for the clock of the lock screen.
struct WallpaperScreen: View {
    @Environment(\.qh) private var qh
    @Environment(\.dismiss) private var dismiss
    @Environment(Copy.self) private var copy
    @State private var model: WallpaperModel
    @State private var showPicker = false
    @State private var showPaywall = false
    @State private var toaster = Toaster()
    @State private var thumbnail: UIImage?
    private var store: HifzPlusStore { HifzPlusStore.shared }

    init(request: WallpaperRequest) {
        _model = State(initialValue: WallpaperModel(surah: request.surah, ayah: request.ayah))
    }

    private var face: QhQuranFace { ReadingPrefs.shared.face }
    private var quranLabel: String { copy.reader.quranRef }

    var body: some View {
        let t = WallpaperCopy.of(copy.language)
        NavigationStack {
        ZStack(alignment: .bottom) {
            qh.colors.bg.ignoresSafeArea()
            VStack(spacing: QhSpacing.x3) {
                preview(t)
                stylesRow(t)
                ayahRow(t)
                buttons(t)
            }
            .padding(.bottom, QhSpacing.x3)
            .qhReadableWidth()
        }
        .navigationTitle(t.title)
        .navigationBarTitleDisplayMode(.inline)
        .toolbar { ToolbarItem(placement: .cancellationAction) { closeButton(t) } }
        }
        .qhToastHost(toaster)
        .onAppear { store.start(); model.start(language: copy.language) }
        .task(id: ThumbnailKey(style: model.style, reference: model.reference, loaded: model.content != nil)) { renderThumbnail() }
        .onChange(of: copy.language) { _, language in model.reload(language: language) }
        .sheet(isPresented: $showPicker) { WallpaperAyahPicker(model: model) }
        .fullScreenCover(isPresented: $showPaywall) { PaywallView() }
    }

    // MARK: Parts

    @ViewBuilder private func closeButton(_ t: WallpaperCopy) -> some View {
        if #available(iOS 26.0, *) {
            Button(role: .close) { Track.tap("wallpaper_close"); dismiss() }
        } else {
            Button { Track.tap("wallpaper_close_2"); dismiss() } label: { Label(t.close, systemImage: "xmark").labelStyle(.iconOnly) }
        }
    }

    private func preview(_ t: WallpaperCopy) -> some View {
        GeometryReader { proxy in
            let size = WallpaperCard.size
            let scale = min(proxy.size.height / size.height, proxy.size.width / size.width)
            ZStack {
                if let content = model.content {
                    WallpaperCard(style: model.style, content: content, face: face, quranLabel: quranLabel)
                        .frame(width: size.width, height: size.height)
                        .scaleEffect(scale)
                        .frame(width: size.width * scale, height: size.height * scale)
                        .clipShape(RoundedRectangle(cornerRadius: 26, style: .continuous))
                        .overlay(RoundedRectangle(cornerRadius: 26, style: .continuous).strokeBorder(qh.colors.hairline, lineWidth: 1))
                        .shadow(color: .black.opacity(0.18), radius: 16, y: 6)
                        .id(model.style)
                        .transition(.opacity)
                } else if model.failed {
                    Text(t.loadFailed).qhText({ $0.callout }, color: { $0.inkSecondary }).multilineTextAlignment(.center)
                } else {
                    ProgressView()
                }
            }
            .frame(maxWidth: .infinity, maxHeight: .infinity)
        }
        .padding(.horizontal, QhSpacing.screen)
        .animation(.easeInOut(duration: 0.2), value: model.style)
    }

    private func stylesRow(_ t: WallpaperCopy) -> some View {
        ScrollView(.horizontal, showsIndicators: false) {
            HStack(spacing: QhSpacing.x3) {
                // Without a live store the Hifz+ looks are not offered at all (no entry point to Hifz+).
                ForEach(WallpaperStyle.allCases.filter { store.isAvailable || $0.isFree }) { style in
                    styleTile(style, t)
                }
            }
            .padding(.horizontal, QhSpacing.screen)
        }
        .fixedSize(horizontal: false, vertical: true)
    }

    private func styleTile(_ style: WallpaperStyle, _ t: WallpaperCopy) -> some View {
        let selected = model.style == style
        let locked = !WallpaperStyle.canExport(style, isPlus: store.isPlus)
        let size = WallpaperCard.size
        let scale: CGFloat = 0.115
        return Button { Track.tap("wallpaper_style");
            QhHaptics.shared.perform(.segment)
            model.style = style
            if WallpaperStyle.needsPaywall(style, isPlus: store.isPlus) { showPaywall = true }
        } label: {
            VStack(spacing: 5) {
                ZStack(alignment: .topTrailing) {
                    WallpaperCard(style: style, content: model.content ?? .sample, face: face, quranLabel: quranLabel)
                        .frame(width: size.width, height: size.height)
                        .scaleEffect(scale)
                        .frame(width: size.width * scale, height: size.height * scale)
                        .clipShape(RoundedRectangle(cornerRadius: 9, style: .continuous))
                        .overlay(RoundedRectangle(cornerRadius: 9, style: .continuous)
                            .strokeBorder(selected ? qh.colors.primary : qh.colors.hairline, lineWidth: selected ? 2 : 1))
                    if locked {
                        // A small gold «Hifz+» label, not a lock: the style is part of Hifz+, nothing is shut.
                        Text(t.plusBadge).font(.custom("Manrope-Bold", size: 9, relativeTo: .caption2)).lineLimit(1)
                            .foregroundStyle(qh.isDark ? Color.black.opacity(0.8) : Color.white)
                            .padding(.horizontal, 5).padding(.vertical, 2).background(qh.colors.gold, in: Capsule()).padding(3)
                            .accessibilityHidden(true)
                    }
                }
                Text(t.name(style)).font(.custom("Manrope-SemiBold", size: 10.5, relativeTo: .caption2))
                    .foregroundStyle(selected ? qh.colors.ink : qh.colors.inkSecondary).multilineTextAlignment(.center).fixedSize(horizontal: false, vertical: true)
                    .frame(width: 70)
            }
        }
        .buttonStyle(.plain)
        .accessibilityLabel(t.name(style) + (locked ? ", " + t.plusBadge : ""))
        .accessibilityAddTraits(selected ? .isSelected : [])
    }

    /// A system-looking row: label «Аят», the value «Сура · N» and a chevron; it opens the picker.
    private func ayahRow(_ t: WallpaperCopy) -> some View {
        Button { Track.tap("wallpaper_show_picker"); showPicker = true } label: {
            LabeledContent {
                HStack(spacing: QhSpacing.x1) {
                    Text("\(model.name(of: model.surah)) \u{00B7} \(model.reference)").qhText({ $0.body }, color: { $0.inkSecondary })
                    Image(systemName: "chevron.right").font(.system(size: 13, weight: .semibold)).foregroundStyle(qh.colors.inkTertiary)
                        .accessibilityHidden(true)
                }
            } label: {
                Text(t.ayahRow).qhText({ $0.body })
            }
            .padding(.horizontal, QhSpacing.x4).padding(.vertical, QhSpacing.x2).frame(minHeight: 52)
            .background(qh.colors.surface, in: qh.shapes.mdShape)
            .contentShape(qh.shapes.mdShape)
        }
        .buttonStyle(.plain)
        .padding(.horizontal, QhSpacing.screen)
        .accessibilityElement(children: .combine)
        .accessibilityAddTraits(.isButton)
    }

    private func buttons(_ t: WallpaperCopy) -> some View {
        HStack(spacing: QhSpacing.x3) {
            QhButton(t.save, size: .m, icon: "arrow.down.to.line", loading: model.busy, fullWidth: true) { Track.tap("wallpaper_save"); Task { await save(t) } }
                .disabled(model.content == nil)
            shareControl(t)
        }
        .padding(.horizontal, QhSpacing.screen)
    }

    /// A locked style opens the paywall; otherwise the system `ShareLink` renders the picture only when a share target needs it.
    @ViewBuilder private func shareControl(_ t: WallpaperCopy) -> some View {
        let label = HStack(spacing: QhSpacing.x2) {
            Image(systemName: "square.and.arrow.up").qhIcon(15, weight: .semibold, relativeTo: .body).foregroundStyle(qh.colors.primary).accessibilityHidden(true)
            Text(t.share).qhText({ $0.callout.weight("SemiBold") }, color: { $0.primary })
        }
        .frame(maxWidth: .infinity, minHeight: QhSpacing.minTouch - 4)
        if WallpaperStyle.canExport(model.style, isPlus: store.isPlus) {
            let model = model, face = face, quranLabel = quranLabel
            ShareLink(item: WallpaperExport { await MainActor.run { model.shareFile(face: face, quranLabel: quranLabel) } },
                      preview: SharePreview(t.title, image: Image(uiImage: thumbnail ?? UIImage()))) { label }.trackTap("wallpaper_share")
                .buttonStyle(.bordered).buttonBorderShape(.capsule).controlSize(.regular).tint(qh.colors.primary)
                .disabled(model.content == nil)
        } else {
            Button { Track.tap("wallpaper_show_paywall"); showPaywall = true } label: { label }
                .buttonStyle(.bordered).buttonBorderShape(.capsule).controlSize(.regular).tint(qh.colors.primary)
        }
    }

    // MARK: Actions

    /// Saving or sharing a locked style opens the paywall instead.
    private func gate() -> Bool {
        guard WallpaperStyle.canExport(model.style, isPlus: store.isPlus) else { showPaywall = true; return false }
        return true
    }

    private func save(_ t: WallpaperCopy) async {
        guard gate() else { return }
        switch await model.save(face: face, quranLabel: quranLabel) {
        case .saved: QhHaptics.shared.perform(.success); say(t.saved)
        case .denied: say(t.photosDenied)
        case .failed: QhHaptics.shared.perform(.reject); say(t.saveFailed)
        }
    }

    private func say(_ text: String) {
        toaster.show(text)
        AccessibilityNotification.Announcement(text).post()
    }

    /// A small picture of the current wallpaper for the share sheet header, rendered once per change at a low scale.
    private func renderThumbnail() {
        guard let content = model.content else { return }
        let renderer = ImageRenderer(content: WallpaperCard(style: model.style, content: content, face: face, quranLabel: quranLabel)
            .frame(width: WallpaperCard.size.width, height: WallpaperCard.size.height))
        renderer.scale = 0.3
        renderer.isOpaque = true
        thumbnail = renderer.uiImage
        #if DEBUG
        // DEBUG screenshots: `-qhRenderWidgets <dir>` writes the ayah picture (the wallpaper card) to <dir>/ayah-card.png.
        if let dir = UserDefaults.standard.string(forKey: "qhRenderWidgets") {
            let big = ImageRenderer(content: WallpaperCard(style: model.style, content: content, face: face, quranLabel: quranLabel)
                .frame(width: WallpaperCard.size.width, height: WallpaperCard.size.height))
            big.scale = WallpaperCard.scale
            big.isOpaque = true
            try? FileManager.default.createDirectory(atPath: dir, withIntermediateDirectories: true)
            if let data = big.uiImage?.pngData() { try? data.write(to: URL(fileURLWithPath: dir).appendingPathComponent("ayah-card.png")) }
        }
        #endif
    }
}

private struct ThumbnailKey: Hashable {
    let style: WallpaperStyle
    let reference: String
    let loaded: Bool
}

// MARK: - Picking the ayah

/// The sheet of the row "Ayah": three wheels, the surah, the first ayah and the last ayah (up to eight ayahs).
private struct WallpaperAyahPicker: View {
    @Environment(\.qh) private var qh
    @Environment(\.dismiss) private var dismiss
    @Environment(Copy.self) private var copy
    let model: WallpaperModel
    @State private var surah: Int
    @State private var from: Int
    @State private var to: Int

    init(model: WallpaperModel) {
        self.model = model
        _surah = State(initialValue: model.surah)
        _from = State(initialValue: model.from)
        _to = State(initialValue: model.to)
    }

    var body: some View {
        let t = WallpaperCopy.of(copy.language)
        let count = model.ayahCount(of: surah)
        let last = min(count, from + WallpaperContent.maxAyahs - 1)
        NavigationStack {
            VStack(spacing: QhSpacing.x2) {
                HStack(spacing: 0) {
                    wheel(t.surah, $surah, Array(1...114)) { "\($0) \u{00B7} \(model.name(of: $0))" }.frame(maxWidth: .infinity).layoutPriority(1)
                    wheel(t.from, $from, Array(1...count)) { "\($0)" }.frame(width: 84)
                    wheel(t.to, $to, Array(from...max(from, last))) { "\($0)" }.frame(width: 84)
                }
            }
            .padding(.horizontal, QhSpacing.x3)
            .navigationTitle(t.pickTitle)
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .confirmationAction) {
                    Button(t.done) { Track.tap("wallpaper_done");
                        model.choose(surah: surah, from: from, to: to, language: copy.language)
                        dismiss()
                    }
                }
            }
            .onChange(of: surah) { _, new in
                let n = model.ayahCount(of: new)
                from = min(from, n); to = min(max(to, from), n)
            }
            .onChange(of: from) { _, new in to = min(max(to, new), min(count, new + WallpaperContent.maxAyahs - 1)) }
        }
        .presentationDetents([.medium])
        .trackDismiss()
    }

    private func wheel(_ title: String, _ selection: Binding<Int>, _ values: [Int], label: @escaping (Int) -> String) -> some View {
        VStack(spacing: 0) {
            Text(title).qhText({ $0.overline }, color: { $0.inkSecondary })
            Picker(title, selection: Track.bind(selection, "wallpaper_selection")) {
                ForEach(values, id: \.self) { Text(label($0)).tag($0) }
            }
            .pickerStyle(.wheel)
        }
    }
}

// MARK: - Share

/// The wallpaper picture for `ShareLink`: the PNG is rendered when a share target asks for the file.
struct WallpaperExport: Transferable {
    let make: @Sendable () async -> URL?

    static var transferRepresentation: some TransferRepresentation {
        FileRepresentation(exportedContentType: .png) { export in
            guard let url = await export.make() else { throw CocoaError(.fileNoSuchFile) }
            return SentTransferredFile(url)
        }
    }
}
