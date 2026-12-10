import ComposeApp
import Observation
import SwiftUI

/// The state of the screen "Similar places" (M4) as an `@Observable` over `IosUi.similarStudy` (`ui != nil` means the screen is open).
@MainActor
@Observable
final class SimilarStudyService {
    static let shared = SimilarStudyService()

    private(set) var ui: SimilarStudyUi?
    @ObservationIgnored private var task: Task<Void, Never>?
    @ObservationIgnored let store = IosUi.shared.similarStudy

    private init() {
        ui = store.study.value
        task = Task { [weak self] in
            guard let flow = self?.store.study else { return }
            do { for try await v in flow { self?.ui = v } } catch {}
        }
    }

    func openJuz(_ juz: Int, language: AppLanguage) { store.openJuz(juz: Int32(juz), source: .juzSheet, language: language) }
    func openSurah(_ surah: Int, source: StudySource, language: AppLanguage) { store.openSurah(surah: Int32(surah), source: source, language: language) }
    func close() { store.closeStudy() }

    /// Groups with two or more places inside the scope; 0 while the index is read (hide the entry row).
    func countJuz(_ juz: Int) -> Int { Int(store.studyCountJuz(juz: Int32(juz))) }
    func countSurah(_ surah: Int) -> Int { Int(store.studyCountSurah(surah: Int32(surah))) }
}

/// The host of the screen: a full-screen cover at the root of the tabs (next to `.similarSheetHost()`).
struct SimilarStudyHost: ViewModifier {
    @Environment(Router.self) private var router
    @Environment(Copy.self) private var copy

    func body(content: Content) -> some View {
        let service = SimilarStudyService.shared
        content
            .onChange(of: copy.language) { _, language in service.store.setLanguage(language: language) }
            .fullScreenCover(isPresented: Binding(get: { service.ui != nil }, set: { if !$0 { service.close() } })) {
                if let ui = service.ui {
                    SimilarStudyScreen(
                        ui: ui,
                        onClose: { Track.tap("similar_study_close"); service.close() },
                        onOpen: { ref, fromRule in
                            service.store.ayahOpened(fromRule: fromRule)
                            service.close()
                            DispatchQueue.main.asyncAfter(deadline: .now() + 0.4) {
                                router.push(.reader(Int(ref.surah), ayah: Int(ref.ayah), origin: "similar"))
                            }
                        },
                        onCompare: { group in
                            guard let focus = group.focusForCompare else { return }
                            service.store.compareTapped(groupId: group.id)
                            service.close()
                            DispatchQueue.main.asyncAfter(deadline: .now() + 0.4) {
                                router.push(.tellApart(surah: Int(focus.surah), ayah: Int(focus.ayah)))
                            }
                        }
                    )
                    .trackCover("similar_study")
                }
            }
    }
}

extension View {
    /// Shows the screen "Similar places" over this view while `SimilarStudyService` has one. Apply once, at the root of the tabs.
    func similarStudyHost() -> some View { modifier(SimilarStudyHost()) }
}

// MARK: - Entry row

/// The row of the juz / surah sheet: "Similar places", "17 groups that are easy to mix up". The caller hides it when `count == 0`.
struct SimilarStudyEntryRow: View {
    @Environment(\.qh) private var qh
    @Environment(Copy.self) private var copy
    let count: Int
    let action: () -> Void

    var body: some View {
        let t = copy.similar
        Button {
            Track.tap("similar_study_entry")
            action()
        } label: {
            HStack(spacing: QhSpacing.x3) {
                SimilarRings(size: 22, color: qh.colors.primary)
                    .frame(width: 36, height: 36)
                    .background(qh.colors.primaryContainer, in: RoundedRectangle(cornerRadius: 10, style: .continuous))
                VStack(alignment: .leading, spacing: 2) {
                    Text(t.studyEntryTitle).qhText({ $0.title2 })
                    Text(t.studyEntrySubtitle(groups: Int32(count))).qhText({ $0.label.weight("Regular") }, color: { $0.inkSecondary })
                }
                Spacer(minLength: 0)
                Image(systemName: "chevron.forward").qhIcon(13, weight: .semibold).foregroundStyle(qh.colors.inkTertiary)
            }
            .frame(maxWidth: .infinity, minHeight: 64, alignment: .leading)
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .accessibilityElement(children: .combine)
        .accessibilityAddTraits(.isButton)
    }
}

// MARK: - Screen

private struct StudyPalette {
    let hl: Color, hlInk: Color, warnBox: Color, warnInk: Color, playBg: Color, dim: Color

    init(dark: Bool) {
        func c(_ light: UInt32, _ dk: UInt32) -> Color { Color(argb: dark ? dk : light) }
        hl = c(0xFFE3F0EA, 0xFF10392C)
        hlInk = c(0xFF0B5A45, 0xFF7FE0BB)
        warnBox = c(0xFFFBEFD9, 0xFF3A2C12)
        warnInk = c(0xFF7A4E0C, 0xFFF2C46B)
        playBg = c(0xFFF4EFE5, 0xFF1A2722)
        dim = c(0xFF636D68, 0xFF8A968F)
    }
}

struct SimilarStudyScreen: View {
    @Environment(\.qh) private var qh
    @Environment(Copy.self) private var copy
    let ui: SimilarStudyUi
    let onClose: () -> Void
    let onOpen: (AyahKey, Bool) -> Void
    let onCompare: (StudyGroupUi) -> Void

    private var store: SimilarStudyStore { SimilarStudyService.shared.store }

    var body: some View {
        let t = copy.similar
        let palette = StudyPalette(dark: qh.colors.isDark)
        VStack(spacing: 0) {
            topBar(t)
            if ui.insideCount > 0 { segments(t) }
            summary(t)
            ScrollView {
                LazyVStack(spacing: QhSpacing.x3) {
                    ForEach(Array(ui.groups), id: \.id) { group in
                        GroupCard(ui: ui, group: group, palette: palette, store: store, onOpen: onOpen, onCompare: onCompare)
                    }
                    if !ui.rules.isEmpty { rulesHeader(t) }
                    ForEach(Array(ui.rules), id: \.id) { rule in
                        RuleCard(ui: ui, rule: rule, palette: palette, onOpen: { onOpen($0, true) })
                    }
                }
                .padding(.horizontal, QhSpacing.x4).padding(.bottom, QhSpacing.x7)
            }
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        .background(qh.colors.bg.ignoresSafeArea())
    }

    private func topBar(_ t: SimilarCopy) -> some View {
        HStack(spacing: QhSpacing.x2) {
            Button(action: onClose) {
                Image(systemName: "chevron.backward").qhIcon(17, weight: .semibold).foregroundStyle(qh.colors.ink)
                    .frame(width: 44, height: 44)
                    .background(qh.colors.surface, in: Circle())
                    .overlay { Circle().stroke(qh.colors.hairline, lineWidth: 1) }
            }
            .buttonStyle(.plain)
            .accessibilityLabel(copy.reader.back)
            VStack(spacing: 0) {
                Text(t.studyEntryTitle).qhText({ $0.title2.weight("Bold") }).lineLimit(2).multilineTextAlignment(.center)
                    .accessibilityAddTraits(.isHeader)
                Text(ui.scopeName).qhText({ $0.label.weight("Regular") }, color: { $0.inkSecondary }).lineLimit(2).multilineTextAlignment(.center)
            }
            .frame(maxWidth: .infinity)
            Color.clear.frame(width: 44, height: 44)
        }
        .padding(.horizontal, QhSpacing.x4).padding(.top, QhSpacing.x2).padding(.bottom, QhSpacing.x1)
        .contentShape(Rectangle())
        // A pull down on the bar closes the screen (a full-screen cover has no swipe of its own).
        .gesture(DragGesture(minimumDistance: 24).onEnded { if $0.translation.height > 70, abs($0.translation.width) < 80 { onClose() } })
    }

    private func segments(_ t: SimilarCopy) -> some View {
        HStack(spacing: 3) {
            segment(t.studyTabInside(scope: ui.scope.kind, groups: ui.insideCount), on: ui.mode == .inside) { store.setMode(mode: .inside) }
            segment(t.studyTabWithQuran(groups: ui.withQuranCount), on: ui.mode == .withQuran) { store.setMode(mode: .withQuran) }
        }
        .padding(3)
        .background(qh.colors.surfaceMuted, in: RoundedRectangle(cornerRadius: 13, style: .continuous))
        .padding(.horizontal, QhSpacing.x4).padding(.top, QhSpacing.x2)
    }

    private func segment(_ label: String, on: Bool, action: @escaping () -> Void) -> some View {
        Button {
            Track.tap("similar_study_segment")
            action()
        } label: {
            Text(label).qhText({ $0.label.weight(on ? "SemiBold" : "Medium") }, color: { on ? $0.ink : $0.inkSecondary })
                .multilineTextAlignment(.center).lineLimit(2).minimumScaleFactor(0.85)
                .frame(maxWidth: .infinity, minHeight: 38)
                .padding(.vertical, 3)
                .background(on ? qh.colors.surface : Color.clear, in: RoundedRectangle(cornerRadius: 10, style: .continuous))
                .shadow(color: on ? .black.opacity(0.12) : .clear, radius: 2, y: 1)
                .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .accessibilityAddTraits(on ? [.isButton, .isSelected] : .isButton)
    }

    private func summary(_ t: SimilarCopy) -> some View {
        ViewThatFits(in: .horizontal) {
            HStack(spacing: QhSpacing.x2) { summaryText(t); Spacer(minLength: 0); legend(t) }
            VStack(alignment: .leading, spacing: QhSpacing.x1) { summaryText(t); legend(t) }.frame(maxWidth: .infinity, alignment: .leading)
        }
        .padding(.horizontal, QhSpacing.x5).padding(.top, QhSpacing.x3).padding(.bottom, QhSpacing.x2)
    }

    private func summaryText(_ t: SimilarCopy) -> some View {
        Text(t.studySummary(groups: Int32(ui.groupCount), ayahs: Int32(ui.ayahCount))).qhText({ $0.overline.weight("SemiBold") }, color: { $0.inkSecondary })
    }

    private func legend(_ t: SimilarCopy) -> some View {
        HStack(spacing: QhSpacing.x3) {
            HStack(spacing: 4) { LearnedMark(learned: true, size: 14); Text(t.studyA11yLearned).qhText({ $0.overline.weight("Regular") }, color: { $0.inkSecondary }) }
            HStack(spacing: 4) { LearnedMark(learned: false, size: 14); Text(t.studyNotLearned).qhText({ $0.overline.weight("Regular") }, color: { $0.inkSecondary }) }
        }
        .accessibilityHidden(true)
    }

    private func rulesHeader(_ t: SimilarCopy) -> some View {
        VStack(alignment: .leading, spacing: 4) {
            Text(t.studyRulesTitle).qhText({ $0.title2.weight("Bold") }).accessibilityAddTraits(.isHeader)
            Text(t.studyRulesSubtitle(scope: ui.scope.kind)).qhText({ $0.label.weight("Regular") }, color: { $0.inkSecondary })
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .padding(.horizontal, QhSpacing.x1).padding(.top, QhSpacing.x4)
    }
}

// MARK: - Parts

/// Filled green check circle (learned) or an empty ring (not yet).
private struct LearnedMark: View {
    @Environment(\.qh) private var qh
    let learned: Bool
    var size: CGFloat = 16

    var body: some View {
        ZStack {
            if learned {
                Circle().fill(qh.colors.primary)
                Image(systemName: "checkmark").font(.system(size: size * 0.5, weight: .bold)).foregroundStyle(qh.colors.onPrimary)
            } else {
                Circle().stroke(qh.colors.inkSecondary, lineWidth: 1.4).padding(0.7)
            }
        }
        .frame(width: size, height: size)
        .accessibilityHidden(true)
    }
}

/// Three small bars that move while the place is read aloud; still when Reduce Motion is on.
private struct EqualizerBars: View {
    @Environment(\.qh) private var qh
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @State private var up = false

    var body: some View {
        HStack(alignment: .bottom, spacing: 2) {
            bar(0.6, delay: 0); bar(1.0, delay: 0.2); bar(0.45, delay: 0.4)
        }
        .frame(width: 13, height: 12)
        .accessibilityHidden(true)
        .onAppear { if !reduceMotion { up = true } }
    }

    private func bar(_ rest: CGFloat, delay: Double) -> some View {
        RoundedRectangle(cornerRadius: 1.5).fill(qh.colors.primary)
            .frame(width: 3, height: 12)
            .scaleEffect(y: reduceMotion ? rest : (up ? 1 : 0.35), anchor: .bottom)
            .animation(reduceMotion ? nil : .easeInOut(duration: 0.9).repeatForever(autoreverses: true).delay(delay), value: up)
    }
}

/// Arabic words in reading order, wrapping onto lines from the right edge.
private struct TokenFlow: View {
    @Environment(\.qh) private var qh
    @ScaledMetric(relativeTo: .body) private var size: CGFloat = 23
    let tokens: [StudyToken]
    let palette: StudyPalette

    var body: some View {
        RTLWrapLayout(spacing: 7, lineSpacing: 0) {
            ForEach(Array(tokens.enumerated()), id: \.offset) { _, token in
                piece(token)
            }
        }
        .frame(maxWidth: .infinity, alignment: .trailing)
        .accessibilityHidden(true)
    }

    @ViewBuilder private func piece(_ token: StudyToken) -> some View {
        let face = ReadingPrefs.shared.face
        let style = qh.type.quranBody(face, size: size)
        // The Madinah face has no glyph for U+06DF (small high rounded zero): draw it as a sukun, like the reader does.
        let shown = QuranGlyphs.prepare(token.text, face: face)
        switch token.mark {
        case .diff:
            Text(shown).qhArabic(style, color: palette.hlInk)
                .padding(.horizontal, 4)
                .background(palette.hl, in: RoundedRectangle(cornerRadius: 6, style: .continuous))
        case .phrase:
            Text(shown).qhArabic(style, color: qh.colors.ink)
        case .ellipsis:
            Text("\u{2026}").qhArabic(style, color: palette.dim)
        default:
            Text(shown).qhArabic(style, color: palette.dim)
        }
    }
}

private struct GroupCard: View {
    @Environment(\.qh) private var qh
    @Environment(Copy.self) private var copy
    let ui: SimilarStudyUi
    let group: StudyGroupUi
    let palette: StudyPalette
    let store: SimilarStudyStore
    let onOpen: (AyahKey, Bool) -> Void
    let onCompare: (StudyGroupUi) -> Void

    var body: some View {
        let t = copy.similar
        let shown = Array(group.members.prefix(Int(group.shownCount)))
        VStack(alignment: .leading, spacing: 0) {
            header(t)
            ForEach(Array(shown.enumerated()), id: \.offset) { index, member in
                memberRow(member, index: index, t: t)
            }
            if group.hiddenCount > 0 {
                Button {
                    Track.tap("similar_study_more")
                    store.toggleExpanded(groupId: group.id)
                } label: {
                    Text(group.expanded ? t.studyLess : t.studyMore(n: group.hiddenCount))
                        .qhText({ $0.label }, color: { $0.primary })
                        .frame(minHeight: 44, alignment: .leading).padding(.horizontal, 2)
                        .contentShape(Rectangle())
                }
                .buttonStyle(.plain)
            }
            footer(t).padding(.top, QhSpacing.x2)
        }
        .padding(.horizontal, 14).padding(.vertical, QhSpacing.x3)
        .background(qh.colors.surface, in: RoundedRectangle(cornerRadius: 20, style: .continuous))
        .overlay { RoundedRectangle(cornerRadius: 20, style: .continuous).stroke(qh.colors.hairline, lineWidth: 1) }
    }

    private func header(_ t: SimilarCopy) -> some View {
        let count = ui.mode == .inside ? t.studyPlaces(n: Int32(group.members.count)) : t.studyPlaces(n: group.totalInQuran)
        return HStack(alignment: .firstTextBaseline, spacing: 6) {
            WrapLayout(spacing: 6, lineSpacing: 6) {
                chip(t.studyKind(kind: group.kind), ink: qh.colors.inkSecondary, box: qh.colors.surfaceMuted)
                if group.easy { chip(t.studyEasy, ink: palette.warnInk, box: palette.warnBox) }
            }
            Spacer(minLength: 4)
            Text(count).qhText({ $0.overline.weight("Regular") }, color: { $0.inkSecondary }).multilineTextAlignment(.trailing)
        }
        .padding(.horizontal, 2).padding(.bottom, QhSpacing.x1)
    }

    private func chip(_ text: String, ink: Color, box: Color) -> some View {
        Text(text).qhText({ $0.overline.weight("SemiBold") }, color: { _ in ink })
            .padding(.horizontal, 8).padding(.vertical, 4)
            .background(box, in: RoundedRectangle(cornerRadius: 8, style: .continuous))
    }

    private func memberRow(_ m: StudyMemberUi, index: Int, t: SimilarCopy) -> some View {
        let name = "\(m.surahName) \(m.ref.ayah)"
        return Button {
            Track.tap("similar_study_open_ayah")
            onOpen(m.ref, false)
        } label: {
            VStack(alignment: .leading, spacing: 2) {
                HStack(spacing: 6) {
                    LearnedMark(learned: m.learned, size: 14)
                    Text(name).qhText({ $0.label }).lineLimit(2)
                    if !m.inScope {
                        Text("\u{00B7} \(t.studyOutside(scope: ui.scope.kind))").qhText({ $0.overline.weight("Regular") }, color: { _ in palette.dim })
                    }
                    if m.playing { EqualizerBars().padding(.leading, 2) }
                    Spacer(minLength: 0)
                    Image(systemName: "chevron.forward").qhIcon(11, weight: .semibold).foregroundStyle(palette.dim)
                }
                TokenFlow(tokens: Array(m.tokens), palette: palette)
            }
            .padding(.horizontal, 8).padding(.top, 8).padding(.bottom, 4)
            .frame(maxWidth: .infinity, minHeight: 44, alignment: .leading)
            .background(m.playing ? palette.playBg : Color.clear, in: RoundedRectangle(cornerRadius: 12, style: .continuous))
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .padding(.horizontal, -8)
        .overlay(alignment: .top) {
            if index > 0 && !m.playing { Rectangle().fill(qh.colors.hairline).frame(height: 1) }
        }
        .accessibilityElement(children: .ignore)
        .accessibilityLabel("\(name), \(m.learned ? t.studyA11yLearned : t.studyA11yNotLearned). \(m.tokens.map(\.text).joined(separator: " "))")
        .accessibilityHint(t.studyOpenInQuran)
        .accessibilityAddTraits(.isButton)
    }

    private func footer(_ t: SimilarCopy) -> some View {
        HStack(spacing: QhSpacing.x2) {
            Button {
                Track.tap(group.playing ? "similar_study_stop" : "similar_study_play")
                store.toggleGroup(groupId: group.id)
            } label: {
                HStack(spacing: 6) {
                    Image(systemName: group.playing ? "stop.fill" : "play.fill").qhIcon(12, weight: .bold)
                    Text(group.playing ? t.studyStop : t.studyListen).qhText({ $0.label }, color: { $0.primary })
                }
                .foregroundStyle(qh.colors.primary)
                .padding(.horizontal, 14).frame(minHeight: 44)
                .background(group.playing ? palette.hl : Color.clear, in: Capsule())
                .overlay { Capsule().stroke(qh.colors.hairline, lineWidth: 1) }
                .contentShape(Capsule())
            }
            .buttonStyle(.plain)
            if group.canCompare {
                Button {
                    Track.tap("similar_study_compare")
                    onCompare(group)
                } label: {
                    HStack(spacing: 6) {
                        SimilarRings(size: 18, color: qh.colors.onPrimary)
                        Text(t.studyCompare).qhText({ $0.label }, color: { $0.onPrimary })
                    }
                    .padding(.horizontal, 16).frame(minHeight: 44)
                    .background(qh.colors.primary, in: Capsule())
                    .contentShape(Capsule())
                }
                .buttonStyle(.plain)
            } else {
                Text(t.studyCompareHint).qhText({ $0.overline.weight("Regular") }, color: { _ in palette.dim })
                    .frame(maxWidth: .infinity, alignment: .leading)
            }
            Spacer(minLength: 0)
        }
    }
}

private struct RuleCard: View {
    @Environment(\.qh) private var qh
    @Environment(Copy.self) private var copy
    let ui: SimilarStudyUi
    let rule: StudyRuleUi
    let palette: StudyPalette
    let onOpen: (AyahKey) -> Void

    var body: some View {
        let t = copy.similar
        let kind = ui.scope.kind
        let usualNote = rule.usualInScope > 0
            ? "\(t.studyTimesInQuran(n: rule.usualTotal)) \u{00B7} \(t.studyInScope(scope: kind, n: rule.usualInScope))"
            : t.studyTimesInQuran(n: rule.usualTotal)
        VStack(alignment: .leading, spacing: QhSpacing.x2) {
            Text(t.studyUsual).qhText({ $0.overline }, color: { $0.inkSecondary })
            TokenFlow(tokens: Array(rule.usual.tokens), palette: palette)
            Text(usualNote).qhText({ $0.overline.weight("Regular") }, color: { $0.inkSecondary })
            ForEach(Array(rule.exceptions.enumerated()), id: \.offset) { _, ex in
                Rectangle().fill(qh.colors.hairline).frame(height: 1)
                Text(t.studyExcept).qhText({ $0.overline }, color: { _ in palette.warnInk })
                TokenFlow(tokens: Array(ex.form.tokens), palette: palette)
                WrapLayout(spacing: QhSpacing.x2, lineSpacing: QhSpacing.x1) {
                    ForEach(Array(ex.places.enumerated()), id: \.offset) { _, place in
                        Button {
                            Track.tap("similar_study_open_rule")
                            onOpen(place.ref)
                        } label: {
                            Text("\(place.surahName) \(place.ref.ayah)").qhText({ $0.label }, color: { $0.primary })
                                .padding(.horizontal, 12).frame(minHeight: 44)
                                .background(qh.colors.surfaceMuted, in: Capsule())
                                .contentShape(Capsule())
                        }
                        .buttonStyle(.plain)
                        .accessibilityHint(t.studyOpenInQuran)
                    }
                }
                if ex.moreOutside > 0 {
                    Text(t.studyMoreOutside(scope: kind, n: ex.moreOutside)).qhText({ $0.overline.weight("Regular") }, color: { $0.inkSecondary })
                }
            }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .padding(.horizontal, QhSpacing.x4).padding(.vertical, QhSpacing.x3)
        .background(qh.colors.surface, in: RoundedRectangle(cornerRadius: 20, style: .continuous))
        .overlay { RoundedRectangle(cornerRadius: 20, style: .continuous).stroke(qh.colors.hairline, lineWidth: 1) }
    }
}

/// Lays children out from the right edge to the left and wraps at the width offered (the lines of Arabic text).
private struct RTLWrapLayout: Layout {
    var spacing: CGFloat = 7
    var lineSpacing: CGFloat = 0

    func sizeThatFits(proposal: ProposedViewSize, subviews: Subviews, cache: inout ()) -> CGSize {
        arrange(width: proposal.width ?? .infinity, subviews: subviews).size
    }

    func placeSubviews(in bounds: CGRect, proposal: ProposedViewSize, subviews: Subviews, cache: inout ()) {
        let result = arrange(width: bounds.width, subviews: subviews)
        for (i, frame) in result.frames.enumerated() {
            subviews[i].place(at: CGPoint(x: bounds.maxX - frame.origin.x - frame.width, y: bounds.minY + frame.origin.y), proposal: .unspecified)
        }
    }

    private func arrange(width: CGFloat, subviews: Subviews) -> (size: CGSize, frames: [CGRect]) {
        var frames: [CGRect] = []
        var x: CGFloat = 0, y: CGFloat = 0, lineHeight: CGFloat = 0, maxX: CGFloat = 0
        for view in subviews {
            let size = view.sizeThatFits(.unspecified)
            if x > 0, x + size.width > width { x = 0; y += lineHeight + lineSpacing; lineHeight = 0 }
            frames.append(CGRect(origin: CGPoint(x: x, y: y), size: size))
            x += size.width + spacing
            lineHeight = max(lineHeight, size.height)
            maxX = max(maxX, x - spacing)
        }
        return (CGSize(width: width.isFinite ? width : maxX, height: y + lineHeight), frames)
    }
}
