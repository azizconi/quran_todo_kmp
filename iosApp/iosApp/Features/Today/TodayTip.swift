import ComposeApp
import SwiftUI

/// The one-time tip of the screen ("This is your screen..."): a native inline card with a close button. Shown from the third day of use
/// until it is closed (`TodayUi_.tipVisible`).
struct TodayTipCard: View {
    let onClose: () -> Void
    @Environment(Copy.self) private var copy
    @Environment(\.qh) private var qh

    var body: some View {
        HStack(alignment: .top, spacing: QhSpacing.x3) {
            Image(systemName: "lightbulb").qhIcon(20, weight: .semibold, relativeTo: .title3)
                .foregroundStyle(qh.colors.gold)
                .frame(width: 36, height: 36)
                .background(qh.colors.goldContainer, in: Circle())
                .padding(.top, QhSpacing.x2)
                .accessibilityHidden(true)
            Text(copy.today.tipText)
                .qhText({ $0.callout }, color: { $0.ink })
                .fixedSize(horizontal: false, vertical: true)
                .frame(maxWidth: .infinity, alignment: .leading)
                .padding(.vertical, QhSpacing.x3)
            Button(action: onClose) {
                Image(systemName: "xmark").qhIcon(13, weight: .semibold, relativeTo: .footnote)
                    .foregroundStyle(qh.colors.inkTertiary)
                    .frame(width: QhSpacing.minTouch, height: QhSpacing.minTouch)
                    .contentShape(Rectangle())
            }
            .buttonStyle(.plain)
            .accessibilityLabel(copy.today.tipClose)
        }
        .padding(.leading, QhSpacing.card)
        .background(qh.colors.surface, in: RoundedRectangle(cornerRadius: 20, style: .continuous))
        .accessibilityElement(children: .contain)
    }
}
