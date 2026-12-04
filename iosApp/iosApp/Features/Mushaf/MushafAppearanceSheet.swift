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
    @State private var font: MushafEdition = IosUi.shared.uiPrefs.mushafEdition.value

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
            }
            .padding(.horizontal, QhSpacing.screen).padding(.top, QhSpacing.x5).padding(.bottom, QhSpacing.x8)
        }
        .safeAreaInset(edge: .bottom, spacing: 0) {
            QhButton(copy.s7Settings.native.done, fullWidth: true) { Track.tap("mushaf_done"); apply() }
                .padding(.horizontal, QhSpacing.screen).padding(.top, QhSpacing.x2).padding(.bottom, QhSpacing.x3)
                .background(qh.colors.surface)
        }
        .qhSheetStyle([.fraction(0.8)])
    }

    private var fontPicker: some View {
        let rv = copy.readerVoice
        let names: [MushafEdition: String] = [.v1: rv.mushafFontV1, .v2: rv.mushafFontV2, .tajweed: rv.mushafFontTajweed]
        return VStack(alignment: .leading, spacing: QhSpacing.x2) {
            QhSectionHeader(rv.mushafFontTitle).accessibilityAddTraits(.isHeader)
            QhCard(padding: 0) {
                ForEach(Array(MushafEdition.allCases.enumerated()), id: \.offset) { offset, value in
                    if offset > 0 { QhRowDivider(startIndent: QhSpacing.card) }
                    HStack(spacing: QhSpacing.x3) {
                        QhIconTile(icon: value.colored ? "paintpalette" : "book.closed")
                        Text(names[value] ?? value.key).qhText({ $0.title2 }).lineLimit(2)
                        Spacer(minLength: 0)
                        if value == font {
                            Image(systemName: "checkmark").font(.system(size: 15, weight: .bold)).foregroundStyle(qh.colors.primary)
                                .accessibilityHidden(true)
                        }
                    }
                    .padding(.horizontal, QhSpacing.card)
                    .frame(maxWidth: .infinity, minHeight: 56, alignment: .leading)
                    .pressable(shape: Rectangle()) {
                        guard value != font else { return }
                        Track.tap("mushaf_font_\(value.key)")
                        QhHaptics.shared.perform(.segment)
                        font = value
                    }
                    .accessibilityElement(children: .combine)
                    .accessibilityAddTraits(value == font ? [.isButton, .isSelected] : .isButton)
                }
            }
            Text(rv.mushafFontNote).qhText({ $0.callout }, color: { $0.inkSecondary }).padding(.horizontal, QhSpacing.x1)
        }
    }

    /// A text view leaves for the reader, which is a push: it waits until this sheet is gone (a push over a leaving sheet is lost).
    private func apply() {
        let value = draft
        let open = onView
        if font != IosUi.shared.uiPrefs.mushafEdition.value { IosUi.shared.uiPrefs.setMushafEdition(value: font) }
        dismiss()
        guard value != .pages else { return }
        DispatchQueue.main.asyncAfter(deadline: .now() + 0.45) { open(value) }
    }
}
