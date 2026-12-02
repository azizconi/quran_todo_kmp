import ComposeApp
import SwiftUI

/// A round button of the ayah sheet: a 60 pt circle with the icon and its word under it.
struct AyahRoundButton: View {
    @Environment(\.qh) private var qh
    let icon: String
    let label: String
    var filled = false
    /// The icon bounces when this turns true (the bookmark filling).
    var bounce = false
    var replace = false
    @ScaledMetric(relativeTo: .body) private var side: CGFloat = 60

    var body: some View {
        VStack(spacing: QhSpacing.x2) {
            Image(systemName: icon)
                .qhIcon(22, weight: .semibold, relativeTo: .body)
                .foregroundStyle(filled ? qh.colors.onPrimary : qh.colors.primary)
                .contentTransition(replace ? .symbolEffect(.replace) : .identity)
                .symbolEffect(.bounce, value: bounce)
                .frame(width: side, height: side)
                .background(filled ? qh.colors.primary : qh.colors.primaryContainer, in: Circle())
            Text(label).qhText({ $0.label }, color: { $0.ink }).lineLimit(2).multilineTextAlignment(.center)
        }
        .frame(minWidth: 72, minHeight: QhSpacing.minTouch)
        .contentShape(Rectangle())
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(label)
        .accessibilityAddTraits(.isButton)
    }
}

/// The press of a round button: a small squeeze, no haptic of its own.
struct AyahPressStyle: ButtonStyle {
    func makeBody(configuration: Configuration) -> some View {
        configuration.label
            .scaleEffect(configuration.isPressed && !QhMotion.reduced ? 0.95 : 1)
            .animation(QhMotion.reduced ? nil : QhMotion.press, value: configuration.isPressed)
    }
}

/// A row of the ayah sheet: a 30 pt coloured tile with a white icon, the title, a quiet value on the right (what is learned, the note), a chevron.
struct AyahSheetRow: View {
    @Environment(\.qh) private var qh
    let icon: String?
    let tile: Color
    let title: String
    var trailing: String?
    var similar = false
    var chevron = "chevron.forward"
    let action: () -> Void
    @ScaledMetric(relativeTo: .body) private var side: CGFloat = 30

    var body: some View {
        HStack(spacing: 14) {
            Group {
                if let icon {
                    Image(systemName: icon).font(.system(size: side * 0.55, weight: .semibold)).foregroundStyle(.white)
                } else if similar {
                    SimilarRings(size: side * 0.6, color: .white)
                }
            }
            .frame(width: side, height: side)
            .background(tile, in: RoundedRectangle(cornerRadius: 8, style: .continuous))
            .accessibilityHidden(true)
            Text(title).qhText({ $0.body }).lineLimit(3)
            Spacer(minLength: 0)
            if let trailing {
                Text(trailing).qhText({ $0.callout }, color: { $0.inkSecondary }).lineLimit(1).frame(maxWidth: 140, alignment: .trailing)
            }
            Image(systemName: chevron).font(.system(size: 13, weight: .semibold)).foregroundStyle(qh.colors.inkTertiary).accessibilityHidden(true)
        }
        .padding(.horizontal, QhSpacing.x4)
        .frame(maxWidth: .infinity, minHeight: 54, alignment: .leading)
        .pressable(shape: Rectangle(), action: action)
        .accessibilityElement(children: .combine)
        .accessibilityAddTraits(.isButton)
    }
}

/// The hairline between two rows of the card, starting under the title (after the tile).
struct AyahSheetDivider: View {
    @Environment(\.qh) private var qh
    var body: some View {
        Rectangle().fill(qh.colors.hairline).frame(height: 1).padding(.leading, 60)
    }
}
