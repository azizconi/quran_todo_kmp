import SwiftUI

/// One capsule that changes between a small form (a round button, a short pill) and a wide panel. It is a single shape whose size and
/// fill move with the caller's animation, so the two forms never cross-fade over each other. The contents trade places in steps: the old
/// one leaves quickly (fade, blur, a little shrink), the new one comes in once the shape has started to grow or shrink.
///
/// Each content is laid out at its own size and clipped by the shape, so a wide panel does not squeeze while the shape is still small.
/// Animate `expanded` with `withAnimation(QhMotion.morph)`; with reduced motion the contents only fade.
struct MorphCapsule<Small: View, Wide: View>: View {
    @Environment(\.qh) private var qh
    @Environment(\.qhReduceMotion) private var reduced
    let expanded: Bool
    let small: CGSize
    let wide: CGSize
    let smallFill: Color
    let wideFill: Color
    /// A hairline around the wide form (the small one is a filled button).
    var wideStroke: Color?
    @ViewBuilder let smallContent: () -> Small
    @ViewBuilder let wideContent: () -> Wide

    var body: some View {
        let size = expanded ? wide : small
        ZStack {
            smallContent()
                .frame(width: small.width, height: small.height)
                .opacity(expanded ? 0 : 1)
                .blur(radius: expanded && !reduced ? 6 : 0)
                .scaleEffect(expanded && !reduced ? 0.7 : 1)
                .animation(Self.layer(leaving: expanded, reduced: reduced), value: expanded)
                .allowsHitTesting(!expanded)
                .accessibilityHidden(expanded)
            wideContent()
                .frame(width: wide.width, height: wide.height)
                .opacity(expanded ? 1 : 0)
                .blur(radius: !expanded && !reduced ? 6 : 0)
                .scaleEffect(!expanded && !reduced ? 0.92 : 1)
                .animation(Self.layer(leaving: !expanded, reduced: reduced), value: expanded)
                .allowsHitTesting(expanded)
                .accessibilityHidden(!expanded)
        }
        .frame(width: size.width, height: size.height)
        .clipShape(Capsule())
        .background {
            Capsule().fill(expanded ? wideFill : smallFill)
                .overlay { Capsule().stroke(wideStroke ?? .clear, lineWidth: 1).opacity(expanded ? 1 : 0) }
                .qhSoftShadow()
        }
        .contentShape(Capsule())
    }

    /// The leaving content goes in a short ease-out; the arriving one waits a moment so the shape leads.
    private static func layer(leaving: Bool, reduced: Bool) -> Animation {
        if reduced { return .easeOut(duration: 0.15) }
        return leaving ? .easeOut(duration: 0.12) : .easeOut(duration: 0.24).delay(0.1)
    }
}

extension QhMotion {
    /// The change of a `MorphCapsule` (and anything that moves with it): a soft spring without a bounce at the end.
    static let morph = Animation.spring(response: 0.45, dampingFraction: 0.86)
}
