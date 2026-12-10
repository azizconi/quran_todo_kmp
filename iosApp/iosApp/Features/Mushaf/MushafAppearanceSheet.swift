import ComposeApp
import SwiftUI

/// «Aa» of the pages (stage 3): the same five ways to read as in the text reader. The page is printed in its own font and its sizes come
/// from the page itself, so neither the reading font nor the sliders of the text are here (owner 2026-12-03); the printed font of the
/// pages is chosen here (`MushafEdition`: the prints of 1405 and 1421, and 1421 with the tajweed colours, owner 2026-12-03, like Tarteel).
/// Staged like the sheet of the text reader: a pick only moves the draft; «Готово» applies it after the sheet is gone, the close button and a swipe down discard it.
struct MushafAppearanceSheet: View {
    @Environment(\.qh) private var qh
    @Environment(\.dismiss) private var dismiss
    @Environment(Copy.self) private var copy
    let onView: (ReaderView) -> Void
    let onOneByOne: () -> Void
    @State private var draft: ReaderView = .pages
    @State private var font: MushafFontChoice = MushafFontPickerSheet.current()
    @State private var wide = IosUi.shared.uiPrefs.mushafFullWidth.value.boolValue

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: QhSpacing.x5) {
                ZStack {
                    Text(copy.reader.textSettings).qhText({ $0.title1 }).accessibilityAddTraits(.isHeader)
                    HStack {
                        Spacer(minLength: 0)
                        Button { Track.tap("mushaf_close"); dismiss() } label: {
                            Image(systemName: "xmark").qhIcon(15, weight: .semibold).foregroundStyle(qh.colors.ink)
                                .frame(width: QhSpacing.minTouch, height: QhSpacing.minTouch)
                                .qhGlass(in: Circle(), interactive: true)
                        }
                        .buttonStyle(.plain)
                        .accessibilityLabel(copy.readerAa.close)
                    }
                }
                ReaderViewPicker(selection: draft, onView: { Track.tap("mushaf_view"); draft = $0 }, onOneByOne: onOneByOne)
                fontPicker
                // M5: the similar marks live here too, so the colour mode can be turned on from the pages (it applies at once).
                QhCard(padding: 0) { SimilarModeRows(prefs: ReadingPrefs.shared) }
            }
            .padding(.horizontal, QhSpacing.screen).padding(.top, QhSpacing.x5).padding(.bottom, QhSpacing.x8)
        }
        .safeAreaInset(edge: .bottom, spacing: 0) {
            QhButton(copy.s7Settings.native.done, fullWidth: true) { Track.tap("mushaf_done"); apply() }
                .padding(.horizontal, QhSpacing.screen).padding(.top, QhSpacing.x2).padding(.bottom, QhSpacing.x3)
                .background(qh.colors.surface)
        }
        .qhSheetStyle([.large])
    }

    private var fontPicker: some View {
        let rv = copy.readerVoice
        return VStack(alignment: .leading, spacing: QhSpacing.x2) {
            QhSectionHeader(rv.mushafFontTitle).accessibilityAddTraits(.isHeader)
            MushafFontCards(selected: font) { font = $0 }
            QhCard(padding: 0) {
                QhSwitchRow(title: rv.mushafFullWidth, isOn: Binding(get: { wide }, set: { Track.tap("mushaf_full_width"); wide = $0 }))
            }
            Text(rv.mushafFontNote).qhText({ $0.callout }, color: { $0.inkSecondary }).padding(.horizontal, QhSpacing.x1)
        }
    }

    /// A text view leaves for the reader, which is a push: it waits until this sheet is gone (a push over a leaving sheet is lost).
    private func apply() {
        let value = draft
        let open = onView
        if font != MushafFontPickerSheet.current() { IosUi.shared.uiPrefs.setMushafChoice(choice: font) }
        if wide != IosUi.shared.uiPrefs.mushafFullWidth.value.boolValue { IosUi.shared.uiPrefs.setMushafFullWidth(value: wide) }
        dismiss()
        guard value != .pages else { return }
        DispatchQueue.main.asyncAfter(deadline: .now() + 0.45) { open(value) }
    }
}
