import ComposeApp
import SwiftUI

extension Copy {
    /// The sheet «Вид и текст» and the title of an ayah sheet (`ReaderAaCopy.kt`). Reads `language` first, so a view is redrawn when it changes.
    var readerAa: ReaderAaCopy { ReaderAaCopyKt.readerAaCopy(language: language) }
}

/// The four views of «Aa» as tiles in two columns (icon over a caption, the chosen one green) and the wide row «По одному аяту · Листать»,
/// which is not a view but a jump into «Листать» on the ayah being read (the mockup ReaderAa).
struct ReaderViewTiles: View {
    @Environment(\.qh) private var qh
    @Environment(Copy.self) private var copy
    let selection: ReaderView
    let oneByOneLabel: String
    let onView: (ReaderView) -> Void
    let onOneByOne: () -> Void

    var body: some View {
        let options = Array(ReaderView.companion.Offered)
        VStack(spacing: 10) {
            ForEach(Array(stride(from: 0, to: options.count, by: 2)), id: \.self) { start in
                HStack(spacing: 10) {
                    ForEach(Array(options[start..<min(start + 2, options.count)].enumerated()), id: \.offset) { _, value in
                        tile(value)
                    }
                }
            }
            Button { QhHaptics.shared.perform(.tick); onOneByOne() } label: {
                HStack(spacing: QhSpacing.x3) {
                    Image(systemName: "rectangle.stack").font(.system(size: 20, weight: .medium)).foregroundStyle(qh.colors.primary)
                    Text(oneByOneLabel).qhText({ $0.body.weight("SemiBold") })
                    Spacer(minLength: 0)
                }
                .padding(.horizontal, QhSpacing.x4)
                .frame(maxWidth: .infinity, minHeight: 52, alignment: .leading)
                .background(qh.colors.surfaceMuted, in: qh.shapes.lgShape)
                .contentShape(qh.shapes.lgShape)
            }
            .buttonStyle(.plain)
            .accessibilityAddTraits(.isButton)
        }
    }

    private func tile(_ value: ReaderView) -> some View {
        let selected = value == selection
        let tint = selected ? qh.colors.primary : qh.colors.inkSecondary
        return Button {
            guard value != selection else { return }
            QhHaptics.shared.perform(.segment)
            onView(value)
        } label: {
            VStack(spacing: QhSpacing.x1) {
                Image(systemName: icon(value)).font(.system(size: 22, weight: .medium)).foregroundStyle(tint).frame(height: 28)
                Text(copy.reading.view(value: value)).qhText({ $0.label.weight("SemiBold") }).multilineTextAlignment(.center)
            }
            .padding(.horizontal, QhSpacing.x2).padding(.vertical, QhSpacing.x2)
            .frame(maxWidth: .infinity, minHeight: 84)
            .background(selected ? qh.colors.primaryContainer : qh.colors.surfaceMuted, in: qh.shapes.lgShape)
            .overlay { qh.shapes.lgShape.stroke(selected ? qh.colors.primary : Color.clear, lineWidth: 2) }
            .contentShape(qh.shapes.lgShape)
        }
        .buttonStyle(.plain)
        .accessibilityAddTraits(selected ? [.isButton, .isSelected] : .isButton)
    }

    private func icon(_ value: ReaderView) -> String {
        switch value {
        case .arabicTranslation: return "text.justify"
        case .translation: return "text.quote"
        case .arabic: return "textformat"
        default: return "book.pages"
        }
    }
}
