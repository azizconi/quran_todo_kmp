import ComposeApp
import SwiftUI

/// The Hifz+ row at the top of Settings: a gold icon tile, «Hifz+» and one short line, a chevron. A subscriber sees a small check and,
/// for a subscription with an end, the date; lifetime shows nothing extra. Without Hifz+ the line is what the plan brings.
/// Pure view: the caller says whether the person has Hifz+ and what a tap does. No prices here (they are the paywall's, from the store).
struct HifzPlusCard: View {
    @Environment(\.qh) private var qh
    @Environment(Copy.self) private var copy
    @Environment(\.dynamicTypeSize) private var dynamicType
    let isPlus: Bool
    /// «until 12 Jan» for a subscription with an end; nil for lifetime.
    var statusLine: String?
    let open: () -> Void

    var body: some View {
        let words = SettingsRootCopy.of(copy.language)
        Button(action: { Track.tap("subscription_open"); open() }) {
            HStack(alignment: .center, spacing: QhSpacing.x3) {
                if !dynamicType.isAccessibilitySize { tile }
                VStack(alignment: .leading, spacing: 2) {
                    if dynamicType.isAccessibilitySize { tile }
                    HStack(spacing: QhSpacing.x2) {
                        Text("Hifz+").qhText({ $0.title2 }, color: { $0.ink }).fixedSize(horizontal: false, vertical: true)
                        if isPlus {
                            Image(systemName: "checkmark.circle.fill").qhIcon(16, weight: .semibold, relativeTo: .body)
                                .foregroundStyle(qh.colors.primary).accessibilityHidden(true)
                        }
                    }
                    if let line = isPlus ? statusLine : words.plusBenefits, !line.isEmpty {
                        Text(line).qhText({ $0.body }, color: { $0.inkSecondary }).fixedSize(horizontal: false, vertical: true)
                    }
                }
                Spacer(minLength: QhSpacing.x2)
                Image(systemName: "chevron.right").qhIcon(13, weight: .semibold, relativeTo: .footnote)
                    .foregroundStyle(qh.colors.inkTertiary).accessibilityHidden(true)
            }
            .padding(QhSpacing.x4)
            .frame(maxWidth: .infinity, minHeight: QhSpacing.minTouch, alignment: .leading)
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .accessibilityElement(children: .combine)
        .accessibilityAddTraits(.isButton)
        .background(qh.colors.surface, in: RoundedRectangle(cornerRadius: 26, style: .continuous))
    }

    private var tile: some View {
        Image(systemName: "mic.fill")
            .qhIcon(22, weight: .semibold, relativeTo: .title2)
            .foregroundStyle(qh.isDark ? Color.black.opacity(0.75) : Color.white)
            .frame(width: 52, height: 52)
            .background(qh.colors.gold, in: RoundedRectangle(cornerRadius: 14, style: .continuous))
            .accessibilityHidden(true)
    }
}
