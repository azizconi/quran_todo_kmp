import ComposeApp
import SwiftUI

/// A round button of the ayah sheet: a 56 pt circle with the icon and its word under it.
struct AyahRoundButton: View {
    @Environment(\.qh) private var qh
    let icon: String
    let label: String
    var filled = false
    /// The icon bounces when this turns true (the bookmark filling).
    var bounce = false
    var replace = false
    @ScaledMetric(relativeTo: .body) private var side: CGFloat = 56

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

/// A row of the ayah sheet: tile, title, a quiet value on the right (what is learned, the note), a chevron.
struct AyahSheetRow: View {
    @Environment(\.qh) private var qh
    let icon: String?
    let title: String
    var trailing: String?
    var similar = false
    var chevron = "chevron.forward"
    let action: () -> Void

    var body: some View {
        HStack(spacing: QhSpacing.x3) {
            if let icon { QhIconTile(icon: icon) } else if similar { AyahSimilarTile() }
            Text(title).qhText({ $0.title2 }).lineLimit(2)
            Spacer(minLength: 0)
            if let trailing {
                Text(trailing).qhText({ $0.callout }, color: { $0.inkSecondary }).lineLimit(1).frame(maxWidth: 140, alignment: .trailing)
            }
            Image(systemName: chevron).font(.system(size: 13, weight: .semibold)).foregroundStyle(qh.colors.inkTertiary).accessibilityHidden(true)
        }
        .frame(maxWidth: .infinity, minHeight: 56, alignment: .leading)
        .pressable(shape: qh.shapes.mdShape, action: action)
        .accessibilityElement(children: .combine)
        .accessibilityAddTraits(.isButton)
    }
}

/// The «Похожие аяты» tile: the two rings on the same filled tile as `QhIconTile`.
private struct AyahSimilarTile: View {
    @Environment(\.qh) private var qh
    @ScaledMetric(relativeTo: .body) private var side: CGFloat = 28

    var body: some View {
        SimilarRings(size: side * 0.6, color: qh.isDark ? Color.black.opacity(0.75) : Color.white)
            .frame(width: side, height: side)
            .background(qh.colors.primary, in: RoundedRectangle(cornerRadius: side * 0.23, style: .continuous))
            .accessibilityHidden(true)
    }
}
