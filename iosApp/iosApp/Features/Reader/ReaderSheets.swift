import ComposeApp
import SwiftUI

/// What is open on top of the reader.
enum ReaderSheet: Identifiable, Equatable {
    case surah(status: Bool)
    case ayah(Int)
    case appearance
    case goTo

    var id: String {
        switch self {
        case .surah: return "surah"
        case .ayah(let i): return "ayah-\(i)"
        case .appearance: return "appearance"
        case .goTo: return "goto"
        }
    }
}

extension View {
    /// Detents, grabber and `xl` corners of a sheet in our style, on the `surface` colour.
    func qhSheetStyle(_ detents: Set<PresentationDetent> = [.medium, .large], file: String = #fileID) -> some View {
        modifier(QhSheetStyle(detents: detents)).trackDismiss(file: file)
    }
}

private struct QhSheetStyle: ViewModifier {
    @Environment(\.qh) private var qh
    let detents: Set<PresentationDetent>
    func body(content: Content) -> some View {
        content
            .background(qh.colors.surface.ignoresSafeArea())
            .presentationDetents(detents)
            .presentationDragIndicator(.visible)
            .presentationCornerRadius(28)
    }
}

// MARK: - Surah sheet (menu + status)

struct SurahSheetContent: View {
    @Environment(\.qh) private var qh
    @Environment(\.dismiss) private var dismiss
    @Environment(Copy.self) private var copy
    let surahName: String
    /// «Открывающая Коран» and «Мекканская · 7 аятов»: moved here from the header of the reader.
    let meaning: String
    let meta: String
    let status: SurahTodoStatus?
    let learnedAyahs: Int
    let initialStatusPage: Bool
    let onChoice: (SurahTarget) -> Void
    let onGoTo: () -> Void

    @State private var page = 0   // 0 menu, 1 status
    @State private var confirming: SurahTarget?

    private var current: SurahHifzStatus? {
        switch status {
        case .some(.learned): return SurahHifzStatus.learned
        case .some(.learning): return SurahHifzStatus.learning
        default: return nil
        }
    }

    var body: some View {
        let r = copy.reader
        VStack(alignment: .leading, spacing: 0) {
            if page == 1, !initialStatusPage {
                HStack(spacing: 0) {
                    QhIconButton(icon: "chevron.backward", label: r.back, filled: false) { Track.tap("reader_back"); withQhAnimation(QhMotion.snappy) { page = 0 } }
                        .offset(x: -12)
                    Text(r.surahStatusTitle).qhText({ $0.title1 }).accessibilityAddTraits(.isHeader)
                }
            } else {
                Text(page == 0 ? surahName : r.surahStatusTitle).qhText({ $0.title1 }).accessibilityAddTraits(.isHeader)
            }
            if page == 0 {
                VStack(alignment: .leading, spacing: 2) {
                    if !meaning.isEmpty { Text(meaning).qhText({ $0.body }, color: { $0.inkSecondary }) }
                    Text(meta).qhText({ $0.callout }, color: { $0.inkSecondary })
                }
                .padding(.top, QhSpacing.x1)
            }
            Group {
                if page == 0 { menu(r) } else if let target = confirming { removal(r, target) } else { statusPage(r) }
            }
            .id("\(page)-\(confirming != nil)")
            .transition(.asymmetric(insertion: .move(edge: .trailing).combined(with: .opacity), removal: .opacity))
            Spacer(minLength: 0)
        }
        .padding(.horizontal, QhSpacing.screen).padding(.top, QhSpacing.x5)
        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .topLeading)
        .onAppear { page = initialStatusPage ? 1 : 0 }
        .qhSheetStyle([.height(initialStatusPage ? 330 : 360), .medium])
    }

    private func menu(_ r: ReaderCopy) -> some View {
        QhCard(padding: 0) {
            QhValueRow(title: r.surahStatusTitle, value: label(r), icon: "circle.dashed", iconTint: qh.colors.gold) { Track.tap("reader_surah_status_title");
                withQhAnimation(QhMotion.snappy) { page = 1 }
            }
            QhRowDivider()
            QhNavRow(title: r.goToAyah, icon: "number") { Track.tap("reader_go_to_ayah"); dismiss(); DispatchQueue.main.asyncAfter(deadline: .now() + 0.35, execute: onGoTo) }
        }
        .padding(.top, QhSpacing.x2)
    }

    private func label(_ r: ReaderCopy) -> String {
        switch status {
        case .some(.learned): return r.learned
        case .some(.learning): return r.learning
        default: return r.notStarted
        }
    }

    private func statusPage(_ r: ReaderCopy) -> some View {
        VStack(alignment: .leading, spacing: QhSpacing.x4) {
            Text(r.surahStatusHint).qhText({ $0.body }, color: { $0.inkSecondary })
            HStack(spacing: QhSpacing.x3) {
                option("circle", r.notStarted, selected: status == nil, target: SurahTarget.notStarted)
                option("circle.lefthalf.filled", r.choiceLearning, selected: status == .some(.learning), target: SurahTarget.learning)
                option("checkmark.circle.fill", r.choiceKnown, selected: status == .some(.learned), target: SurahTarget.known)
            }
        }
        .padding(.top, QhSpacing.x1)
    }

    private func option(_ icon: String, _ label: String, selected: Bool, target: SurahTarget) -> some View {
        VStack(spacing: QhSpacing.x2) {
            Image(systemName: icon).font(.system(size: 28)).foregroundStyle(selected ? qh.colors.primary : qh.colors.inkSecondary)
                .scaleEffect(selected ? 1.12 : 1).qhAnimation(QhMotion.bouncy, value: selected)
            Text(label).qhText({ $0.label }, color: { selected ? $0.onPrimaryContainer : $0.inkSecondary }).multilineTextAlignment(.center)
        }
        .frame(maxWidth: .infinity).padding(.horizontal, QhSpacing.x2).padding(.vertical, QhSpacing.x4)
        .background(selected ? qh.colors.primaryContainer : qh.colors.surfaceMuted, in: qh.shapes.lgShape)
        .overlay { qh.shapes.lgShape.stroke(selected ? qh.colors.primary : qh.colors.hairline, lineWidth: selected ? 1.5 : 1) }
        .pressable(haptic: .segment, shape: qh.shapes.lgShape) { Track.tap("reader_choose"); choose(target) }
        .accessibilityLabel(label)
        .accessibilityAddTraits(selected ? [.isButton, .isSelected] : .isButton)
    }

    private func choose(_ target: SurahTarget) {
        let shared = SurahStatusChange.shared
        if shared.isNoop(current: current, target: target) { dismiss(); return }
        if shared.needsConfirmation(current: current, coveredAyahs: Int32(learnedAyahs), target: target) {
            withQhAnimation(QhMotion.snappy) { confirming = target }
        } else {
            onChoice(target); dismiss()
        }
    }

    private func removal(_ r: ReaderCopy, _ target: SurahTarget) -> some View {
        let lost = Int(SurahStatusChange.shared.lostAyahs(current: current, coveredAyahs: Int32(learnedAyahs), target: target))
        return VStack(alignment: .leading, spacing: QhSpacing.x3) {
            Text(r.removeLearned(count: Int32(lost))).qhText({ $0.title2 })
            Text(r.removeLearnedHint).qhText({ $0.body }, color: { $0.inkSecondary })
            QhButton(r.removeAction, variant: .danger, size: .m, fullWidth: true) { Track.tap("reader_remove_action"); onChoice(target); dismiss() }.padding(.top, QhSpacing.x1)
            QhButton(r.cancelAction, variant: .tonal, size: .m, fullWidth: true) { Track.tap("reader_cancel_action"); dismiss() }
        }
        .padding(.top, QhSpacing.x1)
    }
}

// MARK: - Go to

/// One row of the 114 surahs in the list of the "Go to" sheet.
struct GoToSurahRow: Identifiable {
    let number: Int
    let name: String
    let alternatives: [String]
    let arabic: String
    var id: Int { number }
}

/// "Go to" (U21): the surah field (tap: a searchable list of the 114) and the ayah field (digits only, limited to the ayah count, Arabic-Indic
/// digits become ASCII, "2:255" names the surah too) and the button. The rules are `GoToRules` of the shared layer.
struct GoToSheetContent: View {
    @Environment(\.qh) private var qh
    @Environment(\.dismiss) private var dismiss
    @Environment(Copy.self) private var copy
    let surahs: [GoToSurahRow]
    let currentSurah: Int
    let onGoTo: (Int, Int) -> Void

    @State private var surah: Int
    @State private var text = ""
    @State private var picking = false
    @State private var query = ""
    @FocusState private var focused: Bool

    init(surahs: [GoToSurahRow], currentSurah: Int, onGoTo: @escaping (Int, Int) -> Void) {
        self.surahs = surahs; self.currentSurah = currentSurah; self.onGoTo = onGoTo
        _surah = State(initialValue: currentSurah)
    }

    private var target: GoToTarget? { GoToRules.shared.resolve(surah: Int32(surah), text: text) }
    private var limit: Int { Int(GoToRules.shared.limit(surah: Int32(surah))) }

    var body: some View {
        let t = copy.goTo
        VStack(alignment: .leading, spacing: QhSpacing.x4) {
            if picking {
                pickerHeader(t)
                list(t)
            } else {
                Text(t.title).qhText({ $0.title1 }).accessibilityAddTraits(.isHeader)
                field(label: t.surah) {
                    HStack {
                        Text(row(surah)?.name ?? "\(surah)").qhText({ $0.title2 }).qhSingleLine()
                        Spacer(minLength: 0)
                        Image(systemName: "chevron.up.chevron.down").font(.system(size: 13, weight: .semibold)).foregroundStyle(qh.colors.inkTertiary)
                    }
                    .contentShape(Rectangle())
                    .onTapGesture { Track.tap("reader_focused"); focused = false; withQhAnimation(QhMotion.snappy) { picking = true } }
                    .accessibilityAddTraits(.isButton)
                }
                field(label: "\(t.ayah) \u{00B7} \(t.range(n: Int32(limit)))") {
                    TextField("", text: $text, prompt: Text("1"))
                        .keyboardType(.numbersAndPunctuation)
                        .focused($focused)
                        .font(.custom("Manrope-SemiBold", size: 17))
                        .onChange(of: text) { _, raw in
                            let clean = GoToRules.shared.sanitize(surah: Int32(surah), raw: raw)
                            if clean != raw { text = clean }
                            if let target = GoToRules.shared.resolve(surah: Int32(surah), text: clean), clean.contains(":") { surah = Int(target.surah) }
                        }
                        .onSubmit(go)
                        .submitLabel(.go)
                }
                QhButton(t.go, size: .l, fullWidth: true, action: { Track.tap("reader_go"); go() }).disabled(target == nil).padding(.top, QhSpacing.x2)
                Spacer(minLength: 0)
            }
        }
        .padding(.horizontal, QhSpacing.screen).padding(.top, QhSpacing.x5)
        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .topLeading)
        .qhSheetStyle([.medium, .large])
        .onAppear { DispatchQueue.main.asyncAfter(deadline: .now() + 0.4) { focused = true } }
    }

    private func go() {
        guard let target else { return }
        QhHaptics.shared.perform(.success)
        dismiss()
        DispatchQueue.main.asyncAfter(deadline: .now() + 0.32) { onGoTo(Int(target.surah), Int(target.ayah)) }
    }

    private func row(_ n: Int) -> GoToSurahRow? { surahs.first { $0.number == n } }

    private func field<Content: View>(label: String, @ViewBuilder content: () -> Content) -> some View {
        VStack(alignment: .leading, spacing: 6) {
            Text(label).qhText({ $0.overline }, color: { $0.inkTertiary })
            content().padding(.horizontal, QhSpacing.x4).frame(minHeight: 52).background(qh.colors.surfaceMuted, in: qh.shapes.mdShape)
        }
    }

    private func pickerHeader(_ t: GoToCopy) -> some View {
        VStack(alignment: .leading, spacing: QhSpacing.x3) {
            HStack(spacing: 0) {
                QhIconButton(icon: "chevron.backward", label: copy.reader.back, filled: false) { Track.tap("reader_back_2"); withQhAnimation(QhMotion.snappy) { picking = false } }.offset(x: -12)
                Text(t.chooseSurah).qhText({ $0.title1 })
            }
            QhSearchField(text: $query, placeholder: t.searchHint, clearLabel: t.clearSearch)
        }
    }

    private func list(_ t: GoToCopy) -> some View {
        let q = query.trimmingCharacters(in: .whitespaces).lowercased()
        let shown = q.isEmpty ? surahs : surahs.filter { s in
            "\(s.number)".hasPrefix(q) || s.name.lowercased().contains(q) || s.alternatives.contains { $0.lowercased().contains(q) } || s.arabic.contains(q)
        }
        return ScrollView {
            LazyVStack(spacing: 0) {
                if shown.isEmpty { Text(t.nothingFound).qhText({ $0.body }, color: { $0.inkSecondary }).padding(.top, QhSpacing.x6) }
                ForEach(shown) { s in
                    HStack(spacing: QhSpacing.x3) {
                        Text("\(s.number)").qhText({ $0.callout }, color: { $0.inkTertiary }).monospacedDigit().frame(width: 32, alignment: .leading)
                        Text(s.name).qhText({ $0.title2 }).qhSingleLine()
                        Spacer(minLength: 0)
                        Text(s.arabic).qhArabic(qh.type.quranInline(ReadingPrefs.shared.face, size: 20), color: qh.colors.inkSecondary).lineLimit(1)
                        if s.number == surah { Image(systemName: "checkmark").foregroundStyle(qh.colors.primary).fontWeight(.bold) }
                    }
                    .frame(minHeight: 52).contentShape(Rectangle())
                    .pressable(haptic: .segment) { Track.tap("reader_surah");
                        surah = s.number
                        text = GoToRules.shared.onSurahChanged(surah: Int32(s.number), text: text)
                        query = ""
                        withQhAnimation(QhMotion.snappy) { picking = false }
                    }
                }
            }
        }
    }
}

// MARK: - Appearance ("Aa")

struct AppearanceSheetContent: View {
    @Environment(\.qh) private var qh
    @Environment(Copy.self) private var copy
    @Environment(Router.self) private var router
    @Environment(AppEnvironment.self) private var env
    let model: ReaderModel
    let previewIndex: Int
    /// The chosen view, handed over once by «Готово»; the host turns «Страницы» into the trip to the mushaf.
    let onView: (ReaderView) -> Void
    let onOneByOne: () -> Void

    /// The main page is what the mockup shows; «Шрифт и тема» opens the page with everything else of the sheet.
    @State private var morePage = false
    @State private var slider: Double = Double(ReadingPrefs.shared.size)
    @State private var translationSlider: Double = Double(ReadingPrefs.shared.translationSize)
    /// The view picked in the sheet; nothing is written until «Готово» (nil = the view the reader shows now).
    @State private var draftView: ReaderView?
    @State private var tafsirLegend = false
    @State private var translationSheet = false
    /// «Текст и шрифт» opens over the reader, so the person comes back to the same ayah (a deep link would reset the stacks).
    @State private var textAndFont = false
    @Environment(\.dismiss) private var dismiss

    var body: some View {
        let r = copy.reader
        let prefs = ReadingPrefs.shared
        let view = draftView ?? model.view.value
        let showTranslation = view.showsTranslation
        ScrollView {
            VStack(alignment: .leading, spacing: QhSpacing.x4) {
                if !morePage {
                    mainPage(view: view, showTranslation: showTranslation, prefs: prefs)
                } else {
                    morePageContent(r, prefs, showTranslation: showTranslation)
                }
            }
            .padding(.horizontal, QhSpacing.screen).padding(.top, QhSpacing.x4).padding(.bottom, QhSpacing.x8)
        }
        .safeAreaInset(edge: .bottom, spacing: 0) {
            QhButton(copy.s7Settings.native.done, fullWidth: true) { Track.tap("reader_done"); apply(view) }
                .padding(.horizontal, QhSpacing.screen).padding(.top, QhSpacing.x2).padding(.bottom, QhSpacing.x3)
                .background(qh.colors.surface)
        }
        // One fixed height that holds every control, so the sheet never jumps when the draft changes; a swipe down discards it.
        .qhSheetStyle([.fraction(0.92)])
        .sheet(isPresented: $textAndFont, onDismiss: {
            slider = Double(ReadingPrefs.shared.size)
            translationSlider = Double(ReadingPrefs.shared.translationSize)
        }) {
            NavigationStack {
                TextSizeScreen().toolbar {
                    ToolbarItem(placement: .confirmationAction) {
                        Button(copy.s7Settings.native.done) { Track.tap("reader_done_2"); textAndFont = false }.fontWeight(.semibold)
                    }
                }
            }
        }
    }

    /// «Готово»: the draft is written once. «Страницы» leaves for the mushaf only after the sheet is gone (a push over a leaving sheet is lost).
    private func apply(_ view: ReaderView) {
        let prefs = ReadingPrefs.shared
        prefs.setSize(Int(slider.rounded()))
        prefs.setTranslationSize(Int(translationSlider.rounded()))
        let open = onView
        if view == .pages {
            dismiss()
            DispatchQueue.main.asyncAfter(deadline: .now() + 0.45) { open(.pages) }
        } else {
            if view != model.view.value { open(view) }
            dismiss()
        }
    }

    // MARK: Main page (the mockup ReaderAa)

    @ViewBuilder private func mainPage(view: ReaderView, showTranslation: Bool, prefs: ReadingPrefs) -> some View {
        let aa = copy.readerAa
        ZStack {
            Text(aa.title).qhText({ $0.title1 }).accessibilityAddTraits(.isHeader)
            HStack {
                Spacer(minLength: 0)
                Button { Track.tap("reader_close"); dismiss() } label: {
                    Image(systemName: "xmark").qhIcon(15, weight: .semibold).foregroundStyle(qh.colors.ink)
                        .frame(width: QhSpacing.minTouch, height: QhSpacing.minTouch)
                        .qhGlass(in: Circle(), interactive: true)
                }
                .buttonStyle(.plain)
                .accessibilityLabel(aa.close)
            }
        }
        ReaderViewTiles(selection: view, oneByOneLabel: aa.oneByOneRow, onView: { Track.tap("reader_view"); draftView = $0 }, onOneByOne: onOneByOne)
        // Both rows always stay (no jump); one that does not apply to the draft view is dimmed and locked.
        VStack(spacing: QhSpacing.x2) {
            sizeRow(label: aa.arabicShort, description: copy.reading.arabicSize, value: Int(slider.rounded()),
                    binding: $slider, range: Double(ReadingPrefs.minSize)...Double(ReadingPrefs.maxSize))
                .disabled(view == .pages).opacity(view == .pages ? 0.4 : 1)
            sizeRow(label: aa.translationShort, description: copy.reading.translationSize, value: Int(translationSlider.rounded()),
                    binding: $translationSlider, range: Double(ReadingPrefs.minTranslationSize)...Double(ReadingPrefs.maxTranslationSize))
                .disabled(!showTranslation).opacity(showTranslation ? 1 : 0.4)
        }
        preview(view, size: Int(slider.rounded()), translationSize: Int(translationSlider.rounded()))
        Button { Track.tap("reader_more_page"); QhHaptics.shared.perform(.tick); morePage = true } label: {
            HStack {
                Text(aa.fontAndTheme).qhText({ $0.body })
                Spacer(minLength: 0)
                Image(systemName: "chevron.forward").font(.system(size: 14, weight: .semibold)).foregroundStyle(qh.colors.inkTertiary)
                    .accessibilityHidden(true)
            }
            .padding(.horizontal, QhSpacing.x1)
            .frame(maxWidth: .infinity, minHeight: 48, alignment: .leading)
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .accessibilityAddTraits(.isButton)
    }

    /// "Арабский  ——o——  24": a label, the slider (it carries its own spoken name) and the number.
    private func sizeRow(label: String, description: String, value: Int, binding: Binding<Double>, range: ClosedRange<Double>) -> some View {
        HStack(spacing: QhSpacing.x2) {
            Text(label).qhText({ $0.body }).frame(minWidth: 76, alignment: .leading).fixedSize(horizontal: true, vertical: false)
            QhSlider(value: Track.bind(binding, "reader_binding"), range: range, step: 1).accessibilityLabel(description)
            AnimatedCounter(value: value, style: { $0.title2 }, color: qh.colors.ink).frame(minWidth: 30, alignment: .trailing)
        }
    }

    // MARK: Second page: font, translation edition, highlights, theme

    @ViewBuilder private func morePageContent(_ r: ReaderCopy, _ prefs: ReadingPrefs, showTranslation: Bool) -> some View {
        let aa = copy.readerAa
        HStack(spacing: QhSpacing.x2) {
            Button { Track.tap("reader_more_page_2"); QhHaptics.shared.perform(.tick); morePage = false } label: {
                Image(systemName: "chevron.backward").qhIcon(17, weight: .semibold).foregroundStyle(qh.colors.ink)
                    .frame(width: QhSpacing.minTouch, height: QhSpacing.minTouch)
                    .qhGlass(in: Circle(), interactive: true)
            }
            .buttonStyle(.plain)
            .accessibilityLabel(r.back)
            Text(aa.fontAndTheme).qhText({ $0.title1 }).accessibilityAddTraits(.isHeader)
            Spacer(minLength: 0)
        }
        VStack(alignment: .leading, spacing: QhSpacing.x2) {
            QhSectionHeader(r.fontStyle)
            FontCarousel()
        }
        if showTranslation {
            QhCard(padding: 0) { TranslationEditionRow() }
        }
        QhCard(padding: 0) {
            QhNavRow(title: copy.reading.fontLink, icon: "textformat.size") { Track.tap("reader_font_link"); textAndFont = true }
        }
        advanced(r, prefs)
        VStack(alignment: .leading, spacing: QhSpacing.x2) {
            QhSectionHeader(r.theme)
            QhSegmentedControl(options: [copy.settingsCopy.themeLight, copy.settingsCopy.themeDark, copy.settingsCopy.themeSystem],
                               selection: Track.bind(Binding(get: { themeIndex }, set: { setTheme($0) }), "reader_binding_2"))
        }
        marksLegend
    }

    private var themeIndex: Int {
        switch env.theme.mode { case .light: return 0; case .dark: return 1; case .system: return 2 }
    }

    private func setTheme(_ i: Int) { env.setThemeMode(i == 0 ? .light : (i == 1 ? .dark : .system)) }

    /// A short preview of the draft: one line of the ayah at the draft Arabic size, one line of its translation at the draft translation size;
    /// a line the draft view does not show is left out, «Страницы» shows a page glyph. The height is reserved, so the sheet does not jump.
    private func preview(_ view: ReaderView, size: Int, translationSize: Int) -> some View {
        let display = model.displays.indices.contains(previewIndex) ? model.displays[previewIndex] : nil
        let face = ReadingPrefs.shared.face
        // One line of the Arabic: a longer ayah is cut at the first line and fades out; the reader behind the sheet shows all of it.
        let cap = CGFloat(size) * face.readingLineFactor
        return VStack(alignment: .leading, spacing: QhSpacing.x1) {
            if view == .pages {
                Image(systemName: "book.pages").font(.system(size: 34, weight: .regular)).foregroundStyle(qh.colors.primary)
                    .frame(maxWidth: .infinity, alignment: .center).accessibilityHidden(true)
            } else {
                if view.showsArabic {
                    Group {
                        if let display {
                            QuranText(ayah: display, face: face, readingSize: CGFloat(size), showTajweed: ReadingPrefs.shared.tajweed)
                                .allowsHitTesting(false)
                        } else {
                            Text(QuranDisplay.bismillahText).qhArabic(qh.type.quranBody(face, size: CGFloat(size)), color: qh.colors.ink)
                        }
                    }
                    .fixedSize(horizontal: false, vertical: true)
                    .frame(maxWidth: .infinity, maxHeight: cap, alignment: .top)
                    .clipped()
                    .mask {
                        LinearGradient(stops: [.init(color: .black, location: 0.85), .init(color: .black.opacity(0), location: 1)],
                                       startPoint: .leading, endPoint: .trailing)
                    }
                }
                if view.showsTranslation, model.ayahs.indices.contains(previewIndex), let text = model.translation(model.ayahs[previewIndex]), !text.isEmpty {
                    Text(plain(text)).qhText({ $0.body.sized(CGFloat(translationSize)) }, color: { $0.inkSecondary })
                        .lineLimit(1).allowsHitTesting(false)
                        .translationAlignment(text)
                }
            }
        }
        .accessibilityElement(children: .combine)
        .padding(.horizontal, QhSpacing.card).padding(.vertical, QhSpacing.x3)
        .frame(maxWidth: .infinity, minHeight: 132, alignment: view == .pages ? .center : .topLeading)
        .background(qh.colors.surfaceMuted, in: qh.shapes.mdShape)
        .animation(nil, value: size)
        .animation(nil, value: translationSize)
        .animation(nil, value: view)
    }

    /// The translation without its footnote markers (the preview is one quiet line).
    private func plain(_ text: String) -> String {
        guard text.contains("[") else { return text }
        return TranslationFootnotes.shared.split(text: text).compactMap { ($0 as? TranslationSegmentPlain)?.text }.joined()
    }

    @ViewBuilder private func advanced(_ r: ReaderCopy, _ prefs: ReadingPrefs) -> some View {
        QhCard(padding: 0) {
            QhSwitchRow(title: r.highlightWords, isOn: Track.bind(Binding(get: { prefs.highlightWords }, set: { prefs.setHighlightWords($0) }), "reader_highlight_words"))
            QhRowDivider(startIndent: QhSpacing.card)
            TajweedSettingsRows()
            QhRowDivider(startIndent: QhSpacing.card)
            // Word meanings come from the Quran Foundation API: without its credentials (licensed release build) the row is not offered.
            if IosSources.shared.wordMeaningsAvailable {
                QhSwitchRow(title: copy.tafsir.wordsSwitchTitle, isOn: Track.bind(Binding(get: { prefs.wordMeanings }, set: { prefs.setWordMeanings($0) }), "reader_words_switch_title"),
                            description: copy.tafsir.wordsSwitchHint)
                QhRowDivider(startIndent: QhSpacing.card)
            }
            QhSwitchRow(title: copy.similar.switchTitle, isOn: Track.bind(Binding(get: { prefs.similarMarks }, set: { prefs.setSimilarMarks($0) }), "reader_switch_title"),
                        description: copy.similar.switchHint)
            QhRowDivider(startIndent: QhSpacing.card)
            QhSwitchRow(title: r.keepScreenOn, isOn: Track.bind(Binding(get: { prefs.keepScreenOn }, set: { prefs.setKeepScreenOn($0) }), "reader_keep_screen_on"))
        }
    }

    private var marksLegend: some View {
        let t = copy.goTo
        return VStack(alignment: .leading, spacing: QhSpacing.x2) {
            QhSectionHeader(t.legendTitle)
            legendRow(t.legendHard) { Circle().fill(qh.colors.due).frame(width: 10, height: 10) }
            legendRow(t.legendSimilar) { SimilarRings(size: 22) }
            legendRow(t.legendNote) { Image(systemName: "note.text").font(.system(size: 15, weight: .semibold)).foregroundStyle(qh.colors.gold) }
        }
    }

    private func legendRow<Mark: View>(_ text: String, @ViewBuilder mark: () -> Mark) -> some View {
        HStack(spacing: QhSpacing.x2) {
            mark().frame(width: 36)
            Text(text).qhText({ $0.body }, color: { $0.inkSecondary })
        }
        .accessibilityElement(children: .combine)
    }
}

/// Seven cards, each with the Bismillah in its own font; the chosen one is raised. Snaps to a card.
struct FontCarousel: View {
    @Environment(\.qh) private var qh
    @Environment(Copy.self) private var copy
    @State private var scrolled: String?

    var body: some View {
        let current = ReadingPrefs.shared.style
        ScrollViewReader { proxy in
            ScrollView(.horizontal, showsIndicators: false) {
                LazyHStack(spacing: QhSpacing.x3) {
                    ForEach(ReadingFontStyle.allCases, id: \.storageValue) { style in
                        card(style, selected: style == current).id(style.storageValue)
                    }
                }
                .scrollTargetLayout()
                .padding(.vertical, QhSpacing.x2)
            }
            .scrollTargetBehavior(.viewAligned)
            .scrollClipDisabled()
            .onAppear { proxy.scrollTo(current.storageValue, anchor: .center) }
        }
    }

    private func card(_ style: ReadingFontStyle, selected: Bool) -> some View {
        let face = ReadingPrefs.face(of: style)
        return VStack(spacing: QhSpacing.x1) {
            Text("\u{0628}\u{0650}\u{0633}\u{0652}\u{0645}\u{0650} \u{0671}\u{0644}\u{0644}\u{0651}\u{064E}\u{0647}\u{0650}")
                .qhArabic(qh.type.quranInline(face, size: 22), color: qh.colors.ink).lineLimit(1).frame(maxWidth: .infinity)
            Text(label(style)).qhText({ $0.label }, color: { selected ? $0.onPrimaryContainer : $0.inkSecondary }).lineLimit(1)
        }
        .padding(.horizontal, QhSpacing.x3).padding(.vertical, QhSpacing.x3)
        .frame(width: 132)
        .background(selected ? qh.colors.primaryContainer : qh.colors.readerBg, in: qh.shapes.lgShape)
        .overlay { qh.shapes.lgShape.stroke(selected ? qh.colors.primary : qh.colors.hairline, lineWidth: selected ? 1.5 : 1) }
        .scaleEffect(selected ? 1.05 : 1)
        .qhAnimation(QhMotion.snappy, value: selected)
        .pressable(haptic: .segment, shape: qh.shapes.lgShape) { Track.tap("reader_tap"); if !selected { ReadingPrefs.shared.setStyle(style) } }
        .accessibilityLabel(label(style))
        .accessibilityAddTraits(selected ? [.isButton, .isSelected] : .isButton)
    }

    /// The same short names as «Текст и шрифт» (one name per face, short enough never to be cut: «Медина (Mu…» was).
    private func label(_ style: ReadingFontStyle) -> String {
        if let choice = ReadingFontChoice.all.first(where: { $0.storage == style.storageValue }) { return choice.name }
        return style.label(strings: AppStringsKt.stringsFor(language: copy.language))
    }
}

/// A size slider with a visible «−» and «+» on its sides (a slider alone is hard to hit exactly; the buttons step by one).
struct SizeStepper: View {
    @Environment(\.qh) private var qh
    @Binding var value: Double
    let range: ClosedRange<Double>
    let smaller: String
    let larger: String

    var body: some View {
        HStack(spacing: QhSpacing.x2) {
            stepButton("minus", label: smaller, delta: -1)
            QhSlider(value: Track.bind($value, "reader_value"), range: range, step: 1)
            stepButton("plus", label: larger, delta: 1)
        }
    }

    private func stepButton(_ icon: String, label: String, delta: Double) -> some View {
        let next = min(max(value + delta, range.lowerBound), range.upperBound)
        return Button { Track.tap("reader_value_2");
            QhHaptics.shared.perform(.step)
            value = next
        } label: {
            Image(systemName: icon).qhIcon(17, weight: .semibold).foregroundStyle(qh.colors.primary)
                .frame(width: QhSpacing.minTouch, height: QhSpacing.minTouch)
                .background(qh.colors.primaryContainer, in: Circle())
        }
        .buttonStyle(.plain)
        .disabled(next == value)
        .accessibilityLabel(label)
    }
}

/// The «Похожие» row's tile: the two rings drawn white on the same filled tile as `QhIconTile`, so the row lines up with its neighbours.
private struct SimilarIconTile: View {
    @Environment(\.qh) private var qh
    @ScaledMetric(relativeTo: .body) private var side: CGFloat = 28

    var body: some View {
        SimilarRings(size: side * 0.6, color: qh.isDark ? Color.black.opacity(0.75) : Color.white)
            .frame(width: side, height: side)
            .background(qh.colors.primary, in: RoundedRectangle(cornerRadius: side * 0.23, style: .continuous))
            .accessibilityHidden(true)
    }
}
