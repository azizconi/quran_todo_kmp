import ComposeApp
import SwiftUI

enum TodayCardStyle {
    /// The SF Symbol of a card (the sheet "Add a card" and the link cards). No star shapes.
    static func icon(_ card: TodayCardId) -> String {
        switch card {
        case .continue: return "book"
        case .khatm: return "calendar"
        case .meaningFeed: return "text.quote"
        case .dayAyah: return "text.book.closed"
        case .lesson: return "graduationcap"
        case .plan: return "flag"
        case .review: return "arrow.triangle.2.circlepath"
        case .progress: return "chart.bar"
        case .notes: return "note.text"
        case .mySurahs: return "list.bullet.rectangle"
        case .listen: return "headphones"
        }
    }
}

/// The content of one card of the screen. Every tap goes through `TodayActions`.
struct TodayCardContent: View {
    let card: TodayCardId
    let ui: TodayUi_
    let home: HomeModel
    let actions: TodayActions
    @Binding var listenOpen: Bool
    @Binding var confirmResume: Bool

    @Environment(Copy.self) private var copy
    @Environment(\.qh) private var qh
    @Environment(\.qhReduceMotion) private var reduced

    var body: some View {
        switch card {
        case .continue: continueCard
        case .lesson: lessonCard
        case .khatm:
            KhatmHomeCards(onOpenKhatm: actions.openKhatm, onOpenKhatmPicker: actions.openKhatmPicker, onOpenMushaf: actions.openMushaf)
        case .plan:
            QhCard(padding: QhSpacing.card) {
                PlanRowView(row: home.ui.value.planRow, onTap: actions.openPlan)
            }
        case .review:
            link(card, subtitle: copy.today.cardHint(card: card)) { actions.openLesson(nil) }
        case .progress:
            link(card, subtitle: copy.today.cardHint(card: card), action: actions.openProgress)
        case .notes:
            link(card, subtitle: copy.today.cardHint(card: card), action: actions.openNotes)
        case .meaningFeed:
            // Opens «Листать» at the one shared place (surah 0 = continue there).
            link(card, subtitle: meaningSubtitle(ui)) { actions.openFeed(0, 0) }
        // Phase 4 stubs (package K): the real cards come with package IT.
        case .mySurahs:
            link(card, subtitle: copy.today.mySurahsSummary(learning: ui.mySurahs.learning, learned: ui.mySurahs.learned), action: actions.openMySurahs)
        case .listen:
            EmptyView()
        case .dayAyah:
            link(card, subtitle: "\(ui.dayAyah.surah):\(ui.dayAyah.ayah) · \(copy.today.cardHint(card: card))") {
                actions.openDayAyah(Int(ui.dayAyah.surah), Int(ui.dayAyah.ayah))
            }
        }
    }

    /// "Seen N of M ayahs" from the meaning ring; the plain target line when the ring is not on the strip.
    private func meaningSubtitle(_ ui: TodayUi_) -> String {
        let progress: String
        if let ring = ui.strip.rings.first(where: { $0.goal == .meaning }) {
            progress = copy.today.meaningProgress(seen: ring.current, target: ring.target)
        } else {
            progress = copy.today.meaningToday(count: ui.goals.ayahs)
        }
        // The ayah of the shared place first: «Аль-Бакара · 255 · …».
        if let item = home.ui.value.continueItem, !item.isFresh {
            return "\(copy.reading.quranFrom(name: item.name, ayah: item.ayah)) · \(progress)"
        }
        return progress
    }

    private func link(_ card: TodayCardId, subtitle: String, action: @escaping () -> Void) -> some View {
        QhCard(padding: QhSpacing.card) {
            LessonLinkRow(icon: TodayCardStyle.icon(card), title: copy.today.cardTitle(card: card), subtitle: subtitle, action: action)
        }
    }

    // MARK: Lesson (motion #2)

    @ViewBuilder private var lessonCard: some View {
        if let lesson = home.ui.value.lesson {
            QhCard(padding: QhSpacing.card) {
                VStack(alignment: .leading, spacing: QhSpacing.x2) {
                    Text(copy.today.lessonCardTitle.uppercased()).qhText({ $0.overline }, color: { $0.primary })
                        .fixedSize(horizontal: false, vertical: true)
                        .accessibilityAddTraits(.isHeader)
                    LessonCardView(card: lesson, home: home, listenOpen: $listenOpen, confirmResume: $confirmResume,
                                   zoomSourceID: QhZoomID.lesson)
                }
            }
            .qhZoomSource(QhZoomID.lesson)
        } else {
            Skeleton(shape: qh.shapes.lgShape).frame(height: 196)
        }
    }

    // MARK: Continue (motion #1)

    /// The same hero as the Quran tab (`ContinueRowView`): overline, Arabic surah name, page and ayah line, chevron and "Listen", plus
    /// the ayah where the person stopped (as on Android).
    @ViewBuilder private var continueCard: some View {
        if let item = home.ui.value.continueItem {
            ContinueRowView(item: item, playing: isPlaying(item.surah), arabicLine: ui.continueArabic) {
                actions.openReader(item, reduced ? nil : QhZoomID.continueReading)
            } onListen: {
                home.listen(surah: Int(item.surah), readAyah: Int(item.ayah))
            }
            .qhZoomSource(QhZoomID.continueReading)
        } else {
            Skeleton(shape: qh.shapes.lgShape).frame(height: 150)
        }
    }

    private func isPlaying(_ surah: Int32) -> Bool {
        guard let player = home.player.value else { return false }
        return player.surah == surah && player.isPlaying
    }
}

/// Edit-mode look of a card (motion #7): it wiggles (`+-1.2 deg`, 0.13 s, each card with its own phase), or, under Reduce Motion, gets a
/// stroke frame; a "-" button at the corner removes it. The card does not react to taps while editing.
struct TodayEditChrome<Content: View>: View {
    let editing: Bool
    let index: Int
    let removeLabel: String
    let onRemove: () -> Void
    @ViewBuilder var content: () -> Content

    @Environment(\.qh) private var qh
    @Environment(\.qhReduceMotion) private var reduced
    @State private var tilt = false

    var body: some View {
        let amplitude = (index % 2 == 0 ? 1.2 : -1.2)
        content()
            .allowsHitTesting(!editing)
            .overlay {
                if editing && reduced {
                    RoundedRectangle(cornerRadius: 20, style: .continuous)
                        .strokeBorder(qh.colors.primary.opacity(0.6), style: StrokeStyle(lineWidth: 2, dash: [6, 4]))
                        .allowsHitTesting(false)
                }
            }
            .overlay(alignment: .topLeading) {
                if editing {
                    Button(action: onRemove) {
                        Image(systemName: "minus.circle.fill").qhIcon(26, weight: .regular, relativeTo: .title2)
                            .symbolRenderingMode(.palette)
                            .foregroundStyle(qh.colors.onDanger, qh.colors.danger)
                            .frame(width: QhSpacing.minTouch, height: QhSpacing.minTouch)
                            .contentShape(Rectangle())
                    }
                    .buttonStyle(.plain)
                    .offset(x: -22, y: -22)
                    .accessibilityLabel(removeLabel)
                    .transition(.scale.combined(with: .opacity))
                }
            }
            .rotationEffect(.degrees(editing && !reduced ? (tilt ? amplitude : -amplitude) : 0))
            .onChange(of: editing, initial: true) { _, now in
                if now && !reduced {
                    let delay = Double(index % 5) * 0.03
                    withAnimation(.easeInOut(duration: 0.13).repeatForever(autoreverses: true).delay(delay)) { tilt = true }
                } else {
                    withAnimation(nil) { tilt = false }
                }
            }
    }
}
