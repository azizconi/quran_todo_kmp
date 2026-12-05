import ComposeApp
import Foundation
import Observation
import UIKit

/// "Follow my reading" (UX26-F): the person reads aloud from a place and the highlight goes with the voice, word by word, to the end
/// of the chosen scope (`VoiceScope`: the page, the surah, the juz, or until the person stops; the voice may go on over the surahs). It
/// wraps `SessionFollower(start:, endSurah:, endAyah:)` on the shared `MicLoop`. It is free and unlimited. Nothing is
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
    /// Six seconds went by without a new word (or without any speech while it looks for the place): the panel suggests reading louder.
    private(set) var quiet = false
    /// The place could not be heard in time: it follows from the ayah it was started from (the panel says so for a while).
    private(set) var fellBack = false
    /// How far the session goes (the page, the surah, the juz, until stop).
    private(set) var scope: VoiceScope = .surah
    /// The words the sound of the voice is compared with, for the highlight of a word on the page: how many words the ayah has in the
    /// phonetic script (the page may draw another number of them).
    private(set) var ayahWords = 0
    /// The microphone is on and the app is still working out where the person is reading («Ищу, где вы читаете…»); `surah` and `ayah`
    /// are the place it was started from until this goes false.
    private(set) var locating = false

    /// The sheet about privacy, the model and what this does is open (the first time only).
    var introPending = false
    @ObservationIgnored private var pendingStart: (surah: Int, ayah: Int, exact: Bool, scope: VoiceScope)?
    /// An ayah the person chose by hand («Читать голосом отсюда»): the next `request` for exactly this place starts there, without looking.
    /// Set by the ayah sheet before the reader opens; used once.
    private(set) static var exactStart: (surah: Int, ayah: Int)?
    /// The ayah sheet chose this ayah by hand: the next `request` for it starts exactly there.
    static func chooseExact(surah: Int, ayah: Int) { exactStart = (surah, ayah) }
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
        VoiceExclusive.register(self)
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
    /// [locate]: nil = the old rule (listen first unless the ayah was chosen by hand); false = start exactly at the ayah (the mushaf);
    /// true = work out where the person reads.
    func request(surah: Int, ayah: Int, locate: Bool? = nil, scope: VoiceScope = .surah) {
        #if DEBUG
        // DEBUG screenshots: `-qhDemoState follow` shows a frozen picture (the voice is on a word in the middle of the ayah).
        if DemoState.isOn(.follow) {
            self.surah = surah; self.ayah = ayah; wordInAyah = 4; ayahsDone = 0; quiet = false; locating = false
            state = .listening
            return
        }
        #endif
        guard state != .preparing else { return }
        var exact = locate.map { !$0 } ?? false
        if let chosen = Self.exactStart, chosen.surah == surah, chosen.ayah == ayah { exact = true }
        Self.exactStart = nil
        guard VoiceIntro.seen else { pendingStart = (surah, ayah, exact, scope); introPending = true; return }
        Task { await start(surah: surah, ayah: ayah, locate: !exact, scope: scope) }
    }

    func introContinued() {
        VoiceIntro.markSeen()
        introPending = false
        if let pending = pendingStart {
            pendingStart = nil
            Task { await start(surah: pending.surah, ayah: pending.ayah, locate: !pending.exact, scope: pending.scope) }
        }
    }

    func introDismissed() {
        introPending = false
        pendingStart = nil
    }

    /// Starts reading along. With [locate] (the default) the app first listens and works out where in the surah the person is reading
    /// (the current page first, then the whole surah); [ayah] is where it starts from when it cannot tell. Without it, it starts at [ayah].
    /// Asks for the microphone at the first use (never at launch).
    func start(surah: Int, ayah: Int, locate: Bool = true, scope: VoiceScope = .surah) async {
        guard state != .preparing else { return }
        VoiceExclusive.claim(self)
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
        fellBack = false
        locating = false
        lastWords = 0
        ayahWords = 0
        self.scope = scope
        state = .preparing
        guard await MicLoop.requestPermission() else { if mine == generation { state = .micDenied }; return }
        do {
            let engine = try await VoiceEngineHost.shared.load()
            guard mine == generation else { return }
            let end = Self.end(surah: surah, ayah: ayah, scope: scope)
            let follower = SessionFollower(
                hearing: engine.hearing, scripts: engine.scripts, startSurah: Int32(surah), startAyah: Int32(ayah),
                windowWords: SessionFollower.companion.WindowWords, rollWords: SessionFollower.companion.RollWords,
                endSurah: end.map { KotlinInt(int: Int32($0.surah)) }, startWord: 0, locate: locate ? Self.plan(surah: surah, ayah: ayah) : nil,
                endAyah: end?.ayah.map { KotlinInt(int: Int32($0)) })
            self.follower = follower
            locating = locate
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
        fellBack = false
        locating = false
        state = .idle
    }

    /// The button of the interrupted panel.
    func resume() { mic.resume() }

    /// The line under the title of the panel: read louder (nothing heard for a while), or that the place was not heard (for the first
    /// seconds of the following).
    func hint(_ rv: ReaderVoiceCopy) -> String? {
        if quiet { return rv.louder }
        if fellBack, Date().timeIntervalSince(lastProgress) < 12 || ayahsDone == 0 { return rv.locateFallback }
        return nil
    }

    private func ticked(_ session: SessionState) {
        guard state == .listening else { return }
        if locating != session.locating { locating = session.locating }
        if session.fellBack, !fellBack { fellBack = true }
        if surah != Int(session.surah) { surah = Int(session.surah) }
        ayahWords = Int(session.ayahWords)
        ayah = Int(session.ayah)
        wordInAyah = Int(session.wordInAyah)
        ayahsDone = Int(session.ayahsDone)
        let words = Int(session.words)
        if words > lastWords { lastWords = words; lastProgress = Date() }
        // While it looks for the place and the voice is heard, there is nothing to be quiet about; without any speech the clock runs on.
        if session.locating, session.speechSeen { lastProgress = Date() }
        let stalled = Date().timeIntervalSince(lastProgress) >= 6
        if stalled != quiet { quiet = stalled }
        if session.finished {
            mic.stop()
            follower = nil
            setScreenAwake(false)
            quiet = false
            locating = false
            state = .surahDone
            QhHaptics.shared.perform(.success)
        }
    }

    /// The last ayah of the scope: (surah, ayah), ayah nil = to the end of the surah; nil = no end (until the person stops).
    private static func end(surah: Int, ayah: Int, scope: VoiceScope) -> (surah: Int, ayah: Int?)? {
        switch scope {
        case .untilStop: return nil
        case .surah: return (surah, nil)
        case .page, .juz:
            let from = AyahRef(surah, ayah)
            guard let last = MemoryPass.companion.ayahsFrom(from: from.kotlin, end: scope == .page ? .page : .juz).last else { return (surah, nil) }
            return (Int(last.surah), Int(last.ayah))
        }
    }

    /// Where to look for what is read: the page of [ayah] first (it may end in the next surah), then the surah of [ayah].
    private static func plan(surah: Int, ayah: Int) -> LocatePlan {
        let count = Int32(QuranMeta.shared.ayahCount(surah: Int32(surah)))
        let whole = AyahSpan(fromSurah: Int32(surah), fromAyah: 1, toSurah: Int32(surah), toAyah: count)
        let pages = MushafPages.shared
        let page = pages.pageOf(surah: Int32(surah), ayah: Int32(ayah))
        let first = pages.firstAyahOf(page: page)
        var toSurah = Int32(114), toAyah = Int32(QuranMeta.shared.ayahCount(surah: 114))
        if page < 604 {
            let next = pages.firstAyahOf(page: page + 1)
            if next.ayah > 1 { toSurah = next.surah; toAyah = next.ayah - 1 } else {
                toSurah = next.surah - 1; toAyah = Int32(QuranMeta.shared.ayahCount(surah: next.surah - 1))
            }
        }
        let onPage = AyahSpan(fromSurah: first.surah, fromAyah: first.ayah, toSurah: toSurah, toAyah: toAyah)
        let samePlace = first.surah == Int32(surah) && first.ayah == 1 && toSurah == Int32(surah) && toAyah == count
        let tiers = samePlace ? [whole] : [onPage, whole]
        return LocatePlan(tiers: tiers, priors: [LocatePrior(span: onPage, bonus: 0.03)], timeoutSeconds: 10, minSigns: 0)
    }

    private func setScreenAwake(_ on: Bool) { IdleLock.set(on, owner: self) }
}
