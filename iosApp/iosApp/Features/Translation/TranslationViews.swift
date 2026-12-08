import ComposeApp
import Observation
import SwiftUI

/// The direction of a translation, read from its text (the rule of the Kotlin `TextDirectionOf`, done here so that a row in a scroll
/// does not send its text across to Kotlin): Urdu, Persian, Pashto, Uyghur, Kurdish and the Arabic tafsirs run right to left.
enum TranslationDirection {
    static func isRightToLeft(_ text: String) -> Bool {
        for scalar in text.unicodeScalars {
            let v = scalar.value
            if (0x0590...0x08FF).contains(v) || (0xFB1D...0xFDFF).contains(v) || (0xFE70...0xFEFF).contains(v) { return true }
            if scalar.properties.isAlphabetic { return false }
        }
        return false
    }
}

extension View {
    /// A translation in a right-to-left script stands at the right edge, its lines aligned right, while the screen around it stays
    /// in the direction of the interface (stage 5 of MORE_LANGUAGES_PLAN). Other translations keep the leading edge.
    func translationAlignment(_ text: String) -> some View {
        let rtl = TranslationDirection.isRightToLeft(text)
        return multilineTextAlignment(rtl ? .trailing : .leading).frame(maxWidth: .infinity, alignment: rtl ? .trailing : .leading)
    }
}

/// The edition chosen for the language of the interface (`TranslationChoice`), as an `@Observable` that follows every choice.
@MainActor
@Observable
final class TranslationChoiceModel {
    static let shared = TranslationChoiceModel()
    private(set) var revision = 0
    @ObservationIgnored private var task: Task<Void, Never>?

    private init() {
        task = Task { [weak self] in
            do { for try await _ in TranslationChoice.shared.store.revision { self?.revision += 1 } } catch {}
        }
    }

    func edition(for language: AppLanguage) -> TranslationEdition {
        _ = revision
        return TranslationChoice.shared.store.editionFor(language: language)
    }
}

/// The row "Translation: Kuliev" of the "Aa" sheet (F4a): it opens the sheet of editions.
struct TranslationEditionRow: View {
    @Environment(Copy.self) private var copy
    @State private var open = false
    /// The ayah the reader is on: the live example of the sheet shows it (Al-Fatiha 1:5 when none is given).
    var surah: Int = Int(TranslationPicker.shared.DEFAULT_SURAH)
    var ayah: Int = Int(TranslationPicker.shared.DEFAULT_AYAH)

    var body: some View {
        let edition = TranslationChoiceModel.shared.edition(for: copy.language)
        QhNavRow(title: copy.translation.row(name: edition.name.of(language: copy.language))) { Track.tap("translation_open"); open = true }
            .sheet(isPresented: $open) { TranslationEditionSheet(surah: surah, ayah: ayah) }
    }
}

// The sheet of editions is `TranslationEditionSheet` in TranslationPickerSheet.swift.

// MARK: - Search "In translation"

/// The tab "In translation" of the search (F4a): which translation is searched, then the offer to download it whole, "Downloading...",
/// the failure with "Retry", the hint "type two letters", the results (surah:ayah and the line with the words marked) or "Nothing
/// found". The text is kept in memory only while this view is on screen (`setActive`).
@MainActor
@Observable
final class TranslationSearchModel {
    @ObservationIgnored private let holder = VMHolder { IosUi.shared.translationSearch() }
    let ui: FlowState<TranslationSearchUi>
    var vm: TranslationSearchViewModel { holder.vm }

    init() {
        ui = FlowState(holder.vm.ui)
        holder.vm.setLanguage(next: IosUi.shared.language.value)
    }
}

struct TranslationSearchView: View {
    @Environment(\.qh) private var qh
    @Environment(Copy.self) private var copy
    @Environment(Router.self) private var router
    @LazyModel private var model = TranslationSearchModel()
    let query: String

    var body: some View {
        let t = copy.translation
        let ui = model.ui.value
        let language = copy.language
        let name = ui.edition.name.of(language: language)
        LazyVStack(alignment: .leading, spacing: 0) {
            Text(t.searchIn(name: name)).qhText({ $0.callout }, color: { $0.inkSecondary })
                .padding(.horizontal, QhSpacing.screen).padding(.vertical, QhSpacing.x2)
            switch ui.phase {
            case TranslationSearchPhase.needDownload:
                card(t.needDownload(size: ByteCountFormatter.string(fromByteCount: ui.edition.wireBytes, countStyle: .file)), action: t.download) { model.vm.download() }
            case TranslationSearchPhase.downloading: card(t.downloading)
            case TranslationSearchPhase.failed: card(t.downloadFailed, action: t.retry, failed: true) { model.vm.retry() }
            case TranslationSearchPhase.loading: card(t.loading)
            default:
                let hits = ui.result.hits
                if query.trimmingCharacters(in: .whitespaces).count < 2 || !ui.searched {
                    Text(t.searchTooShort).qhText({ $0.body }, color: { $0.inkSecondary }).padding(.horizontal, QhSpacing.screen).padding(.vertical, QhSpacing.x2)
                } else if hits.isEmpty {
                    QhEmptyState(title: t.noResultsTitle, message: t.noResultsBody)
                } else {
                    ForEach(Array(hits.enumerated()), id: \.offset) { _, hit in row(hit) }
                    if ui.result.truncated {
                        Text(t.truncatedLabel(n: Int32(hits.count))).qhText({ $0.callout }, color: { $0.inkSecondary })
                            .padding(.horizontal, QhSpacing.screen).padding(.vertical, QhSpacing.x4)
                    }
                }
            }
        }
        .onAppear { model.vm.setActive(value: true) }
        .onDisappear { model.vm.setActive(value: false) }
        .onChange(of: query) { _, text in model.vm.setQuery(value: text) }
        .onChange(of: copy.language) { _, l in model.vm.setLanguage(next: l) }
        .task { model.vm.setQuery(value: query) }
    }

    private func card(_ text: String, action: String? = nil, failed: Bool = false, _ onAction: @escaping () -> Void = {}) -> some View {
        QhCard {
            VStack(alignment: .leading, spacing: QhSpacing.x3) {
                Text(text).qhText({ $0.body }, color: { failed ? $0.danger : $0.ink })
                if let action { QhButton(action, variant: .tonal, size: .m, action: onAction) }
            }
        }
        .padding(.horizontal, QhSpacing.screen).padding(.vertical, QhSpacing.x1)
    }

    private func row(_ hit: TranslationHit) -> some View {
        let surahName = SimilarService.shared.surahTitle(hit.surah, language: copy.language)
        let title = "\(surahName) \(hit.surah):\(hit.ayahInSurah)"
        var marked = AttributedString(hit.text)
        for range in hit.ranges {
            let start = Int(range.first), end = min(Int(range.last) + 1, hit.text.utf16.count)
            if end > start, let r = Range(NSRange(location: start, length: end - start), in: marked) {
                marked[r].font = .custom("Manrope-Bold", size: 16)
                marked[r].backgroundColor = qh.colors.primaryContainer
                marked[r].foregroundColor = qh.colors.primary
            }
        }
        return VStack(alignment: .leading, spacing: 0) {
            VStack(alignment: .leading, spacing: 4) {
                Text(title).qhText({ $0.title2 }, color: { $0.primary }).qhSingleLine()
                Text(marked).qhText({ $0.body }).lineLimit(6)
            }
            .padding(.horizontal, QhSpacing.screen).padding(.vertical, QhSpacing.x3).frame(maxWidth: .infinity, minHeight: 56, alignment: .leading)
            QhRowDivider(startIndent: QhSpacing.screen)
        }
        .contentShape(Rectangle())
        .pressable(scale: 0.995) { Track.tap("translation_open_reader"); router.openReader(Int(hit.surah), ayah: Int(hit.ayahInSurah), origin: "search", withTranslation: true) }
        .accessibilityElement(children: .combine)
    }
}
