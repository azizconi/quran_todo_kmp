import ComposeApp
import SwiftUI
import TipKit

/// The one-time tip of the screen ("This is your screen..."), a TipKit tip (phase 4, decision 16). It shows from the third day of use until
/// it is closed. The Kotlin view model owns the rule (`TodayUi_.tipVisible`); the tip only follows it through one `@Parameter` and has no
/// rules of its own. Closing the tip (the cross of the `TipView`) calls `dismissTip()`.
struct TodayThirdDayTip: Tip {
    /// `TodayUi_.tipVisible`, written by the screen.
    @Parameter static var visible: Bool = false

    let text: String

    var title: Text { Text(text) }
    var image: Image? { Image(systemName: "lightbulb") }

    var rules: [Rule] {
        #Rule(Self.$visible) { $0 == true }
    }

    var actions: [Action] { [] }
}

/// The row of the tip in the list: a `TipView` while Kotlin says the tip is due. Its status stream tells when the tip was closed (or was
/// already closed in an earlier launch), and the Kotlin preference follows.
struct TodayTipRow: View {
    let visible: Bool
    let onClosed: () -> Void
    @Environment(Copy.self) private var copy
    @Environment(\.qh) private var qh

    var body: some View {
        let current = TodayThirdDayTip(text: copy.today.tipText)
        Group {
            if visible {
                TipView(current)
                    .tipBackground(qh.colors.surface)
                    .tint(qh.colors.gold)
                    .task { await watch(current) }
            }
        }
        .onChange(of: visible, initial: true) { _, now in TodayThirdDayTip.visible = now }
        .onDisappear { TodayThirdDayTip.visible = false }
    }

    private func watch(_ tip: TodayThirdDayTip) async {
        for await status in tip.statusUpdates {
            if case .invalidated = status {
                await MainActor.run { onClosed() }
                return
            }
        }
    }
}
