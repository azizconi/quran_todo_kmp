import ComposeApp
import SwiftUI

// MARK: - Shared pieces (the Showcase look on the theme's gradient: `ShowcaseStyle`)

private struct OnboardingInsetKey: EnvironmentKey { static let defaultValue: CGFloat = 0 }

extension EnvironmentValues {
    /// The height of the button area at the bottom: the scrolling content leaves this room so its end is never under the button.
    var onboardingBottomInset: CGFloat {
        get { self[OnboardingInsetKey.self] }
        set { self[OnboardingInsetKey.self] = newValue }
    }
    /// The words and marks on a chosen (solid) card and on the button: the theme's `ShowcaseStyle.onSolid`.
    var onboardingTint: Color { showcase.onSolid }
}

extension View {
    /// A choice card on the gradient: quiet glass; chosen, solid (its words and mark then take `onboardingTint`).
    func onboardingCard(selected: Bool = false, radius: CGFloat = 20) -> some View {
        modifier(OnboardingCard(selected: selected, radius: radius))
    }
}

private struct OnboardingCard: ViewModifier {
    let selected: Bool
    let radius: CGFloat
    @Environment(\.showcase) private var sc

    func body(content: Content) -> some View {
        content.background(selected ? sc.solid : sc.glass(0.14), in: RoundedRectangle(cornerRadius: radius, style: .continuous))
    }
}

/// The theme of the iPhone's screen: the light paper palette, whatever the flow itself draws in.
func onboardingPhoneTheme(_ qh: QhTheme) -> QhTheme { QhTheme.resolve(dark: false, palette: qh.palette, chrome: true) }

/// A scrolling column of one step with its title and subtitle.
struct StepColumn<Content: View>: View {
    let title: String
    let subtitle: String
    @ViewBuilder var content: () -> Content
    @Environment(\.onboardingBottomInset) private var inset

    var body: some View {
        ScrollView {
            VStack(spacing: QhSpacing.x4) {
                ShowcaseWords(title: title, line: subtitle.isEmpty ? nil : subtitle)
                    .padding(.horizontal, QhSpacing.x2)
                VStack(spacing: QhSpacing.x3) { content() }
            }
            .padding(.horizontal, QhSpacing.screen)
            .padding(.top, QhSpacing.x3).padding(.bottom, QhSpacing.x4)
            .frame(maxWidth: .infinity)
        }
        .qhListColumn()
        .scrollIndicators(.hidden)
        .contentMargins(.bottom, inset, for: .scrollContent)
    }
}

/// A chip with a remove button.
struct RemovableChip: View {
    @Environment(\.onboardingTint) private var tint
    @Environment(\.showcase) private var sc
    let label: String
    let removeLabel: String
    let onRemove: () -> Void

    var body: some View {
        HStack(spacing: 6) {
            Text(label).font(.custom("Manrope-Bold", size: 14, relativeTo: .callout)).foregroundStyle(tint)
                .lineLimit(2).fixedSize(horizontal: false, vertical: true)
            Image(systemName: "xmark").font(.system(size: 10, weight: .bold)).foregroundStyle(tint)
        }
        .padding(.horizontal, 12)
        .frame(minHeight: 36)
        .background(sc.solid, in: Capsule())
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
    @Environment(\.dynamicTypeSize) private var type
    @Environment(\.showcase) private var sc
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
            Button { Track.tap("onboarding_known_other"); adding = true } label: {
                Label(c.knownOther, systemImage: "plus")
                    .font(.custom("Manrope-Bold", size: 16, relativeTo: .body))
                    .foregroundStyle(sc.fg)
                    .frame(maxWidth: .infinity, minHeight: 52)
                    .onboardingCard(radius: 20)
                    .contentShape(Rectangle())
            }
            .buttonStyle(ShowcasePressStyle())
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
    @Environment(\.onboardingTint) private var tint
    @Environment(\.showcase) private var sc
    let number: Int32
    let name: String
    let selected: Bool
    let action: () -> Void

    var body: some View {
        let shape = RoundedRectangle(cornerRadius: 18, style: .continuous)
        HStack(spacing: QhSpacing.x2) {
            Text("\(number)").font(.custom("Manrope-ExtraBold", size: 13, relativeTo: .caption))
                .foregroundStyle(selected ? sc.solid : tint)
                .frame(width: 32, height: 32)
                .background(selected ? tint : sc.solid, in: Circle())
                .accessibilityHidden(true)
            Text(name).font(.custom("Manrope-Bold", size: 15, relativeTo: .callout)).foregroundStyle(selected ? tint : sc.fg)
                .lineLimit(2).multilineTextAlignment(.leading)
            Spacer(minLength: 0)
        }
        .padding(.horizontal, QhSpacing.x3).padding(.vertical, QhSpacing.x2)
        .frame(maxWidth: .infinity, minHeight: 56, alignment: .leading)
        .onboardingCard(selected: selected, radius: 18)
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
