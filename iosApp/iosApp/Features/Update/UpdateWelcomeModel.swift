import ComposeApp
import SwiftUI

/// Owns the Kotlin `UpdateWelcomeViewModel` (phase 5, A) and its state flow.
@MainActor
@Observable
final class UpdateWelcomeModel {
    @ObservationIgnored private let holder = VMHolder { IosUi.shared.updateWelcome() }

    let ui: FlowState<UpdateWelcomeUi>
    var vm: UpdateWelcomeViewModel { holder.vm }

    /// The welcome ended by its own button (Done or "Keep as it is"); closing it any other way counts as "Keep as it is".
    var ended = false
    /// Writing the choices failed: the line above the button.
    var failed = false
    /// The direction of the last move, for the slide of the steps.
    var forward = true

    init() {
        ui = FlowState(holder.vm.ui)
    }

    func next() {
        forward = true
        vm.next()
    }

    func back() {
        forward = false
        _ = vm.back()
    }

    /// "Keep as it is" on any step, and closing the welcome: nothing changes, the welcome never comes again.
    func keepAsIs() {
        guard !ended else { return }
        ended = true
        vm.skip()
    }

    /// The last button: writes the choices in one pass; true when the welcome may close.
    func finish() async -> Bool {
        failed = false
        do {
            let result = try await vm.finish()
            switch onEnum(of: result) {
            case .done:
                ended = true
                return true
            case .busy:
                return false
            case .failed:
                failed = true
                return false
            }
        } catch {
            failed = true
            return false
        }
    }
}
