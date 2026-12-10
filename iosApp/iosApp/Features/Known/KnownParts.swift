import ComposeApp
import SwiftUI

/// «Только часть ›» under the card «Знаю наизусть» of a surah sheet: opens the wheel «До аята N» and one button that marks ayahs 1..N as known
/// (`KnownController.markSurahUpTo`). BULK_MARK_PLAN §3.1. [onMarked] runs after the write (the host closes its sheet so the bar is in sight).
struct KnownPartSection: View {
    @Environment(Copy.self) private var copy
    @Environment(\.qh) private var qh
    let surah: Int
    let ayahCount: Int
    /// `SurahCoverage.coveredAyahs`; nil while it loads.
    let covered: Set<KotlinInt>?
    let onMarked: () -> Void
    @State private var open = false
    @State private var last = 1

    private var newAyahs: Int {
        guard let covered else { return last }
        return Int(KnownQuick.shared.doNewAyahsUpTo(surah: Int32(surah), lastAyah: Int32(last), coveredAyahs: covered))
    }

    var body: some View {
        let k = copy.known
        VStack(alignment: .leading, spacing: 0) {
            Button {
                Track.tap("known_part_row")
                withQhAnimation(QhMotion.snappy) { open.toggle() }
            } label: {
                HStack(spacing: QhSpacing.x2) {
                    Text(k.partRow).qhText({ $0.title2 }, color: { $0.ink }).fixedSize(horizontal: false, vertical: true)
                    Spacer(minLength: 0)
                    Image(systemName: "chevron.forward").qhIcon(13, weight: .semibold)
                        .foregroundStyle(qh.colors.inkTertiary)
                        .rotationEffect(.degrees(open ? 90 : 0))
                }
                .frame(maxWidth: .infinity, minHeight: 56, alignment: .leading)
                .contentShape(Rectangle())
            }
            .buttonStyle(.plain)
            .accessibilityLabel(k.partRow)
            .accessibilityAddTraits(.isButton)
            .accessibilityHint(open ? "" : k.untilAyah)

            if open {
                VStack(spacing: QhSpacing.x3) {
                    AyahWheel(label: k.untilAyah, minimum: 1, maximum: max(ayahCount, 1), value: $last)
                        .frame(maxWidth: 160)
                    let n = newAyahs
                    QhButton(k.markAyahs(newAyahs: Int32(n)), size: .m, fullWidth: true) {
                        Track.tap("known_part_mark")
                        KnownMark.success()
                        IosUi.shared.known.markSurahUpTo(surah: Int32(surah), lastAyah: Int32(last), from: AnalyticsValues.shared.KNOWN_FROM_SURAH_SHEET)
                        onMarked()
                    }
                    .disabled(n <= 0)
                }
                .frame(maxWidth: .infinity)
                .padding(.bottom, QhSpacing.x4)
                .transition(.opacity.combined(with: .move(edge: .top)))
            }
        }
        .onAppear { if last == 1 { last = min(max(1, ayahCount / 2), max(ayahCount, 1)) } }
    }
}

/// One of the status cards of the surah and juz sheets (same look as `SurahSheetView`).
struct KnownStatusCard: View {
    @Environment(\.qh) private var qh
    let label: String
    let icon: String
    let accent: Color
    let container: Color
    let selected: Bool
    let action: () -> Void

    var body: some View {
        VStack(spacing: QhSpacing.x2) {
            Image(systemName: icon).qhIcon(28, weight: .regular, relativeTo: .title)
                .foregroundStyle(selected ? accent : qh.colors.inkSecondary)
                .scaleEffect(selected ? 1.18 : 1)
                .qhAnimation(QhMotion.bouncy, value: selected)
            Text(label).qhText({ $0.label }, color: { selected ? $0.ink : $0.inkSecondary })
                .multilineTextAlignment(.center)
        }
        .frame(maxWidth: .infinity, minHeight: 96)
        .padding(.horizontal, QhSpacing.x2).padding(.vertical, QhSpacing.x3)
        .background(selected ? container : qh.colors.surface, in: qh.shapes.mdShape)
        .overlay { qh.shapes.mdShape.stroke(selected ? accent : qh.colors.hairline, lineWidth: selected ? 2 : 1) }
        .pressable(haptic: .segment, shape: qh.shapes.mdShape) { Track.tap("known_status_card"); action() }
        .qhAnimation(QhMotion.snappy, value: selected)
        .accessibilityLabel(label)
        .accessibilityAddTraits(selected ? [.isButton, .isSelected] : .isButton)
    }
}

/// The juz sheet (BULK_MARK_PLAN §3.1): «Джуз 1 · الم», the range and counts, two status cards («Не начат», «Знаю наизусть») and «Читать ›».
/// «Только часть» of a juz is in the big sheet of stage 3. Taking a juz back asks first when memorized ayahs would lose their schedule.
struct JuzSheetView: View {
    @Environment(\.dismiss) private var dismiss
    @Environment(Copy.self) private var copy
    @Environment(\.qh) private var qh
    let row: JuzRowUi
    let onRead: () -> Void

    @State private var model: JuzSheetModel?
    @State private var confirmForget = false

    var body: some View {
        let k = copy.known
        ScrollView {
            VStack(alignment: .leading, spacing: 0) {
                VStack(alignment: .leading, spacing: QhSpacing.x1) {
                    if !row.arabicName.isEmpty {
                        Text(row.arabicName).qhArabic(qh.type.quranInline(.amiri, size: 34), color: qh.colors.primary)
                            .frame(maxWidth: .infinity, alignment: .leading)
                    }
                    Text(row.subtitle).qhText({ $0.callout }, color: { $0.inkSecondary })
                    if let model {
                        Text(k.juzProgress(learned: model.learnedCount, total: model.ayahCount))
                            .qhText({ $0.callout }, color: { $0.inkSecondary })
                    }
                }
                .padding(.top, QhSpacing.x2)

                Spacer().frame(height: QhSpacing.x6)
                HStack(spacing: QhSpacing.x3) {
                    KnownStatusCard(label: k.juzNotStarted, icon: "circle", accent: qh.colors.inkSecondary, container: qh.colors.surfaceMuted,
                                    selected: model?.status == .notStarted) { chooseNotStarted() }
                    KnownStatusCard(label: k.juzKnown, icon: "checkmark.circle.fill", accent: qh.colors.learned, container: qh.colors.learnedContainer,
                                    selected: model?.status == .known) { chooseKnown() }
                }
                if model?.status == .partly {
                    Text(k.juzPartly).qhText({ $0.callout }, color: { $0.inkSecondary })
                        .padding(.top, QhSpacing.x3).padding(.horizontal, QhSpacing.x1)
                }

                Button {
                    Track.tap("known_juz_read")
                    dismiss()
                    DispatchQueue.main.asyncAfter(deadline: .now() + 0.35) { onRead() }
                } label: {
                    HStack(spacing: QhSpacing.x2) {
                        Text(k.juzRead).qhText({ $0.title2 }, color: { $0.ink })
                        Spacer(minLength: 0)
                        Image(systemName: "chevron.forward").qhIcon(13, weight: .semibold).foregroundStyle(qh.colors.inkTertiary)
                    }
                    .frame(maxWidth: .infinity, minHeight: 56, alignment: .leading)
                    .contentShape(Rectangle())
                }
                .buttonStyle(.plain)
                .disabled(!row.canOpen)
                .padding(.top, QhSpacing.x3)
                .accessibilityAddTraits(.isButton)

                let studyCount = SimilarStudyService.shared.countJuz(Int(row.juz))
                if SimilarService.shared.index != nil, studyCount > 0 {
                    SimilarStudyEntryRow(count: studyCount) {
                        dismiss()
                        let language = copy.language
                        DispatchQueue.main.asyncAfter(deadline: .now() + 0.35) {
                            SimilarStudyService.shared.openJuz(Int(row.juz), language: language)
                        }
                    }
                }
            }
            .padding(.bottom, QhSpacing.x6)
        }
        .task {
            IosUi.shared.known.logSheetOpened(from: AnalyticsValues.shared.KNOWN_FROM_JUZ_SHEET)
            for await value in IosUi.shared.known.juzSheet(juz: row.juz) { model = value }
        }
        .confirmationDialog(
            model.map { k.juzForgetConfirm(lostAyahs: $0.lostAyahsOnForget) } ?? "",
            isPresented: $confirmForget, titleVisibility: .visible
        ) {
            Button(copy.home.forgetConfirm, role: .destructive) { Track.tap("known_juz_forget_confirm"); forget() }
            Button(copy.home.cancel, role: .cancel) { Track.tap("known_juz_forget_cancel") }
        } message: { Text(copy.home.forgetBody) }
    }

    private func chooseKnown() {
        guard let model, model.status != .known else { return }
        KnownMark.success()
        IosUi.shared.known.markJuz(juz: row.juz, from: AnalyticsValues.shared.KNOWN_FROM_JUZ_SHEET)
        // The sheet slides away so that the bar «Отмечено · Отменить» is in sight.
        DispatchQueue.main.asyncAfter(deadline: .now() + 0.25) { dismiss() }
    }

    private func chooseNotStarted() {
        guard let model, model.status != .notStarted else { return }
        if model.needsConfirmationOnForget { confirmForget = true } else { forget() }
    }

    private func forget() {
        IosUi.shared.known.forgetJuz(juz: row.juz)
        dismiss()
    }
}
