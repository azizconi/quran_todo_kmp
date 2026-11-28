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

/// The bookmark of the ayah on the page (motion 14): on the double tap the ribbon is drawn with a pen (`trim` 0 → 1, 0.45 s) and then
/// fills; when the bookmark is taken off the ribbon fades. While the ayah has a bookmark the filled ribbon stays in the corner. Under
/// Reduce Motion the finished ribbon only fades in. It is a ribbon, never a star.
struct BookmarkPen: View {
    @Environment(\.qh) private var qh
    @Environment(\.qhReduceMotion) private var reduced
    let bookmarked: Bool
    /// Raised by one on every double tap that set the bookmark.
    let drawTrigger: Int
    @State private var drawn: CGFloat
    @State private var drawing = false

    init(bookmarked: Bool, drawTrigger: Int) {
        self.bookmarked = bookmarked
        self.drawTrigger = drawTrigger
        _drawn = State(initialValue: bookmarked ? 1 : 0)
    }

    var body: some View {
        let done = drawn >= 0.999
        ZStack {
            RibbonShape().fill(qh.colors.primary).opacity(done ? 1 : 0)
            RibbonShape().trim(from: 0, to: drawn)
                .stroke(qh.colors.primary, style: StrokeStyle(lineWidth: 2.5, lineCap: .round, lineJoin: .round))
        }
        .frame(width: 22, height: 32)
        .animation(reduced ? .easeOut(duration: 0.15) : .easeOut(duration: 0.2), value: done)
        .onChange(of: drawTrigger) { _, _ in draw() }
        .onChange(of: bookmarked) { _, now in
            if !now {
                withAnimation(.easeOut(duration: 0.15)) { drawn = 0 }
            } else if !drawing {
                drawn = 1
            }
        }
        .accessibilityHidden(true)
        .allowsHitTesting(false)
    }

    private func draw() {
        if reduced {
            withAnimation(.easeOut(duration: 0.15)) { drawn = 1 }
            return
        }
        drawing = true
        drawn = 0
        withAnimation(.easeInOut(duration: 0.45)) { drawn = 1 }
        DispatchQueue.main.asyncAfter(deadline: .now() + 0.6) { drawing = false }
    }
}
