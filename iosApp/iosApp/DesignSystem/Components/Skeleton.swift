import SwiftUI

private struct Shimmer: ViewModifier {
    @Environment(\.qh) private var qh
    @Environment(\.qhReduceMotion) private var reduced
    @Environment(\.scenePhase) private var scenePhase
    @State private var phase: CGFloat = -1

    func body(content: Content) -> some View {
        content
            .overlay {
                if !reduced {
                    GeometryReader { geo in
                        LinearGradient(colors: [.clear, qh.colors.surfaceMuted, .clear], startPoint: .leading, endPoint: .trailing)
                            .frame(width: geo.size.width)
                            .offset(x: phase * geo.size.width)
                    }
                    .allowsHitTesting(false)
                }
            }
            .clipped()
            // The sweep runs only while the block is on the screen and the app is in front (no repeating animation in the background).
            .onAppear { setRunning(scenePhase == .active) }
            .onDisappear { setRunning(false) }
            .onChange(of: scenePhase) { _, now in setRunning(now == .active) }
    }

    private func setRunning(_ run: Bool) {
        if run && !reduced {
            withAnimation(.linear(duration: 1.15).repeatForever(autoreverses: false)) { phase = 1.6 }
        } else {
            var stop = Transaction(animation: nil)
            stop.disablesAnimations = true
            withTransaction(stop) { phase = -1 }
        }
    }
}

extension View {
    /// Fills the element with a placeholder colour and sweeps a soft highlight across it every 1.15 s. Static under Reduce Motion.
    func qhShimmer() -> some View { modifier(Shimmer()) }
}

/// A shimmering placeholder block. Size it with a frame.
struct Skeleton<S: Shape>: View {
    @Environment(\.qh) private var qh
    let shape: S

    init(shape: S) { self.shape = shape }

    var body: some View {
        shape.fill(qh.colors.surfaceStrong).qhShimmer().clipShape(shape).accessibilityHidden(true)
    }
}

extension View {
    /// Groups placeholder blocks into one accessibility element that reads `label`, instead of one label per bar. Put it on the
    /// container of several `Skeleton`s. With `nil` the group is hidden from VoiceOver.
    @ViewBuilder func qhSkeletonGroup(label: String?) -> some View {
        if let label {
            accessibilityElement(children: .ignore).accessibilityLabel(label)
        } else {
            accessibilityHidden(true)
        }
    }
}

extension Skeleton where S == RoundedRectangle {
    init() { self.init(shape: RoundedRectangle(cornerRadius: 8, style: .continuous)) }
}

/// A placeholder for one list row: a round badge, two text lines and a short trailing block.
struct SkeletonRow: View {
    /// What VoiceOver says for the whole row (the shared "loading" word); `nil` hides the placeholder from VoiceOver.
    var label: String?
    var body: some View {
        HStack(spacing: QhSpacing.x3) {
            Skeleton(shape: Circle()).frame(width: 40, height: 40)
            VStack(alignment: .leading, spacing: QhSpacing.x2) {
                GeometryReader { g in Skeleton().frame(width: g.size.width * 0.55, height: 14) }.frame(height: 14)
                GeometryReader { g in Skeleton().frame(width: g.size.width * 0.35, height: 11) }.frame(height: 11)
            }
            Skeleton().frame(width: 44, height: 18)
        }
        .padding(.vertical, QhSpacing.x3)
        .qhSkeletonGroup(label: label)
    }
}

#Preview("Skeleton light") { SkeletonPreview().qhPreviewTheme() }
#Preview("Skeleton dark") { SkeletonPreview().qhPreviewTheme(dark: true) }

private struct SkeletonPreview: View {
    var body: some View {
        VStack { SkeletonRow(); SkeletonRow(); SkeletonRow() }.padding()
    }
}
