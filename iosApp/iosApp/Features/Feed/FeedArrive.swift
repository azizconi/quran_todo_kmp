import SwiftUI

/// The arrival of a page of «Листать» once it has come to rest (mockup MotionScroll): its parts rise one after another (the Arabic, then
/// the translation, then the reference and the peek) with the arrival curve (a slight overshoot). Before it rests a page is dimmed and
/// lowered a little, which is also what the scroll shows while the page comes in. Only transform and opacity change, on small views.
/// Reduce Motion (system or the in-app switch): no movement, a short cross-fade.
private struct FeedArrive: ViewModifier {
    @Environment(\.qhReduceMotion) private var reduced
    let arrived: Bool
    /// 0 = first part, 1 = second, 2 = third.
    let index: Int

    func body(content: Content) -> some View {
        content
            .opacity(arrived ? 1 : (reduced ? 0.55 : 0.4))
            .offset(y: arrived || reduced ? 0 : 16 + CGFloat(index) * 6)
            .scaleEffect(arrived || reduced ? 1 : 0.97, anchor: .center)
            .animation(
                reduced ? QhMotion.fade : QhMotion.arrive(0.6).delay(arrived ? 0.07 * Double(index) : 0),
                value: arrived
            )
    }
}

extension View {
    /// See `FeedArrive`.
    func feedArrive(_ arrived: Bool, index: Int) -> some View { modifier(FeedArrive(arrived: arrived, index: index)) }
}
