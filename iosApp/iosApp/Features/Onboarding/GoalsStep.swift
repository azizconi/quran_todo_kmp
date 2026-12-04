import ComposeApp
import SwiftUI

/// Step 2 (phase 4): what the person came for. Three cards, one or more may be chosen; «Далее» stays off until one is.
struct GoalsStep: View {
    let model: OnboardingModel
    let ui: OnboardingUi
    @Environment(Copy.self) private var copy

    var body: some View {
        let c = copy.onboarding
        StepColumn(title: c.goalsTitle, subtitle: c.goalsSubtitle) {
            GoalCards(goals: ui.goals) { model.vm.toggleGoal(goal: $0) }
        }
    }
}

/// The three goal cards (read, meaning, memorize), each on or off. Shared by the first run and the welcome after an update.
struct GoalCards: View {
    let goals: Set<Goal>
    let onToggle: (Goal) -> Void
    @Environment(Copy.self) private var copy

    private static let order: [Goal] = todayGoalOrder

    var body: some View {
        let c = copy.onboarding
        ForEach(Self.order, id: \.self) { goal in
            GoalChoiceCard(
                icon: icon(goal),
                title: title(goal, c),
                hint: hint(goal, c),
                selected: goals.contains(goal)
            ) {
                QhHaptics.shared.perform(.segment)
                onToggle(goal)
            }
        }
    }

    private func icon(_ goal: Goal) -> String {
        switch goal {
        case .read: return "book"
        case .meaning: return "text.quote"
        case .memorize: return "graduationcap"
        }
    }

    private func title(_ goal: Goal, _ c: OnboardingCopy) -> String {
        switch goal {
        case .read: return c.goalReadTitle
        case .meaning: return c.goalMeaningTitle
        case .memorize: return c.goalMemorizeTitle
        }
    }

    private func hint(_ goal: Goal, _ c: OnboardingCopy) -> String {
        switch goal {
        case .read: return c.goalReadHint
        case .meaning: return c.goalMeaningHint
        case .memorize: return c.goalMemorizeHint
        }
    }
}

/// A multi-select card on the gradient: glass; chosen, solid (white or the brand) with `onboardingTint` for its words and check. Only the press
/// shrinks it (0.97). At accessibility sizes the icon and the check sit above the text so words are never broken.
private struct GoalChoiceCard: View {
    @Environment(\.showcase) private var sc
    let icon: String
    let title: String
    let hint: String
    let selected: Bool
    let action: () -> Void
    @Environment(\.onboardingTint) private var tint
    @Environment(\.qhReduceMotion) private var reduced
    @Environment(\.dynamicTypeSize) private var typeSize

    var body: some View {
        let shape = RoundedRectangle(cornerRadius: 20, style: .continuous)
        let texts = VStack(alignment: .leading, spacing: 4) {
            Text(title).font(.custom("Manrope-ExtraBold", size: 18, relativeTo: .title3))
                .foregroundStyle(selected ? tint : sc.fg)
                .multilineTextAlignment(.leading).fixedSize(horizontal: false, vertical: true)
            Text(hint).font(.custom("Manrope-Medium", size: 14, relativeTo: .callout))
                .foregroundStyle(selected ? tint.opacity(0.75) : sc.fg.opacity(0.8))
                .multilineTextAlignment(.leading).fixedSize(horizontal: false, vertical: true)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        // The tile: 48 with a radius of 14; the page colour when the goal is chosen.
        let symbol = Image(systemName: icon)
            .qhIcon(24, weight: .semibold, relativeTo: .title2)
            .foregroundStyle(selected ? sc.solid : tint)
            .frame(width: 48, height: 48)
            .background(selected ? tint : sc.solid, in: RoundedRectangle(cornerRadius: 14, style: .continuous))
            .accessibilityHidden(true)
        Button(action: action) {
            Group {
                if typeSize.isAccessibilitySize {
                    VStack(alignment: .leading, spacing: QhSpacing.x2) {
                        HStack { symbol; Spacer(minLength: 0); check }
                        texts
                    }
                } else {
                    HStack(alignment: .center, spacing: QhSpacing.x3) { symbol; texts; check }
                }
            }
            .padding(QhSpacing.card)
            .frame(maxWidth: .infinity, minHeight: QhSpacing.minTouch, alignment: .leading)
            .onboardingCard(selected: selected, radius: 20)
            .contentShape(shape)
        }
        .buttonStyle(PressScaleStyle(reduced: reduced))
        .accessibilityElement(children: .combine)
        .accessibilityAddTraits(selected ? [.isButton, .isSelected] : .isButton)
    }

    @ViewBuilder private var check: some View {
        let symbol = Image(systemName: selected ? "checkmark.circle.fill" : "circle")
            .font(.title2)
            .foregroundStyle(selected ? tint : sc.fg.opacity(0.6))
            .accessibilityHidden(true)
        if reduced {
            symbol
        } else {
            symbol.symbolEffect(.bounce, value: selected)
        }
    }
}

/// Press feedback only: 0.97 while the finger is down, 1 at rest (no scale at all under Reduce Motion).
private struct PressScaleStyle: ButtonStyle {
    let reduced: Bool
    func makeBody(configuration: Configuration) -> some View {
        configuration.label
            .scaleEffect(!reduced && configuration.isPressed ? 0.97 : 1)
            .animation(reduced ? nil : QhMotion.snappy, value: configuration.isPressed)
    }
}
