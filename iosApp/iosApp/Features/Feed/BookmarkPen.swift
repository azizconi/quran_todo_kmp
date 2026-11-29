import SwiftUI

/// The outline of a bookmark ribbon (a tab with a V notch at the bottom). Drawn from the top left corner, so `trim` writes it like a pen.
struct RibbonShape: Shape {
    func path(in rect: CGRect) -> Path {
        var p = Path()
        let notch = rect.height * 0.28
        p.move(to: CGPoint(x: rect.minX, y: rect.minY))
        p.addLine(to: CGPoint(x: rect.minX, y: rect.maxY))
        p.addLine(to: CGPoint(x: rect.midX, y: rect.maxY - notch))
        p.addLine(to: CGPoint(x: rect.maxX, y: rect.maxY))
        p.addLine(to: CGPoint(x: rect.maxX, y: rect.minY))
        p.closeSubpath()
        return p
    }
}

/// The answer to saving an ayah (motion 14): the ribbon is drawn with a pen (`trim` 0 → 1, 0.45 s), fills, stays a moment and fades.
/// It is only that answer: whether the ayah is saved is shown in one place, the «Сохранить / Сохранено» button of the bar. Under Reduce
/// Motion the finished ribbon fades in and out. It is a ribbon, never a star.
struct BookmarkPen: View {
    @Environment(\.qh) private var qh
    @Environment(\.qhReduceMotion) private var reduced
    /// Kept for the call site; the ribbon does not stay for a saved ayah.
    let bookmarked: Bool
    /// Raised by one on every save.
    let drawTrigger: Int
    @State private var drawn: CGFloat = 0
    @State private var shown = false
    @State private var run = 0

    var body: some View {
        let done = drawn >= 0.999
        ZStack {
            RibbonShape().fill(qh.colors.primary).opacity(done ? 1 : 0)
            RibbonShape().trim(from: 0, to: drawn)
                .stroke(qh.colors.primary, style: StrokeStyle(lineWidth: 2.5, lineCap: .round, lineJoin: .round))
        }
        .frame(width: 22, height: 32)
        .opacity(shown ? 1 : 0)
        .animation(.easeOut(duration: 0.2), value: done)
        .onChange(of: drawTrigger) { _, _ in draw() }
        .onChange(of: bookmarked) { _, now in
            // Taken off while the answer still shows: it goes at once.
            if !now { withAnimation(.easeOut(duration: 0.15)) { shown = false } }
        }
        .accessibilityHidden(true)
        .allowsHitTesting(false)
    }

    private func draw() {
        run += 1
        let mine = run
        shown = true
        if reduced {
            drawn = 1
        } else {
            drawn = 0
            withAnimation(.easeInOut(duration: 0.45)) { drawn = 1 }
        }
        DispatchQueue.main.asyncAfter(deadline: .now() + (reduced ? 0.8 : 1.2)) {
            guard mine == run else { return }
            withAnimation(.easeOut(duration: 0.35)) { shown = false }
        }
    }
}
