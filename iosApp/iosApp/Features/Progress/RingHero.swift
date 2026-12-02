import ComposeApp
import SwiftUI

// MARK: - Rolling number

/// The values a counter shows on its way from `from` to `to` (`counterLadder` of `ProgressMotion.kt`): strictly monotonic, ending on
/// `to`. A short way is taken one by one, a long one in at most 12 eased strides (big first, small at the end).
func counterLadder(from: Int, to: Int) -> [Int] {
    let distance = abs(to - from)
    if distance == 0 { return [] }
    let direction = to > from ? 1 : -1
    if distance <= 12 { return (0..<distance).map { from + direction * ($0 + 1) } }
    var values: [Int] = []
    for step in 1...12 {
        let t = Double(step) / 12
        let eased = 1 - (1 - t) * (1 - t)
        let value = step == 12 ? to : from + Int((Double(to - from) * eased).rounded())
        if values.isEmpty || value != values.last { values.append(value) }
    }
    return values
}

/// A number that climbs from 0 to `target` in a few eased steps once the screen is on, so `AnimatedCounter` rolls its digits like an
/// odometer. Follows later changes of `target` the same way. `target` at once under Reduce Motion.
struct RollingCounter<Content: View>: View {
    @Environment(\.qhReduceMotion) private var reduced
    let target: Int
    var startDelay: Double = 0
    @ViewBuilder let content: (Int) -> Content
    @State private var shown: Int?
    @State private var started = false

    var body: some View {
        content(shown ?? (reduced ? target : 0))
            .task(id: target) {
                if reduced { shown = target; return }
                if !started {
                    try? await Task.sleep(for: .seconds(startDelay))
                    started = true
                }
                for value in counterLadder(from: shown ?? 0, to: target) {
                    try? await Task.sleep(for: .milliseconds(70))
                    if Task.isCancelled { return }
                    shown = value
                }
            }
    }
}

// MARK: - Ring

/// The ring with the word "hifz" in calligraphy over the percentage; the ring itself fills from 0 on first show.
struct BigRing: View {
    @Environment(Copy.self) private var copy
    @Environment(\.qh) private var qh
    let hero: HeroUi

    var body: some View {
        let p = copy.progress
        let description = p.ringDescription(percent: hero.percent, covered: hero.ringCovered, total: hero.ringTotal, learned: hero.ringLearned,
                                            scope: hero.planScope.map { p.scopeName(scope: $0) })
        QhProgressRing(progress: Double(hero.fraction), size: 160, lineWidth: 14, trackColor: qh.colors.primary.opacity(0.12)) {
            VStack(spacing: QhSpacing.x1) {
                CalligraphyText(Calligraphy.hifz, size: 20, revealDuration: 0.7, shimmer: false)
                RollingCounter(target: Int(hero.percent), startDelay: 0.25) { value in
                    Percentage(value: value, signFirst: p.percentFirst)
                }
            }
        }
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(description)
        .accessibilityValue("\(Int(hero.percent)) %")
    }
}

/// "42%" ("%42" in Turkish) with the sign as a small superscript.
private struct Percentage: View {
    @Environment(\.qh) private var qh
    let value: Int
    let signFirst: Bool

    var body: some View {
        let sign = Text("%").qhText({ $0.title1 }, color: { $0.inkSecondary }).padding(.top, QhSpacing.x1)
        HStack(alignment: .top, spacing: 2) {
            if signFirst { sign }
            AnimatedCounter(value: value, style: { $0.display.sized(40) }, color: qh.colors.ink)
            if !signFirst { sign }
        }
    }
}

/// The hero of the first section: the ring (the share of the PLAN, the whole Quran without a plan), then the plan line without a second
/// percent, "date · ahead / behind", and two small numbers: "Whole Quran: 17 / 6236" and "By heart: 3 surahs". Both the ring and the map
/// say "covered" (decision 10).
struct RingHeroContent: View {
    @Environment(Copy.self) private var copy
    @Environment(\.qh) private var qh
    @Environment(\.dynamicTypeSize) private var typeSize
    let hero: HeroUi
    let plan: PlanLineUi
    let today: Int32

    var body: some View {
        let p = copy.progress
        VStack(spacing: QhSpacing.x3) {
            BigRing(hero: hero)
            if let scope = hero.planScope {
                Text(p.planCoverLine(scope: scope, covered: hero.ringCovered, total: hero.ringTotal))
                    .qhText({ $0.callout.weight("SemiBold") }).multilineTextAlignment(.center)
            }
            if let line = planLine(p) {
                Text(line.text).qhText({ $0.callout }, color: { _ in line.color }).multilineTextAlignment(.center)
            }
            let layout = typeSize.isAccessibilitySize ? AnyLayout(VStackLayout(spacing: QhSpacing.x1)) : AnyLayout(HStackLayout(spacing: QhSpacing.x4))
            layout {
                Text(p.heroWhole(covered: hero.coveredAyahs, total: hero.totalAyahs))
                Text(p.heroMemorized(surahs: hero.learnedSurahs))
            }
            .qhText({ $0.callout }, color: { $0.inkSecondary }).multilineTextAlignment(.center)
        }
        .frame(maxWidth: .infinity)
        .padding(.vertical, QhSpacing.x3)
    }

    /// "finish ~16 Feb · ahead": the date of the plan and whether the person is ahead of it or behind.
    private func planLine(_ p: ProgressCopy) -> (text: String, color: Color)? {
        let headline = p.planHeadline(line: plan, today: today)
        let status = p.planStatusLine(line: plan)
        let parts = [headline, status].compactMap { $0 }.filter { !$0.isEmpty }
        guard !parts.isEmpty, plan.status != .noPlan else { return nil }
        let color: Color
        switch plan.status {
        case .ahead, .onTrack: color = qh.colors.learned
        default: color = qh.colors.inkSecondary
        }
        return (parts.joined(separator: " · "), color)
    }
}
