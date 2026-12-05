import ComposeApp
import Foundation

/// What the one ayah sheet asks the screen that shows it to do (stage 3, FROZEN contract: the screens that host the sheet and the sheet
/// itself are written against exactly this). The sheet never navigates by itself; every jump is a closure given here.
///
/// `(Int, Int)` is (surah, ayah in the surah). The Android twin is `AyahSheetActions` in `ui/ayah/AyahSheetContract.kt`.
struct AyahSheetActions {
    /// «Слушать отсюда»: the audio starts from this ayah.
    var listenFrom: (Int, Int) -> Void
    /// «Листать отсюда»: opens «Листать» on this ayah.
    var scrollFrom: (Int, Int) -> Void
    /// «Смысл и тафсир».
    var openTafsir: (Int, Int) -> Void
    /// «Похожие аяты».
    var openSimilar: (Int, Int) -> Void
    /// «Проверить себя отсюда»; nil where the host has no recall (the pages, «Листать»).
    var checkFromHere: ((Int, Int) -> Void)?
    /// The pages start «По памяти» (voice) from here instead of the tap check: the button reads «По памяти отсюда».
    var checkFromHereIsMemory = false
    /// «По памяти отсюда»: the pages start «По памяти» (voice) at exactly this ayah, to the chosen end (page, surah, juz); nil where the host
    /// has no such mode (the reader, «Листать»). The ayah sheet shows the row only when this is set.
    var memoryFromHere: ((Int, Int, MemoryEnd) -> Void)?
    /// «Учить этот аят» when the ayah is in the plan: opens today's lesson.
    var openLesson: () -> Void
    /// «Читать голосом отсюда»: starts reading along from exactly this ayah on the host's own `ReadAlong`; nil where the host has none
    /// (the sheet then opens the reader on the surah and starts it there).
    var readAloudFrom: ((Int, Int) -> Void)?

    init(
        listenFrom: @escaping (Int, Int) -> Void,
        scrollFrom: @escaping (Int, Int) -> Void,
        openTafsir: @escaping (Int, Int) -> Void,
        openSimilar: @escaping (Int, Int) -> Void,
        checkFromHere: ((Int, Int) -> Void)? = nil,
        checkFromHereIsMemory: Bool = false,
        memoryFromHere: ((Int, Int, MemoryEnd) -> Void)? = nil,
        openLesson: @escaping () -> Void = {},
        readAloudFrom: ((Int, Int) -> Void)? = nil
    ) {
        self.listenFrom = listenFrom
        self.scrollFrom = scrollFrom
        self.openTafsir = openTafsir
        self.openSimilar = openSimilar
        self.checkFromHere = checkFromHere
        self.checkFromHereIsMemory = checkFromHereIsMemory
        self.memoryFromHere = memoryFromHere
        self.openLesson = openLesson
        self.readAloudFrom = readAloudFrom
    }
}
