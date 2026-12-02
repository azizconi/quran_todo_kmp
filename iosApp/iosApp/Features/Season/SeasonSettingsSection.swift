import ComposeApp
import SwiftUI

/// "Seasonal reminders" of Settings (`SeasonSection.kt`): a switch for each kind (Ramadan is on from the start, the others are off).
/// Local notifications only; turning one on asks the notification permission first, and a refusal puts the switch back.
struct SeasonSettingsSection: View {
    @Environment(\.qh) private var qh
    @Environment(Copy.self) private var copy
    @Environment(\.toaster) private var toaster
    @State private var on: Set<SeasonNotifyKind> = []
    @State private var showPage = false

    private var controller: SeasonNotifyController { IosUi.shared.seasonNotify }

    var body: some View {
        let c = copy.season
        let words = SettingsRootCopy.of(copy.language)
        SettingsSection(title: "") {
            QhValueRow(title: c.settingsTitle, value: on.isEmpty ? words.off : "\(on.count)", icon: "calendar",
                       iconTint: qh.colors.primary) { Track.tap("season_settings_title"); showPage = true }
        }
        .navigationDestination(isPresented: $showPage) { page(c) }
        .task { refresh() }
    }

    /// The five switches, one page below the Reminders page.
    private func page(_ c: SeasonUiCopy) -> some View {
        Form {
            SettingsSection(title: "") {
                ForEach(Array(SeasonNotifyKind.allCases.enumerated()), id: \.offset) { _, kind in
                    QhSwitchRow(title: c.notifyLabel(kind: kind), isOn: Track.bind(binding(kind), "season_binding"), icon: "calendar", iconTint: qh.colors.primary)
                }
            }
        }
        .qhSettingsForm()
        .navigationTitle(c.settingsTitle)
        .navigationBarTitleDisplayMode(.inline)
        .onAppear { refresh() }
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
