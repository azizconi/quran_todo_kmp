import ComposeApp
import SwiftUI

/// The band under the title that follows the time of the day (plan 3 section 2.4, motion #12): a `MeshGradient` 3x2 whose inner points
/// drift slowly, redrawn once a minute. Static under Reduce Motion; the screen hides it at accessibility text sizes.
struct HorizonBand: View {
    let phase: HorizonPhase
    @Environment(Copy.self) private var copy
    @Environment(\.qhReduceMotion) private var reduced

    var body: some View {
        Group {
            if reduced {
                mesh(at: Date(timeIntervalSinceReferenceDate: 0), drift: false)
            } else {
                TimelineView(.periodic(from: .now, by: 60)) { context in
                    mesh(at: context.date, drift: true)
                        .animation(.easeInOut(duration: 2), value: context.date)
                }
            }
        }
        .frame(height: 52)
        .clipShape(RoundedRectangle(cornerRadius: 20, style: .continuous))
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(copy.today.horizonDescription(phase: phase))
        .accessibilityAddTraits(.isImage)
    }

    private func mesh(at date: Date, drift: Bool) -> some View {
        let minutes = date.timeIntervalSinceReferenceDate / 60
        let dx = drift ? Float(0.07 * sin(minutes / 7)) : 0
        let dy = drift ? Float(0.12 * cos(minutes / 5)) : 0
        let points: [SIMD2<Float>] = [
            [0, 0], [0.5 + dx, 0], [1, 0],
            [0, 1], [0.5 - dx, 1 - abs(dy)], [1, 1],
        ]
        return MeshGradient(width: 3, height: 2, points: points, colors: colors)
    }

    private var colors: [Color] {
        switch phase {
        case .dawn:
            return [c(0.99, 0.80, 0.62), c(0.96, 0.62, 0.64), c(0.62, 0.62, 0.86),
                    c(0.99, 0.88, 0.70), c(0.98, 0.76, 0.66), c(0.74, 0.74, 0.92)]
        case .day:
            return [c(0.55, 0.80, 0.95), c(0.70, 0.88, 0.97), c(0.52, 0.76, 0.92),
                    c(0.80, 0.92, 0.88), c(0.90, 0.94, 0.80), c(0.72, 0.88, 0.90)]
        case .sunset:
            return [c(0.98, 0.70, 0.40), c(0.92, 0.42, 0.44), c(0.52, 0.36, 0.66),
                    c(0.99, 0.82, 0.48), c(0.96, 0.58, 0.48), c(0.66, 0.46, 0.74)]
        case .night:
            return [c(0.10, 0.14, 0.32), c(0.14, 0.18, 0.40), c(0.08, 0.12, 0.28),
                    c(0.16, 0.22, 0.44), c(0.22, 0.28, 0.50), c(0.12, 0.18, 0.38)]
        }
    }

    private func c(_ r: Double, _ g: Double, _ b: Double) -> Color { Color(red: r, green: g, blue: b) }
}
