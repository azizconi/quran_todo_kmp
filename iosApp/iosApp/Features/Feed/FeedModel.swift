import ComposeApp
import Observation
import SwiftUI

/// The Kotlin `FeedViewModel` («Листать»): the window of ayahs around the current one, the pager page, the one place of reading, the
/// bookmark and the sound that the screen follows.
@MainActor
@Observable
final class FeedModel {
    @ObservationIgnored private let holder = VMHolder { IosUi.shared.feed() }
    let ui: FlowState<FeedUi>
    var vm: FeedViewModel { holder.vm }

    init() { ui = FlowState(holder.vm.ui) }

    func setLanguage(_ language: AppLanguage) { vm.setLanguage(value: language) }

    /// Where the screen opens: a link's ayah, or (nil) where the person stopped, or 1:1 on a first use. Only the first call counts.
    func start(_ request: FeedRequest) {
        vm.start(
            surah: request.surah.map { KotlinInt(int: Int32($0)) },
            ayah: request.ayah.map { KotlinInt(int: Int32($0)) },
            pick: request.pick
        )
    }

    /// The pager page the screen shows first: a link's ayah, or the one place of reading (shared with the text and the pages), or 0.
    static func startPage(_ request: FeedRequest) -> Int {
        if let surah = request.surah {
            let index = FeedMath.shared.indexOf(surah: Int32(surah), ayah: Int32(request.ayah ?? 1))
            return Int(ScrollPages.shared.pageOfIndex(index: index))
        }
        if let place = IosUi.shared.uiPrefs.readingPlace.value {
            return Int(ScrollPages.shared.pageOfIndex(index: place.feedIndex))
        }
        return 0
    }

    /// The pager came to rest on `page` (the place is saved after a pause).
    func onPagerPage(_ page: Int) {
        vm.onPagerPage(page: Int32(page))
        // «First value»: five ayahs seen in «Листать» on the first day (a running total of this screen's day).
        seenToday.insert(page)
        IosUi.shared.usageLedger.firstValue.feedAyahs(ayahsInFeed: Int32(seenToday.count))
    }

    @ObservationIgnored private var seenToday = Set<Int>()

    func ayah(at index: Int) -> FeedAyah? { ui.value.ayahAt(position: Int32(index)) }

    var current: FeedAyah? { ui.value.current }

    var index: Int { Int(ui.value.index) }

    /// The ribbon of the ayah on the page: true when it is now set.
    func toggleBookmark() -> Bool { vm.toggleBookmark() }

    /// "Mark the khatm up to page N": the only thing that writes the plan; true when it was written.
    func markKhatm() async -> Bool {
        await withCheckedContinuation { continuation in
            vm.markKhatm { ok in continuation.resume(returning: ok.boolValue) }
        }
    }

    func clear() { holder.clear() }
}
