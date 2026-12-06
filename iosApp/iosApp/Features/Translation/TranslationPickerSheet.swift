import ComposeApp
import Observation
import SwiftUI

// The sheet «Перевод смыслов» (docs/redesign/TRANSLATION_PICKER_PLAN.md §4, mockup docs/redesign/translation_picker_mockup): a live
// example of one ayah, a row of language chips, the editions as small books, «О переводе» and the screen of all languages. A tap on a
// card chooses at once and the sheet stays open; «Готово» closes it.

/// What the three pages share: the example ayah, the open language, what is on the phone and what is coming.
@MainActor
@Observable
final class TranslationPickerState {
    let surah: Int
    let ayah: Int
    /// The language chip that is open; nil until the person picks one (then the language of the chosen edition is open).
    var activeCode: String?
    var downloaded: Set<String> = []
    var bundled: Set<String> = []
    var arabic: String?
    /// The text of the example for `previewKey`; nil while it loads or when there is none (`offline`).
    var previewText: String?
    var previewOffline = false
    var previewKey = ""
    let downloading: FlowState<Set<String>>

    init(surah: Int, ayah: Int) {
        self.surah = surah
        self.ayah = ayah
        downloading = FlowState(TranslationPicker.shared.downloading)
    }

    func loadStored() async {
        downloaded = Set((try? await IosReaderBridge.shared.downloadedTranslations()) ?? [])
        bundled = Set((try? await IosReaderBridge.shared.bundledTranslations()) ?? [])
    }

    func loadArabic() async {
        arabic = try? await TranslationPickerDoors.shared.arabic(surah: Int32(surah), ayah: Int32(ayah))
    }

    func loadPreview(_ edition: TranslationEdition) async {
        let key = edition.key
        if previewKey != key { previewText = nil; previewOffline = false }
        previewKey = key
        let result = try? await TranslationPickerDoors.shared.translation(edition: edition, surah: Int32(surah), ayah: Int32(ayah))
        guard !Task.isCancelled, previewKey == key else { return }
        previewText = result?.text
        previewOffline = result == nil || result?.text == nil
    }

    func isStored(_ edition: TranslationEdition) -> Bool { bundled.contains(edition.key) || downloaded.contains(edition.key) }
    func isDownloading(_ edition: TranslationEdition) -> Bool { downloading.value.contains(edition.key) }
}

struct TranslationEditionSheet: View {
    @Environment(\.qh) private var qh
    @Environment(\.dismiss) private var dismiss
    @Environment(Copy.self) private var copy
    @State private var state: TranslationPickerState
    @State private var page: Page = .main

    enum Page: Equatable { case main, languages, about(String) }

    /// The example is the ayah the reader is on (`surah`, `ayah`), else Al-Fatiha 1:5.
    init(surah: Int = Int(TranslationPicker.shared.DEFAULT_SURAH), ayah: Int = Int(TranslationPicker.shared.DEFAULT_AYAH)) {
        let shown = TranslationPicker.shared.previewAyah(surah: Int32(surah), ayah: Int32(ayah))
        _state = State(initialValue: TranslationPickerState(surah: Int(truncating: shown.first!), ayah: Int(truncating: shown.second!)))
    }

    var body: some View {
        ZStack {
            switch page {
            case .main:
                TranslationPickerMain(state: state, page: $page, close: { dismiss() })
                    .transition(.move(edge: .leading).combined(with: .opacity))
            case .languages:
                TranslationLanguagesPage(state: state, page: $page)
                    .transition(.move(edge: .trailing).combined(with: .opacity))
            case .about(let key):
                if let edition = TranslationCatalog.shared.byKey(key: key) {
                    TranslationAboutPage(state: state, edition: edition, page: $page, close: { dismiss() })
                        .transition(.move(edge: .trailing).combined(with: .opacity))
                }
            }
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        .background(qh.colors.bg.ignoresSafeArea())
        .qhListColumn(QhAdaptive.reading)
        .qhSheetStyle([.large])
        .task { await state.loadStored() }
        .task { await state.loadArabic() }
        .onChange(of: state.downloading.value) { _, _ in Task { await state.loadStored() } }
    }
}

// MARK: - Main page

private struct TranslationPickerMain: View {
    @Environment(\.qh) private var qh
    @Environment(Copy.self) private var copy
    @Environment(\.qhReduceMotion) private var reduced
    let state: TranslationPickerState
    @Binding var page: TranslationEditionSheet.Page
    let close: () -> Void

    var body: some View {
        let p = copy.translationPicker
        let language = copy.language
        let chosen = TranslationChoiceModel.shared.edition(for: language)
        let chips = TranslationPickerModel.shared.forChips(
            ui: language, chosen: chosen, deviceTags: Locale.preferredLanguages, region: Locale.current.region?.identifier)
        let activeCode = state.activeCode ?? chips.active.code
        let activeLanguage = TextLanguage.companion.byCode(code: activeCode) ?? chips.active
        let editions = TranslationCatalog.shared.editionsIn(language: activeLanguage)
        VStack(spacing: 0) {
            header(p)
            ScrollView {
                VStack(alignment: .leading, spacing: 0) {
                    previewCard(chosen: chosen, language: language)
                    chipsRow(chips, activeCode: activeCode, p: p)
                    Text(p.editionCount(n: Int32(editions.count)))
                        .qhText({ $0.label.sized(13) }, color: { $0.inkSecondary })
                        .padding(.horizontal, QhSpacing.screen).padding(.top, 14).padding(.bottom, QhSpacing.x2)
                        .accessibilityAddTraits(.isHeader)
                    VStack(spacing: 10) {
                        ForEach(editions, id: \.key) { edition in
                            EditionCard(state: state, edition: edition, selected: edition.key == chosen.key, onSelect: { select(edition) },
                                        onInfo: { Track.tap("translation_info"); TranslationPickerDoors.shared.trackInfoOpen(edition: edition)
                                            withQhAnimation(QhMotion.gentle) { page = .about(edition.key) } })
                        }
                    }
                    .padding(.horizontal, QhSpacing.x4)
                    Spacer(minLength: QhSpacing.x4)
                }
            }
            .scrollBounceBehavior(.basedOnSize)
        }
        .safeAreaInset(edge: .bottom, spacing: 0) {
            QhButton(p.done, fullWidth: true) { Track.tap("translation_done"); close() }
                .padding(.horizontal, QhSpacing.x4).padding(.top, QhSpacing.x3).padding(.bottom, QhSpacing.x2)
                .background(qh.colors.bg)
        }
        .task(id: chosen.key) { await state.loadPreview(chosen) }
    }

    private func header(_ p: TranslationPickerCopy) -> some View {
        HStack {
            Text(p.title).qhText({ $0.title1 }).accessibilityAddTraits(.isHeader)
            Spacer(minLength: QhSpacing.x2)
            Button { Track.tap("translation_close"); close() } label: {
                Image(systemName: "xmark").qhIcon(13, weight: .bold).foregroundStyle(qh.colors.inkSecondary)
                    .frame(width: 32, height: 32).background(qh.colors.surfaceMuted, in: Circle())
                    .frame(width: QhSpacing.minTouch, height: QhSpacing.minTouch).contentShape(Rectangle())
            }
            .buttonStyle(.plain)
            .accessibilityLabel(p.close)
        }
        .padding(.leading, QhSpacing.screen).padding(.trailing, QhSpacing.x2).padding(.top, QhSpacing.x2)
    }

    private func select(_ edition: TranslationEdition) {
        Track.tap("translation_select")
        QhHaptics.shared.perform(.segment)
        TranslationChoice.shared.store.select(language: copy.language, edition: edition)
        TranslationPickerDoors.shared.trackSelect(edition: edition)
        TranslationPickerDoors.shared.trackPreview(edition: edition)
        if !state.isStored(edition) { TranslationPickerDoors.shared.startDownload(edition: edition) }
    }

    // The live example.
    private func previewCard(chosen: TranslationEdition, language: AppLanguage) -> some View {
        let p = copy.translationPicker
        let face = ReadingPrefs.shared.face
        let surahName = SimilarService.shared.surahTitle(Int32(state.surah), language: language)
        return VStack(alignment: .leading, spacing: 10) {
            HStack {
                Text("\(surahName) \u{00B7} \(state.ayah)").qhText({ $0.label.sized(12) }, color: { $0.inkTertiary }).lineLimit(1)
                Spacer(minLength: QhSpacing.x2)
                Text(chosen.name.of(language: language)).qhText({ $0.label.sized(12) }, color: { $0.primary })
                    .lineLimit(1).padding(.horizontal, 9).padding(.vertical, 3)
                    .background(qh.colors.primaryContainer, in: RoundedRectangle(cornerRadius: 10, style: .continuous))
            }
            if let arabic = state.arabic {
                Text(QuranGlyphs.prepare(arabic, face: face))
                    .qhArabic(QhTypography().quranBody(face, size: 30))
                    .multilineTextAlignment(.trailing).environment(\.layoutDirection, .rightToLeft)
                    .frame(maxWidth: .infinity, alignment: .trailing)
                    .minimumScaleFactor(0.6).lineLimit(3)
            }
            Divider().overlay(qh.colors.hairline)
            Group {
                if let text = state.previewText {
                    Text(TranslationPickerText.plain(text)).qhText({ $0.body }).translationAlignment(text)
                        .lineLimit(Int(TranslationPicker.shared.PREVIEW_MAX_LINES)).truncationMode(.tail)
                        .id(state.previewKey).transition(.opacity)
                } else if state.previewOffline {
                    Text(p.noNetwork).qhText({ $0.body }, color: { $0.inkSecondary }).frame(maxWidth: .infinity, alignment: .leading)
                } else {
                    Text(" ").qhText({ $0.body }).frame(maxWidth: .infinity, alignment: .leading)
                }
            }
            .frame(minHeight: 52, alignment: .topLeading)
            .animation(reduced ? nil : .easeOut(duration: 0.3), value: state.previewKey + (state.previewText ?? "-"))
        }
        .padding(.horizontal, 18).padding(.top, 16).padding(.bottom, 18)
        .background(qh.colors.surface, in: RoundedRectangle(cornerRadius: 22, style: .continuous))
        .overlay(RoundedRectangle(cornerRadius: 22, style: .continuous).strokeBorder(qh.colors.hairline, lineWidth: 1))
        .padding(.horizontal, QhSpacing.x4).padding(.top, QhSpacing.x1)
        .accessibilityElement(children: .combine)
    }

    // The chips.
    private func chipsRow(_ chips: PickerChips, activeCode: String, p: TranslationPickerCopy) -> some View {
        var list = chips.chips.map { $0.language }
        if !list.contains(where: { $0.code == activeCode }), let extra = TextLanguage.companion.byCode(code: activeCode) { list.append(extra) }
        return ScrollView(.horizontal, showsIndicators: false) {
            HStack(spacing: QhSpacing.x2) {
                ForEach(list, id: \.code) { language in
                    let on = language.code == activeCode
                    Button {
                        Track.tap("translation_chip"); TranslationPickerDoors.shared.trackLanguageOpen(languageCode: language.code)
                        withQhAnimation(QhMotion.snappy) { state.activeCode = language.code }
                    } label: {
                        Text(language.nativeName).qhText({ $0.callout.sized(15).weight(on ? "SemiBold" : "Medium") },
                                                         color: { on ? $0.bg : $0.ink })
                            .lineLimit(1).padding(.horizontal, 16).frame(minHeight: QhSpacing.minTouch - 12)
                            .background(on ? qh.colors.ink : qh.colors.surface, in: Capsule())
                            .overlay(Capsule().strokeBorder(on ? qh.colors.ink : qh.colors.hairline, lineWidth: 1))
                            .frame(minHeight: QhSpacing.minTouch).contentShape(Rectangle())
                    }
                    .buttonStyle(.plain)
                    .accessibilityAddTraits(on ? [.isButton, .isSelected] : .isButton)
                }
                Button {
                    Track.tap("translation_all_languages")
                    withQhAnimation(QhMotion.gentle) { page = .languages }
                } label: {
                    HStack(spacing: 6) {
                        Image(systemName: "globe").qhIcon(15, weight: .regular).foregroundStyle(qh.colors.inkSecondary)
                        Text(p.allLanguagesLabel(n: chips.allCount)).qhText({ $0.callout.sized(15) }).lineLimit(1)
                    }
                    .padding(.horizontal, 14).frame(minHeight: QhSpacing.minTouch - 12)
                    .overlay(Capsule().strokeBorder(qh.colors.hairline, lineWidth: 1))
                    .frame(minHeight: QhSpacing.minTouch).contentShape(Rectangle())
                }
                .buttonStyle(.plain)
            }
            .padding(.horizontal, QhSpacing.x4)
        }
        .padding(.top, QhSpacing.x1)
    }
}

enum TranslationPickerText {
    /// The line of the example without the marks of footnotes (`[2]`); the text is never changed otherwise.
    static func plain(_ text: String) -> String { AyahPreviewSource.companion.withoutMarks(text: text) }
}

// MARK: - The card of an edition

private struct EditionCard: View {
    @Environment(\.qh) private var qh
    @Environment(Copy.self) private var copy
    @Environment(\.qhReduceMotion) private var reduced
    let state: TranslationPickerState
    let edition: TranslationEdition
    let selected: Bool
    let onSelect: () -> Void
    let onInfo: () -> Void

    var body: some View {
        let p = copy.translationPicker
        let language = copy.language
        let data = TranslationPresentation.shared.of(edition: edition)
        let loading = state.isDownloading(edition)
        let stored = !loading && state.isStored(edition)
        let inApp = state.bundled.contains(edition.key)
        let title = edition.name.of(language: language)
        let byline = data.byline.of(language: language)
        let tag = TranslationPresentation.shared.styleLabel(style: data.style, language: language)
        let size = "\u{2248} \(ByteCountFormatter.string(fromByteCount: edition.wireBytes, countStyle: .file))"
        let stateText = loading ? p.downloading : (stored ? (inApp ? p.inApp : p.downloaded) : size)
        HStack(spacing: 0) {
            Button(action: onSelect) {
                HStack(spacing: 14) {
                    EditionCover(edition: edition, language: language, selected: selected, size: .small)
                    VStack(alignment: .leading, spacing: 3) {
                        Text(title).qhText({ $0.title2.sized(16) }).lineLimit(2)
                        Text(byline).qhText({ $0.callout.sized(13).weight("Regular") }, color: { $0.inkSecondary }).lineLimit(1)
                        HStack(spacing: 8) {
                            Text(tag).qhText({ $0.callout.sized(12) }, color: { $0.inkSecondary })
                                .padding(.horizontal, 8).padding(.vertical, 2)
                                .background(qh.colors.surfaceMuted, in: RoundedRectangle(cornerRadius: 8, style: .continuous))
                            stateView(loading: loading, stored: stored, text: stateText, p: p)
                        }
                        .padding(.top, 4)
                    }
                    .frame(maxWidth: .infinity, alignment: .leading)
                }
                .padding(.vertical, QhSpacing.x3).padding(.leading, QhSpacing.x3)
                .contentShape(Rectangle())
            }
            .buttonStyle(.plain)
            .accessibilityElement(children: .ignore)
            .accessibilityLabel("\(title), \(byline), \(tag), \(stateText)")
            .accessibilityAddTraits(selected ? [.isButton, .isSelected] : .isButton)
            Button(action: onInfo) {
                Image(systemName: "info.circle").qhIcon(22, weight: .regular).foregroundStyle(qh.colors.inkTertiary)
                    .frame(width: QhSpacing.minTouch).frame(maxHeight: .infinity).contentShape(Rectangle())
            }
            .buttonStyle(.plain)
            .accessibilityLabel("\(p.aboutButton): \(title)")
        }
        .background(selected ? qh.colors.primaryContainer : qh.colors.surface, in: RoundedRectangle(cornerRadius: 18, style: .continuous))
        .overlay(RoundedRectangle(cornerRadius: 18, style: .continuous)
            .strokeBorder(selected ? qh.colors.primary : qh.colors.hairline, lineWidth: selected ? 2 : 1))
        .animation(reduced ? nil : .easeInOut(duration: 0.2), value: selected)
    }

    @ViewBuilder
    private func stateView(loading: Bool, stored: Bool, text: String, p: TranslationPickerCopy) -> some View {
        if loading {
            HStack(spacing: 6) {
                IndeterminateBar().frame(width: 54, height: 4)
                Text(text).qhText({ $0.callout.sized(12) }, color: { $0.primary }).lineLimit(1)
            }
        } else if stored {
            HStack(spacing: 4) {
                Image(systemName: "checkmark").qhIcon(11, weight: .bold).foregroundStyle(qh.colors.learned)
                Text(text).qhText({ $0.callout.sized(12) }, color: { $0.learned }).lineLimit(1)
            }
        } else {
            HStack(spacing: 4) {
                Image(systemName: "arrow.down.to.line").qhIcon(11, weight: .semibold).foregroundStyle(qh.colors.inkTertiary)
                Text(text).qhText({ $0.callout.sized(12).weight("Regular") }, color: { $0.inkTertiary }).lineLimit(1)
            }
        }
    }
}

/// A bar that fills while the download goes on (its size is not known: the whole edition comes in one go). Still under reduced motion.
private struct IndeterminateBar: View {
    @Environment(\.qh) private var qh
    @Environment(\.qhReduceMotion) private var reduced
    @State private var on = false

    var body: some View {
        GeometryReader { geo in
            ZStack(alignment: .leading) {
                Capsule().fill(qh.colors.primaryContainer)
                Capsule().fill(qh.colors.primary).frame(width: reduced ? geo.size.width * 0.5 : (on ? geo.size.width : geo.size.width * 0.12))
            }
        }
        .clipShape(Capsule())
        .onAppear { if !reduced { withAnimation(.easeInOut(duration: 1.2).repeatForever(autoreverses: true)) { on = true } } }
        .accessibilityHidden(true)
    }
}

// MARK: - The cover of a book

private struct MihrabArch: Shape {
    func path(in rect: CGRect) -> Path {
        // The arch of the mockup (viewBox 20 x 22): two straight sides and a pointed top.
        let sx = rect.width / 20, sy = rect.height / 22
        func pt(_ x: CGFloat, _ y: CGFloat) -> CGPoint { CGPoint(x: rect.minX + x * sx, y: rect.minY + y * sy) }
        var path = Path()
        path.move(to: pt(3, 21))
        path.addLine(to: pt(3, 11))
        path.addCurve(to: pt(10, 1.5), control1: pt(3, 6.5), control2: pt(6.5, 3.2))
        path.addCurve(to: pt(17, 11), control1: pt(13.5, 3.2), control2: pt(17, 6.5))
        path.addLine(to: pt(17, 21))
        return path
    }
}

private struct EditionCover: View {
    @Environment(\.qh) private var qh
    enum Size { case small, large }
    let edition: TranslationEdition
    let language: AppLanguage
    let selected: Bool
    let size: Size

    var body: some View {
        let data = TranslationPresentation.shared.of(edition: edition)
        let big = size == .large
        let w: CGFloat = big ? 88 : 44, h: CGFloat = big ? 118 : 58
        let color = Color(argb: UInt32(truncatingIfNeeded: data.cover))
        let shape = UnevenRoundedRectangle(topLeadingRadius: big ? 6 : 4, bottomLeadingRadius: big ? 6 : 4,
                                           bottomTrailingRadius: big ? 14 : 8, topTrailingRadius: big ? 14 : 8, style: .continuous)
        ZStack(alignment: .top) {
            shape.fill(color)
            Rectangle().fill(Color.black.opacity(0.18)).frame(width: big ? 6 : 3).frame(maxWidth: .infinity, alignment: .leading).clipShape(shape)
            Text(TranslationPresentation.shared.initial(edition: edition, language: language))
                .font(.system(size: big ? 36 : 19, weight: .semibold, design: .serif)).foregroundStyle(Color(red: 1, green: 0.969, blue: 0.902))
                .padding(.top, big ? 14 : 7)
            MihrabArch().stroke(Color(red: 1, green: 0.925, blue: 0.769).opacity(0.75), lineWidth: big ? 1.6 : 1.3)
                .frame(width: big ? 40 : 20, height: big ? 46 : 22)
                .frame(maxHeight: .infinity, alignment: .bottom).padding(.bottom, big ? 12 : 6).padding(.leading, big ? 26 : 12)
                .frame(maxWidth: .infinity, alignment: .leading)
        }
        .frame(width: w, height: h)
        .shadow(color: big ? color.opacity(0.28) : .clear, radius: big ? 12 : 0, y: big ? 8 : 0)
        .overlay(alignment: .topTrailing) {
            if selected && !big {
                Image(systemName: "checkmark").qhIcon(9, weight: .bold).foregroundStyle(qh.colors.onPrimary)
                    .frame(width: 20, height: 20).background(qh.colors.primary, in: Circle())
                    .overlay(Circle().strokeBorder(qh.colors.surface, lineWidth: 2))
                    .offset(x: 7, y: -6)
            }
        }
        .accessibilityHidden(true)
    }
}

// MARK: - About the translation

private struct TranslationAboutPage: View {
    @Environment(\.qh) private var qh
    @Environment(\.openURL) private var openURL
    @Environment(Copy.self) private var copy
    let state: TranslationPickerState
    let edition: TranslationEdition
    @Binding var page: TranslationEditionSheet.Page
    let close: () -> Void
    @State private var sample: String?

    var body: some View {
        let p = copy.translationPicker
        let language = copy.language
        let data = TranslationPresentation.shared.of(edition: edition)
        let chosen = TranslationChoiceModel.shared.edition(for: language)
        let host = TranslationPresentation.shared.sourceHost(edition: edition)
        let facts: [(String, String)] = [
            (p.madeBy, data.madeBy.of(language: language)),
            (p.reviewedBy, data.reviewedBy.of(language: language)),
            (p.reads, data.reads.of(language: language)),
            (p.source, p.sourceLine(host: host, onPhone: state.isStored(edition))),
        ]
        VStack(spacing: 0) {
            HStack {
                Button { withQhAnimation(QhMotion.gentle) { page = .main } } label: {
                    Image(systemName: "chevron.backward").qhIcon(17, weight: .semibold).foregroundStyle(qh.colors.ink)
                        .frame(width: QhSpacing.minTouch, height: QhSpacing.minTouch).contentShape(Rectangle())
                }
                .buttonStyle(.plain).accessibilityLabel(p.back)
                Spacer()
            }
            .padding(.leading, QhSpacing.x2).padding(.top, QhSpacing.x2)
            ScrollView {
                VStack(alignment: .leading, spacing: 0) {
                    HStack(alignment: .bottom, spacing: 18) {
                        EditionCover(edition: edition, language: language, selected: false, size: .large)
                        VStack(alignment: .leading, spacing: 4) {
                            Text(edition.name.of(language: language)).qhText({ $0.title1.sized(26) }).accessibilityAddTraits(.isHeader)
                            Text(data.byline.of(language: language)).qhText({ $0.callout.sized(15).weight("Regular") }, color: { $0.inkSecondary })
                            if chosen.key == edition.key {
                                Text(p.selectedNow).qhText({ $0.label.sized(12) }, color: { $0.primary })
                                    .padding(.horizontal, 9).padding(.vertical, 3)
                                    .background(qh.colors.primaryContainer, in: RoundedRectangle(cornerRadius: 9, style: .continuous))
                                    .padding(.top, 6)
                            }
                        }
                        Spacer(minLength: 0)
                    }
                    .padding(.horizontal, QhSpacing.screen).padding(.top, 4).padding(.bottom, 18)
                    VStack(spacing: 0) {
                        ForEach(Array(facts.enumerated()), id: \.offset) { index, fact in
                            if index > 0 { Divider().overlay(qh.colors.hairline) }
                            HStack(alignment: .top, spacing: 12) {
                                Text(fact.0).qhText({ $0.callout.sized(14).weight("Regular") }, color: { $0.inkTertiary }).frame(width: 104, alignment: .leading)
                                Text(fact.1).qhText({ $0.callout.sized(14) }).frame(maxWidth: .infinity, alignment: .leading)
                            }
                            .padding(.horizontal, QhSpacing.x4).padding(.vertical, 11)
                            .accessibilityElement(children: .combine)
                        }
                    }
                    .background(qh.colors.surface, in: RoundedRectangle(cornerRadius: 18, style: .continuous))
                    .overlay(RoundedRectangle(cornerRadius: 18, style: .continuous).strokeBorder(qh.colors.hairline, lineWidth: 1))
                    .padding(.horizontal, QhSpacing.x4)
                    if let sample {
                        Text(p.soundsLikeLabel(surahName: SimilarService.shared.surahTitle(112, language: language), range: "2\u{2013}4"))
                            .qhText({ $0.label.sized(13) }, color: { $0.inkSecondary })
                            .padding(.horizontal, QhSpacing.screen).padding(.top, 18).padding(.bottom, QhSpacing.x2)
                            .accessibilityAddTraits(.isHeader)
                        Text(sample).qhText({ $0.body.sized(16) }).translationAlignment(sample)
                            .padding(.horizontal, QhSpacing.x4).padding(.vertical, 14)
                            .background(qh.colors.surfaceMuted, in: RoundedRectangle(cornerRadius: 16, style: .continuous))
                            .padding(.horizontal, QhSpacing.x4)
                    }
                    Spacer(minLength: QhSpacing.x4)
                }
            }
            .scrollBounceBehavior(.basedOnSize)
        }
        .safeAreaInset(edge: .bottom, spacing: 0) {
            VStack(spacing: 4) {
                QhButton(p.readWith, fullWidth: true) {
                    Track.tap("translation_read_with")
                    TranslationChoice.shared.store.select(language: language, edition: edition)
                    TranslationPickerDoors.shared.trackSelect(edition: edition)
                    if !state.isStored(edition) { TranslationPickerDoors.shared.startDownload(edition: edition) }
                    close()
                }
                if let url = TranslationPresentation.shared.reportUrl(edition: edition, surah: Int32(state.surah), ayah: Int32(state.ayah), language: language)
                    .flatMap({ URL(string: $0) }) {
                    QhButton(p.report, variant: .text, size: .m, fullWidth: true) { Track.tap("translation_report"); openURL(url) }
                }
            }
            .padding(.horizontal, QhSpacing.x4).padding(.top, QhSpacing.x3).padding(.bottom, QhSpacing.x2)
            .background(qh.colors.bg)
        }
        .task(id: edition.key) {
            var parts: [String] = []
            for number in 2...4 {
                if let text = try? await TranslationPickerDoors.shared.translation(edition: edition, surah: 112, ayah: Int32(number)).text {
                    parts.append(text)
                }
            }
            sample = parts.count == 3 ? parts.joined(separator: " ") : nil
        }
    }
}

// MARK: - All languages

private struct TranslationLanguagesPage: View {
    @Environment(\.qh) private var qh
    @Environment(Copy.self) private var copy
    let state: TranslationPickerState
    @Binding var page: TranslationEditionSheet.Page
    @State private var query = ""
    @FocusState private var focused: Bool

    var body: some View {
        let p = copy.translationPicker
        let language = copy.language
        let chosen = TranslationChoiceModel.shared.edition(for: language)
        let sections = TranslationPickerModel.shared.forPicker(
            ui: language, chosen: chosen, deviceTags: Locale.preferredLanguages,
            region: Locale.current.region?.identifier, query: query)
        VStack(spacing: 0) {
            HStack(spacing: 6) {
                Button { withQhAnimation(QhMotion.gentle) { page = .main } } label: {
                    Image(systemName: "chevron.backward").qhIcon(17, weight: .semibold).foregroundStyle(qh.colors.ink)
                        .frame(width: QhSpacing.minTouch, height: QhSpacing.minTouch).contentShape(Rectangle())
                }
                .buttonStyle(.plain).accessibilityLabel(p.back)
                Text(p.languagesTitle).qhText({ $0.title1 }).accessibilityAddTraits(.isHeader)
                Spacer(minLength: 0)
            }
            .padding(.leading, QhSpacing.x2).padding(.top, QhSpacing.x2)
            HStack(spacing: 8) {
                Image(systemName: "magnifyingglass").qhIcon(15, weight: .semibold).foregroundStyle(qh.colors.inkTertiary)
                TextField(p.languageSearch, text: $query).focused($focused)
                    .qhText({ $0.body.sized(16) }).autocorrectionDisabled().textInputAutocapitalization(.never)
            }
            .padding(.horizontal, 12).frame(minHeight: 44)
            .background(qh.colors.surfaceMuted, in: RoundedRectangle(cornerRadius: 12, style: .continuous))
            .padding(.horizontal, QhSpacing.x4).padding(.top, QhSpacing.x1)
            ScrollView {
                VStack(alignment: .leading, spacing: 0) {
                    if let results = sections.results {
                        if results.isEmpty {
                            Text(p.noLanguage).qhText({ $0.body }, color: { $0.inkSecondary }).padding(.horizontal, QhSpacing.screen).padding(.top, QhSpacing.x5)
                        } else {
                            list(results, chosen: chosen)
                        }
                    } else {
                        sectionLabel(p.forYou, top: 18)
                        tiles(sections.forYou, chosen: chosen, p: p)
                        if !sections.others.isEmpty {
                            sectionLabel(p.allLanguages, top: 20)
                            list(sections.others, chosen: chosen)
                        }
                    }
                    Spacer(minLength: QhSpacing.x6)
                }
            }
            .scrollDismissesKeyboard(.interactively)
        }
    }

    private func sectionLabel(_ text: String, top: CGFloat) -> some View {
        Text(text).qhText({ $0.label.sized(13) }, color: { $0.inkSecondary })
            .padding(.horizontal, QhSpacing.screen).padding(.top, top).padding(.bottom, QhSpacing.x2).accessibilityAddTraits(.isHeader)
    }

    private func open(_ language: TextLanguage) {
        Track.tap("translation_language"); TranslationPickerDoors.shared.trackLanguageOpen(languageCode: language.code)
        state.activeCode = language.code
        withQhAnimation(QhMotion.gentle) { page = .main }
    }

    private func tiles(_ groups: [PickerLanguage], chosen: TranslationEdition, p: TranslationPickerCopy) -> some View {
        LazyVGrid(columns: [GridItem(.flexible(), spacing: 8), GridItem(.flexible(), spacing: 8)], spacing: 8) {
            ForEach(groups, id: \.language.code) { group in
                let on = group.language == chosen.language
                let count = p.tileCount(n: Int32(group.editions.count), isSelected: on)
                Button { open(group.language) } label: {
                    VStack(alignment: .leading, spacing: 2) {
                        Text(group.language.nativeName).qhText({ $0.title2 }).lineLimit(1)
                        Text(count).qhText({ $0.callout.sized(12).weight("Regular") }, color: { $0.inkSecondary }).lineLimit(1)
                    }
                    .frame(maxWidth: .infinity, minHeight: 64, alignment: .leading).padding(.horizontal, 14).padding(.vertical, 12)
                    .background(on ? qh.colors.primaryContainer : qh.colors.surface, in: RoundedRectangle(cornerRadius: 16, style: .continuous))
                    .overlay(RoundedRectangle(cornerRadius: 16, style: .continuous)
                        .strokeBorder(on ? qh.colors.primary : qh.colors.hairline, lineWidth: on ? 2 : 1))
                    .contentShape(Rectangle())
                }
                .buttonStyle(.plain)
                .accessibilityLabel("\(group.language.nativeName), \(count)")
                .accessibilityAddTraits(on ? [.isButton, .isSelected] : .isButton)
            }
        }
        .padding(.horizontal, QhSpacing.x4)
    }

    private func list(_ groups: [PickerLanguage], chosen: TranslationEdition) -> some View {
        VStack(spacing: 0) {
            ForEach(Array(groups.enumerated()), id: \.element.language.code) { index, group in
                if index > 0 { Divider().overlay(qh.colors.hairline).padding(.leading, QhSpacing.x4) }
                Button { open(group.language) } label: {
                    HStack(spacing: 12) {
                        Text(group.language.nativeName).qhText({ $0.body.sized(16).weight("Medium") }).lineLimit(1)
                            .frame(maxWidth: .infinity, alignment: .leading)
                        if group.showsLocalName {
                            Text(group.localName).qhText({ $0.callout.sized(13).weight("Regular") }, color: { $0.inkTertiary }).lineLimit(1)
                        }
                        Image(systemName: "chevron.forward").qhIcon(12, weight: .semibold).foregroundStyle(qh.colors.inkTertiary)
                    }
                    .padding(.horizontal, QhSpacing.x4).frame(minHeight: QhSpacing.minTouch).contentShape(Rectangle())
                }
                .buttonStyle(.plain)
                .accessibilityLabel(group.showsLocalName ? "\(group.language.nativeName), \(group.localName)" : group.language.nativeName)
            }
        }
        .background(qh.colors.surface, in: RoundedRectangle(cornerRadius: 18, style: .continuous))
        .overlay(RoundedRectangle(cornerRadius: 18, style: .continuous).strokeBorder(qh.colors.hairline, lineWidth: 1))
        .padding(.horizontal, QhSpacing.x4)
    }
}
