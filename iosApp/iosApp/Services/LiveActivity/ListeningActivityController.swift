import ActivityKit
import ComposeApp
import SwiftUI

/// Starts, updates and ends the Live Activity of listening (phase 5) from the state of the one player. Only while the player is open:
/// - the sound starts: the activity starts (`live_activity` action `start`);
/// - the ayah changes, play or pause: a local update (no push);
/// - pause keeps it with the paused look and ends it after 15 minutes without a sound;
/// - the player is closed (stop, the queue ended): it ends at once (`end`).
/// A tap on the button of the activity reaches `togglePlayer` through `ToggleListeningIntent` (`pause` / `play`).
@MainActor
final class ListeningActivityController {
    static let shared = ListeningActivityController()

    /// How long a paused activity stays on the lock screen.
    private static let pausedLife: Duration = .seconds(15 * 60)

    private var activity: Activity<ListeningAttributes>?
    private var pausedEnd: Task<Void, Never>?
    private var adoptedOld = false

    /// The player says what it plays now (nil: nothing). Called on every change of the player.
    func sync(_ mini: MiniPlayerUi?, copy: Copy) {
        endLeftovers()
        guard let mini else {
            end(logged: true)
            return
        }
        let state = ListeningAttributes.ContentState(
            surahName: mini.name, surah: Int(mini.surah), ayah: Int(mini.ayah), isPlaying: mini.isPlaying || mini.isPreparing)
        if state.isPlaying {
            pausedEnd?.cancel()
            pausedEnd = nil
        } else if pausedEnd == nil {
            pausedEnd = Task { [weak self] in
                try? await Task.sleep(for: Self.pausedLife)
                guard !Task.isCancelled else { return }
                self?.end(logged: true)
            }
        }
        if let activity {
            guard activity.content.state != state else { return }
            let content = ActivityContent(state: state, staleDate: nil)
            Task { await activity.update(content) }
            if !state.isPlaying { log("pause") }
        } else {
            start(state, copy: copy)
        }
    }

    private func start(_ state: ListeningAttributes.ContentState, copy: Copy) {
        guard ActivityAuthorizationInfo().areActivitiesEnabled else { return }
        let attributes = ListeningAttributes(
            ayahWord: ReadingWidgetCopy.of(copy.language).ayahWord,
            playLabel: copy.home.play, pauseLabel: copy.home.pause, openLabel: copy.home.open)
        do {
            activity = try Activity.request(attributes: attributes, content: ActivityContent(state: state, staleDate: nil), pushType: nil)
            log("start")
        } catch {
            // Too many activities, or asked while the app is in the background: no activity, the player works as before.
            activity = nil
        }
    }

    private func end(logged: Bool) {
        pausedEnd?.cancel()
        pausedEnd = nil
        guard let activity else { return }
        self.activity = nil
        Task { await activity.end(nil, dismissalPolicy: .immediate) }
        if logged { log("end") }
    }

    /// An activity of an earlier run (the app was killed while it sounded) has no player behind it any more: ended on the first sync.
    private func endLeftovers() {
        guard !adoptedOld else { return }
        adoptedOld = true
        for old in Activity<ListeningAttributes>.activities where old.id != activity?.id {
            Task { await old.end(nil, dismissalPolicy: .immediate) }
        }
    }

    private func log(_ action: String) {
        AppTelemetry.shared.logEvent(name: "live_activity", params: ["action": action])
    }
}

/// Sits invisibly in the root: feeds the controller from the shared `PlayerViewModel` and answers the button of the activity.
struct ListeningActivityHost: View {
    private var model: PlayerStateModel { .shared }
    @Environment(Copy.self) private var copy

    var body: some View {
        Color.clear
            .frame(width: 0, height: 0)
            .accessibilityHidden(true)
            .onAppear { ListeningActivityController.shared.sync(model.mini.value, copy: copy) }
            .onChange(of: model.mini.value) { _, mini in ListeningActivityController.shared.sync(mini, copy: copy) }
            .onReceive(NotificationCenter.default.publisher(for: .qhToggleListening)) { _ in model.vm.toggle() }
    }
}
