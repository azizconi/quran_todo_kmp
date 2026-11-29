import UIKit

/// "Share" of an ayah notification: the system share sheet over whatever the app shows, with the text, the place and the source of the
/// translation (`AyahNotifContent.shareText`). Presented from the top view controller, so no screen of the app has to know about it.
enum AyahShareSheet {
    @MainActor
    static func present(text: String) {
        guard let top = topController() else { return }
        let sheet = UIActivityViewController(activityItems: [text], applicationActivities: nil)
        sheet.popoverPresentationController?.sourceView = top.view
        sheet.popoverPresentationController?.sourceRect = CGRect(x: top.view.bounds.midX, y: top.view.bounds.midY, width: 0, height: 0)
        top.present(sheet, animated: true)
    }

    /// Presents the sheet when the app is in front and the navigation after a tap has settled: the app is active, the link of the tap was taken
    /// by the shell (`linkConsumed`; a cold start lays out its first screen first) and no view controller is in a transition, for three
    /// checks in a row. Gives up waiting after five seconds and presents anyway, so a share is never lost.
    @MainActor
    static func presentWhenSettled(text: String, linkConsumed: @MainActor () -> Bool) async {
        var calm = 0
        for _ in 0..<50 {
            try? await Task.sleep(for: .milliseconds(100))
            if isSettled(linkConsumed: linkConsumed()) {
                calm += 1
                if calm >= 3 { break }
            } else {
                calm = 0
            }
        }
        present(text: text)
    }

    @MainActor
    private static func isSettled(linkConsumed: Bool) -> Bool {
        guard linkConsumed, UIApplication.shared.applicationState == .active, let top = topController() else { return false }
        return !inTransition(top) && !inTransition(top.view.window?.rootViewController)
    }

    @MainActor
    private static func inTransition(_ controller: UIViewController?) -> Bool {
        guard let controller else { return false }
        if controller.transitionCoordinator != nil || controller.isBeingPresented || controller.isBeingDismissed
            || controller.isMovingToParent || controller.isMovingFromParent { return true }
        return controller.children.contains(where: { inTransition($0) }) || inTransition(controller.presentedViewController)
    }

    @MainActor
    private static func topController() -> UIViewController? {
        let scene = UIApplication.shared.connectedScenes
            .compactMap { $0 as? UIWindowScene }
            .first { $0.activationState == .foregroundActive } ?? UIApplication.shared.connectedScenes.compactMap { $0 as? UIWindowScene }.first
        var top = scene?.windows.first(where: \.isKeyWindow)?.rootViewController ?? scene?.windows.first?.rootViewController
        while let presented = top?.presentedViewController { top = presented }
        return top
    }
}
