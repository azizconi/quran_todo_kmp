import ComposeApp
import SwiftUI

/// «Возможности» (UX26): every feature of the iPhone app in one searchable list, grouped by section, with one line each. A fallback
/// index, never the only way in: each feature also has its own entry where the need arises. A tap opens the detail (three steps and
/// «Где найти») with «Открыть» when the feature has a place of its own.
struct FeaturesScreen: View {
    @Environment(\.qh) private var qh
    @Environment(Copy.self) private var copy
    @Environment(Router.self) private var router
    @Environment(\.toaster) private var toaster
    @State private var query = ""
    @State private var detail: CatalogEntry?

    var body: some View {
        let f = copy.s7Settings.form
        let features = copy.s7Features
        let entries = visibleEntries(features, f)
        List {
            if entries.isEmpty {
                ContentUnavailableView {
                    Label(f.noResults, systemImage: "magnifyingglass")
                } description: {
                    Text(f.noResultsHint)
                }
                .listRowBackground(Color.clear)
            }
            ForEach(sections(of: entries), id: \.0) { section, items in
                Section {
                    ForEach(items) { entry in row(entry, features, f) }
                } header: {
                    Text(features.sectionTitle(section: section)).textCase(nil)
                }
            }
            Section {
                Button {
                    SettingsTips.showAgain()
                    toaster.show(copy.s7Settings.tipsWillShowAgain, kind: .success)
                } label: {
                    Text(copy.s7Settings.showTipsAgain).qhText({ $0.body }, color: { $0.primary })
                        .frame(maxWidth: .infinity, minHeight: 44, alignment: .leading)
                }
                .buttonStyle(.borderless)
            } footer: {
                Text(copy.s7Settings.showTipsAgainDescription)
            }
        }
        .qhSettingsForm()
        .navigationTitle(features.catalogTitle)
        .navigationBarTitleDisplayMode(.large)
        .searchable(text: $query, prompt: f.searchPrompt)
        .sheet(item: $detail) { entry in
            FeatureDetailSheet(entry: entry, features: features, form: f) { open(entry) }
        }
    }

    // MARK: Rows

    private func row(_ entry: CatalogEntry, _ features: FeaturesCopy, _ f: SettingsFormCopy) -> some View {
        Button {
            detail = entry
        } label: {
            HStack(alignment: .top, spacing: QhSpacing.x3) {
                QhIconTile(icon: entry.icon, tint: qh.colors.primary)
                VStack(alignment: .leading, spacing: QhSpacing.x1) {
                    Text(entry.title(features, f)).qhText({ $0.body })
                    Text(entry.oneLine(features, f)).qhText({ $0.label.weight("Regular") }, color: { $0.inkSecondary })
                    if let badge = entry.badge(features, f) {
                        Text(badge).qhText({ $0.label }, color: { $0.primary })
                            .padding(.horizontal, QhSpacing.x2).padding(.vertical, 2)
                            .background(qh.colors.primaryContainer, in: Capsule())
                    }
                }
                Spacer(minLength: QhSpacing.x2)
                Image(systemName: "chevron.right").qhIcon(13, weight: .semibold, relativeTo: .footnote)
                    .foregroundStyle(qh.colors.inkTertiary).accessibilityHidden(true)
            }
            .frame(maxWidth: .infinity, minHeight: 44, alignment: .leading)
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .accessibilityElement(children: .combine)
        .accessibilityAddTraits(.isButton)
    }

    // MARK: Data

    private func visibleEntries(_ features: FeaturesCopy, _ f: SettingsFormCopy) -> [CatalogEntry] {
        let all = [CatalogEntry.textAndFont] + FeatureCatalog.shared.forIos().map { CatalogEntry.feature($0) }
        let q = query.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !q.isEmpty else { return all }
        return all.filter { FeatureFinderCopyKt.searchMatches(query: q, haystack: $0.haystack(features, f)) }
    }

    private func sections(of entries: [CatalogEntry]) -> [(FeatureSection, [CatalogEntry])] {
        FeatureSection.allCases.compactMap { section in
            let items = entries.filter { $0.section == section }
            return items.isEmpty ? nil : (section, items)
        }
    }

    /// «Открыть»: the same link a notification or a widget carries, parsed and routed by the shared code. «Текст и шрифт» has its own route.
    private func open(_ entry: CatalogEntry) {
        detail = nil
        switch entry {
        case .textAndFont:
            router.push(.textSize)
        case let .feature(info):
            guard let link = info.link, let url = URL(string: DeepLink.shared.build(target: link)) else { return }
            router.open(url: url)
        }
    }
}

// MARK: - Entries

/// One row of the catalog: a feature of the shared catalog, or the extra row «Текст и шрифт» (a link to the text settings that is not a
/// `FeatureId`, so the shared catalog keeps its keys).
enum CatalogEntry: Identifiable {
    case textAndFont
    case feature(FeatureInfo)

    var id: String {
        switch self {
        case .textAndFont: return "text_and_font"
        case let .feature(info): return info.id.key
        }
    }

    var section: FeatureSection {
        switch self {
        case .textAndFont: return .read
        case let .feature(info): return info.section
        }
    }

    var icon: String {
        switch self {
        case .textAndFont: return "textformat.size"
        case let .feature(info): return CatalogEntry.symbol(of: info.id)
        }
    }

    var hasLink: Bool {
        switch self {
        case .textAndFont: return true
        case let .feature(info): return info.link != nil
        }
    }

    func title(_ features: FeaturesCopy, _ f: SettingsFormCopy) -> String {
        switch self {
        case .textAndFont: return f.textAndFont
        case let .feature(info): return features.title(id: info.id)
        }
    }

    func oneLine(_ features: FeaturesCopy, _ f: SettingsFormCopy) -> String {
        switch self {
        case .textAndFont: return f.finder.textOneLine
        case let .feature(info): return features.oneLine(id: info.id)
        }
    }

    func steps(_ features: FeaturesCopy, _ f: SettingsFormCopy) -> [String] {
        switch self {
        case .textAndFont: return f.finder.textSteps
        case let .feature(info): return features.steps(id: info.id)
        }
    }

    func note(_ features: FeaturesCopy) -> String? {
        switch self {
        case .textAndFont: return nil
        case let .feature(info): return features.note(id: info.id)
        }
    }

    func whereToFind(_ f: SettingsFormCopy) -> String {
        switch self {
        case .textAndFont: return f.finder.textWhere
        case let .feature(info): return f.finder.whereToFind(id: info.id)
        }
    }

    /// «Hifz+», or «1 раз в день бесплатно» for the two voice features (a daily use is free, more needs Hifz+).
    func badge(_ features: FeaturesCopy, _ f: SettingsFormCopy) -> String? {
        guard case let .feature(info) = self, info.iosPlus else { return nil }
        return info.id == .reciteAloud || info.id == .voiceCheck ? f.dailyFreeBadge : features.plusBadge
    }

    /// What the search looks through: the title, the line, and the synonyms of the language.
    func haystack(_ features: FeaturesCopy, _ f: SettingsFormCopy) -> String {
        let synonyms: String
        switch self {
        case .textAndFont: synonyms = f.finder.textSynonyms()
        case let .feature(info): synonyms = f.finder.synonymsOf(id: info.id)
        }
        return [title(features, f), oneLine(features, f), synonyms].joined(separator: " ")
    }

    /// SF Symbols, none of them a star.
    private static func symbol(of id: FeatureId) -> String {
        switch id {
        case .lesson: return "graduationcap"
        case .plan: return "flag"
        case .listenOld: return "ear"
        case .quiz: return "questionmark.circle"
        case .hardPlaces: return "exclamationmark.triangle"
        case .check: return "eye.slash"
        case .reciteAloud: return "mic"
        case .similar: return "square.on.square"
        case .report: return "doc.text"
        case .reader: return "book"
        case .mushaf: return "book.pages"
        case .follow: return "text.line.first.and.arrowtriangle.forward"
        case .voiceCheck: return "waveform.badge.mic"
        case .meanings: return "text.bubble"
        case .tafsir: return "text.book.closed"
        case .tajweed: return "paintpalette"
        case .wordMeanings: return "character.book.closed"
        case .notes: return "note.text"
        case .wallpaper: return "photo"
        case .khatm: return "checklist"
        case .ramadan: return "moon"
        case .tenNights: return "moon.zzz"
        case .khatmPrayers: return "clock"
        case .ramadanSummary: return "chart.bar"
        case .tarawih: return "person.2"
        case .seasons: return "calendar"
        case .reciters: return "waveform"
        case .downloads: return "arrow.down.circle"
        case .reminders: return "bell"
        case .backup: return "square.and.arrow.down"
        case .icloud: return "icloud"
        case .widgets: return "rectangle.on.rectangle"
        }
    }
}

// MARK: - Detail sheet

/// The detail of one feature: what it is, three steps, an honest note where there is one, «Где найти», and «Открыть» when it has a place
/// of its own. The look of `FeatureIntroSheet`, with the «Где найти» line it does not have.
private struct FeatureDetailSheet: View {
    @Environment(\.qh) private var qh
    @Environment(\.dismiss) private var dismiss
    let entry: CatalogEntry
    let features: FeaturesCopy
    let form: SettingsFormCopy
    let onOpen: () -> Void

    var body: some View {
        ScrollView {
            VStack(spacing: QhSpacing.x5) {
                Image(systemName: entry.icon)
                    .qhIcon(30, weight: .semibold, relativeTo: .title)
                    .foregroundStyle(qh.colors.primary)
                    .frame(width: 72, height: 72)
                    .background(qh.colors.primaryContainer, in: Circle())
                    .accessibilityHidden(true)
                VStack(spacing: QhSpacing.x2) {
                    Text(entry.title(features, form)).qhText({ $0.title1 }).multilineTextAlignment(.center)
                        .accessibilityAddTraits(.isHeader)
                    Text(entry.oneLine(features, form)).qhText({ $0.body }, color: { $0.inkSecondary }).multilineTextAlignment(.center)
                    if let badge = entry.badge(features, form) {
                        Text(badge).qhText({ $0.label }, color: { $0.primary })
                            .padding(.horizontal, QhSpacing.x3).padding(.vertical, 4)
                            .background(qh.colors.primaryContainer, in: Capsule())
                    }
                }
                VStack(alignment: .leading, spacing: QhSpacing.x3) {
                    Text(features.howItWorks).qhText({ $0.title2 }).accessibilityAddTraits(.isHeader)
                    ForEach(Array(entry.steps(features, form).prefix(3).enumerated()), id: \.offset) { index, step in
                        HStack(alignment: .firstTextBaseline, spacing: QhSpacing.x3) {
                            Text("\(index + 1)")
                                .qhText({ $0.label }, color: { $0.onPrimary })
                                .frame(width: 28, height: 28)
                                .background(qh.colors.primary, in: Circle())
                                .accessibilityHidden(true)
                            Text(step).qhText({ $0.body }).frame(maxWidth: .infinity, alignment: .leading)
                        }
                        .accessibilityElement(children: .combine)
                    }
                }
                .frame(maxWidth: .infinity, alignment: .leading)
                if let note = entry.note(features) {
                    Text(note).qhText({ $0.callout }, color: { $0.inkSecondary }).frame(maxWidth: .infinity, alignment: .leading)
                }
                VStack(alignment: .leading, spacing: QhSpacing.x1) {
                    Text(form.whereToFind).qhText({ $0.title2 }).accessibilityAddTraits(.isHeader)
                    Text(entry.whereToFind(form)).qhText({ $0.body })
                }
                .padding(QhSpacing.card)
                .frame(maxWidth: .infinity, alignment: .leading)
                .background(qh.colors.surfaceMuted, in: qh.shapes.mdShape)
                .accessibilityElement(children: .combine)
                VStack(spacing: QhSpacing.x2) {
                    if entry.hasLink {
                        QhButton(features.open, fullWidth: true) { onOpen() }
                        QhButton(features.gotIt, variant: .text, size: .m, fullWidth: true) { dismiss() }
                    } else {
                        QhButton(features.gotIt, fullWidth: true) { dismiss() }
                    }
                }
            }
            .padding(.horizontal, QhSpacing.screen)
            .padding(.vertical, QhSpacing.x6)
        }
        .presentationDetents([.medium, .large])
        .presentationDragIndicator(.visible)
    }
}
