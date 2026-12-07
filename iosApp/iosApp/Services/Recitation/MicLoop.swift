import AVFoundation
import Foundation
import Observation

/// The one microphone loop of every voice feature (the lesson's "Recite aloud", "Follow my reading" in the reader, "Taraweeh with me"):
/// it owns the capture (`RecitationAudioCapture`), the serial queue the engine runs on, the tick loop that feeds a follower about every
/// second and a half (slower on a hot phone), the input level for the "I hear you" pulse and the permission. Nothing is recorded to disk and nothing is sent anywhere: the
/// samples go from the capture to the follower and are dropped.
///
/// What the owner brings is the follower: `push` receives the 16 kHz mono chunks (on `queue`), `tick` runs the engine (on `queue`) and
/// its result is handed to `handle` on the main actor.
///
/// State machine: `idle` -> `running` -> (`interrupted` <-> `running`) -> `idle`; `failed` when the capture cannot start. An interruption
/// (a call, Siri) or a route change (AirPods in or out) stops the capture and leaves `interrupted`; the owner may call `resume()`, or
/// set `resumesByItself`: then the loop resumes when the interruption ends (the system says it may) and after a route change.
@MainActor
@Observable
final class MicLoop {
    enum State: Equatable { case idle, running, interrupted, failed }
    enum Permission { case undetermined, granted, denied }

    private(set) var state: State = .idle
    /// 0...1 loudness of the last chunk.
    private(set) var level: Float = 0

    /// The loop resumes by itself after an interruption that is over and after a route change (the reader's "Follow my reading");
    /// off, `interrupted` waits for `resume()` or for the owner to finish.
    @ObservationIgnored var resumesByItself = false
    /// Called after every change of `state`.
    @ObservationIgnored var onStateChange: ((State) -> Void)?
    /// The serial queue the engine runs on (pushes and ticks never overlap).
    @ObservationIgnored let queue: DispatchQueue

    @ObservationIgnored private let capture = RecitationAudioCapture()
    @ObservationIgnored private var loop: Task<Void, Never>?
    @ObservationIgnored private var step: (@MainActor () async -> Void)?
    @ObservationIgnored private var wantsRunning = false
    @ObservationIgnored private var observers: [NSObjectProtocol] = []
    /// True while the loop is paused because the phone is too hot (`ProcessInfo.thermalState == .critical`): the state is `interrupted`
    /// and the loop goes on by itself when the phone has cooled down. The line to show is `VoiceThermalCopy.paused`.
    private(set) var pausedByHeat = false
    @ObservationIgnored private var generation = 0

    init(label: String) { queue = DispatchQueue(label: label, qos: .userInitiated) }

    // MARK: Permission

    static var permission: Permission {
        switch AVAudioApplication.shared.recordPermission {
        case .granted: return .granted
        case .denied: return .denied
        default: return .undetermined
        }
    }

    /// Asks for the microphone when it was never asked (the system sheet shows only the first time); true when it is granted.
    static func requestPermission() async -> Bool {
        switch permission {
        case .granted: return true
        case .denied: return false
        case .undetermined: return await RecitationAudioCapture.requestPermission()
        }
    }

    // MARK: Running

    /// Starts the capture and the loop. Throws when the capture cannot start (the state is then `failed`).
    func start<T>(push: @escaping ([Float]) -> Void, tick: @escaping () -> T, handle: @escaping @MainActor (T) -> Void) throws {
        stop()
        generation += 1
        let mine = generation
        let queue = queue
        capture.onSamples = { [weak self] samples in
            var peak: Float = 0
            for value in samples where abs(value) > peak { peak = abs(value) }
            queue.async { push(samples) }
            Task { @MainActor in self?.level = min(1, peak * 3) }
        }
        capture.onEvent = { [weak self] event in Task { @MainActor in self?.captured(event) } }
        pausedByHeat = false
        step = { [weak self] in
            let value = await withCheckedContinuation { (continuation: CheckedContinuation<T, Never>) in
                queue.async { continuation.resume(returning: tick()) }
            }
            guard let self, self.generation == mine, self.state == .running, !Task.isCancelled else { return }
            handle(value)
        }
        wantsRunning = true
        do {
            try capture.start()
        } catch {
            wantsRunning = false
            step = nil
            set(.failed)
            throw error
        }
        observe()
        set(.running)
        runLoop()
    }

    /// Stops the capture and the loop for good.
    func stop() {
        wantsRunning = false
        generation += 1
        capture.stop()
        loop?.cancel()
        loop = nil
        step = nil
        removeObserver()
        level = 0
        if state != .idle { set(.idle) }
    }

    /// Runs `work` on the engine queue, after everything pushed before it (the final judgement of a passage).
    func onQueue<R>(_ work: @escaping () -> R) async -> R {
        await withCheckedContinuation { (continuation: CheckedContinuation<R, Never>) in
            queue.async { continuation.resume(returning: work()) }
        }
    }

    /// Starts the capture again after an interruption (the same follower goes on).
    func resume() {
        guard state == .interrupted, wantsRunning else { return }
        do {
            try capture.start()
            set(.running)
            runLoop()
        } catch {
            NSLog("MICLOOP resume failed: \(error)")
            set(.failed)
        }
    }

    // MARK: Inside

    private func set(_ next: State) {
        state = next
        onStateChange?(next)
    }

    private func captured(_ event: RecitationAudioCapture.Event) {
        guard state == .running else { return }
        capture.stop()
        loop?.cancel()
        loop = nil
        level = 0
        if case .failed(let why) = event {
            // The samples cannot be converted: that is a failure of the capture, not an interruption to wait out.
            NSLog("MICLOOP capture failed: \(why)")
            wantsRunning = false
            set(.failed)
            return
        }
        set(.interrupted)
        if case .routeChanged = event, resumesByItself {
            // The headphones came or went: the engine reads the new route when it starts again.
            let mine = generation
            Task { [weak self] in
                try? await Task.sleep(for: .milliseconds(500))
                guard let self, self.generation == mine else { return }
                self.resume()
            }
        }
    }

    private func observe() {
        removeObserver()
        let center = NotificationCenter.default
        observers = [
            center.addObserver(forName: AVAudioSession.interruptionNotification, object: nil, queue: .main) { [weak self] note in
                let raw = note.userInfo?[AVAudioSessionInterruptionTypeKey] as? UInt
                let options = note.userInfo?[AVAudioSessionInterruptionOptionKey] as? UInt
                guard raw == AVAudioSession.InterruptionType.ended.rawValue,
                      let options, AVAudioSession.InterruptionOptions(rawValue: options).contains(.shouldResume) else { return }
                Task { @MainActor in
                    guard let self, self.resumesByItself else { return }
                    self.resume()
                }
            },
            center.addObserver(forName: ProcessInfo.thermalStateDidChangeNotification, object: nil, queue: .main) { [weak self] _ in
                Task { @MainActor in self?.thermalChanged() }
            },
            // The model failed twice in a row (`OnnxHearing`): nothing more can be heard.
            center.addObserver(forName: .recitationHearingFailed, object: nil, queue: .main) { [weak self] _ in
                Task { @MainActor in self?.hearingFailed() }
            },
        ]
    }

    private func removeObserver() {
        observers.forEach(NotificationCenter.default.removeObserver)
        observers = []
    }

    private func hearingFailed() {
        guard wantsRunning, state == .running || state == .interrupted else { return }
        capture.stop()
        loop?.cancel()
        loop = nil
        level = 0
        wantsRunning = false
        set(.failed)
    }

    /// A hot phone: the loop slows down at `serious` (see `tickInterval`), pauses at `critical` and goes on when it is cool again.
    private func thermalChanged() {
        let thermal = ProcessInfo.processInfo.thermalState
        if thermal == .critical, state == .running {
            capture.stop()
            loop?.cancel()
            loop = nil
            level = 0
            pausedByHeat = true
            set(.interrupted)
        } else if pausedByHeat, thermal == .nominal || thermal == .fair, state == .interrupted {
            pausedByHeat = false
            resume()
        }
    }

    /// The pause of a cool phone. The voice check (`VoiceSession`) sets 250 ms: a word opens at the first run after it is said, so the run
    /// period is most of the delay between the voice and the page.
    var normalInterval: Duration = .milliseconds(500)

    /// The pause between two runs: `normalInterval`, three times that (1.5 s) when the phone is hot. The shared follower skips a run that has
    /// less than 0.2 s of new audio, and a run that took long is never followed at once by another (at least `minimumGap`).
    private var tickInterval: Duration {
        switch ProcessInfo.processInfo.thermalState {
        case .serious, .critical: return .milliseconds(1500)
        default: return normalInterval
        }
    }

    private let minimumGap: Duration = .milliseconds(150)

    private func runLoop() {
        loop?.cancel()
        loop = Task { [weak self] in
            while !Task.isCancelled {
                let started = ContinuousClock.now
                guard let self, let step = self.step else { return }
                await step()
                if Task.isCancelled { return }
                let spent = ContinuousClock.now - started
                // Back-off: a run that took longer than the interval is followed by a rest of half its time (at most a second).
                let interval = self.tickInterval
                let rest: Duration = spent > interval ? min(.seconds(1), spent / 2) : max(self.minimumGap, interval - spent)
                NSLog("MICLOOP tick took \(Int(spent / .milliseconds(1))) ms, rest \(Int(rest / .milliseconds(1))) ms")
                try? await Task.sleep(for: rest)
            }
        }
    }
}
