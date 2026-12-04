import ComposeApp
import SwiftUI

/// The root of the Settings tab. Phones and portrait windows keep the list that pushes its pages. A landscape wide window shows the list
/// (360 pt) with the open page beside it; the row of that page is tinted. The page is kept in `router.settingsDetail`, so a rotation or a
/// Split View resize does not lose it (portrait ignores it and pushes, as before).
struct SettingsTabRoot: View {
    let home: HomeModel
    @Environment(\.qhLayout) private var layout

    var body: some View {
        if layout == .landscape { SettingsSplitView() } else { SettingsScreen().miniPlayerInset(home) }
    }
}

private struct SettingsSplitView: View {
    @Environment(Router.self) private var router
    @Environment(\.qh) private var qh

    var body: some View {
        HStack(spacing: 0) {
            NavigationStack { SettingsScreen() }
                .frame(width: 360)
            Rectangle().fill(qh.colors.hairline).frame(width: 1).ignoresSafeArea()
            NavigationStack {
                (router.settingsDetail ?? .myGoals).screen()
            }
            .frame(maxWidth: .infinity)
        }
        .background(qh.colors.bg.ignoresSafeArea())
        .toolbar(.hidden, for: .navigationBar)
        .onAppear { if router.settingsDetail == nil { router.settingsDetail = .myGoals } }
    }
}
