import ComposeApp
import Observation
import SwiftUI

/// The Kotlin `CompareTranslationsViewModel` of one ayah, kept for as long as the sheet is on screen.
@MainActor
@Observable
final class CompareTranslationsStateModel {
    @ObservationIgnored private let holder: VMHolder<CompareTranslationsViewModel>
    let ui: FlowState<CompareUi>
    var vm: CompareTranslationsViewModel { holder.vm }

    init(surah: Int, ayah: Int) {
        let holder = VMHolder { IosUi.shared.compareTranslations(surah: Int32(surah), ayah: Int32(ayah)) }
        self.holder = holder
        ui = FlowState(holder.vm.ui)
    }
}

/// «Сравнить переводы»: a card for every edition that is readable offline (the one being read first): language and title, the author and one line about
/// the edition, the text as stored. «Читать с этим» switches the reading translation and closes the sheet.
struct CompareTranslationsSheet: View {
    @Environment(\.qh) private var qh
    @Environment(\.dismiss) private var dismiss
    @Environment(Copy.self) private var copy
    let surah: Int
    let ayah: Int
    /// Closes the ayah sheet under this one as well.
    let onUsed: () -> Void
    @State private var box = LazyModelBox<CompareTranslationsStateModel>()

    private var model: CompareTranslationsStateModel {
        if let made = box.value { return made }
        let made = CompareTranslationsStateModel(surah: surah, ayah: ayah)
        box.value = made
        return made
    }

    var body: some View {
        let t = copy.ayahActions
        let ui = model.ui.value
        let size = CGFloat(ReadingPrefs.shared.translationSize)
        ScrollView {
            VStack(alignment: .leading, spacing: QhSpacing.x3) {
                Text(t.compareTranslations).qhText({ $0.title1 }).accessibilityAddTraits(.isHeader)
                if ui.loaded && ui.rows.isEmpty {
                    Text(t.compareEmpty).qhText({ $0.body }, color: { $0.inkSecondary })
                }
                ForEach(ui.rows, id: \.key) { row in
                    card(row, t, size)
                }
            }
            .padding(.horizontal, QhSpacing.screen).padding(.top, QhSpacing.x5).padding(.bottom, QhSpacing.x6)
        }
        .qhSheetStyle([.large])
    }

    private func card(_ row: CompareRow, _ t: AyahActionsCopy, _ size: CGFloat) -> some View {
        let sub = [row.author, row.description_].filter { !$0.isEmpty }.joined(separator: " \u{00B7} ")
        return VStack(alignment: .leading, spacing: QhSpacing.x2) {
            Text("\(row.languageName) \u{00B7} \(row.title)").qhText({ $0.title2 })
            Text(sub).qhText({ $0.callout }, color: { $0.inkSecondary })
            WithCommentary(text: row.text) { Text($0).font(.custom("Manrope-Regular", size: size)).foregroundStyle(qh.colors.ink) }
                .fixedSize(horizontal: false, vertical: true).padding(.vertical, QhSpacing.x1)
            if row.current {
                Text(t.readingNow).qhText({ $0.label }, color: { $0.primary })
            } else {
                QhButton(t.readWithThis, variant: .tonal, size: .m, fullWidth: true) {
                    Track.tap("compare_use")
                    if model.vm.useEdition(key: row.key) {
                        dismiss()
                        onUsed()
                    }
                }
            }
        }
        .padding(QhSpacing.x4)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(qh.colors.surface, in: RoundedRectangle(cornerRadius: 26, style: .continuous))
        .accessibilityElement(children: .contain)
        .accessibilityAddTraits(row.current ? .isSelected : [])
    }
}
