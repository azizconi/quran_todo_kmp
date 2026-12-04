import ComposeApp
import SwiftUI

/// One ayah of the page in view, with the Arabic words the page shows for it (empty when the text is not read yet).
struct MushafPaneAyah: Identifiable, Equatable {
    let ref: AyahRef
    let words: [String]
    var id: AyahRef { ref }
}

/// The pane beside (or under) the page in the mode «Страница и смыслы»: «Перевод / Тафсир / Слова» for the ayahs of the page in view. The
/// ayah that sounds, else the picked one, is marked here and on the page; a tap here picks it on the page too. The texts come from the
/// same sources as the ayah sheet, the tafsir screen and the word popup: nothing is written here.
struct MushafMeaningsPane: View {
    @Environment(\.qh) private var qh
    @Environment(Copy.self) private var copy
    let model: MushafModel
    let page: Int
    let selected: AyahRef?
    let playing: AyahRef?
    let onSelect: (AyahRef) -> Void

    @AppStorage("mushafPaneTab") private var tab = 0
    @State private var ayahs: [MushafPaneAyah] = []

    private var focus: AyahRef? { playing ?? selected }
    private var textReady: Bool { model.textPages.value.contains(KotlinInt(int: Int32(page))) }

    var body: some View {
        let t = MushafModeCopy.of(copy.language)
        VStack(spacing: 0) {
            QhSegmentedControl(options: [t.translation, t.tafsir, t.words], selection: $tab)
                .padding(.horizontal, QhSpacing.x4).padding(.vertical, QhSpacing.x2)
            Group {
                switch tab {
                case 1: MushafTafsirPane(ref: focus ?? ayahs.first?.ref, hint: t.pickAyah)
                case 2: list { ayah in MushafWordsRow(ayah: ayah) }
                default: list { ayah in MushafTranslationRow(ayah: ayah) }
                }
            }
            .frame(maxHeight: .infinity)
        }
        .task(id: "\(page)-\(textReady)") { ayahs = await Self.load(page: page, model: model) }
    }

    private func list<Row: View>(@ViewBuilder row: @escaping (MushafPaneAyah) -> Row) -> some View {
        ScrollViewReader { proxy in
            ScrollView {
                LazyVStack(spacing: 0) {
                    ForEach(ayahs) { ayah in
                        let marked = ayah.ref == focus
                        Button { Track.tap("mushaf_pane_ayah"); onSelect(ayah.ref) } label: {
                            HStack(alignment: .top, spacing: QhSpacing.x3) {
                                Text("\(ayah.ref.ayah)").qhText({ $0.label }, color: { marked ? $0.primary : $0.inkSecondary }).monospacedDigit()
                                    .frame(minWidth: 28, minHeight: 28)
                                    .background(marked ? qh.colors.primaryContainer : qh.colors.surfaceMuted, in: Circle())
                                row(ayah)
                            }
                            .padding(.horizontal, QhSpacing.x4).padding(.vertical, QhSpacing.x3)
                            .frame(maxWidth: .infinity, minHeight: QhSpacing.minTouch, alignment: .leading)
                            .background(marked ? qh.colors.primaryContainer.opacity(0.55) : Color.clear)
                            .contentShape(Rectangle())
                        }
                        .buttonStyle(.plain)
                        .accessibilityAddTraits(marked ? .isSelected : [])
                        .id(ayah.ref)
                    }
                }
                .qhReadableWidth(QhAdaptive.reading)
            }
            .onChange(of: focus) { _, now in
                guard let now, ayahs.contains(where: { $0.ref == now }) else { return }
                withAnimation(.smooth(duration: 0.3)) { proxy.scrollTo(now, anchor: .center) }
            }
        }
    }

    /// The ayahs of the page, each once, with the words the page draws for it.
    private static func load(page: Int, model: MushafModel) async -> [MushafPaneAyah] {
        guard let data = await MushafPageService.shared.load(page) else { return [] }
        let words = await MainActor.run { model.vm.wordTexts(page: data.page) }
        return data.page.ayahs.map { key in
            let ref = AyahRef(key)
            return MushafPaneAyah(ref: ref, words: words[key] ?? [])
        }
    }
}

/// The translation of one ayah, from the edition chosen for the language of the app (what the ayah sheet shows).
private struct MushafTranslationRow: View {
    @Environment(\.qh) private var qh
    let ayah: MushafPaneAyah
    @State private var box = LazyModelBox<AyahSheetStateModel>()

    private var model: AyahSheetStateModel {
        if let made = box.value { return made }
        let made = AyahSheetStateModel(surah: ayah.ref.surah, ayah: ayah.ref.ayah)
        box.value = made
        return made
    }

    var body: some View {
        let ui = model.ui.value
        Group {
            if let text = ui.translation, !text.isEmpty {
                Text(text).qhText({ $0.body }).translationAlignment(text)
            } else if ui.loaded {
                Text("—").qhText({ $0.body }, color: { $0.inkTertiary }).frame(maxWidth: .infinity, alignment: .leading)
            } else {
                ProgressView().controlSize(.small).frame(maxWidth: .infinity, alignment: .leading)
            }
        }
    }
}

/// The words of one ayah, each with its meaning (the data of the word popup of the reader).
private struct MushafWordsRow: View {
    @Environment(\.qh) private var qh
    let ayah: MushafPaneAyah
    @State private var chapter: WordMeaningsChapter?
    @State private var tried = false

    var body: some View {
        let prefs = ReadingPrefs.shared
        let face = prefs.face
        Group {
            if ayah.words.isEmpty {
                Text("—").qhText({ $0.body }, color: { $0.inkTertiary }).frame(maxWidth: .infinity, alignment: .leading)
            } else {
                WordFlowLayout(lineHeight: 72, spacing: QhSpacing.x3) {
                    ForEach(Array(ayah.words.enumerated()), id: \.offset) { index, word in
                        VStack(spacing: 2) {
                            Text(QuranGlyphs.prepare(word, face: face)).qhArabic(qh.type.quranBody(face, size: 24), color: qh.colors.ink)
                            if let meaning = meaning(index) {
                                Text(meaning).qhText({ $0.label }, color: { $0.inkSecondary }).lineLimit(2).multilineTextAlignment(.center)
                                    .frame(maxWidth: 96)
                            }
                        }
                    }
                }
                .environment(\.layoutDirection, .rightToLeft)
                .frame(maxWidth: .infinity)
            }
        }
        .task(id: ayah.ref.surah) {
            if let local = WordMeaningsService.shared.local(ayah.ref.surah) { chapter = local; return }
            chapter = await WordMeaningsService.shared.load(ayah.ref.surah)
            tried = true
        }
    }

    private func meaning(_ index: Int) -> String? {
        guard let chapter else { return nil }
        if case .found(let found) = onEnum(of: chapter.lookup(ayah: Int32(ayah.ref.ayah), index: Int32(index), wordCount: Int32(ayah.words.count))) {
            return found.meaning.text
        }
        return nil
    }
}

/// The commentary of one ayah in the pane: the sources as chips, then the text (the tafsir screen's model and blocks).
private struct MushafTafsirPane: View {
    let ref: AyahRef?
    let hint: String

    var body: some View {
        if let ref {
            MushafTafsirBody(ref: ref).id(ref)
        } else {
            Text(hint).qhText({ $0.callout }, color: { $0.inkSecondary }).frame(maxWidth: .infinity, maxHeight: .infinity)
        }
    }
}

private struct MushafTafsirBody: View {
    @Environment(\.qh) private var qh
    @Environment(Copy.self) private var copy
    @Environment(AppEnvironment.self) private var env
    let ref: AyahRef
    @State private var box = LazyModelBox<TafsirModel>()

    private var model: TafsirModel {
        if let made = box.value { return made }
        let made = TafsirModel(route: .tafsir(surah: ref.surah, ayah: ref.ayah, tafsirId: nil))
        box.value = made
        return made
    }

    var body: some View {
        let model = model
        let t = copy.tafsir
        let source = model.source.value
        let page = model.page.value
        let bodySize = min(max(CGFloat(ReadingPrefs.shared.size) * 0.62, 15), 24)
        ScrollView {
            VStack(alignment: .leading, spacing: QhSpacing.x3) {
                ScrollView(.horizontal, showsIndicators: false) {
                    HStack(spacing: QhSpacing.x2) {
                        ForEach(TafsirSource.companion.chipsFor(language: copy.language), id: \.key) { entry in
                            QhChip(label: t.chip(source: entry), selected: entry == source) { Track.tap("mushaf_pane_tafsir_select"); model.vm.select(next: entry) }
                        }
                    }
                }
                switch onEnum(of: model.load.value) {
                case .loading:
                    ProgressView().controlSize(.small).frame(maxWidth: .infinity)
                case .missing:
                    QhStateView(screen: .tafsir, kind: .offline, onAction: { Track.tap("mushaf_pane_tafsir_retry"); model.vm.retry() })
                case .ready:
                    if let passage = page?.passage {
                        TafsirBlocks(text: passage.text, bodySize: bodySize, arabicSource: source == TafsirSource.muyassar)
                            .id("\(source.key)-\(passage.first)")
                    } else if page != nil {
                        Text(copy.state.tafsirEmpty(name: t.chip(source: source))).qhText({ $0.callout }, color: { $0.inkSecondary })
                    }
                }
            }
            .padding(.horizontal, QhSpacing.x4).padding(.vertical, QhSpacing.x2)
            .qhReadableWidth(QhAdaptive.reading)
        }
        .task(id: copy.language.name) { model.vm.onLanguage(next: copy.language) }
    }
}
