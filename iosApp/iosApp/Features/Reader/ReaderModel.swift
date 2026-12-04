import ComposeApp
import Observation
import SwiftUI

/// The Kotlin `ReaderViewModel` of one reader, with its flows as observable values (the pattern of BRIDGE.md). The model also keeps
/// the ayahs ready to draw (`QuranAyahDisplay`, built once with the Kotlin display helpers) so rows never recompute text.
@MainActor
@Observable
final class ReaderModel {
    @ObservationIgnored private let holder: VMHolder<ReaderViewModel>
    @ObservationIgnored private var eventTask: FlowEvents<ReaderEvent>?
    @ObservationIgnored private var surahTask: Task<Void, Never>?

    let route: DestReader
    let surahState: FlowState<SurahWithAyahs?>
    let loadFailed: FlowState<KotlinBoolean>
    let prefs: FlowState<SurahReaderPreferences>
    let practice: FlowState<ReaderPracticeSettings>
    let player: FlowState<PlayerUi>
    let status: FlowState<SurahTodoStatus?>
    let chapterNames: FlowState<[KotlinInt: ChapterNameModel]>
    let russianNames: FlowState<[KotlinInt: String]>
    let statuses: FlowState<[KotlinInt: AyahTodoStatus]>
    let notes: FlowState<[KotlinInt: AyahNoteEntity]>
    let weak: FlowState<Set<KotlinInt>>
    let coverage: FlowState<SurahCoverage?>
    let translations: FlowState<[KotlinInt: String]>
    /// QuranEnc footnotes by global ayah number (task F4b): the string of the API, parsed by `FootnotedText`.
    let footnotes: FlowState<[KotlinInt: String]>
    let translationMissing: FlowState<KotlinBoolean>
    let anythingPlaying: FlowState<KotlinBoolean>
    let sleepTimer: FlowState<SleepTimer>
    let listenQueue: FlowState<ListenQueue?>
    let reciter: FlowState<Reciter>
    /// Clock leaves: only the views that read these redraw with the audio clock.
    let audioProgress: FlowState<KotlinFloat>
    let audioTime: FlowState<AudioTime>
    let pauseRemaining: FlowState<KotlinInt>
    let pauseTotal: FlowState<KotlinInt>
    let sleepRemaining: FlowState<KotlinInt>
    /// "Repeat 3 of 10": where the repeat of the ayah or passage being played has got to (nil when nothing repeats).
    let repeatProgress: FlowState<RepeatProgress?>
    /// The way to read (stage 3): the four views of «Aa»; `revealed` are the ayahs whose Arabic a tap showed in «Только перевод».
    let view: FlowState<ReaderView>
    let revealed: FlowState<Set<KotlinInt>>
    /// The number (in the surah) of the ayah on the reading line.
    let currentAyah: FlowState<KotlinInt>

    /// Ayahs of the surah as the screens draw them; empty until the Quran is there.
    private(set) var displays: [QuranAyahDisplay] = []

    var vm: ReaderViewModel { holder.vm }
    var surah: SurahWithAyahs? { surahState.value }
    /// The surah is there AND its rows are drawn: `surahState` and `displays` are filled by two tasks, and the list must not be built in
    /// between (a cold start by a link: the rows came up empty and, equatable, never drew again).
    var ready: Bool { surahState.value != nil && !displays.isEmpty }
    /// The ayahs of the surah, bridged from Kotlin ONCE per surah (a bridged list copies on every access: a row asked for it per frame).
    var ayahs: [AyahEntity] {
        if let hit = ayahCache, let current = surahState.value, hit.surah === current { return hit.list }
        guard let current = surahState.value else { return [] }
        let list = current.ayahs
        ayahCache = (current, list)
        return list
    }
    @ObservationIgnored private var ayahCache: (surah: SurahWithAyahs, list: [AyahEntity])?
    @ObservationIgnored private var marksCache: [AyahMarks] = []
    @ObservationIgnored private var placesCache: [MushafPlace] = []
    var number: Int { Int(route.surah) }

    init(route: Route) {
        let dest = route.dest as! DestReader
        self.route = dest
        let holder = VMHolder { IosUi.shared.reader(route: dest) }
        self.holder = holder
        let vm = holder.vm
        surahState = FlowState(vm.surah)
        loadFailed = FlowState(vm.loadFailed)
        prefs = FlowState(vm.prefs)
        practice = FlowState(vm.practice)
        player = FlowState(vm.player)
        status = FlowState(vm.surahStatus)
        chapterNames = FlowState(vm.chapterNames)
        russianNames = FlowState(vm.russianNames)
        statuses = FlowState(vm.ayahStatuses)
        notes = FlowState(vm.notes)
        weak = FlowState(vm.weakAyahs)
        coverage = FlowState(vm.coverage)
        translations = FlowState(vm.translations)
        footnotes = FlowState(vm.footnotes)
        translationMissing = FlowState(vm.translationMissing)
        anythingPlaying = FlowState(vm.anythingPlaying)
        sleepTimer = FlowState(vm.sleepTimer)
        listenQueue = FlowState(vm.listenQueue)
        reciter = FlowState(IosUi.shared.uiPrefs.reciter)
        audioProgress = FlowState(vm.audioProgress)
        audioTime = FlowState(vm.audioTime)
        pauseRemaining = FlowState(vm.pauseRemainingSeconds)
        pauseTotal = FlowState(vm.pauseTotalSeconds)
        sleepRemaining = FlowState(vm.sleepRemainingSeconds)
        repeatProgress = FlowState(vm.repeatProgress)
        view = FlowState(vm.view)
        revealed = FlowState(vm.revealedArabic)
        currentAyah = FlowState(vm.currentAyah)
        buildDisplays()
        surahTask = Task { [weak self] in
            guard let flow = self?.vm.surah else { return }
            do { for try await _ in flow { self?.buildDisplays() } } catch {}
        }
    }

    /// Draws the ayahs again (the reading face changed): the Madinah face has no usable glyph for U+06DF, so there it is drawn as the
    /// sukun that stands for it in the same text (same length, so the word ranges stay).
    func rebuildDisplays() { displays = []; buildDisplays() }

    /// Builds the rows once the surah is there (a no-op before, and after it is done). Called by the task on the surah flow and by the
    /// screen when it sees the surah: on a cold start by a link the task sometimes did not get the surah, and the rows never came.
    func buildDisplays() {
        guard displays.isEmpty, let surah = surahState.value else { return }
        let madinah = ReadingPrefs.shared.face == .madinah
        let n = Int(surah.surah.number)
        displays = surah.ayahs.map { ayah in
            var shown = BismillahKt.splitBismillah(surahNumber: Int32(n), ayahNumberInSurah: ayah.numberInSurah, text: ayah.text)
            if madinah { shown = shown.replacingOccurrences(of: "\u{06DF}", with: "\u{0652}") }
            let ranges = AyahWordsKt.wordRanges(text: shown).map { Int($0.first)..<(Int($0.last) + 1) }
            return QuranAyahDisplay(surah: n, ayah: Int(ayah.numberInSurah), displayText: shown, ranges: ranges)
        }
        prewarmTajweed()
    }

    func bindEvents(toaster: Toaster, copy: Copy, celebrate: @escaping () -> Void) {
        guard eventTask == nil else { return }
        eventTask = FlowEvents(vm.events) { [weak self] event in
            switch onEnum(of: event) {
            case .surahLearned:
                celebrate()
                QhHaptics.shared.perform(.success)
                toaster.show(copy.reader.learnedToast(surahName: self?.title(copy: copy) ?? ""), kind: .success)
            case .statusFailed:
                QhHaptics.shared.perform(.reject)
                toaster.show(copy.reader.statusError, kind: .error)
            }
        }
    }

    // MARK: Names

    func chapter(_ number: Int) -> ChapterNameModel? { chapterNames.value[KotlinInt(int: Int32(number))] }

    func displayName(_ number: Int, copy: Copy) -> String {
        vm.surahDisplayName(number: Int32(number), language: copy.language, names: chapterNames.value, russian: russianNames.value)
    }

    func title(copy: Copy) -> String { displayName(number, copy: copy) }

    func meaning() -> String { chapter(number)?.translated ?? surah?.surah.englishNameTranslation ?? "" }
    func arabicName() -> String { chapter(number)?.arabic ?? surah?.surah.name ?? "" }

    func nextSurah(copy: Copy) -> NextSurahDisplay? {
        guard number < 114 else { return nil }
        return vm.nextSurahDisplay(number: Int32(number + 1), language: copy.language, names: chapterNames.value, russian: russianNames.value)
    }

    // MARK: Per ayah

    func statusOf(_ ayah: AyahEntity) -> AyahTodoStatus? { statuses.value[KotlinInt(int: ayah.number)] }
    func isWeak(_ ayah: AyahEntity) -> Bool { weak.value.contains(KotlinInt(int: ayah.number)) }
    func isRevealed(_ index: Int) -> Bool { revealed.value.contains(KotlinInt(int: Int32(index))) }
    func hasNote(_ ayah: AyahEntity) -> Bool { notes.value[KotlinInt(int: ayah.number)] != nil }
    func noteText(_ ayah: AyahEntity) -> String { notes.value[KotlinInt(int: ayah.number)]?.note ?? "" }
    func translation(_ ayah: AyahEntity) -> String? { translations.value[KotlinInt(int: ayah.number)] }
    func footnotesOf(_ ayah: AyahEntity) -> String? { footnotes.value[KotlinInt(int: ayah.number)] }

    var learnedFraction: Double {
        let total = max(ayahs.count, 1)
        return Double(statuses.value.values.filter { $0 == .learned }.count) / Double(total)
    }

    /// The ayah with its tajweed colours when the setting is on and the markup is ready, else the plain one.
    func display(at index: Int, tajweed: Bool) -> QuranAyahDisplay? {
        guard displays.indices.contains(index) else { return nil }
        guard tajweed else { return displays[index] }
        let service = TajweedService.shared
        _ = service.version   // a surah that arrives or an alignment that finishes redraws the rows that read it
        return service.tajweedDisplay(for: displays[index], compute: false) ?? displays[index]
    }

    /// Aligns the tajweed of the whole surah off the main thread (the rows only look the result up).
    func prewarmTajweed() {
        guard ReadingPrefs.shared.tajweed, !displays.isEmpty else { return }
        TajweedService.shared.prewarm(displays)
    }

    /// Index of the ayah the list marks as current (`PlayerUi.highlightIndex`).
    func highlightIndex() -> Int? {
        player.value.highlightIndex(highlightPlaying: prefs.value.highlightPlayingAyah).map { Int(truncating: $0) }
    }

    /// The Kotlin lists are bridged once they are complete (they are filled when the surah is loaded), not on every row of every frame.
    func place(at index: Int) -> MushafPlace? {
        if placesCache.count != ayahs.count || placesCache.isEmpty { placesCache = vm.places }
        return placesCache.indices.contains(index) ? placesCache[index] : nil
    }
    func marks(at index: Int) -> AyahMarks? {
        if marksCache.count != ayahs.count || marksCache.isEmpty { marksCache = vm.marks }
        return marksCache.indices.contains(index) ? marksCache[index] : nil
    }

    func shareText(for ayah: AyahEntity, copy: Copy) -> String {
        ReaderPositionKt.ayahShareText(
            arabic: BismillahKt.cutBismillah(surahNumber: Int32(number), ayahNumberInSurah: ayah.numberInSurah, text: ayah.text),
            translation: translation(ayah),
            quranLabel: copy.reader.quranRef,
            surahNumber: Int32(number),
            ayahNumberInSurah: ayah.numberInSurah,
            surahName: title(copy: copy),
            sourceLine: nil
        )
    }
}
