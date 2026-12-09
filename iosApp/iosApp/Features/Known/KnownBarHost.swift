import ComposeApp
import Observation
import SwiftUI

/// The shared `KnownController.bar` as an `@Observable`: the bar «Отмечено: N аятов · Отменить» of every bulk «Знаю наизусть» (the ayah sheet, the
/// surah sheet, the juz sheet). One for the app; the data is written at once, «Отменить» restores the snapshot.
@MainActor
@Observable
final class KnownBarModel {
    static let shared = KnownBarModel()

    private(set) var ayahs: Int?
    @ObservationIgnored private var task: Task<Void, Never>?

    private init() {
        let controller = IosUi.shared.known
        syncScreenReader()
        task = Task { [weak self] in
            for await state in controller.bar {
                guard let self else { return }
                if let pending = state as? UndoStatePending<KnownBar>, let bar = pending.item as? KnownBar {
                    self.ayahs = Int(bar.ayahs)
                } else {
                    self.ayahs = nil
                }
            }
        }
    }

    /// With VoiceOver the bar stays until the next action (UX26 §1) instead of 10 seconds.
    func syncScreenReader() { IosUi.shared.known.setScreenReaderOn(on: UIAccessibility.isVoiceOverRunning) }

    func undo() { IosUi.shared.known.undo() }
}

/// What every «Знаю наизусть» button does besides the write: the `.success` haptic (it respects the «Вибрация» setting through `QhHaptics.enabled`).
enum KnownMark {
    static func success() { QhHaptics.shared.perform(.success) }
}

extension View {
    /// Puts the bar of «Отмечено · Отменить» over the bottom of the screen, above the tab bar. Add it once, at the root.
    func qhKnownBar() -> some View { modifier(KnownBarModifier()) }
}

private struct KnownBarModifier: ViewModifier {
    @Environment(Copy.self) private var copy
    @State private var model = KnownBarModel.shared

    func body(content: Content) -> some View {
        content
            .overlay(alignment: .bottom) {
                if let ayahs = model.ayahs {
                    let message = copy.known.marked(ayahs: Int32(ayahs))
                    UndoBar(message: message, actionTitle: copy.known.undo) {
                        Track.tap("known_undo")
                        withQhAnimation(QhMotion.snappy) { model.undo() }
                    }
                    // Over the tab bar (the root has no inset of its own).
                    .padding(.bottom, 56)
                    .transition(.move(edge: .bottom).combined(with: .opacity))
                    .onAppear { AccessibilityNotification.Announcement(message).post() }
                }
            }
            .qhAnimation(QhMotion.snappy, value: model.ayahs)
            .onReceive(NotificationCenter.default.publisher(for: UIAccessibility.voiceOverStatusDidChangeNotification)) { _ in
                model.syncScreenReader()
            }
    }
}
