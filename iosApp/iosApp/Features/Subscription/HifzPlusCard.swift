import ComposeApp
import SwiftUI

/// The big Hifz+ card at the top of Settings: a gold icon tile, «Hifz+» with what is paid (or «active» with quick actions), a chevron.
/// Pure view: the caller says whether the person has Hifz+ and what a tap does. No prices here (they are the paywall's, from the store).
struct HifzPlusCard: View {
    @Environment(\.qh) private var qh
    @Environment(Copy.self) private var copy
    @Environment(\.dynamicTypeSize) private var dynamicType
    let isPlus: Bool
    /// «Active · until 12 Jan» for a subscriber.
    var statusLine: String?
    /// The free check of the day is still there (only without Hifz+).
    var freeCheckLeft: Bool
    let open: () -> Void
    let checkByVoice: () -> Void
    let iCloud: () -> Void

    var body: some View {
        let words = SettingsRootCopy.of(copy.language)
        VStack(alignment: .leading, spacing: 0) {
            Button(action: open) {
                HStack(alignment: .center, spacing: QhSpacing.x3) {
                    if !dynamicType.isAccessibilitySize { tile }
                    VStack(alignment: .leading, spacing: 2) {
                        if dynamicType.isAccessibilitySize { tile }
                        Text(isPlus ? words.plusActive : "Hifz+").qhText({ $0.title2 }, color: { $0.ink })
                            .fixedSize(horizontal: false, vertical: true)
                        subtitle(words)
                        if freeCheckLeft {
                            // A small gold second line, only where it fits in one line.
                            ViewThatFits(in: .horizontal) {
                                Text(words.plusFreeCheck).qhText({ $0.label }, color: { $0.gold }).lineLimit(1).fixedSize()
                                EmptyView()
                            }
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
            if isPlus {
                Divider().padding(.horizontal, QhSpacing.x4)
                HStack(spacing: QhSpacing.x2) {
                    action(words.plusCheckByVoice, icon: "mic.fill", run: checkByVoice)
                    action(words.plusICloud, icon: "icloud", run: iCloud)
                }
                .padding(QhSpacing.x2)
            }
        }
        .background(qh.colors.surface, in: RoundedRectangle(cornerRadius: 26, style: .continuous))
    }

    @ViewBuilder
    private func subtitle(_ words: SettingsRootCopy) -> some View {
        let text = isPlus ? (statusLine ?? "") : words.plusBenefits
        if dynamicType.isAccessibilitySize {
            Text(text).qhText({ $0.body }, color: { $0.inkSecondary }).fixedSize(horizontal: false, vertical: true)
        } else {
            Text(text).qhText({ $0.body }, color: { $0.inkSecondary }).lineLimit(1).minimumScaleFactor(0.85)
        }
    }

    private var tile: some View {
        Image(systemName: "mic.fill")
            .qhIcon(22, weight: .semibold, relativeTo: .title2)
            .foregroundStyle(qh.isDark ? Color.black.opacity(0.75) : Color.white)
            .frame(width: 52, height: 52)
            .background(qh.colors.gold, in: RoundedRectangle(cornerRadius: 14, style: .continuous))
            .accessibilityHidden(true)
    }

    private func action(_ title: String, icon: String, run: @escaping () -> Void) -> some View {
        Button(action: run) {
            HStack(spacing: QhSpacing.x1) {
                Image(systemName: icon).qhIcon(14, weight: .semibold, relativeTo: .subheadline).accessibilityHidden(true)
                Text(title).qhText({ $0.label }, color: { $0.primary }).fixedSize(horizontal: false, vertical: true)
            }
            .frame(maxWidth: .infinity, minHeight: QhSpacing.minTouch)
            .background(qh.colors.surfaceMuted, in: RoundedRectangle(cornerRadius: 12, style: .continuous))
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
    }
}
