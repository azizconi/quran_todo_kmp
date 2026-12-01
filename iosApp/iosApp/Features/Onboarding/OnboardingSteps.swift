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
            QhButton(c.knownOther, variant: .tonal, size: .m, icon: "plus", fullWidth: true) { Track.tap("onboarding_known_other"); adding = true }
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
            QhSheetHeader(title: copy.plan.addSurah, closeLabel: nil, onClose: { Track.tap("onboarding_close"); dismiss() })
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
                .onTapGesture { Track.tap("onboarding_on_add"); QhHaptics.shared.perform(.segment); onAdd(row.number) }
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
        .trackDismiss()
        .presentationDragIndicator(.visible)
        .presentationCornerRadius(28)
    }
}
