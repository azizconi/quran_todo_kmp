import ComposeApp
import SwiftUI

enum TodayCardStyle {
    /// The SF Symbol of a card (the sheet "Add a card" and the link cards). No star shapes.
    static func icon(_ card: TodayCardId) -> String {
        switch card {
        case .continue: return "book"
        case .khatm: return "calendar"
        case .meaningFeed: return "text.quote"
        case .dayAyah: return "sun.max"
        case .lesson: return "graduationcap"
        case .plan: return "flag"
        case .review: return "arrow.triangle.2.circlepath"
        case .progress: return "chart.bar"
        case .notes: return "note.text"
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
            link(card, subtitle: copy.today.meaningToday(count: ui.goals.ayahs)) { actions.openFeed(0, 0) }
        case .dayAyah:
            link(card, subtitle: "\(ui.dayAyah.surah):\(ui.dayAyah.ayah) · \(copy.today.cardHint(card: card))") {
                actions.openDayAyah(Int(ui.dayAyah.surah), Int(ui.dayAyah.ayah))
            }
        }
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
                LessonCardView(card: lesson, home: home, listenOpen: $listenOpen, confirmResume: $confirmResume,
                               zoomSourceID: QhZoomID.lesson)
            }
            .qhZoomSource(QhZoomID.lesson)
        } else {
            Skeleton(shape: qh.shapes.lgShape).frame(height: 196)
        }
    }

    // MARK: Continue (motion #1)

    @ViewBuilder private var continueCard: some View {
        let item = home.ui.value.continueItem
        let face = ReadingPrefs.shared.face
        let fresh = item?.isFresh ?? true
        let title = item.map { fresh ? $0.name : "\($0.name) \($0.surah):\($0.ayah)" } ?? copy.today.cardTitle(card: .continue)
        QhCard(style: .hero, padding: QhSpacing.cardLarge) {
            Button {
                guard let item else { return }
                actions.openReader(item, reduced ? nil : QhZoomID.continueReading)
            } label: {
                VStack(alignment: .leading, spacing: QhSpacing.x2) {
                    Text(copy.today.cardTitle(card: .continue).uppercased()).qhText({ $0.overline }, color: { $0.primary })
                        .fixedSize(horizontal: false, vertical: true)
                    Text(title).qhText({ $0.headline }).multilineTextAlignment(.leading).fixedSize(horizontal: false, vertical: true)
                    if let arabic = ui.continueArabic, !fresh {
                        Text(QuranGlyphs.prepare(arabic, face: face))
                            .qhArabic(qh.type.quranBody(face, size: 24), color: qh.colors.ink)
                            .multilineTextAlignment(.trailing)
                            .lineLimit(3)
                            .frame(maxWidth: .infinity, alignment: .trailing)
                            .environment(\.layoutDirection, .rightToLeft)
                    } else {
                        Text(copy.today.continueFresh).qhText({ $0.callout }, color: { $0.inkSecondary })
                            .multilineTextAlignment(.leading).fixedSize(horizontal: false, vertical: true)
                    }
                    if let item, !fresh {
                        QhLinearProgress(progress: Double(item.progress), trackColor: qh.colors.surface.opacity(0.7))
                            .padding(.top, QhSpacing.x1).accessibilityHidden(true)
                    }
                }
                .frame(maxWidth: .infinity, alignment: .leading)
                .contentShape(Rectangle())
            }
            .buttonStyle(.plain)
            .disabled(!(item?.canOpen ?? false))
            .accessibilityElement(children: .ignore)
            .accessibilityLabel(fresh ? "\(copy.today.cardTitle(card: .continue)). \(copy.today.continueFresh)"
                                : "\(copy.today.cardTitle(card: .continue)). \(title)")
            .accessibilityAddTraits(.isButton)
        }
        .qhZoomSource(QhZoomID.continueReading)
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
                    .offset(x: -10, y: -10)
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
