import ComposeApp
import Foundation
import Observation
import UIKit

/// One night of taraweeh: the ayahs the imam read (marked by hand, free, or found by the engine, Hifz+ beta) and the mushaf pages they
/// cover. `day` is the local calendar day (epoch day); one night per day, a second save replaces the first.
struct TarawihNight: Codable, Identifiable, Equatable {
    var day: Int
    var fromSurah: Int
    var fromAyah: Int
    var toSurah: Int
    var toAyah: Int
    var firstPage: Int
    var lastPage: Int
    /// "manual" or "voice".
    var source: String

    var id: Int { day }
    var pages: Int { max(1, lastPage - firstPage + 1) }
    var range: String {
        fromSurah == toSurah ? (fromAyah == toAyah ? "\(fromSurah):\(fromAyah)" : "\(fromSurah):\(fromAyah)–\(toAyah)")
                             : "\(fromSurah):\(fromAyah)–\(toSurah):\(toAyah)"
    }
}

/// The nights of taraweeh, kept on the phone (UserDefaults, JSON): no database change. What is marked here feeds the khatm only when
/// the person adds it (`KhatmViewModel.markUpTo`).
@MainActor
@Observable
final class TarawihLog {
    static let shared = TarawihLog()
    private static let key = "qh.tarawih.nights.v1"

    private(set) var nights: [TarawihNight] = []

    private init() {
        if let data = UserDefaults.standard.data(forKey: Self.key),
           let saved = try? JSONDecoder().decode([TarawihNight].self, from: data) {
            nights = saved.sorted { $0.day > $1.day }
        }
    }

    var latest: TarawihNight? { nights.first }

    @discardableResult
    func save(day: Int, from: (surah: Int, ayah: Int), to: (surah: Int, ayah: Int), source: String) -> TarawihNight {
        let first = Self.page(from)
        let last = max(first, Self.page(to))
        let night = TarawihNight(day: day, fromSurah: from.surah, fromAyah: from.ayah, toSurah: to.surah, toAyah: to.ayah,
                                 firstPage: first, lastPage: last, source: source)
        nights.removeAll { $0.day == day }
        nights.append(night)
        nights.sort { $0.day > $1.day }
        persist()
        return night
    }

    func delete(day: Int) {
        nights.removeAll { $0.day == day }
        persist()
    }

    /// The ayah after the one the last night ended with: where the next night most likely starts.
    var continuation: (surah: Int, ayah: Int)? {
        guard let last = nights.first else { return nil }
        let count = Int(QuranMeta.shared.ayahCount(surah: Int32(last.toSurah)))
        if last.toAyah < count { return (last.toSurah, last.toAyah + 1) }
        return last.toSurah < 114 ? (last.toSurah + 1, 1) : nil
    }

    static func page(_ place: (surah: Int, ayah: Int)) -> Int {
        Int(MushafPages.shared.pageOf(surah: Int32(place.surah), ayah: Int32(place.ayah)))
    }

    private func persist() {
        if let data = try? JSONEncoder().encode(nights) { UserDefaults.standard.set(data, forKey: Self.key) }
    }
}

/// "Listen to the imam" (Hifz+, beta): the microphone follows the recitation over the mushaf from a chosen ayah on, `SessionFollower`.
/// Nothing is recorded to disk and nothing leaves the phone. The screen stays on while it listens.
@MainActor
@Observable
final class TarawihListener {
    enum Phase: Equatable { case idle, preparing, listening, interrupted, denied, failed }

    private(set) var phase: Phase = .idle
    /// The ayah being read now.
    private(set) var current: (surah: Int, ayah: Int)?
    private(set) var ayahsDone = 0
    /// The last ayah fully reached.
    private(set) var lastDone: (surah: Int, ayah: Int)?
    private(set) var start: (surah: Int, ayah: Int)?
    /// The ayah the next listening starts from (set by the screen before it opens the listening view).
    private(set) var pending: (surah: Int, ayah: Int)?
    /// The app listens to find out *what* the imam reads (anywhere in the Quran; the place chosen is only the first guess); `start` and
    /// `current` are the chosen place until this goes false.
    private(set) var locating = false

    @ObservationIgnored private var follower: SessionFollower?
    @ObservationIgnored private let mic = MicLoop(label: "tarawih.listener")
    @ObservationIgnored private var generation = 0
    @ObservationIgnored private var startFound = false

    var isBusy: Bool { phase == .preparing || phase == .listening }
    /// 0...1 loudness of the last chunk.
    var level: Float { phase == .listening ? mic.level : 0 }

    init() {
        mic.onStateChange = { [weak self] state in
            guard let self else { return }
            switch state {
            case .interrupted: if self.phase == .listening { self.interrupt() }
            case .failed: if self.phase == .listening { self.phase = .failed }
            default: break
            }
        }
    }

    func prepare(surah: Int, ayah: Int) { pending = (surah, ayah) }

    func begin(surah: Int, ayah: Int) async {
        guard !isBusy else { return }
        generation += 1
        let mine = generation
        phase = .preparing
        start = (surah, ayah)
        current = (surah, ayah)
        ayahsDone = 0
        lastDone = nil
        locating = false
        startFound = false
        guard await MicLoop.requestPermission() else { phase = .denied; return }
        do {
            let engine = try await VoiceEngineHost.shared.load()
            guard mine == generation else { return }
            let follower = SessionFollower(hearing: engine.hearing, scripts: engine.scripts, startSurah: Int32(surah), startAyah: Int32(ayah),
                                           windowWords: SessionFollower.companion.WindowWords, rollWords: SessionFollower.companion.RollWords,
                                           endSurah: nil, startWord: 0, locate: Self.plan(from: (surah, ayah)))
            self.follower = follower
            locating = true
            try mic.start(
                push: { samples in
                    samples.withUnsafeBufferPointer { buffer in
                        guard let base = buffer.baseAddress, !buffer.isEmpty else { return }
                        IosRecitationNative.shared.push(session: follower, pointer: UnsafeMutablePointer(mutating: base), count: Int32(buffer.count))
                    }
                },
                tick: { follower.tick() },
                handle: { [weak self] state in self?.ticked(state) })
            UIApplication.shared.isIdleTimerDisabled = true
            phase = .listening
        } catch {
            NSLog("TARAWIH listener failed: \(error)")
            phase = .failed
        }
    }

    /// Stops listening. Returns the ayahs fully reached, from the start, or nil when not even one was.
    @discardableResult
    func end() -> (from: (surah: Int, ayah: Int), to: (surah: Int, ayah: Int))? {
        generation += 1
        mic.stop()
        UIApplication.shared.isIdleTimerDisabled = false
        follower = nil
        locating = false
        let found: (from: (surah: Int, ayah: Int), to: (surah: Int, ayah: Int))? = {
            // The ayah being read when the person stops was begun (an imam stops inside an ayah as often as at its end); the check
            // screen lets the person pull it back.
            guard let start, let lastDone else { return nil }
            if let current, (current.surah, current.ayah) > (lastDone.surah, lastDone.ayah) { return (start, current) }
            return (start, lastDone)
        }()
        phase = .idle
        return found
    }

    private func interrupt() {
        guard phase == .listening else { return }
        UIApplication.shared.isIdleTimerDisabled = false
        phase = .interrupted
    }

    /// Where to look for what the imam reads: the juz of the place chosen first (it is tonight's juz, or where the last night ended),
    /// then the whole Quran; both prefer the place chosen and the one the last night ended at.
    private static func plan(from place: (surah: Int, ayah: Int)) -> LocatePlan {
        func span(of juz: Int32) -> AyahSpan {
            let r = JuzIndex.shared.range(juz: juz)
            return AyahSpan(fromSurah: r.startSurah, fromAyah: r.startAyah, toSurah: r.endSurah, toAyah: r.endAyah)
        }
        let juz = JuzIndex.shared.juzOf(surah: Int32(place.surah), ayah: Int32(place.ayah))
        let tonight = span(of: juz)
        var priors = [LocatePrior(span: tonight, bonus: 0.04)]
        if let next = TarawihLog.shared.continuation {
            let nextJuz = JuzIndex.shared.juzOf(surah: Int32(next.surah), ayah: Int32(next.ayah))
            if nextJuz != juz { priors.append(LocatePrior(span: span(of: nextJuz), bonus: 0.04)) }
        }
        let whole = AyahSpan(fromSurah: 1, fromAyah: 1, toSurah: 114, toAyah: 286)
        return LocatePlan(tiers: [tonight, whole], priors: priors, timeoutSeconds: 25, minSigns: 0)
    }

    private func ticked(_ state: SessionState) {
        if locating != state.locating { locating = state.locating }
        if state.located, !startFound {
            // The first place heard is where the night starts (the screen's range is made from it).
            startFound = true
            start = (Int(state.surah), Int(state.ayah))
        }
        current = (Int(state.surah), Int(state.ayah))
        ayahsDone = Int(state.ayahsDone)
        if let s = state.lastDoneSurah, let a = state.lastDoneAyah { lastDone = (s.intValue, a.intValue) }
    }
}
