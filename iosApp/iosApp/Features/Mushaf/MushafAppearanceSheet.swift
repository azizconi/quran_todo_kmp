import ComposeApp
import SwiftUI

/// «Aa» of the pages (stage 3): the same five ways to read as in the text reader, and the link «Шрифт и оформление». The sizes of the
/// mushaf come from the page itself, so the sliders of the text are not here.
/// Staged like the sheet of the text reader: a pick only moves the draft; «Готово» applies it after the sheet is gone, the close button and a swipe down discard it.
struct MushafAppearanceSheet: View {
    @Environment(\.qh) private var qh
    @Environment(\.dismiss) private var dismiss
    @Environment(Copy.self) private var copy
    let onView: (ReaderView) -> Void
    let onOneByOne: () -> Void
    @State private var draft: ReaderView = .pages
    @State private var textAndFont = false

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
                QhCard(padding: 0) {
                    QhNavRow(title: copy.reading.fontLink, icon: "textformat.size") { Track.tap("mushaf_font_link"); textAndFont = true }
                }
            }
            .padding(.horizontal, QhSpacing.screen).padding(.top, QhSpacing.x5).padding(.bottom, QhSpacing.x8)
        }
        .safeAreaInset(edge: .bottom, spacing: 0) {
            QhButton(copy.s7Settings.native.done, fullWidth: true) { Track.tap("mushaf_done"); apply() }
                .padding(.horizontal, QhSpacing.screen).padding(.top, QhSpacing.x2).padding(.bottom, QhSpacing.x3)
                .background(qh.colors.surface)
        }
        .qhSheetStyle([.fraction(0.8)])
        .sheet(isPresented: $textAndFont) {
            NavigationStack {
                TextSizeScreen().toolbar {
                    ToolbarItem(placement: .confirmationAction) {
                        Button(copy.s7Settings.native.done) { Track.tap("mushaf_done_2"); textAndFont = false }.fontWeight(.semibold)
                    }
                }
            }
        }
    }

    /// A text view leaves for the reader, which is a push: it waits until this sheet is gone (a push over a leaving sheet is lost).
    private func apply() {
        let value = draft
        let open = onView
        dismiss()
        guard value != .pages else { return }
        DispatchQueue.main.asyncAfter(deadline: .now() + 0.45) { open(value) }
    }
}
