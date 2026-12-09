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

/// The ONE sheet of an ayah for the text, the pages and «Листать» (stage 3, package IS): «Аль-Бакара · 255» with one line of the Arabic, three round buttons (listen from here, the bookmark ribbon, share) that come in one after another (motion
/// 20), then the rows (meaning and tafsir (one calm tile colour for every row), learn this ayah, «Листать» from here, note, similar ayahs). The host presents it in a `.sheet`
/// and gives the jumps as closures (`AyahSheetActions`): the sheet never navigates by itself.
struct AyahSheet: View {
    @Environment(\.qh) private var qh
    @Environment(\.dismiss) private var dismiss
    @Environment(\.qhReduceMotion) private var reduced
    @Environment(Copy.self) private var copy
    @Environment(Router.self) private var router
    @Environment(AppEnvironment.self) private var env
    let surah: Int
    let ayah: Int
    let actions: AyahSheetActions
    @State private var box = LazyModelBox<AyahSheetStateModel>()
    @State private var shown = [false, false, false]
    @State private var learnOpen = false
    @State private var compareOpen = false
    @State private var memoryEnds = false
    @State private var noteOpen = false
    @State private var note = ""
    @State private var saved = ""

    init(surah: Int, ayah: Int, actions: AyahSheetActions) {
        self.surah = surah
        self.ayah = ayah
        self.actions = actions
    }

    /// Made on the first `body`, not on every init of the (value type) view: the host builds this view again whenever it redraws.
    private var model: AyahSheetStateModel {
        if let made = box.value { return made }
        let made = AyahSheetStateModel(surah: surah, ayah: ayah)
        box.value = made
        return made
    }

    private var dirty: Bool { trimmed(note) != trimmed(saved) }
    private func trimmed(_ text: String) -> String { text.trimmingCharacters(in: .whitespacesAndNewlines) }

    var body: some View {
        let ui = model.ui.value
        let r = copy.reading
        let reader = copy.reader
        ScrollView {
            VStack(alignment: .leading, spacing: 0) {
                header(ui)
                buttons(ui, r).padding(.top, QhSpacing.x5)
                rows(ui, r, reader)
                    .background(qh.colors.surface, in: RoundedRectangle(cornerRadius: 26, style: .continuous))
                    .padding(.top, QhSpacing.x2)
            }
            .padding(.horizontal, QhSpacing.screen).padding(.top, QhSpacing.x5).padding(.bottom, QhSpacing.x6)
        }
        .scrollDismissesKeyboard(.interactively)
        .onChange(of: ui.note, initial: true) { _, now in if !dirty { note = now; saved = now } }
        .task { await appear() }
        .onDisappear { saveNote() }
        .sheet(isPresented: $learnOpen) {
            AyahLearnSheet(ui: ui, checkFromHere: actions.checkFromHere.map { check in { later { check(surah, ayah) } } },
                           checkIsMemory: actions.checkFromHereIsMemory,
                           learnFromSurah: { model.vm.learnFromSurah() },
                           markKnown: { upTo in
                               if upTo { model.vm.markKnownUpTo() } else { model.vm.markKnown() }
                               // The sheet closes so that the bar «Отмечено · Отменить» is in sight.
                               DispatchQueue.main.asyncAfter(deadline: .now() + 0.35) { dismiss() }
                           },
                           knownOpened: { model.vm.logKnownSheetOpened() }, forget: { model.vm.forget() })
        }
        .sheet(isPresented: $compareOpen) {
            CompareTranslationsSheet(surah: surah, ayah: ayah, onUsed: { dismiss() })
        }
        .confirmationDialog(copy.readerVoice.memoryMode, isPresented: $memoryEnds, titleVisibility: .visible) {
            let rv = copy.readerVoice
            if let start = actions.memoryFromHere {
                Button(rv.memoryEndPage) { Track.tap("ayah_memory_page"); later { start(surah, ayah, .page) } }
                Button(rv.memoryEndSurah) { Track.tap("ayah_memory_surah"); later { start(surah, ayah, .surah) } }
                Button(rv.memoryEndJuz) { Track.tap("ayah_memory_juz"); later { start(surah, ayah, .juz) } }
            }
            Button(VoiceCopy.of(copy.language).cancel, role: .cancel) {}
        }
        .qhSheetStyle([.fraction(0.75), .large])
    }

    // MARK: Parts

    private func header(_ ui: AyahSheetUi) -> some View {
        let aa = copy.readerAa
        return ZStack(alignment: .topTrailing) {
            VStack(alignment: .leading, spacing: 0) {
                Text(aa.ayahSheetTitle(surahName: ui.surahName, ayah: Int32(ayah))).qhText({ $0.title1 }).accessibilityAddTraits(.isHeader)
                // One line of the Arabic; the whole ayah and its translation are in the reader.
                if !ui.arabic.isEmpty {
                    Text(QuranGlyphs.prepare(ui.arabic, face: ReadingPrefs.shared.face))
                        .qhArabic(qh.type.quranBody(ReadingPrefs.shared.face, size: 20), color: qh.colors.ink)
                        .lineLimit(1)
                        .environment(\.layoutDirection, .rightToLeft)
                        .frame(maxWidth: .infinity, alignment: .trailing)
                }
            }
            .padding(.trailing, 52)
            Button { Track.tap("ayah_close"); dismiss() } label: {
                Image(systemName: "xmark").qhIcon(15, weight: .semibold).foregroundStyle(qh.colors.ink)
                    .frame(width: QhSpacing.minTouch, height: QhSpacing.minTouch)
                    .qhGlass(in: Circle(), interactive: true)
            }
            .buttonStyle(.plain)
            .accessibilityLabel(aa.close)
        }
    }

    /// The white card of rows, in the order of the mockup: meaning and tafsir (one calm tile colour for every row), learn this ayah, scroll from here, the note, similar ayahs.
    private func rows(_ ui: AyahSheetUi, _ r: ReadingCopy, _ reader: ReaderCopy) -> some View {
        VStack(spacing: 0) {
            AyahSheetRow(icon: "book.pages", tile: qh.colors.primary, title: r.meaningTafsir) { later { actions.openTafsir(surah, ayah) } }
            AyahSheetDivider()
            AyahSheetRow(icon: "character.book.closed", tile: qh.colors.primary, title: copy.ayahActions.compareTranslations) { compareOpen = true }
            AyahSheetDivider()
            AyahSheetRow(icon: "graduationcap", tile: qh.colors.primary, title: r.learnThis, trailing: learnLabel(ui)) { learnOpen = true }
            AyahSheetDivider()
            AyahSheetRow(icon: "text.alignleft", tile: qh.colors.primary, title: r.scrollFrom) { later { actions.scrollFrom(surah, ayah) } }
            AyahSheetDivider()
            AyahSheetRow(icon: "mic", tile: qh.colors.primary, title: VoiceCopy.of(copy.language).readFromHere) { readAloudHere() }
            AyahSheetDivider()
            // «По памяти отсюда»: the pages only. The sheet closes, then the session starts at this ayah (the end is the person's pick).
            if actions.memoryFromHere != nil {
                AyahSheetRow(icon: "eye.slash", tile: qh.colors.primary, title: copy.readerVoice.memoryFromHere) { memoryEnds = true }
                AyahSheetDivider()
            }
            AyahSheetRow(icon: "note.text", tile: qh.colors.primary, title: r.note,
                         trailing: noteOpen || trimmed(note).isEmpty ? nil : trimmed(note),
                         chevron: noteOpen ? "chevron.up" : "chevron.down") {
                withQhAnimation(QhMotion.gentle) { noteOpen.toggle() }
            }
            if noteOpen { noteEditor(reader).padding(.horizontal, QhSpacing.x4) }
            if ui.similarCount > 0 {
                AyahSheetDivider()
                AyahSheetRow(icon: nil, tile: qh.colors.primary, title: r.similar(count: ui.similarCount), similar: true) {
                    later { actions.openSimilar(surah, ayah) }
                }
            }
            // Only for a QuranEnc edition: its page of this ayah has QuranEnc's own form for remarks.
            if let report = ui.reportUrl {
                AyahSheetDivider()
                AyahSheetRow(icon: "flag", tile: qh.colors.primary, title: copy.translation.reportError, chevron: "arrow.up.right") {
                    model.vm.log(action: AnalyticsValues.shared.AYAH_REPORT_TRANSLATION)
                    SettingsLinks.open(URL(string: report))
                }
            }
        }
    }

    /// Listen from here, the bookmark and share: round, in a row, they come in 0 / 40 / 80 ms apart (motion 20).
    private func buttons(_ ui: AyahSheetUi, _ r: ReadingCopy) -> some View {
        HStack(alignment: .top, spacing: QhSpacing.x4) {
            Button { Track.tap("ayah_play_fill"); QhHaptics.shared.perform(.tick); leave { actions.listenFrom(surah, ayah) } } label: {
                AyahRoundButton(icon: "play.fill", label: r.listenHere)
            }
            .buttonStyle(AyahPressStyle())
            .appears(shown[0], reduced: reduced)
            Button { Track.tap("ayah_tap");
                // The ribbon fills and bounces; «Успех» only when it was set, taking it off is silent.
                if model.vm.toggleBookmark() { QhHaptics.shared.perform(.success) }
            } label: {
                AyahRoundButton(icon: ui.bookmarked ? "bookmark.fill" : "bookmark", label: ui.bookmarked ? r.bookmarked : r.bookmark,
                            filled: ui.bookmarked, bounce: !reduced && ui.bookmarked, replace: !reduced)
            }
            .buttonStyle(AyahPressStyle())
            .accessibilityAddTraits(ui.bookmarked ? .isSelected : [])
            .appears(shown[1], reduced: reduced)
            shareMenu(r).appears(shown[2], reduced: reduced)
        }
        .frame(maxWidth: .infinity)
    }

    private func shareMenu(_ r: ReadingCopy) -> some View {
        Menu {
            Button { Track.tap("ayah_share_image");
                later { router.wallpaper = WallpaperRequest(surah: surah, ayah: ayah) }
            } label: { Label(r.shareImage, systemImage: "photo") }
            ShareLink(item: model.vm.shareText(language: copy.language)) { Label(r.shareText, systemImage: "text.alignleft") }.trackTap("ayah_share")
            ShareLink(item: model.vm.shareLink()) { Label(r.shareLink, systemImage: "link") }.trackTap("ayah_share_2")
        } label: {
            AyahRoundButton(icon: "square.and.arrow.up", label: r.share)
        }
        .accessibilityLabel(r.share)
    }

    private func learnLabel(_ ui: AyahSheetUi) -> String? {
        switch ui.learn {
        case .learned: return copy.reader.learned
        case .learning: return copy.reader.learning
        default: return nil
        }
    }

    private func noteEditor(_ r: ReaderCopy) -> some View {
        VStack(alignment: .leading, spacing: QhSpacing.x3) {
            ZStack(alignment: .topLeading) {
                if note.isEmpty { Text(r.noteHint).qhText({ $0.body }, color: { $0.inkTertiary }).padding(.horizontal, 5).padding(.vertical, 8) }
                TextEditor(text: $note).scrollContentBackground(.hidden).font(.custom("Manrope-Regular", size: 16))
                    .frame(minHeight: 84, maxHeight: 160).accessibilityLabel(r.note)
            }
            .padding(QhSpacing.x3).background(qh.colors.surfaceMuted, in: qh.shapes.mdShape)
            if dirty {
                QhButton(r.saveNote, size: .m, fullWidth: true) { Track.tap("ayah_save_note");
                    saveNote(toast: true)
                    withQhAnimation(QhMotion.gentle) { noteOpen = false }
                }
                .transition(.opacity.combined(with: .move(edge: .top)))
            }
        }
        .padding(.vertical, QhSpacing.x2)
        .qhAnimation(QhMotion.gentle, value: dirty)
        .transition(.opacity)
    }

    // MARK: Behaviour

    private func appear() async {
        guard !shown.allSatisfy({ $0 }) else { return }
        if reduced {
            withAnimation(.easeOut(duration: 0.15)) { shown = [true, true, true] }
            return
        }
        for i in 0..<3 {
            withAnimation(QhMotion.snappy) { shown[i] = true }
            try? await Task.sleep(nanoseconds: 40_000_000)
        }
    }

    private func saveNote(toast: Bool = false) {
        guard dirty else { return }
        let empty = trimmed(note).isEmpty
        model.vm.saveNote(text: note)
        saved = note
        if toast { env.toaster.show(empty ? copy.reader.noteRemoved : copy.reader.noteSaved, kind: .success) }
    }

    /// «Читать голосом отсюда»: the ayah is chosen by hand, so the voice starts exactly here and does not look for the place.
    private func readAloudHere() {
        ReadAlong.chooseExact(surah: surah, ayah: ayah)
        if let read = actions.readAloudFrom {
            later { read(surah, ayah) }
        } else {
            later { router.openReader(surah, ayah: ayah, origin: "follow", readAlong: true) }
        }
    }

    /// Closes the sheet and runs `run` at once (the sound starts under the closing sheet).
    private func leave(_ run: @escaping () -> Void) {
        dismiss()
        run()
    }

    /// Closes the sheet and runs `run` when it is gone: a push over a sheet that is still leaving is lost.
    private func later(_ run: @escaping () -> Void) {
        dismiss()
        DispatchQueue.main.asyncAfter(deadline: .now() + 0.35) { run() }
    }
}

private extension View {
    /// One of the three round buttons coming in: fades up 8 pt (a plain fade with reduced motion).
    func appears(_ shown: Bool, reduced: Bool) -> some View {
        opacity(shown ? 1 : 0).offset(y: shown || reduced ? 0 : 8)
    }
}
