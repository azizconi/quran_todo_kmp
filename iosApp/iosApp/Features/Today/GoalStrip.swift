import ComposeApp
import SwiftUI

/// The strip of goal rings under the horizon band (plan 3 section 2.3, motions #4 and #5). One tap opens "My goals".
/// - Each ring is a `Circle().trim` that springs from the value it last showed; the number under it rolls (`numericText`); a ring that
///   completes plays the `.segment` haptic.
/// - When every ring is satisfied the rings shrink away and a gold capsule line and the "all done" line take their place
///   (`PhaseAnimator`); the `.success` haptic and the animation play once a day, then the line just stays.
struct GoalStripView: View {
    let strip: GoalStripUi
    let allDoneCelebrated: Bool
    let onCelebrated: () -> Void
    let onTap: () -> Void

    @Environment(Copy.self) private var copy
    @Environment(\.qh) private var qh
    @Environment(\.qhReduceMotion) private var reduced
    @Environment(\.dynamicTypeSize) private var typeSize
    @State private var playing = false
    @State private var settled = false

    var body: some View {
        Button(action: onTap) {
            VStack(alignment: .leading, spacing: QhSpacing.x3) {
                if strip.welcomeBack && !strip.allDone {
                    VStack(alignment: .leading, spacing: 2) {
                        Text(copy.today.welcomeBack).qhText({ $0.title2 })
                        Text(copy.today.welcomeBackBody).qhText({ $0.callout }, color: { $0.inkSecondary })
                    }
                    .frame(maxWidth: .infinity, alignment: .leading)
                }
                if strip.allDone { allDone } else { rings }
            }
            .padding(QhSpacing.card)
            .frame(maxWidth: .infinity, alignment: .leading)
            .background(qh.colors.surface, in: RoundedRectangle(cornerRadius: 20, style: .continuous))
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .accessibilityElement(children: .combine)
        .accessibilityHint(copy.today.stripHint)
        .accessibilityAddTraits(.isButton)
        .task(id: strip.allDone) {
            guard strip.allDone, !allDoneCelebrated else { return }
            playing = true
            QhHaptics.shared.perform(.success)
            onCelebrated()
            try? await Task.sleep(for: .seconds(1.6))
            settled = true
        }
    }

    // MARK: Rings

    @ViewBuilder private var rings: some View {
        let list = Array(strip.rings)
        if typeSize.isAccessibilitySize {
            VStack(alignment: .leading, spacing: QhSpacing.x4) {
                ForEach(list, id: \.goal) { RingView(ring: $0, vertical: false) }
            }
        } else {
            HStack(alignment: .top, spacing: QhSpacing.x2) {
                ForEach(list, id: \.goal) { RingView(ring: $0, vertical: true).frame(maxWidth: .infinity) }
            }
        }
    }

    // MARK: All done

    @ViewBuilder private var allDone: some View {
        if reduced || !playing || settled {
            doneContent(phase: .text)
        } else {
            PhaseAnimator(AllDonePhase.allCases) { phase in
                doneContent(phase: phase)
            } animation: { phase in
                switch phase {
                case .rings: return .easeOut(duration: 0.05)
                case .line: return QhMotion.gentle
                case .text: return QhMotion.emphasized(QhMotion.long)
                }
            }
        }
    }

    private func doneContent(phase: AllDonePhase) -> some View {
        VStack(alignment: .leading, spacing: QhSpacing.x3) {
            if phase == .rings {
                HStack(alignment: .top, spacing: QhSpacing.x2) {
                    ForEach(Array(strip.rings), id: \.goal) { RingView(ring: $0, vertical: true).frame(maxWidth: .infinity) }
                }
                .transition(.opacity)
            }
            Capsule().fill(qh.colors.gold)
                .frame(height: 4)
                .scaleEffect(x: phase == .rings ? 0.05 : 1, anchor: .leading)
                .opacity(phase == .rings ? 0 : 1)
                .accessibilityHidden(true)
            Text(copy.today.allDoneLine)
                .qhText({ $0.title2 })
                .fixedSize(horizontal: false, vertical: true)
                .opacity(phase == .text ? 1 : 0)
                .offset(y: phase == .text ? 0 : 6)
                .frame(maxWidth: .infinity, alignment: .leading)
        }
    }
}

private enum AllDonePhase: CaseIterable { case rings, line, text }

/// One ring with its value and caption under it. The ring draws from the last shown fraction.
private struct RingView: View {
    let ring: GoalRingUi
    /// The caption goes under the ring (three in a row) or to its right (accessibility sizes).
    let vertical: Bool

    @Environment(Copy.self) private var copy
    @Environment(\.qh) private var qh
    @Environment(\.qhReduceMotion) private var reduced
    @ScaledMetric(relativeTo: .body) private var scaledDiameter: CGFloat = 60
    @Environment(\.dynamicTypeSize) private var typeSize
    private var diameter: CGFloat { typeSize.isAccessibilitySize ? 56 : min(scaledDiameter, 72) }
    @State private var drawn: Double = 0
    @State private var ready = false

    private var fraction: Double { Double(min(max(ring.fraction, 0), 1)) }
    private var complete: Bool { ring.satisfied && ring.state != .paused }

    var body: some View {
        let layout = vertical ? AnyLayout(VStackLayout(spacing: QhSpacing.x2)) : AnyLayout(HStackLayout(spacing: QhSpacing.x4))
        layout {
            ringShape
            VStack(alignment: vertical ? .center : .leading, spacing: 2) {
                Text(copy.today.ringValue(ring: ring))
                    .qhText({ $0.label }, color: { complete ? $0.learned : $0.ink })
                    .multilineTextAlignment(vertical ? .center : .leading)
                    .contentTransition(.numericText(value: Double(ring.current)))
                    .qhAnimation(QhMotion.snappy, value: ring.current)
                    .fixedSize(horizontal: false, vertical: true)
                Text(copy.today.ringName(goal: ring.goal))
                    .qhText({ $0.callout }, color: { $0.inkSecondary })
                    .multilineTextAlignment(vertical ? .center : .leading)
                    .lineLimit(2)
                    .minimumScaleFactor(0.8)
                    .fixedSize(horizontal: false, vertical: true)
            }
        }
        .frame(maxWidth: .infinity, alignment: vertical ? .center : .leading)
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(copy.today.ringDescription(ring: ring))
        .onAppear {
            drawn = RingMemory.last[ring.goal] ?? 0
            ready = true
            animate(to: fraction)
        }
        .onChange(of: fraction) { old, new in
            animate(to: new)
            if ready, new >= 1, old < 1 { QhHaptics.shared.perform(.segment) }
        }
    }

    private var ringShape: some View {
        ZStack {
            Circle().stroke(qh.colors.hairline, lineWidth: 7)
            Circle()
                .trim(from: 0, to: max(drawn, 0.0001))
                .stroke(complete ? qh.colors.learned : qh.colors.primary, style: StrokeStyle(lineWidth: 7, lineCap: .round))
                .rotationEffect(.degrees(-90))
            if complete && ring.state != .paused {
                Image(systemName: "checkmark").font(.system(size: diameter * 0.3, weight: .bold))
                    .foregroundStyle(qh.colors.learned)
            } else if ring.state == .paused {
                Image(systemName: "pause.fill").font(.system(size: diameter * 0.3, weight: .semibold))
                    .foregroundStyle(qh.colors.inkSecondary)
            } else if ring.state == .noPlan {
                Image(systemName: "plus").font(.system(size: diameter * 0.3, weight: .semibold))
                    .foregroundStyle(qh.colors.primary)
            } else {
                Image(systemName: Self.icon(ring.goal)).font(.system(size: diameter * 0.3, weight: .semibold))
                    .foregroundStyle(qh.colors.inkSecondary)
            }
        }
        // The glyph follows the ring, not the text size: the ring is capped, so a text-scaled glyph would spill out of it.
        .frame(width: diameter, height: diameter)
        .accessibilityHidden(true)
    }

    private func animate(to value: Double) {
        RingMemory.last[ring.goal] = value
        if reduced { drawn = value } else { withAnimation(QhMotion.gentle) { drawn = value } }
    }

    private static func icon(_ goal: Goal) -> String {
        switch goal {
        case .read: return "book"
        case .meaning: return "text.quote"
        case .memorize: return "graduationcap"
        }
    }
}
