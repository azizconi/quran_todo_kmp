import ComposeApp
import SwiftUI

/// "Hijri date correction" (task S): moves the Hijri date of the app by -2...+2 days, for a country that starts Ramadan or a feast on
/// another day. Android: `StepperRow` in the language section of the settings.
struct HijriOffsetRow: View {
    @Environment(\.qh) private var qh
    @Environment(Copy.self) private var copy
    let model: SettingsModel

    private static var cache: [String: SeasonCopy] = [:]

    private var season: SeasonCopy {
        let key = copy.language.name
        if let hit = Self.cache[key] { return hit }
        let made = IosCopy.shared.seasonCopy()
        Self.cache[key] = made
        return made
    }

    var body: some View {
        let s = season
        let offset = Int(model.hijriOffset.value.int32Value)
        VStack(alignment: .leading, spacing: QhSpacing.x2) {
            HStack(spacing: QhSpacing.x3) {
                QhIconTile(icon: "calendar", tint: qh.colors.gold)
                Text(s.hijriOffsetTitle).qhText({ $0.title2 }).frame(maxWidth: .infinity, alignment: .leading)
                HStack(spacing: QhSpacing.x2) {
                    stepButton("minus", enabled: offset > -2) { model.setHijriOffset(offset - 1) }
                    Text(s.signed(offset: Int32(offset)))
                        .qhText({ $0.title1 })
                        .monospacedDigit()
                        .frame(minWidth: 36)
                    stepButton("plus", enabled: offset < 2) { model.setHijriOffset(offset + 1) }
                }
                .accessibilityElement(children: .ignore)
                .accessibilityLabel(s.valueDescription(offset: Int32(offset)))
                .accessibilityAdjustableAction { direction in
                    switch direction {
                    case .increment: if offset < 2 { model.setHijriOffset(offset + 1) }
                    case .decrement: if offset > -2 { model.setHijriOffset(offset - 1) }
                    @unknown default: break
                    }
                }
            }
            Text(s.hijriOffsetDescription).qhText({ $0.callout }, color: { $0.inkSecondary })
        }
        .padding(.horizontal, QhSpacing.card)
        .padding(.vertical, QhSpacing.x3)
    }

    private func stepButton(_ symbol: String, enabled: Bool, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            Image(systemName: symbol)
                .font(.system(size: 15, weight: .semibold))
                .foregroundStyle(enabled ? qh.colors.ink : qh.colors.inkTertiary)
                .frame(width: 44, height: 44)
                .background(Circle().fill(qh.colors.surfaceStrong))
        }
        .buttonStyle(.plain)
        .disabled(!enabled)
        .accessibilityHidden(true)
    }
}
