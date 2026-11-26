import ComposeApp
import SwiftUI

/// "Seasonal reminders" of Settings (`SeasonSection.kt`): a switch for each kind (Ramadan is on from the start, the others are off).
/// Local notifications only; turning one on asks the notification permission first, and a refusal puts the switch back.
struct SeasonSettingsSection: View {
    @Environment(\.qh) private var qh
    @Environment(Copy.self) private var copy
    @Environment(\.toaster) private var toaster
    @State private var on: Set<SeasonNotifyKind> = []

    private var controller: SeasonNotifyController { IosUi.shared.seasonNotify }

    var body: some View {
        let c = copy.season
        SettingsSection(title: c.settingsTitle, footnote: c.settingsFooter) {
            ForEach(Array(SeasonNotifyKind.allCases.enumerated()), id: \.offset) { index, kind in
                if index > 0 { QhRowDivider() }
                QhSwitchRow(title: c.notifyLabel(kind: kind), isOn: binding(kind), icon: "calendar", iconTint: qh.colors.primary)
            }
        }
        .task { refresh() }
    }

    private func refresh() {
        on = Set(SeasonNotifyKind.allCases.filter { IosUi.shared.seasonPrefs.isOn(kind: $0) })
    }

    private func binding(_ kind: SeasonNotifyKind) -> Binding<Bool> {
        Binding(
            get: { on.contains(kind) },
            set: { enable in
                Task {
                    if enable {
                        let granted = await NotificationPermission.request()
                        guard granted else { toaster.show(copy.reminderCopy.deniedToast, kind: .error); return }
                    }
                    controller.setEnabled(kind: kind, enabled: enable)
                    refresh()
                }
            }
        )
    }
}
