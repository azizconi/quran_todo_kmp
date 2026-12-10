import ComposeApp
import SwiftUI

// M5: colour of the similar ayahs (section 14 of `MUTASHABIHAT_ALGORITHM.md`). The logic and the palette are shared Kotlin
// (`IosUi.shared.similarColor`, `SimilarPalette`); these views only draw.

/// One colour of the palette of the mode "Colour" for the theme in use: `ink` is text and badge, `fill` the wash.
struct SimilarShade: Equatable {
    let index: Int
    let ink: Color
    let fill: Color
    let badgeText: Color

    init(_ colorIndex: Int, dark: Bool) {
        index = colorIndex
        let c = SimilarPalette.shared.colorOf(colorIndex: Int32(colorIndex))
        ink = Color(argb: UInt32(truncatingIfNeeded: c.ink(dark: dark)))
        fill = Color(argb: UInt32(truncatingIfNeeded: c.fill(dark: dark)))
        badgeText = Color(argb: UInt32(truncatingIfNeeded: c.badgeText(dark: dark)))
    }
}

/// The number of a group of a page in a round badge of the group colour.
struct SimilarGroupBadge: View {
    @Environment(\.qh) private var qh
    let number: Int
    let colorIndex: Int
    var size: CGFloat = 20

    var body: some View {
        let shade = SimilarShade(colorIndex, dark: qh.isDark)
        Text("\(number)")
            .font(.custom("Manrope-Bold", fixedSize: size * 0.58))
            .monospacedDigit()
            .foregroundStyle(shade.badgeText)
            .frame(width: size, height: size)
            .background(Circle().fill(shade.ink))
            .accessibilityHidden(true)
    }
}

/// What a row of the list reader needs of the colour of its ayah (mode "Colour"); built from `AyahColor`.
struct AyahColorInfo: Equatable {
    let group: Int
    let colorIndex: Int
    /// 0-based indices of the words that differ from the closest similar place (the same as `QuranWordDisplay.index`).
    let words: Set<Int>
    /// «2:144, 2:150» (the closest first, at most three).
    let places: String
    let surah: Int
    let ayah: Int

    init(surah: Int, ayah: Int, color: AyahColor) {
        self.surah = surah
        self.ayah = ayah
        group = Int(color.number)
        colorIndex = Int(color.colorIndex)
        var set = Set<Int>()
        for r in color.differingWords {
            let first = Int(r.first), last = Int(r.last)
            if last >= first { for i in first...last { set.insert(i) } }
        }
        words = set
        let others = color.others.prefix(3).map { "\($0.surah):\($0.ayah)" }
        places = others.joined(separator: ", ") + (color.others.count > 3 ? " \u{2026}" : "")
    }

    /// The colour of an ayah of the list, or nil (the mode is not Colour, the index is not read, or the ayah is not coloured).
    @MainActor static func of(surah: Int, ayah: Int) -> AyahColorInfo? {
        let prefs = ReadingPrefs.shared
        guard prefs.similarMode == SimilarMarksMode.color, SimilarService.shared.index != nil else { return nil }
        _ = prefs.similarEasyOnly
        guard let color = IosUi.shared.similarColor.ayahColor(key: AyahKey(surah: Int32(surah), ayah: Int32(ayah))) else { return nil }
        return AyahColorInfo(surah: surah, ayah: ayah, color: color)
    }

    func open(_ source: ColorSource) {
        IosUi.shared.similarColor.openFromColor(key: AyahKey(surah: Int32(surah), ayah: Int32(ayah)), source: source)
    }
}

/// «[2] Похоже на 2:144, 2:150 ›» under an ayah, in the colour of its group; a tap opens the sheet of similar ayahs.
struct SimilarColorChip: View {
    @Environment(\.qh) private var qh
    @Environment(Copy.self) private var copy
    let info: AyahColorInfo

    var body: some View {
        let shade = SimilarShade(info.colorIndex, dark: qh.isDark)
        let t = copy.similar
        Button {
            Track.tap("reader_similar_color_chip")
            info.open(ColorSource.chip)
        } label: {
            HStack(spacing: 6) {
                SimilarGroupBadge(number: info.group, colorIndex: info.colorIndex, size: 20)
                Text(t.colorChip(places: info.places)).qhText({ $0.callout }, color: { _ in shade.ink }).lineLimit(1)
                Image(systemName: "chevron.right").font(.system(size: 11, weight: .bold)).foregroundStyle(shade.ink)
            }
            .padding(.horizontal, 10).padding(.vertical, 6)
            .background(Capsule().fill(shade.fill))
            .frame(minHeight: 44)
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .accessibilityLabel("\(t.a11yGroup(group: Int32(info.group))). \(t.colorChip(places: info.places))")
    }
}

/// «Aa» sheet: Off / Marks / Colour as segments with a hint, and, for Colour, the switch «only easy to mix up».
struct SimilarModeRows: View {
    @Environment(Copy.self) private var copy
    let prefs: ReadingPrefs
    private static let modes: [SimilarMarksMode] = [SimilarMarksMode.off, SimilarMarksMode.marks, SimilarMarksMode.color]

    var body: some View {
        let t = copy.similar
        let current = prefs.similarMode
        VStack(alignment: .leading, spacing: QhSpacing.x2) {
            Text(t.switchTitle).qhText({ $0.body })
            QhSegmentedControl(options: Self.modes.map { t.modeLabel(mode: $0) }, selection: Binding(
                get: { Self.modes.firstIndex(where: { $0 == current }) ?? 0 },
                set: { i in
                    guard Self.modes.indices.contains(i) else { return }
                    Track.tap("reader_similar_mode")
                    prefs.setSimilarMode(Self.modes[i])
                }))
            Text(t.modeHint(mode: current)).qhText({ $0.callout }, color: { $0.inkSecondary })
        }
        .padding(.horizontal, QhSpacing.card).padding(.vertical, QhSpacing.x3)
        .frame(maxWidth: .infinity, alignment: .leading)
        if current == SimilarMarksMode.color {
            QhRowDivider(startIndent: QhSpacing.card)
            QhSwitchRow(title: t.easyOnlyTitle,
                        isOn: Track.bind(Binding(get: { prefs.similarEasyOnly }, set: { prefs.setSimilarEasyOnly($0) }), "reader_similar_easy_only"),
                        description: t.easyOnlyHint)
        }
    }
}

/// The groups of the page in view at the bottom of the pages: «[1] 146», «[2] 149 · 150»; a tap opens the sheet. Nothing when the mode is
/// not Colour or the page has no group.
struct SimilarColorStrip: View {
    @Environment(\.qh) private var qh
    @Environment(Copy.self) private var copy
    let page: Int
    @State private var coloring: PageColoring?

    var body: some View {
        let prefs = ReadingPrefs.shared
        // A VStack, not a Group: an empty Group has no view to carry `.task`, so the flow would never start.
        VStack(spacing: 0) {
            if prefs.similarMode == SimilarMarksMode.color, let coloring, !coloring.groups.isEmpty {
                let t = copy.similar
                VStack(alignment: .leading, spacing: 2) {
                    Text(t.colorLegend(easyOnly: prefs.similarEasyOnly)).qhText({ $0.label }, color: { $0.inkSecondary }).lineLimit(1)
                    ScrollView(.horizontal, showsIndicators: false) {
                        HStack(spacing: QhSpacing.x2) {
                            ForEach(Array(coloring.groups.enumerated()), id: \.offset) { _, group in chip(group, t) }
                        }
                    }
                }
                .padding(.horizontal, 12).padding(.vertical, 6)
                .background(qh.colors.surface.opacity(0.94), in: RoundedRectangle(cornerRadius: 18, style: .continuous))
                .padding(.horizontal, 12)
                .frame(maxWidth: QhAdaptive.panel)
                .frame(maxWidth: .infinity)
                .transition(.opacity)
            }
        }
        .task(id: page) {
            coloring = nil
            do { for try await v in IosUi.shared.similarColor.coloringFlow(page: Int32(page)) { coloring = v } } catch {}
        }
    }

    private func chip(_ group: ColorGroup, _ t: SimilarCopy) -> some View {
        let shade = SimilarShade(Int(group.colorIndex), dark: qh.isDark)
        let numbers = group.ayahsOnPage.map { "\($0.ayah)" }.joined(separator: " \u{00B7} ")
        return Button {
            Track.tap("mushaf_similar_strip")
            if let first = group.ayahsOnPage.first { IosUi.shared.similarColor.openFromColor(key: first, source: ColorSource.strip) }
        } label: {
            HStack(spacing: 6) {
                SimilarGroupBadge(number: Int(group.number), colorIndex: Int(group.colorIndex), size: 20)
                Text(numbers).qhText({ $0.callout }, color: { _ in shade.ink }).monospacedDigit().lineLimit(1)
            }
            .padding(.horizontal, 10)
            .frame(minHeight: 44)
            .background(Capsule().fill(shade.fill).padding(.vertical, 6))
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .accessibilityLabel("\(t.a11yGroup(group: group.number)). \(numbers)")
    }
}

/// The circles of the ayah ends of a mushaf page in the colour of their group, drawn under the printed medallion (the glyph is not
/// recoloured): a wash of the group with an ink ring. The taps are caught by the page (`MushafPageView`), so this draws only.
struct SimilarEndCircles: View {
    @Environment(\.qh) private var qh
    @Environment(Copy.self) private var copy
    let layout: MushafLayout
    let coloring: PageColoring
    let left: CGFloat
    let areaTop: CGFloat
    let slot: CGFloat

    /// The diameter of the circle of an ayah end.
    static func diameter(_ w: PlacedWordS, slot: CGFloat) -> CGFloat { min(w.width, slot * 0.92) * 0.98 }

    var body: some View {
        let t = copy.similar
        ZStack(alignment: .topLeading) {
            ForEach(Array(layout.words.enumerated()), id: \.offset) { _, w in
                if w.isEnd, let color = coloring.get(key: AyahKey(surah: Int32(w.key.surah), ayah: Int32(w.key.ayah))) {
                    let shade = SimilarShade(Int(color.colorIndex), dark: qh.isDark)
                    let d = Self.diameter(w, slot: slot)
                    let cx = left + w.x + w.width / 2
                    let cy = areaTop + CGFloat(w.line - 1) * slot + slot * 0.5
                    Circle().fill(shade.fill)
                        .overlay(Circle().strokeBorder(shade.ink, lineWidth: max(d * 0.06, 1.2)))
                        .frame(width: d, height: d)
                        .offset(x: cx - d / 2, y: cy - d / 2)
                        .accessibilityElement(children: .ignore)
                        .accessibilityLabel(t.a11yAyah(ayah: Int32(w.key.ayah), group: color.number))
                        .accessibilityAddTraits(.isButton)
                        .accessibilityAction {
                            Track.tap("mushaf_similar_circle")
                            IosUi.shared.similarColor.openFromColor(key: AyahKey(surah: Int32(w.key.surah), ayah: Int32(w.key.ayah)), source: ColorSource.badge)
                        }
                }
            }
        }
        .allowsHitTesting(false)
    }
}
