import ComposeApp
import SwiftUI

/// "Add a card": the cards that are not on the screen, grouped by goal, and a link to "My goals" for the goals that are off.
struct AddCardSheet: View {
    let model: TodayModel
    let actions: TodayActions
    let onDismiss: () -> Void

    @Environment(Copy.self) private var copy
    @Environment(\.qh) private var qh

    var body: some View {
        let groups = Array(model.ui.value.addable)
        NavigationStack {
            List {
                if groups.allSatisfy({ $0.cards.isEmpty }) {
                    Section {
                        Text(copy.today.addSheetEmpty).qhText({ $0.body }, color: { $0.inkSecondary })
                    }
                }
                ForEach(groups, id: \.goal) { group in
                    if !group.cards.isEmpty {
                        Section {
                            ForEach(Array(group.cards), id: \.self) { card in row(card) }
                        } header: {
                            Text(group.goal.map { copy.today.goalName(goal: $0) } ?? copy.today.addGroupAny)
                        }
                    }
                }
                Section {
                    Button {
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
            }
            .qhListBackground()
            .navigationTitle(copy.today.addCard)
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .confirmationAction) { Button(copy.today.done, action: onDismiss) }
            }
        }
        .presentationDetents([.medium, .large])
        .presentationDragIndicator(.visible)
    }

    private func row(_ card: TodayCardId) -> some View {
        Button {
            QhHaptics.shared.perform(.tick)
            withQhAnimation(QhMotion.snappy) { model.vm.addCard(id: card, source: TodayPlace.sheet) }
        } label: {
            HStack(spacing: QhSpacing.x3) {
                Image(systemName: TodayCardStyle.icon(card)).qhIcon(20, weight: .semibold, relativeTo: .title3)
                    .foregroundStyle(qh.colors.primary).frame(width: 28).accessibilityHidden(true)
                VStack(alignment: .leading, spacing: 2) {
                    Text(copy.today.cardTitle(card: card)).qhText({ $0.title2 }).multilineTextAlignment(.leading)
                    Text(copy.today.cardHint(card: card)).qhText({ $0.callout }, color: { $0.inkSecondary }).multilineTextAlignment(.leading)
                }
                Spacer(minLength: QhSpacing.x2)
                Image(systemName: "plus.circle.fill").qhIcon(22, weight: .regular, relativeTo: .title3)
                    .foregroundStyle(qh.colors.primary).accessibilityHidden(true)
            }
            .frame(minHeight: QhSpacing.minTouch)
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .accessibilityElement(children: .ignore)
        .accessibilityLabel("\(copy.today.addCard): \(copy.today.cardTitle(card: card)). \(copy.today.cardHint(card: card))")
        .accessibilityAddTraits(.isButton)
    }
}
