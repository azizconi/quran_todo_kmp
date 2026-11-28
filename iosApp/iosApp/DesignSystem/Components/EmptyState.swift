import ComposeApp
import SwiftUI

/// A calm empty or error state (UX26: a system `ContentUnavailableView`): an illustration (by default the mihrab arch drawing itself in 900 ms with a calligraphy word inside),
/// a title, an optional message and an optional action button.
struct QhEmptyState<Illustration: View>: View {
    @Environment(\.qh) private var qh
    let title: String
    var message: String?
    var actionLabel: String?
    var onAction: (() -> Void)?
    /// A second, quieter button under the first (for example "Read as text" next to "Retry").
    var secondaryLabel: String?
    var onSecondary: (() -> Void)?
    @ViewBuilder var illustration: () -> Illustration
    @Environment(\.dynamicTypeSize) private var typeSize

    var body: some View {
        ContentUnavailableView {
            VStack(spacing: QhSpacing.x4) {
                illustration()
                Text(title)
                    .qhText({ $0.title1 })
                    .multilineTextAlignment(.center)
                    .fixedSize(horizontal: false, vertical: true)
                    .accessibilityAddTraits(.isHeader)
            }
        } description: {
            if let message {
                Text(message).qhText({ $0.body }, color: { $0.inkSecondary }).multilineTextAlignment(.center)
                    .fixedSize(horizontal: false, vertical: true)
            }
        } actions: {
            // From AX3 the buttons take the full width (phase 5, decision 4).
            let wide = typeSize >= .accessibility3
            if let actionLabel, let onAction {
                QhButton(actionLabel, variant: .tonal, size: .m, fullWidth: wide, action: onAction)
            }
            if let secondaryLabel, let onSecondary {
                QhButton(secondaryLabel, variant: .text, size: .m, fullWidth: wide, action: onSecondary)
            }
        }
    }
}

extension QhEmptyState where Illustration == MihrabCalligraphy {
    init(title: String, message: String? = nil, actionLabel: String? = nil, onAction: (() -> Void)? = nil) {
        self.init(title: title, message: message, actionLabel: actionLabel, onAction: onAction) { MihrabCalligraphy(width: 88) }
    }
}

extension QhEmptyState where Illustration == InkIllustration {
    /// An empty state with one of the nine line drawings (phase 5) above the title; the drawing follows Dynamic Type and is hidden at AX5.
    init(title: String, message: String? = nil, actionLabel: String? = nil, ink: InkId, onAction: (() -> Void)? = nil) {
        self.init(title: title, message: message, actionLabel: actionLabel, onAction: onAction) { InkIllustration(ink) }
    }
}

#Preview("Empty light") { EmptyPreview().qhPreviewTheme() }
#Preview("Empty dark") { EmptyPreview().qhPreviewTheme(dark: true) }

private struct EmptyPreview: View {
    var body: some View {
        QhEmptyState(title: "Nothing here yet", message: "Start a lesson and your progress will appear here.", actionLabel: "Start", onAction: {})
    }
}
