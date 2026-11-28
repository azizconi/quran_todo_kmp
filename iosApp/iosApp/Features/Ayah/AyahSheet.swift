import ComposeApp
import Observation
import SwiftUI

/// The Kotlin `AyahSheetViewModel` of one ayah, kept for as long as the sheet is on screen.
@MainActor
@Observable
final class AyahSheetStateModel {
    @ObservationIgnored private let holder: VMHolder<AyahSheetViewModel>
    let ui: FlowState<AyahSheetUi>
    var vm: AyahSheetViewModel { holder.vm }

    init(surah: Int, ayah: Int) {
        let holder = VMHolder { IosUi.shared.ayahSheet(surah: Int32(surah), ayah: Int32(ayah)) }
        self.holder = holder
        ui = FlowState(holder.vm.ui)
    }
}

/// The ONE sheet of an ayah for the text, the pages and «Листать» (stage 3). This is the contract stub of package K: it shows the title, the
/// Arabic and the translation as stored; package S replaces the body (three round buttons, the rows, the share menu) and keeps this
/// signature. The host presents it in a `.sheet`.
struct AyahSheet: View {
    @Environment(\.qh) private var qh
    let surah: Int
    let ayah: Int
    let actions: AyahSheetActions
    @State private var model: AyahSheetStateModel

    init(surah: Int, ayah: Int, actions: AyahSheetActions) {
        self.surah = surah
        self.ayah = ayah
        self.actions = actions
        _model = State(initialValue: AyahSheetStateModel(surah: surah, ayah: ayah))
    }

    var body: some View {
        let ui = model.ui.value
        ScrollView {
            VStack(alignment: .leading, spacing: QhSpacing.x3) {
                Text("\(ui.surahName) \u{00B7} \(ayah)").qhText({ $0.title1 })
                if !ui.arabic.isEmpty { Text(ui.arabic).qhText({ $0.body }) }
                if let translation = ui.translation { Text(translation).qhText({ $0.body }, color: { $0.inkSecondary }) }
            }
            .frame(maxWidth: .infinity, alignment: .leading)
            .padding(.vertical, QhSpacing.x4)
        }
    }
}
