import ComposeApp
import SwiftUI

/// «Учить этот аят». The plan holds surahs, not single ayahs (PHASE_3_PLAN §0.9): an ayah that is not in the plan offers to learn from its
/// surah or to take the ayah as known; an ayah that is in the plan says where it stands and offers to check it or to take it out.
struct AyahLearnSheet: View {
    @Environment(\.dismiss) private var dismiss
    @Environment(Copy.self) private var copy
    let ui: AyahSheetUi
    let checkFromHere: (() -> Void)?
    var checkIsMemory = false
    let learnFromSurah: () -> Void
    let markKnown: () -> Void
    let forget: () -> Void

    var body: some View {
        let r = copy.reading
        VStack(alignment: .leading, spacing: QhSpacing.x3) {
            Text(r.learnThis).qhText({ $0.title1 }).accessibilityAddTraits(.isHeader)
            Text("\(ui.surahName) \u{00B7} \(ui.ayah)").qhText({ $0.callout }, color: { $0.inkSecondary })
            if ui.learn == .notInPlan {
                QhButton(r.learnFromSurah, size: .m, fullWidth: true) { Track.tap("ayah_learn_from_surah"); learnFromSurah(); dismiss() }.padding(.top, QhSpacing.x2)
                QhButton(r.alreadyKnow, variant: .tonal, size: .m, fullWidth: true) { Track.tap("ayah_already_know"); markKnown(); dismiss() }
            } else {
                Text(ui.stateLine ?? (ui.learn == .learned ? copy.reader.learned : copy.reader.learning))
                    .qhText({ $0.body }, color: { ui.stateDue ? $0.due : $0.ink })
                    .padding(.top, QhSpacing.x1)
                if let checkFromHere {
                    QhButton(checkIsMemory ? copy.readerVoice.memoryFromHere : r.checkFromHere, size: .m, fullWidth: true) {
                        Track.tap(checkIsMemory ? "ayah_memory_from_here" : "ayah_check_from_here"); dismiss(); checkFromHere()
                    }.padding(.top, QhSpacing.x2)
                }
                QhButton(r.removeLearned, variant: .tonal, size: .m, fullWidth: true) { Track.tap("ayah_remove_learned"); forget(); dismiss() }
            }
        }
        .padding(.horizontal, QhSpacing.screen).padding(.top, QhSpacing.x5).padding(.bottom, QhSpacing.x4)
        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .topLeading)
        .qhSheetStyle([.height(320)])
    }
}
