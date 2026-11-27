import ComposeApp
import Foundation
import Observation
import UIKit

/// "Follow my reading" (UX26-F): the person reads aloud from a place of a surah and the highlight goes with the voice, word by word,
/// to the end of the surah. It wraps `SessionFollower(start:, endSurah:)` on the shared `MicLoop`. It is free and unlimited. Nothing is
/// recorded to disk and nothing is sent anywhere; what it compares are words, not tajweed.
///
/// State machine:
///
///     idle --start--> preparing --(permission, model)--> listening --(last word reached)--> surahDone
///                         |                                  |  ^
///                         |                       call/Siri/route  | resume (by itself when the system says so, or the button)
///                         |                                  v  |
///                         |                              interrupted
///                         +--> micDenied (a button opens Settings) / failed (try again)
///
/// `stop()` goes back to `idle` from every state. The mic loop resumes by itself after a call or Siri has ended and after the
/// headphones came or went; with a failure to resume it shows `failed`.
@MainActor
@Observable
final class ReadAlong {
    enum State: Equatable {
        case idle
        /// The microphone is asked for, and the model downloads (`VoiceEngineHost.downloadProgress`) or loads.
        case preparing
        case listening
        case interrupted
        case micDenied
        case failed
        case surahDone
    }

    private(set) var state: State = .idle
    /// The surah being read.
    private(set) var surah = 1
    /// The ayah being read now (in the surah) and the word in it the voice has got to (0-based).
    private(set) var ayah = 1
    private(set) var wordInAyah = 0
    /// Ayahs fully read since the start.
    private(set) var ayahsDone = 0
    /// Six seconds went by without a new word: the panel suggests reading louder.
    private(set) var quiet = false

    /// The sheet about privacy, the model and what this does is open (the first time only).
    var introPending = false
    @ObservationIgnored private var pendingStart: (surah: Int, ayah: Int)?
    @ObservationIgnored private var follower: SessionFollower?
    @ObservationIgnored private let mic = MicLoop(label: "read.along")
    @ObservationIgnored private var generation = 0
    @ObservationIgnored private var lastWords = 0
    @ObservationIgnored private var lastProgress = Date()

    var isActive: Bool {
        switch state {
        case .idle, .surahDone: return false
        default: return true
        }
    }

    /// 0...1 loudness of the last chunk (the pulse of the panel).
    var level: Float { state == .listening ? mic.level : 0 }

    init() {
        mic.resumesByItself = true
        mic.onStateChange = { [weak self] next in
            guard let self else { return }
            switch next {
            case .interrupted: if self.state == .listening { self.state = .interrupted; self.setScreenAwake(false) }
            case .running: if self.state == .interrupted { self.state = .listening; self.lastProgress = Date(); self.setScreenAwake(true) }
            case .failed: if self.state == .listening || self.state == .interrupted { self.state = .failed; self.setScreenAwake(false) }
            case .idle: break
            }
        }
    }

    /// The entry of every button and link: the intro sheet comes first, once; then the reading starts.
    func request(surah: Int, ayah: Int) {
        guard state != .preparing else { return }
        guard VoiceIntro.seen else { pendingStart = (surah, ayah); introPending = true; return }
        Task { await start(surah: surah, ayah: ayah) }
    }

    func introContinued() {
        VoiceIntro.markSeen()
        introPending = false
        if let pending = pendingStart {
            pendingStart = nil
            Task { await start(surah: pending.surah, ayah: pending.ayah) }
        }
    }

    func introDismissed() {
        introPending = false
        pendingStart = nil
    }

    /// Starts reading along from [ayah] of [surah]. Asks for the microphone at the first use (never at launch).
    func start(surah: Int, ayah: Int) async {
        guard state != .preparing else { return }
        generation += 1
        let mine = generation
        mic.stop()
        follower = nil
        // Listening stops the audio of the player: the two never run together.
        IosUi.shared.playback.stop()
        self.surah = surah
        self.ayah = ayah
        wordInAyah = 0
        ayahsDone = 0
        quiet = false
        lastWords = 0
        state = .preparing
        guard await MicLoop.requestPermission() else { if mine == generation { state = .micDenied }; return }
        do {
            let engine = try await VoiceEngineHost.shared.load()
            guard mine == generation else { return }
            let follower = SessionFollower(
                hearing: engine.hearing, scripts: engine.scripts, startSurah: Int32(surah), startAyah: Int32(ayah),
                windowWords: SessionFollower.companion.WindowWords, rollWords: SessionFollower.companion.RollWords,
                endSurah: KotlinInt(int: Int32(surah)))
            self.follower = follower
            lastProgress = Date()
            try mic.start(
                push: { samples in
                    samples.withUnsafeBufferPointer { buffer in
                        guard let base = buffer.baseAddress, !buffer.isEmpty else { return }
                        IosRecitationNative.shared.push(session: follower, pointer: UnsafeMutablePointer(mutating: base), count: Int32(buffer.count))
                    }
                },
                tick: { follower.tick() },
                handle: { [weak self] session in self?.ticked(session) })
            state = .listening
            setScreenAwake(true)
        } catch {
            NSLog("READALONG failed: \(error)")
            if mine == generation { state = .failed }
        }
    }

    /// Stops listening and puts everything away.
    func stop() {
        generation += 1
        mic.stop()
        follower = nil
        setScreenAwake(false)
        quiet = false
        state = .idle
    }

    /// The button of the interrupted panel.
    func resume() { mic.resume() }

    private func ticked(_ session: SessionState) {
        guard state == .listening else { return }
        ayah = Int(session.ayah)
        wordInAyah = Int(session.wordInAyah)
        ayahsDone = Int(session.ayahsDone)
        let words = Int(session.words)
        if words > lastWords { lastWords = words; lastProgress = Date() }
        let stalled = Date().timeIntervalSince(lastProgress) >= 6
        if stalled != quiet { quiet = stalled }
        if session.finished {
            mic.stop()
            follower = nil
            setScreenAwake(false)
            quiet = false
            state = .surahDone
            QhHaptics.shared.perform(.success)
        }
    }

    private func setScreenAwake(_ on: Bool) { IdleLock.set(on, owner: self) }
}
