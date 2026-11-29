import ComposeApp
import SwiftUI

/// The cards of the Today screen as the mockups draw them: radius 26 without a hairline, the solid green «Continue» card, the lesson as
/// one row, the card of the meanings with the ayah in large type, and the half-width pair «Khatm» / «My plan».

enum MockCard {
    static let radius: CGFloat = 26
    static var shape: RoundedRectangle { RoundedRectangle(cornerRadius: radius, style: .continuous) }
}

/// The colour of the ring of each goal (mockup): green for reading, blue for the meaning, gold for the lesson.
func goalRingColor(_ goal: Goal, _ qh: QhTheme) -> Color {
    let dark = qh.colors.isDark
    switch goal {
    case .read: return qh.colors.primary
    case .meaning: return dark ? Color(argb: 0xFF7FB3C9) : Color(argb: 0xFF3F7F9A)
    case .memorize: return dark ? qh.colors.gold : Color(argb: 0xFFA97B2C)
    }
}

/// A white (surface) card of radius 26 that draws its own background.
struct MockSurface<Content: View>: View {
    @Environment(\.qh) private var qh
    var color: Color? = nil
    var padding: EdgeInsets = EdgeInsets(top: 16, leading: 16, bottom: 16, trailing: 16)
    @ViewBuilder var content: () -> Content

    var body: some View {
        VStack(alignment: .leading, spacing: 0, content: content)
            .padding(padding)
            // Tall enough for its neighbour: the pair «My plan» | «Khatm» is one height (alone in a list it stays as high as its content).
            .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .topLeading)
            .background(color ?? qh.colors.surface, in: MockCard.shape)
            .contentShape(MockCard.shape)
    }
}

/// A whole card that is one button.
struct MockButton<Content: View>: View {
    var highlight = false
    let action: () -> Void
    @ViewBuilder var content: () -> Content

    var body: some View {
        Button(action: action, label: content)
            .buttonStyle(QhPressStyle(shape: AnyShape(MockCard.shape), highlight: highlight))
    }
}

// MARK: - Continue reading (solid green)

struct ContinueGreenCard: View {
    let item: ContinueUi
    let arabic: String?
    let onOpen: () -> Void

    @Environment(Copy.self) private var copy
    @Environment(\.qh) private var qh

    var body: some View {
        let on = qh.colors.onPrimary
        let title = item.isFresh ? item.name : "\(item.name) · \(item.surah):\(item.ayah)"
        let percent = Int((item.juzProgress * 100).rounded())
        MockButton(action: onOpen) {
            MockSurface(color: qh.colors.primary, padding: EdgeInsets(top: 16, leading: 18, bottom: 18, trailing: 18)) {
                Text(copy.today.cardTitle(card: .continue)).qhText({ $0.label }, color: { _ in on.opacity(0.78) })
                Text(title).qhText({ $0.title2 }, color: { _ in on }).font(.system(size: 20, weight: .semibold))
                    .fixedSize(horizontal: false, vertical: true)
                if let arabic, !arabic.isEmpty {
                    let face = ReadingPrefs.shared.face
                    // One line, clipped at the edge (never an ellipsis in the middle of the ayah).
                    Text(QuranGlyphs.prepare(arabic, face: face))
                        .qhArabic(qh.type.quranBody(face, size: 24), color: on)
                        .lineLimit(1)
                        .frame(maxWidth: .infinity, alignment: .leading)
                        .clipped()
                        .environment(\.layoutDirection, .rightToLeft)
                        .padding(.top, 4)
                }
                if item.isFresh {
                    Text(copy.today.continueFresh).qhText({ $0.label }, color: { _ in on.opacity(0.9) }).padding(.top, 6)
                } else if item.juz > 0 {
                    HStack(spacing: 10) {
                        GeometryReader { proxy in
                            ZStack(alignment: .leading) {
                                Capsule().fill(on.opacity(0.25))
                                Capsule().fill(on).frame(width: proxy.size.width * CGFloat(min(max(item.juzProgress, 0), 1)))
                            }
                        }
                        .frame(height: 4)
                        Text(copy.today.continueJuz(juz: item.juz, percent: Int32(percent)))
                            .qhText({ $0.label }, color: { _ in on.opacity(0.9) })
                            .fixedSize(horizontal: true, vertical: false)
                    }
                    .padding(.top, 6)
                }
            }
        }
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(item.isFresh ? "\(title). \(copy.today.continueFresh)" : "\(copy.today.cardTitle(card: .continue)). \(title). \(copy.today.continueJuz(juz: item.juz, percent: Int32(percent)))")
        .accessibilityAddTraits(.isButton)
    }
}

// MARK: - Lesson (one row)

struct LessonRowCard: View {
    let card: LessonCardUi
    let onOpen: () -> Void

    @Environment(Copy.self) private var copy
    @Environment(\.qh) private var qh

    /// The row shows a lesson that waits; the other faces (done, no plan, paused, returning) keep the full lesson card.
    static func fits(_ card: LessonCardUi) -> Bool {
        guard !card.lines.isEmpty else { return false }
        return card.state != .done && card.state != .noPlan && card.state != .paused && card.state != .planFinished && card.state != .returning
    }

    var body: some View {
        let line = card.lines.first(where: { $0.kind == .theNew }) ?? card.lines.first
        let place = line.map { copy.today.lessonPlace(surahName: $0.surahName, start: $0.startAyah, end: $0.endAyah) }
        let subtitle = [place, card.minutes > 0 ? "≈\(copy.today.minutesShort(minutes: card.minutes))" : nil].compactMap { $0 }.joined(separator: " · ")
        MockButton(action: onOpen) {
            MockSurface(padding: EdgeInsets(top: 14, leading: 16, bottom: 14, trailing: 14)) {
                HStack(spacing: 12) {
                    VStack(alignment: .leading, spacing: 0) {
                        Text(copy.today.cardTitle(card: .lesson)).qhText({ $0.title2 }).multilineTextAlignment(.leading)
                            .fixedSize(horizontal: false, vertical: true)
                        if !subtitle.isEmpty {
                            Text(subtitle).qhText({ $0.callout }, color: { $0.inkSecondary }).multilineTextAlignment(.leading)
                                .fixedSize(horizontal: false, vertical: true)
                        }
                    }
                    Spacer(minLength: 0)
                    Text(copy.today.lessonStart).qhText({ $0.callout }, color: { $0.primary }).fontWeight(.semibold)
                        .padding(.horizontal, 18).frame(minHeight: 36)
                        .background(qh.colors.primaryContainer, in: Capsule())
                }
            }
        }
        .accessibilityElement(children: .ignore)
        .accessibilityLabel("\(copy.today.cardTitle(card: .lesson)). \(subtitle)")
        .accessibilityAddTraits(.isButton)
    }
}

// MARK: - Browse the meanings

struct MeaningFeedCard: View {
    let ui: TodayUi_
    let onOpen: () -> Void

    @Environment(Copy.self) private var copy
    @Environment(\.qh) private var qh

    var body: some View {
        let count = Int(ui.strip.rings.first(where: { $0.goal == .meaning })?.target ?? ui.goals.ayahs)
        let feed = ui.feedAyah
        MockButton(action: onOpen) {
            MockSurface {
                HStack {
                    Text(copy.today.cardTitle(card: .meaningFeed)).qhText({ $0.title2 })
                    Spacer(minLength: 0)
                    Image(systemName: "chevron.forward").qhIcon(13, weight: .semibold, relativeTo: .footnote)
                        .foregroundStyle(qh.colors.inkTertiary).accessibilityHidden(true)
                }
                // The translation is never cut and never edited.
                Text(feed.map { "«\($0.translation.trimmingCharacters(in: .whitespacesAndNewlines))»" } ?? copy.today.meaningFeedFallback)
                    .font(.system(size: 20)).foregroundStyle(qh.colors.ink)
                    .multilineTextAlignment(.leading)
                    .fixedSize(horizontal: false, vertical: true)
                    .padding(.top, 8)
                HStack(alignment: .firstTextBaseline) {
                    Text(feed.map { "\($0.surah):\($0.ayah)" } ?? "")
                    Spacer(minLength: 8)
                    if count > 0 { Text(copy.today.meaningToday(count: Int32(count))).multilineTextAlignment(.trailing) }
                }
                .qhText({ $0.label }, color: { $0.inkTertiary }).fontWeight(.regular)
                .padding(.top, 8)
            }
        }
        .accessibilityElement(children: .combine)
        .accessibilityAddTraits(.isButton)
    }
}

// MARK: - Khatm + My plan (half cards)

struct KhatmHalfCard: View {
    let ui: TodayUi_
    let onOpen: () -> Void

    @Environment(Copy.self) private var copy
    @Environment(\.qh) private var qh
    @LazyModel private var model = KhatmModel()

    var body: some View {
        let khatm = model.ui.value
        let fraction = khatm.state.map { KhatmDayInfo(state: $0, today: Int(khatm.today)).fraction } ?? 0
        let percent = Int((fraction * 100).rounded())
        let gold = goalRingColor(.memorize, qh)
        MockButton(action: onOpen) {
            MockSurface {
                ZStack {
                    Circle().stroke(qh.colors.isDark ? qh.colors.surfaceMuted : Color(argb: 0xFFF6EEDD), lineWidth: 6)
                    Circle().trim(from: 0, to: max(CGFloat(fraction), 0.0001))
                        .stroke(gold, style: StrokeStyle(lineWidth: 6, lineCap: .round)).rotationEffect(.degrees(-90))
                    if khatm.state != nil {
                        Text("\(percent) %").font(.system(size: 13, weight: .bold)).foregroundStyle(gold).minimumScaleFactor(0.7)
                    }
                }
                .frame(width: 56, height: 56)
                .accessibilityHidden(true)
                Text(copy.today.cardTitle(card: .khatm)).qhText({ $0.title2 }).padding(.top, 10)
                Text(khatm.state != nil ? copy.today.khatmDaily(pages: ui.goals.pages) : copy.today.pathMakeKhatm)
                    .qhText({ $0.label }, color: { $0.inkSecondary }).fontWeight(.regular)
                    .multilineTextAlignment(.leading).fixedSize(horizontal: false, vertical: true)
            }
            .frame(maxHeight: .infinity, alignment: .topLeading)
        }
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(copy.today.cardTitle(card: .khatm) + (khatm.state != nil ? " \(percent) %" : ""))
        .accessibilityAddTraits(.isButton)
    }
}

struct PlanHalfCard: View {
    let row: PlanRowUi?
    let onOpen: () -> Void

    @Environment(Copy.self) private var copy
    @Environment(\.qh) private var qh

    var body: some View {
        MockButton(action: onOpen) {
            MockSurface {
                Text(copy.today.cardTitle(card: .plan)).qhText({ $0.label }, color: { $0.inkSecondary })
                if let row {
                    let share = row.total > 0 ? min(max(Double(row.covered) / Double(row.total), 0), 1) : 0
                    Text(copy.progress.scopeName(scope: row.scope)).qhText({ $0.title2 }).multilineTextAlignment(.leading)
                        .fixedSize(horizontal: false, vertical: true).padding(.top, 10)
                    GeometryReader { proxy in
                        ZStack(alignment: .leading) {
                            Capsule().fill(qh.colors.hairline)
                            Capsule().fill(qh.colors.primary).frame(width: proxy.size.width * share)
                        }
                    }
                    .frame(height: 4).padding(.top, 10)
                    Text(copy.today.planShare(covered: row.covered, total: row.total))
                        .qhText({ $0.label }, color: { $0.inkSecondary }).fontWeight(.regular).padding(.top, 10)
                } else {
                    Text(copy.today.makePlan).qhText({ $0.title2 }, color: { $0.primary }).padding(.top, 10)
                }
            }
            .frame(maxHeight: .infinity, alignment: .topLeading)
        }
        .accessibilityElement(children: .combine)
        .accessibilityAddTraits(.isButton)
    }
}

// MARK: - Edit mode

/// The tile colour of a collapsed row (mockup): solid green for Continue, gold for Khatm, soft green for the rest.
enum EditTile { case soft, solid, gold }

/// One collapsed row of the edit mode: at least 58pt, a 36pt tile with the icon, the name and a caption. The system reorder handle sits
/// at the right edge of the row.
struct EditCollapsedRow: View {
    let title: String
    let subtitle: String
    let icon: String
    let tile: EditTile

    @Environment(\.qh) private var qh

    var body: some View {
        let colors = qh.colors
        let bg: Color = {
            switch tile {
            case .soft: return colors.primaryContainer
            case .solid: return colors.primary
            case .gold: return colors.isDark ? colors.surfaceMuted : Color(argb: 0xFFF6EEDD)
            }
        }()
        let fg: Color = {
            switch tile {
            case .soft: return colors.primary
            case .solid: return colors.onPrimary
            case .gold: return colors.isDark ? colors.gold : Color(argb: 0xFF7A5A1E)
            }
        }()
        HStack(spacing: 12) {
            Image(systemName: icon).qhIcon(18, weight: .semibold, relativeTo: .body).foregroundStyle(fg)
                .frame(width: 36, height: 36).background(bg, in: RoundedRectangle(cornerRadius: 10, style: .continuous))
                .accessibilityHidden(true)
            VStack(alignment: .leading, spacing: 0) {
                Text(title).qhText({ $0.callout }).fontWeight(.semibold).multilineTextAlignment(.leading)
                    .fixedSize(horizontal: false, vertical: true)
                Text(subtitle).qhText({ $0.label }, color: { $0.inkSecondary }).fontWeight(.regular).multilineTextAlignment(.leading)
                    .fixedSize(horizontal: false, vertical: true)
            }
            Spacer(minLength: 0)
        }
        .padding(.vertical, 8).padding(.leading, 18).padding(.trailing, 14)
        .frame(maxWidth: .infinity, minHeight: 58, alignment: .leading)
        .background(colors.surface, in: RoundedRectangle(cornerRadius: 22, style: .continuous))
    }
}
