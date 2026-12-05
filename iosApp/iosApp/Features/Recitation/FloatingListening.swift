import ComposeApp
import SwiftUI
import UIKit

/// The one floating mic of every voice session over the mushaf («Текст виден» and «По памяти»): a round floating button with a voice pulse (soft blobs that swell with the
/// voice, as in voice-message apps). It can be dragged anywhere and settles at the nearer side; a tap opens it into the slim panel at
/// the bottom (what it hears, (i), collapse, stop) with one morphing motion, and «Свернуть» folds it back to where it was.
/// When the ayah being read comes under the button, the button moves off it by itself.
struct FloatingListening: View {
    @Environment(\.qh) private var qh
    @Environment(\.qhReduceMotion) private var reduced
    @Environment(Copy.self) private var copy
    /// 0...1 loudness of the voice (read inside the body, so only this control is redrawn as it changes).
    let level: () -> Float
    /// What the session says now (the place, or that it looks for it).
    let title: () -> String
    /// A line that replaces the title when there is something to tell: read louder, the place was not heard.
    let hint: () -> String?
    let stop: () -> Void
    /// «Текст виден» opens into the slim panel here; «По памяти» hands the open state to the screen, which shows its own panel.
    var opensPill = true
    /// Where the ayah being read is on the screen.
    let spot: ReadingSpot
    @Binding var expanded: Bool

    @State private var center: CGPoint?
    @State private var drag: CGSize = .zero
    @State private var info = false

    static let bubbleSize: CGFloat = 58
    static let pillHeight: CGFloat = 56

    /// The open panel's bottom above the screen edge: clear of the home indicator, low enough to sit in the room of the page number.
    static func panelBottom(_ insets: UIEdgeInsets) -> CGFloat { max(insets.bottom - 6, 12) }

    /// How much room the open panel takes from the bottom edge of the screen (its top).
    static var panelTop: CGFloat { panelBottom(windowInsets) + pillHeight }

    var body: some View {
        let rv = copy.readerVoice
        let voice = VoiceCopy.of(copy.language)
        GeometryReader { proxy in
            let screen = proxy.size
            let insets = Self.windowInsets
            let home = center ?? Self.saved(in: screen, insets: insets)
            let wide = CGSize(width: min(screen.width - 24, 560), height: Self.pillHeight)
            let small = CGSize(width: Self.bubbleSize, height: Self.bubbleSize)
            let open = expanded && opensPill
            let at = open ? CGPoint(x: screen.width / 2, y: screen.height - Self.panelBottom(insets) - Self.pillHeight / 2)
                : CGPoint(x: home.x + drag.width, y: home.y + drag.height)
            ZStack {
                // The pulse rings the round button only; it fades as the button opens.
                VoicePulse(level: CGFloat(level()), color: qh.colors.primary, still: reduced)
                    .frame(width: Self.bubbleSize * 1.75, height: Self.bubbleSize * 1.75)
                    .opacity(open ? 0 : 1)
                    .scaleEffect(open ? 0.6 : 1)
                    .allowsHitTesting(false)
                MorphCapsule(expanded: open, small: small, wide: wide,
                             smallFill: qh.colors.primary, wideFill: qh.colors.surface, wideStroke: qh.colors.hairline) {
                    bubble(rv, voice)
                } wideContent: {
                    pill(rv, voice)
                }
            }
            .position(at)
            .gesture(dragGesture(home: home, screen: screen, insets: insets), including: open ? .subviews : .all)
            .frame(width: screen.width, height: screen.height)
            // Only once the ayah has settled (not on every frame of a scroll), so the button does not dance while the text moves.
            .task(id: spot.rect) {
                try? await Task.sleep(nanoseconds: 350_000_000)
                guard !Task.isCancelled else { return }
                moveOff(spot.rect, home: center ?? home, screen: screen, insets: insets)
            }
        }
        .ignoresSafeArea()
        .alert(rv.followInfoLabel, isPresented: $info) {
            Button(voice.done, role: .cancel) { Track.tap("floating_listening_info_done") }
        } message: {
            Text(rv.followInfo)
        }
    }

    // MARK: The round button

    private func bubble(_ rv: ReaderVoiceCopy, _ voice: VoiceCopy) -> some View {
        Image(systemName: "mic.fill").qhIcon(20).foregroundStyle(qh.colors.onPrimary)
            .frame(width: Self.bubbleSize, height: Self.bubbleSize)
            .contentShape(Circle())
            .onTapGesture { Track.tap("floating_listening_open"); setExpanded(true) }
            .accessibilityElement(children: .ignore)
            .accessibilityLabel(title())
            .accessibilityAddTraits(.isButton)
            .accessibilityAction { Track.tap("floating_listening_open"); setExpanded(true) }
    }

    // MARK: The open panel

    private func pill(_ rv: ReaderVoiceCopy, _ voice: VoiceCopy) -> some View {
        let c = qh.colors
        return HStack(spacing: QhSpacing.x2) {
            ZStack {
                VoicePulse(level: CGFloat(level()), color: c.primary, still: reduced).frame(width: 52, height: 52)
                Circle().fill(c.primary).frame(width: 34, height: 34)
                Image(systemName: "mic.fill").qhIcon(15).foregroundStyle(c.onPrimary)
            }
            .frame(width: 44, height: 44)
            .accessibilityHidden(true)
            Text(hint() ?? title())
                .qhText({ $0.label })
                .lineLimit(1)
                .minimumScaleFactor(0.8)
                .contentTransition(.numericText())
                .frame(maxWidth: .infinity, alignment: .leading)
                .accessibilityLabel(title())
            iconButton("info.circle", tint: c.inkSecondary, label: rv.followInfoLabel) { Track.tap("floating_listening_info"); info = true }
            iconButton("chevron.down", tint: c.inkSecondary, label: rv.collapse) { Track.tap("floating_listening_collapse"); setExpanded(false) }
            Button { Track.tap("floating_listening_stop"); stop() } label: {
                Image(systemName: "stop.fill").qhIcon(14).foregroundStyle(c.primary)
                    .frame(width: 40, height: 40)
                    .background(c.primaryContainer, in: Circle())
                    .frame(minWidth: QhSpacing.minTouch, minHeight: QhSpacing.minTouch)
            }
            .buttonStyle(.plain)
            .accessibilityLabel(rv.stop)
        }
        .padding(.leading, 6).padding(.trailing, 4)
        .accessibilityElement(children: .contain)
    }

    private func iconButton(_ name: String, tint: Color, label: String, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            Image(systemName: name).qhIcon(18).foregroundStyle(tint)
                .frame(minWidth: 40, minHeight: QhSpacing.minTouch)
        }
        .buttonStyle(.plain)
        .accessibilityLabel(label)
    }

    private func setExpanded(_ on: Bool) {
        QhHaptics.shared.perform(.step)
        withAnimation(reduced ? .easeOut(duration: 0.15) : QhMotion.morph) { expanded = on }
    }

    // MARK: Moving the button

    private func dragGesture(home: CGPoint, screen: CGSize, insets: UIEdgeInsets) -> some Gesture {
        DragGesture(minimumDistance: 4)
            .onChanged { drag = $0.translation }
            .onEnded { v in
                Track.gesture("drag", "floating_listening")
                // Where the throw would end decides the side; the button then rests against that edge.
                let thrown = CGPoint(x: home.x + v.translation.width + v.velocity.width * 0.12,
                                     y: home.y + v.translation.height + v.velocity.height * 0.12)
                let target = Self.clamp(CGPoint(x: thrown.x < screen.width / 2 ? 0 : screen.width, y: thrown.y), screen: screen, insets: insets)
                withAnimation(reduced ? nil : .spring(response: 0.42, dampingFraction: 0.74)) {
                    center = target
                    drag = .zero
                }
                Self.save(target, in: screen)
            }
    }

    /// The ayah being read went under the button: the button slides to the free side of it (above or below), staying at its edge.
    private func moveOff(_ rect: CGRect?, home: CGPoint, screen: CGSize, insets: UIEdgeInsets) {
        guard !(expanded && opensPill), drag == .zero, let rect else { return }
        let r = Self.bubbleSize / 2 + 10
        let mine = CGRect(x: home.x - r, y: home.y - r, width: 2 * r, height: 2 * r)
        guard mine.intersects(rect) else { return }
        let above = Self.clamp(CGPoint(x: home.x, y: rect.minY - r), screen: screen, insets: insets)
        let below = Self.clamp(CGPoint(x: home.x, y: rect.maxY + r), screen: screen, insets: insets)
        func free(_ p: CGPoint) -> Bool { !CGRect(x: p.x - r, y: p.y - r, width: 2 * r, height: 2 * r).intersects(rect) }
        // Prefer the side the reading is moving away from (below the line reads next, so go above it unless that is blocked).
        // A long ayah can fill the screen: with no free place the button stays where it is.
        guard let next = free(above) ? above : (free(below) ? below : nil) else { return }
        withAnimation(reduced ? nil : .spring(response: 0.5, dampingFraction: 0.85)) { center = next }
    }

    // MARK: Geometry and the remembered place

    private static func clamp(_ p: CGPoint, screen: CGSize, insets: UIEdgeInsets) -> CGPoint {
        let half = bubbleSize / 2
        let margin: CGFloat = 14
        let minY = insets.top + 64 + half, maxY = screen.height - max(insets.bottom, 12) - 70 - half
        return CGPoint(x: min(max(p.x, margin + half), screen.width - margin - half), y: min(max(p.y, minY), max(minY, maxY)))
    }

    private static let sideKey = "mushaf.listenBubble.right", heightKey = "mushaf.listenBubble.y"

    private static func saved(in screen: CGSize, insets: UIEdgeInsets) -> CGPoint {
        let d = UserDefaults.standard
        let right = d.object(forKey: sideKey) as? Bool ?? true
        let y = d.object(forKey: heightKey) as? Double ?? 0.72
        return clamp(CGPoint(x: right ? screen.width : 0, y: screen.height * y), screen: screen, insets: insets)
    }

    private static func save(_ p: CGPoint, in screen: CGSize) {
        UserDefaults.standard.set(p.x > screen.width / 2, forKey: sideKey)
        UserDefaults.standard.set(Double(p.y / max(screen.height, 1)), forKey: heightKey)
    }

    static var windowInsets: UIEdgeInsets {
        let windows = UIApplication.shared.connectedScenes.compactMap { $0 as? UIWindowScene }.flatMap(\.windows)
        return (windows.first(where: \.isKeyWindow) ?? windows.first)?.safeAreaInsets ?? .zero
    }
}

/// The ayah being read, in screen points (nil when none is in view). A box of its own, so a rect that moves with every frame of a
/// scroll redraws only the floating mic and not the screen around it.
@Observable final class ReadingSpot {
    var rect: CGRect?
}

/// The voice pulse: two soft, slowly turning blobs behind the mic that swell and wobble more as the voice gets louder.
struct VoicePulse: View {
    let level: CGFloat
    let color: Color
    var still = false

    var body: some View {
        let l = min(max(level, 0), 1)
        TimelineView(.animation(minimumInterval: 1 / 60, paused: still)) { context in
            let t = still ? 0 : context.date.timeIntervalSinceReferenceDate
            ZStack {
                Blob(phase: t * 1.1, wobble: 0.05 + l * 0.09)
                    .fill(color.opacity(0.16))
                    .scaleEffect(0.78 + l * 0.22)
                Blob(phase: -t * 1.6 + 2, wobble: 0.04 + l * 0.07)
                    .fill(color.opacity(0.24))
                    .scaleEffect(0.68 + l * 0.16)
            }
            .animation(still ? nil : .easeOut(duration: 0.16), value: l)
        }
    }
}

/// A closed, slightly irregular round shape; `phase` turns its bumps, `wobble` sets how far they reach.
private struct Blob: Shape {
    var phase: Double
    var wobble: CGFloat

    func path(in rect: CGRect) -> Path {
        let c = CGPoint(x: rect.midX, y: rect.midY)
        let base = min(rect.width, rect.height) / 2 / (1 + wobble)
        let steps = 72
        return Path { p in
            for i in 0...steps {
                let a = Double(i) / Double(steps) * 2 * .pi
                let bump = sin(3 * a + phase) * 0.6 + sin(5 * a - phase * 1.3) * 0.4
                let r = base * (1 + wobble * CGFloat(bump))
                let pt = CGPoint(x: c.x + r * CGFloat(cos(a)), y: c.y + r * CGFloat(sin(a)))
                if i == 0 { p.move(to: pt) } else { p.addLine(to: pt) }
            }
            p.closeSubpath()
        }
    }
}
