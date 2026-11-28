import SwiftUI

/// «Мои цели и экран» as a pushed route: the screen of the Today package, wired to the shell through `TodayActions`.
struct MyGoalsRouteScreen: View {
    @Environment(Router.self) private var router

    var body: some View {
        MyGoalsScreen(actions: router.todayActions())
    }
}
