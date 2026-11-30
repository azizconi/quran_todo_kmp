import ComposeApp
import SwiftUI

// MARK: - Shared pieces

/// A scrolling column of one step with its title and subtitle.
struct StepColumn<Content: View>: View {
    let title: String
    let subtitle: String
    @ViewBuilder var content: () -> Content
    @Environment(\.qh) private var qh

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: QhSpacing.x3) {
                VStack(alignment: .leading, spacing: QhSpacing.x2) {
                    Text(title).qhText({ $0.headline }).accessibilityAddTraits(.isHeader)
                    if !subtitle.isEmpty { Text(subtitle).qhText({ $0.body }, color: { $0.inkSecondary }) }
                }
                .padding(.bottom, QhSpacing.x2)
                content()
            }
            .padding(.horizontal, QhSpacing.screen)
            .padding(.top, QhSpacing.x2).padding(.bottom, QhSpacing.x4)
            .frame(maxWidth: .infinity, alignment: .leading)
        }
        .scrollIndicators(.hidden)
    }
}

/// A chip with a remove button.
struct RemovableChip: View {
    @Environment(\.qh) private var qh
    let label: String
    let removeLabel: String
    let onRemove: () -> Void

    var body: some View {
        HStack(spacing: 6) {
            Text(label).qhText({ $0.label }, color: { $0.onPrimaryContainer }).lineLimit(2).fixedSize(horizontal: false, vertical: true)
            Image(systemName: "xmark").font(.system(size: 10, weight: .bold)).foregroundStyle(qh.colors.onPrimaryContainer)
        }
        .padding(.horizontal, 12)
        .frame(minHeight: 36)
        .background(qh.colors.primaryContainer, in: qh.shapes.full)
        .padding(.vertical, 6)
        .pressable(haptic: .segment, shape: Capsule(), highlight: false, action: onRemove)
        .accessibilityLabel(removeLabel)
    }
}

// MARK: - Step 1: language and text

struct LanguageStep: View {
    let language: AppLanguage
    let onSelect: (AppLanguage) -> Void
    @Environment(Copy.self) private var copy
    @Environment(\.qh) private var qh

    /// The phone's language first, then Русский and Тоҷикӣ, then the rest.
    private static var order: [AppLanguage] {
        var result: [AppLanguage] = []
        let code = Locale.preferredLanguages.first.flatMap { Locale(identifier: $0).language.languageCode?.identifier }
        var device: AppLanguage?
        switch code {
        case "ru": device = .ru
        case "tg": device = .tg
        case "uz": device = .uz
        case "tr": device = .tr
        case "en": device = .en
        default: device = nil
        }
        for option in [device, .ru, .tg, .en, .uz, .tr] {
            if let option, !result.contains(option) { result.append(option) }
        }
        return result
    }

    var body: some View {
        let c = copy.onboarding
        ScrollViewReader { proxy in
        ScrollView {
            VStack(spacing: 0) {
                ZStack {
                    ArabesqueLattice(alpha: 0.09)
                    LinearGradient(stops: [.init(color: qh.colors.bg, location: 0), .init(color: .clear, location: 0.35),
                                           .init(color: .clear, location: 0.65), .init(color: qh.colors.bg, location: 1)],
                                   startPoint: .top, endPoint: .bottom)
                    VStack(spacing: QhSpacing.x2) {
                        CalligraphyText(Calligraphy.bismillah, size: 84, revealDuration: 1.6)
                            .frame(height: 100)
                        Text("Quran Hifz").qhText({ $0.display }).accessibilityAddTraits(.isHeader)
                        Text(c.welcomeSubtitle).qhText({ $0.body }, color: { $0.inkSecondary }).multilineTextAlignment(.center)
                            .contentTransition(.opacity)
                    }
                    .padding(.horizontal, QhSpacing.screen).padding(.vertical, QhSpacing.x4)
                }
                .clipped()
                .padding(.bottom, QhSpacing.x2)

                QhSectionHeader(c.chooseLanguage).padding(.horizontal, QhSpacing.screen)
                Text(c.chooseLanguageHint).qhText({ $0.callout }, color: { $0.inkSecondary }).multilineTextAlignment(.center)
                    .padding(.horizontal, QhSpacing.screen).padding(.vertical, QhSpacing.x3)
                VStack(spacing: QhSpacing.x2) {
                    ForEach(Self.order, id: \.self) { option in
                        LanguageCard(language: option, selected: option == language) {
                            onSelect(option)
                            reveal(proxy)
                        }
                    }
                }
                .padding(.horizontal, QhSpacing.screen).padding(.bottom, QhSpacing.x4)

                TranslationOfferRow(language: language)
                    .padding(.horizontal, QhSpacing.screen).padding(.bottom, QhSpacing.x4)

                TextSizeBlock(language: language, onChoose: { reveal(proxy) })
                    .padding(.horizontal, QhSpacing.screen).padding(.bottom, QhSpacing.x4)
                    .id(Self.textSizeID)
            }
        }
        .scrollIndicators(.hidden)
        .qhAnimation(QhMotion.medium.asEaseInOut, value: language)
        }
    }

    private static let textSizeID = "onboarding.textSize"

    /// After a language is picked the size block (below the five cards, off screen on a phone) scrolls into view; after a size is picked
    /// it scrolls again, because the larger text pushes the buttons the person just tapped below the edge. The short wait lets the new
    /// text size lay out first.
    private func reveal(_ proxy: ScrollViewProxy) {
        Task { @MainActor in
            try? await Task.sleep(for: .milliseconds(180))
            withQhAnimation(QhMotion.gentle) { proxy.scrollTo(Self.textSizeID, anchor: .bottom) }
        }
    }
}

/// «Размер текста»: a live ayah (1:2 with its translation in the language above) over three big buttons («Обычный», «Крупный», «Очень
/// крупный», the shared `TextPresets`). A tap sets the text step of the app and both reading sizes at once, so the ayah changes under the finger.
private struct TextSizeBlock: View {
    @Environment(Copy.self) private var copy
    @Environment(\.qh) private var qh
    @Environment(\.dynamicTypeSize) private var dynamicType
    let language: AppLanguage
    var onChoose: () -> Void = {}
    @State private var translation: String?
    @State private var chosen: TextPresetId?
    private var reading: ReadingPrefs { ReadingPrefs.shared }

    var body: some View {
        let c = copy.onboarding
        let f = copy.s7Settings.form
        let edition = TranslationChoiceModel.shared.edition(for: language)
        VStack(spacing: QhSpacing.x3) {
            QhSectionHeader(c.textTitle)
            Text(c.textHint).qhText({ $0.callout }, color: { $0.inkSecondary }).multilineTextAlignment(.center)
            ReadingPreview(uiSample: f.previewUiSample, arabic: ReadingPreviewSource.shared.ARABIC, face: reading.face,
                           arabicSize: CGFloat(reading.size), translation: translation, translationSize: CGFloat(reading.translationSize))
            // In a row while every full word fits on one line; otherwise one under another (never cut).
            ViewThatFits(in: .horizontal) {
                HStack(spacing: QhSpacing.x2) { presetButtons(f, row: true) }
                VStack(spacing: QhSpacing.x2) { presetButtons(f, row: false) }
            }
        }
        .onAppear {
            let step = Int32(truncating: IosUi.shared.uiPrefs.uiTextStep.value)
            chosen = TextPresets.shared.match(uiStep: step, arabic: Int32(reading.size), translation: Int32(reading.translationSize))?.id
        }
        .task(id: edition.key) {
            translation = try? await ReadingPreviewSource.shared.translation(language: language)
        }
    }

    @ViewBuilder
    private func presetButtons(_ f: SettingsFormCopy, row: Bool) -> some View {
                ForEach(TextPresets.shared.all, id: \.id) { preset in
                    let selected = chosen == preset.id
                    Button {
                        QhHaptics.shared.perform(.segment)
                        IosUi.shared.uiPrefs.setUiTextStep(value: Int32(preset.uiStep))
                        reading.setSize(Int(preset.arabic))
                        reading.setTranslationSize(Int(preset.translation))
                        chosen = preset.id
                        onChoose()
                    } label: {
                        Text(f.presetName(id: preset.id))
                            .qhText({ $0.title2 }, color: { selected ? $0.onPrimary : $0.ink })
                            .multilineTextAlignment(.center)
                            .fixedSize(horizontal: row, vertical: true)
                            .frame(maxWidth: .infinity, minHeight: 56)
                            .padding(.horizontal, QhSpacing.x2)
                            .background(selected ? qh.colors.primary : qh.colors.primaryContainer,
                                        in: RoundedRectangle(cornerRadius: 14, style: .continuous))
                    }
                    .buttonStyle(.borderless)
                    .accessibilityAddTraits(selected ? [.isButton, .isSelected] : .isButton)
                }
    }
}

private extension Double {
    var asEaseInOut: Animation { .easeInOut(duration: self) }
}

struct LanguageCard: View {
    @Environment(\.qh) private var qh
    let language: AppLanguage
    let selected: Bool
    let action: () -> Void
    /// The badge grows with Dynamic Type so the monogram is never cut to «…».
    @ScaledMetric(relativeTo: .title2) private var badge: CGFloat = 40

    private var nativeName: String {
        switch language {
        case .ru: return "Русский"
        case .en: return "English"
        case .tg: return "Тоҷикӣ"
        case .uz: return "O‘zbek"
        case .tr: return "Türkçe"
        }
    }
    private var monogram: String {
        switch language {
        case .ru: return "Ру"
        case .en: return "En"
        case .tg: return "Тҷ"
        case .uz: return "Uz"
        case .tr: return "Tr"
        }
    }

    var body: some View {
        let shape = qh.shapes.mdShape
        HStack(spacing: QhSpacing.x3) {
            Text(monogram).qhText({ $0.label.weight("Bold") }, color: { selected ? $0.onPrimary : $0.inkSecondary })
                .lineLimit(1).minimumScaleFactor(0.5)
                .frame(width: badge, height: badge)
                .background(selected ? qh.colors.primary : qh.colors.surfaceMuted, in: Circle())
            Text(nativeName).qhText({ $0.title2 }, color: { selected ? $0.onPrimaryContainer : $0.ink }).qhSingleLine()
            Spacer(minLength: 0)
            if selected {
                Image(systemName: "checkmark").font(.system(size: 16, weight: .bold)).foregroundStyle(qh.colors.primary)
                    .transition(.scale(scale: 0.2).combined(with: .opacity))
            }
        }
        .padding(.horizontal, QhSpacing.x4).padding(.vertical, QhSpacing.x2)
        .frame(maxWidth: .infinity, minHeight: 64, alignment: .leading)
        .background(selected ? qh.colors.primaryContainer : qh.colors.surface, in: shape)
        .overlay { shape.stroke(selected ? qh.colors.primary : qh.colors.hairline, lineWidth: selected ? 1.5 : 1) }
        .pressable(haptic: .segment, shape: shape, highlight: false, action: action)
        .qhAnimation(QhMotion.bouncy, value: selected)
        .accessibilityLabel(nativeName)
        .accessibilityAddTraits(selected ? [.isButton, .isSelected] : .isButton)
    }
}

/// Wraps its chips onto as many lines as needed.
struct WrapChips<Content: View>: View {
    @ViewBuilder var content: () -> Content
    var body: some View { FlowLayoutRows(spacing: QhSpacing.x2) { content() } }
}

private struct FlowLayoutRows: Layout {
    var spacing: CGFloat
    func sizeThatFits(proposal: ProposedViewSize, subviews: Subviews, cache: inout ()) -> CGSize {
        arrange(proposal.width ?? 320, subviews).size
    }
    func placeSubviews(in bounds: CGRect, proposal: ProposedViewSize, subviews: Subviews, cache: inout ()) {
        for (i, point) in arrange(bounds.width, subviews).origins.enumerated() {
            subviews[i].place(at: CGPoint(x: bounds.minX + point.x, y: bounds.minY + point.y), proposal: .unspecified)
        }
    }
    private func arrange(_ width: CGFloat, _ subviews: Subviews) -> (size: CGSize, origins: [CGPoint]) {
        var origins: [CGPoint] = []
        var x: CGFloat = 0, y: CGFloat = 0, rowHeight: CGFloat = 0, maxX: CGFloat = 0
        for view in subviews {
            let size = view.sizeThatFits(.unspecified)
            if x > 0, x + size.width > width { x = 0; y += rowHeight + spacing; rowHeight = 0 }
            origins.append(CGPoint(x: x, y: y))
            x += size.width + spacing
            rowHeight = max(rowHeight, size.height)
            maxX = max(maxX, x - spacing)
        }
        return (CGSize(width: maxX, height: y + rowHeight), origins)
    }
}

// MARK: - Known (Memorize only)

struct KnownStep: View {
    let model: OnboardingModel
    let ui: OnboardingUi
    @Environment(Copy.self) private var copy
    @Environment(\.qh) private var qh
    @Environment(\.dynamicTypeSize) private var type
    @State private var adding = false

    /// Al-Fatihah, then the last juz from the shortest surah to the longest (114 down to 78).
    private static let grid: [Int32] = [1] + Array((78...114).reversed()).map(Int32.init)

    var body: some View {
        let c = copy.onboarding
        let known = Set(ui.selection.known.map(\.int32Value))
        let extras = ui.selection.known.map(\.int32Value).filter { !Self.grid.contains($0) }
        let columns = type.isAccessibilitySize ? 1 : 2
        StepColumn(title: c.knownTitle, subtitle: c.knownSubtitle) {
            LazyVGrid(columns: Array(repeating: GridItem(.flexible(), spacing: QhSpacing.x2), count: columns), spacing: QhSpacing.x2) {
                ForEach(Self.grid, id: \.self) { surah in
                    SurahTile(number: surah, name: ui.surahName(number: surah) ?? "\(surah)", selected: known.contains(surah)) {
                        model.vm.toggleKnown(surah: surah)
                    }
                }
            }
            QhButton(c.knownOther, variant: .tonal, size: .m, icon: "plus", fullWidth: true) { adding = true }
            if !extras.isEmpty {
                WrapChips {
                    ForEach(extras, id: \.self) { surah in
                        let name = ui.surahName(number: surah) ?? "\(surah)"
                        RemovableChip(label: "\(surah) · \(name)", removeLabel: c.remove(name: name)) { model.vm.toggleKnown(surah: surah) }
                    }
                }
            }
        }
        .sheet(isPresented: $adding) {
            AddSurahSheet(catalog: ui.catalog, taken: known) { model.vm.addKnown(surah: $0) }
        }
    }
}

private struct SurahTile: View {
    @Environment(\.qh) private var qh
    let number: Int32
    let name: String
    let selected: Bool
    let action: () -> Void

    var body: some View {
        let shape = qh.shapes.mdShape
        HStack(spacing: QhSpacing.x2) {
            SurahNumberBadge(number: Int(number), status: selected ? .learned : .notStarted, size: 32)
            Text(name).qhText({ $0.callout.weight("SemiBold") }).lineLimit(2).multilineTextAlignment(.leading)
            Spacer(minLength: 0)
        }
        .padding(.horizontal, QhSpacing.x3).padding(.vertical, QhSpacing.x2)
        .frame(maxWidth: .infinity, minHeight: 56, alignment: .leading)
        .background(selected ? qh.colors.primaryContainer : qh.colors.surface, in: shape)
        .overlay { shape.stroke(selected ? qh.colors.primary : qh.colors.hairline, lineWidth: selected ? 1.5 : 1) }
        .pressable(haptic: .segment, shape: shape, highlight: false, action: action)
        .qhAnimation(QhMotion.snappy, value: selected)
        .accessibilityElement(children: .ignore)
        .accessibilityLabel("\(number), \(name)")
        .accessibilityAddTraits(selected ? [.isButton, .isSelected] : .isButton)
    }
}

// MARK: - Add surah

/// Search the 114 surahs and add some; the added ones leave the list. `taken` are the surahs already chosen.
struct AddSurahSheet: View {
    let catalog: [SurahRowUi]
    let taken: Set<Int32>
    let onAdd: (Int32) -> Void
    @Environment(\.dismiss) private var dismiss
    @Environment(Copy.self) private var copy
    @Environment(\.qh) private var qh
    @State private var query = ""

    private var rows: [SurahRowUi] {
        let q = query.trimmingCharacters(in: .whitespaces).lowercased()
        return catalog.filter { row in
            !taken.contains(row.number) && (q.isEmpty || row.name.lowercased().contains(q) || row.latinName.lowercased().contains(q) || "\(row.number)" == q)
        }
    }

    var body: some View {
        VStack(spacing: 0) {
            QhSheetHeader(title: copy.plan.addSurah, closeLabel: nil, onClose: { dismiss() })
            QhSearchField(text: $query, placeholder: copy.home.searchPlaceholder, clearLabel: copy.home.clearSearch)
                .padding(.bottom, QhSpacing.x2)
            List(rows, id: \.number) { row in
                HStack(spacing: QhSpacing.x3) {
                    SurahNumberBadge(number: Int(row.number), status: .notStarted, size: 36)
                    Text(row.name).qhText({ $0.title2 }).qhSingleLine()
                    Spacer(minLength: 0)
                    Text(row.arabicName).qhArabic(qh.type.quranInline(.amiri), color: qh.colors.primary)
                }
                .frame(minHeight: 48)
                .contentShape(Rectangle())
                .onTapGesture { QhHaptics.shared.perform(.segment); onAdd(row.number) }
                .listRowBackground(Color.clear)
                .listRowSeparatorTint(qh.colors.hairline)
                .accessibilityAddTraits(.isButton)
            }
            .listStyle(.plain)
            .scrollContentBackground(.hidden)
        }
        .padding(.horizontal, QhSpacing.screen).padding(.top, QhSpacing.x4)
        .background(qh.colors.surface.ignoresSafeArea())
        .presentationDetents([.large])
        .presentationDragIndicator(.visible)
        .presentationCornerRadius(28)
    }
}
