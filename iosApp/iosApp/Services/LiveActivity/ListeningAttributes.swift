import ActivityKit
import AppIntents
import Foundation

/// The Live Activity of listening (phase 5): the surah and the ayah that sound, play/pause and «Открыть». It lives only while the player
/// has something to say: it starts with the sound, follows the ayah locally (no push), and ends when the player is closed.
///
/// This file belongs to the app **and** the widget extension (both targets compile it): ActivityKit matches the two sides by this type.
struct ListeningAttributes: ActivityAttributes {
    struct ContentState: Codable, Hashable {
        /// The surah in the language of the app.
        var surahName: String
        var surah: Int
        /// The number of the ayah inside the surah.
        var ayah: Int
        /// Sounding (or about to): false is the paused look.
        var isPlaying: Bool
    }

    // The words are written by the app (a widget has no copy of its own): fixed for the life of one activity.
    var ayahWord: String
    var playLabel: String
    var pauseLabel: String
    var openLabel: String
}

extension Notification.Name {
    /// Posted by `ToggleListeningIntent`; the app listens and toggles the one player.
    static let qhToggleListening = Notification.Name("tj.app.quran-todo.toggleListening")
}

/// Play/pause of the Live Activity. A `LiveActivityIntent` always runs in the process of the app (the audio background mode keeps it alive
/// while the sound is on), so the intent only tells the app, which owns the player.
struct ToggleListeningIntent: LiveActivityIntent {
    static let title: LocalizedStringResource = "Play or pause"
    static let isDiscoverable = false

    func perform() async throws -> some IntentResult {
        NotificationCenter.default.post(name: .qhToggleListening, object: nil)
        return .result()
    }
}
