import ComposeApp
import Foundation
import Observation

/// «По памяти» on the pages: the ayahs of the passage are hidden on every page it covers, the person reads them aloud from memory, and
/// each ayah opens when its last word is heard; the words the check found wrong are red, and the panel names them. One listening
/// (`VoiceSession`) covers the ayahs from the chosen one to the chosen end (page, surah or juz, `MemoryEnd`), across the pages (the
/// pager turns by itself); at the end the whole passage is judged once more and its result is shown.
/// The gate is that of every voice check: Hifz+, or one free check a day. Nothing is recorded and nothing is sent anywhere.
///
///     idle --request--> (intro / limit sheet) --> preparing --> listening --(last word)--> checking --> done
///                                                    |  ^ interrupted / micDenied / failed       |
///     stop() from every state goes back to idle      +--------------------------------------------+-- again / continue
@MainActor
@Observable
final class MemoryRecital {
    enum State: Equatable { case idle, preparing, listening, interrupted, micDenied, failed, checking, done }

    /// One ayah of the passage: its words in the passage are `start ..< start + count` (0 when it has no phonetic script: it opens at once).
    struct Item: Equatable {
        let ref: AyahRef
        let start: Int
        let count: Int
        /// The Arabic words of the ayah, one to one with its phonetic words (empty when the two do not line up: the words are then not named).
        var texts: [String]
        /// The page the ayah starts on.
        let page: Int
    }

    /// A word found wrong: its index in the ayah (0-based) and whether it was left out or said differently.
    struct Mistake: Equatable {
        let word: Int
        let missed: Bool
    }

    /// What the sheets in front of the start are.
    enum Prompt: Equatable { case intro, limit }

    let session = VoiceSession()

    init() { VoiceExclusive.register(self) }
    private(set) var active = false
    /// The page the passage starts on.
    private(set) var page = 0
    private(set) var end: MemoryEnd = .page
    private(set) var items: [Item] = []
    var prompt: Prompt?
    /// Words of the passage opened by «Подсказка» (indices in the passage).
    private(set) var hinted: Set<Int> = []
    /// No new word was heard for `MemoryPass.HintAfterMillis`: the panel offers «Подсказка».
    private(set) var hintReady = false
    /// How the hidden words look; the Plus levels are kept in the prefs but used only with Hifz+.
    private(set) var savedVeil = MemoryPrefs(store: IosPlatformStubsKt.iosPrefs(fileName: MemoryPrefs.companion.PREFS_NAME)).veil
    /// The paywall asked for by a Plus level or by «Повторить трудные» (the host shows it).
    var paywall = false
    @ObservationIgnored private var hintTask: Task<Void, Never>?
    /// Set when the session covers only these ayahs (the hard ones of the last session).
    @ObservationIgnored private var only: [AyahRef]?
    /// The last ayah of the passage the person chose (kept through a «Повторить трудные» session, so «Дальше» goes on from there).
    @ObservationIgnored private var passageLast: AyahRef?
    @ObservationIgnored private var pending: Request?
    /// The Arabic words known so far (the start page at once, the other pages of the passage in the background).
    @ObservationIgnored private var texts: [AyahRef: [String]] = [:]
    @ObservationIgnored private var generation = 0
    /// The Arabic words of the ayahs that start on a page (set by the screen; used for the other pages of the passage).
    @ObservationIgnored var loader: @MainActor (Int) async -> [AyahRef: [String]] = { _ in [:] }

    /// What the menu asked for.
    struct Request {
        let page: Int
        let from: AyahRef?
        let end: MemoryEnd
        let texts: [AyahRef: [String]]
        /// Only these ayahs (in order) instead of `from` to `end`: «Повторить трудные».
        var only: [AyahRef]?
        /// The last ayah of an exact passage (the lesson's): `from` to `last` instead of `from` to `end`.
        var last: AyahRef?
    }
    /// Writes the result of a session to the progress (`MushafViewModel.saveMemory`); set by the screen.
    @ObservationIgnored var saver: ((MemoryPass, @escaping (CheckSaved?) -> Void) -> Void)?
    /// What the finished session was written as (nil: nothing written, nothing is said).
    private(set) var savedAs: CheckSaved?
    /// The session was written (or has nothing to write): it is never written twice.
    @ObservationIgnored private var written = true
    @ObservationIgnored private var counted = false

    private var plus: Bool { HifzPlusStore.shared.isPlus }

    var state: State {
        guard active else { return .idle }
        switch session.phase {
        case .idle, .preparing: return .preparing
        case .listening: return .listening
        case .interrupted: return .interrupted
        case .permissionDenied: return .micDenied
        case .failed: return .failed
        case .finishing: return .checking
        case .finished: return .done
        }
    }

    /// The mode is shown: the panel is up and the page is hidden.
    var isOn: Bool { active }
    var level: Float { session.level }

    /// The free check of the day may be spent, or Hifz+ is on (the menu offers the mode only where Hifz+ exists at all).
    var isOffered: Bool { HifzPlusStore.shared.isAvailable }

    // MARK: Start and stop

    /// The entry of the menu: from `from` (or the first ayah of `page`) to the chosen end. `texts` are the Arabic words of the start
    /// page's ayahs (`MushafViewModel.wordTexts`), used to name the wrong words; `loader` gives those of the other pages.
    /// The gate is checked once, here: a session spans pages, so the limit never shows in the middle of reading.
    func request(_ request: Request) {
        #if DEBUG
        // DEBUG screenshots: `-qhDemoState memory` shows a frozen picture instead of listening.
        if DemoState.isOn(.memory) { debugFreeze(page: request.page, texts: request.texts); return }
        #endif
        if !plus, !VoiceLimit.canUse { prompt = .limit; return }
        guard VoiceIntro.seen else { pending = request; prompt = .intro; return }
        begin(request)
    }

    func introContinued() {
        VoiceIntro.markSeen()
        prompt = nil
        if let p = pending { pending = nil; begin(p) }
    }

    func promptDismissed() {
        prompt = nil
        pending = nil
    }

    private func begin(_ request: Request) {
        VoiceExclusive.claim(self)
        endSession()
        session.cancel()
        IosUi.shared.playback.stop()
        generation += 1
        let mine = generation
        page = request.page
        end = request.end
        texts = request.texts
        only = request.only
        hinted = []
        stopHintClock()
        let start = request.from ?? AyahRef(MushafPages.shared.firstAyahOf(page: Int32(request.page)))
        let refs: [AyahRef]
        if let only = request.only { refs = only } else if let last = request.last {
            refs = MemoryPass.companion.ayahsBetween(from: start.kotlin, last: last.kotlin).map { AyahRef($0) }
        } else {
            refs = MemoryPass.companion.ayahsFrom(from: start.kotlin, end: request.end).map { AyahRef($0) }
        }
        if request.only == nil { passageLast = refs.last }
        written = false
        savedAs = nil
        items = refs.map { Item(ref: $0, start: 0, count: 0, texts: [], page: Self.page(of: $0)) }
        active = true
        counted = false
        session.stopsWhenDone = true
        IdleLock.set(true, owner: self)
        Task {
            await session.start { [weak self] engine in
                guard let self else { return [] }
                var words: [String] = []
                var built: [Item] = []
                for ref in refs {
                    let script = engine.scripts.ayah(surah: Int32(ref.surah), ayah: Int32(ref.ayah)) ?? []
                    let arabic = self.texts[ref] ?? []
                    built.append(Item(ref: ref, start: words.count, count: script.count, texts: arabic.count == script.count ? arabic : [], page: Self.page(of: ref)))
                    words += script
                }
                self.items = built
                return words
            }
        }
        // The Arabic words of the other pages come in the background; the start does not wait for them.
        let pages = Array(Set(refs.map { Self.page(of: $0) })).sorted().filter { $0 != request.page }
        Task {
            for p in pages {
                let more = await loader(p)
                guard mine == generation, active else { return }
                merge(more)
            }
        }
    }

    /// Adds Arabic words to the items (only where their count matches the phonetic words).
    private func merge(_ more: [AyahRef: [String]]) {
        for (k, v) in more where texts[k] == nil { texts[k] = v }
        items = items.map { item in
            guard item.texts.isEmpty, item.count > 0, let arabic = texts[item.ref], arabic.count == item.count else { return item }
            var copy = item
            copy.texts = arabic
            return copy
        }
    }

    static func page(of ref: AyahRef) -> Int { Int(MushafPages.shared.pageOf(surah: Int32(ref.surah), ayah: Int32(ref.ayah))) }

    #if DEBUG
    /// DEBUG screenshots: about 60 % of the page's words are open (whole ayahs, in order), one word of an open ayah is wrong, the next ayah
    /// is half read; the listening panel is up and nothing listens.
    private func debugFreeze(page: Int, texts: [AyahRef: [String]]) {
        session.cancel()
        self.page = page
        end = .page
        var built: [Item] = []
        var total = 0
        for ref in Self.ayahs(of: page, from: nil) {
            let arabic = texts[ref] ?? []
            built.append(Item(ref: ref, start: total, count: arabic.count, texts: arabic, page: Self.page(of: ref)))
            total += arabic.count
        }
        items = built
        // Open ayahs while they stay within 60 % of the words; the ayah after them is being read (its first half is said).
        var shown = 0
        var next = 0
        for (i, item) in built.enumerated() {
            guard Double(shown + item.count) <= Double(total) * 0.6 else { break }
            shown += item.count
            next = i + 1
        }
        if built.indices.contains(next) { shown += built[next].count / 2 }
        var marks = [LiveMark](repeating: .correct, count: shown)
        // The wrong word: in the last open ayah with at least three words (a word said differently).
        if let wrong = built.prefix(next).last(where: { $0.count >= 3 }) { marks[wrong.start + wrong.count / 2] = .replaced }
        // A hint in the first open ayah with at least three words (its first word).
        hinted = built.prefix(next).first(where: { $0.count >= 3 }).map { [$0.start] } ?? []
        session.debugFreeze(words: Array(repeating: "x", count: total), shown: shown, marks: marks)
        active = true
        counted = true
        written = true
    }
    #endif

    /// The same passage again, from where it started.
    func again() {
        guard let first = items.first?.ref else { return }
        request(Request(page: page, from: first, end: end, texts: texts, only: only))
    }

    // MARK: Veil

    /// The level in use: a Plus level only with Hifz+.
    var veil: MemoryVeil { savedVeil.isPlus && !plus ? .outline : savedVeil }

    /// A pick of the chooser: a Plus level without Hifz+ opens the paywall instead.
    func chooseVeil(_ value: MemoryVeil) {
        if value.isPlus, !plus { paywall = true; return }
        savedVeil = value
        MemoryPrefs(store: IosPlatformStubsKt.iosPrefs(fileName: MemoryPrefs.companion.PREFS_NAME)).veil = value
    }

    // MARK: Hint

    /// The word «Подсказка» opens now: the first word not yet heard, or the one after the last hint when that is further.
    var nextHint: Int? {
        guard current != nil, items.contains(where: { $0.count > 0 }) else { return nil }
        let next = max(session.shown, (hinted.max() ?? -1) + 1)
        return next < wordCount ? next : nil
    }

    private var wordCount: Int { items.last.map { $0.start + $0.count } ?? 0 }

    /// Opens the next word at once.
    func hint() {
        guard let next = nextHint else { return }
        hinted.insert(next)
        QhHaptics.shared.perform(.tick)
        heard()
    }

    /// A word was heard (or a hint taken): the offer goes, and comes back after `MemoryPass.HintAfterMillis` of quiet.
    func heard() {
        stopHintClock()
        guard state == .listening else { return }
        hintTask = Task { [weak self] in
            try? await Task.sleep(for: .milliseconds(Int(MemoryPass.companion.HintAfterMillis)))
            guard !Task.isCancelled, let self, self.state == .listening, self.nextHint != nil else { return }
            self.hintReady = true
        }
    }

    private func stopHintClock() {
        hintTask?.cancel()
        hintTask = nil
        hintReady = false
    }

    /// The hinted words of `item` (0-based in the ayah) that are not mistakes: they show as «подсказано».
    func hints(_ item: Item) -> Set<Int> {
        let wrong = Set(mistakes(item).map(\.word))
        return Set(hinted.filter { $0 >= item.start && $0 < item.start + item.count }.map { $0 - item.start }.filter { !wrong.contains($0) })
    }

    func hints(_ ref: AyahRef) -> Set<Int> { items.first { $0.ref == ref }.map { hints($0) } ?? [] }

    var hintCount: Int { items.reduce(0) { $0 + hints($1).count } }

    /// The ayahs to go over again: a mistake or a hint in them, in reading order.
    var hardAyahs: [AyahRef] { items.filter { !mistakes($0).isEmpty || !hints($0).isEmpty }.map(\.ref) }

    /// The words of the current ayah opened by hints (how many from its start: the last hinted one and all before it).
    var hintedOpen: Int {
        guard let item = current else { return 0 }
        return hinted.filter { $0 >= item.start && $0 < item.start + item.count }.max().map { $0 - item.start + 1 } ?? 0
    }

    /// The hinted words by ayah for the page (only where the word count matches the page, like `flagged`).
    func hinted(page: Int) -> [AyahRef: (words: Set<Int>, count: Int)] {
        guard let range = pages, range.contains(page) else { return [:] }
        var out: [AyahRef: (words: Set<Int>, count: Int)] = [:]
        for item in items(on: page) {
            let h = hints(item)
            if !h.isEmpty { out[item.ref] = (h, item.count) }
        }
        return out
    }

    /// «Повторить трудные» (Hifz+): a new session over only the hard ayahs; a free user is sent to the paywall.
    /// Returns the first page and the refs to start with, or nil when the paywall opened.
    func hardRequest() -> [AyahRef]? {
        let hard = hardAyahs
        guard !hard.isEmpty else { return nil }
        if !plus { paywall = true; return nil }
        return hard
    }

    /// The ayah after the passage (nil at the end of the Quran).
    var next: AyahRef? {
        guard let last = (only == nil ? items.last?.ref : passageLast) ?? items.last?.ref else { return nil }
        if last.ayah < Int(QuranMeta.shared.ayahCount(surah: Int32(last.surah))) { return AyahRef(last.surah, last.ayah + 1) }
        return last.surah < 114 ? AyahRef(last.surah + 1, 1) : nil
    }

    /// «Дальше»: a new session with the same end type from the ayah after the passage (the gate is checked again, before the start).
    func continueOn() {
        guard let from = next else { return }
        request(Request(page: Self.page(of: from), from: from, end: end, texts: [:]))
    }

    /// More than one surah in the passage: the labels read "S:A".
    var spansSurahs: Bool { Set(items.map(\.ref.surah)).count > 1 }

    /// «По памяти · аят N» for the ayah being read (the title of the panel and of the floating mic).
    func listeningTitle(_ rv: ReaderVoiceCopy) -> String {
        guard let ref = current?.ref else { return rv.memoryMode }
        guard spansSurahs else { return rv.memoryListening(ayah: Int32(ref.ayah)) }
        let marker: Int32 = 987_654_321
        return rv.memoryListening(ayah: marker).replacingOccurrences(of: String(marker), with: "\(ref.surah):\(ref.ayah)")
    }

    /// The shared pass of what was read so far: the ayahs that opened are judged (the rules of «parts» are shared with Android).
    private func sharedPass() -> MemoryPass {
        let built = items.map { MemoryItem(key: $0.ref.kotlin, start: Int32($0.start), count: Int32($0.count), texts: $0.texts, page: Int32($0.page)) }
        return MemoryPass(page: Int32(page), items: built, shown: Int32(session.shown), marks: session.marks, finished: session.phase == .finished,
                          following: false, hinted: Set(hinted.map { KotlinInt(int: Int32($0)) }))
    }

    /// Writes the session to the progress, once: when it is done, or when it is stopped with at least one ayah judged.
    private func endSession() {
        guard active, !written else { return }
        written = true
        let pass = sharedPass()
        guard !pass.parts().isEmpty, let saver else { return }
        saver(pass) { [weak self] saved in self?.savedAs = saved }
    }

    /// Ends the mode (the page opens again).
    func stop() {
        endSession()
        session.cancel()
        active = false
        items = []
        hinted = []
        only = nil
        stopHintClock()
        IdleLock.set(false, owner: self)
    }

    func resume() {
        // The mic loop resumes by itself after a call or a change of headphones; the button does it by hand, and a failure starts again.
        if session.phase == .failed { again() } else if session.phase == .interrupted { session.resume() }
    }

    /// The free check of the day is spent when the first word is heard, not when the microphone opens: a refused microphone, a model
    /// still downloading, or a start that hears nothing do not cost it (IOS_PRO_PLAN §4: «1 проверка в день»).
    func wordsChanged() {
        if session.shown > 0, !counted {
            counted = true
            if !plus { VoiceLimit.spend() }
        }
        heard()
    }

    func phaseChanged(_ phase: VoiceSession.Phase) {
        if phase == .listening { heard() } else { stopHintClock() }
        if phase == .finished { endSession(); IdleLock.set(false, owner: self); QhHaptics.shared.perform(mistakeCount == 0 ? .success : .reject) }
    }

    /// An ayah opened: a light tick, a firmer one when it was the last of its page (the page is fully open), or the reject haptic when it
    /// has a mistake.
    func revealedChanged() {
        guard session.phase == .listening, let done = lastRevealed, let index = items.firstIndex(where: { $0.ref == done }) else { return }
        let item = items[index]
        let endsPage = !items.indices.contains(index + 1) || items[index + 1].page != item.page
        QhHaptics.shared.perform(!mistakes(item).isEmpty ? .reject : endsPage ? .step : .tick)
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
        return mistakes(item)
    }

    func mistakes(_ item: Item) -> [Mistake] {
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

    var mistakeCount: Int { items.reduce(0) { $0 + mistakes($1).count } }

    /// The pages the passage covers: from the one it starts on to the one after its last ayah (an ayah may run on); nil when idle.
    var pages: ClosedRange<Int>? {
        guard active, let first = items.first, let last = items.last else { return nil }
        return first.page ... min(last.page + 1, 604)
    }

    /// The page that shows the ayah being read (it turns the pager).
    var currentPage: Int? { current?.page }

    /// The items an ayah of which can be on `page` (an ayah starts there or on the page before).
    private func items(on page: Int) -> [Item] { items.filter { $0.page == page || $0.page == page - 1 } }

    /// The looks of `page` (every page of the passage): opened ayahs as they are, the current one hidden, the rest waiting (hidden and paler).
    func looks(page: Int) -> [AyahRef: AyahLook]? {
        // Without the microphone (or after a failure) nothing is being read: the pages stay readable behind the panel.
        guard let range = pages, range.contains(page), state != .micDenied, state != .failed else { return nil }
        var out: [AyahRef: AyahLook] = [:]
        let now = current?.ref
        let here = items(on: page)
        for item in here {
            if isRevealed(item) { out[item.ref] = .normal } else { out[item.ref] = item.ref == now ? .hidden : .waiting }
        }
        // Until the words are known every ayah of the passage waits.
        if items.allSatisfy({ $0.count == 0 }) && !finished { for item in here { out[item.ref] = item.ref == items.first?.ref ? .hidden : .waiting } }
        #if DEBUG
        // Reel capture (`-qhAutoMemoryLast`): the ayahs after the passage on its page stay hidden too, so the page is not half readable.
        if UserDefaults.standard.string(forKey: "qhAutoMemoryLast") != nil, let end = items.last?.ref {
            var ayah = end.ayah + 1
            while ayah <= Int(QuranMeta.shared.ayahCount(surah: Int32(end.surah))), MemoryRecital.page(of: AyahRef(end.surah, ayah)) == page {
                out[AyahRef(end.surah, ayah)] = .waiting
                ayah += 1
            }
        }
        #endif
        return out
    }

    /// The wrong words of `page` by ayah, as 0-based word indices, with the number of words the check knows for that ayah.
    func flagged(page: Int) -> [AyahRef: (words: Set<Int>, count: Int)] {
        guard let range = pages, range.contains(page) else { return [:] }
        var out: [AyahRef: (words: Set<Int>, count: Int)] = [:]
        for item in items(on: page) {
            let wrong = mistakes(item)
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
