import SwiftUI
import ComposeApp

/// Stage 7 of MORE_LANGUAGES_PLAN: under the languages of the interface, one switch "Translation: Urdu" when the phone or its country
/// speaks a language the catalog has editions in. On, the preview ayah below shows it; without network it turns back off and says so.
/// Nothing at all when there is no such language (the usual case).
struct TranslationOfferRow: View {
    let language: AppLanguage
    @Environment(Copy.self) private var copy
    @State private var busy = false
    @State private var offline = false

    var body: some View {
        if let offer = FirstRunTranslationOffer.shared.forDevice(
            ui: language, deviceTags: Locale.preferredLanguages, region: Locale.current.region?.identifier) {
            row(offer)
        }
    }

    private func row(_ offer: TranslationEdition) -> some View {
        let t = copy.translation
        let taken = TranslationChoiceModel.shared.edition(for: language).key == offer.key
        let name = LanguageNames.shared.of(code: offer.language.code, language: language)
        // Isolated (FSI … PDI): a right-to-left name first would turn the whole line around ("MB 1.5 ≈ · اردو").
        let native: String? = offer.language.nativeName == name ? nil : "\u{2068}\(offer.language.nativeName)\u{2069}"
        let size = taken ? nil : "\u{2248} \(ByteCountFormatter.string(fromByteCount: offer.wireBytes, countStyle: .file))"
        let detail = offline ? t.needInternet : [native, size].compactMap { $0 }.joined(separator: " \u{00B7} ")
        return QhCard(padding: 0) {
            QhSwitchRow(
                title: t.row(name: name),
                isOn: Binding(get: { taken }, set: { on in toggle(on, offer: offer) }),
                description: detail.isEmpty ? nil : detail)
            .disabled(busy)
        }
        .onChange(of: language) { _, _ in offline = false }
    }

    private func toggle(_ on: Bool, offer: TranslationEdition) {
        guard on else {
            FirstRunTranslationOffer.shared.undo(ui: language, store: TranslationChoice.shared.store)
            return
        }
        busy = true
        offline = false
        Task { @MainActor in
            let ok = (try? await FirstRunTranslationOffer.shared.takeWithPreview(ui: language, offer: offer))?.boolValue ?? false
            offline = !ok
            busy = false
        }
    }
}
