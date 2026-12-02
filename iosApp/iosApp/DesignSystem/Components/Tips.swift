import SwiftUI
import TipKit

/// TipKit setup (UX26). Call `QhTips.configure()` once at app start.
enum QhTips {
    private static let resetKey = "qh_tips_reset_requested"

    /// Starts TipKit. When `requestReset()` was called before the last quit, the tips datastore is reset first, so every tip shows again.
    static func configure() {
        let defaults = UserDefaults.standard
        if defaults.bool(forKey: resetKey) {
            defaults.removeObject(forKey: resetKey)
            try? Tips.resetDatastore()
        }
        try? Tips.configure([.displayFrequency(.immediate)])
    }

    /// The next launch resets the tips datastore before `configure()` (Settings: "show tips again").
    static func requestReset() { UserDefaults.standard.set(true, forKey: resetKey) }
}

/// A plain text tip made from Copy strings by the packages: `TipView(QhTextTip(id: "plan.swipe", title: ..., message: ..., icon: "hand.draw"))`
/// or `.popoverTip(...)`. Each `id` is shown until it is dismissed (or invalidated).
struct QhTextTip: Tip {
    let id: String
    let titleText: String
    var messageText: String?
    var icon: String?

    init(id: String, title: String, message: String? = nil, icon: String? = nil) {
        self.id = id
        self.titleText = title
        self.messageText = message
        self.icon = icon
    }

    var title: Text { Text(titleText) }
    var message: Text? { messageText.map { Text($0) } }
    var image: Image? { icon.map { Image(systemName: $0) } }
}
