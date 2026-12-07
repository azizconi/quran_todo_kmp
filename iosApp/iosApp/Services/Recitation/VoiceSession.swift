import ComposeApp
import Foundation
import Observation

/// Loads the recitation engine once for the whole app (the model is 23 MB: it is on the phone after the first start, see
/// `RecitationModel`) and keeps it. The screens that listen (the lesson, "Taraweeh with me") ask it for a `VoiceSession`.
@MainActor
@Observable
final class VoiceEngineHost {
    static let shared = VoiceEngineHost()

    /// 0...1 while the model downloads, nil otherwise. A pass-through of the background download (`ModelDownloader`), so a relaunched
    /// app shows the real share of the transfer that kept going.
    var downloadProgress: Double? { ModelDownloader.shared.progress }
    private(set) var engine: RecitationEngine?
    @ObservationIgnored private var loading: Task<RecitationEngine, Error>?

    var modelIsOnPhone: Bool { engine != nil || RecitationModel.available() != nil }

    /// The engine, loaded now if it is not yet (downloads the model first when it is not on the phone). A model file that cannot be
    /// loaded is deleted, so the next try downloads a good one.
    func load() async throws -> RecitationEngine {
        if let engine { return engine }
        if let loading { return try await loading.value }
        let task = Task { [weak self] () throws -> RecitationEngine in
            let file = try await ModelDownloader.shared.ensure()
            do {
                let loaded = try await Task.detached { try RecitationEngine(modelPath: file.path) }.value
                await MainActor.run { self?.engine = loaded }
                return loaded
            } catch {
                NSLog("RECITATION model could not be loaded, deleting it: \(error)")
                if Bundle.main.url(forResource: "tajweed-v2-int8", withExtension: "onnx") == nil { RecitationModel.removeDownloaded() }
                throw error
            }
        }
        loading = task
        defer { loading = nil }
        return try await task.value
    }
}

/// One listening of the microphone against a passage (the engine of the lesson's "Recite aloud" and of "Taraweeh with me"): follows
/// the words live (`LiveFollower`), and when it stops judges the whole passage. Nothing is recorded to disk and nothing is sent anywhere.
@MainActor
@Observable
final class VoiceSession {
    enum Phase: Equatable {
        /// Nothing runs.
        case idle
        /// The model is being downloaded (progress 0...1) or loaded.
        case preparing
        case listening
        /// The microphone is off and the whole passage is being judged.
        case finishing
        case finished
        case permissionDenied
        /// The microphone was taken (a call, headphones changed).
        case interrupted
        case failed
    }

    private(set) var phase: Phase = .idle
    /// Words the reciter has reached, never going down.
    private(set) var shown = 0
    /// What to show about each word reached.
    private(set) var marks: [LiveMark] = []
    /// The words of the passage (phonetic script), one to one with the words of the text.
    private(set) var words: [String] = []
    private(set) var result: FinalState?
    @ObservationIgnored private var follower: LiveFollower?
    @ObservationIgnored private let mic = MicLoop(label: "voice.session")
    @ObservationIgnored private var generation = 0
    @ObservationIgnored private var endTicks = 0
    /// Stops by itself about two seconds after the last word of the passage was reached (the lesson checks one ayah and ends there).
    @ObservationIgnored var stopsWhenDone = false

    var isBusy: Bool { phase == .preparing || phase == .listening || phase == .finishing }

    init() {
        // After a call, Siri or a change of headphones the same follower goes on by itself (the button of the panel is the way back).
        mic.resumesByItself = true
        mic.normalInterval = .milliseconds(250)
        mic.onStateChange = { [weak self] state in self?.micChanged(state) }
    }

    /// Starts the capture again after an interruption (the button of the panel).
    func resume() { mic.resume() }

    /// Starts listening for [words]. Asks for the microphone when it was never asked; ends in `.permissionDenied` when refused.
    func start(words wanted: @escaping (RecitationEngine) -> [String]) async {
        guard !isBusy else { return }
        generation += 1
        let mine = generation
        reset()
        endTicks = 0
        phase = .preparing
        guard await MicLoop.requestPermission() else { phase = .permissionDenied; return }
        do {
            let engine = try await VoiceEngineHost.shared.load()
            guard mine == generation else { return }
            let words = wanted(engine)
            guard !words.isEmpty else { phase = .failed; return }
            self.words = words
            let follower = LiveFollower(hearing: engine.hearing, words: words)
            self.follower = follower
            try mic.start(
                push: { RecitationEngine.push($0, into: follower) },
                tick: { follower.tick() },
                handle: { [weak self] state in self?.ticked(state) })
            phase = .listening
        } catch {
            NSLog("RECITATION session failed: \(error)")
            phase = .failed
        }
    }

    /// Stops the microphone and judges the whole passage; `result` and `marks` are the final ones when the phase is `.finished`.
    func stop() async {
        guard phase == .listening || phase == .interrupted, let follower else { return }
        mic.stop()
        phase = .finishing
        let mine = generation
        let final = await mic.onQueue { follower.finish() }
        guard mine == generation else { return }
        result = final
        marks = final.marks
        shown = words.count
        phase = .finished
    }

    #if DEBUG
    /// DEBUG screenshots: a frozen "listening" picture (no microphone, nothing ticks).
    func debugFreeze(words: [String], shown: Int, marks: [LiveMark]) {
        generation += 1
        self.words = words
        self.shown = shown
        self.marks = marks
        phase = .listening
    }
    #endif

    /// Drops the listening without a verdict.
    func cancel() {
        generation += 1
        mic.stop()
        reset()
        phase = .idle
    }

    /// 0...1 loudness of the last chunk: the "I hear you" pulse of the panel.
    var level: Float { phase == .listening ? mic.level : 0 }

    private func reset() {
        follower = nil
        shown = 0
        marks = []
        words = []
        result = nil
    }

    private func micChanged(_ state: MicLoop.State) {
        switch state {
        case .interrupted: if phase == .listening { phase = .interrupted }
        case .running: if phase == .interrupted { phase = .listening }
        case .failed: if phase == .listening || phase == .interrupted { phase = .failed }
        case .idle: break
        }
    }

    private func ticked(_ state: LiveState) {
        guard phase == .listening else { return }
        #if DEBUG
        // DEBUG lag measurement: the feed time (seconds of audio heard) at which the shown count changed, with the cost of the tick.
        if Int(state.shown) != shown || Int(state.shown) >= words.count {
            NSLog("QHLAG shown=%d/%d audio=%.2f tickMs=%d melMs=%d modelMs=%d followMs=%d", Int(state.shown), words.count, state.audioSeconds, Int(state.tickMillis), Int(state.melMillis), Int(state.modelMillis), Int(state.followMillis))
        }
        #endif
        shown = Int(state.shown)
        marks = state.marks
        if stopsWhenDone, !words.isEmpty, shown >= words.count {
            endTicks += 1
            if endTicks >= 2 { Task { await stop() } }
        } else {
            endTicks = 0
        }
    }
}
