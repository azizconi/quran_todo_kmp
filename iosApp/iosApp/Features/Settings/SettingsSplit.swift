import ComposeApp
import SwiftUI

/// The Settings tab on a landscape wide window: the list in the sidebar, the open page beside it (its row is tinted). The page is kept
/// in `router.settingsDetail`, so a rotation or a Split View resize does not lose it; portrait and phones keep the list that pushes its
/// pages (`MainTabs`). A `NavigationSplitView`, not two stacks in the tab's stack, so both columns keep their own bars.
struct SettingsSplitView: View {
    @Environment(Router.self) private var router
    @Environment(\.qh) private var qh
    @State private var visibility: NavigationSplitViewVisibility = .all

    var body: some View {
        NavigationSplitView(columnVisibility: $visibility) {
            SettingsScreen()
                .navigationSplitViewColumnWidth(min: 320, ideal: 360, max: 400)
        } detail: {
            NavigationStack(path: router.binding(for: .settings)) {
                (router.settingsDetail ?? .myGoals).screen()
                    .navigationDestination(for: Route.self) { route in
                        route.screen().toolbar(route.hidesTabBar ? .hidden : .automatic, for: .tabBar)
                    }
            }
        }
        .navigationSplitViewStyle(.balanced)
        .background(qh.colors.bgGrouped.ignoresSafeArea())
        .onAppear { if router.settingsDetail == nil { router.settingsDetail = .myGoals } }
    }
}
