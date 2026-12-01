import ComposeApp
import SwiftUI
import UIKit

/// The "Ayah notification" block of Settings (docs/redesign/AYAH_NOTIFICATIONS_PLAN.md §9.1; Android `AyahNotifSection`). To be put into
/// the reminders part of `SettingsScreen` after the merge. The switch, and while it is on: how often, when, "Show an example". Turning it
/// on asks the notification permission first; a refusal leaves it off and says how to allow it.
struct AyahNotifSection: View {
    @Environment(\.qh) private var qh
    @Environment(Copy.self) private var copy
    @Environment(\.scenePhase) private var scenePhase
    @State private var enabled = IosAyahNotif.shared.enabled
    @State private var frequency = Int(IosAyahNotif.shared.frequencyIndex)
    @State private var slot = Int(IosAyahNotif.shared.slotIndex)
    @State private var hideOnLock = IosAyahNotif.shared.hideOnLockScreen
    @State private var blocked = false

    var body: some View {
        let language = copy.language
        let c = IosAyahNotif.shared.words(language: language)
        SettingsSection(title: "") {
            QhSwitchRow(title: c.featureTitle, isOn: Track.bind(enabledBinding, "ayah_notif_feature_title"), icon: "book", iconTint: qh.colors.primary)
            if enabled {
                VStack(alignment: .leading, spacing: QhSpacing.x2) {
                    Text(c.frequencyLabel).qhText({ $0.body }, color: { $0.ink })
                    QhSegmentedControl(options: IosAyahNotif.shared.frequencyTitles(language: language), selection: Track.bind(frequencyBinding, "ayah_notif_frequency"))
                }
                VStack(alignment: .leading, spacing: QhSpacing.x2) {
                    Text(c.timeLabel).qhText({ $0.body }, color: { $0.ink })
                    QhSegmentedControl(options: IosAyahNotif.shared.slotTitles(language: language), selection: Track.bind(slotBinding, "ayah_notif_slot"))
                }
                QhSwitchRow(title: c.hideOnLockScreen, isOn: Track.bind(hideOnLockBinding, "ayah_notif_hide_on_lock_screen"), icon: "lock", iconTint: qh.colors.primary)
                QhButton(c.sample, variant: .tonal, size: .s) { Track.tap("ayah_notif_sample");
                    IosAyahNotif.shared.showSample { _ in }
                }
            }
            if blocked {
                VStack(alignment: .leading, spacing: QhSpacing.x2) {
                    Text(c.blocked).qhText({ $0.callout }, color: { $0.inkSecondary })
                    QhButton(c.openSettings, variant: .tonal, size: .s) { Track.tap("ayah_notif_open_settings");
                        if let url = URL(string: UIApplication.openNotificationSettingsURLString) { UIApplication.shared.open(url) }
                    }
                }
                .frame(maxWidth: .infinity, alignment: .leading)
                .accessibilityElement(children: .combine)
            }
        }
        .animation(QhMotion.reduced ? nil : QhMotion.gentle, value: enabled)
        .task { await refreshBlocked() }
        .onChange(of: scenePhase) { _, phase in
            if phase == .active { Task { await refreshBlocked() } }
        }
    }

    private var enabledBinding: Binding<Bool> {
        Binding(
            get: { enabled },
            set: { on in
                Task {
                    if on {
                        let granted = await NotificationPermission.request()
                        if granted { IosAyahNotif.shared.setEnabled(on: true) }
                        enabled = granted
                        blocked = !granted
                    } else {
                        IosAyahNotif.shared.setEnabled(on: false)
                        enabled = false
                        blocked = false
                    }
                }
            }
        )
    }

    private var frequencyBinding: Binding<Int> {
        Binding(get: { frequency }, set: { value in
            frequency = value
            IosAyahNotif.shared.setFrequencyIndex(index: Int32(value))
        })
    }

    private var slotBinding: Binding<Int> {
        Binding(get: { slot }, set: { value in
            slot = value
            IosAyahNotif.shared.setSlotIndex(index: Int32(value))
        })
    }

    private var hideOnLockBinding: Binding<Bool> {
        Binding(get: { hideOnLock }, set: { value in
            hideOnLock = value
            IosAyahNotif.shared.setHideOnLockScreen(on: value)
        })
    }

    private func refreshBlocked() async {
        enabled = IosAyahNotif.shared.enabled
        hideOnLock = IosAyahNotif.shared.hideOnLockScreen
        let status = await NotificationPermission.status()
        blocked = enabled && status == .denied
    }
}
