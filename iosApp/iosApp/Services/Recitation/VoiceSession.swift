import ComposeApp
import Foundation
import Observation

/// Loads the recitation engine once for the whole app (the model is 23 MB: it is on the phone after the first start, see
/// `RecitationModel`) and keeps it. The screens that listen (the lesson, "Taraweeh with me") ask it for a `VoiceSession`.
@MainActor
@Observable
final class VoiceEngineHost {
    static let shared = VoiceEngineHost()

    /// 0...1 while the model downloads, nil otherwise.
    private(set) var downloadProgress: Double?
    private(set) var engine: RecitationEngine?
    @ObservationIgnored private var loading: Task<RecitationEngine, Error>?

    var modelIsOnPhone: Bool { engine != nil || RecitationModel.available() != nil }

    /// The engine, loaded now if it is not yet (downloads the model first when it is not on the phone).
    func load() async throws -> RecitationEngine {
        if let engine { return engine }
        if let loading { return try await loading.value }
        let task = Task { [weak self] () throws -> RecitationEngine in
            if RecitationModel.available() == nil {
                await MainActor.run { self?.downloadProgress = 0 }
                _ = try await RecitationModel.download { value in Task { @MainActor in self?.downloadProgress = value < 0 ? nil : value } }
            }
            guard let path = RecitationModel.available()?.path else { throw RecitationModel.Failure.noModel }
            let loaded = try await Task.detached { try RecitationEngine(modelPath: path) }.value
            await MainActor.run { self?.engine = loaded; self?.downloadProgress = nil }
            return loaded
        }
        loading = task
        defer { loading = nil }
        do { return try await task.value } catch { downloadProgress = nil; throw error }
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
    /// 0...1 loudness of the last chunk: the "I hear you" pulse of the panel.
    private(set) var level: Float = 0

    @ObservationIgnored private var follower: LiveFollower?
    @ObservationIgnored private let capture = RecitationAudioCapture()
    @ObservationIgnored private let queue = DispatchQueue(label: "voice.session", qos: .userInitiated)
    @ObservationIgnored private var loop: Task<Void, Never>?
    @ObservationIgnored private var generation = 0
    @ObservationIgnored private var endTicks = 0
    /// Stops by itself about two seconds after the last word of the passage was reached (the lesson checks one ayah and ends there).
    @ObservationIgnored var stopsWhenDone = false

    var isBusy: Bool { phase == .preparing || phase == .listening || phase == .finishing }

    /// Starts listening for [words]. Asks for the microphone when it was never asked; ends in `.permissionDenied` when refused.
    func start(words wanted: @escaping (RecitationEngine) -> [String]) async {
        guard !isBusy else { return }
        generation += 1
        let mine = generation
        reset()
        endTicks = 0
        phase = .preparing
        guard await RecitationAudioCapture.requestPermission() else { phase = .permissionDenied; return }
        do {
            let engine = try await VoiceEngineHost.shared.load()
            guard mine == generation else { return }
            let words = wanted(engine)
            guard !words.isEmpty else { phase = .failed; return }
            self.words = words
            let follower = LiveFollower(hearing: engine.hearing, words: words)
            self.follower = follower
            capture.onSamples = { [weak self, queue] samples in
                var peak: Float = 0
                for value in samples where abs(value) > peak { peak = abs(value) }
                queue.async { RecitationEngine.push(samples, into: follower) }
                Task { @MainActor in self?.level = min(1, peak * 3) }
            }
            capture.onEvent = { [weak self] _ in Task { @MainActor in self?.interrupt() } }
            try capture.start()
            phase = .listening
            startLoop(follower)
        } catch {
            NSLog("RECITATION session failed: \(error)")
            phase = .failed
        }
    }

    /// Stops the microphone and judges the whole passage; `result` and `marks` are the final ones when the phase is `.finished`.
    func stop() async {
        guard phase == .listening || phase == .interrupted, let follower else { return }
        capture.stop()
        loop?.cancel()
        phase = .finishing
        let mine = generation
        let final = await withCheckedContinuation { (continuation: CheckedContinuation<FinalState, Never>) in
            queue.async { continuation.resume(returning: follower.finish()) }
        }
        guard mine == generation else { return }
        result = final
        marks = final.marks
        shown = words.count
        phase = .finished
        level = 0
    }

    /// Drops the listening without a verdict.
    func cancel() {
        generation += 1
        capture.stop()
        loop?.cancel()
        reset()
        phase = .idle
    }

    private func reset() {
        follower = nil
        shown = 0
        marks = []
        words = []
        result = nil
        level = 0
    }

    private func interrupt() {
        guard phase == .listening else { return }
        capture.stop()
        loop?.cancel()
        phase = .interrupted
        level = 0
    }

    private func startLoop(_ follower: LiveFollower) {
        loop = Task { [weak self, queue] in
            while !Task.isCancelled {
                let started = ContinuousClock.now
                let state = await withCheckedContinuation { (continuation: CheckedContinuation<LiveState, Never>) in
                    queue.async { continuation.resume(returning: follower.tick()) }
                }
                guard let self, !Task.isCancelled else { return }
                if self.phase == .listening {
                    self.shown = Int(state.shown)
                    self.marks = state.marks
                    if self.stopsWhenDone, !self.words.isEmpty, self.shown >= self.words.count {
                        self.endTicks += 1
                        if self.endTicks >= 2 { Task { await self.stop() }; return }
                    } else {
                        self.endTicks = 0
                    }
                }
                let spent = ContinuousClock.now - started
                try? await Task.sleep(for: max(.milliseconds(100), .seconds(1) - spent))
            }
        }
    }
}
