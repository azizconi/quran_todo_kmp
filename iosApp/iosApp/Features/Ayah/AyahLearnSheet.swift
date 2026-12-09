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
    @State private var upTo = false  // the safe choice first, as on Android
    let learnFromSurah: () -> Void
    /// `true`: «С начала суры до {ref}», `false`: «Только этот аят». The host closes the whole ayah sheet afterwards.
    let markKnown: (_ upTo: Bool) -> Void
    var knownOpened: () -> Void = {}
    let forget: () -> Void

    var body: some View {
        let r = copy.reading
        VStack(alignment: .leading, spacing: QhSpacing.x3) {
            Text(r.learnThis).qhText({ $0.title1 }).accessibilityAddTraits(.isHeader)
            Text("\(ui.surahName) \u{00B7} \(ui.ayah)").qhText({ $0.callout }, color: { $0.inkSecondary })
            if ui.learn == .notInPlan {
                QhButton(r.learnFromSurah, size: .m, fullWidth: true) { Track.tap("ayah_learn_from_surah"); learnFromSurah(); dismiss() }.padding(.top, QhSpacing.x2)
                knownGroup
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
        .qhSheetStyle([.height(ui.learn == .notInPlan && offersUpTo ? 480 : 320), .large])
    }

    // MARK: «Знаю наизусть» (BULK_MARK_PLAN §3.1)

    /// «С начала суры до 2:141» is offered only when it differs from the single ayah: not for ayah 1, not when nothing in 1..ayah is new.
    private var offersUpTo: Bool { Int(ui.ayah) > 1 && Int(ui.knownUpToNewAyahs) > 0 }
    private var ref: String { "\(ui.surah):\(ui.ayah)" }

    @ViewBuilder private var knownGroup: some View {
        let k = copy.known
        if offersUpTo {
            VStack(alignment: .leading, spacing: QhSpacing.x2) {
                Text(k.knownTitle).qhText({ $0.callout }, color: { $0.inkSecondary }).accessibilityAddTraits(.isHeader)
                KnownChoiceRow(title: k.onlyThisAyah, note: nil, selected: !upTo) { upTo = false }
                KnownChoiceRow(title: k.fromSurahStartTo(ref: ref), note: k.upToAyahCount(newAyahs: ui.knownUpToNewAyahs), selected: upTo) { upTo = true }
                QhButton(k.markButton, variant: .tonal, size: .m, fullWidth: true) {
                    Track.tap("ayah_known_mark"); KnownMark.success(); markKnown(upTo); dismiss()
                }
                .padding(.top, QhSpacing.x2)
            }
            .padding(.top, QhSpacing.x3)
            .task { knownOpened() }
        } else {
            QhButton(copy.reading.alreadyKnow, variant: .tonal, size: .m, fullWidth: true) {
                Track.tap("ayah_already_know"); KnownMark.success(); markKnown(false); dismiss()
            }
            .task { knownOpened() }
        }
    }
}

/// A choice of the group «Знаю наизусть»: a radio mark, the title, a quiet note on the right (how many ayahs it adds). 44 pt or more, wraps at large type.
struct KnownChoiceRow: View {
    @Environment(\.qh) private var qh
    let title: String
    let note: String?
    let selected: Bool
    let action: () -> Void

    var body: some View {
        HStack(alignment: .firstTextBaseline, spacing: QhSpacing.x3) {
            Image(systemName: selected ? "largecircle.fill.circle" : "circle")
                .qhIcon(20, weight: .regular, relativeTo: .body)
                .foregroundStyle(selected ? qh.colors.primary : qh.colors.inkTertiary)
                .accessibilityHidden(true)
            Text(title).qhText({ $0.body }).fixedSize(horizontal: false, vertical: true)
            Spacer(minLength: QhSpacing.x2)
            if let note { Text(note).qhText({ $0.callout }, color: { $0.inkSecondary }).multilineTextAlignment(.trailing) }
        }
        .padding(.horizontal, QhSpacing.x3).padding(.vertical, QhSpacing.x2)
        .frame(maxWidth: .infinity, minHeight: QhSpacing.minTouch, alignment: .leading)
        .background(selected ? qh.colors.primaryContainer : Color.clear, in: qh.shapes.mdShape)
        .pressable(haptic: .segment, shape: qh.shapes.mdShape) { Track.tap("known_choice"); action() }
        .accessibilityElement(children: .ignore)
        .accessibilityLabel([title, note].compactMap { $0 }.joined(separator: ", "))
        .accessibilityAddTraits(selected ? [.isButton, .isSelected] : .isButton)
    }
}
