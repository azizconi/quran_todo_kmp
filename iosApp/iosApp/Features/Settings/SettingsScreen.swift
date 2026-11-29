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
    private var env: AppEnvironment { AppEnvironment.shared }

    var body: some View {
        let words = SettingsRootCopy.of(copy.language)
        Form {
            HifzPlusSettingsSection()
            SettingsSection(title: "") {
                QhValueRow(title: copy.today.myGoalsScreenTitle, value: goalsValue(words), icon: "target", iconTint: qh.colors.primary) {
                    router.push(.myGoals, in: .settings)
                }
                QhValueRow(title: words.reading, value: TranslationChoiceModel.shared.edition(for: copy.language).name.of(language: copy.language),
                           icon: "character.book.closed", iconTint: qh.colors.gold) {
                    router.push(.settingsPage(.reading))
                }
                QhValueRow(title: words.textLook, value: "", icon: "textformat.size", iconTint: qh.colors.due) {
                    router.push(.settingsPage(.look))
                }
                QhValueRow(title: words.reminders, value: reminderValue(words), icon: "bell", iconTint: qh.colors.learned) {
                    router.push(.settingsPage(.reminders))
                }
                QhValueRow(title: words.data, value: "", icon: "externaldrive", iconTint: qh.colors.primary) {
                    router.push(.settingsPage(.data))
                }
                QhValueRow(title: words.about, value: "", icon: "info.circle", iconTint: qh.colors.inkSecondary) {
                    router.push(.settingsPage(.about))
                }
            }
        }
        .qhSettingsForm()
        .navigationTitle(copy.s7Settings.native.settingsTitle)
        .navigationBarTitleDisplayMode(.large)
        .onAppear { QhHaptics.shared.prepare() }
    }

    /// The goals that are on, in the order of the Today tab: «Memorize, Read».
    private func goalsValue(_ words: SettingsRootCopy) -> String {
        let ui = todayModel.ui.value
        let names = todayGoalOrder.filter { ui.goals.has(goal: $0) }.map { copy.today.goalName(goal: $0) }
        return names.isEmpty ? words.noGoals : names.joined(separator: ", ")
    }

    /// The time of the daily lesson reminder, or «Off».
    private func reminderValue(_ words: SettingsRootCopy) -> String {
        guard model.reminderEnabled.value.boolValue else { return words.off }
        return ReminderSection.timeText(Int(model.reminderMinute.value.int32Value))
    }
}
