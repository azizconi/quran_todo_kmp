import ComposeApp
import SwiftUI

/// "Add a card" (mockup): the segments All / Read / Understand / Memorize, then one row per card with a small preview, the name, the hint
/// and a round "+" (a check for a card that is on the screen already). A tap adds the card at the end; the sheet stays open.
struct AddCardSheet: View {
    let model: TodayModel
    let actions: TodayActions
    let onDismiss: () -> Void

    @Environment(Copy.self) private var copy
    @Environment(\.qh) private var qh
    @State private var segment = 0

    /// The order of the library in the sheet (the mockup: Khatm, Ayah of the day, Notes, Review, My surahs, Progress, Listen, then the rest).
    private static let order: [TodayCardId] = [
        .khatm, .dayAyah, .notes, .review, .mySurahs, .progress, .listen, .continue, .meaningFeed, .lesson, .plan,
    ]

    var body: some View {
        let ui = model.ui.value
        let shown = Set(Array(ui.cards))
        let enabled = ui.goals.enabled
        let goal: Goal? = segment == 0 ? nil : todayGoalOrder[segment - 1]
        let cards = Self.order.filter { card in
            let allowed = card.goal.map { enabled.contains($0) } ?? true
            return allowed && (goal == nil || card.goal == goal)
        }
        let labels = [copy.today.addAll] + todayGoalOrder.map { copy.today.goalName(goal: $0) }
        NavigationStack {
            ScrollView {
                VStack(spacing: QhSpacing.x3) {
                    QhSegmentedControl(options: labels, selection: Track.bind($segment, "today_segment"))
                    if cards.isEmpty {
                        Text(copy.today.addSheetEmpty).qhText({ $0.body }, color: { $0.inkSecondary })
                            .frame(maxWidth: .infinity, alignment: .leading)
                    }
                    VStack(spacing: 8) {
                        ForEach(cards, id: \.self) { card in row(card, added: shown.contains(card)) }
                    }
                    Button { Track.tap("today_on_dismiss");
                        onDismiss()
                        DispatchQueue.main.asyncAfter(deadline: .now() + 0.35, execute: actions.openMyGoals)
                    } label: {
                        HStack {
                            Text(copy.today.addSheetGoalsLink).qhText({ $0.callout }, color: { $0.primary })
                                .multilineTextAlignment(.leading)
                            Spacer(minLength: QhSpacing.x2)
                            Image(systemName: "chevron.forward").qhIcon(13, weight: .semibold, relativeTo: .footnote)
                                .foregroundStyle(qh.colors.inkTertiary).accessibilityHidden(true)
                        }
                        .frame(minHeight: QhSpacing.minTouch)
                        .contentShape(Rectangle())
                    }
                    .buttonStyle(.plain)
                }
                .padding(.horizontal, QhSpacing.x3)
                .padding(.bottom, QhSpacing.x4)
            }
            .qhListBackground()
            .navigationTitle(copy.today.addCard)
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .confirmationAction) { Button(copy.today.done) { Track.tap("today_add_card_done"); onDismiss() } }
            }
        }
        .presentationDetents([.medium, .large])
        .trackDismiss()
        .presentationDragIndicator(.visible)
    }

    private func row(_ card: TodayCardId, added: Bool) -> some View {
        let title = copy.today.cardTitle(card: card)
        return HStack(spacing: 12) {
            CardPreview(card: card)
            VStack(alignment: .leading, spacing: 0) {
                Text(title).qhText({ $0.callout }).fontWeight(.semibold).multilineTextAlignment(.leading)
                    .fixedSize(horizontal: false, vertical: true)
                Text(copy.today.cardHint(card: card)).qhText({ $0.label }, color: { $0.inkSecondary }).fontWeight(.regular)
                    .multilineTextAlignment(.leading).fixedSize(horizontal: false, vertical: true)
            }
            Spacer(minLength: QhSpacing.x2)
            if added {
                Image(systemName: "checkmark").font(.system(size: 14, weight: .bold)).foregroundStyle(qh.colors.primary)
                    .frame(width: 34, height: 34).background(qh.colors.primaryContainer, in: Circle())
                    .accessibilityLabel(copy.today.addAlready)
            } else {
                Button { Track.tap("today_plus");
                    QhHaptics.shared.perform(.tick)
                    withQhAnimation(QhMotion.snappy) { model.vm.addCard(id: card, source: TodayPlace.sheet) }
                } label: {
                    Image(systemName: "plus").font(.system(size: 15, weight: .bold)).foregroundStyle(qh.colors.onPrimary)
                        .frame(width: 34, height: 34).background(qh.colors.primary, in: Circle())
                        .frame(width: QhSpacing.minTouch, height: QhSpacing.minTouch)
                        .contentShape(Rectangle())
                }
                .buttonStyle(.plain)
                .accessibilityLabel("\(copy.today.addCard): \(title)")
            }
        }
        .padding(.leading, 10).padding(.trailing, 12).padding(.vertical, 8)
        .frame(maxWidth: .infinity, minHeight: 62, alignment: .leading)
        .background(qh.colors.surface, in: RoundedRectangle(cornerRadius: 20, style: .continuous))
        .accessibilityElement(children: .contain)
    }
}

/// The small picture of a card (84x46): a few bars and tiles that look like the card, never text.
private struct CardPreview: View {
    let card: TodayCardId
    @Environment(\.qh) private var qh

    var body: some View {
        let c = qh.colors
        let bar = c.inkTertiary.opacity(0.55)
        let shape = RoundedRectangle(cornerRadius: 12, style: .continuous)
        ZStack {
            switch card {
            case .continue:
                RoundedRectangle(cornerRadius: 8, style: .continuous).fill(c.primary).frame(width: 60, height: 28)
            case .khatm:
                Circle().stroke(c.gold, lineWidth: 5).frame(width: 28, height: 28)
            case .meaningFeed, .notes:
                VStack(alignment: .leading, spacing: 5) {
                    Capsule().fill(bar).frame(width: 56, height: 5)
                    Capsule().fill(c.hairline).frame(width: 40, height: 5)
                    Capsule().fill(c.hairline).frame(width: 48, height: 5)
                }
            case .dayAyah:
                VStack(alignment: .trailing, spacing: 5) {
                    Capsule().fill(c.ink).frame(width: 60, height: 4)
                    Capsule().fill(c.ink).frame(width: 44, height: 4)
                    Capsule().fill(bar).frame(width: 52, height: 3)
                }
            case .lesson:
                HStack(spacing: 6) {
                    Capsule().fill(bar).frame(width: 34, height: 5)
                    Capsule().fill(c.primaryContainer).frame(width: 16, height: 10)
                }
            case .plan:
                VStack(alignment: .leading, spacing: 6) {
                    Capsule().fill(bar).frame(width: 40, height: 5)
                    Capsule().fill(c.hairline).frame(width: 52, height: 4)
                        .overlay(alignment: .leading) { Capsule().fill(c.primary).frame(width: 14, height: 4) }
                }
            case .review:
                Capsule().fill(c.hairline).frame(width: 30, height: 5)
            case .mySurahs:
                HStack(spacing: 4) {
                    RoundedRectangle(cornerRadius: 5, style: .continuous).fill(c.primaryContainer).frame(width: 16, height: 20)
                    RoundedRectangle(cornerRadius: 5, style: .continuous).fill(c.primary).frame(width: 16, height: 20)
                    RoundedRectangle(cornerRadius: 5, style: .continuous).fill(c.primaryContainer).frame(width: 16, height: 20)
                }
            case .progress:
                HStack(alignment: .bottom, spacing: 4) {
                    ForEach(Array([10.0, 16, 12, 22, 18].enumerated()), id: \.offset) { i, h in
                        RoundedRectangle(cornerRadius: 3, style: .continuous).fill(c.primary.opacity(i % 2 == 0 ? 0.35 : 0.6))
                            .frame(width: 8, height: h)
                    }
                }
                .frame(height: 26)
            case .listen:
                Image(systemName: "headphones").font(.system(size: 20, weight: .semibold)).foregroundStyle(c.primary)
            }
        }
        .frame(width: 84, height: 46)
        .background(c.bg, in: shape)
        .overlay(shape.strokeBorder(c.hairline, lineWidth: 0.5))
        .accessibilityHidden(true)
    }
}
