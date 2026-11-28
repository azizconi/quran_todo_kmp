import ComposeApp
import SwiftUI

/// The root of the Today tab. STUB of package K (the init signature is final); package I1 replaces the body: the large title, the date line,
/// the horizon band, the goal strip, the cards in the person's order, the season card and the tip, with the edit mode.
struct TodayScreen: View {
    let actions: TodayActions
    @Environment(Copy.self) private var copy

    init(actions: TodayActions) {
        self.actions = actions
    }

    var body: some View {
        Text(copy.today.title)
            .navigationTitle(copy.today.title)
    }
}
