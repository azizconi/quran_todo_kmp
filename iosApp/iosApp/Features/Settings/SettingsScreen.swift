import ComposeApp
import SwiftUI

/// The Settings tab (owner's minimal design): a large title, the Hifz+ card first (the paid benefits are always on top), then ONE
/// inset grouped list with six rows, each with a coloured icon tile, a title, a short current value and a chevron. Nothing else sits
/// on the root: every setting lives in one of the six screens (`SettingsPageScreen`, and «My goals and screen» of the Today feature).
///
/// At accessibility text sizes the value moves under the title (the system `LabeledContent` and `RowLabel` do it), nothing is cut.
struct SettingsScreen: View {
    @Environment(\.qh) private var qh
    @Environment(Copy.self) private var copy
    @Environment(Router.self) private var router
    @State private var model = SettingsModel()
    @State private var todayModel = TodayModel()
    @Environment(\.qhLayout) private var layout
    private var env: AppEnvironment { AppEnvironment.shared }

    var body: some View {
        let words = SettingsRootCopy.of(copy.language)
        Form {
            HifzPlusSettingsSection()
            SettingsSection(title: "") {
                QhValueRow(title: copy.today.myGoalsScreenTitle, value: goalsValue(words), icon: "target", iconTint: SettingsTiles.goals) { Track.tap("settings_my_goals_screen_title");
                    router.push(.myGoals, in: .settings)
                }
                .listRowBackground(rowBackground(.myGoals))
                QhValueRow(title: words.reading, value: SettingsHubCopyKt.shortEditionName(name: TranslationChoiceModel.shared.edition(for: copy.language).name.of(language: copy.language)),
                           icon: "character.book.closed", iconTint: SettingsTiles.reading) { Track.tap("settings_reading");
                    router.push(.settingsPage(.reading))
                }
                .listRowBackground(rowBackground(.settingsPage(.reading)))
                QhValueRow(title: words.textLook, value: "", icon: "textformat.size", iconTint: SettingsTiles.look) { Track.tap("settings_text_look");
                    router.push(.settingsPage(.look))
                }
                .listRowBackground(rowBackground(.settingsPage(.look)))
                QhValueRow(title: words.reminders, value: reminderValue(words), icon: "bell", iconTint: SettingsTiles.reminders) { Track.tap("settings_reminders");
                    router.push(.settingsPage(.reminders))
                }
                .listRowBackground(rowBackground(.settingsPage(.reminders)))
                QhValueRow(title: words.data, value: "", icon: "externaldrive", iconTint: SettingsTiles.data) { Track.tap("settings_data");
                    router.push(.settingsPage(.data))
                }
                .listRowBackground(rowBackground(.settingsPage(.data)))
                QhValueRow(title: words.about, value: "", icon: "info.circle", iconTint: SettingsTiles.about) { Track.tap("settings_about");
                    router.push(.settingsPage(.about))
                }
                .listRowBackground(rowBackground(.settingsPage(.about)))
            }
        }
        .qhSettingsForm()
        .navigationTitle(copy.s7Settings.native.settingsTitle)
        .navigationBarTitleDisplayMode(.large)
        .onAppear { QhHaptics.shared.prepare() }
    }

    /// The row of the page that is open beside the list (landscape) is tinted.
    private func rowBackground(_ route: Route) -> Color {
        layout == .landscape && router.settingsDetail == route ? qh.colors.primaryContainer.opacity(0.55) : qh.colors.surface
    }

    /// The goals that are on, in the order of the Today tab: «Memorize, Read».
    private func goalsValue(_ words: SettingsRootCopy) -> String {
        let ui = todayModel.ui.value
        let names = todayGoalOrder.filter { ui.goals.has(goal: $0) }.map { copy.today.goalName(goal: $0) }
        // As in the mockup: «Читать, понимать» — the first name as is, the rest in lower case.
        let shown = names.enumerated().map { $0.offset == 0 ? $0.element : $0.element.lowercased() }
        // A cut-off list is noise: one goal by name, several by count.
        if shown.isEmpty { return words.noGoals }
        return shown.count == 1 ? shown[0] : "\(shown.count)"
    }

    /// The time of the daily lesson reminder, or «Off».
    private func reminderValue(_ words: SettingsRootCopy) -> String {
        guard model.reminderEnabled.value.boolValue else { return words.off }
        return ReminderSection.timeText(Int(model.reminderMinute.value.int32Value))
    }
}
