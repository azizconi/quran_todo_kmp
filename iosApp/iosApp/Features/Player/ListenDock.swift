import ComposeApp
import Observation
import SwiftUI

/// The Kotlin `PlayerViewModel`: the one mini player and the one sheet of the player, for every screen of the app (stage 3).
@MainActor
@Observable
final class PlayerStateModel {
    @ObservationIgnored private let holder = VMHolder { IosUi.shared.player() }
    let mini: FlowState<MiniPlayerUi?>
    let sheet: FlowState<PlayerSheetUi?>
    var vm: PlayerViewModel { holder.vm }

    init() {
        mini = FlowState(holder.vm.mini)
        sheet = FlowState(holder.vm.sheet)
    }
}

/// «Слушать с аята N» of the reader and the pages (stage 3). This is the contract stub of package K: a button that starts the sound from
/// the ayah on the reading line, and a play/pause button while the sound is on. Package P replaces the body with the mini player that opens
/// into `PlayerSheet`; the signature stays.
struct ListenDock: View {
    @Environment(Copy.self) private var copy
    let surah: Int
    let currentAyah: Int
    @State private var model = PlayerStateModel()

    var body: some View {
        let r = copy.reading
        HStack(spacing: QhSpacing.x2) {
            if let mini = model.mini.value {
                QhButton("\(mini.name) \u{00B7} \(mini.ayah)", size: .m) { model.vm.toggle() }
            } else {
                QhButton(r.listenFrom(ayah: Int32(currentAyah)), size: .m) {
                    model.vm.listenFrom(surah: Int32(surah), ayah: Int32(currentAyah))
                }
            }
        }
        .padding(.horizontal, QhSpacing.x4)
    }
}
