import ComposeApp
import SwiftUI

/// The way to read, the top of «Aa» in the text and in the pages (stage 3): four stored views and «По одному аяту», which is not a view
/// but a jump into «Листать» on the ayah being read. The same list on both screens.
struct ReaderViewPicker: View {
    @Environment(\.qh) private var qh
    @Environment(Copy.self) private var copy
    let selection: ReaderView
    let onView: (ReaderView) -> Void
    let onOneByOne: () -> Void

    var body: some View {
        let r = copy.reading
        VStack(alignment: .leading, spacing: QhSpacing.x2) {
            QhSectionHeader(r.viewTitle).accessibilityAddTraits(.isHeader)
            QhCard(padding: 0) {
                ForEach(Array(ReaderView.companion.Offered.enumerated()), id: \.offset) { offset, value in
                    if offset > 0 { QhRowDivider(startIndent: QhSpacing.card) }
                    row(icon(value), r.view(value: value), selected: value == selection) {
                        guard value != selection else { return }
                        QhHaptics.shared.perform(.segment)
                        onView(value)
                    }
                }
                QhRowDivider(startIndent: QhSpacing.card)
                row("rectangle.stack", r.viewOneByOne, selected: false, chevron: true) { QhHaptics.shared.perform(.tick); onOneByOne() }
            }
        }
    }

    private func icon(_ value: ReaderView) -> String {
        switch value {
        case .arabicTranslation: return "text.justify"
        case .translation: return "text.quote"
        case .arabic: return "textformat"
        default: return "book.pages"
        }
    }

    private func row(_ icon: String, _ title: String, selected: Bool, chevron: Bool = false, action: @escaping () -> Void) -> some View {
        HStack(spacing: QhSpacing.x3) {
            QhIconTile(icon: icon)
            Text(title).qhText({ $0.title2 }).lineLimit(2)
            Spacer(minLength: 0)
            if selected {
                Image(systemName: "checkmark").font(.system(size: 15, weight: .bold)).foregroundStyle(qh.colors.primary).accessibilityHidden(true)
            } else if chevron {
                Image(systemName: "chevron.forward").font(.system(size: 13, weight: .semibold)).foregroundStyle(qh.colors.inkTertiary).accessibilityHidden(true)
            }
        }
        .padding(.horizontal, QhSpacing.card)
        .frame(maxWidth: .infinity, minHeight: 56, alignment: .leading)
        .pressable(shape: Rectangle(), action: action)
        .accessibilityElement(children: .combine)
        .accessibilityAddTraits(selected ? [.isButton, .isSelected] : .isButton)
    }
}
