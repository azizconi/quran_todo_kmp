import ComposeApp
import Observation
import SwiftUI

/// The Kotlin `TodayViewModel` (phase 2) with its state flow as an observable value. The Today screen, the goals sheet and "My goals"
/// each own one; they all read and write the same preferences, so they stay in step.
@MainActor
@Observable
final class TodayModel {
    @ObservationIgnored private let holder = VMHolder { IosUi.shared.today() }
    let ui: FlowState<TodayUi_>
    var vm: TodayViewModel { holder.vm }

    init() { ui = FlowState(holder.vm.ui) }
}

/// The goals in the order of the rings and of every list (Read, Meaning, Memorize).
let todayGoalOrder: [Goal] = [.read, .meaning, .memorize]

/// The last fraction each ring drew, so a ring that comes back on screen animates from where it was (motion #4).
@MainActor
enum RingMemory {
    static var last: [Goal: Double] = [:]
}
