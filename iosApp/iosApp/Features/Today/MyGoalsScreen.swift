import ComposeApp
import SwiftUI

/// "My goals and screen" (Settings, first row; `Route.myGoals`). STUB of package K (the init signature is final); package I1 replaces the
/// body: a toggle and a stepper per goal, "Lesson ≈ N min" with "Change plan" (`actions.openPlan`) for Memorize, then "Tabs" (show Today,
/// the first tab, a mini preview of the bar) and "Memorize" (`actions.openMemorize`).
struct MyGoalsScreen: View {
    let actions: TodayActions
    @Environment(Copy.self) private var copy

    init(actions: TodayActions) {
        self.actions = actions
    }

    var body: some View {
        Text(copy.today.myGoalsScreenTitle)
            .navigationTitle(copy.today.myGoalsScreenTitle)
    }
}
