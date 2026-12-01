import ComposeApp
import SwiftUI
import UserNotifications

/// The "Reminder" section of Settings (Android `ReminderSection`): a switch, the time of the day, a note under it, and a notice when
/// the reminder is on but notifications are off in the system. Turning it on asks the notification permission first; a refusal puts
/// the switch back and says why.
struct ReminderSection: View {
    @Environment(\.qh) private var qh
    @Environment(Copy.self) private var copy
    @Environment(\.toaster) private var toaster
    @Environment(\.scenePhase) private var scenePhase
    let model: SettingsModel
    @State private var showTime = false

    var body: some View {
        let r = copy.reminderCopy
        let on = model.reminderEnabled.value.boolValue
        // The title of the section names what it holds: the daily reminder first, the seasonal ones and the calendar follow.
        SettingsSection(title: "") {
            QhSwitchRow(title: r.toggleTitle, isOn: Track.bind(enabledBinding(r), "reminder_toggle_title"), icon: "bell", iconTint: qh.colors.primary)
            if on {
                QhValueRow(title: r.timeTitle, value: Self.timeText(Int(model.reminderMinute.value.int32Value)),
                           icon: "clock", iconTint: qh.colors.gold) { Track.tap("reminder_time_title"); showTime = true }
                ReminderDaysRow(model: model)
            }
            if on && model.notificationsBlocked {
                VStack(alignment: .leading, spacing: QhSpacing.x2) {
                    Text(r.blockedTitle).qhText({ $0.title2 }, color: { $0.danger })
                    Text(r.blockedBody).qhText({ $0.callout }, color: { $0.inkSecondary })
                    QhButton(r.openSettings, variant: .tonal, size: .s) { Track.tap("reminder_open_settings");
                        if let url = URL(string: UIApplication.openNotificationSettingsURLString) { UIApplication.shared.open(url) }
                    }
                }
                .frame(maxWidth: .infinity, alignment: .leading)
                .accessibilityElement(children: .combine)
            }
        }
        .animation(QhMotion.reduced ? nil : QhMotion.gentle, value: on)
        .sheet(isPresented: $showTime) { ReminderTimeSheet(model: model) }
        .onChange(of: scenePhase) { _, phase in
            if phase == .active { Task { await model.refreshNotificationStatus() } }
        }
    }

    private func enabledBinding(_ r: ReminderCopy) -> Binding<Bool> {
        Binding(
            get: { model.reminderEnabled.value.boolValue },
            set: { on in
                Task {
                    let ok = await model.setReminder(on)
                    if !ok { toaster.show(r.deniedToast, kind: .error) }
                }
            }
        )
    }

    /// "20:00" or "8:00 PM" the way the phone writes times.
    static func timeText(_ minuteOfDay: Int) -> String {
        date(minuteOfDay).formatted(date: .omitted, time: .shortened)
    }

    static func date(_ minuteOfDay: Int) -> Date {
        let minute = min(max(minuteOfDay, 0), 24 * 60 - 1)
        return Calendar.current.date(bySettingHour: minute / 60, minute: minute % 60, second: 0, of: Date()) ?? Date()
    }
}

/// The weekdays of the reminder as seven round chips, Monday first (the order of the bits of `UiPrefs.reminderDays`).
private struct ReminderDaysRow: View {
    @Environment(\.qh) private var qh
    @Environment(Copy.self) private var copy
    let model: SettingsModel

    var body: some View {
        let r = copy.reminderCopy
        let mask = Int(model.reminderDays.value.int32Value)
        VStack(alignment: .leading, spacing: QhSpacing.x2) {
            Text(r.daysTitle).qhText({ $0.body }, color: { $0.ink })
            // A grid, not one row: at large text sizes the seven days wrap onto a second line instead of shrinking.
            LazyVGrid(columns: [GridItem(.adaptive(minimum: 48), spacing: 6)], alignment: .leading, spacing: 6) {
                ForEach(0..<7, id: \.self) { i in
                    let on = mask & (1 << i) != 0
                    Button { Track.tap("reminder_toggle_reminder_day"); model.toggleReminderDay(i) } label: {
                        Text(r.weekdays[i])
                            .qhText({ $0.label }, color: { on ? $0.onPrimary : $0.inkSecondary })
                            .frame(maxWidth: .infinity, minHeight: 44)
                            .background(Capsule().fill(on ? qh.colors.primary : qh.colors.primary.opacity(0.1)))
                    }
                    .buttonStyle(.borderless)
                    .accessibilityLabel(r.weekdays[i])
                    .accessibilityAddTraits(on ? [.isButton, .isSelected] : .isButton)
                }
            }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }
}

/// The time of the reminder: a wheel in a small sheet; "Done" keeps it.
struct ReminderTimeSheet: View {
    @Environment(Copy.self) private var copy
    @Environment(\.dismiss) private var dismiss
    let model: SettingsModel
    @State private var time = Date()

    var body: some View {
        let r = copy.reminderCopy
        NavigationStack {
            VStack(spacing: QhSpacing.x3) {
                DatePicker("", selection: $time, displayedComponents: .hourAndMinute)
                    .datePickerStyle(.wheel)
                    .labelsHidden()
                    .frame(maxWidth: .infinity)
                Spacer(minLength: 0)
            }
            .padding(.horizontal, QhSpacing.screen)
            .navigationTitle(r.timeDialogTitle)
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .confirmationAction) {
                    Button(r.done) { Track.tap("reminder_done");
                        let parts = Calendar.current.dateComponents([.hour, .minute], from: time)
                        model.setReminderMinute((parts.hour ?? 20) * 60 + (parts.minute ?? 0))
                        dismiss()
                    }
                    .fontWeight(.semibold)
                }
            }
        }
        .presentationDetents([.height(380)])
        .trackDismiss()
        .presentationDragIndicator(.visible)
        .onAppear { time = ReminderSection.date(Int(model.reminderMinute.value.int32Value)) }
    }
}
