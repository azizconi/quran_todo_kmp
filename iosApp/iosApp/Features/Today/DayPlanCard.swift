import ComposeApp
import SwiftUI

/// «План на день»: the title and «N из M», one row per step on a white card, joined by a line between the marks; the season row is the
/// last one (TODAY_V2_PLAN §3). When the day is done the card folds into one row.
struct DayPlanCard<Season: View>: View {
    let plan: DayPlanUi
    let text: DayStepText
    let hasSeason: Bool
    let onStep: (DayStepUi) -> Void
    let onGoals: () -> Void
    @ViewBuilder var season: () -> Season

    @Environment(Copy.self) private var copy
    @Environment(\.qh) private var qh
    @Environment(\.dynamicTypeSize) private var typeSize
    @State private var expanded = false

    var body: some View {
        let c = copy.today
        let steps = Array(plan.steps)
        let folded = plan.allDone && !expanded
        VStack(alignment: .leading, spacing: QhSpacing.x2) {
            if folded {
                foldedRow(c, steps.count)
                // The season stays open after the day is done (Friday Al-Kahf is still worth doing).
                if hasSeason {
                    season()
                        .padding(.horizontal, QhSpacing.card)
                        .padding(.vertical, 6)
                        .background(qh.colors.surface, in: MockCard.shape)
                }
            } else {
                titleRow(c, steps.count)
                VStack(spacing: 0) {
                    ForEach(Array(steps.enumerated()), id: \.offset) { index, step in
                        DayStepRow(step: step, text: text, isCurrent: isCurrent(step, in: steps), upperDone: index > 0 && steps[index - 1].done,
                                hasUpper: index > 0, hasLower: index < steps.count - 1, lowerDone: step.done) { onStep(step) }
                    }
                    if hasSeason {
                        if !steps.isEmpty { Rectangle().fill(qh.colors.hairline).frame(height: 1).padding(.leading, 28 + 14) }
                        season()
                    }
                }
                .padding(.horizontal, QhSpacing.card)
                .padding(.vertical, 6)
                .background(qh.colors.surface, in: MockCard.shape)
            }
        }
    }

    private func isCurrent(_ step: DayStepUi, in steps: [DayStepUi]) -> Bool {
        guard !step.done, let first = steps.first(where: { !$0.done }) else { return false }
        return first.kind == step.kind
    }

    private func titleRow(_ c: TodayCopy, _ count: Int) -> some View {
        let done = Int32(plan.doneCount)
        let header = HStack(alignment: .firstTextBaseline) {
            Text(c.planTitle).qhText({ $0.title2 }).fixedSize(horizontal: false, vertical: true).accessibilityAddTraits(.isHeader)
            Spacer(minLength: QhSpacing.x2)
            if count > 0 {
                Text(c.planCount(done: done, all: Int32(count))).qhText({ $0.callout }, color: { plan.doneCount > 0 ? $0.primary : $0.inkSecondary })
                    .fontWeight(.semibold).qhTabular()
            }
        }
        .padding(.horizontal, 4)
        .frame(minHeight: 36)
        return Button {
            if plan.allDone { Track.tap("today_plan_expand"); withQhAnimation { expanded.toggle() } } else { Track.tap("today_plan_title"); onGoals() }
        } label: { header.contentShape(Rectangle()) }
        .buttonStyle(.plain)
    }

    private func foldedRow(_ c: TodayCopy, _ count: Int) -> some View {
        Button { Track.tap("today_plan_expand"); QhHaptics.shared.perform(.tick); withQhAnimation { expanded = true } } label: {
            HStack(spacing: QhSpacing.x3) {
                HStack(spacing: -8) {
                    ForEach(0..<min(count, 3), id: \.self) { _ in
                        Circle().fill(qh.colors.primary).frame(width: 22, height: 22)
                            .overlay(Image(systemName: "checkmark").font(.system(size: 10, weight: .bold)).foregroundStyle(qh.colors.onPrimary))
                            .overlay(Circle().strokeBorder(qh.colors.surface, lineWidth: 2))
                    }
                }
                .accessibilityHidden(true)
                Text(c.planTitle).qhText({ $0.title2 }).fixedSize(horizontal: false, vertical: true)
                Spacer(minLength: QhSpacing.x2)
                Text(c.planCount(done: Int32(plan.doneCount), all: Int32(count))).qhText({ $0.callout }, color: { $0.primary }).fontWeight(.semibold).qhTabular()
                Image(systemName: "chevron.down").qhIcon(13, weight: .semibold, relativeTo: .footnote)
                    .foregroundStyle(qh.colors.inkTertiary).accessibilityHidden(true)
            }
            .padding(.horizontal, QhSpacing.card)
            .frame(maxWidth: .infinity, minHeight: 60)
            .background(qh.colors.surface, in: MockCard.shape)
            .contentShape(MockCard.shape)
        }
        .buttonStyle(.plain)
        .accessibilityElement(children: .ignore)
        .accessibilityLabel("\(c.planTitle). \(c.planCount(done: Int32(plan.doneCount), all: Int32(count)))")
        .accessibilityAddTraits(.isButton)
    }
}

/// One step: the mark (empty, current, partly done, done), the title and the line, the chevron.
private struct DayStepRow: View {
    let step: DayStepUi
    let text: DayStepText
    let isCurrent: Bool
    let upperDone: Bool
    let hasUpper: Bool
    let hasLower: Bool
    let lowerDone: Bool
    let onTap: () -> Void

    @Environment(Copy.self) private var copy
    @Environment(\.qh) private var qh

    var body: some View {
        let title = text.title(step)
        let subtitle = text.subtitle(step, inRow: true)
        let row = HStack(alignment: .center, spacing: 14) {
            markColumn
            VStack(alignment: .leading, spacing: 1) {
                Text(title).qhText({ $0.title2 }, color: { step.done ? $0.inkSecondary : $0.ink })
                    .multilineTextAlignment(.leading).fixedSize(horizontal: false, vertical: true)
                Text(subtitle).qhText({ $0.callout }, color: { $0.inkSecondary })
                    .multilineTextAlignment(.leading).fixedSize(horizontal: false, vertical: true)
            }
            .padding(.vertical, 10)
            Spacer(minLength: QhSpacing.x2)
            if !step.done {
                Image(systemName: "chevron.forward").qhIcon(13, weight: .semibold, relativeTo: .footnote)
                    .foregroundStyle(qh.colors.inkTertiary).accessibilityHidden(true)
            }
        }
        .frame(minHeight: 64)
        .fixedSize(horizontal: false, vertical: true)
        .contentShape(Rectangle())
        .onChange(of: step.done) { was, now in
            if now && !was { QhHaptics.shared.perform(.success) }
        }
        Group {
            if step.done {
                row.accessibilityElement(children: .ignore).accessibilityLabel("\(title). \(copy.today.markDone)")
            } else {
                Button(action: { Track.tap("today_step_\(text.key(step))"); QhHaptics.shared.perform(.tick); onTap() }) { row }
                    .buttonStyle(.plain)
                    .accessibilityElement(children: .ignore)
                    .accessibilityLabel("\(title). \(subtitle). \(markWord)")
                    .accessibilityAddTraits(.isButton)
            }
        }
    }

    private var markWord: String {
        step.current > 0 && step.target > 0 ? copy.today.markProgress(current: Int32(step.current), target: Int32(step.target)) : copy.today.markNotDone
    }

    /// The 28 pt mark with the 2 pt line to its neighbours; the line is primary when the step above it is done.
    private var markColumn: some View {
        VStack(spacing: 0) {
            Rectangle().fill(hasUpper ? (upperDone ? qh.colors.primary : qh.colors.hairline) : .clear).frame(width: 2).frame(maxHeight: .infinity)
            DayStepMark(done: step.done, current: isCurrent, fraction: Double(step.fraction))
            Rectangle().fill(hasLower ? (lowerDone ? qh.colors.primary : qh.colors.hairline) : .clear).frame(width: 2).frame(maxHeight: .infinity)
        }
        .frame(width: 28)
        .frame(maxHeight: .infinity)
    }
}

private struct DayStepMark: View {
    let done: Bool
    let current: Bool
    let fraction: Double
    @Environment(\.qh) private var qh

    var body: some View {
        ZStack {
            if done {
                Circle().fill(qh.colors.primary)
                Image(systemName: "checkmark").font(.system(size: 13, weight: .bold)).foregroundStyle(qh.colors.onPrimary)
                    .transition(.scale.combined(with: .opacity))
            } else if fraction > 0 {
                Circle().strokeBorder(qh.colors.inkTertiary.opacity(0.3), lineWidth: 3)
                Circle().trim(from: 0, to: min(fraction, 1)).rotation(.degrees(-90))
                    .stroke(qh.colors.primary, style: StrokeStyle(lineWidth: 3, lineCap: .round)).padding(1.5)
            } else if current {
                Circle().fill(qh.colors.primaryContainer)
                Circle().strokeBorder(qh.colors.primary, lineWidth: 2)
                Circle().fill(qh.colors.primary).frame(width: 8, height: 8)
            } else {
                Circle().strokeBorder(qh.colors.inkTertiary.opacity(0.45), lineWidth: 2)
            }
        }
        .frame(width: 28, height: 28)
        .qhAnimation(QhMotion.bouncy, value: done)
        .qhAnimation(QhMotion.snappy, value: fraction)
        .accessibilityHidden(true)
    }
}
