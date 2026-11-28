import ComposeApp
import SwiftUI

/// A placeholder in the shape of the text of ayahs (phase 5, decision 7): lines that run right to left, each of a different length, a
/// small circle for the number of the ayah at the end of its last line (the left end), on "paper". It shimmers like `Skeleton` (static
/// under Reduce Motion). Use it through `QhLoadingGate` so it is not shown for a wait shorter than 300 ms.
struct AyahSkeleton: View {
    /// 3 to 5 lines (clamped).
    var lines = 4
    /// What VoiceOver says for the whole placeholder (the shared "loading" word); `nil` hides it.
    var label: String?
    @Environment(\.qh) private var qh

    private static let widths: [CGFloat] = [1, 0.93, 0.97, 0.88, 0.95]

    var body: some View {
        let count = min(5, max(3, lines))
        VStack(spacing: QhSpacing.x3) {
            ForEach(0..<count, id: \.self) { index in
                // A group of three lines is one ayah: its last line is shorter and carries the circle with the number.
                let endsAyah = index == count - 1 || index % 3 == 2
                let fraction: CGFloat = endsAyah ? 0.55 : Self.widths[index % Self.widths.count]
                GeometryReader { geo in
                    HStack(spacing: QhSpacing.x2) {
                        Skeleton().frame(width: geo.size.width * fraction, height: 16)
                        if endsAyah { Skeleton(shape: Circle()).frame(width: 22, height: 22) }
                        Spacer(minLength: 0)
                    }
                    .frame(maxHeight: .infinity)
                }
                .frame(height: 22)
            }
        }
        // The Arabic text runs right to left whatever the language of the interface is.
        .environment(\.layoutDirection, .rightToLeft)
        .padding(QhSpacing.x4)
        .frame(maxWidth: .infinity)
        .background(qh.colors.readerBg)
        .qhSkeletonGroup(label: label)
    }
}

/// Shows `content` when `loading` is false; while it is true it follows the rule of waiting (`LoadingGate`): nothing for the first 300 ms
/// (the area stays empty), then `skeleton`, and after 5 s the skeleton with the line "Loading…" under it.
struct QhLoadingGate<Skel: View, Content: View>: View {
    let loading: Bool
    @ViewBuilder var skeleton: () -> Skel
    @ViewBuilder var content: () -> Content
    @Environment(Copy.self) private var copy
    @State private var phase: LoadingPhase = .nothing

    var body: some View {
        if !loading {
            content()
        } else {
            VStack(spacing: 0) {
                if phase != .nothing { skeleton() }
                if phase == .skeletonWithLine {
                    Text(copy.state.loadingSlow)
                        .qhText({ $0.callout }, color: { $0.inkSecondary })
                        .padding(.horizontal, QhSpacing.x4).padding(.vertical, QhSpacing.x2)
                        .frame(maxWidth: .infinity, alignment: .leading)
                }
            }
            .task(id: loading) { await wait() }
        }
    }

    private func wait() async {
        var elapsed: Int64 = 0
        phase = LoadingGate.shared.phase(elapsedMs: elapsed)
        while let next = LoadingGate.shared.nextChangeInMs(elapsedMs: elapsed)?.int64Value {
            try? await Task.sleep(nanoseconds: UInt64(max(1, next)) * 1_000_000)
            if Task.isCancelled { return }
            elapsed += next
            phase = LoadingGate.shared.phase(elapsedMs: elapsed)
        }
    }
}

extension QhLoadingGate where Skel == AyahSkeleton {
    /// The skeleton in the shape of ayahs is the default.
    init(loading: Bool, @ViewBuilder content: @escaping () -> Content) {
        self.init(loading: loading, skeleton: { AyahSkeleton() }, content: content)
    }
}

#Preview("Ayah skeleton light") { AyahSkeleton().qhPreviewTheme() }
#Preview("Ayah skeleton dark") { AyahSkeleton().qhPreviewTheme(dark: true) }
