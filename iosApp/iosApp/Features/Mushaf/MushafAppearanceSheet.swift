import ComposeApp
import SwiftUI

/// «Aa» of the pages (stage 3): the same five ways to read as in the text reader, and the link «Шрифт и оформление». The sizes of the
/// mushaf come from the page itself, so the sliders of the text are not here.
struct MushafAppearanceSheet: View {
    @Environment(Copy.self) private var copy
    let onView: (ReaderView) -> Void
    let onOneByOne: () -> Void
    @State private var textAndFont = false

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: QhSpacing.x5) {
                Text(copy.reader.textSettings).qhText({ $0.title1 }).accessibilityAddTraits(.isHeader)
                ReaderViewPicker(selection: .pages, onView: onView, onOneByOne: onOneByOne)
                QhCard(padding: 0) {
                    QhNavRow(title: copy.reading.fontLink, icon: "textformat.size") { textAndFont = true }
                }
            }
            .padding(.horizontal, QhSpacing.screen).padding(.top, QhSpacing.x5).padding(.bottom, QhSpacing.x8)
        }
        .qhSheetStyle([.medium, .large])
        .sheet(isPresented: $textAndFont) {
            NavigationStack {
                TextSizeScreen().toolbar {
                    ToolbarItem(placement: .confirmationAction) {
                        Button(copy.s7Settings.native.done) { textAndFont = false }.fontWeight(.semibold)
                    }
                }
            }
        }
    }
}
