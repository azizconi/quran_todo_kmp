import ComposeApp
import Observation
import SwiftUI

@MainActor
@Observable
final class MushafModel {
    @ObservationIgnored private let holder: VMHolder<MushafViewModel>
    let route: DestMushaf
    let names: FlowState<[KotlinInt: String]>
    let arabicNames: FlowState<[KotlinInt: String]>
    /// The pages whose text is read: a page is drawn in the reading face once it is in.
    let textPages: FlowState<Set<KotlinInt>>
    let playing: FlowState<AyahKey?>
    /// The one player of the app: the pill over the pages reads and drives it.
    let player = PlayerStateModel.shared
    let anything: FlowState<KotlinBoolean>
    let check: FlowState<PageCheck?>
    let exitPrompt: FlowState<KotlinBoolean>
    let saving: FlowState<KotlinBoolean>
    /// The printed font of the pages (the «Aa» sheet); a page loads again when it changes.
    let edition = FlowState(IosUi.shared.uiPrefs.mushafEdition)
    /// The 1421 pages drawn tight, and the lines to the edges of the screen (the font picker); the pages are laid out again when they change.
    let compact = FlowState(IosUi.shared.uiPrefs.mushafCompact)
    let fullWidth = FlowState(IosUi.shared.uiPrefs.mushafFullWidth)
    var vm: MushafViewModel { holder.vm }

    init(route: Route) {
        let dest = route.dest as! DestMushaf
        self.route = dest
        let holder = VMHolder { IosUi.shared.mushaf(route: dest) }
        self.holder = holder
        let vm = holder.vm
        names = FlowState(vm.names)
        arabicNames = FlowState(vm.arabicNames)
        textPages = FlowState(vm.textPages)
        playing = FlowState(vm.playing)
        anything = FlowState(vm.anythingPlaying)
        check = FlowState(vm.check)
        exitPrompt = FlowState(vm.exitPrompt)
        saving = FlowState(vm.saving)
    }

    func name(_ surah: Int) -> String { names.value[KotlinInt(int: Int32(surah))] ?? "" }
    func arabic(_ surah: Int) -> String { arabicNames.value[KotlinInt(int: Int32(surah))] ?? "" }

    func place(of page: Int) -> MushafPlace {
        MushafPlace(juz: MushafPages.shared.juzOf(page: Int32(page)), hizb: MushafPages.shared.hizbOf(page: Int32(page)), page: Int32(page))
    }

    /// The looks of "Check yourself" on `page` (nothing outside the check).
    func looks(page: Int) -> [AyahRef: AyahLook] {
        guard let check = check.value, Int(check.page) == page else { return [:] }
        var out: [AyahRef: AyahLook] = [:]
        for item in check.items {
            let ref = AyahRef(item.key)
            let phase = check.phaseOf(key: item.key)
            if phase == ComposeApp.HifzPhase.done {
                out[ref] = item.mark?.name == "HARD" ? .hard : .normal
            } else if phase == ComposeApp.HifzPhase.current {
                out[ref] = check.revealed ? .normal : .hidden
            } else if phase == ComposeApp.HifzPhase.upcoming {
                out[ref] = .waiting
            }
        }
        return out
    }
}
