import ComposeApp
import Foundation

/// The happy moments of the store's rate card: the shared `ReviewRules` decide whether the card may come; the wait lets the moment play first.
@MainActor
enum ReviewHook {
    static func moment(_ moment: ReviewMoment, after seconds: Double = 2.5) {
        Task {
            try? await Task.sleep(for: .seconds(seconds))
            try? await IosUi.shared.reviewPrompt.onMoment(moment: moment)
        }
    }
}
