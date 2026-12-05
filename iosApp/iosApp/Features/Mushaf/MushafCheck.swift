import ComposeApp
import SwiftUI

/// "Check yourself" on a page: the panel (Show, then Hard / I remember), the leave question and the ayah sheet of the pages (the grade follows from the answers, no sheet).
struct CheckPanel: View {
    @Environment(\.qh) private var qh
    @Environment(Copy.self) private var copy
    let model: MushafModel
    let check: PageCheck

    var body: some View {
        let h = copy.hifz
        VStack(spacing: QhSpacing.x3) {
            HStack {
                Button { Track.tap("mushaf_request_exit"); model.vm.requestExit() } label: {
                    Image(systemName: "xmark").font(.system(size: 15, weight: .semibold)).foregroundStyle(qh.colors.inkSecondary).frame(width: 40, height: 40)
                }
                .accessibilityLabel(h.exit)
                Text(h.modeName).qhText({ $0.title2 })
                Spacer()
                Text("\(min(Int(check.markedCount) + 1, Int(check.size))) / \(check.size)").qhText({ $0.title2 }, color: { $0.primary }).monospacedDigit()
            }
            if check.revealed {
                HStack(spacing: QhSpacing.x3) {
                    QhButton(h.hardMark, variant: .tonal, size: .m, fullWidth: true) { Track.tap("mushaf_hard_mark");
                        QhHaptics.shared.perform(.reject)
                        model.vm.mark(mark: ComposeApp.AyahMark.hard)
                    }
                    QhButton(h.remembered, size: .m, fullWidth: true) { Track.tap("mushaf_remembered");
                        QhHaptics.shared.perform(.success)
                        model.vm.mark(mark: ComposeApp.AyahMark.remembered)
                    }
                }
            } else {
                QhButton(h.reveal, size: .m, fullWidth: true) { Track.tap("mushaf_reveal"); model.vm.reveal() }
            }
        }
        .padding(QhSpacing.x3)
        .background(qh.colors.surface, in: qh.shapes.lgShape)
        .overlay { qh.shapes.lgShape.stroke(qh.colors.hairline, lineWidth: 1) }
        .qhSoftShadow()
        .frame(maxWidth: QhAdaptive.panel)
        .padding(.horizontal, QhSpacing.x3)
        .frame(maxWidth: .infinity)
        .animation(QhMotion.reduced ? nil : QhMotion.snappy, value: check.revealed)
    }
}

struct MushafLeaveSheet: View {
    @Environment(Copy.self) private var copy
    let model: MushafModel

    var body: some View {
        let h = copy.hifz
        let check = model.check.value
        VStack(alignment: .leading, spacing: QhSpacing.x3) {
            Text(h.exitTitle).qhText({ $0.title1 }).accessibilityAddTraits(.isHeader)
            Text(h.exitBody(done: check?.markedCount ?? 0, total: check?.size ?? 0)).qhText({ $0.body }, color: { $0.inkSecondary })
            QhButton(h.keepGoing, fullWidth: true) { Track.tap("mushaf_keep_going"); model.vm.dismissExitPrompt() }.padding(.top, QhSpacing.x2)
            QhButton(h.leave, variant: .tonal, size: .m, fullWidth: true) { Track.tap("mushaf_leave"); model.vm.exitCheck() }
        }
        .padding(.horizontal, QhSpacing.screen).padding(.top, QhSpacing.x5)
        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .topLeading)
        .qhSheetStyle([.height(280)])
    }
}
