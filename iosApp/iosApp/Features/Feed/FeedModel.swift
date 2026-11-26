import ComposeApp
import Observation
import SwiftUI

/// The Kotlin `FeedViewModel` (the translation feed): the window of ayahs around the current one, the place, the khatm indicator.
@MainActor
@Observable
final class FeedModel {
    @ObservationIgnored private let holder = VMHolder { IosUi.shared.feed() }
    let ui: FlowState<FeedUi>
    var vm: FeedViewModel { holder.vm }

    init() { ui = FlowState(holder.vm.ui) }

    func setLanguage(_ language: AppLanguage) { vm.setLanguage(value: language) }

    func onPage(_ index: Int) { vm.onPage(value: Int32(index)) }

    func ayah(at index: Int) -> FeedAyah? { ui.value.ayahAt(position: Int32(index)) }

    var current: FeedAyah? { ui.value.current }

    var index: Int { Int(ui.value.index) }

    /// "Mark the khatm up to page N": the only thing that writes the plan; true when it was written.
    func markKhatm() async -> Bool {
        await withCheckedContinuation { continuation in
            vm.markKhatm { ok in continuation.resume(returning: ok.boolValue) }
        }
    }

    func clear() { holder.clear() }
}
