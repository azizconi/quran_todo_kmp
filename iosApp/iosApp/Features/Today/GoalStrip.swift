import ComposeApp
import SwiftUI

/// The strip of goal rings (mockups «Today» and «MotionRings»; plan 3 section 2.3, motions #4 and #5). One tap opens "My goals".
/// - Each ring has the colour of its goal, an empty centre (a check mark when it is done) and the name above its value. The rings
///   fill one after another; the value rolls (`numericText`); a ring that completes pops its check (up to 1.15) and plays the `.segment`
///   haptic.
/// - When every ring is satisfied the rings stay and two lines appear under them («That is all for today.» and the blessing); the
///   `.success` haptic and the animation play once a day. Reduce Motion: no sequence, no roll, no pop.
struct GoalStripView: View {
    let strip: GoalStripUi
    let allDoneCelebrated: Bool
    let onCelebrated: () -> Void
    let onTap: () -> Void
    /// The «Урок» ring tapped when the lesson is done: the lesson card is gone from the screen, so the ring opens the summary.
    var onLessonSummary: (() -> Void)? = nil

    @Environment(Copy.self) private var copy
    @Environment(\.qh) private var qh
    @Environment(\.qhReduceMotion) private var reduced
    @Environment(\.dynamicTypeSize) private var typeSize
    @State private var linesShown = false
    /// Raised each time the Today tab comes back: the rings play their sequence again (mockup MotionRings).
    @State private var playTick = 0
    @State private var lastPlay = Date.distantPast
    @Environment(Router.self) private var router: Router?

    var body: some View {
        Button(action: onTap) {
            VStack(alignment: .leading, spacing: QhSpacing.x3) {
                rings
                if strip.allDone { allDone }
            }
            .padding(16)
            .frame(maxWidth: .infinity, alignment: .leading)
            .background(qh.colors.surface, in: MockCard.shape)
            .contentShape(MockCard.shape)
        }
        .buttonStyle(.plain)
        .accessibilityElement(children: .combine)
        .accessibilityHint(copy.today.stripHint)
        .accessibilityAddTraits(.isButton)
        .accessibilityActions {
            if let onLessonSummary, strip.rings.contains(where: { $0.goal == .memorize && $0.state == .done }) {
                Button(copy.lessonCard.lessonSummary, action: onLessonSummary)
            }
        }
        // Every time the Today tab is shown again the rings draw once more, one after another (not more than once in 2 s).
        .onChange(of: router?.selectedTab) { _, tab in
            if tab == .today { replay() }
        }
        .task(id: strip.allDone) {
            guard strip.allDone else { linesShown = false; return }
            if allDoneCelebrated { linesShown = true; return }
            if !reduced { try? await Task.sleep(for: .seconds(0.6)) }
            withQhAnimation(QhMotion.gentle) { linesShown = true }
            QhHaptics.shared.perform(.success)
            onCelebrated()
        }
    }

    private func replay() {
        guard Date().timeIntervalSince(lastPlay) > 2 else { return }
        lastPlay = Date()
        playTick += 1
    }

    // MARK: Rings

    @ViewBuilder private var rings: some View {
        let list = Array(strip.rings)
        // Side by side in one row; from AX1 one under the other, so a name is never broken into syllables (wrapping, not smaller text).
        let layout = typeSize.isAccessibilitySize
            ? AnyLayout(VStackLayout(alignment: .center, spacing: QhSpacing.x4))
            : AnyLayout(HStackLayout(alignment: .top, spacing: QhSpacing.x2))
        layout {
            ForEach(Array(list.enumerated()), id: \.element.goal) { index, ring in
                RingView(ring: ring, index: index, playTick: playTick).frame(maxWidth: .infinity)
                    .contentShape(Rectangle())
                    .onTapGesture { Track.tap("today_tap");
                        if ring.goal == .memorize, ring.state == .done, let onLessonSummary { onLessonSummary() } else { onTap() }
                    }
            }
        }
    }

    // MARK: All done

    @ViewBuilder private var allDone: some View {
        VStack(spacing: 2) {
            Text(copy.today.allDoneTitle).qhText({ $0.title2 }).multilineTextAlignment(.center)
            Text(copy.today.allDoneBlessing).qhText({ $0.callout }, color: { $0.inkSecondary }).multilineTextAlignment(.center)
        }
        .fixedSize(horizontal: false, vertical: true)
        .frame(maxWidth: .infinity)
        .opacity(linesShown ? 1 : 0)
        .offset(y: linesShown || reduced ? 0 : 6)
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(copy.today.allDoneLine)
    }
}

/// One ring with its name above its value. The ring draws from the last shown fraction, one after another.
private struct RingView: View {
    let ring: GoalRingUi
    let index: Int
    let playTick: Int

    @Environment(Copy.self) private var copy
    @Environment(\.qh) private var qh
    @Environment(\.qhReduceMotion) private var reduced
    @Environment(\.dynamicTypeSize) private var typeSize
    @State private var drawn: Double = 0
    @State private var ready = false
    @State private var pop: CGFloat = 0

    private let diameter: CGFloat = 56

    private var fraction: Double { Double(min(max(ring.fraction, 0), 1)) }
    private var complete: Bool { ring.satisfied && ring.state != .paused }

    var body: some View {
        VStack(spacing: 0) {
            ringShape
            VStack(spacing: 0) {
                Text(copy.today.ringName(goal: ring.goal))
                    .qhText({ $0.label }, color: { $0.ink })
                    .multilineTextAlignment(.center)
                    .lineLimit(2)
                    .fixedSize(horizontal: false, vertical: true)
                Text(copy.today.ringValue(ring: ring))
                    .qhText({ $0.label }, color: { $0.inkSecondary })
                    .fontWeight(.regular)
                    .multilineTextAlignment(.center)
                    .contentTransition(reduced ? .identity : .numericText(value: Double(ring.current)))
                    .qhAnimation(QhMotion.snappy, value: ring.current)
                    .fixedSize(horizontal: false, vertical: true)
            }
            .padding(.top, 8)
        }
        .frame(maxWidth: .infinity, alignment: .center)
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(copy.today.ringDescription(ring: ring))
        .onAppear {
            ready = true
            pop = complete ? 1 : 0
            play()
        }
        .onChange(of: playTick) { _, _ in play() }
        .onChange(of: fraction) { old, new in
            animate(to: new, delay: 0)
            if ready, new >= 1, old < 1 { QhHaptics.shared.perform(.segment) }
        }
        .onChange(of: complete) { _, now in popCheck(now) }
    }

    private var ringShape: some View {
        let accent = goalRingColor(ring.goal, qh)
        return ZStack {
            Circle().stroke(qh.colors.surfaceStrong, lineWidth: 6)
            Circle()
                .trim(from: 0, to: max(drawn, 0.0001))
                .stroke(accent.opacity(ring.state == .paused || ring.state == .noPlan ? 0.45 : 1), style: StrokeStyle(lineWidth: 6, lineCap: .round))
                .rotationEffect(.degrees(-90))
            // The centre is empty; only a finished ring has its check, a paused or empty one a quiet mark.
            if ring.state != .paused && ring.state != .noPlan {
                // The dash of a ring that is not done yet fades out while the check pops in (mockup rgDash / rgDone).
                Capsule().fill(qh.colors.inkTertiary.opacity(0.55)).frame(width: 14, height: 3)
                    .opacity(complete ? 0 : 1)
                    .animation(reduced ? QhMotion.fade : QhMotion.standard(0.2), value: complete)
                    .accessibilityHidden(true)
                Image(systemName: "checkmark").font(.system(size: 18, weight: .bold)).foregroundStyle(accent)
                    .scaleEffect(reduced ? 1 : max(pop, 0.001))
                    .opacity(complete ? 1 : 0)
                    .animation(reduced ? QhMotion.fade : QhMotion.standard(0.2), value: complete)
            } else if ring.state == .paused {
                Image(systemName: "pause.fill").font(.system(size: 16, weight: .semibold)).foregroundStyle(qh.colors.inkTertiary)
            } else if ring.state == .noPlan {
                Image(systemName: "plus").font(.system(size: 18, weight: .semibold)).foregroundStyle(qh.colors.inkTertiary)
            }
        }
        // The ring does not follow the text size: the labels under it do.
        .frame(width: diameter, height: diameter)
        .accessibilityHidden(true)
    }

    /// The sequence: the ring empties without animation, then fills one after another (0.18 s between rings) with an emphasized spring
    /// that overshoots a little. Reduced motion: it is set at once (the check and the numbers cross-fade).
    private func play() {
        let value = fraction
        RingMemory.last[ring.goal] = value
        if reduced { drawn = value; return }
        var tx = Transaction()
        tx.disablesAnimations = true
        withTransaction(tx) { drawn = 0 }
        let delay = 0.08 + Double(index) * 0.18
        Task { @MainActor in
            await Task.yield()
            withAnimation(.spring(response: 0.75, dampingFraction: 0.78).delay(delay)) { drawn = value }
            // A finished ring pops its check when its line has closed.
            if complete {
                pop = 0.001
                try? await Task.sleep(nanoseconds: UInt64((delay + 0.5) * 1_000_000_000))
                popCheck(true)
            }
        }
    }

    private func animate(to value: Double, delay: Double) {
        RingMemory.last[ring.goal] = value
        if reduced { drawn = value } else { withAnimation(.spring(response: 0.6, dampingFraction: 0.8).delay(delay)) { drawn = value } }
    }

    /// The check pops to 1.15 and settles.
    private func popCheck(_ now: Bool) {
        guard !reduced else { pop = now ? 1 : 0; return }
        if now {
            pop = 0.001
            withAnimation(.easeOut(duration: 0.18)) { pop = 1.15 }
            withAnimation(.easeInOut(duration: 0.12).delay(0.18)) { pop = 1 }
        } else {
            pop = 0
        }
    }
}
