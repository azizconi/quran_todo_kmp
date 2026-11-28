import SwiftUI

/// The place of the welcome for people who updated (phase 5, A). Package K only reserves it: the view draws nothing and nothing shows
/// it yet, so the screens do not change. Package IW fills it in with the four steps over `IosUi.shared.updateWelcome()`, and the root
/// shows it when `IosStartup.shared.updateWelcomePending(gate:)` says so.
struct UpdateWelcomeView: View {
    var body: some View {
        EmptyView()
    }
}
