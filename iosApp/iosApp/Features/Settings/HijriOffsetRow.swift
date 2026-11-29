import ComposeApp
import SwiftUI

/// "Hijri date correction" (task S): moves the Hijri date of the app by -2...+2 days, for a country that starts Ramadan or a feast on
/// another day. A `QhStepper` in the «Календарь» section of Settings. Android: `StepperRow`.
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
        QhStepper(accessibilityLabel: s.hijriOffsetTitle, accessibilityValue: s.valueDescription(offset: Int32(offset)),
                  onUp: offset < 2 ? { model.setHijriOffset(offset + 1) } : nil,
                  onDown: offset > -2 ? { model.setHijriOffset(offset - 1) } : nil) {
            HStack(alignment: .top, spacing: QhSpacing.x3) {
                QhIconTile(icon: "calendar", tint: qh.colors.gold)
                VStack(alignment: .leading, spacing: 2) {
                    Text(s.hijriOffsetTitle).qhText({ $0.body })
                    Text(s.valueDescription(offset: Int32(offset))).qhText({ $0.body }, color: { $0.primary })
                    Text(s.hijriOffsetDescription).qhText({ $0.label.weight("Regular") }, color: { $0.inkSecondary })
                }
            }
        }
    }
}
