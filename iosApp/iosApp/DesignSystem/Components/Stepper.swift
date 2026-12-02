import SwiftUI

/// The one «−» / «+» control of the app (owner: the system `Stepper` joins both halves with no gap). The label sits on the left and takes
/// the room; the two round buttons (44 pt, growing with Dynamic Type) sit on the right with 12 pt between them. A nil closure is the end
/// of the scale: that button is off. VoiceOver gets one adjustable element (swipe up/down) with [accessibilityLabel] and
/// [accessibilityValue]. At accessibility sizes the buttons drop under the label, so the label wraps on whole words.
struct QhStepper<Label: View>: View {
    let accessibilityLabel: String
    var accessibilityValue: String?
    /// «+»; nil turns the button off.
    let onUp: (() -> Void)?
    /// «−»; nil turns the button off.
    let onDown: (() -> Void)?
    @ViewBuilder let label: () -> Label
    @Environment(\.qh) private var qh
    @Environment(\.dynamicTypeSize) private var typeSize
    @ScaledMetric(relativeTo: .title2) private var side: CGFloat = 44

    var body: some View {
        Group {
            if typeSize.isAccessibilitySize {
                VStack(alignment: .leading, spacing: QhSpacing.x2) {
                    label().frame(maxWidth: .infinity, alignment: .leading).fixedSize(horizontal: false, vertical: true)
                    buttons
                }
            } else {
                HStack(spacing: QhSpacing.x3) {
                    label().frame(maxWidth: .infinity, alignment: .leading).fixedSize(horizontal: false, vertical: true)
                    buttons
                }
            }
        }
        .frame(minHeight: QhSpacing.minTouch)
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(accessibilityLabel)
        .accessibilityValue(accessibilityValue ?? "")
        .accessibilityAdjustableAction { direction in
            switch direction {
            case .increment: onUp?()
            case .decrement: onDown?()
            @unknown default: break
            }
        }
    }

    private var buttons: some View {
        HStack(spacing: QhSpacing.x3) {
            button("minus", onDown)
            button("plus", onUp)
        }
        .fixedSize()
    }

    private func button(_ symbol: String, _ action: (() -> Void)?) -> some View {
        Button { action?() } label: {
            Image(systemName: symbol).qhIcon(18, weight: .semibold, relativeTo: .body)
                .foregroundStyle(action == nil ? qh.colors.inkTertiary : qh.colors.primary)
                .frame(width: side, height: side)
                .background(action == nil ? qh.colors.surfaceMuted : qh.colors.primaryContainer, in: Circle())
                .contentShape(Circle())
        }
        .buttonStyle(.borderless)
        .disabled(action == nil)
        .accessibilityHidden(true)
    }
}
