import ComposeApp
import Foundation
import Observation

/// «По памяти» on the pages: the ayahs of the page are hidden, the person reads them aloud from memory, and each ayah opens when its
/// last word is heard; the words the check found wrong are red, and the panel names them. One listening (`VoiceSession`) covers the
/// ayahs from the chosen one to the end of the page; at the end the whole passage is judged once more and the page result is shown.
/// The gate is that of every voice check: Hifz+, or one free check a day. Nothing is recorded and nothing is sent anywhere.
///
///     idle --request--> (intro / limit sheet) --> preparing --> listening --(last word)--> checking --> pageDone
///                                                    |  ^ interrupted / micDenied / failed       |
///     stop() from every state goes back to idle      +--------------------------------------------+-- again / next page
@MainActor
@Observable
final class MemoryRecital {
    enum State: Equatable { case idle, preparing, listening, interrupted, micDenied, failed, checking, pageDone }

    /// One ayah of the passage: its words in the passage are `start ..< start + count` (0 when it has no phonetic script: it opens at once).
    struct Item: Equatable {
        let ref: AyahRef
        let start: Int
        let count: Int
        /// The Arabic words of the ayah, one to one with its phonetic words (empty when the two do not line up: the words are then not named).
        let texts: [String]
    }

    /// A word found wrong: its index in the ayah (0-based) and whether it was left out or said differently.
    struct Mistake: Equatable {
        let word: Int
        let missed: Bool
    }

    /// What the sheets in front of the start are.
    enum Prompt: Equatable { case intro, limit }

    let session = VoiceSession()
    private(set) var active = false
    private(set) var page = 0
    private(set) var items: [Item] = []
    var prompt: Prompt?
    @ObservationIgnored private var pending: (page: Int, from: AyahRef?, texts: [AyahRef: [String]])?
    @ObservationIgnored private var counted = false

    private var plus: Bool { HifzPlusStore.shared.isPlus }
    private var allowance: VoiceAllowance { IosUi.shared.voiceAllowance }

    var state: State {
        guard active else { return .idle }
        switch session.phase {
        case .idle, .preparing: return .preparing
        case .listening: return .listening
        case .interrupted: return .interrupted
        case .permissionDenied: return .micDenied
        case .failed: return .failed
        case .finishing: return .checking
        case .finished: return .pageDone
        }
    }

    /// The mode is shown: the panel is up and the page is hidden.
    var isOn: Bool { active }
    var level: Float { session.level }

    /// The free check of the day may be spent, or Hifz+ is on (the menu offers the mode only where Hifz+ exists at all).
    var isOffered: Bool { HifzPlusStore.shared.isAvailable }

    // MARK: Start and stop

    /// The entry of the menu: from `from` (or the first ayah of `page`) to the end of the page. `texts` are the Arabic words of the
    /// page's ayahs (`MushafViewModel.wordTexts`), used to name the wrong words.
    func request(page: Int, from: AyahRef?, texts: [AyahRef: [String]]) {
        #if DEBUG
        // DEBUG screenshots: `-qhDemoState memory` shows a frozen picture instead of listening.
        if DemoState.isOn(.memory) { debugFreeze(page: page, texts: texts); return }
        #endif
        if !plus, !allowance.canUse(today: VoiceDay.today) { prompt = .limit; return }
        guard VoiceIntro.seen else { pending = (page, from, texts); prompt = .intro; return }
        begin(page: page, from: from, texts: texts)
    }

    func introContinued() {
        VoiceIntro.markSeen()
        prompt = nil
        if let p = pending { pending = nil; begin(page: p.page, from: p.from, texts: p.texts) }
    }

    func promptDismissed() {
        prompt = nil
        pending = nil
    }

    private func begin(page: Int, from: AyahRef?, texts: [AyahRef: [String]]) {
        session.cancel()
        IosUi.shared.playback.stop()
        self.page = page
        let refs = Self.ayahs(of: page, from: from)
        items = refs.map { Item(ref: $0, start: 0, count: 0, texts: []) }
        active = true
        counted = false
        session.stopsWhenDone = true
        IdleLock.set(true, owner: self)
        Task {
            await session.start { [weak self] engine in
                var words: [String] = []
                var built: [Item] = []
                for ref in refs {
                    let script = engine.scripts.ayah(surah: Int32(ref.surah), ayah: Int32(ref.ayah)) ?? []
                    let arabic = texts[ref] ?? []
                    built.append(Item(ref: ref, start: words.count, count: script.count, texts: arabic.count == script.count ? arabic : []))
                    words += script
                }
                self?.items = built
                return words
            }
        }
    }

    #if DEBUG
    /// DEBUG screenshots: about 60 % of the page's words are open (whole ayahs, in order), one word of an open ayah is wrong, the next ayah
    /// is half read; the listening panel is up and nothing listens.
    private func debugFreeze(page: Int, texts: [AyahRef: [String]]) {
        session.cancel()
        self.page = page
        var built: [Item] = []
        var total = 0
        for ref in Self.ayahs(of: page, from: nil) {
            let arabic = texts[ref] ?? []
            built.append(Item(ref: ref, start: total, count: arabic.count, texts: arabic))
            total += arabic.count
        }
        items = built
        // Open ayahs while they stay within 60 % of the words; the ayah after them is being read (its first half is said).
        var shown = 0
        var next = 0
        for (i, item) in built.enumerated() where Double(shown + item.count) <= Double(total) * 0.6 { shown += item.count; next = i + 1 }
        if built.indices.contains(next) { shown += built[next].count / 2 }
        var marks = [LiveMark](repeating: .correct, count: shown)
        // The wrong word: in the last open ayah with at least three words (a word said differently).
        if let wrong = built.prefix(next).last(where: { $0.count >= 3 }) { marks[wrong.start + wrong.count / 2] = .replaced }
        session.debugFreeze(words: Array(repeating: "x", count: total), shown: shown, marks: marks)
        active = true
        counted = true
    }
    #endif

    /// The same page again, from where it started.
    func again() {
        guard let first = items.first?.ref else { return }
        let texts = Dictionary(items.map { ($0.ref, $0.texts) }, uniquingKeysWith: { a, _ in a })
        request(page: page, from: first, texts: texts)
    }

    /// Ends the mode (the page opens again).
    func stop() {
        session.cancel()
        active = false
        items = []
        IdleLock.set(false, owner: self)
    }

    func resume() {
        // The mic loop resumes by itself after a call; a failed resume starts the page again.
        if session.phase == .failed { again() }
    }

    /// The free check of the day is spent when the microphone is really on (a refused microphone does not cost it).
    func phaseChanged(_ phase: VoiceSession.Phase) {
        if phase == .listening, !counted {
            counted = true
            if !plus { allowance.use(today: VoiceDay.today) }
        }
        if phase == .finished { IdleLock.set(false, owner: self); QhHaptics.shared.perform(mistakeCount == 0 ? .success : .reject) }
    }

    /// An ayah opened: a light tick, or the reject haptic when it has a mistake.
    func revealedChanged() {
        guard session.phase == .listening, let done = lastRevealed else { return }
        QhHaptics.shared.perform(mistakes(done).isEmpty ? .tick : .reject)
    }

    // MARK: What the page and the panel show

    private var finished: Bool { session.phase == .finished }

    func isRevealed(_ item: Item) -> Bool { finished || session.shown >= item.start + item.count }

    /// The ayah being read now (hidden, with the strip under it).
    var current: Item? {
        guard state == .listening || state == .interrupted || state == .preparing else { return nil }
        return items.first { !isRevealed($0) }
    }

    /// How much of the current ayah was read (0...1): the strip under it.
    var currentProgress: Double {
        guard let item = current, item.count > 0 else { return 0 }
        return Double(min(max(session.shown - item.start, 0), item.count)) / Double(item.count)
    }

    /// The last ayah that opened (its result is the line of the panel).
    var lastRevealed: AyahRef? { items.last { isRevealed($0) && $0.count > 0 }?.ref }

    func mistakes(_ ref: AyahRef) -> [Mistake] {
        guard let item = items.first(where: { $0.ref == ref }) else { return [] }
        // An opened ayah: all its words; the ayah being read: the words already said (they are open on the page).
        let said = isRevealed(item) ? item.count : min(max(session.shown - item.start, 0), item.count)
        let marks = session.marks
        var out: [Mistake] = []
        for i in 0 ..< said where item.start + i < marks.count {
            let mark = marks[item.start + i]
            if mark == .missed { out.append(Mistake(word: i, missed: true)) } else if mark == .replaced { out.append(Mistake(word: i, missed: false)) }
        }
        return out
    }

    var mistakeCount: Int { items.reduce(0) { $0 + mistakes($1.ref).count } }

    /// The looks of `page`: opened ayahs as they are, the current one hidden, the rest waiting (hidden and paler).
    func looks(page: Int) -> [AyahRef: AyahLook]? {
        // Without the microphone (or after a failure) nothing is being read: the page stays readable behind the panel.
        guard active, page == self.page, state != .micDenied, state != .failed else { return nil }
        var out: [AyahRef: AyahLook] = [:]
        let now = current?.ref
        for item in items {
            if isRevealed(item) { out[item.ref] = .normal } else { out[item.ref] = item.ref == now ? .hidden : .waiting }
        }
        // Until the words are known every ayah of the passage waits.
        if items.allSatisfy({ $0.count == 0 }) && !finished { for item in items { out[item.ref] = item.ref == items.first?.ref ? .hidden : .waiting } }
        return out
    }

    /// The wrong words of `page` by ayah, as 0-based word indices, with the number of words the check knows for that ayah.
    func flagged(page: Int) -> [AyahRef: (words: Set<Int>, count: Int)] {
        guard active, page == self.page else { return [:] }
        var out: [AyahRef: (words: Set<Int>, count: Int)] = [:]
        for item in items {
            let wrong = mistakes(item.ref)
            if !wrong.isEmpty { out[item.ref] = (Set(wrong.map(\.word)), item.count) }
        }
        return out
    }

    /// The ayahs that start on `page`, from `from` on (the whole page when `from` is not on it).
    static func ayahs(of page: Int, from: AyahRef?) -> [AyahRef] {
        let first = MushafPages.shared.firstAyahOf(page: Int32(page))
        let next: AyahRef? = page < 604 ? AyahRef(MushafPages.shared.firstAyahOf(page: Int32(page + 1))) : nil
        var refs: [AyahRef] = []
        var surah = Int(first.surah), ayah = Int(first.ayah)
        while surah <= 114, refs.count < 400 {
            let ref = AyahRef(surah, ayah)
            if ref == next { break }
            refs.append(ref)
            if ayah < Int(QuranMeta.shared.ayahCount(surah: Int32(surah))) { ayah += 1 } else { surah += 1; ayah = 1 }
        }
        if let from, let index = refs.firstIndex(of: from) { return Array(refs[index...]) }
        return refs
    }
}
