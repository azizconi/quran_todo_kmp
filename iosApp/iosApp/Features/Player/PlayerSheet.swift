import ComposeApp
import SwiftUI

/// The ONE sheet of the player for the mini player over the tabs, the reader and «Листать» (stage 3). This is the contract stub of package K:
/// the surah and the ayah that sound, with play/pause, next and previous. Package P replaces the body (speed, repeat, sleep timer,
/// reciter, «после аята читать перевод», «Открыть в чтении») and the zoom from the mini player; the signature stays.
struct PlayerSheet: View {
    @Environment(Copy.self) private var copy
    @State private var model = PlayerStateModel()

    var body: some View {
        let r = copy.reading
        VStack(alignment: .leading, spacing: QhSpacing.x4) {
            if let sheet = model.sheet.value {
                Text("\(sheet.surahName) \u{00B7} \(sheet.ayah)").qhText({ $0.title1 })
                HStack(spacing: QhSpacing.x3) {
                    QhButton("\u{2039}", variant: .tonal, size: .m) { model.vm.previous() }
                    QhButton(sheet.playing ? "\u{23F8}" : "\u{25B6}", size: .m) { model.vm.toggle() }
                    QhButton("\u{203A}", variant: .tonal, size: .m) { model.vm.next() }
                }
                Text(r.readTranslationAfter).qhText({ $0.callout }, color: { $0.inkSecondary })
            }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .padding(.vertical, QhSpacing.x4)
        .onAppear { model.vm.onSheetOpened() }
    }
}
