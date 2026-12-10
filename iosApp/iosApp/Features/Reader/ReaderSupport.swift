import ComposeApp
import Observation
import SwiftUI

// MARK: - Copy for the reader screens

/// The `*Copy` objects of the reader family (S5), cached per language. `Copy` (Bridge) keeps its own private cache; this one is S5's, so
/// the shared file does not grow for every screen. Reading `copy.language` first registers the dependency, so views redraw on a change.
@MainActor
enum ReaderCopies {
    private static var cache: [String: Any] = [:]

    fileprivate static func cached<T>(_ copy: Copy, _ key: String, _ make: () -> T) -> T {
        let full = "\(copy.language.name)/\(key)"
        if let hit = cache[full] as? T { return hit }
        let value = make()
        cache[full] = value
        return value
    }
}

extension Copy {
    var reader: ReaderCopy { ReaderCopies.cached(self, "reader") { IosCopy.shared.readerCopy() } }
    var goTo: GoToCopy { ReaderCopies.cached(self, "goTo") { IosCopy.shared.goToCopy() } }
    var ayahActions: AyahActionsCopy { ReaderCopies.cached(self, "ayahActions") { IosCopy.shared.ayahActionsCopy() } }
    var playerRepeat: PlayerRepeatCopy { ReaderCopies.cached(self, "playerRepeat") { IosCopy.shared.playerRepeatCopy() } }
    var tafsir: TafsirCopy { ReaderCopies.cached(self, "tafsir") { IosCopy.shared.tafsirCopy() } }
    var tajweed: TajweedCopy { ReaderCopies.cached(self, "tajweed") { IosCopy.shared.tajweedCopy() } }
    var translation: TranslationCopy { ReaderCopies.cached(self, "translation") { IosCopy.shared.translationCopy() } }
    var translationPicker: TranslationPickerCopy { ReaderCopies.cached(self, "translationPicker") { IosCopy.shared.translationPickerCopy() } }
    var footnote: FootnoteCopy { ReaderCopies.cached(self, "footnote") { IosCopy.shared.footnoteCopy() } }
    var similar: SimilarCopy { ReaderCopies.cached(self, "similar") { IosCopy.shared.similarCopy() } }
    var pages: PagesCopy { ReaderCopies.cached(self, "pages") { IosCopy.shared.pagesCopy() } }
    var hifz: HifzCopy { ReaderCopies.cached(self, "hifz") { IosCopy.shared.hifzCopy() } }
    var audio: AudioCopy { ReaderCopies.cached(self, "audio") { IosCopy.shared.audioCopy() } }
    var analytics: AnalyticsCopy { ReaderCopies.cached(self, "analytics") { IosCopy.shared.analyticsCopy() } }
    var settingsCopy: SettingsCopy { ReaderCopies.cached(self, "settings") { IosCopy.shared.settingsCopy() } }
    var listenCopy: ListenCopy { ReaderCopies.cached(self, "listenCopy") { IosCopy.shared.listenCopy() } }
}

// MARK: - Reading prefs (font, size, switches of the shared UiPrefs)

/// The reading face and size (Android `LocalReadingFontStyle` / `LocalAppSettings.readingFontSize`) and the reader switches of `UiPrefs`
/// as one `@Observable`. Setters write to the same storage as Android (`ThemeStorage`, `UserSettingsStorage`, `UiPrefs`).
@MainActor
@Observable
final class ReadingPrefs {
    static let shared = ReadingPrefs()

    /// The shared limits (`ReadingSizes`, UX26: Arabic 22...70, translation 13...40), the same as Android.
    static let minSize = Int(ReadingSizes.shared.MIN)
    static let maxSize = Int(ReadingSizes.shared.MAX)
    static let defaultSize = Int(ReadingSizes.shared.DEFAULT)
    /// The translation size (points before Dynamic Type: `.qhText` scales it with `@ScaledMetric`), as in the shared `UiPrefs`.
    static let minTranslationSize = Int(ReadingSizes.shared.TRANSLATION_MIN)
    static let maxTranslationSize = Int(ReadingSizes.shared.TRANSLATION_MAX)

    private(set) var style: ReadingFontStyle
    private(set) var size: Int
    private(set) var tajweed: Bool
    private(set) var wordMeanings: Bool
    private(set) var similarMarks: Bool
    /// M5: Off / Marks / Color of the similar ayahs, and «only easy to mix up» for Color. `similarMarks` is «not Off».
    private(set) var similarMode: SimilarMarksMode
    private(set) var similarEasyOnly: Bool
    private(set) var highlightWords: Bool
    private(set) var keepScreenOn: Bool
    private(set) var translationSize: Int

    @ObservationIgnored private var tasks: [Task<Void, Never>] = []

    private init() {
        let prefs = IosUi.shared.uiPrefs
        style = ThemeStorage.shared.getSavedReadingFontStyle() ?? ReadingFontStyle.madinahMushaf
        size = Self.clamp(Int(truncating: UserSettingsStorage.shared.getReadingFontSize() ?? NSNumber(value: Self.defaultSize)))
        tajweed = prefs.tajweed.value.boolValue
        wordMeanings = prefs.wordMeanings.value.boolValue && IosSources.shared.wordMeaningsAvailable
        similarMarks = prefs.similarMarks.value.boolValue
        similarMode = prefs.similarMarksMode.value
        similarEasyOnly = prefs.similarColorEasyOnly.value.boolValue
        highlightWords = prefs.highlightWords.value.boolValue
        keepScreenOn = prefs.keepScreenOn.value.boolValue
        translationSize = Int(truncating: prefs.translationTextSize.value)
        follow(prefs.tajweed) { [weak self] in self?.tajweed = $0.boolValue }
        follow(prefs.wordMeanings) { [weak self] in self?.wordMeanings = $0.boolValue && IosSources.shared.wordMeaningsAvailable }
        follow(prefs.similarMarks) { [weak self] in self?.similarMarks = $0.boolValue }
        follow(prefs.similarMarksMode) { [weak self] in self?.similarMode = $0 }
        follow(prefs.similarColorEasyOnly) { [weak self] in self?.similarEasyOnly = $0.boolValue }
        follow(prefs.highlightWords) { [weak self] in self?.highlightWords = $0.boolValue }
        follow(prefs.keepScreenOn) { [weak self] in self?.keepScreenOn = $0.boolValue }
        follow(prefs.translationTextSize) { [weak self] in self?.translationSize = Int(truncating: $0) }
    }

    private func follow<S: AsyncSequence>(_ flow: S, _ apply: @escaping @MainActor (S.Element) -> Void) {
        tasks.append(Task { do { for try await v in flow { apply(v) } } catch {} })
    }

    private static func clamp(_ n: Int) -> Int { min(max(n, minSize), maxSize) }

    /// The face the Swift components draw .
    var face: QhQuranFace { Self.face(of: style) }

    static func face(of style: ReadingFontStyle) -> QhQuranFace {
        switch style {
        case ReadingFontStyle.madinahMushaf: return .madinah
        case ReadingFontStyle.amiriQuran: return .amiri
        case ReadingFontStyle.scheherazadeNew: return .scheherazade
        case ReadingFontStyle.notoNaskhArabic: return .naskh
        case ReadingFontStyle.lateef: return .lateef
        case ReadingFontStyle.notoNastaliqUrdu: return .nastaliq
        case ReadingFontStyle.arefRuqaaInk: return .ruqaa
        default: return .amiri
        }
    }

    /// The saved choice changed behind our back (a backup import): read it again.
    func reload() {
        style = ThemeStorage.shared.getSavedReadingFontStyle() ?? ReadingFontStyle.madinahMushaf
        size = Self.clamp(Int(truncating: UserSettingsStorage.shared.getReadingFontSize() ?? NSNumber(value: Self.defaultSize)))
    }

    var styleStorage: String { style.storageValue }

    func setStyle(storage: String) {
        setStyle(ReadingFontStyle.companion.fromStorage(value: storage))
    }

    func setStyle(_ next: ReadingFontStyle) {
        style = next
        ThemeStorage.shared.saveReadingFontStyle(style: next)
    }

    func setSize(_ next: Int) {
        let value = Self.clamp(next)
        guard value != size else { return }
        size = value
        UserSettingsStorage.shared.saveReadingFontSize(value: Int32(value))
    }

    func setTajweed(_ on: Bool) { IosUi.shared.uiPrefs.setTajweed(value: on) }
    func setWordMeanings(_ on: Bool) { IosUi.shared.uiPrefs.setWordMeanings(value: on) }
    func setSimilarMarks(_ on: Bool) { IosUi.shared.uiPrefs.setSimilarMarks(value: on) }
    func setSimilarMode(_ mode: SimilarMarksMode) { IosUi.shared.similarColor.setMode(mode: mode) }
    func setSimilarEasyOnly(_ on: Bool) { IosUi.shared.similarColor.setEasyOnly(value: on) }
    func setHighlightWords(_ on: Bool) { IosUi.shared.uiPrefs.setHighlightWords(value: on) }
    func setKeepScreenOn(_ on: Bool) { IosUi.shared.uiPrefs.setKeepScreenOn(value: on) }
    func setTranslationSize(_ size: Int) { IosUi.shared.uiPrefs.setTranslationTextSize(value: Int32(size)) }
}

// MARK: - Small helpers

extension Int32 { var int: Int { Int(self) } }
extension Int { var i32: Int32 { Int32(self) } }

/// `AyahTodoStatus` of Kotlin as the Swift status the number ring draws.
func rdStatus(_ status: AyahTodoStatus?) -> QhStatus? {
    switch status {
    case .some(.learned): return .learned
    case .some(.learning): return .learning
    default: return nil
    }
}

func rdStatus(_ status: SurahTodoStatus?) -> QhStatus {
    switch status {
    case .some(.learned): return .learned
    case .some(.learning): return .learning
    default: return .notStarted
    }
}

/// "0:12" style time (`formatAudioTime`).
func audioTimeText(_ seconds: Int) -> String {
    let s = max(seconds, 0)
    return "\(s / 60):\(String(format: "%02d", s % 60))"
}

func speedText(_ speed: Float) -> String {
    let text = speed == speed.rounded() ? String(Int(speed)) : String(speed)
    return "\(text)\u{00D7}"
}

/// Keeps the screen awake while at least one reader (or the player) asks for it: a reference count over `isIdleTimerDisabled`.
@MainActor
enum IdleLock {
    private static var holders = Set<ObjectIdentifier>()
    static func set(_ on: Bool, owner: AnyObject) {
        let id = ObjectIdentifier(owner)
        if on { holders.insert(id) } else { holders.remove(id) }
        UIApplication.shared.isIdleTimerDisabled = !holders.isEmpty
    }
}

// MARK: - The reading line (which ayah is being read)

/// The rule that says which ayah the person is reading, one for the counter of the dock, «Джуз · стр.», the scrubber, the bookmark, «Слушать
/// с аята», «Следить», the check and the saved place. It follows `ayahOnReadingLine` of Kotlin (ReadingLine.kt: the ayah that crosses a line
/// in the upper part of the visible area; at the end of the list the last ayah) with these differences, all for the iPhone:
///  - the line is `fraction` of the visible height (the area under the bar and above the dock), so a short ayah near the top of the
///    screen is not skipped;
///  - the end is measured on the scroll view itself (offset against content, container and the live insets), never on a hand-measured card;
///  - a list that fits on the screen has nothing to scroll: the first ayah;
///  - after a jump ("Go to", the scrubber, the continue place) the ayah that was asked for is the one that is reported, until the person
///    scrolls by hand (`pin`), whatever the length of the ayahs around it.
/// `goToAnchor` is where a jump puts the ayah (a fraction of the visible height), above the line, so the ayah crosses the line.
enum ReadingLine {
    static let fraction: CGFloat = 0.30
    static let goToAnchor: CGFloat = 0.15
    /// Points of slack at the end of the list (a scroll view rarely rests on the exact pixel).
    static let tolerance: CGFloat = 2
    static let notMeasured = -2
    static let headerOnTop = -1

    /// A row (header = 0, ayah `i` = `i + 1`, the card of the next surah = `total + 1`) in the coordinates of the content.
    struct Frame: Equatable {
        var minY: CGFloat
        var height: CGFloat
        var maxY: CGFloat { minY + height }
    }

    /// The scroll view as `onScrollGeometryChange` sees it.
    struct Metrics: Equatable {
        var offsetY: CGFloat = 0
        var contentHeight: CGFloat = 0
        var containerHeight: CGFloat = 0
        var insetTop: CGFloat = 0
        var insetBottom: CGFloat = 0

        /// `containerSize` of `ScrollGeometry` is the part of the scroll view between the bar and the dock (measured on a device: 874 - 118 - 90).
        var visibleHeight: CGFloat { containerHeight }
        /// The visible part in the coordinates of the content (at rest at the top the offset is minus the top inset).
        var visibleTop: CGFloat { offsetY + insetTop }
        var visibleBottom: CGFloat { visibleTop + containerHeight }
        var scrollable: Bool { contentHeight > containerHeight + ReadingLine.tolerance }
        var atEnd: Bool { scrollable && offsetY >= contentHeight - containerHeight - insetTop - ReadingLine.tolerance }
        var line: CGFloat { visibleTop + visibleHeight * ReadingLine.fraction }
    }

    /// `notMeasured`, `headerOnTop` or the index (0-based) of the ayah.
    static func ayah(frames: [Int: Frame], metrics m: Metrics, total: Int) -> Int {
        guard total > 0, m.visibleHeight > 0, !frames.isEmpty else { return notMeasured }
        if !m.scrollable { return 0 }
        if m.atEnd, frames[total + 1] != nil { return total - 1 }
        var chosen: Int?
        let line = m.line
        for key in frames.keys.sorted() where (frames[key]?.maxY ?? 0) > line {
            chosen = key
            break
        }
        let item = chosen ?? (frames.keys.max() ?? 0)
        if item == 0 { return headerOnTop }
        return item <= total ? item - 1 : total - 1
    }
}

/// Everything the reader measures while it scrolls. NOT observable: it changes every frame, and the screen must not run its body for it.
/// The screen reads it in handlers and publishes (to `@State`) only values that have really changed.
@MainActor
final class ReaderScrollTracker {
    var frames: [Int: ReadingLine.Frame] = [:]
    var metrics = ReadingLine.Metrics()
    /// The ayah a jump asked for; reported while it is in view, until the person scrolls by hand.
    var pin: Int?
    /// The opening jump is still on its way to this ayah (`settle`): the pin is not released meanwhile, though the ayah is not in view yet.
    var arriving: Int?
    /// Distance read since the bar last changed direction (`HeaderAutoHide`).
    var scrollDy: CGFloat = 0
    var phase = ScrollPhase.idle
    /// The chips «к текущему» need to know which ayahs are in view; nothing else does.
    var wantsRange = false

    /// The ayah on the reading line; nil while a jump has not arrived yet or nothing is measured (the screen keeps what it had).
    func reading(total: Int) -> Int? {
        if let pin {
            guard let f = frames[pin + 1], f.maxY > metrics.visibleTop, f.minY < metrics.visibleBottom else { return nil }
            return pin
        }
        let value = ReadingLine.ayah(frames: frames, metrics: metrics, total: total)
        return value == ReadingLine.notMeasured ? nil : value
    }

    /// The ayahs (0-based) that have a part in the visible area.
    func visibleRange(total: Int) -> ClosedRange<Int>? {
        let top = metrics.visibleTop, bottom = metrics.visibleBottom
        let rows = frames.filter { $0.key >= 1 && $0.key <= total && $0.value.maxY > top && $0.value.minY < bottom }.keys
        guard let lo = rows.min(), let hi = rows.max() else { return nil }
        return (lo - 1)...(hi - 1)
    }
}

extension View {
    /// Writes the frame of a row (in the coordinates of the content, so it only changes when the layout does, not while scrolling) into the tracker.
    func trackRow(_ index: Int, space: String, tracker: ReaderScrollTracker, changed: @escaping () -> Void) -> some View {
        background(GeometryReader { g in
            // A row that comes back into the lazy list reports itself again (the change below only fires when the size or place changed).
            Color.clear.onAppear {
                let rect = g.frame(in: .named(space))
                tracker.frames[index] = ReadingLine.Frame(minY: rect.minY, height: rect.height)
                changed()
            }
        })
        .onGeometryChange(for: CGRect.self) { $0.frame(in: .named(space)) } action: { rect in
            tracker.frames[index] = ReadingLine.Frame(minY: rect.minY, height: rect.height)
            changed()
        }
        .onDisappear { tracker.frames[index] = nil }
    }
}
